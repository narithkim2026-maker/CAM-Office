package com.example.data

import androidx.annotation.Keep
import androidx.compose.ui.graphics.Color
import com.example.ui.theme.PdfRed
import com.example.ui.theme.PdfRedLight
import com.example.ui.theme.SheetGreen
import com.example.ui.theme.SheetGreenLight
import com.example.ui.theme.SlidesOrange
import com.example.ui.theme.SlidesOrangeLight
import com.example.ui.theme.WriterBlue
import com.example.ui.theme.WriterBlueLight
import com.google.firebase.Timestamp
import com.google.firebase.firestore.DocumentId
import com.google.firebase.firestore.IgnoreExtraProperties
import com.google.firebase.firestore.ServerTimestamp

enum class DocType(
    val displayName: String,
    val shortLabel: String,
    val extension: String,
    val accent: Color,
    val containerLight: Color
) {
    WRITER("Writer", "DOCX", ".docx", WriterBlue, WriterBlueLight),
    SPREADSHEET("Spreadsheets", "XLSX", ".xlsx", SheetGreen, SheetGreenLight),
    PRESENTATION("Presentation", "PPTX", ".pptx", SlidesOrange, SlidesOrangeLight),
    PDF("PDF Studio", "PDF", ".pdf", PdfRed, PdfRedLight);

    companion object {
        fun fromRaw(raw: String?): DocType =
            entries.firstOrNull { it.name == raw } ?: WRITER
    }
}

enum class BlockType(val label: String) {
    TITLE("Title"),
    H1("Heading 1"),
    H2("Heading 2"),
    H3("Heading 3"),
    PARAGRAPH("Normal"),
    BULLET("Bullet"),
    NUMBERED("Numbered"),
    CHECKLIST("Checklist"),
    QUOTE("Quote"),
    CALLOUT("Callout"),
    TABLE("Table"),
    DIVIDER("Divider");

    companion object {
        fun fromRaw(raw: String?): BlockType =
            entries.firstOrNull { it.name == raw } ?: PARAGRAPH
    }
}

enum class DocFontFamily(val label: String) {
    SANS("Inter Sans"),
    SERIF("Source Serif"),
    MONO("JetBrains Mono");

    companion object {
        fun fromRaw(raw: String?): DocFontFamily =
            entries.firstOrNull { it.name == raw } ?: SANS
    }
}

enum class TextAlignMode(val label: String) {
    LEFT("Left"),
    CENTER("Center"),
    RIGHT("Right"),
    JUSTIFY("Justify");

    companion object {
        fun fromRaw(raw: String?): TextAlignMode =
            entries.firstOrNull { it.name == raw } ?: LEFT
    }
}

enum class CellNumberFormat(val label: String) {
    GENERAL("General"),
    CURRENCY("Currency $"),
    PERCENT("Percent %"),
    INTEGER("Integer"),
    DECIMAL("Decimal 0.00");

    companion object {
        fun fromRaw(raw: String?): CellNumberFormat =
            entries.firstOrNull { it.name == raw } ?: GENERAL
    }
}

enum class SlideLayoutType(val label: String) {
    TITLE_COVER("Title Cover"),
    BULLET_CONTENT("Content"),
    TWO_COLUMN("Two Column"),
    KEY_METRICS("Key Metrics"),
    CLOSING("Closing");

    companion object {
        fun fromRaw(raw: String?): SlideLayoutType =
            entries.firstOrNull { it.name == raw } ?: BULLET_CONTENT
    }
}

enum class SlideBgStyle(val label: String) {
    LIGHT("Light"),
    DARK("Dark"),
    ACCENT("Accent"),
    ARTWORK("Keynote Art");

    companion object {
        fun fromRaw(raw: String?): SlideBgStyle =
            entries.firstOrNull { it.name == raw } ?: LIGHT
    }
}

enum class SlideTransition(val label: String) {
    NONE("None"),
    FADE("Fade"),
    SLIDE("Slide"),
    ZOOM("Zoom");

    companion object {
        fun fromRaw(raw: String?): SlideTransition =
            entries.firstOrNull { it.name == raw } ?: FADE
    }
}

enum class PdfAnnType(val label: String) {
    HIGHLIGHT("Highlight"),
    NOTE("Sticky Note"),
    STAMP("Stamp"),
    SIGNATURE("Signature"),
    TEXT("Text Box");

    companion object {
        fun fromRaw(raw: String?): PdfAnnType =
            entries.firstOrNull { it.name == raw } ?: NOTE
    }
}

enum class HomeSection(val label: String) {
    HOME("Home"),
    RECENT("Recent"),
    CLOUD("Cloud"),
    TEMPLATES("Templates"),
    STARRED("Starred"),
    TRASH("Trash")
}

@Keep
@IgnoreExtraProperties
data class OfficeDocument(
    @DocumentId val id: String = "",
    val userId: String = "",
    val title: String = "Untitled Document",
    val docType: String = DocType.WRITER.name,
    val folder: String = "My Documents",
    val starred: Boolean = false,
    val trashed: Boolean = false,
    val tags: List<String> = emptyList(),
    val previewText: String = "",
    val wordCount: Long = 0L,
    val pageCount: Long = 1L,
    val zoomPercent: Long = 100L,
    val themeId: String = "CLASSIC",
    val sheetNames: List<String> = emptyList(),
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
) {
    val type: DocType get() = DocType.fromRaw(docType)
}

@Keep
@IgnoreExtraProperties
data class WriterBlock(
    @DocumentId val id: String = "",
    val order: Long = 0L,
    val blockType: String = BlockType.PARAGRAPH.name,
    val text: String = "",
    val bold: Boolean = false,
    val italic: Boolean = false,
    val underline: Boolean = false,
    val strikethrough: Boolean = false,
    val fontSize: Long = 14L,
    val fontFamily: String = DocFontFamily.SANS.name,
    val align: String = TextAlignMode.LEFT.name,
    val textColorHex: String = "#0F172A",
    val highlightHex: String = "",
    val checked: Boolean = false,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
) {
    val type: BlockType get() = BlockType.fromRaw(blockType)
    val family: DocFontFamily get() = DocFontFamily.fromRaw(fontFamily)
    val alignMode: TextAlignMode get() = TextAlignMode.fromRaw(align)
}

@Keep
@IgnoreExtraProperties
data class SheetCell(
    @DocumentId val id: String = "",
    val sheetName: String = "Sheet1",
    val row: Long = 0L,
    val col: Long = 0L,
    val rawValue: String = "",
    val bold: Boolean = false,
    val italic: Boolean = false,
    val align: String = "LEFT",
    val bgColorHex: String = "",
    val textColorHex: String = "#0F172A",
    val numberFormat: String = CellNumberFormat.GENERAL.name,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
) {
    val format: CellNumberFormat get() = CellNumberFormat.fromRaw(numberFormat)
}

@Keep
@IgnoreExtraProperties
data class PresentationSlide(
    @DocumentId val id: String = "",
    val order: Long = 0L,
    val layout: String = SlideLayoutType.BULLET_CONTENT.name,
    val title: String = "",
    val subtitle: String = "",
    val bullets: List<String> = emptyList(),
    val speakerNotes: String = "",
    val accentHex: String = "#2563EB",
    val bgStyle: String = SlideBgStyle.LIGHT.name,
    val transition: String = SlideTransition.FADE.name,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
) {
    val layoutType: SlideLayoutType get() = SlideLayoutType.fromRaw(layout)
    val bg: SlideBgStyle get() = SlideBgStyle.fromRaw(bgStyle)
    val transitionType: SlideTransition get() = SlideTransition.fromRaw(transition)
}

@Keep
@IgnoreExtraProperties
data class PdfAnnotation(
    @DocumentId val id: String = "",
    val pageNumber: Long = 1L,
    val annType: String = PdfAnnType.NOTE.name,
    val text: String = "",
    val colorHex: String = "#F59E0B",
    val posX: Double = 0.2,
    val posY: Double = 0.25,
    val widthFrac: Double = 0.35,
    val strokePoints: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
) {
    val type: PdfAnnType get() = PdfAnnType.fromRaw(annType)
}

@Keep
@IgnoreExtraProperties
data class DocComment(
    @DocumentId val id: String = "",
    val authorName: String = "Reviewer",
    val text: String = "",
    val anchorLabel: String = "",
    val resolved: Boolean = false,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class UserPreferences(
    @DocumentId val id: String = "preferences",
    val userId: String = "",
    val darkMode: Boolean = false,
    val autoSave: Boolean = true,
    val showRuler: Boolean = true,
    val showStatusBar: Boolean = true,
    val ribbonCompact: Boolean = false,
    val defaultZoom: Long = 100L,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

data class TemplateSpec(
    val id: String,
    val title: String,
    val subtitle: String,
    val docType: DocType,
    val folder: String,
    val badge: String
)

object OfficeTemplates {
    val all: List<TemplateSpec> = listOf(
        TemplateSpec("tpl_exec_report", "Executive Report", "Structured summary, milestones, KPI table & action items", DocType.WRITER, "Work", "Popular"),
        TemplateSpec("tpl_meeting_notes", "Meeting Minutes", "Agenda, attendees, decisions & tracked checklist", DocType.WRITER, "Work", "Team"),
        TemplateSpec("tpl_resume", "Modern Resume", "Clean two-section CV with skills and experience", DocType.WRITER, "Personal", "Career"),
        TemplateSpec("tpl_q4_budget", "Quarterly Budget", "Live SUM/AVERAGE formulas, variance % & chart data", DocType.SPREADSHEET, "Finance", "Formula"),
        TemplateSpec("tpl_sales_tracker", "Sales Pipeline", "Regional revenue breakdown, growth % & forecast", DocType.SPREADSHEET, "Sales", "Chart"),
        TemplateSpec("tpl_strategy_deck", "Strategy Keynote", "5-slide executive deck with themes & speaker notes", DocType.PRESENTATION, "Work", "Deck"),
        TemplateSpec("tpl_product_pitch", "Product Launch Deck", "Cover, vision, metrics, roadmap & closing slides", DocType.PRESENTATION, "Work", "Pro"),
        TemplateSpec("tpl_vendor_pdf", "Service Agreement", "Multi-page contract ready to highlight, stamp & sign", DocType.PDF, "Legal", "Sign"),
        TemplateSpec("tpl_invoice_pdf", "Project Invoice PDF", "Formal invoice sheet with stamps & review notes", DocType.PDF, "Finance", "Audit")
    )
}
