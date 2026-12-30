package com.example.ui.pdf

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Approval
import androidx.compose.material.icons.rounded.BorderColor
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Comment
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.Draw
import androidx.compose.material.icons.rounded.IosShare
import androidx.compose.material.icons.rounded.RotateRight
import androidx.compose.material.icons.rounded.StickyNote2
import androidx.compose.material.icons.rounded.TextFields
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.DocumentExporter
import com.example.data.OfficeDocument
import com.example.data.PdfAnnType
import com.example.data.PdfAnnotation
import com.example.ui.components.OfficeStatusBar
import com.example.ui.components.RibbonActionChip
import com.example.ui.components.RibbonDivider
import com.example.ui.components.RibbonSurface
import com.example.ui.components.RibbonTabBar
import com.example.ui.theme.BrandNavy
import com.example.ui.theme.JetBrainsMonoFontFamily
import com.example.ui.theme.LocalOfficeChromeColors
import com.example.ui.theme.PaperInk
import com.example.ui.theme.PaperWhite
import com.example.ui.theme.PdfRed
import com.example.ui.theme.SheetGreen
import com.example.ui.theme.SourceSerifFontFamily
import com.example.ui.theme.WriterBlue
import com.example.ui.theme.parseHexColor
import kotlin.math.roundToInt

private val pdfRibbonTabs = listOf("Read", "Comment", "Edit", "Organize", "Export")
private val stamps = listOf(
    "APPROVED" to "#059669",
    "REVIEWED" to "#2563EB",
    "CONFIDENTIAL" to "#DC2626",
    "DRAFT" to "#D97706",
    "PAID" to "#0D9488",
    "FINAL" to "#0F172A"
)
private val highlightColors = listOf("#FDE047", "#86EFAC", "#93C5FD", "#FDBA74")

@Composable
fun PdfStudioScreen(
    doc: OfficeDocument,
    annotations: List<PdfAnnotation>,
    isSaving: Boolean,
    ribbonCompact: Boolean,
    onAddAnnotation: (PdfAnnotation) -> Unit,
    onDeleteAnnotation: (String) -> Unit,
    onAddPage: () -> Unit,
    onZoomChange: (Long) -> Unit,
    onToast: (String) -> Unit
) {
    val context = LocalContext.current
    val chrome = LocalOfficeChromeColors.current
    val pageCount = doc.pageCount.toInt().coerceIn(1, 50)

    var ribbonTab by remember { mutableStateOf("Comment") }
    var activePage by remember(doc.id) { mutableIntStateOf(1) }
    var rotationDeg by remember { mutableFloatStateOf(0f) }
    var showInspector by remember { mutableStateOf(true) }
    var showNoteDialog by remember { mutableStateOf<PdfAnnType?>(null) }
    var showStampDialog by remember { mutableStateOf(false) }
    var showSignaturePad by remember { mutableStateOf(false) }
    var activeHighlightHex by remember { mutableStateOf("#FDE047") }

    val pageAnns = remember(annotations, activePage) {
        annotations.filter { it.pageNumber.toInt() == activePage }
    }
    val zoomScale = (doc.zoomPercent / 100f).coerceIn(0.65f, 1.55f)

    Column(modifier = Modifier.fillMaxSize().background(chrome.canvas)) {
        RibbonTabBar(
            tabs = pdfRibbonTabs,
            selectedTab = ribbonTab,
            accent = PdfRed,
            onSelect = { ribbonTab = it },
            trailingContent = {
                IconButton(onClick = { showInspector = !showInspector }) {
                    Icon(
                        Icons.Rounded.Comment,
                        contentDescription = "Annotations panel",
                        tint = if (showInspector) PdfRed else MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.size(18.dp)
                    )
                }
            }
        )

        RibbonSurface(compact = ribbonCompact) {
            when (ribbonTab) {
                "Read" -> {
                    RibbonActionChip("Prev Page", enabled = activePage > 1, accent = PdfRed) {
                        activePage = (activePage - 1).coerceAtLeast(1)
                    }
                    Text(
                        "Page $activePage / $pageCount",
                        style = MaterialTheme.typography.labelLarge.copy(fontFamily = JetBrainsMonoFontFamily)
                    )
                    RibbonActionChip("Next Page", enabled = activePage < pageCount, accent = PdfRed) {
                        activePage = (activePage + 1).coerceAtMost(pageCount)
                    }
                    RibbonDivider()
                    RibbonActionChip("Rotate 90°", Icons.Rounded.RotateRight, accent = PdfRed) {
                        rotationDeg = (rotationDeg + 90f) % 360f
                    }
                }
                "Comment" -> {
                    RibbonActionChip("Highlight", Icons.Rounded.BorderColor, accent = PdfRed, testTag = "pdf_add_highlight") {
                        showNoteDialog = PdfAnnType.HIGHLIGHT
                    }
                    highlightColors.forEach { hex ->
                        Box(
                            modifier = Modifier
                                .minimumInteractiveComponentSize()
                                .size(22.dp)
                                .clip(CircleShape)
                                .background(parseHexColor(hex, Color.Yellow))
                                .border(
                                    width = if (activeHighlightHex == hex) 2.dp else 1.dp,
                                    color = if (activeHighlightHex == hex) BrandNavy else chrome.borderStrong,
                                    shape = CircleShape
                                )
                                .clickable { activeHighlightHex = hex }
                        )
                    }
                    RibbonDivider()
                    RibbonActionChip("Sticky Note", Icons.Rounded.StickyNote2, accent = PdfRed, testTag = "pdf_add_note") {
                        showNoteDialog = PdfAnnType.NOTE
                    }
                    RibbonActionChip("Stamp", Icons.Rounded.Approval, accent = PdfRed, testTag = "pdf_add_stamp") {
                        showStampDialog = true
                    }
                }
                "Edit" -> {
                    RibbonActionChip("Sign with Stylus", Icons.Rounded.Draw, accent = PdfRed, testTag = "pdf_sign_button") {
                        showSignaturePad = true
                    }
                    RibbonActionChip("Text Box", Icons.Rounded.TextFields, accent = PdfRed) {
                        showNoteDialog = PdfAnnType.TEXT
                    }
                }
                "Organize" -> {
                    RibbonActionChip("Add Blank Page", Icons.Rounded.Add, accent = PdfRed) {
                        onAddPage()
                    }
                    RibbonActionChip("Rotate View", Icons.Rounded.RotateRight, accent = PdfRed) {
                        rotationDeg = (rotationDeg + 90f) % 360f
                    }
                }
                "Export" -> {
                    RibbonActionChip("Export Annotated PDF", Icons.Rounded.IosShare, accent = PdfRed, testTag = "pdf_export_button") {
                        DocumentExporter.exportPdfReport(context, doc, annotations)
                            .onSuccess { onToast("Exported ${it.name}") }
                            .onFailure { onToast("Export failed: ${it.localizedMessage}") }
                    }
                }
            }
        }

        BoxWithConstraints(modifier = Modifier.weight(1f).fillMaxWidth()) {
            val wide = maxWidth >= 700.dp

            Row(modifier = Modifier.fillMaxSize()) {
                // Left Page Thumbnail Strip
                Surface(
                    color = MaterialTheme.colorScheme.surface,
                    border = BorderStroke(1.dp, chrome.border),
                    modifier = Modifier.width(if (wide) 130.dp else 82.dp).fillMaxHeight()
                ) {
                    LazyColumn(
                        contentPadding = PaddingValues(10.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        items((1..pageCount).toList()) { p ->
                            val selected = p == activePage
                            val count = annotations.count { it.pageNumber.toInt() == p }
                            Column(
                                horizontalAlignment = Alignment.CenterHorizontally,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clickable { activePage = p }
                            ) {
                                Surface(
                                    color = PaperWhite,
                                    shape = RoundedCornerShape(4.dp),
                                    border = BorderStroke(if (selected) 2.dp else 1.dp, if (selected) PdfRed else chrome.border),
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .aspectRatio(0.71f)
                                ) {
                                    Box(modifier = Modifier.fillMaxSize().padding(6.dp)) {
                                        Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                            Box(Modifier.fillMaxWidth(0.7f).height(4.dp).background(PdfRed.copy(alpha = 0.45f)))
                                            repeat(5) {
                                                Box(Modifier.fillMaxWidth().height(2.dp).background(Color(0xFFE2E8F0)))
                                            }
                                        }
                                        if (count > 0) {
                                            Surface(
                                                shape = CircleShape,
                                                color = PdfRed,
                                                modifier = Modifier.align(Alignment.BottomEnd)
                                            ) {
                                                Text(
                                                    "$count",
                                                    style = MaterialTheme.typography.labelSmall,
                                                    color = Color.White,
                                                    modifier = Modifier.padding(horizontal = 5.dp, vertical = 1.dp)
                                                )
                                            }
                                        }
                                    }
                                }
                                Spacer(modifier = Modifier.height(3.dp))
                                Text(
                                    "Page $p",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = if (selected) PdfRed else chrome.textMuted
                                )
                            }
                        }
                    }
                }

                // Center Rendered A4 PDF Viewport
                LazyColumn(
                    modifier = Modifier.weight(1f).fillMaxHeight(),
                    contentPadding = PaddingValues(20.dp),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    item {
                        Surface(
                            color = PaperWhite,
                            shape = RoundedCornerShape(4.dp),
                            border = BorderStroke(1.dp, chrome.border),
                            modifier = Modifier
                                .widthIn(max = (680 * zoomScale).dp)
                                .fillMaxWidth()
                                .aspectRatio(0.73f)
                                .rotate(rotationDeg)
                                .shadow(5.dp, RoundedCornerShape(4.dp))
                        ) {
                            Box(modifier = Modifier.fillMaxSize()) {
                                // Simulated Formal Document Content Layer
                                PdfRenderedPageBody(doc = doc, pageNumber = activePage)

                                // Interactive Annotation Overlays persisted to Firestore
                                Column(
                                    modifier = Modifier
                                        .fillMaxSize()
                                        .padding(28.dp),
                                    verticalArrangement = Arrangement.spacedBy(10.dp)
                                ) {
                                    Spacer(modifier = Modifier.height(92.dp))
                                    pageAnns.forEach { ann ->
                                        when (ann.type) {
                                            PdfAnnType.HIGHLIGHT -> {
                                                Surface(
                                                    color = parseHexColor(ann.colorHex, Color(0xFFFDE047)).copy(alpha = 0.55f),
                                                    shape = RoundedCornerShape(4.dp),
                                                    modifier = Modifier.fillMaxWidth(0.9f)
                                                ) {
                                                    Text(
                                                        text = ann.text,
                                                        style = MaterialTheme.typography.bodySmall,
                                                        color = PaperInk,
                                                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 5.dp)
                                                    )
                                                }
                                            }
                                            PdfAnnType.STAMP -> {
                                                val stampColor = parseHexColor(ann.colorHex, SheetGreen)
                                                Box(modifier = Modifier.fillMaxWidth(), contentAlignment = Alignment.CenterEnd) {
                                                    Surface(
                                                        color = stampColor.copy(alpha = 0.10f),
                                                        shape = RoundedCornerShape(6.dp),
                                                        border = BorderStroke(2.5.dp, stampColor),
                                                        modifier = Modifier.rotate(-6f)
                                                    ) {
                                                        Text(
                                                            text = ann.text.uppercase(),
                                                            fontSize = 18.sp,
                                                            fontWeight = FontWeight.Black,
                                                            letterSpacing = 2.sp,
                                                            color = stampColor,
                                                            modifier = Modifier.padding(horizontal = 16.dp, vertical = 6.dp)
                                                        )
                                                    }
                                                }
                                            }
                                            PdfAnnType.NOTE -> {
                                                Surface(
                                                    color = Color(0xFFFEF9C3),
                                                    shape = RoundedCornerShape(8.dp),
                                                    border = BorderStroke(1.dp, Color(0xFFFACC15)),
                                                    modifier = Modifier.widthIn(max = 260.dp)
                                                ) {
                                                    Row(
                                                        modifier = Modifier.padding(10.dp),
                                                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                                                        verticalAlignment = Alignment.Top
                                                    ) {
                                                        Icon(Icons.Rounded.StickyNote2, null, tint = Color(0xFFCA8A04), modifier = Modifier.size(16.dp))
                                                        Text(ann.text, style = MaterialTheme.typography.bodySmall, color = PaperInk)
                                                    }
                                                }
                                            }
                                            PdfAnnType.TEXT -> {
                                                Surface(
                                                    color = WriterBlue.copy(alpha = 0.08f),
                                                    shape = RoundedCornerShape(4.dp),
                                                    border = BorderStroke(1.dp, WriterBlue.copy(alpha = 0.4f))
                                                ) {
                                                    Text(
                                                        ann.text,
                                                        style = MaterialTheme.typography.bodySmall,
                                                        color = BrandNavy,
                                                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp)
                                                    )
                                                }
                                            }
                                            PdfAnnType.SIGNATURE -> {
                                                val sigColor = parseHexColor(ann.colorHex, BrandNavy)
                                                Column(
                                                    modifier = Modifier.padding(top = 6.dp)
                                                ) {
                                                    Text("Authorized Signature", style = MaterialTheme.typography.labelSmall, color = Color(0xFF64748B))
                                                    Box(
                                                        modifier = Modifier
                                                            .width(210.dp)
                                                            .height(74.dp)
                                                            .border(1.dp, Color(0xFFE2E8F0), RoundedCornerShape(6.dp))
                                                    ) {
                                                        SignatureStrokeRenderer(
                                                            encoded = ann.strokePoints,
                                                            color = sigColor,
                                                            modifier = Modifier.fillMaxSize().padding(6.dp)
                                                        )
                                                    }
                                                    if (ann.text.isNotBlank()) {
                                                        Text(ann.text, style = MaterialTheme.typography.labelSmall, color = sigColor)
                                                    }
                                                }
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    }
                }

                // Right Annotations Inspector
                if (wide && showInspector) {
                    Surface(
                        color = MaterialTheme.colorScheme.surface,
                        border = BorderStroke(1.dp, chrome.border),
                        modifier = Modifier.width(250.dp).fillMaxHeight()
                    ) {
                        Column(modifier = Modifier.padding(12.dp)) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text("Annotations (${annotations.size})", style = MaterialTheme.typography.titleSmall)
                                IconButton(onClick = { showInspector = false }) {
                                    Icon(Icons.Rounded.Close, contentDescription = "Close", modifier = Modifier.size(16.dp))
                                }
                            }
                            HorizontalDivider(color = chrome.border)
                            Spacer(modifier = Modifier.height(8.dp))
                            if (annotations.isEmpty()) {
                                Text(
                                    "Use Highlight, Sticky Note, Stamp, or Sign with Stylus from the ribbon above.",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = chrome.textMuted
                                )
                            } else {
                                LazyColumn(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                    items(annotations.sortedBy { it.pageNumber }, key = { it.id }) { ann ->
                                        Surface(
                                            shape = RoundedCornerShape(8.dp),
                                            color = chrome.ribbon,
                                            border = BorderStroke(1.dp, chrome.border),
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .clickable { activePage = ann.pageNumber.toInt() }
                                        ) {
                                            Row(
                                                modifier = Modifier.padding(10.dp),
                                                verticalAlignment = Alignment.CenterVertically
                                            ) {
                                                Column(modifier = Modifier.weight(1f)) {
                                                    Text(
                                                        "Page ${ann.pageNumber} • ${ann.type.label}",
                                                        style = MaterialTheme.typography.labelSmall,
                                                        color = PdfRed
                                                    )
                                                    Text(
                                                        ann.text.ifBlank { "Handwritten signature" },
                                                        style = MaterialTheme.typography.bodySmall,
                                                        maxLines = 2
                                                    )
                                                }
                                                IconButton(onClick = { onDeleteAnnotation(ann.id) }) {
                                                    Icon(Icons.Rounded.DeleteOutline, contentDescription = "Delete annotation", modifier = Modifier.size(16.dp))
                                                }
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }

        OfficeStatusBar(
            leftSummary = "Page $activePage of $pageCount  •  ${annotations.size} annotations  •  Rotation ${rotationDeg.toInt()}°",
            isSaving = isSaving,
            zoomPercent = doc.zoomPercent,
            onZoomChange = onZoomChange,
            accent = PdfRed
        )
    }

    // Highlight / Sticky Note / Text Box Dialog
    showNoteDialog?.let { type ->
        var text by remember { mutableStateOf("") }
        AlertDialog(
            onDismissRequest = { showNoteDialog = null },
            title = { Text("Add ${type.label}") },
            text = {
                OutlinedTextField(
                    value = text,
                    onValueChange = { text = it },
                    label = { Text("Annotation text") },
                    modifier = Modifier.fillMaxWidth().testTag("pdf_note_input"),
                    maxLines = 4
                )
            },
            confirmButton = {
                Button(onClick = {
                    if (text.isNotBlank()) {
                        onAddAnnotation(
                            PdfAnnotation(
                                pageNumber = activePage.toLong(),
                                annType = type.name,
                                text = text.trim(),
                                colorHex = if (type == PdfAnnType.HIGHLIGHT) activeHighlightHex else "#F59E0B",
                                posX = 0.1,
                                posY = 0.35,
                                widthFrac = 0.75
                            )
                        )
                    }
                    showNoteDialog = null
                }) { Text("Add to Page $activePage") }
            },
            dismissButton = { TextButton(onClick = { showNoteDialog = null }) { Text("Cancel") } }
        )
    }

    // Stamp Picker Dialog
    if (showStampDialog) {
        AlertDialog(
            onDismissRequest = { showStampDialog = false },
            title = { Text("Choose Stamp") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    stamps.chunked(2).forEach { pair ->
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                            pair.forEach { (label, hex) ->
                                val c = parseHexColor(hex, SheetGreen)
                                Surface(
                                    shape = RoundedCornerShape(8.dp),
                                    border = BorderStroke(2.dp, c),
                                    color = c.copy(alpha = 0.08f),
                                    modifier = Modifier
                                        .weight(1f)
                                        .clickable {
                                            onAddAnnotation(
                                                PdfAnnotation(
                                                    pageNumber = activePage.toLong(),
                                                    annType = PdfAnnType.STAMP.name,
                                                    text = label,
                                                    colorHex = hex,
                                                    posX = 0.6,
                                                    posY = 0.25,
                                                    widthFrac = 0.3
                                                )
                                            )
                                            showStampDialog = false
                                        }
                                ) {
                                    Box(modifier = Modifier.padding(12.dp), contentAlignment = Alignment.Center) {
                                        Text(label, fontWeight = FontWeight.Bold, color = c, fontSize = 12.sp)
                                    }
                                }
                            }
                        }
                    }
                }
            },
            confirmButton = {},
            dismissButton = { TextButton(onClick = { showStampDialog = false }) { Text("Close") } }
        )
    }

    // Real Freehand Stylus / Finger Signature Canvas Pad
    if (showSignaturePad) {
        SignaturePadDialog(
            onDismiss = { showSignaturePad = false },
            onSave = { encoded, hex, label ->
                onAddAnnotation(
                    PdfAnnotation(
                        pageNumber = activePage.toLong(),
                        annType = PdfAnnType.SIGNATURE.name,
                        text = label,
                        colorHex = hex,
                        posX = 0.1,
                        posY = 0.72,
                        widthFrac = 0.4,
                        strokePoints = encoded
                    )
                )
                showSignaturePad = false
            }
        )
    }
}

@Composable
private fun PdfRenderedPageBody(doc: OfficeDocument, pageNumber: Int) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(28.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = doc.title.uppercase(),
                style = MaterialTheme.typography.labelLarge,
                color = PdfRed,
                fontWeight = FontWeight.Bold
            )
            Text(
                text = "PAGE $pageNumber",
                style = MaterialTheme.typography.labelSmall.copy(fontFamily = JetBrainsMonoFontFamily),
                color = Color(0xFF64748B)
            )
        }
        HorizontalDivider(color = Color(0xFFCBD5E1), thickness = 1.dp)
        Text(
            text = when (pageNumber) {
                1 -> "1. Scope of Agreement & Executive Terms"
                2 -> "2. Service Level Targets & Compliance"
                else -> "3. Acceptance & Authorized Sign-Off"
            },
            fontFamily = SourceSerifFontFamily,
            fontSize = 18.sp,
            fontWeight = FontWeight.Bold,
            color = PaperInk
        )
        Text(
            text = when (pageNumber) {
                1 -> "This document establishes the operational terms, cloud reliability commitments, and quarterly deliverables reviewed inside CAM-Office PDF Studio. Use the ribbon above to highlight clauses, attach sticky notes, apply approval stamps, or sign directly using your tablet stylus."
                2 -> "Both parties agree to maintain 99.9% platform availability, enforce strict user-isolated encryption for all synced documents, and complete milestone verification prior to final invoicing."
                else -> "By affixing an authorized stamp or handwritten signature below, the reviewer confirms approval of all sections contained within this PDF document."
            },
            fontFamily = SourceSerifFontFamily,
            fontSize = 12.sp,
            lineHeight = 18.sp,
            color = Color(0xFF334155)
        )
    }
}

@Composable
private fun SignaturePadDialog(
    onDismiss: () -> Unit,
    onSave: (encodedStrokes: String, colorHex: String, signerLabel: String) -> Unit
) {
    val strokes = remember { mutableStateListOf<List<Offset>>() }
    var currentStroke by remember { mutableStateOf<List<Offset>>(emptyList()) }
    var canvasW by remember { mutableFloatStateOf(1f) }
    var canvasH by remember { mutableFloatStateOf(1f) }
    var inkHex by remember { mutableStateOf("#0F172A") }
    var signerName by remember { mutableStateOf("Signed via CAM-Office") }

    val inkColor = parseHexColor(inkHex, BrandNavy)

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Draw Signature") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Row(
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text("Ink:", style = MaterialTheme.typography.labelMedium)
                    listOf("#0F172A", "#1E3A8A", "#DC2626").forEach { hex ->
                        Box(
                            modifier = Modifier
                                .minimumInteractiveComponentSize()
                                .size(24.dp)
                                .clip(CircleShape)
                                .background(parseHexColor(hex, BrandNavy))
                                .border(if (inkHex == hex) 2.dp else 0.dp, Color.Gray, CircleShape)
                                .clickable { inkHex = hex }
                        )
                    }
                    Spacer(modifier = Modifier.weight(1f))
                    TextButton(onClick = { strokes.clear(); currentStroke = emptyList() }) {
                        Text("Clear")
                    }
                }

                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(170.dp)
                        .clip(RoundedCornerShape(10.dp))
                        .background(Color(0xFFF8FAFC))
                        .border(1.dp, Color(0xFFCBD5E1), RoundedCornerShape(10.dp))
                        .pointerInput(Unit) {
                            detectDragGestures(
                                onDragStart = { offset ->
                                    canvasW = size.width.toFloat().coerceAtLeast(1f)
                                    canvasH = size.height.toFloat().coerceAtLeast(1f)
                                    currentStroke = listOf(offset)
                                },
                                onDrag = { change, _ ->
                                    change.consume()
                                    currentStroke = currentStroke + change.position
                                },
                                onDragEnd = {
                                    if (currentStroke.size > 1) strokes.add(currentStroke)
                                    currentStroke = emptyList()
                                }
                            )
                        }
                ) {
                    Canvas(modifier = Modifier.fillMaxSize()) {
                        canvasW = size.width.coerceAtLeast(1f)
                        canvasH = size.height.coerceAtLeast(1f)
                        val drawLine = { pts: List<Offset> ->
                            if (pts.size > 1) {
                                val path = Path().apply {
                                    moveTo(pts.first().x, pts.first().y)
                                    pts.drop(1).forEach { lineTo(it.x, it.y) }
                                }
                                drawPath(
                                    path = path,
                                    color = inkColor,
                                    style = Stroke(width = 5f, cap = StrokeCap.Round, join = StrokeJoin.Round)
                                )
                            }
                        }
                        strokes.forEach(drawLine)
                        drawLine(currentStroke)
                    }
                }

                OutlinedTextField(
                    value = signerName,
                    onValueChange = { signerName = it },
                    label = { Text("Caption") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
            }
        },
        confirmButton = {
            Button(
                colors = ButtonDefaults.buttonColors(containerColor = PdfRed),
                enabled = strokes.isNotEmpty(),
                onClick = {
                    // Encode normalized coordinates compactly: stroke1;stroke2 where pt = x,y
                    val encoded = strokes.joinToString(";") { stroke ->
                        stroke.filterIndexed { idx, _ -> idx % 2 == 0 || idx == stroke.lastIndex }.joinToString(" ") { p ->
                            val nx = ((p.x / canvasW).coerceIn(0f, 1f) * 1000).roundToInt()
                            val ny = ((p.y / canvasH).coerceIn(0f, 1f) * 1000).roundToInt()
                            "$nx,$ny"
                        }
                    }.take(11_500)
                    onSave(encoded, inkHex, signerName.trim())
                }
            ) { Text("Place Signature") }
        },
        dismissButton = { OutlinedButton(onClick = onDismiss) { Text("Cancel") } }
    )
}

@Composable
private fun SignatureStrokeRenderer(
    encoded: String,
    color: Color,
    modifier: Modifier = Modifier
) {
    Canvas(modifier = modifier) {
        if (encoded.isBlank()) return@Canvas
        encoded.split(";").forEach { strokeStr ->
            val pts = strokeStr.trim().split(" ").mapNotNull { token ->
                val pair = token.split(",")
                if (pair.size != 2) return@mapNotNull null
                val x = pair[0].toFloatOrNull()?.div(1000f)?.times(size.width) ?: return@mapNotNull null
                val y = pair[1].toFloatOrNull()?.div(1000f)?.times(size.height) ?: return@mapNotNull null
                Offset(x, y)
            }
            if (pts.size > 1) {
                val path = Path().apply {
                    moveTo(pts.first().x, pts.first().y)
                    pts.drop(1).forEach { lineTo(it.x, it.y) }
                }
                drawPath(path, color, style = Stroke(width = 3.5f, cap = StrokeCap.Round, join = StrokeJoin.Round))
            }
        }
    }
}
