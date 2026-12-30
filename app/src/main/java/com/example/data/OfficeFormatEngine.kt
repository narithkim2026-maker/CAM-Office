package com.example.data

import android.content.Context
import android.net.Uri
import android.os.Environment
import com.example.ui.writer.MarginPreset
import com.example.ui.writer.PageOrientation
import com.example.ui.writer.PaperSizePreset
import com.example.ui.writer.RichBlockCodec
import com.example.ui.writer.WriterLayoutConfig
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.ByteArrayOutputStream
import java.io.File
import java.io.FileOutputStream
import java.io.OutputStream
import java.nio.charset.Charset
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import java.util.zip.CRC32
import java.util.zip.ZipEntry
import java.util.zip.ZipInputStream
import java.util.zip.ZipOutputStream

enum class OfficeFormatCategory(val label: String) {
    ALL("All"),
    WORD("Word"),
    TEMPLATES("Templates"),
    WEB("Web"),
    FIXED("PDF / XPS"),
    OTHER("Other")
}

/**
 * Full catalog of supported legacy & modern Microsoft Office and OpenDocument formats.
 */
enum class OfficeDocumentFormat(
    val displayName: String,
    val extension: String,
    val mimeType: String,
    val category: OfficeFormatCategory,
    val notes: String = ""
) {
    DOCX("Word Document", "docx", "application/vnd.openxmlformats-officedocument.wordprocessingml.document", OfficeFormatCategory.WORD, "Modern Open XML"),
    STRICT_DOCX("Strict Open XML Document", "docx", "application/vnd.openxmlformats-officedocument.wordprocessingml.document", OfficeFormatCategory.WORD, "ISO/IEC 29500 Strict"),
    DOCM("Word Macro-Enabled Document", "docm", "application/vnd.ms-word.document.macroEnabled.12", OfficeFormatCategory.WORD, "Macro-enabled container"),
    DOC("Word 97-2003 Document", "doc", "application/msword", OfficeFormatCategory.WORD, "Legacy Word compatible"),
    DOTX("Word Template", "dotx", "application/vnd.openxmlformats-officedocument.wordprocessingml.template", OfficeFormatCategory.TEMPLATES, "Open XML template"),
    DOTM("Word Macro-Enabled Template", "dotm", "application/vnd.ms-word.template.macroEnabled.12", OfficeFormatCategory.TEMPLATES, "Macro-enabled template"),
    DOT("Word 97-2003 Template", "dot", "application/msword", OfficeFormatCategory.TEMPLATES, "Legacy template"),
    PDF("PDF", "pdf", "application/pdf", OfficeFormatCategory.FIXED, "Portable A4 Document"),
    XPS("XPS Document", "xps", "application/oxps", OfficeFormatCategory.FIXED, "Fixed XML Paper Spec"),
    MHTML("Single File Web Page", "mhtml", "message/rfc822", OfficeFormatCategory.WEB, "MIME Web Archive (.mht/.mhtml)"),
    HTML("Web Page", "html", "text/html", OfficeFormatCategory.WEB, "Styled HTML5 (.htm/.html)"),
    HTML_FILTERED("Web Page, Filtered", "htm", "text/html", OfficeFormatCategory.WEB, "Clean minimal HTML"),
    RTF("Rich Text Format", "rtf", "application/rtf", OfficeFormatCategory.OTHER, "Formatted cross-platform"),
    TXT("Plain Text", "txt", "text/plain", OfficeFormatCategory.OTHER, "UTF-8 plain text"),
    WORD_XML("Word XML Document", "xml", "application/xml", OfficeFormatCategory.OTHER, "Flat WordprocessingML"),
    WORD_2003_XML("Word 2003 XML Document", "xml", "text/xml", OfficeFormatCategory.OTHER, "WordML 2003 schema"),
    ODT("OpenDocument Text", "odt", "application/vnd.oasis.opendocument.text", OfficeFormatCategory.OTHER, "ISO OpenDocument");

    val extLabel: String get() = "*.$extension"

    companion object {
        val supportedOpenExtensions = setOf(
            "docx", "docm", "doc", "dotx", "dotm", "dot",
            "pdf", "xps", "mht", "mhtml", "htm", "html",
            "rtf", "txt", "xml", "odt", "csv", "md", "json"
        )

        fun detectFrom(name: String, mime: String): OfficeDocumentFormat? {
            val ext = name.substringAfterLast(".", "").lowercase(Locale.ROOT)
            return when {
                ext == "docx" -> DOCX
                ext == "docm" -> DOCM
                ext == "doc" -> DOC
                ext == "dotx" -> DOTX
                ext == "dotm" -> DOTM
                ext == "dot" -> DOT
                ext == "pdf" || mime.equals("application/pdf", true) -> PDF
                ext == "xps" || mime.contains("xps", true) -> XPS
                ext == "mht" || ext == "mhtml" || mime.equals("message/rfc822", true) -> MHTML
                ext == "htm" -> HTML_FILTERED
                ext == "html" || mime.equals("text/html", true) -> HTML
                ext == "rtf" || mime.contains("rtf", true) -> RTF
                ext == "txt" || mime.equals("text/plain", true) -> TXT
                ext == "xml" || mime.contains("xml", true) -> WORD_XML
                ext == "odt" || mime.contains("opendocument.text", true) -> ODT
                else -> null
            }
        }
    }
}

/**
 * Real on-device parser & exporter for all 17 old & new Microsoft Office / OpenDocument formats.
 */
object OfficeFormatEngine {

    // ==================== IMPORT / READ ====================

    suspend fun parseDocument(context: Context, uri: Uri, file: TabletFileEntry): Result<ParsedOfficeDocument> =
        withContext(Dispatchers.IO) {
            runCatching {
                OfficeXmlParser.parseUri(context, uri, file)
            }
        }

    suspend fun extractReadableText(context: Context, uri: Uri, file: TabletFileEntry, maxChars: Int = 9500): Result<String> =
        parseDocument(context, uri, file).map { parsed ->
            parsed.blocks.joinToString("\n\n") { RichBlockCodec.extractPlainSummary(it.text) }
                .trim()
                .ifBlank { "(Empty document or unsupported embedded content)" }
                .take(maxChars)
        }

    private fun readRawBytes(context: Context, uri: Uri): ByteArray =
        context.contentResolver.openInputStream(uri)?.use { it.readBytes() }
            ?: error("Cannot open file stream")

    private fun readRawText(context: Context, uri: Uri): String =
        readRawBytes(context, uri).toString(Charsets.UTF_8)

    private fun extractZipXmlEntry(context: Context, uri: Uri, targetEntry: String): String {
        var xml = ""
        context.contentResolver.openInputStream(uri)?.use { stream ->
            ZipInputStream(stream).use { zis ->
                var entry = zis.nextEntry
                while (entry != null) {
                    if (entry.name.equals(targetEntry, ignoreCase = true)) {
                        xml = zis.bufferedReader().readText()
                        break
                    }
                    entry = zis.nextEntry
                }
            }
        } ?: error("Cannot open Office archive")
        if (xml.isBlank()) error("Could not find $targetEntry inside file")
        return stripXmlToText(xml)
    }

    private fun extractXpsText(context: Context, uri: Uri): String {
        val out = StringBuilder()
        val unicodeAttr = Regex("""UnicodeString="([^"]*)"""")
        context.contentResolver.openInputStream(uri)?.use { stream ->
            ZipInputStream(stream).use { zis ->
                var entry = zis.nextEntry
                while (entry != null) {
                    if (entry.name.endsWith(".fpage", ignoreCase = true)) {
                        val pageXml = zis.bufferedReader().readText()
                        unicodeAttr.findAll(pageXml).forEach { m ->
                            val s = decodeXmlEntities(m.groupValues[1])
                            if (s.isNotBlank()) out.appendLine(s)
                        }
                    }
                    entry = zis.nextEntry
                }
            }
        } ?: error("Cannot open XPS package")
        return out.toString()
    }

    private fun extractRtfText(bytes: ByteArray): String {
        val s = bytes.toString(Charset.forName("windows-1252"))
        val out = StringBuilder()
        var i = 0
        var depth = 0
        var skipDepth = Int.MAX_VALUE
        while (i < s.length) {
            val c = s[i]
            when (c) {
                '{' -> {
                    depth++
                    val lookAhead = s.substring(i + 1, (i + 16).coerceAtMost(s.length))
                    if (skipDepth == Int.MAX_VALUE && (
                            lookAhead.startsWith("\\fonttbl") ||
                            lookAhead.startsWith("\\colortbl") ||
                            lookAhead.startsWith("\\stylesheet") ||
                            lookAhead.startsWith("\\info") ||
                            lookAhead.startsWith("\\*")
                        )
                    ) {
                        skipDepth = depth
                    }
                    i++
                }
                '}' -> {
                    if (depth == skipDepth) skipDepth = Int.MAX_VALUE
                    depth--
                    i++
                }
                '\\' -> {
                    if (i + 1 >= s.length) break
                    val next = s[i + 1]
                    if (next == '\\' || next == '{' || next == '}') {
                        if (depth < skipDepth) out.append(next)
                        i += 2
                    } else if (next == '\'' && i + 3 < s.length) {
                        val code = s.substring(i + 2, i + 4).toIntOrNull(16)
                        if (code != null && depth < skipDepth) out.append(code.toChar())
                        i += 4
                    } else {
                        var j = i + 1
                        while (j < s.length && s[j].isLetter()) j++
                        val word = s.substring(i + 1, j)
                        var k = j
                        if (k < s.length && (s[k] == '-' || s[k].isDigit())) {
                            if (s[k] == '-') k++
                            while (k < s.length && s[k].isDigit()) k++
                        }
                        val numStr = s.substring(j, k)
                        if (k < s.length && s[k] == ' ') k++
                        if (depth < skipDepth) {
                            when (word) {
                                "par", "line" -> out.append('\n')
                                "tab" -> out.append('\t')
                                "u" -> numStr.toIntOrNull()?.let { code ->
                                    val ch = if (code < 0) code + 65536 else code
                                    out.append(ch.toChar())
                                    if (k < s.length && s[k] == '?') k++
                                }
                            }
                        }
                        i = k
                    }
                }
                '\r', '\n' -> i++
                else -> {
                    if (depth < skipDepth) out.append(c)
                    i++
                }
            }
        }
        return out.toString().replace(Regex("\n{3,}"), "\n\n")
    }

    private fun extractMhtmlText(raw: String): String {
        val htmlPart = Regex("""(?is)<html[\s\S]*?</html>""").find(raw)?.value ?: raw
        val decoded = htmlPart
            .replace("=\r\n", "")
            .replace("=\n", "")
            .replace(Regex("=([0-9A-Fa-f]{2})")) { m ->
                m.groupValues[1].toIntOrNull(16)?.toChar()?.toString() ?: m.value
            }
        return stripHtmlToText(decoded)
    }

    private fun stripHtmlToText(html: String): String {
        val cleaned = html
            .replace(Regex("(?is)<style[^>]*>.*?</style>"), "")
            .replace(Regex("(?is)<script[^>]*>.*?</script>"), "")
            .replace(Regex("(?is)<head[^>]*>.*?</head>"), "")
            .replace(Regex("(?i)<br\\s*/?>"), "\n")
            .replace(Regex("(?i)</(p|div|h[1-6]|li|tr)>"), "\n")
            .replace(Regex("<[^>]+>"), "")
        return decodeXmlEntities(cleaned).replace(Regex("[ \\t]+"), " ").replace(Regex("\n{3,}"), "\n\n")
    }

    private fun stripXmlToText(xml: String): String {
        val cleaned = xml
            .replace(Regex("</w:p>"), "\n")
            .replace(Regex("</text:p>"), "\n")
            .replace(Regex("</text:h>"), "\n")
            .replace(Regex("<w:tab/>"), "\t")
            .replace(Regex("<w:br[^>]*/>"), "\n")
            .replace(Regex("<[^>]+>"), "")
        return decodeXmlEntities(cleaned).replace(Regex("\n{3,}"), "\n\n")
    }

    /**
     * Handles legacy Word 97-2003 (.doc/.dot): supports RTF/HTML saved with .doc extension,
     * plus extracts clean readable Unicode/ASCII paragraph runs from binary OLE files.
     */
    private fun extractLegacyDocText(bytes: ByteArray): String {
        val head = bytes.take(64).toByteArray().toString(Charsets.ISO_8859_1).trimStart()
        if (head.startsWith("{\\rtf")) return extractRtfText(bytes)
        if (head.contains("<html", true) || head.contains("<!doctype", true)) return stripHtmlToText(bytes.toString(Charsets.UTF_8))

        val sb = StringBuilder()
        var current = StringBuilder()
        // Scan ASCII printable runs (filter out OLE header junk)
        for (b in bytes) {
            val ch = b.toInt() and 0xFF
            if (ch in 32..126 || ch == 9 || ch == 10 || ch == 13) {
                current.append(if (ch == 13) '\n' else ch.toChar())
            } else {
                if (current.length >= 16) {
                    val trimmed = current.toString().trim()
                    if (trimmed.count { it.isLetterOrDigit() } > trimmed.length / 2) {
                        sb.appendLine(trimmed)
                    }
                }
                current = StringBuilder()
            }
        }
        if (current.length >= 16) sb.appendLine(current.toString().trim())
        return sb.toString().replace(Regex("\n{3,}"), "\n\n")
            .ifBlank { "Binary Word 97-2003 file opened. For full layout fidelity, choose Open App." }
    }

    private fun decodeXmlEntities(s: String): String = s
        .replace("&amp;", "&")
        .replace("&lt;", "<")
        .replace("&gt;", ">")
        .replace("&quot;", "\"")
        .replace("&apos;", "'")
        .replace("&nbsp;", " ")
        .replace(Regex("&#(\\d+);")) { m -> m.groupValues[1].toIntOrNull()?.toChar()?.toString() ?: "" }

    private fun escapeXml(s: String): String = s
        .replace("&", "&amp;")
        .replace("<", "&lt;")
        .replace(">", "&gt;")
        .replace("\"", "&quot;")
        .replace("'", "&apos;")

    // ==================== EXPORT / SAVE AS ====================

    fun exportWriterDocument(
        context: Context,
        format: OfficeDocumentFormat,
        doc: OfficeDocument,
        blocks: List<WriterBlock>,
        targetUri: Uri? = null,
        headerText: String = "",
        footerText: String = ""
    ): Result<String> {
        if (format == OfficeDocumentFormat.PDF) {
            return DocumentExporter.exportWriterAsPdf(context, doc, blocks).map { it.name }
        }
        val storedHf = TabletFileLinkStore.getHeaderFooter(context, doc.id)
        val effHeader = headerText.ifBlank { storedHf.first }
        val effFooter = footerText.ifBlank { storedHf.second }
        return runCatching {
            val safeName = doc.title.replace(Regex("[^A-Za-z0-9._-]"), "_").ifBlank { "CAM_Document" }
            val fileName = "$safeName.${format.extension}"
            val out: OutputStream = if (targetUri != null) {
                val stream = runCatching { context.contentResolver.openOutputStream(targetUri, "wt") }.getOrNull()
                    ?: context.contentResolver.openOutputStream(targetUri, "w")
                    ?: context.contentResolver.openOutputStream(targetUri)
                stream ?: error("Cannot write to selected tablet file (read-only provider)")
            } else {
                val dir = context.getExternalFilesDir(Environment.DIRECTORY_DOCUMENTS) ?: context.filesDir
                dir.mkdirs()
                FileOutputStream(File(dir, fileName))
            }
            out.use { stream ->
                when (format) {
                    OfficeDocumentFormat.DOCX,
                    OfficeDocumentFormat.STRICT_DOCX,
                    OfficeDocumentFormat.DOCM,
                    OfficeDocumentFormat.DOTX,
                    OfficeDocumentFormat.DOTM -> writeOoxmlZip(stream, format, doc, blocks, effHeader, effFooter)
                    OfficeDocumentFormat.ODT -> writeOdtZip(stream, doc, blocks)
                    OfficeDocumentFormat.XPS -> writeXpsZip(stream, doc, blocks)
                    OfficeDocumentFormat.RTF -> stream.write(buildRtf(doc, blocks).toByteArray(Charsets.UTF_8))
                    OfficeDocumentFormat.TXT -> stream.write(buildPlainText(doc, blocks).toByteArray(Charsets.UTF_8))
                    OfficeDocumentFormat.HTML -> stream.write(buildHtml(doc, blocks, filtered = false, headerText = effHeader, footerText = effFooter).toByteArray(Charsets.UTF_8))
                    OfficeDocumentFormat.HTML_FILTERED -> stream.write(buildHtml(doc, blocks, filtered = true, headerText = effHeader, footerText = effFooter).toByteArray(Charsets.UTF_8))
                    OfficeDocumentFormat.MHTML -> stream.write(buildMhtml(doc, blocks).toByteArray(Charsets.UTF_8))
                    OfficeDocumentFormat.WORD_XML -> stream.write(buildWordXml(doc, blocks, legacy2003 = false).toByteArray(Charsets.UTF_8))
                    OfficeDocumentFormat.WORD_2003_XML -> stream.write(buildWordXml(doc, blocks, legacy2003 = true).toByteArray(Charsets.UTF_8))
                    OfficeDocumentFormat.DOC,
                    OfficeDocumentFormat.DOT -> stream.write(buildRtf(doc, blocks).toByteArray(Charsets.UTF_8))
                    OfficeDocumentFormat.PDF -> Unit
                }
            }
            fileName
        }
    }

    private fun plainLines(blocks: List<WriterBlock>): List<String> =
        blocks.sortedBy { it.order }
            .map { RichBlockCodec.extractPlainSummary(it.text) }
            .flatMap { it.split("\n") }

    private fun buildPlainText(doc: OfficeDocument, blocks: List<WriterBlock>): String =
        buildString {
            appendLine(doc.title)
            appendLine()
            plainLines(blocks).forEach { appendLine(it) }
        }

    private fun paperTwips(layout: WriterLayoutConfig): Triple<Int, Int, String> {
        val (baseW, baseH) = when (layout.paperSize) {
            PaperSizePreset.A4 -> 11906 to 16838
            PaperSizePreset.LETTER -> 12240 to 15840
            PaperSizePreset.LEGAL -> 12240 to 20160
            PaperSizePreset.A3 -> 16838 to 23811
            PaperSizePreset.A5 -> 8391 to 11906
            PaperSizePreset.B5 -> 9979 to 14173
            PaperSizePreset.EXECUTIVE -> 10440 to 15120
        }
        return if (layout.orientation == PageOrientation.LANDSCAPE) {
            Triple(baseH, baseW, "landscape")
        } else {
            Triple(baseW, baseH, "portrait")
        }
    }

    private fun marginTwips(layout: WriterLayoutConfig): Int = when (layout.margin) {
        MarginPreset.NARROW -> 720
        MarginPreset.WIDE -> 2160
        MarginPreset.NORMAL -> 1440
    }

    private fun wordFontName(family: DocFontFamily): String = when (family) {
        DocFontFamily.SERIF -> "Georgia"
        DocFontFamily.MONO -> "Consolas"
        DocFontFamily.SANS -> "Calibri"
    }

    private fun wordAlignAttr(align: TextAlignMode): String = when (align) {
        TextAlignMode.CENTER -> "center"
        TextAlignMode.RIGHT -> "right"
        TextAlignMode.JUSTIFY -> "both"
        TextAlignMode.LEFT -> "left"
    }

    private fun normalizeHexNoHash(raw: String, fallback: String = "0F172A"): String {
        val clean = raw.trim().removePrefix("#").uppercase(Locale.ROOT)
        return when (clean.length) {
            6 -> if (clean.all { it in "0123456789ABCDEF" }) clean else fallback
            8 -> if (clean.all { it in "0123456789ABCDEF" }) clean.substring(2) else fallback
            else -> fallback
        }
    }

    private fun buildHtml(
        doc: OfficeDocument,
        blocks: List<WriterBlock>,
        filtered: Boolean,
        headerText: String = "",
        footerText: String = ""
    ): String {
        val layout = WriterLayoutConfig.decode(doc.themeId)
        val sorted = blocks.sortedBy { it.order }
        var numberedIdx = 0
        val bodyHtml = sorted.joinToString("\n") { b ->
            val raw = RichBlockCodec.extractPlainSummary(b.text)
            if (b.text == RichBlockCodec.PAGE_BREAK) {
                return@joinToString "<div style=\"page-break-after:always;\"></div>"
            }
            if (b.type == BlockType.NUMBERED) numberedIdx++ else numberedIdx = 0
            if (b.type == BlockType.TABLE) {
                val rows = raw.lines().filter { it.isNotBlank() }
                val rowsHtml = rows.mapIndexed { rIdx, line ->
                    val cellTag = if (rIdx == 0) "th" else "td"
                    val cells = line.split("|").joinToString("") { c ->
                        val bg = if (rIdx == 0) "background:#EFF6FF;font-weight:700;" else ""
                        "<$cellTag style=\"border:1px solid #CBD5E1;padding:6px 10px;text-align:left;$bg\">${escapeXml(c.trim())}</$cellTag>"
                    }
                    "<tr>$cells</tr>"
                }.joinToString("")
                return@joinToString "<table style=\"border-collapse:collapse;width:100%;margin:8pt 0;font-size:${b.fontSize}pt;\">$rowsHtml</table>"
            }
            val alignCss = when (b.alignMode) {
                TextAlignMode.CENTER -> "center"
                TextAlignMode.RIGHT -> "right"
                TextAlignMode.JUSTIFY -> "justify"
                TextAlignMode.LEFT -> "left"
            }
            val famCss = when (b.family) {
                DocFontFamily.SERIF -> "Georgia, serif"
                DocFontFamily.MONO -> "Consolas, monospace"
                DocFontFamily.SANS -> "Calibri, 'Segoe UI', sans-serif"
            }
            val deco = buildList {
                if (b.underline) add("underline")
                if (b.strikethrough) add("line-through")
            }.joinToString(" ").ifBlank { "none" }
            val hlCss = if (b.highlightHex.isNotBlank()) "background-color:#${normalizeHexNoHash(b.highlightHex, "FFFFFF")};" else ""
            val style = "font-family:$famCss;font-size:${b.fontSize}pt;text-align:$alignCss;color:#${normalizeHexNoHash(b.textColorHex)};font-weight:${if (b.bold) "700" else "400"};font-style:${if (b.italic) "italic" else "normal"};text-decoration:$deco;$hlCss"
            val txt = if (raw.isEmpty()) "&nbsp;" else escapeXml(raw).replace("\n", "<br/>")
            when (b.type) {
                BlockType.TITLE -> "<h1 style=\"$style;margin:0 0 10pt 0;\">$txt</h1>"
                BlockType.H1 -> "<h1 style=\"$style\">$txt</h1>"
                BlockType.H2 -> "<h2 style=\"$style\">$txt</h2>"
                BlockType.H3 -> "<h3 style=\"$style\">$txt</h3>"
                BlockType.BULLET -> "<p style=\"$style;margin:2pt 0 2pt 18pt;\">&bull; $txt</p>"
                BlockType.NUMBERED -> "<p style=\"$style;margin:2pt 0 2pt 18pt;\">$numberedIdx. $txt</p>"
                BlockType.CHECKLIST -> "<p style=\"$style;margin:2pt 0 2pt 18pt;\">${if (b.checked) "&#9745;" else "&#9744;"} $txt</p>"
                BlockType.DIVIDER -> "<hr style=\"border:none;border-top:1px solid #CBD5E1;margin:10pt 0;\"/>"
                BlockType.QUOTE -> "<blockquote style=\"$style;border-left:3px solid #1E3A8A;padding-left:12px;margin:8pt 0;\">$txt</blockquote>"
                BlockType.CALLOUT -> "<div style=\"$style;background:#EFF6FF;border-left:3px solid #1E3A8A;padding:8px 12px;margin:8pt 0;\">$txt</div>"
                else -> "<p style=\"$style;margin:0 0 8pt 0;\">$txt</p>"
            }
        }
        val headerHtml = if (headerText.isNotBlank()) "<header style=\"color:#64748B;font-size:9pt;border-bottom:1px solid #E2E8F0;padding-bottom:6pt;margin-bottom:12pt;\">${escapeXml(headerText)}</header>\n" else ""
        val footerHtml = if (footerText.isNotBlank()) "\n<footer style=\"color:#64748B;font-size:9pt;border-top:1px solid #E2E8F0;padding-top:6pt;margin-top:16pt;\">${escapeXml(footerText)}</footer>" else ""
        val sizeCss = if (layout.orientation == PageOrientation.LANDSCAPE) "${layout.paperSize.label} landscape" else layout.paperSize.label
        val css = if (filtered) "" else """
            <style>
              @page { size: $sizeCss; margin: ${layout.margin.cmLabel}; }
              body { font-family: Calibri, 'Segoe UI', sans-serif; font-size: 11pt; max-width: 210mm; margin: 24px auto; padding: 24px; color: #0F172A; line-height: 1.15; }
              table { border-collapse: collapse; width: 100%; }
            </style>
        """.trimIndent()
        return """<!DOCTYPE html>
<html lang="en"><head><meta charset="UTF-8"/><title>${escapeXml(doc.title)}</title>$css</head>
<body>
$headerHtml$bodyHtml$footerHtml
</body></html>"""
    }

    private fun buildMhtml(doc: OfficeDocument, blocks: List<WriterBlock>): String {
        val boundary = "----=_CAM_OFFICE_BOUNDARY_2026"
        val dateStr = SimpleDateFormat("EEE, dd MMM yyyy HH:mm:ss Z", Locale.US).format(Date())
        val html = buildHtml(doc, blocks, filtered = false)
        return buildString {
            appendLine("MIME-Version: 1.0")
            appendLine("Date: $dateStr")
            appendLine("Subject: ${doc.title}")
            appendLine("Content-Type: multipart/related; boundary=\"$boundary\"")
            appendLine()
            appendLine("--$boundary")
            appendLine("Content-Type: text/html; charset=\"utf-8\"")
            appendLine("Content-Transfer-Encoding: 8bit")
            appendLine()
            appendLine(html)
            appendLine()
            appendLine("--$boundary--")
        }
    }

    private fun escapeRtfUnicode(text: String): String = buildString {
        text.forEach { ch ->
            when {
                ch == '\\' -> append("\\\\")
                ch == '{' -> append("\\{")
                ch == '}' -> append("\\}")
                ch == '\n' -> append("\\par ")
                ch == '\t' -> append("\\tab ")
                ch.code in 32..126 -> append(ch)
                else -> {
                    val signed = ch.code.toShort().toInt()
                    append("\\u$signed?")
                }
            }
        }
    }

    private fun buildRtf(doc: OfficeDocument, blocks: List<WriterBlock>): String = buildString {
        val layout = WriterLayoutConfig.decode(doc.themeId)
        val (wTwips, hTwips, orient) = paperTwips(layout)
        val mar = marginTwips(layout)
        val sorted = blocks.sortedBy { it.order }

        // Build deduplicated color table
        val colorList = mutableListOf<String>()
        fun colorIdx(hex: String): Int {
            if (hex.isBlank()) return 0
            val norm = normalizeHexNoHash(hex, "")
            if (norm.isBlank()) return 0
            val existing = colorList.indexOf(norm)
            return if (existing >= 0) existing + 1 else {
                colorList.add(norm)
                colorList.size
            }
        }
        sorted.forEach { b ->
            colorIdx(b.textColorHex)
            if (b.highlightHex.isNotBlank()) colorIdx(b.highlightHex)
        }

        append("{\\rtf1\\ansi\\ansicpg1252\\deff0")
        append("{\\fonttbl{\\f0\\fswiss Calibri;}{\\f1\\froman Georgia;}{\\f2\\fmodern Consolas;}}")
        append("{\\colortbl;")
        colorList.forEach { hex ->
            val r = hex.substring(0, 2).toInt(16)
            val g = hex.substring(2, 4).toInt(16)
            val b = hex.substring(4, 6).toInt(16)
            append("\\red$r\\green$g\\blue$b;")
        }
        append("}")
        append("\\paperw$wTwips\\paperh$hTwips\\margl$mar\\margr$mar\\margt$mar\\margb$mar")
        if (orient == "landscape") append("\\landscape")
        append("\\fs22\n")

        var numberedIdx = 0
        sorted.forEach { b ->
            if (b.text == RichBlockCodec.PAGE_BREAK) {
                append("\\page\n")
                return@forEach
            }
            if (b.type == BlockType.NUMBERED) numberedIdx++ else numberedIdx = 0
            val raw = RichBlockCodec.extractPlainSummary(b.text)
            if (b.type == BlockType.TABLE) {
                raw.lines().filter { it.isNotBlank() }.forEachIndexed { rIdx, line ->
                    val cols = line.split("|").map { it.trim() }
                    val colW = (wTwips - mar * 2) / cols.size.coerceAtLeast(1)
                    append("\\trowd\\trgaph108")
                    cols.indices.forEach { cIdx ->
                        append("\\cellx${(cIdx + 1) * colW}")
                    }
                    cols.forEach { cell ->
                        append("\\intbl ")
                        if (rIdx == 0) append("\\b ")
                        append(escapeRtfUnicode(cell))
                        if (rIdx == 0) append("\\b0 ")
                        append("\\cell ")
                    }
                    append("\\row\n")
                }
                return@forEach
            }
            val alignCtrl = when (b.alignMode) {
                TextAlignMode.CENTER -> "\\qc"
                TextAlignMode.RIGHT -> "\\qr"
                TextAlignMode.JUSTIFY -> "\\qj"
                TextAlignMode.LEFT -> "\\ql"
            }
            val fIdx = when (b.family) {
                DocFontFamily.SERIF -> 1
                DocFontFamily.MONO -> 2
                DocFontFamily.SANS -> 0
            }
            val sizeHalfPt = (b.fontSize * 2).toInt().coerceIn(16, 128)
            val prefix = when (b.type) {
                BlockType.BULLET -> "\\u8226? "
                BlockType.NUMBERED -> "$numberedIdx. "
                BlockType.CHECKLIST -> if (b.checked) "\\u9745? " else "\\u9744? "
                else -> ""
            }
            append("\\pard$alignCtrl\\sa120\\f$fIdx\\fs$sizeHalfPt")
            val cf = colorIdx(b.textColorHex)
            if (cf > 0) append("\\cf$cf")
            val hl = if (b.highlightHex.isNotBlank()) colorIdx(b.highlightHex) else 0
            if (hl > 0) append("\\highlight$hl")
            append(" ")
            if (b.bold) append("\\b ")
            if (b.italic) append("\\i ")
            if (b.underline) append("\\ul ")
            if (b.strikethrough) append("\\strike ")
            append(prefix)
            append(escapeRtfUnicode(raw))
            if (b.strikethrough) append("\\strike0 ")
            if (b.underline) append("\\ulnone ")
            if (b.italic) append("\\i0 ")
            if (b.bold) append("\\b0 ")
            append("\\par\n")
        }
        append("}")
    }

    private fun buildWordBodyParagraphsXml(blocks: List<WriterBlock>): String {
        var numberedIdx = 0
        return blocks.sortedBy { it.order }.joinToString("") { b ->
            if (b.text == RichBlockCodec.PAGE_BREAK) {
                return@joinToString "<w:p><w:r><w:br w:type=\"page\"/></w:r></w:p>"
            }
            if (b.type == BlockType.DIVIDER) {
                return@joinToString "<w:p><w:pPr><w:pBdr><w:bottom w:val=\"single\" w:sz=\"6\" w:space=\"1\" w:color=\"CBD5E1\"/></w:pBdr></w:pPr></w:p>"
            }
            if (b.type == BlockType.NUMBERED) numberedIdx++ else numberedIdx = 0

            val raw = RichBlockCodec.extractPlainSummary(b.text)
            if (b.type == BlockType.TABLE) {
                val rows = raw.lines().filter { it.isNotBlank() }
                val rowsXml = rows.mapIndexed { rIdx, line ->
                    val cols = line.split("|").map { it.trim() }
                    val cellsXml = cols.joinToString("") { cell ->
                        val shd = if (rIdx == 0) "<w:shd w:val=\"clear\" w:color=\"auto\" w:fill=\"EFF6FF\"/>" else ""
                        val bold = if (rIdx == 0) "<w:b/>" else ""
                        "<w:tc><w:tcPr>$shd</w:tcPr><w:p><w:r><w:rPr>$bold<w:sz w:val=\"${b.fontSize * 2}\"/><w:szCs w:val=\"${b.fontSize * 2}\"/></w:rPr><w:t xml:space=\"preserve\">${escapeXml(cell)}</w:t></w:r></w:p></w:tc>"
                    }
                    "<w:tr>$cellsXml</w:tr>"
                }.joinToString("")
                return@joinToString "<w:tbl><w:tblPr><w:tblW w:w=\"5000\" w:type=\"pct\"/><w:tblBorders>" +
                    "<w:top w:val=\"single\" w:sz=\"4\" w:color=\"CBD5E1\"/><w:left w:val=\"single\" w:sz=\"4\" w:color=\"CBD5E1\"/>" +
                    "<w:bottom w:val=\"single\" w:sz=\"4\" w:color=\"CBD5E1\"/><w:right w:val=\"single\" w:sz=\"4\" w:color=\"CBD5E1\"/>" +
                    "<w:insideH w:val=\"single\" w:sz=\"4\" w:color=\"CBD5E1\"/><w:insideV w:val=\"single\" w:sz=\"4\" w:color=\"CBD5E1\"/>" +
                    "</w:tblBorders></w:tblPr>$rowsXml</w:tbl>"
            }

            val styleId = when (b.type) {
                BlockType.TITLE -> "Title"
                BlockType.H1 -> "Heading1"
                BlockType.H2 -> "Heading2"
                BlockType.H3 -> "Heading3"
                BlockType.QUOTE -> "Quote"
                else -> null
            }
            val pPr = buildString {
                if (styleId != null) append("<w:pStyle w:val=\"$styleId\"/>")
                append("<w:jc w:val=\"${wordAlignAttr(b.alignMode)}\"/>")
                when (b.type) {
                    BlockType.TITLE -> append("<w:spacing w:before=\"0\" w:after=\"120\" w:line=\"240\" w:lineRule=\"auto\"/>")
                    BlockType.H1 -> append("<w:spacing w:before=\"240\" w:after=\"80\" w:line=\"260\" w:lineRule=\"auto\"/>")
                    BlockType.H2 -> append("<w:spacing w:before=\"160\" w:after=\"60\" w:line=\"260\" w:lineRule=\"auto\"/>")
                    BlockType.H3 -> append("<w:spacing w:before=\"120\" w:after=\"40\" w:line=\"260\" w:lineRule=\"auto\"/>")
                    else -> append("<w:spacing w:before=\"0\" w:after=\"160\" w:line=\"276\" w:lineRule=\"auto\"/>")
                }
                if (b.type == BlockType.CALLOUT) {
                    append("<w:shd w:val=\"clear\" w:color=\"auto\" w:fill=\"EFF6FF\"/>")
                    append("<w:pBdr><w:left w:val=\"single\" w:sz=\"18\" w:space=\"8\" w:color=\"1E3A8A\"/></w:pBdr>")
                } else if (b.type == BlockType.QUOTE) {
                    append("<w:pBdr><w:left w:val=\"single\" w:sz=\"12\" w:space=\"8\" w:color=\"94A3B8\"/></w:pBdr>")
                } else if (b.highlightHex.isNotBlank()) {
                    append("<w:shd w:val=\"clear\" w:color=\"auto\" w:fill=\"${normalizeHexNoHash(b.highlightHex, "FEF08A")}\"/>")
                }
            }
            val fontName = wordFontName(b.family)
            val colorHex = normalizeHexNoHash(b.textColorHex, "0F172A")
            val rPr = buildString {
                append("<w:rFonts w:ascii=\"$fontName\" w:hAnsi=\"$fontName\" w:cs=\"$fontName\"/>")
                if (b.bold) append("<w:b/><w:bCs/>") else append("<w:b w:val=\"0\"/><w:bCs w:val=\"0\"/>")
                if (b.italic) append("<w:i/><w:iCs/>") else append("<w:i w:val=\"0\"/><w:iCs w:val=\"0\"/>")
                if (b.underline) append("<w:u w:val=\"single\"/>")
                if (b.strikethrough) append("<w:strike/>")
                append("<w:color w:val=\"$colorHex\"/>")
                append("<w:sz w:val=\"${b.fontSize * 2}\"/><w:szCs w:val=\"${b.fontSize * 2}\"/>")
            }
            val prefix = when (b.type) {
                BlockType.BULLET -> "• "
                BlockType.NUMBERED -> "$numberedIdx. "
                BlockType.CHECKLIST -> if (b.checked) "☑ " else "☐ "
                else -> ""
            }
            val full = prefix + raw
            val runsXml = if (full.isEmpty()) {
                "<w:t xml:space=\"preserve\"></w:t>"
            } else {
                full.split("\n").mapIndexed { idx, line ->
                    val br = if (idx > 0) "<w:br/>" else ""
                    "$br<w:t xml:space=\"preserve\">${escapeXml(line)}</w:t>"
                }.joinToString("")
            }
            "<w:p><w:pPr>$pPr</w:pPr><w:r><w:rPr>$rPr</w:rPr>$runsXml</w:r></w:p>"
        }
    }

    private fun buildWordXml(doc: OfficeDocument, blocks: List<WriterBlock>, legacy2003: Boolean): String {
        val layout = WriterLayoutConfig.decode(doc.themeId)
        val (wTwips, hTwips, orient) = paperTwips(layout)
        val mar = marginTwips(layout)
        val ns = if (legacy2003) "http://schemas.microsoft.com/office/word/2003/wordml"
        else "http://schemas.openxmlformats.org/wordprocessingml/2006/main"
        val paras = buildWordBodyParagraphsXml(blocks)
        val sectPr = "<w:sectPr><w:pgSz w:w=\"$wTwips\" w:h=\"$hTwips\" w:orient=\"$orient\"/><w:pgMar w:top=\"$mar\" w:right=\"$mar\" w:bottom=\"$mar\" w:left=\"$mar\"/></w:sectPr>"
        return if (legacy2003) {
            """<?xml version="1.0" encoding="UTF-8" standalone="yes"?>
<?mso-application progid="Word.Document"?>
<w:wordDocument xmlns:w="$ns"><w:body>$paras$sectPr</w:body></w:wordDocument>"""
        } else {
            """<?xml version="1.0" encoding="UTF-8" standalone="yes"?>
<w:document xmlns:w="$ns"><w:body>$paras$sectPr</w:body></w:document>"""
        }
    }

    private fun writeOoxmlZip(
        out: OutputStream,
        format: OfficeDocumentFormat,
        doc: OfficeDocument,
        blocks: List<WriterBlock>,
        headerText: String = "",
        footerText: String = ""
    ) {
        val layout = WriterLayoutConfig.decode(doc.themeId)
        val (wTwips, hTwips, orient) = paperTwips(layout)
        val mar = marginTwips(layout)
        val strict = format == OfficeDocumentFormat.STRICT_DOCX
        val wNs = if (strict) "http://purl.oclc.org/ooxml/wordprocessingml/main"
        else "http://schemas.openxmlformats.org/wordprocessingml/2006/main"
        val rNs = if (strict) "http://purl.oclc.org/ooxml/officeDocument/relationships"
        else "http://schemas.openxmlformats.org/officeDocument/2006/relationships"
        val mainContentType = when (format) {
            OfficeDocumentFormat.DOCM -> "application/vnd.ms-word.document.macroEnabled.main+xml"
            OfficeDocumentFormat.DOTX -> "application/vnd.openxmlformats-officedocument.wordprocessingml.template.main+xml"
            OfficeDocumentFormat.DOTM -> "application/vnd.ms-word.template.macroEnabled.main+xml"
            else -> "application/vnd.openxmlformats-officedocument.wordprocessingml.document.main+xml"
        }
        val relType = if (strict) "http://purl.oclc.org/ooxml/officeDocument/relationships/officeDocument"
        else "http://schemas.openxmlformats.org/officeDocument/2006/relationships/officeDocument"
        val hasHeader = headerText.isNotBlank()
        val hasFooter = footerText.isNotBlank()

        val contentTypes = buildString {
            append("""<?xml version="1.0" encoding="UTF-8" standalone="yes"?>""")
            append("""<Types xmlns="http://schemas.openxmlformats.org/package/2006/content-types">""")
            append("""<Default Extension="rels" ContentType="application/vnd.openxmlformats-package.relationships+xml"/>""")
            append("""<Default Extension="xml" ContentType="application/xml"/>""")
            append("""<Override PartName="/word/document.xml" ContentType="$mainContentType"/>""")
            append("""<Override PartName="/word/styles.xml" ContentType="application/vnd.openxmlformats-officedocument.wordprocessingml.styles+xml"/>""")
            if (hasHeader) append("""<Override PartName="/word/header1.xml" ContentType="application/vnd.openxmlformats-officedocument.wordprocessingml.header+xml"/>""")
            if (hasFooter) append("""<Override PartName="/word/footer1.xml" ContentType="application/vnd.openxmlformats-officedocument.wordprocessingml.footer+xml"/>""")
            append("""</Types>""")
        }
        val rels = """<?xml version="1.0" encoding="UTF-8" standalone="yes"?>
<Relationships xmlns="http://schemas.openxmlformats.org/package/2006/relationships">
<Relationship Id="rId1" Type="$relType" Target="word/document.xml"/>
</Relationships>"""
        val docRels = buildString {
            append("""<?xml version="1.0" encoding="UTF-8" standalone="yes"?>""")
            append("""<Relationships xmlns="http://schemas.openxmlformats.org/package/2006/relationships">""")
            append("""<Relationship Id="rId1" Type="http://schemas.openxmlformats.org/officeDocument/2006/relationships/styles" Target="styles.xml"/>""")
            if (hasHeader) append("""<Relationship Id="rId2" Type="http://schemas.openxmlformats.org/officeDocument/2006/relationships/header" Target="header1.xml"/>""")
            if (hasFooter) append("""<Relationship Id="rId3" Type="http://schemas.openxmlformats.org/officeDocument/2006/relationships/footer" Target="footer1.xml"/>""")
            append("""</Relationships>""")
        }
        val stylesXml = """<?xml version="1.0" encoding="UTF-8" standalone="yes"?>
<w:styles xmlns:w="$wNs">
<w:docDefaults><w:rPrDefault><w:rPr><w:rFonts w:ascii="Calibri" w:hAnsi="Calibri" w:cs="Calibri"/><w:sz w:val="22"/><w:szCs w:val="22"/><w:color w:val="0F172A"/></w:rPr></w:rPrDefault><w:pPrDefault><w:pPr><w:spacing w:after="160" w:line="276" w:lineRule="auto"/></w:pPr></w:pPrDefault></w:docDefaults>
<w:style w:type="paragraph" w:default="1" w:styleId="Normal"><w:name w:val="Normal"/><w:rPr><w:rFonts w:ascii="Calibri" w:hAnsi="Calibri" w:cs="Calibri"/><w:sz w:val="22"/><w:szCs w:val="22"/></w:rPr></w:style>
<w:style w:type="paragraph" w:styleId="Title"><w:name w:val="Title"/><w:basedOn w:val="Normal"/><w:rPr><w:b/><w:color w:val="1E3A8A"/><w:sz w:val="48"/><w:szCs w:val="48"/></w:rPr></w:style>
<w:style w:type="paragraph" w:styleId="Heading1"><w:name w:val="heading 1"/><w:basedOn w:val="Normal"/><w:pPr><w:outlineLvl w:val="0"/></w:pPr><w:rPr><w:b/><w:color w:val="1E3A8A"/><w:sz w:val="36"/><w:szCs w:val="36"/></w:rPr></w:style>
<w:style w:type="paragraph" w:styleId="Heading2"><w:name w:val="heading 2"/><w:basedOn w:val="Normal"/><w:pPr><w:outlineLvl w:val="1"/></w:pPr><w:rPr><w:b/><w:color w:val="1E40AF"/><w:sz w:val="30"/><w:szCs w:val="30"/></w:rPr></w:style>
<w:style w:type="paragraph" w:styleId="Heading3"><w:name w:val="heading 3"/><w:basedOn w:val="Normal"/><w:pPr><w:outlineLvl w:val="2"/></w:pPr><w:rPr><w:b/><w:sz w:val="26"/><w:szCs w:val="26"/></w:rPr></w:style>
<w:style w:type="paragraph" w:styleId="Quote"><w:name w:val="Quote"/><w:basedOn w:val="Normal"/><w:rPr><w:i/><w:color w:val="475569"/></w:rPr></w:style>
</w:styles>"""

        val hfRefs = buildString {
            if (hasHeader) append("""<w:headerReference w:type="default" r:id="rId2"/>""")
            if (hasFooter) append("""<w:footerReference w:type="default" r:id="rId3"/>""")
        }
        val paras = buildWordBodyParagraphsXml(blocks)
        val documentXml = """<?xml version="1.0" encoding="UTF-8" standalone="yes"?>
<w:document xmlns:w="$wNs" xmlns:r="$rNs"><w:body>$paras<w:sectPr>$hfRefs<w:pgSz w:w="$wTwips" w:h="$hTwips" w:orient="$orient"/><w:pgMar w:top="$mar" w:right="$mar" w:bottom="$mar" w:left="$mar" w:header="720" w:footer="720"/></w:sectPr></w:body></w:document>"""

        ZipOutputStream(out).use { zos ->
            putZipText(zos, "[Content_Types].xml", contentTypes)
            putZipText(zos, "_rels/.rels", rels)
            putZipText(zos, "word/_rels/document.xml.rels", docRels)
            putZipText(zos, "word/styles.xml", stylesXml)
            if (hasHeader) {
                val hdrXml = """<?xml version="1.0" encoding="UTF-8" standalone="yes"?><w:hdr xmlns:w="$wNs"><w:p><w:r><w:rPr><w:color w:val="64748B"/><w:sz w:val="18"/></w:rPr><w:t xml:space="preserve">${escapeXml(headerText)}</w:t></w:r></w:p></w:hdr>"""
                putZipText(zos, "word/header1.xml", hdrXml)
            }
            if (hasFooter) {
                val ftrXml = """<?xml version="1.0" encoding="UTF-8" standalone="yes"?><w:ftr xmlns:w="$wNs"><w:p><w:r><w:rPr><w:color w:val="64748B"/><w:sz w:val="18"/></w:rPr><w:t xml:space="preserve">${escapeXml(footerText)}</w:t></w:r></w:p></w:ftr>"""
                putZipText(zos, "word/footer1.xml", ftrXml)
            }
            putZipText(zos, "word/document.xml", documentXml)
        }
    }

    private fun writeOdtZip(out: OutputStream, doc: OfficeDocument, blocks: List<WriterBlock>) {
        val mimetype = "application/vnd.oasis.opendocument.text".toByteArray(Charsets.US_ASCII)
        val manifest = """<?xml version="1.0" encoding="UTF-8"?>
<manifest:manifest xmlns:manifest="urn:oasis:names:tc:opendocument:xmlns:manifest:1.0" manifest:version="1.2">
<manifest:file-entry manifest:full-path="/" manifest:media-type="application/vnd.oasis.opendocument.text"/>
<manifest:file-entry manifest:full-path="content.xml" manifest:media-type="text/xml"/>
</manifest:manifest>"""
        val autoStyles = StringBuilder()
        val body = blocks.sortedBy { it.order }.mapIndexed { idx, b ->
            val raw = RichBlockCodec.extractPlainSummary(b.text)
            if (b.type == BlockType.TABLE) {
                val rowsXml = raw.lines().filter { it.isNotBlank() }.joinToString("") { line ->
                    val cells = line.split("|").joinToString("") { c ->
                        "<table:table-cell><text:p>${escapeXml(c.trim())}</text:p></table:table-cell>"
                    }
                    "<table:table-row>$cells</table:table-row>"
                }
                return@mapIndexed "<table:table>$rowsXml</table:table>"
            }
            val sName = "P$idx"
            val fw = if (b.bold) " fo:font-weight=\"bold\"" else ""
            val fs = if (b.italic) " fo:font-style=\"italic\"" else ""
            val ul = if (b.underline) " style:text-underline-style=\"solid\"" else ""
            val st = if (b.strikethrough) " style:text-line-through-style=\"solid\"" else ""
            val col = " fo:color=\"#${normalizeHexNoHash(b.textColorHex)}\""
            val bg = if (b.highlightHex.isNotBlank()) " fo:background-color=\"#${normalizeHexNoHash(b.highlightHex, "FEF08A")}\"" else ""
            val al = when (b.alignMode) {
                TextAlignMode.CENTER -> "center"
                TextAlignMode.RIGHT -> "end"
                TextAlignMode.JUSTIFY -> "justify"
                TextAlignMode.LEFT -> "start"
            }
            autoStyles.append("<style:style style:name=\"$sName\" style:family=\"paragraph\"><style:paragraph-properties fo:text-align=\"$al\"/><style:text-properties fo:font-size=\"${b.fontSize}pt\"$fw$fs$ul$st$col$bg/></style:style>")
            val t = escapeXml(raw)
            when (b.type) {
                BlockType.TITLE, BlockType.H1 -> "<text:h text:style-name=\"$sName\" text:outline-level=\"1\">$t</text:h>"
                BlockType.H2 -> "<text:h text:style-name=\"$sName\" text:outline-level=\"2\">$t</text:h>"
                BlockType.H3 -> "<text:h text:style-name=\"$sName\" text:outline-level=\"3\">$t</text:h>"
                BlockType.BULLET -> "<text:list><text:list-item><text:p text:style-name=\"$sName\">$t</text:p></text:list-item></text:list>"
                else -> "<text:p text:style-name=\"$sName\">$t</text:p>"
            }
        }.joinToString("")
        val contentXml = """<?xml version="1.0" encoding="UTF-8"?>
<office:document-content xmlns:office="urn:oasis:names:tc:opendocument:xmlns:office:1.0" xmlns:text="urn:oasis:names:tc:opendocument:xmlns:text:1.0" xmlns:table="urn:oasis:names:tc:opendocument:xmlns:table:1.0" xmlns:style="urn:oasis:names:tc:opendocument:xmlns:style:1.0" xmlns:fo="urn:oasis:names:tc:opendocument:xmlns:xsl-fo-compatible:1.0" office:version="1.2">
<office:automatic-styles>$autoStyles</office:automatic-styles>
<office:body><office:text>$body</office:text></office:body>
</office:document-content>"""

        ZipOutputStream(out).use { zos ->
            val mimeEntry = ZipEntry("mimetype").apply {
                method = ZipEntry.STORED
                size = mimetype.size.toLong()
                compressedSize = mimetype.size.toLong()
                crc = CRC32().apply { update(mimetype) }.value
            }
            zos.putNextEntry(mimeEntry)
            zos.write(mimetype)
            zos.closeEntry()
            putZipText(zos, "META-INF/manifest.xml", manifest)
            putZipText(zos, "content.xml", contentXml)
        }
    }

    private fun writeXpsZip(out: OutputStream, doc: OfficeDocument, blocks: List<WriterBlock>) {
        val contentTypes = """<?xml version="1.0" encoding="utf-8"?>
<Types xmlns="http://schemas.openxmlformats.org/package/2006/content-types">
<Default Extension="rels" ContentType="application/vnd.openxmlformats-package.relationships+xml"/>
<Default Extension="fdseq" ContentType="application/vnd.ms-package.xps-fixeddocumentsequence+xml"/>
<Default Extension="fdoc" ContentType="application/vnd.ms-package.xps-fixeddocument+xml"/>
<Default Extension="fpage" ContentType="application/vnd.ms-package.xps-fixedpage+xml"/>
</Types>"""
        val rels = """<?xml version="1.0" encoding="utf-8"?>
<Relationships xmlns="http://schemas.openxmlformats.org/package/2006/relationships">
<Relationship Id="rId1" Type="http://schemas.microsoft.com/xps/2005/06/fixedrepresentation" Target="/FixedDocumentSequence.fdseq"/>
</Relationships>"""
        val fdseq = """<FixedDocumentSequence xmlns="http://schemas.microsoft.com/xps/2005/06"><DocumentReference Source="/Documents/1/FixedDocument.fdoc"/></FixedDocumentSequence>"""
        val fdoc = """<FixedDocument xmlns="http://schemas.microsoft.com/xps/2005/06"><PageContent Source="/Documents/1/Pages/1.fpage"/></FixedDocument>"""
        var y = 80
        val glyphs = blocks.sortedBy { it.order }.flatMap { b ->
            val lines = RichBlockCodec.extractPlainSummary(b.text).split("\n")
            lines.map { line -> b to line }
        }.take(48).joinToString("\n") { (b, line) ->
            val escaped = escapeXml(line)
            val fill = "#FF${normalizeHexNoHash(b.textColorHex)}"
            val em = (b.fontSize * 1.15f).toInt().coerceIn(10, 32)
            val node = """<Glyphs OriginX="72" OriginY="$y" FontRenderingEmSize="$em" Fill="$fill" UnicodeString="$escaped"/>"""
            y += em + 8
            node
        }
        val fpage = """<FixedPage Width="793.7" Height="1122.5" xmlns="http://schemas.microsoft.com/xps/2005/06" xml:lang="en-US">$glyphs</FixedPage>"""

        ZipOutputStream(out).use { zos ->
            putZipText(zos, "[Content_Types].xml", contentTypes)
            putZipText(zos, "_rels/.rels", rels)
            putZipText(zos, "FixedDocumentSequence.fdseq", fdseq)
            putZipText(zos, "Documents/1/FixedDocument.fdoc", fdoc)
            putZipText(zos, "Documents/1/Pages/1.fpage", fpage)
        }
    }

    private fun putZipText(zos: ZipOutputStream, name: String, content: String) {
        val entry = ZipEntry(name)
        zos.putNextEntry(entry)
        zos.write(content.toByteArray(Charsets.UTF_8))
        zos.closeEntry()
    }
}
