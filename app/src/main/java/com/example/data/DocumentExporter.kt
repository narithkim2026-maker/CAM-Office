package com.example.data

import android.content.Context
import android.content.Intent
import android.graphics.Color
import android.graphics.Paint
import android.graphics.Typeface
import android.graphics.pdf.PdfDocument
import android.text.Layout
import android.text.StaticLayout
import android.text.TextPaint
import androidx.core.content.FileProvider
import java.io.File
import java.io.FileOutputStream

object DocumentExporter {

    private fun ensureExportDir(context: Context): File {
        val dir = File(context.cacheDir, "exports")
        if (!dir.exists()) dir.mkdirs()
        return dir
    }

    private fun safeFileName(title: String, ext: String): String {
        val base = title.replace(Regex("[^a-zA-Z0-9._-]"), "_").trim('_').ifBlank { "CAM_Office_Doc" }
        return "$base$ext"
    }

    private fun shareFile(context: Context, file: File, mimeType: String, subject: String) {
        val uri = FileProvider.getUriForFile(context, "${context.packageName}.fileprovider", file)
        val intent = Intent(Intent.ACTION_SEND).apply {
            type = mimeType
            putExtra(Intent.EXTRA_STREAM, uri)
            putExtra(Intent.EXTRA_SUBJECT, subject)
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
        }
        val chooser = Intent.createChooser(intent, "Export $subject").apply {
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        context.startActivity(chooser)
    }

    fun exportWriterAsPdf(context: Context, doc: OfficeDocument, blocks: List<WriterBlock>): Result<File> =
        runCatching {
            val pdf = PdfDocument()
            val pageW = 595 // A4 pt
            val pageH = 842
            val margin = 48
            var pageNum = 1
            var page = pdf.startPage(PdfDocument.PageInfo.Builder(pageW, pageH, pageNum).create())
            var canvas = page.canvas
            var y = margin.toFloat()

            val headerPaint = Paint().apply {
                color = Color.rgb(37, 99, 235)
                textSize = 9f
                typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.BOLD)
            }
            canvas.drawText("CAM-Office  •  ${doc.title}", margin.toFloat(), 28f, headerPaint)

            val contentWidth = pageW - margin * 2
            for (block in blocks.sortedBy { it.order }) {
                if (block.type == BlockType.DIVIDER) {
                    val linePaint = Paint().apply { color = Color.rgb(203, 213, 225); strokeWidth = 1f }
                    y += 8f
                    canvas.drawLine(margin.toFloat(), y, (pageW - margin).toFloat(), y, linePaint)
                    y += 14f
                    continue
                }
                val sizePt = when (block.type) {
                    BlockType.TITLE -> 22f
                    BlockType.H1 -> 17f
                    BlockType.H2 -> 14f
                    BlockType.H3 -> 12f
                    else -> block.fontSize.toFloat().coerceIn(9f, 20f)
                }
                val styleFlag = when {
                    block.bold && block.italic -> Typeface.BOLD_ITALIC
                    block.bold || block.type in listOf(BlockType.TITLE, BlockType.H1, BlockType.H2) -> Typeface.BOLD
                    block.italic -> Typeface.ITALIC
                    else -> Typeface.NORMAL
                }
                val prefix = when (block.type) {
                    BlockType.BULLET -> "•  "
                    BlockType.CHECKLIST -> if (block.checked) "☑  " else "☐  "
                    BlockType.NUMBERED -> "${block.order + 1}.  "
                    BlockType.QUOTE -> "│  "
                    else -> ""
                }
                val tp = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
                    color = Color.rgb(15, 23, 42)
                    textSize = sizePt
                    typeface = Typeface.create(
                        if (block.family == DocFontFamily.SERIF) Typeface.SERIF else if (block.family == DocFontFamily.MONO) Typeface.MONOSPACE else Typeface.SANS_SERIF,
                        styleFlag
                    )
                }
                val text = "$prefix${block.text}"
                val layout = StaticLayout.Builder.obtain(text, 0, text.length, tp, contentWidth)
                    .setAlignment(Layout.Alignment.ALIGN_NORMAL)
                    .setLineSpacing(2f, 1.15f)
                    .build()

                if (y + layout.height > pageH - margin) {
                    pdf.finishPage(page)
                    pageNum++
                    page = pdf.startPage(PdfDocument.PageInfo.Builder(pageW, pageH, pageNum).create())
                    canvas = page.canvas
                    y = margin.toFloat()
                    canvas.drawText("CAM-Office  •  ${doc.title}  (Page $pageNum)", margin.toFloat(), 28f, headerPaint)
                }

                canvas.save()
                canvas.translate(margin.toFloat(), y)
                layout.draw(canvas)
                canvas.restore()
                y += layout.height + if (block.type == BlockType.TITLE || block.type == BlockType.H1) 14f else 8f
            }

            pdf.finishPage(page)
            val file = File(ensureExportDir(context), safeFileName(doc.title, ".pdf"))
            FileOutputStream(file).use { pdf.writeTo(it) }
            pdf.close()
            shareFile(context, file, "application/pdf", doc.title)
            file
        }

    fun exportSpreadsheetCsv(context: Context, doc: OfficeDocument, sheetName: String, cells: List<SheetCell>): Result<File> =
        runCatching {
            val csv = SpreadsheetEngine.buildCsv(sheetName, cells)
            val file = File(ensureExportDir(context), safeFileName("${doc.title}_$sheetName", ".csv"))
            file.writeText(csv)
            shareFile(context, file, "text/csv", "${doc.title} ($sheetName)")
            file
        }

    fun exportPresentationAsPdf(context: Context, doc: OfficeDocument, slides: List<PresentationSlide>): Result<File> =
        runCatching {
            val pdf = PdfDocument()
            val pageW = 842 // Landscape A4
            val pageH = 474 // 16:9 ratio
            slides.sortedBy { it.order }.forEachIndexed { idx, slide ->
                val page = pdf.startPage(PdfDocument.PageInfo.Builder(pageW, pageH, idx + 1).create())
                val canvas = page.canvas
                val isDark = slide.bg == SlideBgStyle.DARK
                val bgPaint = Paint().apply {
                    color = if (isDark) Color.rgb(15, 23, 42) else Color.WHITE
                }
                canvas.drawRect(0f, 0f, pageW.toFloat(), pageH.toFloat(), bgPaint)

                val accentBar = Paint().apply { color = Color.rgb(234, 88, 12) }
                canvas.drawRect(0f, 0f, 12f, pageH.toFloat(), accentBar)

                val titlePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                    color = if (isDark) Color.WHITE else Color.rgb(15, 23, 42)
                    textSize = 30f
                    typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.BOLD)
                }
                val subPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                    color = if (isDark) Color.rgb(203, 213, 225) else Color.rgb(71, 85, 105)
                    textSize = 16f
                }
                canvas.drawText(slide.title.take(55), 54f, 108f, titlePaint)
                canvas.drawText(slide.subtitle.take(80), 54f, 146f, subPaint)

                var y = 204f
                slide.bullets.forEach { bullet ->
                    canvas.drawText("•  ${bullet.take(78)}", 64f, y, subPaint)
                    y += 32f
                }

                val footerPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                    color = Color.rgb(148, 163, 184)
                    textSize = 11f
                }
                canvas.drawText("${doc.title}  •  Slide ${idx + 1} / ${slides.size}", 54f, pageH - 28f, footerPaint)
                pdf.finishPage(page)
            }
            val file = File(ensureExportDir(context), safeFileName(doc.title, ".pdf"))
            FileOutputStream(file).use { pdf.writeTo(it) }
            pdf.close()
            shareFile(context, file, "application/pdf", doc.title)
            file
        }

    fun exportPdfReport(context: Context, doc: OfficeDocument, annotations: List<PdfAnnotation>): Result<File> =
        runCatching {
            val pdf = PdfDocument()
            val pageW = 595
            val pageH = 842
            val pageCount = doc.pageCount.toInt().coerceIn(1, 10)
            for (p in 1..pageCount) {
                val page = pdf.startPage(PdfDocument.PageInfo.Builder(pageW, pageH, p).create())
                val canvas = page.canvas
                val headerPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                    color = Color.rgb(220, 38, 38)
                    textSize = 14f
                    typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.BOLD)
                }
                val bodyPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                    color = Color.rgb(15, 23, 42)
                    textSize = 11f
                }
                canvas.drawText("${doc.title}  —  Page $p", 48f, 56f, headerPaint)
                canvas.drawText("Annotated PDF Export generated by CAM-Office", 48f, 78f, bodyPaint)
                val linePaint = Paint().apply { color = Color.rgb(226, 232, 240); strokeWidth = 1f }
                canvas.drawLine(48f, 94f, pageW - 48f, 94f, linePaint)

                val pageAnns = annotations.filter { it.pageNumber.toInt() == p }
                var y = 130f
                if (pageAnns.isEmpty()) {
                    canvas.drawText("No annotations recorded on this page.", 48f, y, bodyPaint)
                } else {
                    pageAnns.forEach { ann ->
                        canvas.drawText("[${ann.type.label}]  ${ann.text}", 48f, y, bodyPaint)
                        y += 24f
                    }
                }
                pdf.finishPage(page)
            }
            val file = File(ensureExportDir(context), safeFileName(doc.title, "_annotated.pdf"))
            FileOutputStream(file).use { pdf.writeTo(it) }
            pdf.close()
            shareFile(context, file, "application/pdf", doc.title)
            file
        }
}
