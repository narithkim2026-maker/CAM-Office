package com.example.ui.writer

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.VerticalDivider
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.BlockType
import com.example.data.WriterBlock
import com.example.ui.theme.JetBrainsMonoFontFamily
import com.example.ui.theme.LocalOfficeChromeColors
import com.example.ui.theme.WriterBlue

enum class PaperSizePreset(val code: String, val label: String, val sizeMm: String, val ratio: Float) {
    A4("A4", "A4", "210 × 297 mm", 210f / 297f),
    LETTER("LTR", "Letter", "216 × 279 mm", 216f / 279f),
    LEGAL("LGL", "Legal", "216 × 356 mm", 216f / 356f),
    A3("A3", "A3", "297 × 420 mm", 297f / 420f),
    A5("A5", "A5", "148 × 210 mm", 148f / 210f),
    B5("B5", "B5", "176 × 250 mm", 176f / 250f),
    EXECUTIVE("EXE", "Executive", "184 × 267 mm", 184f / 267f);

    companion object {
        fun fromCode(code: String?): PaperSizePreset =
            entries.firstOrNull { it.code.equals(code, ignoreCase = true) } ?: A4
    }
}

enum class PageOrientation(val code: String, val label: String) {
    PORTRAIT("P", "Portrait"),
    LANDSCAPE("L", "Landscape");

    companion object {
        fun fromCode(code: String?): PageOrientation =
            if (code.equals("L", ignoreCase = true)) LANDSCAPE else PORTRAIT
    }
}

enum class MarginPreset(val code: String, val label: String, val dpValue: Dp, val cmLabel: String) {
    NORMAL("N", "Normal", 48.dp, "2.54 cm"),
    NARROW("NR", "Narrow", 24.dp, "1.27 cm"),
    WIDE("W", "Wide", 74.dp, "3.81 cm");

    companion object {
        fun fromCode(code: String?): MarginPreset =
            entries.firstOrNull { it.code.equals(code, ignoreCase = true) } ?: NORMAL
    }
}

enum class WatermarkPreset(val code: String, val label: String, val display: String) {
    NONE("NONE", "None", ""),
    CONFIDENTIAL("CONF", "Confidential", "CONFIDENTIAL"),
    DRAFT("DRAFT", "Draft", "DRAFT"),
    SAMPLE("SMPL", "Sample", "SAMPLE"),
    FINAL("FINAL", "Final", "FINAL");

    companion object {
        fun fromCode(code: String?): WatermarkPreset =
            entries.firstOrNull { it.code.equals(code, ignoreCase = true) } ?: NONE
    }
}

enum class WriterEditMode(val label: String, val desc: String) {
    EDITING("Editing", "Edit document directly"),
    REVIEWING("Reviewing", "Focus on comments and checks"),
    VIEWING("Viewing", "Read-only clean preview")
}

enum class WriterViewLayout(val label: String) {
    PRINT_LAYOUT("Print Layout"),
    WEB_LAYOUT("Web Layout"),
    FOCUS_MODE("Focus")
}

enum class WriterBorderMode(val label: String) {
    NONE("No Border"),
    BOTTOM("Bottom Border"),
    TOP("Top Border"),
    LEFT_ACCENT("Left Border"),
    RIGHT("Right Border"),
    BOX("Outside Borders"),
    ALL("All Borders"),
    HORIZONTAL_LINE("Horizontal Line")
}

data class WriterLayoutConfig(
    val themeId: String = "CLASSIC",
    val paperSize: PaperSizePreset = PaperSizePreset.A4,
    val orientation: PageOrientation = PageOrientation.PORTRAIT,
    val margin: MarginPreset = MarginPreset.NORMAL,
    val watermark: WatermarkPreset = WatermarkPreset.NONE
) {
    val effectiveAspectRatio: Float
        get() = if (orientation == PageOrientation.PORTRAIT) paperSize.ratio else (1f / paperSize.ratio)

    val themeAccent: Color
        get() = when (themeId) {
            "EXECUTIVE" -> Color(0xFF0F172A)
            "FOREST" -> Color(0xFF059669)
            "CORAL" -> Color(0xFFEA580C)
            else -> WriterBlue
        }

    fun encode(): String =
        "${themeId.take(9)}|${paperSize.code}|${orientation.code}|${margin.code}|${watermark.code}".take(40)

    companion object {
        fun decode(raw: String?): WriterLayoutConfig {
            if (raw.isNullOrBlank()) return WriterLayoutConfig()
            val parts = raw.split("|")
            return WriterLayoutConfig(
                themeId = parts.getOrNull(0)?.takeIf { it.isNotBlank() } ?: "CLASSIC",
                paperSize = PaperSizePreset.fromCode(parts.getOrNull(1)),
                orientation = PageOrientation.fromCode(parts.getOrNull(2)),
                margin = MarginPreset.fromCode(parts.getOrNull(3)),
                watermark = WatermarkPreset.fromCode(parts.getOrNull(4))
            )
        }
    }
}

data class WriterProofingIssue(
    val blockId: String,
    val category: String,
    val message: String,
    val snippet: String
)

object WriterProofingAnalyzer {
    fun analyze(blocks: List<WriterBlock>): List<WriterProofingIssue> {
        val issues = mutableListOf<WriterProofingIssue>()
        blocks.forEach { b ->
            val text = b.text
            if (text.isBlank() || b.type == BlockType.DIVIDER || b.type == BlockType.TABLE) return@forEach
            if (text.contains("  ")) {
                issues.add(WriterProofingIssue(b.id, "Spacing", "Double space detected", text.take(60)))
            }
            val words = text.trim().split(Regex("\\s+"))
            for (i in 0 until words.lastIndex) {
                val a = words[i].lowercase().trim(',', '.', ';', ':')
                val c = words[i + 1].lowercase().trim(',', '.', ';', ':')
                if (a.length > 1 && a == c) {
                    issues.add(WriterProofingIssue(b.id, "Grammar", "Repeated word \"$a\"", text.take(60)))
                    break
                }
            }
            val firstChar = text.trimStart().firstOrNull()
            if (firstChar != null && firstChar.isLowerCase() && b.type != BlockType.BULLET && b.type != BlockType.CHECKLIST) {
                issues.add(WriterProofingIssue(b.id, "Capitalization", "Sentence starts with lowercase letter", text.take(60)))
            }
            if (b.type == BlockType.PARAGRAPH && words.size > 38) {
                issues.add(WriterProofingIssue(b.id, "Clarity", "Long sentence (${words.size} words). Consider splitting.", text.take(60)))
            }
        }
        return issues
    }
}

data class MailMergeRecipient(
    val firstName: String = "Alex",
    val company: String = "CAM Partners",
    val role: String = "Operations Lead"
)

fun transformCase(text: String, mode: String): String = when (mode) {
    "UPPER" -> text.uppercase()
    "LOWER" -> text.lowercase()
    "TITLE" -> text.split(" ").joinToString(" ") { w ->
        w.lowercase().replaceFirstChar { it.uppercase() }
    }
    "SENTENCE" -> text.lowercase().replaceFirstChar { it.uppercase() }
    else -> text
}

/**
 * Authentic Horizontal Centimeter Ruler (1..17 cm A4) with margin zones & indent markers.
 */
@Composable
fun WriterHorizontalRuler(
    paperWidthDp: Dp,
    marginDp: Dp,
    paperSize: PaperSizePreset
) {
    val chrome = LocalOfficeChromeColors.current
    val cmMax = when (paperSize) {
        PaperSizePreset.A5 -> 12
        PaperSizePreset.A4 -> 17
        else -> 18
    }
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .height(24.dp)
            .background(if (chrome.isDark) Color(0xFF1A2638) else Color(0xFFF3F4F6)),
        contentAlignment = Alignment.Center
    ) {
        Box(
            modifier = Modifier
                .widthIn(max = paperWidthDp)
                .fillMaxWidth()
                .height(20.dp)
                .background(if (chrome.isDark) Color(0xFF263449) else Color(0xFFE5E7EB))
        ) {
            // Printable active white region
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .fillMaxHeight()
                    .padding(horizontal = marginDp)
                    .background(if (chrome.isDark) Color(0xFF0F172A) else Color.White)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth().fillMaxHeight().padding(horizontal = 2.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    for (cm in 0..cmMax) {
                        Column(horizontalAlignment = Alignment.CenterHorizontally) {
                            Text(
                                text = if (cm == 0) "│" else "$cm",
                                style = MaterialTheme.typography.labelSmall.copy(
                                    fontFamily = JetBrainsMonoFontFamily,
                                    fontSize = 8.sp,
                                    fontWeight = FontWeight.Medium
                                ),
                                color = if (chrome.isDark) Color(0xFF94A3B8) else Color(0xFF4B5563)
                            )
                        }
                    }
                }
                // Classic left first-line indent triangle marker
                Canvas(modifier = Modifier.width(12.dp).height(18.dp).align(Alignment.TopStart)) {
                    val topTri = Path().apply {
                        moveTo(0f, 0f); lineTo(12f, 0f); lineTo(6f, 7f); close()
                    }
                    val botTri = Path().apply {
                        moveTo(6f, 11f); lineTo(12f, 18f); lineTo(0f, 18f); close()
                    }
                    drawPath(topTri, Color(0xFF64748B))
                    drawPath(botTri, Color(0xFF64748B))
                }
            }
        }
        HorizontalDivider(
            color = chrome.border,
            modifier = Modifier.align(Alignment.BottomCenter)
        )
    }
}

/**
 * Authentic Vertical Centimeter Ruler along left side of A4 page viewport.
 */
@Composable
fun WriterVerticalRuler(
    marginDp: Dp,
    modifier: Modifier = Modifier
) {
    val chrome = LocalOfficeChromeColors.current
    Box(
        modifier = modifier
            .width(22.dp)
            .fillMaxHeight()
            .background(if (chrome.isDark) Color(0xFF1A2638) else Color(0xFFF3F4F6))
    ) {
        Column(
            modifier = Modifier
                .fillMaxHeight()
                .fillMaxWidth()
                .padding(vertical = marginDp.coerceAtMost(32.dp)),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.SpaceBetween
        ) {
            for (cm in 1..12) {
                Text(
                    text = "$cm",
                    style = MaterialTheme.typography.labelSmall.copy(
                        fontFamily = JetBrainsMonoFontFamily,
                        fontSize = 8.sp
                    ),
                    color = if (chrome.isDark) Color(0xFF94A3B8) else Color(0xFF4B5563)
                )
            }
        }
        VerticalDivider(color = chrome.border, modifier = Modifier.align(Alignment.CenterEnd))
    }
}
