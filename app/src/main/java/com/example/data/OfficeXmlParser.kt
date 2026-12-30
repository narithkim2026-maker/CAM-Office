package com.example.data

import android.content.Context
import android.net.Uri
import com.example.ui.writer.MarginPreset
import com.example.ui.writer.PageOrientation
import com.example.ui.writer.PaperSizePreset
import com.example.ui.writer.RichBlockCodec
import com.example.ui.writer.WriterLayoutConfig
import org.xmlpull.v1.XmlPullParser
import org.xmlpull.v1.XmlPullParserFactory
import java.io.ByteArrayInputStream
import java.io.ByteArrayOutputStream
import java.io.File
import java.io.InputStream
import java.io.StringReader
import java.nio.charset.Charset
import java.util.Locale
import java.util.UUID
import java.util.zip.ZipInputStream
import kotlin.math.abs
import kotlin.math.roundToInt

/**
 * Structured representation of an imported Word/Office/OpenDocument file
 * preserving paragraphs, headings, inline dominant formatting, alignment,
 * colors, highlights, lists, tables, page breaks, and page setup.
 */
data class ParsedOfficeDocument(
    val blocks: List<WriterBlock>,
    val themeId: String = "CLASSIC|A4|P|N|NONE",
    val pageCount: Long = 1L,
    val wordCount: Long = 0L,
    val headerText: String = "",
    val footerText: String = "",
    val formatLabel: String = "Word Document",
    val warnings: List<String> = emptyList()
)

object OfficeXmlParser {

    private const val MAX_BLOCKS = 250
    private const val MAX_BLOCK_TEXT = 9_800
    private val HEX_COLOR_REGEX = Regex("^#[0-9A-Fa-f]{6}([0-9A-Fa-f]{2})?$")

    // ==================== PUBLIC ENTRY POINTS ====================

    fun parseUri(context: Context, uri: Uri, file: TabletFileEntry): ParsedOfficeDocument {
        val bytes = context.contentResolver.openInputStream(uri)?.use { it.readBytes() }
            ?: error("Cannot open file stream")
        val mediaDir = File(context.filesDir, "imported_media").apply { mkdirs() }
        return parseBytes(bytes, file.extension, file.name, mediaDir)
    }

    fun parseBytes(
        bytes: ByteArray,
        rawExtension: String,
        fileName: String = "",
        mediaDir: File? = null
    ): ParsedOfficeDocument {
        val ext = rawExtension.lowercase(Locale.ROOT)
        val isZip = bytes.size >= 4 && bytes[0] == 'P'.code.toByte() && bytes[1] == 'K'.code.toByte()
        return when {
            ext in setOf("docx", "docm", "dotx", "dotm") || (isZip && ext in setOf("doc", "dot")) ->
                parseOoxmlPackage(bytes, ext, mediaDir)
            ext == "odt" ->
                parseOdtPackage(bytes)
            ext == "xps" ->
                parseXpsPackage(bytes)
            ext == "rtf" ->
                parseRtf(bytes)
            ext in setOf("mht", "mhtml") ->
                parseMhtml(decodeSmartText(bytes))
            ext in setOf("htm", "html") ->
                parseHtml(decodeSmartText(bytes), "Web Page")
            ext == "xml" ->
                parseFlatWordXml(decodeSmartText(bytes))
            ext in setOf("doc", "dot") ->
                parseLegacyDoc(bytes)
            else ->
                parsePlainText(decodeSmartText(bytes), ext.uppercase(Locale.ROOT).ifBlank { "Plain Text" })
        }
    }

    // ==================== SMART TEXT DECODING ====================

    private fun decodeSmartText(bytes: ByteArray): String {
        if (bytes.isEmpty()) return ""
        return when {
            bytes.size >= 3 && bytes[0] == 0xEF.toByte() && bytes[1] == 0xBB.toByte() && bytes[2] == 0xBF.toByte() ->
                String(bytes, 3, bytes.size - 3, Charsets.UTF_8)
            bytes.size >= 2 && bytes[0] == 0xFF.toByte() && bytes[1] == 0xFE.toByte() ->
                String(bytes, 2, bytes.size - 2, Charsets.UTF_16LE)
            bytes.size >= 2 && bytes[0] == 0xFE.toByte() && bytes[1] == 0xFF.toByte() ->
                String(bytes, 2, bytes.size - 2, Charsets.UTF_16BE)
            else -> String(bytes, Charsets.UTF_8)
        }
    }

    private fun newXmlParser(xml: String): XmlPullParser {
        val factory = XmlPullParserFactory.newInstance().apply {
            isNamespaceAware = true
        }
        val parser = factory.newPullParser()
        val sanitized = xml.removePrefix("\uFEFF")
        parser.setInput(StringReader(sanitized))
        return parser
    }

    private fun XmlPullParser.attrLocal(name: String): String? {
        for (i in 0 until attributeCount) {
            if (getAttributeName(i).equals(name, ignoreCase = true)) {
                return getAttributeValue(i)
            }
        }
        return null
    }

    // ==================== OOXML (.docx / Strict .docx / .docm / .dotx / .dotm) ====================

    private data class WordStyleDef(
        val id: String,
        val name: String = "",
        val basedOn: String? = null,
        val outlineLvl: Int? = null,
        val align: TextAlignMode? = null,
        val bold: Boolean? = null,
        val italic: Boolean? = null,
        val underline: Boolean? = null,
        val strikethrough: Boolean? = null,
        val fontSizePt: Int? = null,
        val fontFamily: DocFontFamily? = null,
        val textColorHex: String? = null,
        val highlightHex: String? = null,
        val numId: String? = null
    )

    private fun readZipEntries(bytes: ByteArray): Map<String, ByteArray> {
        val map = LinkedHashMap<String, ByteArray>()
        ZipInputStream(ByteArrayInputStream(bytes)).use { zis ->
            var entry = zis.nextEntry
            var totalBytes = 0L
            while (entry != null && map.size < 180 && totalBytes < 40_000_000L) {
                if (!entry.isDirectory) {
                    val norm = entry.name.replace('\\', '/').trimStart('/').lowercase(Locale.ROOT)
                    if (norm.endsWith(".xml") || norm.endsWith(".fpage") || norm.endsWith(".rels") ||
                        norm.startsWith("word/media/") || norm.startsWith("pictures/")
                    ) {
                        val bos = ByteArrayOutputStream()
                        val buf = ByteArray(4096)
                        var n = zis.read(buf)
                        while (n > 0) {
                            totalBytes += n
                            if (totalBytes > 40_000_000L) break
                            bos.write(buf, 0, n)
                            n = zis.read(buf)
                        }
                        map[norm] = bos.toByteArray()
                    }
                }
                entry = zis.nextEntry
            }
        }
        return map
    }

    private fun parseRelationships(relsXml: String): Map<String, String> {
        val rels = mutableMapOf<String, String>()
        runCatching {
            val parser = newXmlParser(relsXml)
            var event = parser.eventType
            while (event != XmlPullParser.END_DOCUMENT) {
                if (event == XmlPullParser.START_TAG && parser.name?.equals("Relationship", true) == true) {
                    val id = parser.attrLocal("Id")
                    val target = parser.attrLocal("Target")
                    if (!id.isNullOrBlank() && !target.isNullOrBlank()) {
                        rels[id] = target.replace('\\', '/')
                    }
                }
                event = parser.next()
            }
        }
        return rels
    }

    private fun parseOoxmlPackage(bytes: ByteArray, ext: String, mediaDir: File? = null): ParsedOfficeDocument {
        val entries = readZipEntries(bytes)
        val docBytes = entries["word/document.xml"]
            ?: entries.entries.firstOrNull { it.key.endsWith("/document.xml") }?.value
            ?: error("Could not find word/document.xml inside $ext file")

        val stylesXml = entries["word/styles.xml"]?.let(::decodeSmartText)
        val numberingXml = entries["word/numbering.xml"]?.let(::decodeSmartText)
        val relsXml = entries["word/_rels/document.xml.rels"]?.let(::decodeSmartText)
        val headerXml = entries.entries.firstOrNull { it.key.startsWith("word/header") && it.key.endsWith(".xml") }?.value?.let(::decodeSmartText)
        val footerXml = entries.entries.firstOrNull { it.key.startsWith("word/footer") && it.key.endsWith(".xml") }?.value?.let(::decodeSmartText)

        val styles = if (!stylesXml.isNullOrBlank()) runCatching { parseWordStyles(stylesXml) }.getOrDefault(emptyMap()) else emptyMap()
        val numbering = if (!numberingXml.isNullOrBlank()) runCatching { parseWordNumbering(numberingXml) }.getOrDefault(emptyMap()) else emptyMap()
        val rels = if (!relsXml.isNullOrBlank()) parseRelationships(relsXml) else emptyMap()
        val headerText = if (!headerXml.isNullOrBlank()) extractPlainFromOoxml(headerXml) else ""
        val footerText = if (!footerXml.isNullOrBlank()) extractPlainFromOoxml(footerXml) else ""

        // Extract embedded images referenced in word/media/* to local app storage so Writer displays them directly
        val extractedImages = mutableMapOf<String, String>()
        if (mediaDir != null && rels.isNotEmpty()) {
            val batchPrefix = UUID.randomUUID().toString().take(8)
            rels.forEach { (rId, target) ->
                val cleanTarget = target.trimStart('/').lowercase(Locale.ROOT)
                val fullKey = if (cleanTarget.startsWith("word/")) cleanTarget else "word/$cleanTarget"
                val imgBytes = entries[fullKey] ?: entries[cleanTarget]
                if (imgBytes != null && imgBytes.size in 128..8_000_000 &&
                    (fullKey.endsWith(".png") || fullKey.endsWith(".jpg") || fullKey.endsWith(".jpeg") ||
                        fullKey.endsWith(".webp") || fullKey.endsWith(".gif") || fullKey.endsWith(".bmp"))
                ) {
                    val safeName = "${batchPrefix}_${fullKey.substringAfterLast('/')}"
                    val outFile = File(mediaDir, safeName)
                    runCatching {
                        outFile.writeBytes(imgBytes)
                        extractedImages[rId] = Uri.fromFile(outFile).toString()
                    }
                }
            }
        }

        val docXml = decodeSmartText(docBytes)
        val isStrict = docXml.contains("purl.oclc.org/ooxml", ignoreCase = true)
        val formatLabel = when {
            isStrict -> "Strict Open XML (.docx)"
            ext == "docm" -> "Word Macro-Enabled (.docm)"
            ext == "dotx" -> "Word Template (.dotx)"
            ext == "dotm" -> "Word Macro Template (.dotm)"
            else -> "Word Document (.docx)"
        }
        return parseWordBodyXml(docXml, styles, numbering, headerText, footerText, formatLabel, extractedImages)
    }

    private fun parseFlatWordXml(xml: String): ParsedOfficeDocument {
        val styles = runCatching { parseWordStyles(xml) }.getOrDefault(emptyMap())
        val numbering = runCatching { parseWordNumbering(xml) }.getOrDefault(emptyMap())
        val is2003 = xml.contains("word/2003/wordml", ignoreCase = true) || xml.contains("wordDocument", ignoreCase = true)
        val label = if (is2003) "Word 2003 XML (.xml)" else "Word XML Document (.xml)"
        return if (xml.contains("<") && (xml.contains(":body") || xml.contains("<body") || xml.contains(":p"))) {
            parseWordBodyXml(xml, styles, numbering, "", "", label)
        } else {
            parsePlainText(xml, label)
        }
    }

    private fun parseWordStyles(xml: String): Map<String, WordStyleDef> {
        val raw = mutableMapOf<String, WordStyleDef>()
        var docDefaults = WordStyleDef(id = "__docDefaults__")
        var inDocDefaults = false
        val parser = newXmlParser(xml)
        var event = parser.eventType
        var current: WordStyleDef? = null
        var inRPr = false
        var inPPr = false

        while (event != XmlPullParser.END_DOCUMENT) {
            val tag = parser.name?.lowercase(Locale.ROOT) ?: ""
            when (event) {
                XmlPullParser.START_TAG -> {
                    when (tag) {
                        "docdefaults" -> inDocDefaults = true
                        "style" -> {
                            val type = parser.attrLocal("type")?.lowercase(Locale.ROOT)
                            val id = parser.attrLocal("styleId")
                            if (id != null && (type == null || type == "paragraph" || type == "character")) {
                                current = WordStyleDef(id = id)
                            }
                        }
                        "rpr" -> if (current != null || inDocDefaults) inRPr = true
                        "ppr" -> if (current != null || inDocDefaults) inPPr = true
                        "name" -> current = current?.copy(name = parser.attrLocal("val").orEmpty())
                        "basedon" -> current = current?.copy(basedOn = parser.attrLocal("val"))
                        "outlinelvl" -> if (inPPr) {
                            current = current?.copy(outlineLvl = parser.attrLocal("val")?.toIntOrNull())
                        }
                        "jc" -> if (inPPr) {
                            val al = mapWordAlign(parser.attrLocal("val"))
                            if (current != null) current = current.copy(align = al)
                            else if (inDocDefaults) docDefaults = docDefaults.copy(align = al)
                        }
                        "numid" -> if (inPPr) {
                            current = current?.copy(numId = parser.attrLocal("val"))
                        }
                        "shd" -> if (inPPr) {
                            val fill = normalizeWordColor(parser.attrLocal("fill"))
                            if (fill.isNotBlank() && fill.lowercase() != "#ffffff") {
                                current = current?.copy(highlightHex = fill)
                            }
                        }
                        "b" -> if (inRPr) {
                            val v = parseToggleAttr(parser)
                            if (current != null) current = current.copy(bold = v)
                            else if (inDocDefaults) docDefaults = docDefaults.copy(bold = v)
                        }
                        "i" -> if (inRPr) {
                            val v = parseToggleAttr(parser)
                            if (current != null) current = current.copy(italic = v)
                            else if (inDocDefaults) docDefaults = docDefaults.copy(italic = v)
                        }
                        "u" -> if (inRPr) {
                            val v = parser.attrLocal("val")?.lowercase(Locale.ROOT)
                            val flag = v != "none" && v != "false" && v != "0"
                            if (current != null) current = current.copy(underline = flag)
                            else if (inDocDefaults) docDefaults = docDefaults.copy(underline = flag)
                        }
                        "strike", "dstrike" -> if (inRPr) {
                            val v = parseToggleAttr(parser)
                            if (current != null) current = current.copy(strikethrough = v)
                            else if (inDocDefaults) docDefaults = docDefaults.copy(strikethrough = v)
                        }
                        "sz", "szcs" -> if (inRPr) {
                            val halfPt = parser.attrLocal("val")?.toIntOrNull()
                            if (halfPt != null && halfPt > 0) {
                                val pt = (halfPt / 2f).roundToInt().coerceIn(8, 64)
                                if (current != null) current = current.copy(fontSizePt = pt)
                                else if (inDocDefaults) docDefaults = docDefaults.copy(fontSizePt = pt)
                            }
                        }
                        "color" -> if (inRPr) {
                            val hex = normalizeWordColor(parser.attrLocal("val"))
                            if (hex.isNotBlank()) {
                                if (current != null) current = current.copy(textColorHex = hex)
                                else if (inDocDefaults) docDefaults = docDefaults.copy(textColorHex = hex)
                            }
                        }
                        "highlight" -> if (inRPr) {
                            val hex = mapWordHighlight(parser.attrLocal("val"))
                            if (hex.isNotBlank()) {
                                if (current != null) current = current.copy(highlightHex = hex)
                                else if (inDocDefaults) docDefaults = docDefaults.copy(highlightHex = hex)
                            }
                        }
                        "rfonts" -> if (inRPr) {
                            val fam = mapWordFontFamily(
                                parser.attrLocal("ascii") ?: parser.attrLocal("hAnsi") ?: parser.attrLocal("cs")
                            )
                            if (fam != null) {
                                if (current != null) current = current.copy(fontFamily = fam)
                                else if (inDocDefaults) docDefaults = docDefaults.copy(fontFamily = fam)
                            }
                        }
                    }
                }
                XmlPullParser.END_TAG -> {
                    when (tag) {
                        "rpr" -> inRPr = false
                        "ppr" -> inPPr = false
                        "docdefaults" -> {
                            inDocDefaults = false
                            inRPr = false
                            inPPr = false
                        }
                        "style" -> {
                            current?.let { raw[it.id] = it }
                            current = null
                            inRPr = false
                            inPPr = false
                        }
                    }
                }
            }
            event = parser.next()
        }

        fun mergeWithParent(base: WordStyleDef, parent: WordStyleDef): WordStyleDef = WordStyleDef(
            id = base.id,
            name = base.name.ifBlank { parent.name },
            basedOn = base.basedOn,
            outlineLvl = base.outlineLvl ?: parent.outlineLvl,
            align = base.align ?: parent.align,
            bold = base.bold ?: parent.bold,
            italic = base.italic ?: parent.italic,
            underline = base.underline ?: parent.underline,
            strikethrough = base.strikethrough ?: parent.strikethrough,
            fontSizePt = base.fontSizePt ?: parent.fontSizePt,
            fontFamily = base.fontFamily ?: parent.fontFamily,
            textColorHex = base.textColorHex ?: parent.textColorHex,
            highlightHex = base.highlightHex ?: parent.highlightHex,
            numId = base.numId ?: parent.numId
        )

        // Resolve inheritance chains + global docDefaults fallback
        fun resolve(id: String, depth: Int): WordStyleDef? {
            val base = raw[id] ?: return null
            val parentId = base.basedOn ?: return mergeWithParent(base, docDefaults)
            if (depth >= 6 || parentId == id) return mergeWithParent(base, docDefaults)
            val parent = resolve(parentId, depth + 1) ?: return mergeWithParent(base, docDefaults)
            return mergeWithParent(base, parent)
        }

        val resolved = raw.keys.associateWith { id -> resolve(id, 0) ?: mergeWithParent(raw[id]!!, docDefaults) }.toMutableMap()
        if (!resolved.containsKey("Normal") && resolved.values.none { it.name.equals("Normal", true) }) {
            resolved["Normal"] = docDefaults.copy(id = "Normal", name = "Normal")
        }
        return resolved
    }

    private fun parseWordNumbering(xml: String): Map<String, BlockType> {
        val abstractFmt = mutableMapOf<String, BlockType>()
        val numToAbstract = mutableMapOf<String, String>()
        val parser = newXmlParser(xml)
        var event = parser.eventType
        var currentAbstractId: String? = null
        var currentLvl: Int = 99
        var currentNumId: String? = null

        while (event != XmlPullParser.END_DOCUMENT) {
            val tag = parser.name?.lowercase(Locale.ROOT) ?: ""
            when (event) {
                XmlPullParser.START_TAG -> when (tag) {
                    "abstractnum" -> {
                        currentAbstractId = parser.attrLocal("abstractNumId")
                        currentLvl = 99
                    }
                    "lvl" -> if (currentAbstractId != null) {
                        currentLvl = parser.attrLocal("ilvl")?.toIntOrNull() ?: 0
                    }
                    "numfmt" -> if (currentAbstractId != null && currentLvl == 0) {
                        val v = parser.attrLocal("val")?.lowercase(Locale.ROOT)
                        abstractFmt[currentAbstractId] = if (v == "bullet") BlockType.BULLET else BlockType.NUMBERED
                    }
                    "num" -> currentNumId = parser.attrLocal("numId")
                    "abstractnumid" -> if (currentNumId != null) {
                        parser.attrLocal("val")?.let { numToAbstract[currentNumId] = it }
                    }
                }
                XmlPullParser.END_TAG -> when (tag) {
                    "abstractnum" -> currentAbstractId = null
                    "num" -> currentNumId = null
                }
            }
            event = parser.next()
        }

        return numToAbstract.mapNotNull { (numId, absId) ->
            abstractFmt[absId]?.let { numId to it }
        }.toMap()
    }

    private fun extractPlainFromOoxml(xml: String): String {
        val sb = StringBuilder()
        runCatching {
            val parser = newXmlParser(xml)
            var event = parser.eventType
            var inT = false
            while (event != XmlPullParser.END_DOCUMENT) {
                val tag = parser.name?.lowercase(Locale.ROOT) ?: ""
                when (event) {
                    XmlPullParser.START_TAG -> when (tag) {
                        "t" -> inT = true
                        "tab" -> sb.append(" ")
                        "br" -> sb.append(" ")
                    }
                    XmlPullParser.TEXT -> if (inT) sb.append(parser.text.orEmpty())
                    XmlPullParser.END_TAG -> when (tag) {
                        "t" -> inT = false
                        "p" -> if (sb.isNotEmpty() && !sb.endsWith(" ")) sb.append(" ")
                    }
                }
                event = parser.next()
            }
        }
        return sb.toString().replace(Regex("\\s+"), " ").trim().take(160)
    }

    private data class RunStyleState(
        var bold: Boolean? = null,
        var italic: Boolean? = null,
        var underline: Boolean? = null,
        var strikethrough: Boolean? = null,
        var fontSizePt: Int? = null,
        var fontFamily: DocFontFamily? = null,
        var textColorHex: String? = null,
        var highlightHex: String? = null
    )

    private class RunWeightAccumulator {
        var totalChars = 0
        var boldChars = 0
        var italicChars = 0
        var underlineChars = 0
        var strikeChars = 0
        val sizeWeights = mutableMapOf<Int, Int>()
        val familyWeights = mutableMapOf<DocFontFamily, Int>()
        val colorWeights = mutableMapOf<String, Int>()
        val highlightWeights = mutableMapOf<String, Int>()

        fun add(text: String, style: RunStyleState, fallback: WordStyleDef?) {
            val weight = text.count { !it.isWhitespace() }.coerceAtLeast(0)
            if (weight == 0) return
            totalChars += weight
            if (style.bold ?: fallback?.bold ?: false) boldChars += weight
            if (style.italic ?: fallback?.italic ?: false) italicChars += weight
            if (style.underline ?: fallback?.underline ?: false) underlineChars += weight
            if (style.strikethrough ?: fallback?.strikethrough ?: false) strikeChars += weight
            val sz = style.fontSizePt ?: fallback?.fontSizePt
            if (sz != null) sizeWeights[sz] = (sizeWeights[sz] ?: 0) + weight
            val fam = style.fontFamily ?: fallback?.fontFamily
            if (fam != null) familyWeights[fam] = (familyWeights[fam] ?: 0) + weight
            val col = style.textColorHex ?: fallback?.textColorHex
            if (!col.isNullOrBlank()) colorWeights[col] = (colorWeights[col] ?: 0) + weight
            val hl = style.highlightHex ?: fallback?.highlightHex
            if (!hl.isNullOrBlank()) highlightWeights[hl] = (highlightWeights[hl] ?: 0) + weight
        }
    }

    private fun parseWordBodyXml(
        xml: String,
        styles: Map<String, WordStyleDef>,
        numbering: Map<String, BlockType>,
        headerText: String,
        footerText: String,
        formatLabel: String,
        imageUriByRelId: Map<String, String> = emptyMap()
    ): ParsedOfficeDocument {
        val parser = newXmlParser(xml)
        val blocks = mutableListOf<WriterBlock>()
        val stylesLower = styles.entries.associate { it.key.lowercase(Locale.ROOT) to it.value }
        var pageBreaksSeen = 0
        var consecutiveBlanks = 0
        var inBody = false
        var tableDepth = 0
        var textBoxDepth = 0
        val textBoxBuf = StringBuilder()

        // Table state (outermost table serialized cleanly as TABLE block)
        val tableRows = mutableListOf<List<String>>()
        var currentRow = mutableListOf<String>()
        var currentCellBuf = StringBuilder()
        var currentCellGridSpan = 1

        // Paragraph state
        var inParagraph = false
        var inPPr = false
        var inRPr = false
        var inRun = false
        var inText = false
        var pStyleId: String? = null
        var pOutlineLvl: Int? = null
        var pAlign: TextAlignMode? = null
        var pNumId: String? = null
        var pShading: String? = null
        var pRunDefault = RunStyleState()
        var pDefaultStyle = stylesLower["normal"] ?: styles.values.firstOrNull { it.name.equals("Normal", true) }
        var pTextBuf = StringBuilder()
        var pAcc = RunWeightAccumulator()
        var runStyle = RunStyleState()
        var runTextBuf = StringBuilder()

        // Page setup state
        var paperSize = PaperSizePreset.A4
        var orientation = PageOrientation.PORTRAIT
        var margin = MarginPreset.NORMAL

        fun flushRun() {
            val txt = runTextBuf.toString()
            if (txt.isNotEmpty()) {
                if (tableDepth > 0) {
                    currentCellBuf.append(txt)
                } else {
                    pTextBuf.append(txt)
                    val effStyle = pStyleId?.lowercase(Locale.ROOT)?.let { stylesLower[it] } ?: pDefaultStyle
                    val merged = RunStyleState(
                        bold = runStyle.bold ?: pRunDefault.bold,
                        italic = runStyle.italic ?: pRunDefault.italic,
                        underline = runStyle.underline ?: pRunDefault.underline,
                        strikethrough = runStyle.strikethrough ?: pRunDefault.strikethrough,
                        fontSizePt = runStyle.fontSizePt ?: pRunDefault.fontSizePt,
                        fontFamily = runStyle.fontFamily ?: pRunDefault.fontFamily,
                        textColorHex = runStyle.textColorHex ?: pRunDefault.textColorHex,
                        highlightHex = runStyle.highlightHex ?: pRunDefault.highlightHex
                    )
                    pAcc.add(txt, merged, effStyle)
                }
            }
            runTextBuf = StringBuilder()
        }

        fun flushParagraph() {
            flushRun()
            if (tableDepth > 0) {
                if (currentCellBuf.isNotEmpty() && !currentCellBuf.endsWith(" ") && !currentCellBuf.endsWith("\n")) {
                    currentCellBuf.append(" ")
                }
                return
            }

            val raw = pTextBuf.toString().trim('\r', '\n').trimEnd()
            val styleDef = pStyleId?.lowercase(Locale.ROOT)?.let { stylesLower[it] } ?: pDefaultStyle
            if (raw.isBlank()) {
                // Preserve intentional blank spacing lines (Enter, Enter) matching Word desktop
                if (blocks.isNotEmpty() && consecutiveBlanks < 4 && blocks.size < MAX_BLOCKS) {
                    consecutiveBlanks++
                    val align = pAlign ?: styleDef?.align ?: TextAlignMode.LEFT
                    val sz = pRunDefault.fontSizePt ?: styleDef?.fontSizePt ?: 11
                    val fam = pRunDefault.fontFamily ?: styleDef?.fontFamily ?: DocFontFamily.SANS
                    blocks.add(
                        WriterBlock(
                            blockType = BlockType.PARAGRAPH.name,
                            text = "",
                            fontSize = sz.toLong(),
                            fontFamily = fam.name,
                            align = align.name,
                            highlightHex = pShading.orEmpty()
                        )
                    )
                }
                return
            }
            consecutiveBlanks = 0
            val styleKey = "${styleDef?.id.orEmpty()} ${styleDef?.name.orEmpty()}".lowercase(Locale.ROOT)
            val outline = pOutlineLvl ?: styleDef?.outlineLvl
            val resolvedNumId = pNumId ?: styleDef?.numId

            val blockType = when {
                styleKey.contains("title") && !styleKey.contains("subtitle") -> BlockType.TITLE
                outline == 0 || styleKey.contains("heading 1") || styleKey.contains("heading1") || styleKey.trim() == "h1" -> BlockType.H1
                outline == 1 || styleKey.contains("heading 2") || styleKey.contains("heading2") || styleKey.trim() == "h2" -> BlockType.H2
                outline != null && outline >= 2 || styleKey.contains("heading 3") || styleKey.contains("heading3") || styleKey.contains("heading 4") -> BlockType.H3
                styleKey.contains("subtitle") -> BlockType.H2
                styleKey.contains("quote") -> BlockType.QUOTE
                resolvedNumId != null && resolvedNumId != "0" -> numbering[resolvedNumId] ?: BlockType.BULLET
                styleKey.contains("list bullet") -> BlockType.BULLET
                styleKey.contains("list number") -> BlockType.NUMBERED
                styleKey.contains("list paragraph") -> BlockType.BULLET
                else -> BlockType.PARAGRAPH
            }

            val defaultSize = when (blockType) {
                BlockType.TITLE -> 24
                BlockType.H1 -> 18
                BlockType.H2 -> 15
                BlockType.H3 -> 13
                else -> 11
            }
            val isHeading = blockType in listOf(BlockType.TITLE, BlockType.H1, BlockType.H2, BlockType.H3)

            val dominantBold = if (pAcc.totalChars > 0) pAcc.boldChars * 2 >= pAcc.totalChars
            else (styleDef?.bold ?: isHeading)
            val dominantItalic = if (pAcc.totalChars > 0) pAcc.italicChars * 2 >= pAcc.totalChars
            else (styleDef?.italic ?: (blockType == BlockType.QUOTE))
            val dominantUnderline = pAcc.totalChars > 0 && pAcc.underlineChars * 2 >= pAcc.totalChars
            val dominantStrike = pAcc.totalChars > 0 && pAcc.strikeChars * 2 >= pAcc.totalChars
            val dominantSize = pAcc.sizeWeights.maxByOrNull { it.value }?.key
                ?: styleDef?.fontSizePt
                ?: defaultSize
            val dominantFamily = pAcc.familyWeights.maxByOrNull { it.value }?.key
                ?: styleDef?.fontFamily
                ?: if (blockType == BlockType.QUOTE) DocFontFamily.SERIF else DocFontFamily.SANS
            val dominantColor = pAcc.colorWeights.maxByOrNull { it.value }?.key
                ?: styleDef?.textColorHex
                ?: if (blockType == BlockType.H1 || blockType == BlockType.TITLE) "#1E3A8A" else "#0F172A"
            val dominantHighlight = pAcc.highlightWeights.maxByOrNull { it.value }?.key
                ?: pShading
                ?: styleDef?.highlightHex
                ?: ""

            val align = pAlign ?: styleDef?.align ?: TextAlignMode.LEFT

            addChunkedBlocks(
                target = blocks,
                rawText = raw,
                template = WriterBlock(
                    blockType = blockType.name,
                    bold = dominantBold,
                    italic = dominantItalic,
                    underline = dominantUnderline,
                    strikethrough = dominantStrike,
                    fontSize = dominantSize.toLong(),
                    fontFamily = dominantFamily.name,
                    align = align.name,
                    textColorHex = dominantColor,
                    highlightHex = dominantHighlight
                )
            )
        }

        var event = parser.eventType
        while (event != XmlPullParser.END_DOCUMENT) {
            val tag = parser.name?.lowercase(Locale.ROOT) ?: ""
            when (event) {
                XmlPullParser.START_TAG -> {
                    when (tag) {
                        "body" -> inBody = true
                        "tbl" -> if (inBody) {
                            tableDepth++
                            if (tableDepth == 1) tableRows.clear()
                        }
                        "tr" -> if (tableDepth == 1) currentRow = mutableListOf()
                        "tc" -> if (tableDepth == 1) {
                            currentCellBuf = StringBuilder()
                            currentCellGridSpan = 1
                        }
                        "gridspan" -> if (tableDepth == 1) {
                            currentCellGridSpan = parser.attrLocal("val")?.toIntOrNull()?.coerceIn(1, 12) ?: 1
                        }
                        "txbxcontent" -> {
                            textBoxDepth++
                            if (textBoxDepth == 1) textBoxBuf.setLength(0)
                        }
                        "blip" -> if (inBody) {
                            val rId = parser.attrLocal("embed") ?: parser.attrLocal("link")
                            val uriStr = rId?.let { imageUriByRelId[it] }
                            if (!uriStr.isNullOrBlank() && blocks.size < MAX_BLOCKS) {
                                blocks.add(
                                    WriterBlock(
                                        blockType = BlockType.PARAGRAPH.name,
                                        text = RichBlockCodec.picture(uriStr, "Embedded Image"),
                                        fontSize = 11L
                                    )
                                )
                            }
                        }
                        "imagedata" -> if (inBody) {
                            val rId = parser.attrLocal("id")
                            val uriStr = rId?.let { imageUriByRelId[it] }
                            if (!uriStr.isNullOrBlank() && blocks.size < MAX_BLOCKS) {
                                blocks.add(
                                    WriterBlock(
                                        blockType = BlockType.PARAGRAPH.name,
                                        text = RichBlockCodec.picture(uriStr, "Embedded Image"),
                                        fontSize = 11L
                                    )
                                )
                            }
                        }
                        "p" -> if (inBody && textBoxDepth == 0) {
                            inParagraph = true
                            pStyleId = null
                            pOutlineLvl = null
                            pAlign = null
                            pNumId = null
                            pShading = null
                            pRunDefault = RunStyleState()
                            pTextBuf = StringBuilder()
                            pAcc = RunWeightAccumulator()
                        }
                        "ppr" -> if (inParagraph) inPPr = true
                        "pstyle" -> if (inPPr) pStyleId = parser.attrLocal("val")
                        "outlinelvl" -> if (inPPr) pOutlineLvl = parser.attrLocal("val")?.toIntOrNull()
                        "jc" -> if (inPPr) pAlign = mapWordAlign(parser.attrLocal("val"))
                        "numid" -> if (inPPr) pNumId = parser.attrLocal("val")
                        "shd" -> if (inPPr && !inRPr) {
                            val fill = normalizeWordColor(parser.attrLocal("fill"))
                            if (fill.isNotBlank() && !fill.equals("#FFFFFF", true)) pShading = fill
                        }
                        "r" -> if (inParagraph) {
                            inRun = true
                            runStyle = RunStyleState()
                        }
                        "rpr" -> if (inParagraph) inRPr = true
                        "b" -> if (inRPr) {
                            val v = parseToggleAttr(parser)
                            if (inRun) runStyle.bold = v else pRunDefault.bold = v
                        }
                        "i" -> if (inRPr) {
                            val v = parseToggleAttr(parser)
                            if (inRun) runStyle.italic = v else pRunDefault.italic = v
                        }
                        "u" -> if (inRPr) {
                            val uVal = parser.attrLocal("val")?.lowercase(Locale.ROOT)
                            val v = uVal != "none" && uVal != "false" && uVal != "0"
                            if (inRun) runStyle.underline = v else pRunDefault.underline = v
                        }
                        "strike", "dstrike" -> if (inRPr) {
                            val v = parseToggleAttr(parser)
                            if (inRun) runStyle.strikethrough = v else pRunDefault.strikethrough = v
                        }
                        "sz", "szcs" -> if (inRPr) {
                            val hp = parser.attrLocal("val")?.toIntOrNull()
                            if (hp != null && hp > 0) {
                                val pt = (hp / 2f).roundToInt().coerceIn(8, 64)
                                if (inRun) runStyle.fontSizePt = pt else pRunDefault.fontSizePt = pt
                            }
                        }
                        "color" -> if (inRPr) {
                            val hex = normalizeWordColor(parser.attrLocal("val"))
                            if (hex.isNotBlank()) {
                                if (inRun) runStyle.textColorHex = hex else pRunDefault.textColorHex = hex
                            }
                        }
                        "highlight" -> if (inRPr) {
                            val hex = mapWordHighlight(parser.attrLocal("val"))
                            if (hex.isNotBlank()) {
                                if (inRun) runStyle.highlightHex = hex else pRunDefault.highlightHex = hex
                            }
                        }
                        "rfonts" -> if (inRPr) {
                            val fam = mapWordFontFamily(
                                parser.attrLocal("ascii") ?: parser.attrLocal("hAnsi") ?: parser.attrLocal("cs")
                            )
                            if (fam != null) {
                                if (inRun) runStyle.fontFamily = fam else pRunDefault.fontFamily = fam
                            }
                        }
                        "t" -> if (inParagraph || textBoxDepth > 0) inText = true
                        "tab" -> if (textBoxDepth > 0) textBoxBuf.append(" ") else if (inParagraph) runTextBuf.append("\t")
                        "nobreakhyphen" -> if (textBoxDepth > 0) textBoxBuf.append("-") else if (inParagraph) runTextBuf.append("-")
                        "cr" -> if (textBoxDepth > 0) textBoxBuf.append("\n") else if (inParagraph) runTextBuf.append("\n")
                        "br" -> if (inParagraph) {
                            val brType = parser.attrLocal("type")?.lowercase(Locale.ROOT)
                            if (brType == "page" && tableDepth == 0) {
                                flushParagraph()
                                pTextBuf = StringBuilder()
                                pAcc = RunWeightAccumulator()
                                pageBreaksSeen++
                                if (blocks.size < MAX_BLOCKS) {
                                    blocks.add(
                                        WriterBlock(
                                            blockType = BlockType.PARAGRAPH.name,
                                            text = RichBlockCodec.PAGE_BREAK,
                                            fontSize = 11L
                                        )
                                    )
                                }
                            } else {
                                runTextBuf.append("\n")
                            }
                        }
                        "lastrenderedpagebreak" -> pageBreaksSeen++
                        "pgsz" -> {
                            val w = parser.attrLocal("w")?.toIntOrNull()
                            val h = parser.attrLocal("h")?.toIntOrNull()
                            val orientAttr = parser.attrLocal("orient")?.lowercase(Locale.ROOT)
                            if (w != null && h != null && w > 0 && h > 0) {
                                orientation = if (orientAttr == "landscape" || w > h) {
                                    PageOrientation.LANDSCAPE
                                } else {
                                    PageOrientation.PORTRAIT
                                }
                                paperSize = detectPaperSize(w, h)
                            }
                        }
                        "pgmar" -> {
                            val left = parser.attrLocal("left")?.toIntOrNull()
                            if (left != null && left > 0) {
                                margin = when {
                                    left <= 950 -> MarginPreset.NARROW
                                    left >= 1800 -> MarginPreset.WIDE
                                    else -> MarginPreset.NORMAL
                                }
                            }
                        }
                    }
                }
                XmlPullParser.TEXT -> {
                    if (inText) {
                        if (textBoxDepth > 0) textBoxBuf.append(parser.text.orEmpty())
                        else runTextBuf.append(parser.text.orEmpty())
                    }
                }
                XmlPullParser.END_TAG -> {
                    when (tag) {
                        "t" -> inText = false
                        "txbxcontent" -> if (textBoxDepth > 0) {
                            textBoxDepth--
                            if (textBoxDepth == 0) {
                                val boxText = textBoxBuf.toString().trim()
                                if (boxText.isNotBlank() && blocks.size < MAX_BLOCKS) {
                                    blocks.add(
                                        WriterBlock(
                                            blockType = BlockType.PARAGRAPH.name,
                                            text = RichBlockCodec.textBox("CARD", boxText.take(900)),
                                            fontSize = 11L
                                        )
                                    )
                                }
                                textBoxBuf.setLength(0)
                            }
                        }
                        "rpr" -> inRPr = false
                        "r" -> {
                            flushRun()
                            inRun = false
                        }
                        "ppr" -> inPPr = false
                        "p" -> if (textBoxDepth > 0) {
                            if (textBoxBuf.isNotEmpty() && !textBoxBuf.endsWith("\n")) textBoxBuf.append("\n")
                        } else if (inParagraph) {
                            flushParagraph()
                            inParagraph = false
                        }
                        "tc" -> if (tableDepth == 1) {
                            val cellText = currentCellBuf.toString()
                                .replace("|", "/")
                                .replace(Regex("[ \\t\\r\\n]+"), " ")
                                .trim()
                            currentRow.add(cellText)
                            repeat((currentCellGridSpan - 1).coerceAtLeast(0)) {
                                currentRow.add("")
                            }
                        } else if (tableDepth > 1) {
                            currentCellBuf.append(" ")
                        }
                        "tr" -> if (tableDepth == 1 && currentRow.any { it.isNotBlank() }) {
                            tableRows.add(currentRow.toList())
                        }
                        "tbl" -> if (inBody && tableDepth > 0) {
                            if (tableDepth == 1 && tableRows.isNotEmpty()) {
                                val maxCols = tableRows.maxOfOrNull { it.size }?.coerceAtLeast(1) ?: 1
                                val formattedTable = tableRows.joinToString("\n") { row ->
                                    val padded = (0 until maxCols).map { idx -> row.getOrElse(idx) { "" } }
                                    padded.joinToString(" | ")
                                }
                                addChunkedBlocks(
                                    target = blocks,
                                    rawText = formattedTable,
                                    template = WriterBlock(
                                        blockType = BlockType.TABLE.name,
                                        fontSize = 11L,
                                        fontFamily = DocFontFamily.SANS.name,
                                        align = TextAlignMode.LEFT.name,
                                        textColorHex = "#0F172A"
                                    )
                                )
                            }
                            tableDepth--
                        }
                        "body" -> inBody = false
                    }
                }
            }
            event = parser.next()
        }

        val layoutTheme = WriterLayoutConfig(
            themeId = "CLASSIC",
            paperSize = paperSize,
            orientation = orientation,
            margin = margin
        ).encode()

        return finalizeDocument(blocks, layoutTheme, pageBreaksSeen, headerText, footerText, formatLabel)
    }

    // ==================== OPENDOCUMENT (.odt) ====================

    private fun parseOdtPackage(bytes: ByteArray): ParsedOfficeDocument {
        val entries = readZipEntries(bytes)
        val contentBytes = entries["content.xml"] ?: error("Missing content.xml in ODT archive")
        val contentXml = decodeSmartText(contentBytes)
        val parser = newXmlParser(contentXml)

        val blocks = mutableListOf<WriterBlock>()
        val styleProps = mutableMapOf<String, WordStyleDef>()
        var currentStyle: WordStyleDef? = null
        var inTable = false
        val tableRows = mutableListOf<List<String>>()
        var currentRow = mutableListOf<String>()
        var currentCellBuf = StringBuilder()

        var listDepth = 0
        var inHeadingLevel = 0
        var inPara = false
        var activeStyleName: String? = null
        var buf = StringBuilder()
        var event = parser.eventType

        while (event != XmlPullParser.END_DOCUMENT) {
            val tag = parser.name?.lowercase(Locale.ROOT) ?: ""
            when (event) {
                XmlPullParser.START_TAG -> when (tag) {
                    "style" -> {
                        val nm = parser.attrLocal("name")
                        if (nm != null) currentStyle = WordStyleDef(id = nm, name = nm)
                    }
                    "text-properties" -> currentStyle?.let { st ->
                        val bold = parser.attrLocal("font-weight")?.equals("bold", true)
                        val italic = parser.attrLocal("font-style")?.equals("italic", true)
                        val sz = parser.attrLocal("font-size")?.removeSuffix("pt")?.toFloatOrNull()?.roundToInt()
                        val col = normalizeWordColor(parser.attrLocal("color"))
                        val bg = normalizeWordColor(parser.attrLocal("background-color"))
                        val fam = mapWordFontFamily(parser.attrLocal("font-name") ?: parser.attrLocal("font-family"))
                        val under = parser.attrLocal("text-underline-style")?.let { it != "none" }
                        val strike = parser.attrLocal("text-line-through-style")?.let { it != "none" }
                        currentStyle = st.copy(
                            bold = bold ?: st.bold,
                            italic = italic ?: st.italic,
                            fontSizePt = sz ?: st.fontSizePt,
                            textColorHex = col.ifBlank { null } ?: st.textColorHex,
                            highlightHex = bg.ifBlank { null } ?: st.highlightHex,
                            fontFamily = fam ?: st.fontFamily,
                            underline = under ?: st.underline,
                            strikethrough = strike ?: st.strikethrough
                        )
                    }
                    "paragraph-properties" -> currentStyle?.let { st ->
                        val al = mapWordAlign(parser.attrLocal("text-align"))
                        currentStyle = st.copy(align = al ?: st.align)
                    }
                    "list" -> listDepth++
                    "table" -> {
                        inTable = true
                        tableRows.clear()
                    }
                    "table-row" -> if (inTable) currentRow = mutableListOf()
                    "table-cell" -> if (inTable) currentCellBuf = StringBuilder()
                    "h" -> {
                        inPara = true
                        inHeadingLevel = parser.attrLocal("outline-level")?.toIntOrNull()?.coerceIn(1, 3) ?: 1
                        activeStyleName = parser.attrLocal("style-name")
                        buf = StringBuilder()
                    }
                    "p" -> {
                        inPara = true
                        inHeadingLevel = 0
                        activeStyleName = parser.attrLocal("style-name")
                        buf = StringBuilder()
                    }
                    "s" -> {
                        val c = parser.attrLocal("c")?.toIntOrNull()?.coerceIn(1, 8) ?: 1
                        if (inTable) currentCellBuf.append(" ".repeat(c)) else if (inPara) buf.append(" ".repeat(c))
                    }
                    "tab" -> if (inTable) currentCellBuf.append("\t") else if (inPara) buf.append("\t")
                    "line-break" -> if (inTable) currentCellBuf.append(" ") else if (inPara) buf.append("\n")
                }
                XmlPullParser.TEXT -> if (inPara) {
                    val txt = parser.text.orEmpty()
                    if (inTable) currentCellBuf.append(txt) else buf.append(txt)
                }
                XmlPullParser.END_TAG -> when (tag) {
                    "style" -> {
                        currentStyle?.let { styleProps[it.id] = it }
                        currentStyle = null
                    }
                    "list" -> listDepth = (listDepth - 1).coerceAtLeast(0)
                    "h", "p" -> {
                        if (!inTable) {
                            val txt = buf.toString().trim()
                            if (txt.isNotBlank()) {
                                val st = activeStyleName?.let { styleProps[it] }
                                val bType = when {
                                    inHeadingLevel == 1 -> BlockType.H1
                                    inHeadingLevel == 2 -> BlockType.H2
                                    inHeadingLevel >= 3 -> BlockType.H3
                                    listDepth > 0 -> BlockType.BULLET
                                    else -> BlockType.PARAGRAPH
                                }
                                val defSize = when (bType) {
                                    BlockType.H1 -> 18L
                                    BlockType.H2 -> 15L
                                    BlockType.H3 -> 13L
                                    else -> 12L
                                }
                                addChunkedBlocks(
                                    blocks,
                                    txt,
                                    WriterBlock(
                                        blockType = bType.name,
                                        bold = st?.bold ?: (inHeadingLevel > 0),
                                        italic = st?.italic ?: false,
                                        underline = st?.underline ?: false,
                                        strikethrough = st?.strikethrough ?: false,
                                        fontSize = st?.fontSizePt?.toLong() ?: defSize,
                                        fontFamily = (st?.fontFamily ?: DocFontFamily.SANS).name,
                                        align = (st?.align ?: TextAlignMode.LEFT).name,
                                        textColorHex = st?.textColorHex ?: if (bType == BlockType.H1) "#1E3A8A" else "#0F172A",
                                        highlightHex = st?.highlightHex ?: ""
                                    )
                                )
                            }
                        } else if (currentCellBuf.isNotEmpty() && !currentCellBuf.endsWith(" ")) {
                            currentCellBuf.append(" ")
                        }
                        inPara = false
                        inHeadingLevel = 0
                    }
                    "table-cell" -> if (inTable) {
                        currentRow.add(currentCellBuf.toString().replace("|", "/").trim())
                    }
                    "table-row" -> if (inTable && currentRow.any { it.isNotBlank() }) {
                        tableRows.add(currentRow.toList())
                    }
                    "table" -> if (inTable) {
                        if (tableRows.isNotEmpty()) {
                            val maxCols = tableRows.maxOfOrNull { it.size }?.coerceAtLeast(1) ?: 1
                            val tbl = tableRows.joinToString("\n") { r ->
                                (0 until maxCols).joinToString(" | ") { r.getOrElse(it) { "" } }
                            }
                            addChunkedBlocks(blocks, tbl, WriterBlock(blockType = BlockType.TABLE.name, fontSize = 11L))
                        }
                        inTable = false
                    }
                }
            }
            event = parser.next()
        }

        return finalizeDocument(blocks, "CLASSIC|A4|P|N|NONE", 0, "", "", "OpenDocument Text (.odt)")
    }

    // ==================== RTF (.rtf) ====================

    private data class RtfState(
        var bold: Boolean = false,
        var italic: Boolean = false,
        var underline: Boolean = false,
        var strike: Boolean = false,
        var fontSizePt: Int = 12,
        var colorIndex: Int = 0,
        var highlightIndex: Int = 0,
        var fontIndex: Int = 0,
        var align: TextAlignMode = TextAlignMode.LEFT,
        var skip: Boolean = false
    )

    private fun parseRtf(bytes: ByteArray): ParsedOfficeDocument {
        val s = bytes.toString(Charset.forName("windows-1252"))
        val colors = parseRtfColorTable(s)
        val fonts = parseRtfFontTable(s)
        val blocks = mutableListOf<WriterBlock>()
        val stack = ArrayDeque<RtfState>()
        var state = RtfState()
        var pBuf = StringBuilder()
        var pAcc = RunWeightAccumulator()
        var pAlign = TextAlignMode.LEFT
        var pageBreaks = 0

        fun emitParagraph() {
            val txt = pBuf.toString().trim('\r', '\n').trimEnd()
            if (txt.isNotBlank()) {
                val sz = pAcc.sizeWeights.maxByOrNull { it.value }?.key ?: state.fontSizePt
                val isHeading = sz >= 16
                val bType = when {
                    sz >= 22 -> BlockType.TITLE
                    sz >= 17 -> BlockType.H1
                    sz >= 15 -> BlockType.H2
                    else -> BlockType.PARAGRAPH
                }
                addChunkedBlocks(
                    blocks,
                    txt,
                    WriterBlock(
                        blockType = bType.name,
                        bold = if (pAcc.totalChars > 0) pAcc.boldChars * 2 >= pAcc.totalChars else isHeading,
                        italic = pAcc.totalChars > 0 && pAcc.italicChars * 2 >= pAcc.totalChars,
                        underline = pAcc.totalChars > 0 && pAcc.underlineChars * 2 >= pAcc.totalChars,
                        strikethrough = pAcc.totalChars > 0 && pAcc.strikeChars * 2 >= pAcc.totalChars,
                        fontSize = sz.toLong(),
                        fontFamily = (pAcc.familyWeights.maxByOrNull { it.value }?.key ?: DocFontFamily.SANS).name,
                        align = pAlign.name,
                        textColorHex = pAcc.colorWeights.maxByOrNull { it.value }?.key ?: "#0F172A",
                        highlightHex = pAcc.highlightWeights.maxByOrNull { it.value }?.key ?: ""
                    )
                )
            }
            pBuf = StringBuilder()
            pAcc = RunWeightAccumulator()
        }

        fun appendChar(ch: Char) {
            if (state.skip) return
            pBuf.append(ch)
            pAcc.add(
                ch.toString(),
                RunStyleState(
                    bold = state.bold,
                    italic = state.italic,
                    underline = state.underline,
                    strikethrough = state.strike,
                    fontSizePt = state.fontSizePt,
                    fontFamily = fonts[state.fontIndex] ?: DocFontFamily.SANS,
                    textColorHex = colors.getOrNull(state.colorIndex),
                    highlightHex = if (state.highlightIndex > 0) colors.getOrNull(state.highlightIndex) else null
                ),
                null
            )
        }

        var i = 0
        while (i < s.length) {
            when (val c = s[i]) {
                '{' -> {
                    stack.addLast(state.copy())
                    val ahead = s.substring(i + 1, (i + 18).coerceAtMost(s.length))
                    if (ahead.startsWith("\\fonttbl") || ahead.startsWith("\\colortbl") ||
                        ahead.startsWith("\\stylesheet") || ahead.startsWith("\\info") ||
                        ahead.startsWith("\\header") || ahead.startsWith("\\footer") ||
                        ahead.startsWith("\\pict") || ahead.startsWith("\\*")
                    ) {
                        state.skip = true
                    }
                    i++
                }
                '}' -> {
                    if (stack.isNotEmpty()) state = stack.removeLast()
                    i++
                }
                '\\' -> {
                    if (i + 1 >= s.length) break
                    val next = s[i + 1]
                    if (next == '\\' || next == '{' || next == '}') {
                        appendChar(next)
                        i += 2
                    } else if (next == '\'' && i + 3 < s.length) {
                        val code = s.substring(i + 2, i + 4).toIntOrNull(16)
                        if (code != null) appendChar(code.toChar())
                        i += 4
                    } else if (next == '~') {
                        appendChar(' ')
                        i += 2
                    } else {
                        var j = i + 1
                        while (j < s.length && s[j].isLetter()) j++
                        val word = s.substring(i + 1, j)
                        var k = j
                        if (k < s.length && (s[k] == '-' || s[k].isDigit())) {
                            if (s[k] == '-') k++
                            while (k < s.length && s[k].isDigit()) k++
                        }
                        val num = s.substring(j, k).toIntOrNull()
                        if (k < s.length && s[k] == ' ') k++
                        if (!state.skip) {
                            when (word) {
                                "par", "row" -> emitParagraph()
                                "line" -> pBuf.append('\n')
                                "tab" -> pBuf.append('\t')
                                "cell" -> pBuf.append(" | ")
                                "page" -> {
                                    emitParagraph()
                                    pageBreaks++
                                    if (blocks.size < MAX_BLOCKS) {
                                        blocks.add(WriterBlock(blockType = BlockType.PARAGRAPH.name, text = RichBlockCodec.PAGE_BREAK))
                                    }
                                }
                                "pard" -> {
                                    pAlign = TextAlignMode.LEFT
                                    state.align = TextAlignMode.LEFT
                                }
                                "ql" -> { pAlign = TextAlignMode.LEFT; state.align = TextAlignMode.LEFT }
                                "qc" -> { pAlign = TextAlignMode.CENTER; state.align = TextAlignMode.CENTER }
                                "qr" -> { pAlign = TextAlignMode.RIGHT; state.align = TextAlignMode.RIGHT }
                                "qj" -> { pAlign = TextAlignMode.JUSTIFY; state.align = TextAlignMode.JUSTIFY }
                                "b" -> state.bold = (num != 0)
                                "i" -> state.italic = (num != 0)
                                "ul" -> state.underline = (num != 0)
                                "ulnone" -> state.underline = false
                                "strike" -> state.strike = (num != 0)
                                "fs" -> if (num != null && num > 0) state.fontSizePt = (num / 2f).roundToInt().coerceIn(8, 64)
                                "cf" -> if (num != null) state.colorIndex = num
                                "highlight", "cb" -> if (num != null) state.highlightIndex = num
                                "f" -> if (num != null) state.fontIndex = num
                                "u" -> if (num != null) {
                                    val ch = if (num < 0) num + 65536 else num
                                    appendChar(ch.toChar())
                                    if (k < s.length && s[k] == '?') k++
                                }
                            }
                        }
                        i = k
                    }
                }
                '\r', '\n' -> i++
                else -> {
                    appendChar(c)
                    i++
                }
            }
        }
        emitParagraph()
        return finalizeDocument(blocks, "CLASSIC|A4|P|N|NONE", pageBreaks, "", "", "Rich Text Format (.rtf)")
    }

    private fun parseRtfColorTable(rtf: String): List<String?> {
        val start = rtf.indexOf("{\\colortbl")
        if (start < 0) return listOf(null)
        val end = rtf.indexOf('}', start)
        if (end < 0) return listOf(null)
        val body = rtf.substring(start + 10, end)
        val entries = body.split(';')
        val redRe = Regex("\\\\red(\\d+)")
        val greenRe = Regex("\\\\green(\\d+)")
        val blueRe = Regex("\\\\blue(\\d+)")
        return entries.map { entry ->
            val r = redRe.find(entry)?.groupValues?.get(1)?.toIntOrNull()
            val g = greenRe.find(entry)?.groupValues?.get(1)?.toIntOrNull()
            val b = blueRe.find(entry)?.groupValues?.get(1)?.toIntOrNull()
            if (r != null && g != null && b != null) {
                String.format(Locale.US, "#%02X%02X%02X", r.coerceIn(0, 255), g.coerceIn(0, 255), b.coerceIn(0, 255))
            } else null
        }
    }

    private fun parseRtfFontTable(rtf: String): Map<Int, DocFontFamily> {
        val map = mutableMapOf<Int, DocFontFamily>()
        val start = rtf.indexOf("{\\fonttbl")
        if (start < 0) return map
        var depth = 0
        var end = start
        while (end < rtf.length) {
            if (rtf[end] == '{') depth++
            else if (rtf[end] == '}') {
                depth--
                if (depth == 0) break
            }
            end++
        }
        val body = rtf.substring(start, end.coerceAtMost(rtf.length))
        val re = Regex("""\\f(\d+)\\f(roman|modern|swiss|nil|script|decor)[^;}]*?([A-Za-z0-9 \-]+);""")
        re.findAll(body).forEach { m ->
            val idx = m.groupValues[1].toIntOrNull() ?: return@forEach
            val famClass = m.groupValues[2].lowercase(Locale.ROOT)
            val famName = m.groupValues[3]
            map[idx] = mapWordFontFamily(famName) ?: when (famClass) {
                "roman" -> DocFontFamily.SERIF
                "modern" -> DocFontFamily.MONO
                else -> DocFontFamily.SANS
            }
        }
        return map
    }

    // ==================== HTML & MHTML ====================

    private fun parseMhtml(raw: String): ParsedOfficeDocument {
        val htmlPart = Regex("""(?is)<html[\s\S]*?</html>""").find(raw)?.value ?: raw
        val unwrapped = htmlPart.replace("=\r\n", "").replace("=\n", "")
        val out = ByteArrayOutputStream()
        var i = 0
        while (i < unwrapped.length) {
            if (unwrapped[i] == '=' && i + 2 < unwrapped.length) {
                val hex = unwrapped.substring(i + 1, i + 3).toIntOrNull(16)
                if (hex != null) {
                    out.write(hex)
                    i += 3
                    continue
                }
            }
            out.write(unwrapped[i].code and 0xFF)
            i++
        }
        val decoded = String(out.toByteArray(), Charsets.UTF_8)
        return parseHtml(decoded, "Single File Web Page (.mhtml)")
    }

    private fun parseHtml(rawHtml: String, label: String): ParsedOfficeDocument {
        val cleaned = rawHtml
            .replace(Regex("(?is)<style[^>]*>.*?</style>"), "")
            .replace(Regex("(?is)<script[^>]*>.*?</script>"), "")
            .replace(Regex("(?is)<head[^>]*>.*?</head>"), "")
            .replace(Regex("(?is)<!--.*?-->"), "")

        val blocks = mutableListOf<WriterBlock>()
        // Extract tables first with placeholder tokens, or scan block elements in order
        val blockRe = Regex("""(?is)<(h[1-6]|p|li|blockquote|table|hr)([^>]*)>([\s\S]*?)</\1>|<(hr)\s*/?>""")
        var matchedAny = false

        blockRe.findAll(cleaned).forEach { m ->
            matchedAny = true
            val selfHr = m.groupValues[4].lowercase(Locale.ROOT)
            val tag = if (selfHr == "hr") "hr" else m.groupValues[1].lowercase(Locale.ROOT)
            val attrs = m.groupValues[2]
            val inner = m.groupValues[3]

            when (tag) {
                "hr" -> if (blocks.size < MAX_BLOCKS) {
                    blocks.add(WriterBlock(blockType = BlockType.DIVIDER.name))
                }
                "table" -> {
                    val rowRe = Regex("""(?is)<tr[^>]*>([\s\S]*?)</tr>""")
                    val cellRe = Regex("""(?is)<t[hd][^>]*>([\s\S]*?)</t[hd]>""")
                    val rows = rowRe.findAll(inner).map { rm ->
                        cellRe.findAll(rm.groupValues[1]).map { cm ->
                            htmlInlineToText(cm.groupValues[1]).replace("|", "/").trim()
                        }.toList()
                    }.filter { r -> r.any { it.isNotBlank() } }.toList()
                    if (rows.isNotEmpty()) {
                        val maxCols = rows.maxOfOrNull { it.size }?.coerceAtLeast(1) ?: 1
                        val tableTxt = rows.joinToString("\n") { r ->
                            (0 until maxCols).joinToString(" | ") { r.getOrElse(it) { "" } }
                        }
                        addChunkedBlocks(blocks, tableTxt, WriterBlock(blockType = BlockType.TABLE.name, fontSize = 11L))
                    }
                }
                else -> {
                    val txt = htmlInlineToText(inner).trim()
                    if (txt.isNotBlank()) {
                        val bType = when (tag) {
                            "h1" -> BlockType.H1
                            "h2" -> BlockType.H2
                            "h3", "h4", "h5", "h6" -> BlockType.H3
                            "li" -> BlockType.BULLET
                            "blockquote" -> BlockType.QUOTE
                            else -> BlockType.PARAGRAPH
                        }
                        val styleAttr = Regex("""(?i)style\s*=\s*["']([^"']*)["']""").find(attrs)?.groupValues?.get(1).orEmpty()
                        val alignAttr = Regex("""(?i)align\s*=\s*["']?(left|center|right|justify)""").find(attrs)?.groupValues?.get(1)
                            ?: Regex("""(?i)text-align\s*:\s*(left|center|right|justify)""").find(styleAttr)?.groupValues?.get(1)
                        val colorHex = Regex("""(?i)(?:^|;|\s)color\s*:\s*(#[0-9a-fA-F]{6})""").find(styleAttr)?.groupValues?.get(1).orEmpty()
                        val bgHex = Regex("""(?i)background(?:-color)?\s*:\s*(#[0-9a-fA-F]{6})""").find(styleAttr)?.groupValues?.get(1).orEmpty()
                        val sizePt = Regex("""(?i)font-size\s*:\s*(\d+(?:\.\d+)?)(pt|px)""").find(styleAttr)?.let { sm ->
                            val num = sm.groupValues[1].toFloatOrNull() ?: 12f
                            if (sm.groupValues[2].equals("px", true)) (num * 0.75f).roundToInt() else num.roundToInt()
                        }
                        val isBold = Regex("""(?i)<(b|strong)\b""").containsMatchIn(inner) ||
                            styleAttr.contains("font-weight:bold", true) || styleAttr.contains("font-weight: bold", true) ||
                            bType in listOf(BlockType.H1, BlockType.H2, BlockType.H3)
                        val isItalic = Regex("""(?i)<(i|em)\b""").containsMatchIn(inner) ||
                            styleAttr.contains("italic", true) || bType == BlockType.QUOTE
                        val isUnderline = Regex("""(?i)<u\b""").containsMatchIn(inner) || styleAttr.contains("underline", true)
                        val isStrike = Regex("""(?i)<(s|del|strike)\b""").containsMatchIn(inner) || styleAttr.contains("line-through", true)

                        val defaultSize = when (bType) {
                            BlockType.H1 -> 20L
                            BlockType.H2 -> 16L
                            BlockType.H3 -> 14L
                            else -> 12L
                        }
                        addChunkedBlocks(
                            blocks,
                            txt,
                            WriterBlock(
                                blockType = bType.name,
                                bold = isBold,
                                italic = isItalic,
                                underline = isUnderline,
                                strikethrough = isStrike,
                                fontSize = (sizePt ?: defaultSize.toInt()).toLong(),
                                fontFamily = if (bType == BlockType.QUOTE) DocFontFamily.SERIF.name else DocFontFamily.SANS.name,
                                align = mapWordAlign(alignAttr).name,
                                textColorHex = colorHex.ifBlank { if (bType == BlockType.H1) "#1E3A8A" else "#0F172A" },
                                highlightHex = bgHex
                            )
                        )
                    }
                }
            }
        }

        if (!matchedAny) {
            return parsePlainText(htmlInlineToText(cleaned), label)
        }
        return finalizeDocument(blocks, "CLASSIC|A4|P|N|NONE", 0, "", "", label)
    }

    private fun htmlInlineToText(html: String): String {
        val step = html
            .replace(Regex("(?i)<br\\s*/?>"), "\n")
            .replace(Regex("(?i)</(div|p|tr)>"), "\n")
            .replace(Regex("<[^>]+>"), "")
        return decodeXmlEntities(step).replace(Regex("[ \\t\\u00A0]+"), " ").replace(Regex("\n{3,}"), "\n\n")
    }

    // ==================== XPS (.xps) ====================

    private fun parseXpsPackage(bytes: ByteArray): ParsedOfficeDocument {
        val entries = readZipEntries(bytes)
        val pages = entries.entries
            .filter { it.key.endsWith(".fpage", ignoreCase = true) }
            .sortedBy { entry ->
                Regex("(\\d+)").findAll(entry.key).lastOrNull()?.value?.toIntOrNull() ?: 0
            }

        val blocks = mutableListOf<WriterBlock>()
        var pageBreaks = 0

        pages.forEachIndexed { pIdx, (_, pageBytes) ->
            if (pIdx > 0 && blocks.size < MAX_BLOCKS) {
                pageBreaks++
                blocks.add(WriterBlock(blockType = BlockType.PARAGRAPH.name, text = RichBlockCodec.PAGE_BREAK))
            }
            data class GlyphItem(val x: Float, val y: Float, val size: Float, val text: String, val fill: String)
            val glyphs = mutableListOf<GlyphItem>()
            runCatching {
                val parser = newXmlParser(decodeSmartText(pageBytes))
                var event = parser.eventType
                while (event != XmlPullParser.END_DOCUMENT) {
                    if (event == XmlPullParser.START_TAG && parser.name.equals("Glyphs", true)) {
                        val txt = parser.attrLocal("UnicodeString").orEmpty()
                        if (txt.isNotBlank()) {
                            glyphs.add(
                                GlyphItem(
                                    x = parser.attrLocal("OriginX")?.toFloatOrNull() ?: 0f,
                                    y = parser.attrLocal("OriginY")?.toFloatOrNull() ?: 0f,
                                    size = parser.attrLocal("FontRenderingEmSize")?.toFloatOrNull() ?: 13f,
                                    text = txt,
                                    fill = normalizeWordColor(parser.attrLocal("Fill"))
                                )
                            )
                        }
                    }
                    event = parser.next()
                }
            }
            // Group glyphs by baseline Y (tolerance 5px) and sort left-to-right
            val lines = glyphs.groupBy { (it.y / 6f).roundToInt() }.toSortedMap()
            lines.values.forEach { lineItems ->
                val sorted = lineItems.sortedBy { it.x }
                val text = sorted.joinToString(" ") { it.text.trim() }.replace(Regex("\\s+"), " ").trim()
                if (text.isNotBlank()) {
                    val avgSize = (sorted.map { it.size }.average().toFloat() * 0.78f).roundToInt().coerceIn(9, 42)
                    val bType = when {
                        avgSize >= 20 -> BlockType.H1
                        avgSize >= 15 -> BlockType.H2
                        else -> BlockType.PARAGRAPH
                    }
                    addChunkedBlocks(
                        blocks,
                        text,
                        WriterBlock(
                            blockType = bType.name,
                            bold = avgSize >= 15,
                            fontSize = avgSize.toLong(),
                            textColorHex = sorted.firstOrNull { it.fill.isNotBlank() }?.fill ?: "#0F172A"
                        )
                    )
                }
            }
        }
        return finalizeDocument(blocks, "CLASSIC|A4|P|N|NONE", pageBreaks, "", "", "XPS Document (.xps)")
    }

    // ==================== LEGACY WORD 97-2003 (.doc / .dot) ====================

    private fun parseLegacyDoc(bytes: ByteArray): ParsedOfficeDocument {
        val head = bytes.take(128).toByteArray().toString(Charsets.ISO_8859_1).trimStart()
        if (head.startsWith("{\\rtf")) return parseRtf(bytes)
        if (head.contains("<html", true) || head.contains("<!doctype", true)) return parseHtml(decodeSmartText(bytes), "Word Document (.doc)")
        if (head.startsWith("<?xml")) return parseFlatWordXml(decodeSmartText(bytes))

        val noiseTokens = listOf(
            "MSWordDoc", "Word.Document", "Root Entry", "SummaryInformation",
            "DocumentSummaryInformation", "CompObj", "Microsoft Word", "Normal.dot",
            "Times New Roman", "Calibri", "Arial", "Cambria", "Khmer OS"
        )
        val extracted = mutableListOf<String>()

        // Pass 1: Scan UTF-16LE runs (supports English + Khmer U+1780..U+17FF + Unicode)
        var i = 0
        val u16Buf = StringBuilder()
        while (i + 1 < bytes.size) {
            val lo = bytes[i].toInt() and 0xFF
            val hi = bytes[i + 1].toInt() and 0xFF
            val cp = (hi shl 8) or lo
            val isGood = (cp in 0x0020..0x007E) || (cp in 0x00A0..0x024F) || (cp in 0x1780..0x17FF) || cp == 0x0009 || cp == 0x000A || cp == 0x000D
            if (isGood) {
                u16Buf.append(if (cp == 0x000D) '\n' else cp.toChar())
                i += 2
            } else {
                if (u16Buf.length >= 12) {
                    val s = u16Buf.toString().trim()
                    val readable = s.count { it.isLetterOrDigit() || it.code in 0x1780..0x17FF }
                    if (readable > s.length / 2 && noiseTokens.none { s.equals(it, true) }) {
                        extracted.add(s)
                    }
                }
                u16Buf.clear()
                i += 2
            }
        }
        if (u16Buf.length >= 12) extracted.add(u16Buf.toString().trim())

        // Pass 2: Fallback / supplement with ASCII / Windows-1252 runs if UTF-16LE yielded very little
        if (extracted.sumOf { it.length } < 80) {
            val asciiBuf = StringBuilder()
            for (b in bytes) {
                val ch = b.toInt() and 0xFF
                if (ch in 32..126 || ch == 9 || ch == 10 || ch == 13) {
                    asciiBuf.append(if (ch == 13) '\n' else ch.toChar())
                } else {
                    if (asciiBuf.length >= 18) {
                        val s = asciiBuf.toString().trim()
                        val readable = s.count { it.isLetterOrDigit() }
                        if (readable > s.length / 2 && noiseTokens.none { s.contains(it, true) && s.length < 40 }) {
                            extracted.add(s)
                        }
                    }
                    asciiBuf.clear()
                }
            }
        }

        val joined = extracted.distinct().joinToString("\n\n")
        if (joined.isBlank()) {
            return ParsedOfficeDocument(
                blocks = listOf(
                    WriterBlock(
                        order = 0,
                        blockType = BlockType.CALLOUT.name,
                        text = "This Word 97-2003 binary file contains embedded binary formatting. Use Open App to view its exact layout, or re-save it as .docx for 100% structured editing.",
                        fontSize = 12L,
                        textColorHex = "#1E3A8A",
                        highlightHex = "#EFF6FF"
                    )
                ),
                formatLabel = "Word 97-2003 (.doc)",
                warnings = listOf("Binary OLE format — save as .docx for lossless round-trip.")
            )
        }
        return parsePlainText(joined, "Word 97-2003 (.doc)")
    }

    // ==================== PLAIN TEXT / MARKDOWN ====================

    private fun parsePlainText(raw: String, label: String): ParsedOfficeDocument {
        val blocks = mutableListOf<WriterBlock>()
        val lines = raw.replace("\r\n", "\n").replace("\r", "\n").split("\n")
        val tableBuf = mutableListOf<String>()
        val paraBuf = mutableListOf<String>()

        fun flushTable() {
            if (tableBuf.isNotEmpty()) {
                val cleaned = tableBuf
                    .filterNot { it.trim().matches(Regex("^[|\\-:\\s]+$")) }
                    .joinToString("\n") { line ->
                        line.trim().trim('|').split("|").joinToString(" | ") { it.trim() }
                    }
                if (cleaned.isNotBlank()) {
                    addChunkedBlocks(blocks, cleaned, WriterBlock(blockType = BlockType.TABLE.name, fontSize = 11L))
                }
                tableBuf.clear()
            }
        }

        fun flushPara() {
            val txt = paraBuf.joinToString("\n").trim()
            if (txt.isNotBlank()) {
                addChunkedBlocks(blocks, txt, WriterBlock(blockType = BlockType.PARAGRAPH.name, fontSize = 12L))
            }
            paraBuf.clear()
        }

        lines.forEach { rawLine ->
            val trimmed = rawLine.trim()
            when {
                trimmed.isEmpty() -> {
                    flushTable()
                    flushPara()
                }
                trimmed == "---" || trimmed == "***" -> {
                    flushTable()
                    flushPara()
                    if (blocks.size < MAX_BLOCKS) blocks.add(WriterBlock(blockType = BlockType.DIVIDER.name))
                }
                trimmed.count { it == '|' } >= 2 -> {
                    flushPara()
                    tableBuf.add(trimmed)
                }
                trimmed.startsWith("# ") -> {
                    flushTable(); flushPara()
                    addChunkedBlocks(blocks, trimmed.removePrefix("# ").trim(), WriterBlock(blockType = BlockType.H1.name, bold = true, fontSize = 18L, textColorHex = "#1E3A8A"))
                }
                trimmed.startsWith("## ") -> {
                    flushTable(); flushPara()
                    addChunkedBlocks(blocks, trimmed.removePrefix("## ").trim(), WriterBlock(blockType = BlockType.H2.name, bold = true, fontSize = 15L, textColorHex = "#1E40AF"))
                }
                trimmed.startsWith("### ") -> {
                    flushTable(); flushPara()
                    addChunkedBlocks(blocks, trimmed.removePrefix("### ").trim(), WriterBlock(blockType = BlockType.H3.name, bold = true, fontSize = 13L))
                }
                trimmed.startsWith("• ") || trimmed.startsWith("- ") || trimmed.startsWith("* ") -> {
                    flushTable(); flushPara()
                    addChunkedBlocks(blocks, trimmed.drop(2).trim(), WriterBlock(blockType = BlockType.BULLET.name, fontSize = 12L))
                }
                Regex("^\\d+[.)]\\s+").containsMatchIn(trimmed) -> {
                    flushTable(); flushPara()
                    val body = trimmed.replaceFirst(Regex("^\\d+[.)]\\s+"), "").trim()
                    addChunkedBlocks(blocks, body, WriterBlock(blockType = BlockType.NUMBERED.name, fontSize = 12L))
                }
                trimmed.startsWith("> ") -> {
                    flushTable(); flushPara()
                    addChunkedBlocks(blocks, trimmed.removePrefix("> ").trim(), WriterBlock(blockType = BlockType.QUOTE.name, italic = true, fontFamily = DocFontFamily.SERIF.name, fontSize = 12L))
                }
                else -> {
                    flushTable()
                    paraBuf.add(rawLine.trimEnd())
                }
            }
        }
        flushTable()
        flushPara()

        return finalizeDocument(blocks, "CLASSIC|A4|P|N|NONE", 0, "", "", label)
    }

    // ==================== HELPERS & FIRESTORE SANITIZATION ====================

    private fun parseToggleAttr(parser: XmlPullParser): Boolean {
        val v = parser.attrLocal("val")?.lowercase(Locale.ROOT)
        return v == null || (v != "0" && v != "false" && v != "off" && v != "none")
    }

    private fun mapWordAlign(raw: String?): TextAlignMode = when (raw?.lowercase(Locale.ROOT)) {
        "center" -> TextAlignMode.CENTER
        "right", "end" -> TextAlignMode.RIGHT
        "both", "justify", "distribute" -> TextAlignMode.JUSTIFY
        else -> TextAlignMode.LEFT
    }

    private fun mapWordFontFamily(raw: String?): DocFontFamily? {
        if (raw.isNullOrBlank()) return null
        val lower = raw.lowercase(Locale.ROOT)
        return when {
            listOf("consolas", "courier", "mono", "menlo", "lucida console").any { lower.contains(it) } -> DocFontFamily.MONO
            listOf("georgia", "times", "cambria", "garamond", "palatino", "serif", "book antiqua", "battambang", "moul").any { lower.contains(it) } -> DocFontFamily.SERIF
            else -> DocFontFamily.SANS
        }
    }

    private fun normalizeWordColor(raw: String?): String {
        if (raw.isNullOrBlank()) return ""
        val clean = raw.trim().removePrefix("#")
        if (clean.equals("auto", true) || clean.equals("transparent", true) || clean.equals("none", true)) return ""
        return when (clean.length) {
            6 -> if (clean.all { it in "0123456789abcdefABCDEF" }) "#${clean.uppercase(Locale.ROOT)}" else ""
            8 -> if (clean.all { it in "0123456789abcdefABCDEF" }) "#${clean.uppercase(Locale.ROOT)}" else ""
            else -> ""
        }
    }

    private fun mapWordHighlight(raw: String?): String = when (raw?.lowercase(Locale.ROOT)) {
        "yellow" -> "#FEF08A"
        "green", "brightgreen" -> "#BBF7D0"
        "cyan", "turquoise" -> "#A5F3FC"
        "magenta", "pink" -> "#FBCFE8"
        "blue" -> "#BFDBFE"
        "red" -> "#FECACA"
        "darkblue" -> "#1E3A8A"
        "darkcyan" -> "#0E7490"
        "darkgreen" -> "#15803D"
        "darkmagenta" -> "#86198F"
        "darkred" -> "#991B1B"
        "darkyellow" -> "#CA8A04"
        "darkgray" -> "#64748B"
        "lightgray" -> "#E2E8F0"
        "black" -> "#0F172A"
        else -> ""
    }

    private fun detectPaperSize(wTwips: Int, hTwips: Int): PaperSizePreset {
        val shortSide = minOf(wTwips, hTwips)
        val longSide = maxOf(wTwips, hTwips)
        // Standard dimensions in twips (1 inch = 1440 twips, 1 mm ≈ 56.69 twips)
        val candidates = listOf(
            PaperSizePreset.A4 to (11906 to 16838),
            PaperSizePreset.LETTER to (12240 to 15840),
            PaperSizePreset.LEGAL to (12240 to 20160),
            PaperSizePreset.A3 to (16838 to 23811),
            PaperSizePreset.A5 to (8391 to 11906),
            PaperSizePreset.B5 to (9979 to 14173),
            PaperSizePreset.EXECUTIVE to (10440 to 15120)
        )
        return candidates.minByOrNull { (_, dim) ->
            abs(shortSide - dim.first) + abs(longSide - dim.second)
        }?.first ?: PaperSizePreset.A4
    }

    private fun decodeXmlEntities(s: String): String = s
        .replace("&amp;", "&")
        .replace("&lt;", "<")
        .replace("&gt;", ">")
        .replace("&quot;", "\"")
        .replace("&apos;", "'")
        .replace("&nbsp;", " ")
        .replace(Regex("&#x([0-9A-Fa-f]+);")) { m -> m.groupValues[1].toIntOrNull(16)?.toChar()?.toString() ?: "" }
        .replace(Regex("&#(\\d+);")) { m -> m.groupValues[1].toIntOrNull()?.toChar()?.toString() ?: "" }

    private fun addChunkedBlocks(target: MutableList<WriterBlock>, rawText: String, template: WriterBlock) {
        if (target.size >= MAX_BLOCKS) return
        if (rawText.length <= MAX_BLOCK_TEXT) {
            target.add(template.copy(text = rawText))
            return
        }
        var offset = 0
        while (offset < rawText.length && target.size < MAX_BLOCKS) {
            val end = (offset + MAX_BLOCK_TEXT).coerceAtMost(rawText.length)
            var splitAt = end
            if (end < rawText.length) {
                val nl = rawText.lastIndexOf('\n', end - 1)
                if (nl > offset + MAX_BLOCK_TEXT / 2) splitAt = nl + 1
            }
            target.add(template.copy(text = rawText.substring(offset, splitAt).trimEnd()))
            offset = splitAt
        }
    }

    private fun sanitizeBlock(b: WriterBlock, order: Int): WriterBlock {
        val safeColor = if (b.textColorHex.isNotBlank() && HEX_COLOR_REGEX.matches(b.textColorHex)) b.textColorHex else "#0F172A"
        val safeHighlight = if (b.highlightHex.isNotBlank() && HEX_COLOR_REGEX.matches(b.highlightHex)) b.highlightHex else ""
        return b.copy(
            order = order.coerceIn(0, 50_000).toLong(),
            blockType = BlockType.fromRaw(b.blockType).name,
            text = b.text.take(MAX_BLOCK_TEXT),
            fontSize = b.fontSize.coerceIn(8L, 64L),
            fontFamily = DocFontFamily.fromRaw(b.fontFamily).name,
            align = TextAlignMode.fromRaw(b.align).name,
            textColorHex = safeColor,
            highlightHex = safeHighlight
        )
    }

    private fun finalizeDocument(
        rawBlocks: List<WriterBlock>,
        themeId: String,
        explicitPageBreaks: Int,
        headerText: String,
        footerText: String,
        formatLabel: String
    ): ParsedOfficeDocument {
        val sanitized = if (rawBlocks.isEmpty()) {
            listOf(sanitizeBlock(WriterBlock(blockType = BlockType.PARAGRAPH.name, text = "", fontSize = 11L), 0))
        } else {
            rawBlocks.take(MAX_BLOCKS).mapIndexed { idx, blk -> sanitizeBlock(blk, idx) }
        }
        val words = sanitized.sumOf { blk ->
            val summary = RichBlockCodec.extractPlainSummary(blk.text)
            if (summary.isBlank()) 0L else summary.trim().split(Regex("\\s+")).count { it.isNotBlank() }.toLong()
        }
        val estimatedPages = maxOf(
            explicitPageBreaks + 1,
            (words / 420L).toInt() + 1
        ).toLong().coerceIn(1L, 10_000L)

        return ParsedOfficeDocument(
            blocks = sanitized,
            themeId = themeId.take(40).ifBlank { "CLASSIC|A4|P|N|NONE" },
            pageCount = estimatedPages,
            wordCount = words,
            headerText = headerText,
            footerText = footerText,
            formatLabel = formatLabel
        )
    }
}
