package com.example.data

import android.content.ActivityNotFoundException
import android.content.Context
import android.content.Intent
import android.net.Uri
import android.provider.OpenableColumns
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONArray
import org.json.JSONObject
import java.util.Locale
import java.util.zip.ZipInputStream

data class TabletLinkedFile(
    val uriString: String,
    val name: String,
    val mimeType: String,
    val extension: String,
    val formatName: String,
    val writable: Boolean,
    val lastSavedAtMillis: Long = 0L
) {
    val format: OfficeDocumentFormat
        get() = OfficeDocumentFormat.entries.firstOrNull { it.name == formatName }
            ?: OfficeDocumentFormat.detectFrom(name, mimeType)
            ?: OfficeDocumentFormat.DOCX
}

data class TabletFileEntry(
    val uriString: String,
    val name: String,
    val mimeType: String,
    val sizeBytes: Long,
    val openedAtMillis: Long = System.currentTimeMillis()
) {
    val extension: String
        get() = name.substringAfterLast(".", "").lowercase(Locale.ROOT)

    val isPdf: Boolean
        get() = mimeType.equals("application/pdf", true) || extension == "pdf"

    val isImage: Boolean
        get() = mimeType.startsWith("image/") || extension in setOf("png", "jpg", "jpeg", "webp", "gif", "bmp")

    val isDocx: Boolean
        get() = extension == "docx" || mimeType.contains("wordprocessingml", true)

    val isCsv: Boolean
        get() = extension == "csv" || mimeType.equals("text/csv", true)

    val isPlainText: Boolean
        get() = mimeType.startsWith("text/") || extension in setOf("txt", "md", "json", "xml", "html", "htm", "mht", "mhtml", "rtf", "log", "kt", "java", "py", "js", "ts", "sql", "ini", "yaml", "yml")

    val detectedFormat: OfficeDocumentFormat?
        get() = OfficeDocumentFormat.detectFrom(name, mimeType)

    val isImportableToWriter: Boolean
        get() = isImage || isDocx || isPlainText || extension in setOf(
            "docm", "doc", "dotx", "dotm", "dot", "odt", "xps", "rtf", "mht", "mhtml", "htm", "html", "xml"
        )
}

/**
 * Zero-permission Storage Access Framework helper allowing CAM-Office to inspect,
 * remember, import, preview, and launch ALL file types stored on the tablet.
 */
object TabletFileAccess {
    private const val PREFS_NAME = "cam_office_tablet_files"
    private const val KEY_RECENT = "recent_files_json"
    private const val MAX_RECENTS = 25

    fun inspectUri(context: Context, uri: Uri): TabletFileEntry {
        var name = uri.lastPathSegment?.substringAfterLast("/") ?: "Tablet File"
        var size = 0L
        context.contentResolver.query(
            uri,
            arrayOf(OpenableColumns.DISPLAY_NAME, OpenableColumns.SIZE),
            null,
            null,
            null
        )?.use { cursor ->
            if (cursor.moveToFirst()) {
                val nIdx = cursor.getColumnIndex(OpenableColumns.DISPLAY_NAME)
                val sIdx = cursor.getColumnIndex(OpenableColumns.SIZE)
                if (nIdx >= 0) cursor.getString(nIdx)?.takeIf { it.isNotBlank() }?.let { name = it }
                if (sIdx >= 0 && !cursor.isNull(sIdx)) size = cursor.getLong(sIdx)
            }
        }
        val mime = context.contentResolver.getType(uri) ?: guessMimeFromName(name)
        return TabletFileEntry(
            uriString = uri.toString(),
            name = name,
            mimeType = mime,
            sizeBytes = size
        )
    }

    fun saveRecent(context: Context, entry: TabletFileEntry): List<TabletFileEntry> {
        val current = loadRecents(context).filterNot { it.uriString == entry.uriString }
        val updated = (listOf(entry.copy(openedAtMillis = System.currentTimeMillis())) + current).take(MAX_RECENTS)
        val arr = JSONArray()
        updated.forEach { item ->
            arr.put(
                JSONObject().apply {
                    put("uri", item.uriString)
                    put("name", item.name)
                    put("mime", item.mimeType)
                    put("size", item.sizeBytes)
                    put("ts", item.openedAtMillis)
                }
            )
        }
        context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
            .edit().putString(KEY_RECENT, arr.toString()).apply()
        return updated
    }

    fun loadRecents(context: Context): List<TabletFileEntry> {
        val raw = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
            .getString(KEY_RECENT, null) ?: return emptyList()
        return runCatching {
            val arr = JSONArray(raw)
            (0 until arr.length()).mapNotNull { i ->
                val obj = arr.optJSONObject(i) ?: return@mapNotNull null
                TabletFileEntry(
                    uriString = obj.optString("uri"),
                    name = obj.optString("name", "File"),
                    mimeType = obj.optString("mime", "application/octet-stream"),
                    sizeBytes = obj.optLong("size", 0L),
                    openedAtMillis = obj.optLong("ts", 0L)
                )
            }
        }.getOrDefault(emptyList())
    }

    fun removeRecent(context: Context, uriString: String): List<TabletFileEntry> {
        val updated = loadRecents(context).filterNot { it.uriString == uriString }
        val arr = JSONArray()
        updated.forEach { item ->
            arr.put(
                JSONObject().apply {
                    put("uri", item.uriString)
                    put("name", item.name)
                    put("mime", item.mimeType)
                    put("size", item.sizeBytes)
                    put("ts", item.openedAtMillis)
                }
            )
        }
        context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
            .edit().putString(KEY_RECENT, arr.toString()).apply()
        return updated
    }

    fun clearRecents(context: Context) {
        context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
            .edit().remove(KEY_RECENT).apply()
    }

    suspend fun readTextFile(context: Context, uri: Uri, maxChars: Int = 9500): Result<String> =
        withContext(Dispatchers.IO) {
            runCatching {
                context.contentResolver.openInputStream(uri)?.bufferedReader()?.use { reader ->
                    val content = reader.readText()
                    content.take(maxChars)
                } ?: error("Cannot open file stream")
            }
        }

    /**
     * Extracts real readable paragraphs from a .docx ZIP archive (word/document.xml) on-device.
     */
    suspend fun extractDocxPlainText(context: Context, uri: Uri, maxChars: Int = 9500): Result<String> =
        withContext(Dispatchers.IO) {
            runCatching {
                var xmlText = ""
                context.contentResolver.openInputStream(uri)?.use { stream ->
                    ZipInputStream(stream).use { zis ->
                        var entry = zis.nextEntry
                        while (entry != null) {
                            if (entry.name.equals("word/document.xml", ignoreCase = true)) {
                                xmlText = zis.bufferedReader().readText()
                                break
                            }
                            entry = zis.nextEntry
                        }
                    }
                } ?: error("Cannot open DOCX archive")
                if (xmlText.isBlank()) error("No document body found in DOCX")
                val withParagraphs = xmlText
                    .replace(Regex("</w:p>"), "\n")
                    .replace(Regex("<w:tab/>"), "\t")
                    .replace(Regex("<w:br[^>]*/>"), "\n")
                    .replace(Regex("<[^>]+>"), "")
                    .replace("&amp;", "&")
                    .replace("&lt;", "<")
                    .replace("&gt;", ">")
                    .replace("&quot;", "\"")
                    .replace("&apos;", "'")
                    .replace(Regex("\n{3,}"), "\n\n")
                    .trim()
                withParagraphs.take(maxChars)
            }
        }

    fun openWithExternalApp(context: Context, entry: TabletFileEntry): Boolean {
        val intent = Intent(Intent.ACTION_VIEW).apply {
            setDataAndType(Uri.parse(entry.uriString), entry.mimeType.ifBlank { "*/*" })
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
        }
        return try {
            context.startActivity(Intent.createChooser(intent, "Open ${entry.name}"))
            true
        } catch (_: ActivityNotFoundException) {
            false
        }
    }

    fun shareFile(context: Context, entry: TabletFileEntry): Boolean {
        val intent = Intent(Intent.ACTION_SEND).apply {
            type = entry.mimeType.ifBlank { "*/*" }
            putExtra(Intent.EXTRA_STREAM, Uri.parse(entry.uriString))
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
        }
        return try {
            context.startActivity(Intent.createChooser(intent, "Share ${entry.name}"))
            true
        } catch (_: ActivityNotFoundException) {
            false
        }
    }

    fun formatFileSize(bytes: Long): String = when {
        bytes <= 0L -> "Unknown size"
        bytes < 1024L -> "$bytes B"
        bytes < 1024L * 1024L -> "${bytes / 1024L} KB"
        else -> String.format(Locale.US, "%.1f MB", bytes / (1024f * 1024f))
    }

    private fun guessMimeFromName(name: String): String = when (name.substringAfterLast(".", "").lowercase(Locale.ROOT)) {
        "pdf" -> "application/pdf"
        "xps" -> "application/oxps"
        "docx" -> "application/vnd.openxmlformats-officedocument.wordprocessingml.document"
        "docm" -> "application/vnd.ms-word.document.macroEnabled.12"
        "dotx" -> "application/vnd.openxmlformats-officedocument.wordprocessingml.template"
        "dotm" -> "application/vnd.ms-word.template.macroEnabled.12"
        "doc", "dot" -> "application/msword"
        "odt" -> "application/vnd.oasis.opendocument.text"
        "rtf" -> "application/rtf"
        "mht", "mhtml" -> "message/rfc822"
        "htm", "html" -> "text/html"
        "xml" -> "application/xml"
        "xlsx" -> "application/vnd.openxmlformats-officedocument.spreadsheetml.sheet"
        "xls" -> "application/vnd.ms-excel"
        "pptx" -> "application/vnd.openxmlformats-officedocument.presentationml.presentation"
        "csv" -> "text/csv"
        "txt", "md", "log" -> "text/plain"
        "json" -> "application/json"
        "png" -> "image/png"
        "jpg", "jpeg" -> "image/jpeg"
        "webp" -> "image/webp"
        else -> "application/octet-stream"
    }
}

/**
 * Persists the binding between an open CAM-Office document and its source file on the tablet,
 * enabling direct editing and in-place saving back to the exact existing file format.
 */
object TabletFileLinkStore {
    private const val PREFS_NAME = "cam_office_tablet_links"
    private const val KEY_PREFIX = "link_"

    fun takeReadWritePermission(context: Context, uri: Uri): Boolean {
        val rwFlags = Intent.FLAG_GRANT_READ_URI_PERMISSION or Intent.FLAG_GRANT_WRITE_URI_PERMISSION
        return try {
            context.contentResolver.takePersistableUriPermission(uri, rwFlags)
            true
        } catch (_: Exception) {
            runCatching {
                context.contentResolver.takePersistableUriPermission(uri, Intent.FLAG_GRANT_READ_URI_PERMISSION)
            }
            false
        }
    }

    fun linkDocument(
        context: Context,
        docId: String,
        entry: TabletFileEntry,
        writable: Boolean
    ): TabletLinkedFile {
        val resolvedFormat = entry.detectedFormat ?: OfficeDocumentFormat.DOCX
        val linked = TabletLinkedFile(
            uriString = entry.uriString,
            name = entry.name,
            mimeType = entry.mimeType,
            extension = entry.extension,
            formatName = resolvedFormat.name,
            writable = writable,
            lastSavedAtMillis = 0L
        )
        persist(context, docId, linked)
        return linked
    }

    fun getLink(context: Context, docId: String): TabletLinkedFile? {
        val raw = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
            .getString("$KEY_PREFIX$docId", null) ?: return null
        return runCatching {
            val o = JSONObject(raw)
            TabletLinkedFile(
                uriString = o.optString("uri"),
                name = o.optString("name", "Document"),
                mimeType = o.optString("mime", "*/*"),
                extension = o.optString("ext", "docx"),
                formatName = o.optString("fmt", OfficeDocumentFormat.DOCX.name),
                writable = o.optBoolean("rw", false),
                lastSavedAtMillis = o.optLong("savedAt", 0L)
            )
        }.getOrNull()
    }

    fun markSaved(context: Context, docId: String): TabletLinkedFile? {
        val current = getLink(context, docId) ?: return null
        val updated = current.copy(lastSavedAtMillis = System.currentTimeMillis(), writable = true)
        persist(context, docId, updated)
        return updated
    }

    fun findDocIdByUri(context: Context, uriString: String): String? {
        if (uriString.isBlank()) return null
        val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        return prefs.all.entries.firstOrNull { (k, v) ->
            k.startsWith(KEY_PREFIX) && v is String && runCatching {
                JSONObject(v).optString("uri") == uriString
            }.getOrDefault(false)
        }?.key?.removePrefix(KEY_PREFIX)
    }

    fun saveHeaderFooter(context: Context, docId: String, headerText: String, footerText: String) {
        val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        val o = JSONObject().apply {
            put("h", headerText)
            put("f", footerText)
        }
        prefs.edit().putString("hf_$docId", o.toString()).apply()
    }

    fun getHeaderFooter(context: Context, docId: String): Pair<String, String> {
        val raw = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
            .getString("hf_$docId", null) ?: return "" to ""
        return runCatching {
            val o = JSONObject(raw)
            o.optString("h", "") to o.optString("f", "")
        }.getOrDefault("" to "")
    }

    fun unlink(context: Context, docId: String) {
        context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
            .edit().remove("$KEY_PREFIX$docId").remove("hf_$docId").apply()
    }

    suspend fun saveToLinkedFile(
        context: Context,
        docId: String,
        doc: OfficeDocument,
        blocks: List<WriterBlock>
    ): Result<TabletLinkedFile> = withContext(Dispatchers.IO) {
        val link = getLink(context, docId) ?: return@withContext Result.failure(IllegalStateException("No tablet file linked"))
        val targetUri = Uri.parse(link.uriString)
        val (hdr, ftr) = getHeaderFooter(context, docId)
        OfficeFormatEngine.exportWriterDocument(
            context = context,
            format = link.format,
            doc = doc,
            blocks = blocks,
            targetUri = targetUri,
            headerText = hdr,
            footerText = ftr
        ).map {
            markSaved(context, docId) ?: link.copy(lastSavedAtMillis = System.currentTimeMillis())
        }
    }

    private fun persist(context: Context, docId: String, link: TabletLinkedFile) {
        val o = JSONObject().apply {
            put("uri", link.uriString)
            put("name", link.name)
            put("mime", link.mimeType)
            put("ext", link.extension)
            put("fmt", link.formatName)
            put("rw", link.writable)
            put("savedAt", link.lastSavedAtMillis)
        }
        context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
            .edit().putString("$KEY_PREFIX$docId", o.toString()).apply()
    }
}

