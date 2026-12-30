package com.example.ui.writer

import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.input.OffsetMapping
import androidx.compose.ui.text.input.TransformedText
import androidx.compose.ui.text.input.VisualTransformation
import com.example.data.BlockType
import com.example.data.WriterBlock
import kotlin.math.ceil
import kotlin.math.max

/**
 * Splits a document's blocks into realistic desktop-style Word pages based on
 * explicit page breaks, line count, font size, line spacing, and usable page height.
 * When text or Enter presses reach the bottom of a page, a new page sheet is created automatically.
 */
object WriterPaginationEngine {

    data class PagedBlock(
        val block: WriterBlock,
        val globalIndex: Int,
        val listNumber: Int
    )

    fun paginate(
        blocks: List<WriterBlock>,
        usableHeightDp: Float,
        usableWidthDp: Float,
        lineSpacingMult: Float,
        spaceAfterPt: Float
    ): List<List<PagedBlock>> {
        if (blocks.isEmpty()) return listOf(emptyList())

        val safeHeight = usableHeightDp.coerceAtLeast(240f)
        val pages = mutableListOf<MutableList<PagedBlock>>()
        var currentPage = mutableListOf<PagedBlock>()
        var usedHeight = 0f
        var runningListNum = 0

        blocks.forEachIndexed { idx, block ->
            if (block.type == BlockType.NUMBERED) {
                runningListNum++
            } else if (!RichBlockCodec.isRichMarker(block.text)) {
                runningListNum = 0
            }

            // Explicit manual page break always starts a fresh paper sheet
            if (block.text.trim() == RichBlockCodec.PAGE_BREAK) {
                if (currentPage.isNotEmpty()) {
                    pages.add(currentPage)
                    currentPage = mutableListOf()
                    usedHeight = 0f
                } else {
                    pages.add(mutableListOf())
                }
                return@forEachIndexed
            }

            val estHeight = estimateBlockHeightDp(
                block = block,
                usableWidthDp = usableWidthDp,
                lineSpacingMult = lineSpacingMult,
                spaceAfterPt = spaceAfterPt
            )

            if (currentPage.isNotEmpty() && usedHeight + estHeight > safeHeight) {
                pages.add(currentPage)
                currentPage = mutableListOf()
                usedHeight = 0f
            }

            currentPage.add(
                PagedBlock(
                    block = block,
                    globalIndex = idx,
                    listNumber = max(1, runningListNum)
                )
            )
            usedHeight += estHeight
        }

        if (currentPage.isNotEmpty() || pages.isEmpty()) {
            pages.add(currentPage)
        }
        return pages
    }

    /**
     * Estimates how many pages a single overflowing text block would span visually
     * when the user keeps pressing Enter or typing continuously past the bottom of a page.
     */
    fun estimateBlockHeightDp(
        block: WriterBlock,
        usableWidthDp: Float,
        lineSpacingMult: Float,
        spaceAfterPt: Float
    ): Float {
        if (RichBlockCodec.isRichMarker(block.text)) {
            return when {
                block.text.startsWith("[[PIC|") -> 220f
                block.text.startsWith("[[CHART|") -> 185f
                block.text.startsWith("[[SMART|") -> 140f
                block.text.startsWith("[[MODEL3D|") -> 150f
                block.text.startsWith("[[SHAPE|") -> 110f
                block.text.startsWith("[[SIG|") -> 90f
                else -> 88f
            }
        }
        if (block.type == BlockType.DIVIDER) return 22f
        if (block.type == BlockType.TABLE) {
            val rows = block.text.split("\n").count { it.isNotBlank() }.coerceAtLeast(1)
            return 28f + rows * 30f
        }

        val fontSp = block.fontSize.toFloat().coerceIn(8f, 44f)
        val lineHeightDp = fontSp * lineSpacingMult.coerceAtLeast(1.0f) * 1.18f
        val avgCharWidthDp = fontSp * 0.52f
        val charsPerLine = (usableWidthDp / avgCharWidthDp).coerceAtLeast(16f)

        val paragraphs = block.text.split('\n')
        var totalLines = 0
        paragraphs.forEach { para ->
            totalLines += if (para.isEmpty()) 1 else ceil(para.length / charsPerLine).toInt().coerceAtLeast(1)
        }
        val extraAfter = (spaceAfterPt * 0.45f).coerceAtLeast(2f)
        return totalLines * lineHeightDp + extraAfter
    }

    /**
     * Visual helper to display Word-style formatting marks (· for spaces, ¶ for paragraph breaks)
     * without mutating the underlying document text or selection offsets!
     */
    val formattingMarksTransformation = VisualTransformation { text ->
        val transformed = text.text
            .replace(' ', '·')
            .replace('\n', '↵')
        TransformedText(
            AnnotatedString(transformed),
            OffsetMapping.Identity
        )
    }

    /**
     * Visual helper to split a single overflowing block visually by blank-page separators
     * when continuous typing inside one BasicTextField exceeds page height.
     */
    fun computeOverflowExtraPages(
        blocks: List<WriterBlock>,
        usableHeightDp: Float,
        usableWidthDp: Float,
        lineSpacingMult: Float,
        spaceAfterPt: Float
    ): Int {
        val total = blocks.sumOf {
            estimateBlockHeightDp(it, usableWidthDp, lineSpacingMult, spaceAfterPt).toDouble()
        }.toFloat()
        val safeHeight = usableHeightDp.coerceAtLeast(240f)
        return (ceil(total / safeHeight).toInt()).coerceAtLeast(1)
    }
}
