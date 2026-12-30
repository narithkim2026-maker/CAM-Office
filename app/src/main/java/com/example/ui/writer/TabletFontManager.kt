package com.example.ui.writer

import android.content.Context
import android.graphics.Typeface
import android.net.Uri
import android.provider.OpenableColumns
import androidx.compose.ui.text.font.FontFamily
import com.example.data.DocFontFamily
import com.example.ui.theme.InterFontFamily
import com.example.ui.theme.JetBrainsMonoFontFamily
import com.example.ui.theme.SourceSerifFontFamily
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File
import java.util.Locale
import java.util.concurrent.ConcurrentHashMap

enum class TabletFontCategory(val label: String) {
    ALL("All"),
    APP("Bundled"),
    SYSTEM("Tablet System"),
    CUSTOM("Imported"),
    SERIF("Serif"),
    MONO("Mono")
}

data class TabletFontEntry(
    val id: String,
    val displayName: String,
    val category: TabletFontCategory,
    val filePath: String? = null,
    val fallbackFamily: DocFontFamily = DocFontFamily.SANS
)

/**
 * Dynamically discovers all TTF/OTF fonts installed on the Android tablet plus
 * bundled CAM-Office fonts and user-imported font files. Persists block/document
 * selections locally in SharedPreferences so Firestore fontFamily stays within
 * strict schema rules (SANS / SERIF / MONO).
 */
object TabletFontManager {
    private const val PREFS_NAME = "cam_office_fonts"
    private const val KEY_DOC_DEFAULT_PREFIX = "doc_default_"
    private const val KEY_BLOCK_PREFIX = "block_font_"

    private val familyCache = ConcurrentHashMap<String, FontFamily>()
    @Volatile
    private var cachedList: List<TabletFontEntry>? = null

    val bundledFonts: List<TabletFontEntry> = listOf(
        TabletFontEntry("app:inter", "Inter", TabletFontCategory.APP, fallbackFamily = DocFontFamily.SANS),
        TabletFontEntry("app:source_serif", "Source Serif 4", TabletFontCategory.APP, fallbackFamily = DocFontFamily.SERIF),
        TabletFontEntry("app:jetbrains_mono", "JetBrains Mono", TabletFontCategory.APP, fallbackFamily = DocFontFamily.MONO),
        TabletFontEntry("generic:sans", "Sans Serif (System)", TabletFontCategory.SYSTEM, fallbackFamily = DocFontFamily.SANS),
        TabletFontEntry("generic:serif", "Serif (System)", TabletFontCategory.SYSTEM, fallbackFamily = DocFontFamily.SERIF),
        TabletFontEntry("generic:mono", "Monospace (System)", TabletFontCategory.SYSTEM, fallbackFamily = DocFontFamily.MONO),
        TabletFontEntry("generic:cursive", "Cursive (System)", TabletFontCategory.SYSTEM, fallbackFamily = DocFontFamily.SERIF),
        TabletFontEntry("generic:casual", "Casual (System)", TabletFontCategory.SYSTEM, fallbackFamily = DocFontFamily.SANS)
    )

    suspend fun loadAllFonts(context: Context, forceRefresh: Boolean = false): List<TabletFontEntry> =
        withContext(Dispatchers.IO) {
            if (!forceRefresh) cachedList?.let { return@withContext it }

            val results = LinkedHashMap<String, TabletFontEntry>()
            bundledFonts.forEach { results[it.id] = it }

            // Scan user-imported custom fonts
            val customDir = File(context.filesDir, "custom_fonts")
            if (customDir.exists() && customDir.isDirectory) {
                customDir.listFiles()?.forEach { file ->
                    if (isFontFile(file)) {
                        val name = prettifyFontName(file.nameWithoutExtension)
                        val id = "custom:${file.name}"
                        results[id] = TabletFontEntry(
                            id = id,
                            displayName = name,
                            category = TabletFontCategory.CUSTOM,
                            filePath = file.absolutePath,
                            fallbackFamily = guessFallback(name)
                        )
                    }
                }
            }

            // Scan all standard Android tablet system font directories
            val scanDirs = listOf(
                File("/system/fonts"),
                File("/system/font"),
                File("/product/fonts"),
                File("/system_ext/fonts"),
                File("/vendor/fonts"),
                File("/data/fonts/files")
            )
            val seenDisplayNames = HashSet<String>()
            scanDirs.forEach { dir ->
                if (dir.exists() && dir.isDirectory && dir.canRead()) {
                    val files = dir.listFiles() ?: return@forEach
                    files.sortedBy { it.name.lowercase(Locale.ROOT) }.forEach { file ->
                        if (isFontFile(file) && file.canRead() && file.length() > 1024L) {
                            val raw = file.nameWithoutExtension
                            // Filter out obscure emoji/fallback slices with huge numbers if redundant
                            if (raw.startsWith("NotoColorEmoji", ignoreCase = true) ||
                                raw.startsWith("DroidSansFallback", ignoreCase = true)
                            ) return@forEach
                            val pretty = prettifyFontName(raw)
                            val dedupKey = pretty.lowercase(Locale.ROOT)
                            if (seenDisplayNames.add(dedupKey)) {
                                val id = "sys:${file.absolutePath}"
                                results[id] = TabletFontEntry(
                                    id = id,
                                    displayName = pretty,
                                    category = TabletFontCategory.SYSTEM,
                                    filePath = file.absolutePath,
                                    fallbackFamily = guessFallback(pretty)
                                )
                            }
                        }
                    }
                }
            }

            val list = results.values.sortedWith(
                compareBy<TabletFontEntry> {
                    when (it.category) {
                        TabletFontCategory.APP -> 0
                        TabletFontCategory.CUSTOM -> 1
                        else -> 2
                    }
                }.thenBy { it.displayName.lowercase(Locale.ROOT) }
            )
            cachedList = list
            list
        }

    fun resolveFontFamily(entry: TabletFontEntry?): FontFamily {
        if (entry == null) return InterFontFamily
        return resolveFontFamily(entry.id, entry.filePath, entry.fallbackFamily)
    }

    fun resolveFontFamily(fontId: String?, fallbackFamily: DocFontFamily = DocFontFamily.SANS): FontFamily {
        if (fontId.isNullOrBlank()) return defaultFamilyFor(fallbackFamily)
        familyCache[fontId]?.let { return it }

        val entry = cachedList?.firstOrNull { it.id == fontId }
        val filePath = entry?.filePath ?: if (fontId.startsWith("sys:")) fontId.removePrefix("sys:") else null
        return resolveFontFamily(fontId, filePath, entry?.fallbackFamily ?: fallbackFamily)
    }

    private fun resolveFontFamily(fontId: String, filePath: String?, fallback: DocFontFamily): FontFamily {
        familyCache[fontId]?.let { return it }
        val resolved = when (fontId) {
            "app:inter" -> InterFontFamily
            "app:source_serif" -> SourceSerifFontFamily
            "app:jetbrains_mono" -> JetBrainsMonoFontFamily
            "generic:sans" -> FontFamily.SansSerif
            "generic:serif" -> FontFamily.Serif
            "generic:mono" -> FontFamily.Monospace
            "generic:cursive" -> FontFamily.Cursive
            "generic:casual" -> FontFamily(Typeface.create("casual", Typeface.NORMAL))
            else -> {
                if (filePath != null) {
                    runCatching {
                        val tf = Typeface.createFromFile(filePath)
                        FontFamily(tf)
                    }.getOrElse { defaultFamilyFor(fallback) }
                } else {
                    defaultFamilyFor(fallback)
                }
            }
        }
        familyCache[fontId] = resolved
        return resolved
    }

    fun getDisplayName(fontId: String?, fallback: DocFontFamily): String {
        if (fontId.isNullOrBlank()) return fallback.label.substringBefore(" ")
        cachedList?.firstOrNull { it.id == fontId }?.let { return it.displayName }
        bundledFonts.firstOrNull { it.id == fontId }?.let { return it.displayName }
        return when {
            fontId.startsWith("sys:") -> prettifyFontName(File(fontId.removePrefix("sys:")).nameWithoutExtension)
            fontId.startsWith("custom:") -> prettifyFontName(fontId.removePrefix("custom:").substringBeforeLast("."))
            else -> fallback.label.substringBefore(" ")
        }
    }

    suspend fun importFontFromUri(context: Context, uri: Uri): Result<TabletFontEntry> =
        withContext(Dispatchers.IO) {
            runCatching {
                val resolver = context.contentResolver
                var fileName = "ImportedFont_${System.currentTimeMillis()}.ttf"
                resolver.query(uri, arrayOf(OpenableColumns.DISPLAY_NAME), null, null, null)?.use { cursor ->
                    if (cursor.moveToFirst()) {
                        val idx = cursor.getColumnIndex(OpenableColumns.DISPLAY_NAME)
                        if (idx >= 0) {
                            val candidate = cursor.getString(idx)
                            if (!candidate.isNullOrBlank()) fileName = candidate.replace(Regex("[^a-zA-Z0-9._-]"), "_")
                        }
                    }
                }
                if (!fileName.lowercase(Locale.ROOT).endsWith(".ttf") && !fileName.lowercase(Locale.ROOT).endsWith(".otf")) {
                    fileName = "$fileName.ttf"
                }
                val customDir = File(context.filesDir, "custom_fonts").apply { mkdirs() }
                val dest = File(customDir, fileName)
                resolver.openInputStream(uri)?.use { input ->
                    dest.outputStream().use { output -> input.copyTo(output) }
                } ?: error("Cannot read selected font file")

                // Verify typeface loads properly
                val tf = Typeface.createFromFile(dest)
                val entry = TabletFontEntry(
                    id = "custom:${dest.name}",
                    displayName = prettifyFontName(dest.nameWithoutExtension),
                    category = TabletFontCategory.CUSTOM,
                    filePath = dest.absolutePath,
                    fallbackFamily = guessFallback(dest.nameWithoutExtension)
                )
                familyCache[entry.id] = FontFamily(tf)
                cachedList = null
                entry
            }
        }

    fun getBlockFontId(context: Context, blockId: String): String? =
        context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
            .getString("$KEY_BLOCK_PREFIX$blockId", null)

    fun setBlockFontId(context: Context, blockId: String, fontId: String) {
        context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
            .edit().putString("$KEY_BLOCK_PREFIX$blockId", fontId).apply()
    }

    fun getDocDefaultFontId(context: Context, docId: String): String? =
        context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
            .getString("$KEY_DOC_DEFAULT_PREFIX$docId", null)

    fun setDocDefaultFontId(context: Context, docId: String, fontId: String) {
        context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
            .edit().putString("$KEY_DOC_DEFAULT_PREFIX$docId", fontId).apply()
    }

    private fun isFontFile(file: File): Boolean {
        if (!file.isFile) return false
        val lower = file.name.lowercase(Locale.ROOT)
        return lower.endsWith(".ttf") || lower.endsWith(".otf") || lower.endsWith(".ttc")
    }

    private fun defaultFamilyFor(fallback: DocFontFamily): FontFamily = when (fallback) {
        DocFontFamily.SERIF -> SourceSerifFontFamily
        DocFontFamily.MONO -> JetBrainsMonoFontFamily
        DocFontFamily.SANS -> InterFontFamily
    }

    private fun guessFallback(name: String): DocFontFamily {
        val l = name.lowercase(Locale.ROOT)
        return when {
            l.contains("mono") || l.contains("code") || l.contains("courier") || l.contains("consol") -> DocFontFamily.MONO
            l.contains("serif") || l.contains("times") || l.contains("georgia") || l.contains("garamond") || l.contains("lora") -> DocFontFamily.SERIF
            else -> DocFontFamily.SANS
        }
    }

    private fun prettifyFontName(raw: String): String =
        raw.replace(Regex("[-_]+"), " ")
            .replace(Regex("([a-z])([A-Z])"), "$1 $2")
            .replace(Regex("\\s+"), " ")
            .trim()
}
