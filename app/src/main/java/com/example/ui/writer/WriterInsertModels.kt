package com.example.ui.writer

import android.content.ActivityNotFoundException
import android.content.Context
import android.content.Intent
import android.net.Uri
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowForward
import androidx.compose.material.icons.rounded.Bookmark
import androidx.compose.material.icons.rounded.BrokenImage
import androidx.compose.material.icons.rounded.Code
import androidx.compose.material.icons.rounded.Description
import androidx.compose.material.icons.rounded.Draw
import androidx.compose.material.icons.rounded.Link
import androidx.compose.material.icons.rounded.OpenInNew
import androidx.compose.material.icons.rounded.PlayCircleFilled
import androidx.compose.material.icons.rounded.Star
import androidx.compose.material.icons.rounded.Verified
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.compose.AsyncImage
import com.example.ui.theme.JetBrainsMonoFontFamily
import com.example.ui.theme.PdfRed
import com.example.ui.theme.SheetGreen
import com.example.ui.theme.SlidesOrange
import com.example.ui.theme.SourceSerifFontFamily
import com.example.ui.theme.WriterBlue
import com.example.ui.theme.parseHexColor
import kotlin.math.min

enum class DropCapMode(val label: String) {
    NONE("None"),
    DROPPED("Dropped"),
    IN_MARGIN("In Margin")
}

enum class PageNumberPosition(val label: String) {
    HIDDEN("None"),
    BOTTOM_RIGHT("Bottom Right"),
    BOTTOM_CENTER("Bottom Center"),
    TOP_RIGHT("Top Right"),
    TOP_LEFT("Top Left")
}

/**
 * Structured marker encoder/decoder stored inside WriterBlock.text so every rich
 * Insert item persists reliably inside Firestore without modifying security rules.
 */
object RichBlockCodec {
    const val PAGE_BREAK = "[[PAGEBREAK]]"

    fun picture(uri: String, caption: String) = "[[PIC|$uri|$caption]]"
    fun shape(kind: String, label: String, colorHex: String) = "[[SHAPE|$kind|$label|$colorHex]]"
    fun iconBadge(iconName: String, label: String, colorHex: String) = "[[ICON|$iconName|$label|$colorHex]]"
    fun model3D(kind: String, label: String) = "[[MODEL3D|$kind|$label]]"
    fun smartArt(layout: String, itemsCsv: String) = "[[SMARTART|$layout|$itemsCsv]]"
    fun chart(kind: String, title: String, pairsCsv: String) = "[[CHART|$kind|$title|$pairsCsv]]"
    fun video(url: String, title: String) = "[[VIDEO|$url|$title]]"
    fun link(url: String, label: String) = "[[LINK|$url|$label]]"
    fun bookmark(name: String, note: String) = "[[BOOKMARK|$name|$note]]"
    fun crossRef(targetId: String, label: String) = "[[XREF|$targetId|$label]]"
    fun textBox(style: String, body: String) = "[[TEXTBOX|$style|$body]]"
    fun wordArt(style: String, text: String) = "[[WORDART|$style|$text]]"
    fun equation(formula: String, caption: String) = "[[EQ|$formula|$caption]]"
    fun signature(name: String, role: String, dateStr: String, strokes: String) = "[[SIG|$name|$role|$dateStr|$strokes]]"
    fun embedObject(kind: String, title: String, payload: String) = "[[OBJECT|$kind|$title|$payload]]"

    fun isRichMarker(text: String): Boolean = text.startsWith("[[") && text.endsWith("]]")

    fun extractPlainSummary(text: String): String {
        if (!isRichMarker(text)) return text
        val inner = text.removePrefix("[[").removeSuffix("]]")
        val parts = inner.split("|")
        return when (parts.firstOrNull()) {
            "PAGEBREAK" -> "— Page Break —"
            "PIC" -> "Image: ${parts.getOrNull(2).orEmpty().ifBlank { "Picture" }}"
            "SHAPE" -> "Shape: ${parts.getOrNull(2).orEmpty()}"
            "ICON" -> "Icon: ${parts.getOrNull(2).orEmpty()}"
            "MODEL3D" -> "3D Model: ${parts.getOrNull(2).orEmpty()}"
            "SMARTART" -> "Diagram: ${parts.getOrNull(2).orEmpty()}"
            "CHART" -> "Chart: ${parts.getOrNull(2).orEmpty()}"
            "VIDEO" -> "Video: ${parts.getOrNull(2).orEmpty()}"
            "LINK" -> parts.getOrNull(2).orEmpty().ifBlank { parts.getOrNull(1).orEmpty() }
            "BOOKMARK" -> "Bookmark: ${parts.getOrNull(1).orEmpty()}"
            "XREF" -> "Reference: ${parts.getOrNull(2).orEmpty()}"
            "TEXTBOX" -> parts.getOrNull(2).orEmpty()
            "WORDART" -> parts.getOrNull(2).orEmpty()
            "EQ" -> parts.getOrNull(1).orEmpty()
            "SIG" -> "Signature: ${parts.getOrNull(1).orEmpty()}"
            "OBJECT" -> "${parts.getOrNull(2).orEmpty()}: ${parts.getOrNull(3).orEmpty()}"
            else -> text
        }
    }
}

@Composable
fun WriterRichBlockCard(
    context: Context,
    rawText: String,
    accent: Color,
    onJumpToBlock: (String) -> Unit,
    onToast: (String) -> Unit
) {
    val inner = rawText.removePrefix("[[").removeSuffix("]]")
    val parts = inner.split("|")
    when (parts.firstOrNull()) {
        "PAGEBREAK" -> PageBreakVisual(accent)
        "PIC" -> PictureVisual(parts.getOrNull(1).orEmpty(), parts.getOrNull(2).orEmpty())
        "SHAPE" -> ShapeVisual(parts.getOrNull(1).orEmpty(), parts.getOrNull(2).orEmpty(), parts.getOrNull(3).orEmpty())
        "ICON" -> IconBadgeVisual(parts.getOrNull(1).orEmpty(), parts.getOrNull(2).orEmpty(), parts.getOrNull(3).orEmpty())
        "MODEL3D" -> Model3DVisual(parts.getOrNull(1).orEmpty(), parts.getOrNull(2).orEmpty(), accent)
        "SMARTART" -> SmartArtVisual(parts.getOrNull(1).orEmpty(), parts.getOrNull(2).orEmpty(), accent)
        "CHART" -> ChartVisual(parts.getOrNull(1).orEmpty(), parts.getOrNull(2).orEmpty(), parts.getOrNull(3).orEmpty())
        "VIDEO" -> OnlineVideoVisual(context, parts.getOrNull(1).orEmpty(), parts.getOrNull(2).orEmpty(), onToast)
        "LINK" -> HyperlinkVisual(context, parts.getOrNull(1).orEmpty(), parts.getOrNull(2).orEmpty(), onToast)
        "BOOKMARK" -> BookmarkVisual(parts.getOrNull(1).orEmpty(), parts.getOrNull(2).orEmpty(), accent)
        "XREF" -> CrossRefVisual(parts.getOrNull(1).orEmpty(), parts.getOrNull(2).orEmpty(), accent, onJumpToBlock)
        "TEXTBOX" -> TextBoxVisual(parts.getOrNull(1).orEmpty(), parts.getOrNull(2).orEmpty(), accent)
        "WORDART" -> WordArtVisual(parts.getOrNull(1).orEmpty(), parts.getOrNull(2).orEmpty())
        "EQ" -> EquationVisual(parts.getOrNull(1).orEmpty(), parts.getOrNull(2).orEmpty())
        "SIG" -> SignatureVisual(parts.getOrNull(1).orEmpty(), parts.getOrNull(2).orEmpty(), parts.getOrNull(3).orEmpty(), parts.getOrNull(4).orEmpty())
        "OBJECT" -> EmbedObjectVisual(parts.getOrNull(1).orEmpty(), parts.getOrNull(2).orEmpty(), parts.getOrNull(3).orEmpty(), accent)
        else -> Text(rawText, style = MaterialTheme.typography.bodyMedium)
    }
}

@Composable
private fun PageBreakVisual(accent: Color) {
    Row(
        modifier = Modifier.fillMaxWidth().padding(vertical = 12.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        HorizontalDivider(modifier = Modifier.weight(1f), color = accent.copy(alpha = 0.45f), thickness = 1.dp)
        Text("PAGE BREAK", style = MaterialTheme.typography.labelSmall.copy(fontFamily = JetBrainsMonoFontFamily, letterSpacing = 1.5.sp), color = accent)
        HorizontalDivider(modifier = Modifier.weight(1f), color = accent.copy(alpha = 0.45f), thickness = 1.dp)
    }
}

@Composable
private fun PictureVisual(uriStr: String, caption: String) {
    Column(
        modifier = Modifier.fillMaxWidth().padding(vertical = 6.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Surface(
            shape = RoundedCornerShape(8.dp),
            border = BorderStroke(1.dp, Color(0xFFE2E8F0)),
            color = Color(0xFFF8FAFC),
            modifier = Modifier.fillMaxWidth()
        ) {
            if (uriStr.isNotBlank()) {
                AsyncImage(
                    model = Uri.parse(uriStr),
                    contentDescription = caption.ifBlank { "Inserted image" },
                    contentScale = ContentScale.Fit,
                    modifier = Modifier.fillMaxWidth().height(220.dp).padding(6.dp)
                )
            } else {
                Box(modifier = Modifier.fillMaxWidth().height(120.dp), contentAlignment = Alignment.Center) {
                    Icon(Icons.Rounded.BrokenImage, contentDescription = null, tint = Color(0xFF94A3B8), modifier = Modifier.size(32.dp))
                }
            }
        }
        if (caption.isNotBlank()) {
            Spacer(Modifier.height(4.dp))
            Text(caption, style = MaterialTheme.typography.labelSmall, fontStyle = FontStyle.Italic, color = Color(0xFF64748B))
        }
    }
}

@Composable
private fun ShapeVisual(kind: String, label: String, colorHex: String) {
    val fill = parseHexColor(colorHex, WriterBlue)
    Box(
        modifier = Modifier.fillMaxWidth().padding(vertical = 6.dp),
        contentAlignment = Alignment.Center
    ) {
        when (kind) {
            "CIRCLE" -> Box(
                modifier = Modifier.size(110.dp).clip(CircleShape).background(fill.copy(alpha = 0.16f)).border(2.dp, fill, CircleShape),
                contentAlignment = Alignment.Center
            ) {
                Text(label, color = fill, fontWeight = FontWeight.Bold, textAlign = TextAlign.Center, modifier = Modifier.padding(10.dp), fontSize = 12.sp)
            }
            "ARROW" -> Surface(shape = RoundedCornerShape(topEnd = 24.dp, bottomEnd = 24.dp, topStart = 4.dp, bottomStart = 4.dp), color = fill) {
                Row(modifier = Modifier.padding(horizontal = 20.dp, vertical = 12.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(label, color = Color.White, fontWeight = FontWeight.Bold, fontSize = 13.sp)
                    Icon(Icons.AutoMirrored.Rounded.ArrowForward, null, tint = Color.White, modifier = Modifier.size(18.dp))
                }
            }
            "STAR" -> Surface(shape = RoundedCornerShape(20.dp), color = fill.copy(alpha = 0.15f), border = BorderStroke(2.dp, fill)) {
                Row(modifier = Modifier.padding(horizontal = 16.dp, vertical = 10.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Icon(Icons.Rounded.Star, null, tint = fill, modifier = Modifier.size(22.dp))
                    Text(label, color = fill, fontWeight = FontWeight.Bold, fontSize = 13.sp)
                }
            }
            "DIAMOND" -> Box(modifier = Modifier.size(120.dp), contentAlignment = Alignment.Center) {
                Canvas(modifier = Modifier.size(100.dp)) {
                    val path = Path().apply {
                        moveTo(size.width / 2f, 0f)
                        lineTo(size.width, size.height / 2f)
                        lineTo(size.width / 2f, size.height)
                        lineTo(0f, size.height / 2f)
                        close()
                    }
                    drawPath(path, fill.copy(alpha = 0.16f))
                    drawPath(path, fill, style = Stroke(width = 4f))
                }
                Text(label, color = fill, fontWeight = FontWeight.Bold, fontSize = 11.sp, textAlign = TextAlign.Center, modifier = Modifier.padding(14.dp))
            }
            else -> Surface(
                shape = RoundedCornerShape(if (kind == "ROUNDED") 14.dp else 4.dp),
                color = fill.copy(alpha = 0.14f),
                border = BorderStroke(2.dp, fill),
                modifier = Modifier.fillMaxWidth(0.75f)
            ) {
                Text(
                    label,
                    color = fill,
                    fontWeight = FontWeight.Bold,
                    textAlign = TextAlign.Center,
                    modifier = Modifier.padding(horizontal = 18.dp, vertical = 14.dp)
                )
            }
        }
    }
}

@Composable
private fun IconBadgeVisual(iconSymbol: String, label: String, colorHex: String) {
    val tint = parseHexColor(colorHex, WriterBlue)
    Surface(
        shape = RoundedCornerShape(10.dp),
        color = tint.copy(alpha = 0.08f),
        border = BorderStroke(1.dp, tint.copy(alpha = 0.25f)),
        modifier = Modifier.padding(vertical = 4.dp)
    ) {
        Row(modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            Box(modifier = Modifier.size(34.dp).clip(CircleShape).background(tint), contentAlignment = Alignment.Center) {
                Text(iconSymbol, color = Color.White, fontSize = 16.sp, fontWeight = FontWeight.Bold)
            }
            Text(label, style = MaterialTheme.typography.labelLarge, color = Color(0xFF0F172A))
        }
    }
}

@Composable
private fun Model3DVisual(kind: String, label: String, accent: Color) {
    Surface(
        shape = RoundedCornerShape(10.dp),
        color = Color(0xFFF8FAFC),
        border = BorderStroke(1.dp, Color(0xFFCBD5E1)),
        modifier = Modifier.fillMaxWidth().padding(vertical = 6.dp)
    ) {
        Row(
            modifier = Modifier.padding(14.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            Canvas(modifier = Modifier.size(72.dp)) {
                val cx = size.width / 2f
                val cy = size.height / 2f
                val r = size.minDimension * 0.42f
                when (kind) {
                    "PYRAMID" -> {
                        val left = Path().apply { moveTo(cx, cy - r); lineTo(cx - r, cy + r * 0.6f); lineTo(cx, cy + r * 0.9f); close() }
                        val right = Path().apply { moveTo(cx, cy - r); lineTo(cx + r, cy + r * 0.6f); lineTo(cx, cy + r * 0.9f); close() }
                        drawPath(left, accent.copy(alpha = 0.75f))
                        drawPath(right, accent.copy(alpha = 0.45f))
                    }
                    "SPHERE" -> {
                        drawCircle(
                            brush = Brush.radialGradient(listOf(Color.White, accent, accent.copy(alpha = 0.7f)), center = Offset(cx - r * 0.3f, cy - r * 0.3f), radius = r * 1.4f),
                            radius = r
                        )
                    }
                    else -> {
                        // Isometric 3D Cube
                        val top = Path().apply { moveTo(cx, cy - r); lineTo(cx + r * 0.9f, cy - r * 0.45f); lineTo(cx, cy + 4f); lineTo(cx - r * 0.9f, cy - r * 0.45f); close() }
                        val left = Path().apply { moveTo(cx - r * 0.9f, cy - r * 0.45f); lineTo(cx, cy + 4f); lineTo(cx, cy + r); lineTo(cx - r * 0.9f, cy + r * 0.45f); close() }
                        val right = Path().apply { moveTo(cx + r * 0.9f, cy - r * 0.45f); lineTo(cx, cy + 4f); lineTo(cx, cy + r); lineTo(cx + r * 0.9f, cy + r * 0.45f); close() }
                        drawPath(top, accent.copy(alpha = 0.38f))
                        drawPath(left, accent.copy(alpha = 0.88f))
                        drawPath(right, accent.copy(alpha = 0.62f))
                    }
                }
            }
            Column {
                Text("3D Model • $kind", style = MaterialTheme.typography.labelSmall, color = accent, fontWeight = FontWeight.Bold)
                Text(label, style = MaterialTheme.typography.titleSmall, color = Color(0xFF0F172A))
                Text("Vector isometric object", style = MaterialTheme.typography.bodySmall, color = Color(0xFF64748B))
            }
        }
    }
}

@Composable
private fun SmartArtVisual(layout: String, itemsCsv: String, accent: Color) {
    val steps = itemsCsv.split(",").map { it.trim() }.filter { it.isNotEmpty() }.ifEmpty { listOf("Step 1", "Step 2", "Step 3") }
    val palette = listOf(accent, SheetGreen, SlidesOrange, Color(0xFF7C3AED))
    Surface(
        shape = RoundedCornerShape(10.dp),
        color = Color(0xFFF8FAFC),
        border = BorderStroke(1.dp, Color(0xFFE2E8F0)),
        modifier = Modifier.fillMaxWidth().padding(vertical = 6.dp)
    ) {
        Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Text("SmartArt • $layout", style = MaterialTheme.typography.labelSmall, color = accent, fontWeight = FontWeight.Bold)
            when (layout) {
                "HIERARCHY" -> {
                    Column(horizontalAlignment = Alignment.CenterHorizontally, modifier = Modifier.fillMaxWidth()) {
                        Surface(shape = RoundedCornerShape(8.dp), color = accent) {
                            Text(steps.first(), color = Color.White, modifier = Modifier.padding(horizontal = 16.dp, vertical = 6.dp), fontSize = 12.sp, fontWeight = FontWeight.Bold)
                        }
                        Box(modifier = Modifier.width(2.dp).height(10.dp).background(accent.copy(alpha = 0.5f)))
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            steps.drop(1).forEachIndexed { idx, s ->
                                Surface(shape = RoundedCornerShape(8.dp), color = palette[(idx + 1) % palette.size].copy(alpha = 0.16f), border = BorderStroke(1.dp, palette[(idx + 1) % palette.size])) {
                                    Text(s, modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp), fontSize = 11.sp, fontWeight = FontWeight.SemiBold, color = Color(0xFF0F172A))
                                }
                            }
                        }
                    }
                }
                else -> {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(4.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        steps.forEachIndexed { idx, s ->
                            Surface(
                                shape = RoundedCornerShape(8.dp),
                                color = palette[idx % palette.size],
                                modifier = Modifier.weight(1f)
                            ) {
                                Text(s, color = Color.White, fontSize = 11.sp, fontWeight = FontWeight.SemiBold, textAlign = TextAlign.Center, modifier = Modifier.padding(horizontal = 6.dp, vertical = 10.dp))
                            }
                            if (idx < steps.lastIndex) {
                                Icon(Icons.AutoMirrored.Rounded.ArrowForward, null, tint = Color(0xFF64748B), modifier = Modifier.size(14.dp))
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun ChartVisual(kind: String, title: String, pairsCsv: String) {
    val entries = pairsCsv.split(",").mapNotNull { token ->
        val kv = token.split("=")
        val v = kv.getOrNull(1)?.trim()?.toFloatOrNull() ?: return@mapNotNull null
        kv.getOrNull(0)?.trim().orEmpty() to v
    }.ifEmpty { listOf("Q1" to 42f, "Q2" to 68f, "Q3" to 55f, "Q4" to 89f) }

    val colors = listOf(WriterBlue, SheetGreen, SlidesOrange, Color(0xFF7C3AED), PdfRed)
    val maxVal = entries.maxOf { it.second }.coerceAtLeast(1f)

    Surface(
        shape = RoundedCornerShape(10.dp),
        color = Color.White,
        border = BorderStroke(1.dp, Color(0xFFCBD5E1)),
        modifier = Modifier.fillMaxWidth().padding(vertical = 6.dp)
    ) {
        Column(modifier = Modifier.padding(14.dp)) {
            Text(title.ifBlank { "Chart" }, style = MaterialTheme.typography.titleSmall, color = Color(0xFF0F172A))
            Spacer(Modifier.height(10.dp))
            when (kind) {
                "PIE" -> {
                    val total = entries.sumOf { it.second.toDouble() }.toFloat().coerceAtLeast(1f)
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(16.dp)) {
                        Canvas(modifier = Modifier.size(110.dp)) {
                            var start = -90f
                            entries.forEachIndexed { i, (_, v) ->
                                val sweep = (v / total) * 360f
                                drawArc(colors[i % colors.size], start, sweep, useCenter = true)
                                start += sweep
                            }
                        }
                        Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                            entries.forEachIndexed { i, (k, v) ->
                                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                    Box(Modifier.size(10.dp).background(colors[i % colors.size], CircleShape))
                                    Text("$k: ${v.toInt()}", fontSize = 11.sp, color = Color(0xFF334155))
                                }
                            }
                        }
                    }
                }
                "LINE" -> {
                    Canvas(modifier = Modifier.fillMaxWidth().height(120.dp)) {
                        val stepX = if (entries.size > 1) size.width / (entries.size - 1) else size.width
                        val path = Path()
                        entries.forEachIndexed { i, (_, v) ->
                            val x = i * stepX
                            val y = size.height - (v / maxVal) * (size.height - 16f) - 8f
                            if (i == 0) path.moveTo(x, y) else path.lineTo(x, y)
                            drawCircle(WriterBlue, radius = 6f, center = Offset(x, y))
                        }
                        drawPath(path, WriterBlue, style = Stroke(width = 4f, cap = StrokeCap.Round, join = StrokeJoin.Round))
                    }
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                        entries.forEach { (k, v) -> Text("$k (${v.toInt()})", fontSize = 10.sp, color = Color(0xFF64748B)) }
                    }
                }
                else -> {
                    Canvas(modifier = Modifier.fillMaxWidth().height(120.dp)) {
                        val slot = size.width / entries.size
                        val barW = slot * 0.56f
                        entries.forEachIndexed { i, (_, v) ->
                            val barH = (v / maxVal) * (size.height - 12f)
                            val x = i * slot + (slot - barW) / 2f
                            drawRoundRect(
                                color = colors[i % colors.size],
                                topLeft = Offset(x, size.height - barH),
                                size = Size(barW, barH),
                                cornerRadius = CornerRadius(6f, 6f)
                            )
                        }
                    }
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceAround) {
                        entries.forEach { (k, v) ->
                            Text("$k\n${v.toInt()}", fontSize = 10.sp, color = Color(0xFF475569), textAlign = TextAlign.Center)
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun OnlineVideoVisual(context: Context, url: String, title: String, onToast: (String) -> Unit) {
    Surface(
        shape = RoundedCornerShape(10.dp),
        color = Color(0xFF0F172A),
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 6.dp)
            .clickable { openSafeUrl(context, url, onToast) }
    ) {
        Row(modifier = Modifier.padding(16.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            Icon(Icons.Rounded.PlayCircleFilled, null, tint = Color(0xFFEF4444), modifier = Modifier.size(40.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(title.ifBlank { "Online Video" }, color = Color.White, fontWeight = FontWeight.Bold, fontSize = 14.sp)
                Text(url, color = Color(0xFF94A3B8), fontSize = 11.sp, maxLines = 1)
            }
            Icon(Icons.Rounded.OpenInNew, null, tint = Color.White, modifier = Modifier.size(18.dp))
        }
    }
}

@Composable
private fun HyperlinkVisual(context: Context, url: String, label: String, onToast: (String) -> Unit) {
    Row(
        modifier = Modifier
            .padding(vertical = 4.dp)
            .clickable { openSafeUrl(context, url, onToast) },
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(6.dp)
    ) {
        Icon(Icons.Rounded.Link, null, tint = WriterBlue, modifier = Modifier.size(16.dp))
        Text(
            text = label.ifBlank { url },
            color = WriterBlue,
            textDecoration = TextDecoration.Underline,
            style = MaterialTheme.typography.bodyMedium
        )
    }
}

@Composable
private fun BookmarkVisual(name: String, note: String, accent: Color) {
    Surface(shape = RoundedCornerShape(8.dp), color = accent.copy(alpha = 0.08f), modifier = Modifier.padding(vertical = 4.dp)) {
        Row(modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            Icon(Icons.Rounded.Bookmark, null, tint = accent, modifier = Modifier.size(16.dp))
            Text("Bookmark: $name", style = MaterialTheme.typography.labelMedium, color = accent, fontWeight = FontWeight.Bold)
            if (note.isNotBlank()) Text("— $note", style = MaterialTheme.typography.bodySmall, color = Color(0xFF475569))
        }
    }
}

@Composable
private fun CrossRefVisual(targetId: String, label: String, accent: Color, onJumpToBlock: (String) -> Unit) {
    Surface(
        shape = RoundedCornerShape(6.dp),
        color = accent.copy(alpha = 0.06f),
        border = BorderStroke(1.dp, accent.copy(alpha = 0.3f)),
        modifier = Modifier.padding(vertical = 3.dp).clickable { onJumpToBlock(targetId) }
    ) {
        Text("↗ See: $label", modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp), color = accent, fontSize = 12.sp, fontWeight = FontWeight.SemiBold)
    }
}

@Composable
private fun TextBoxVisual(style: String, body: String, accent: Color) {
    val bg = when (style) {
        "SIDEBAR" -> Color(0xFFF1F5F9)
        "ACCENT" -> accent.copy(alpha = 0.1f)
        else -> Color.White
    }
    Surface(
        shape = RoundedCornerShape(8.dp),
        color = bg,
        border = BorderStroke(1.5.dp, if (style == "ACCENT") accent else Color(0xFF94A3B8)),
        modifier = Modifier.fillMaxWidth().padding(vertical = 6.dp)
    ) {
        Text(body, style = MaterialTheme.typography.bodyMedium, color = Color(0xFF0F172A), modifier = Modifier.padding(14.dp))
    }
}

@Composable
private fun WordArtVisual(style: String, text: String) {
    val brush = when (style) {
        "CORAL" -> Brush.linearGradient(listOf(Color(0xFFEA580C), Color(0xFFDC2626)))
        "EMERALD" -> Brush.linearGradient(listOf(Color(0xFF059669), Color(0xFF0D9488)))
        "SLATE" -> Brush.linearGradient(listOf(Color(0xFF0F172A), Color(0xFF475569)))
        else -> Brush.linearGradient(listOf(Color(0xFF1E3A8A), Color(0xFF2563EB)))
    }
    Text(
        text = text,
        style = MaterialTheme.typography.headlineLarge.copy(brush = brush, fontWeight = FontWeight.Black, letterSpacing = 0.5.sp),
        textAlign = TextAlign.Center,
        modifier = Modifier.fillMaxWidth().padding(vertical = 8.dp)
    )
}

@Composable
private fun EquationVisual(formula: String, caption: String) {
    Surface(
        shape = RoundedCornerShape(8.dp),
        color = Color(0xFFF8FAFC),
        border = BorderStroke(1.dp, Color(0xFFE2E8F0)),
        modifier = Modifier.fillMaxWidth().padding(vertical = 6.dp)
    ) {
        Column(modifier = Modifier.padding(14.dp), horizontalAlignment = Alignment.CenterHorizontally) {
            Text(
                text = formula,
                fontFamily = SourceSerifFontFamily,
                fontSize = 18.sp,
                fontStyle = FontStyle.Italic,
                fontWeight = FontWeight.SemiBold,
                color = Color(0xFF0F172A),
                textAlign = TextAlign.Center
            )
            if (caption.isNotBlank()) {
                Spacer(Modifier.height(4.dp))
                Text(caption, style = MaterialTheme.typography.labelSmall, color = Color(0xFF64748B))
            }
        }
    }
}

@Composable
private fun SignatureVisual(name: String, role: String, dateStr: String, strokesRaw: String) {
    Column(modifier = Modifier.fillMaxWidth(0.7f).padding(vertical = 8.dp)) {
        if (strokesRaw.isNotBlank()) {
            Canvas(modifier = Modifier.fillMaxWidth().height(64.dp)) {
                val strokes = strokesRaw.split(";")
                strokes.forEach { stroke ->
                    val pts = stroke.split(",").mapNotNull { pair ->
                        val xy = pair.split(":")
                        val x = xy.getOrNull(0)?.toFloatOrNull() ?: return@mapNotNull null
                        val y = xy.getOrNull(1)?.toFloatOrNull() ?: return@mapNotNull null
                        Offset(x * size.width, y * size.height)
                    }
                    if (pts.size >= 2) {
                        val path = Path().apply {
                            moveTo(pts.first().x, pts.first().y)
                            pts.drop(1).forEach { lineTo(it.x, it.y) }
                        }
                        drawPath(path, Color(0xFF1E3A8A), style = Stroke(width = 4f, cap = StrokeCap.Round, join = StrokeJoin.Round))
                    }
                }
            }
        } else {
            Spacer(Modifier.height(24.dp))
        }
        HorizontalDivider(color = Color(0xFF334155), thickness = 1.dp)
        Spacer(Modifier.height(4.dp))
        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
            Column {
                Text(name.ifBlank { "Authorized Signer" }, style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.Bold, color = Color(0xFF0F172A))
                if (role.isNotBlank()) Text(role, style = MaterialTheme.typography.labelSmall, color = Color(0xFF64748B))
            }
            if (dateStr.isNotBlank()) Text(dateStr, style = MaterialTheme.typography.labelSmall.copy(fontFamily = JetBrainsMonoFontFamily), color = Color(0xFF64748B))
        }
    }
}

@Composable
private fun EmbedObjectVisual(kind: String, title: String, payload: String, accent: Color) {
    Surface(
        shape = RoundedCornerShape(8.dp),
        color = if (kind == "CODE") Color(0xFF0F172A) else Color(0xFFF8FAFC),
        border = BorderStroke(1.dp, if (kind == "CODE") Color(0xFF334155) else Color(0xFFCBD5E1)),
        modifier = Modifier.fillMaxWidth().padding(vertical = 6.dp)
    ) {
        Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                Icon(
                    if (kind == "CODE") Icons.Rounded.Code else Icons.Rounded.Description,
                    null,
                    tint = if (kind == "CODE") Color(0xFF60A5FA) else accent,
                    modifier = Modifier.size(16.dp)
                )
                Text(title, style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.Bold, color = if (kind == "CODE") Color.White else Color(0xFF0F172A))
            }
            Text(
                payload,
                fontFamily = if (kind == "CODE") JetBrainsMonoFontFamily else MaterialTheme.typography.bodySmall.fontFamily,
                fontSize = 11.sp,
                color = if (kind == "CODE") Color(0xFFE2E8F0) else Color(0xFF334155)
            )
        }
    }
}

private fun openSafeUrl(context: Context, rawUrl: String, onToast: (String) -> Unit) {
    val clean = rawUrl.trim().let {
        if (it.startsWith("http://", true) || it.startsWith("https://", true)) it else "https://$it"
    }
    try {
        context.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(clean)))
    } catch (_: ActivityNotFoundException) {
        onToast("No app available to open link")
    }
}
