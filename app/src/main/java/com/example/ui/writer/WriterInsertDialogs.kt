package com.example.ui.writer

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.BlockType
import com.example.data.WriterBlock
import com.example.ui.theme.JetBrainsMonoFontFamily
import com.example.ui.theme.LocalOfficeChromeColors
import com.example.ui.theme.SourceSerifFontFamily
import com.example.ui.theme.WriterBlue
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

@Composable
fun CoverPageDialog(onDismiss: () -> Unit, onSelect: (title: String, subtitle: String, style: String) -> Unit) {
    var title by remember { mutableStateOf("Annual Report 2026") }
    var subtitle by remember { mutableStateOf("Prepared by Operations Team  •  A4 Executive Edition") }
    val presets = listOf(
        "EXECUTIVE" to "Executive Blue",
        "SLATE" to "Minimalist Slate",
        "CORAL" to "Creative Coral",
        "EMERALD" to "Modern Emerald"
    )
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Insert Cover Page") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedTextField(title, { title = it }, label = { Text("Cover Title") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                OutlinedTextField(subtitle, { subtitle = it }, label = { Text("Subtitle / Author") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                presets.forEach { (code, name) ->
                    InsertOptionCard(name, "Apply styled WordArt header & cover block") {
                        onSelect(title, subtitle, code)
                        onDismiss()
                    }
                }
            }
        },
        confirmButton = { TextButton(onClick = onDismiss) { Text("Cancel") } }
    )
}

@Composable
fun ShapesDialog(onDismiss: () -> Unit, onInsert: (kind: String, label: String, colorHex: String) -> Unit) {
    var label by remember { mutableStateOf("Key Milestone") }
    var colorHex by remember { mutableStateOf("#2563EB") }
    val shapes = listOf("RECT" to "Rectangle", "ROUNDED" to "Rounded Box", "CIRCLE" to "Oval / Circle", "ARROW" to "Block Arrow", "STAR" to "Star Banner", "DIAMOND" to "Decision Diamond")
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Insert Shape") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedTextField(label, { label = it }, label = { Text("Shape Text") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    listOf("#2563EB", "#059669", "#EA580C", "#DC2626", "#7C3AED").forEach { hex ->
                        FilterChip(selected = colorHex == hex, onClick = { colorHex = hex }, label = {
                            Box(Modifier.size(12.dp).background(com.example.ui.theme.parseHexColor(hex, WriterBlue), RoundedCornerShape(3.dp)))
                        })
                    }
                }
                LazyVerticalGrid(columns = GridCells.Fixed(2), modifier = Modifier.heightIn(max = 220.dp), horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    items(shapes) { (kind, title) ->
                        InsertOptionCard(title, kind) { onInsert(kind, label, colorHex); onDismiss() }
                    }
                }
            }
        },
        confirmButton = { TextButton(onClick = onDismiss) { Text("Cancel") } }
    )
}

@Composable
fun IconPickerDialog(isPack: Boolean, onDismiss: () -> Unit, onInsert: (symbol: String, label: String, colorHex: String) -> Unit) {
    val icons = if (isPack) {
        listOf("★" to "Favorite", "◆" to "Milestone", "▲" to "Growth", "●" to "Focus", "■" to "Module", "✓" to "Verified", "⚡" to "Energy", "✉" to "Contact", "☎" to "Call", "✎" to "Notes", "⚙" to "Config", "⚑" to "Flag")
    } else {
        listOf("✓" to "Approved", "!" to "Important", "★" to "Top Pick", "↗" to "Trending Up", "⏰" to "Deadline", "✉" to "Email", "☎" to "Phone", "⚑" to "Target", "✦" to "Highlight", "§" to "Legal Clause", "Ω" to "Technical", "π" to "Analytics")
    }
    var customLabel by remember { mutableStateOf("") }
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(if (isPack) "Icon Pack Library" else "Insert Icon") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedTextField(customLabel, { customLabel = it }, label = { Text("Optional caption") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                LazyVerticalGrid(columns = GridCells.Fixed(3), modifier = Modifier.heightIn(max = 260.dp), horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    items(icons) { (sym, name) ->
                        Surface(
                            shape = RoundedCornerShape(8.dp),
                            border = BorderStroke(1.dp, LocalOfficeChromeColors.current.border),
                            modifier = Modifier.clickable {
                                onInsert(sym, customLabel.ifBlank { name }, if (isPack) "#0F172A" else "#2563EB")
                                onDismiss()
                            }
                        ) {
                            Column(modifier = Modifier.padding(10.dp), horizontalAlignment = Alignment.CenterHorizontally) {
                                Text(sym, fontSize = 20.sp, color = if (isPack) Color(0xFF0F172A) else WriterBlue)
                                Text(name, style = MaterialTheme.typography.labelSmall, maxLines = 1)
                            }
                        }
                    }
                }
            }
        },
        confirmButton = { TextButton(onClick = onDismiss) { Text("Close") } }
    )
}

@Composable
fun Model3DDialog(onDismiss: () -> Unit, onInsert: (kind: String, label: String) -> Unit) {
    var label by remember { mutableStateOf("System Architecture") }
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Insert 3D Model") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedTextField(label, { label = it }, label = { Text("Model Label") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                InsertOptionCard("Isometric Cube", "Layered 3D block diagram") { onInsert("CUBE", label); onDismiss() }
                InsertOptionCard("3D Pyramid", "Strategic hierarchy visual") { onInsert("PYRAMID", label); onDismiss() }
                InsertOptionCard("Shaded Sphere", "Global / core hub visual") { onInsert("SPHERE", label); onDismiss() }
            }
        },
        confirmButton = { TextButton(onClick = onDismiss) { Text("Cancel") } }
    )
}

@Composable
fun SmartArtDialog(onDismiss: () -> Unit, onInsert: (layout: String, itemsCsv: String) -> Unit) {
    var itemsText by remember { mutableStateOf("Plan, Design, Build, Launch") }
    var layout by remember { mutableStateOf("PROCESS") }
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Insert SmartArt Graphic") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    listOf("PROCESS", "HIERARCHY").forEach { l ->
                        FilterChip(selected = layout == l, onClick = { layout = l }, label = { Text(l) })
                    }
                }
                OutlinedTextField(itemsText, { itemsText = it }, label = { Text("Comma-separated steps") }, modifier = Modifier.fillMaxWidth())
            }
        },
        confirmButton = { Button(onClick = { onInsert(layout, itemsText); onDismiss() }) { Text("Insert") } },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Cancel") } }
    )
}

@Composable
fun ChartBuilderDialog(onDismiss: () -> Unit, onInsert: (kind: String, title: String, pairsCsv: String) -> Unit) {
    var kind by remember { mutableStateOf("BAR") }
    var title by remember { mutableStateOf("Quarterly Performance") }
    var data by remember { mutableStateOf("Q1=42, Q2=68, Q3=55, Q4=89") }
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Insert Chart") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    listOf("BAR", "LINE", "PIE").forEach { k ->
                        FilterChip(selected = kind == k, onClick = { kind = k }, label = { Text(k) })
                    }
                }
                OutlinedTextField(title, { title = it }, label = { Text("Chart Title") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                OutlinedTextField(data, { data = it }, label = { Text("Label=Value pairs") }, modifier = Modifier.fillMaxWidth())
            }
        },
        confirmButton = { Button(onClick = { onInsert(kind, title, data); onDismiss() }) { Text("Insert Chart") } },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Cancel") } }
    )
}

@Composable
fun OnlineVideoDialog(onDismiss: () -> Unit, onInsert: (url: String, title: String) -> Unit) {
    var title by remember { mutableStateOf("Project Walkthrough Video") }
    var url by remember { mutableStateOf("https://") }
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Insert Online Video") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedTextField(title, { title = it }, label = { Text("Video Title") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                OutlinedTextField(url, { url = it }, label = { Text("Video URL") }, singleLine = true, modifier = Modifier.fillMaxWidth())
            }
        },
        confirmButton = { Button(enabled = url.length > 8, onClick = { onInsert(url, title); onDismiss() }) { Text("Insert Video") } },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Cancel") } }
    )
}

@Composable
fun HyperlinkDialog(onDismiss: () -> Unit, onInsert: (url: String, label: String) -> Unit) {
    var label by remember { mutableStateOf("Reference Link") }
    var url by remember { mutableStateOf("https://") }
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Insert Link") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedTextField(label, { label = it }, label = { Text("Display Text") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                OutlinedTextField(url, { url = it }, label = { Text("Address / URL") }, singleLine = true, modifier = Modifier.fillMaxWidth())
            }
        },
        confirmButton = { Button(enabled = url.length > 8, onClick = { onInsert(url, label); onDismiss() }) { Text("Insert Link") } },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Cancel") } }
    )
}

@Composable
fun BookmarkDialog(onDismiss: () -> Unit, onInsert: (name: String, note: String) -> Unit) {
    var name by remember { mutableStateOf("KeySection") }
    var note by remember { mutableStateOf("Jump target for review") }
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Insert Bookmark") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedTextField(name, { name = it }, label = { Text("Bookmark Name") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                OutlinedTextField(note, { note = it }, label = { Text("Description") }, singleLine = true, modifier = Modifier.fillMaxWidth())
            }
        },
        confirmButton = { Button(enabled = name.isNotBlank(), onClick = { onInsert(name, note); onDismiss() }) { Text("Add Bookmark") } },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Cancel") } }
    )
}

@Composable
fun CrossReferenceDialog(blocks: List<WriterBlock>, onDismiss: () -> Unit, onInsert: (targetId: String, label: String) -> Unit) {
    val targets = remember(blocks) {
        blocks.filter {
            it.type in listOf(BlockType.TITLE, BlockType.H1, BlockType.H2, BlockType.H3) || it.text.startsWith("[[BOOKMARK|")
        }
    }
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Insert Cross-reference") },
        text = {
            if (targets.isEmpty()) {
                Text("Add a Title, Heading, or Bookmark first to reference it here.", style = MaterialTheme.typography.bodyMedium)
            } else {
                LazyColumn(modifier = Modifier.heightIn(max = 260.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    items(targets) { b ->
                        val summary = RichBlockCodec.extractPlainSummary(b.text).ifBlank { b.type.label }
                        InsertOptionCard(summary, b.type.label) { onInsert(b.id, summary); onDismiss() }
                    }
                }
            }
        },
        confirmButton = { TextButton(onClick = onDismiss) { Text("Close") } }
    )
}

@Composable
fun TextBoxDialog(onDismiss: () -> Unit, onInsert: (style: String, body: String) -> Unit) {
    var style by remember { mutableStateOf("SIMPLE") }
    var body by remember { mutableStateOf("Key takeaway or callout note inside a structured text box.") }
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Insert Text Box") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    listOf("SIMPLE", "SIDEBAR", "ACCENT").forEach { s ->
                        FilterChip(selected = style == s, onClick = { style = s }, label = { Text(s.lowercase().replaceFirstChar { it.uppercase() }) })
                    }
                }
                OutlinedTextField(body, { body = it }, label = { Text("Text Box Content") }, modifier = Modifier.fillMaxWidth().height(90.dp))
            }
        },
        confirmButton = { Button(onClick = { onInsert(style, body); onDismiss() }) { Text("Insert") } },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Cancel") } }
    )
}

@Composable
fun QuickPartsDialog(docTitle: String, paperLabel: String, onDismiss: () -> Unit, onInsert: (String) -> Unit) {
    val today = remember { SimpleDateFormat("MMMM d, yyyy", Locale.US).format(Date()) }
    val parts = listOf(
        "Document Title Property" to docTitle,
        "Current Paper Setup" to "Page Setup: $paperLabel Portrait  •  Generated $today",
        "Confidentiality Notice" to "CONFIDENTIAL: This document contains proprietary operational details intended solely for authorized recipients.",
        "Executive Sign-off Block" to "Reviewed By: ___________________\nApproved By: ___________________\nDate: $today"
    )
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Quick Parts") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                parts.forEach { (k, v) ->
                    InsertOptionCard(k, v.take(64)) { onInsert(v); onDismiss() }
                }
            }
        },
        confirmButton = { TextButton(onClick = onDismiss) { Text("Close") } }
    )
}

@Composable
fun WordArtDialog(onDismiss: () -> Unit, onInsert: (style: String, text: String) -> Unit) {
    var text by remember { mutableStateOf("Executive Headline") }
    var style by remember { mutableStateOf("BLUE") }
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Insert WordArt") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedTextField(text, { text = it }, label = { Text("Display Text") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    listOf("BLUE", "CORAL", "EMERALD", "SLATE").forEach { s ->
                        FilterChip(selected = style == s, onClick = { style = s }, label = { Text(s) })
                    }
                }
            }
        },
        confirmButton = { Button(onClick = { onInsert(style, text); onDismiss() }) { Text("Insert WordArt") } },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Cancel") } }
    )
}

@Composable
fun DateTimeDialog(onDismiss: () -> Unit, onInsert: (String) -> Unit) {
    val now = remember { Date() }
    val formats = listOf("MMMM d, yyyy", "yyyy-MM-dd", "dd/MM/yyyy", "EEE, MMM d, yyyy", "MMM d, yyyy  h:mm a")
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Date & Time") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                formats.forEach { fmt ->
                    val formatted = remember(fmt) { SimpleDateFormat(fmt, Locale.US).format(now) }
                    InsertOptionCard(formatted, fmt) { onInsert(formatted); onDismiss() }
                }
            }
        },
        confirmButton = { TextButton(onClick = onDismiss) { Text("Cancel") } }
    )
}

@Composable
fun ObjectEmbedDialog(onDismiss: () -> Unit, onInsertCode: (title: String, payload: String) -> Unit, onPickFile: () -> Unit) {
    var title by remember { mutableStateOf("Embedded Snippet") }
    var code by remember { mutableStateOf("{\n  \"status\": \"ready\",\n  \"paper\": \"A4\"\n}") }
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Insert Object") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedButton(onClick = { onDismiss(); onPickFile() }, modifier = Modifier.fillMaxWidth()) {
                    Text("Embed Text File from Tablet…")
                }
                OutlinedTextField(title, { title = it }, label = { Text("Snippet Title") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                OutlinedTextField(code, { code = it }, label = { Text("Code / Data") }, textStyle = MaterialTheme.typography.bodySmall.copy(fontFamily = JetBrainsMonoFontFamily), modifier = Modifier.fillMaxWidth().height(90.dp))
            }
        },
        confirmButton = { Button(onClick = { onInsertCode(title, code); onDismiss() }) { Text("Insert Object") } },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Cancel") } }
    )
}

@Composable
fun EquationDialog(onDismiss: () -> Unit, onInsert: (formula: String, caption: String) -> Unit) {
    var custom by remember { mutableStateOf("E = mc²") }
    val presets = listOf(
        "Quadratic Formula" to "x = (-b ± √(b² − 4ac)) / 2a",
        "Pythagorean Theorem" to "a² + b² = c²",
        "Area of Circle" to "A = πr²",
        "Compound Interest" to "A = P(1 + r/n)^(nt)",
        "Normal Mean" to "μ = (1/N) · ∑ xᵢ"
    )
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Insert Equation") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                OutlinedTextField(custom, { custom = it }, label = { Text("Custom equation") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                presets.forEach { (name, eq) ->
                    Surface(
                        shape = RoundedCornerShape(8.dp),
                        border = BorderStroke(1.dp, LocalOfficeChromeColors.current.border),
                        modifier = Modifier.fillMaxWidth().clickable { onInsert(eq, name); onDismiss() }
                    ) {
                        Column(modifier = Modifier.padding(10.dp)) {
                            Text(eq, fontFamily = SourceSerifFontFamily, fontStyle = FontStyle.Italic, fontSize = 15.sp, fontWeight = FontWeight.SemiBold)
                            Text(name, style = MaterialTheme.typography.labelSmall, color = LocalOfficeChromeColors.current.textMuted)
                        }
                    }
                }
            }
        },
        confirmButton = { Button(onClick = { onInsert(custom, "Equation"); onDismiss() }) { Text("Insert Custom") } },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Cancel") } }
    )
}

@Composable
fun SymbolPickerDialog(onDismiss: () -> Unit, onInsert: (String) -> Unit) {
    val symbols = listOf("±", "×", "÷", "≠", "≤", "≥", "∞", "√", "∑", "∫", "π", "Δ", "α", "β", "γ", "θ", "λ", "μ", "σ", "Ω", "€", "£", "¥", "៛", "©", "®", "™", "§", "¶", "•", "—", "…", "←", "→", "↑", "↓", "↔", "⇒", "✓", "★")
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Insert Symbol") },
        text = {
            LazyVerticalGrid(columns = GridCells.Fixed(5), modifier = Modifier.heightIn(max = 260.dp), horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                items(symbols) { sym ->
                    Surface(
                        shape = RoundedCornerShape(8.dp),
                        border = BorderStroke(1.dp, LocalOfficeChromeColors.current.border),
                        modifier = Modifier.height(44.dp).clickable { onInsert(sym); onDismiss() }
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Text(sym, fontSize = 18.sp, fontWeight = FontWeight.Medium, textAlign = TextAlign.Center)
                        }
                    }
                }
            }
        },
        confirmButton = { TextButton(onClick = onDismiss) { Text("Close") } }
    )
}

@Composable
fun ESignatureDialog(onDismiss: () -> Unit, onInsert: (name: String, role: String, dateStr: String, strokesEncoded: String) -> Unit) {
    var name by remember { mutableStateOf("Authorized Signer") }
    var role by remember { mutableStateOf("Department Lead") }
    val dateStr = remember { SimpleDateFormat("yyyy-MM-dd", Locale.US).format(Date()) }
    val strokes = remember { mutableStateListOf<List<Offset>>() }
    var activeStroke by remember { mutableStateOf<List<Offset>>(emptyList()) }
    var canvasW by remember { mutableStateOf(1f) }
    var canvasH by remember { mutableStateOf(1f) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                Text("eSignature Field")
                IconButton(onClick = onDismiss) { Icon(Icons.Rounded.Close, "Close") }
            }
        },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedTextField(name, { name = it }, label = { Text("Signer Name") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                OutlinedTextField(role, { role = it }, label = { Text("Title / Role") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                Text("Sign below with finger or stylus:", style = MaterialTheme.typography.labelSmall, color = LocalOfficeChromeColors.current.textMuted)
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(110.dp)
                        .background(Color(0xFFF8FAFC), RoundedCornerShape(8.dp))
                        .pointerInput(Unit) {
                            detectDragGestures(
                                onDragStart = { offset -> activeStroke = listOf(offset) },
                                onDrag = { change, _ ->
                                    change.consume()
                                    activeStroke = activeStroke + change.position
                                },
                                onDragEnd = {
                                    if (activeStroke.size > 1) strokes.add(activeStroke)
                                    activeStroke = emptyList()
                                }
                            )
                        }
                ) {
                    Canvas(modifier = Modifier.fillMaxWidth().height(110.dp)) {
                        canvasW = size.width.coerceAtLeast(1f)
                        canvasH = size.height.coerceAtLeast(1f)
                        (strokes + listOf(activeStroke)).forEach { pts ->
                            if (pts.size >= 2) {
                                val path = Path().apply {
                                    moveTo(pts.first().x, pts.first().y)
                                    pts.drop(1).forEach { lineTo(it.x, it.y) }
                                }
                                drawPath(path, Color(0xFF1E3A8A), style = Stroke(width = 4f, cap = StrokeCap.Round, join = StrokeJoin.Round))
                            }
                        }
                    }
                }
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.End) {
                    TextButton(onClick = { strokes.clear(); activeStroke = emptyList() }) { Text("Clear Pad") }
                }
            }
        },
        confirmButton = {
            Button(onClick = {
                val encoded = strokes.take(12).joinToString(";") { pts ->
                    val step = (pts.size / 18).coerceAtLeast(1)
                    pts.filterIndexed { idx, _ -> idx % step == 0 || idx == pts.lastIndex }
                        .joinToString(",") { p ->
                            val x = ((p.x / canvasW).coerceIn(0f, 1f) * 100).toInt() / 100f
                            val y = ((p.y / canvasH).coerceIn(0f, 1f) * 100).toInt() / 100f
                            "$x:$y"
                        }
                }
                onInsert(name, role, dateStr, encoded)
                onDismiss()
            }) { Text("Insert Signature") }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Cancel") } }
    )
}

@Composable
private fun InsertOptionCard(title: String, subtitle: String, onClick: () -> Unit) {
    val chrome = LocalOfficeChromeColors.current
    Surface(
        shape = RoundedCornerShape(8.dp),
        color = chrome.ribbon,
        border = BorderStroke(1.dp, chrome.border),
        modifier = Modifier.fillMaxWidth().clickable(onClick = onClick)
    ) {
        Column(modifier = Modifier.padding(horizontal = 12.dp, vertical = 9.dp)) {
            Text(title, style = MaterialTheme.typography.labelLarge, maxLines = 1)
            Text(subtitle, style = MaterialTheme.typography.bodySmall, color = chrome.textMuted, maxLines = 1)
        }
    }
}
