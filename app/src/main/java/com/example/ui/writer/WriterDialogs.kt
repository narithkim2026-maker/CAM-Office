package com.example.ui.writer

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Description
import androidx.compose.material.icons.rounded.DriveFileRenameOutline
import androidx.compose.material.icons.rounded.FolderOpen
import androidx.compose.material.icons.rounded.Info
import androidx.compose.material.icons.rounded.IosShare
import androidx.compose.material.icons.rounded.Keyboard
import androidx.compose.material.icons.rounded.PictureAsPdf
import androidx.compose.material.icons.rounded.Print
import androidx.compose.material.icons.rounded.Save
import androidx.compose.material.icons.rounded.SaveAs
import androidx.compose.material.icons.rounded.Warning
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.HorizontalDivider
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
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.data.OfficeDocument
import com.example.data.WriterBlock
import com.example.ui.theme.JetBrainsMonoFontFamily
import com.example.ui.theme.LocalOfficeChromeColors
import com.example.ui.theme.SheetGreen
import com.example.ui.theme.WriterBlue

@Composable
fun FileBackstageDialog(
    doc: OfficeDocument,
    layout: WriterLayoutConfig,
    wordCount: Int,
    blockCount: Int,
    onDismiss: () -> Unit,
    onSaveNow: () -> Unit,
    onRename: (String) -> Unit,
    onExportPdf: () -> Unit,
    onSharePlainText: () -> Unit,
    onShowStats: () -> Unit,
    onNewBlank: () -> Unit,
    onOpenTabletFile: () -> Unit = {},
    onOpenSaveAsFormats: () -> Unit = {}
) {
    var showRename by remember { mutableStateOf(false) }
    var renameText by remember(doc.title) { mutableStateOf(doc.title) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                Icon(Icons.Rounded.Description, null, tint = WriterBlue)
                Column {
                    Text(doc.title, style = MaterialTheme.typography.titleMedium)
                    Text("${layout.paperSize.label} (${layout.paperSize.sizeMm}) • ${layout.orientation.label}", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
            }
        },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                if (showRename) {
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                        OutlinedTextField(
                            value = renameText,
                            onValueChange = { renameText = it },
                            singleLine = true,
                            label = { Text("Document Name") },
                            modifier = Modifier.weight(1f)
                        )
                        Button(onClick = {
                            if (renameText.isNotBlank()) onRename(renameText)
                            showRename = false
                        }) { Text("Save") }
                    }
                    HorizontalDivider(modifier = Modifier.padding(vertical = 4.dp))
                }
                BackstageRow(Icons.Rounded.Save, "Save to Cloud", "Flush all pending edits now") { onSaveNow(); onDismiss() }
                BackstageRow(Icons.Rounded.DriveFileRenameOutline, "Rename / Save As", "Change document title") { showRename = true }
                BackstageRow(Icons.Rounded.Add, "New Blank A4 Document", "Create fresh Writer file") { onNewBlank(); onDismiss() }
                BackstageRow(Icons.Rounded.FolderOpen, "Open File from Tablet", "DOCX, DOCM, DOC, DOTX, DOTM, DOT, PDF, XPS, MHT, HTML, RTF, TXT, XML, ODT") { onOpenTabletFile(); onDismiss() }
                BackstageRow(Icons.Rounded.SaveAs, "Save As / Export (17 Formats)", "DOCX, Strict, DOCM, DOC, DOTX, PDF, XPS, MHTML, HTML, RTF, TXT, XML, ODT") { onOpenSaveAsFormats(); onDismiss() }
                BackstageRow(Icons.Rounded.PictureAsPdf, "Export as PDF", "Create formatted A4 PDF file") { onExportPdf(); onDismiss() }
                BackstageRow(Icons.Rounded.IosShare, "Share Text", "Send plain text to another app") { onSharePlainText(); onDismiss() }
                BackstageRow(Icons.Rounded.Print, "Print Preview", "Export PDF to system print service") { onExportPdf(); onDismiss() }
                BackstageRow(Icons.Rounded.Info, "Document Info", "$wordCount words • $blockCount blocks") { onShowStats(); onDismiss() }
            }
        },
        confirmButton = { TextButton(onClick = onDismiss) { Text("Back to Document") } }
    )
}

@Composable
private fun BackstageRow(icon: ImageVector, title: String, subtitle: String, onClick: () -> Unit) {
    val chrome = LocalOfficeChromeColors.current
    Surface(
        shape = RoundedCornerShape(8.dp),
        color = chrome.ribbon,
        border = BorderStroke(1.dp, chrome.border),
        modifier = Modifier.fillMaxWidth().clickable(onClick = onClick)
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Icon(icon, contentDescription = null, tint = WriterBlue, modifier = Modifier.size(20.dp))
            Column {
                Text(title, style = MaterialTheme.typography.labelLarge)
                Text(subtitle, style = MaterialTheme.typography.bodySmall, color = chrome.textMuted)
            }
        }
    }
}

@Composable
fun InsertTableDialog(
    onDismiss: () -> Unit,
    onInsert: (tableText: String) -> Unit
) {
    var cols by remember { mutableIntStateOf(3) }
    var rows by remember { mutableIntStateOf(3) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Insert Table") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                Text("Choose grid dimensions:", style = MaterialTheme.typography.bodyMedium)
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                    Text("Columns: $cols", style = MaterialTheme.typography.labelLarge)
                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        OutlinedButton(onClick = { if (cols > 2) cols-- }) { Text("-") }
                        OutlinedButton(onClick = { if (cols < 6) cols++ }) { Text("+") }
                    }
                }
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                    Text("Rows: $rows", style = MaterialTheme.typography.labelLarge)
                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        OutlinedButton(onClick = { if (rows > 2) rows-- }) { Text("-") }
                        OutlinedButton(onClick = { if (rows < 8) rows++ }) { Text("+") }
                    }
                }
            }
        },
        confirmButton = {
            Button(onClick = {
                val header = (1..cols).joinToString(" | ") { "Header $it" }
                val body = (1 until rows).joinToString("\n") { r ->
                    (1..cols).joinToString(" | ") { c -> "R${r}C$c" }
                }
                onInsert("$header\n$body")
                onDismiss()
            }) { Text("Insert $cols × $rows") }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Cancel") } }
    )
}

@Composable
fun HeaderFooterDialog(
    currentHeader: String,
    currentFooter: String,
    showPageNumbers: Boolean,
    onDismiss: () -> Unit,
    onApply: (header: String, footer: String, showPageNum: Boolean) -> Unit
) {
    var hdr by remember { mutableStateOf(currentHeader) }
    var ftr by remember { mutableStateOf(currentFooter) }
    var pageNum by remember { mutableStateOf(showPageNumbers) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Header & Footer") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                OutlinedTextField(value = hdr, onValueChange = { hdr = it }, label = { Text("Header text") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                OutlinedTextField(value = ftr, onValueChange = { ftr = it }, label = { Text("Footer text") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                Row(
                    modifier = Modifier.fillMaxWidth().clickable { pageNum = !pageNum }.padding(vertical = 4.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text("Show A4 Page Number", style = MaterialTheme.typography.bodyMedium)
                    androidx.compose.material3.Switch(checked = pageNum, onCheckedChange = { pageNum = it })
                }
            }
        },
        confirmButton = {
            Button(onClick = { onApply(hdr, ftr, pageNum); onDismiss() }) { Text("Apply") }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Cancel") } }
    )
}

@Composable
fun EditorProofingDialog(
    blocks: List<WriterBlock>,
    wordCount: Int,
    charCount: Int,
    onDismiss: () -> Unit,
    onJumpToBlock: (String) -> Unit
) {
    val issues = remember(blocks) { WriterProofingAnalyzer.analyze(blocks) }
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Editor Proofing & Review") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                    Text("Words: $wordCount", style = MaterialTheme.typography.labelLarge.copy(fontFamily = JetBrainsMonoFontFamily))
                    Text("Chars: $charCount", style = MaterialTheme.typography.labelLarge.copy(fontFamily = JetBrainsMonoFontFamily))
                    Text("Issues: ${issues.size}", style = MaterialTheme.typography.labelLarge, color = if (issues.isEmpty()) SheetGreen else Color(0xFFD97706))
                }
                HorizontalDivider()
                if (issues.isEmpty()) {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        Icon(Icons.Rounded.CheckCircle, null, tint = SheetGreen)
                        Text("No spacing, repetition, or capitalization issues found.", style = MaterialTheme.typography.bodyMedium)
                    }
                } else {
                    LazyColumn(modifier = Modifier.heightIn(max = 260.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        items(issues) { issue ->
                            Surface(
                                shape = RoundedCornerShape(8.dp),
                                color = Color(0xFFFFFBEB),
                                border = BorderStroke(1.dp, Color(0xFFFCD34D)),
                                modifier = Modifier.fillMaxWidth().clickable {
                                    onJumpToBlock(issue.blockId)
                                    onDismiss()
                                }
                            ) {
                                Row(modifier = Modifier.padding(10.dp), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                    Icon(Icons.Rounded.Warning, null, tint = Color(0xFFD97706), modifier = Modifier.size(18.dp))
                                    Column {
                                        Text("${issue.category}: ${issue.message}", style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.Bold)
                                        Text(issue.snippet, style = MaterialTheme.typography.bodySmall, maxLines = 1)
                                    }
                                }
                            }
                        }
                    }
                }
            }
        },
        confirmButton = { Button(onClick = onDismiss) { Text("Done") } }
    )
}

@Composable
fun MailMergeDialog(
    onDismiss: () -> Unit,
    onInsertTemplateLetter: (MailMergeRecipient) -> Unit
) {
    var firstName by remember { mutableStateOf("Alex") }
    var company by remember { mutableStateOf("CAM Partners") }
    var role by remember { mutableStateOf("Operations Lead") }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Mailings — Mail Merge") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text("Preview & insert a personalized letter block using merge fields:", style = MaterialTheme.typography.bodySmall)
                OutlinedTextField(value = firstName, onValueChange = { firstName = it }, label = { Text("{{FirstName}}") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                OutlinedTextField(value = company, onValueChange = { company = it }, label = { Text("{{Company}}") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                OutlinedTextField(value = role, onValueChange = { role = it }, label = { Text("{{Role}}") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                Surface(shape = RoundedCornerShape(8.dp), color = MaterialTheme.colorScheme.surfaceVariant, modifier = Modifier.fillMaxWidth()) {
                    Text(
                        "Preview:\nDear $firstName,\nAs $role at $company, please review the attached A4 agreement.",
                        style = MaterialTheme.typography.bodySmall,
                        modifier = Modifier.padding(10.dp)
                    )
                }
            }
        },
        confirmButton = {
            Button(onClick = {
                onInsertTemplateLetter(MailMergeRecipient(firstName, company, role))
                onDismiss()
            }) { Text("Insert Merged Block") }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Cancel") } }
    )
}

@Composable
fun AddInsDialog(
    onDismiss: () -> Unit,
    onInsertBlock: (label: String, text: String) -> Unit
) {
    val items = listOf(
        "Executive Summary Card" to "Summary: Key goals, quarterly targets, and sign-off status are ready for review.",
        "Meeting Action Table" to "Action | Owner | Due Date | Status\nFinalize A4 draft | Team | Friday | In Progress\nApprove PDF | Lead | Monday | Pending",
        "Signature Block" to "Authorized Signature: ________________________\nPrinted Name: ________________________\nDate: ________________________",
        "Citation Footnote" to "[1] CAM-Office Internal Operations Standard, Revision 2026."
    )
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Add-ins & Quick Blocks") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                items.forEach { (title, content) ->
                    BackstageRow(Icons.Rounded.Add, title, content.take(55)) {
                        onInsertBlock(title, content)
                        onDismiss()
                    }
                }
            }
        },
        confirmButton = { TextButton(onClick = onDismiss) { Text("Close") } }
    )
}

@Composable
fun HelpShortcutsDialog(onDismiss: () -> Unit) {
    val shortcuts = listOf(
        "Tap any block" to "Select & edit directly on A4 sheet",
        "Format Painter" to "Copy selected style, tap next block to apply",
        "¶ Toggle" to "Show/hide paragraph & space markers",
        "AutoSave Toggle" to "Enable instant cloud saving in title bar",
        "Editing ▾" to "Switch Editing / Reviewing / Viewing modes",
        "Dictate" to "Use device speech-to-text into active block",
        "Read Aloud" to "Play document text with Android TTS"
    )
    AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Icon(Icons.Rounded.Keyboard, null, tint = WriterBlue)
                Text("Help & Quick Guide")
            }
        },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                shortcuts.forEach { (k, v) ->
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                        Text(k, style = MaterialTheme.typography.labelLarge, color = WriterBlue)
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(v, style = MaterialTheme.typography.bodySmall)
                    }
                }
            }
        },
        confirmButton = { Button(onClick = onDismiss) { Text("Got it") } }
    )
}

@Composable
fun SearchCommandsDialog(
    onDismiss: () -> Unit,
    onJumpTab: (String) -> Unit,
    onOpenFind: () -> Unit,
    onExportPdf: () -> Unit,
    onOpenProofing: () -> Unit
) {
    var q by remember { mutableStateOf("") }
    val allActions = listOf(
        "Find & Replace" to { onOpenFind() },
        "Export A4 PDF (Acrobat)" to { onExportPdf() },
        "Editor Proofing Check" to { onOpenProofing() },
        "Home Formatting" to { onJumpTab("Home") },
        "Insert Table / Page Break" to { onJumpTab("Insert") },
        "Design Theme & Watermark" to { onJumpTab("Design") },
        "Layout A4 Size & Margins" to { onJumpTab("Layout") },
        "References Table of Contents" to { onJumpTab("References") },
        "Mailings Mail Merge" to { onJumpTab("Mailings") },
        "Review Track Changes & TTS" to { onJumpTab("Review") },
        "View Rulers & Focus Mode" to { onJumpTab("View") },
        "Developer Form Fields" to { onJumpTab("Developer") }
    )
    val matches = allActions.filter { q.isBlank() || it.first.contains(q, ignoreCase = true) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                Text("Search Commands")
                IconButton(onClick = onDismiss) { Icon(Icons.Rounded.Close, contentDescription = "Close") }
            }
        },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedTextField(
                    value = q,
                    onValueChange = { q = it },
                    placeholder = { Text("Search tabs, tools, or actions…") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                LazyColumn(modifier = Modifier.heightIn(max = 260.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    items(matches) { (label, action) ->
                        Surface(
                            shape = RoundedCornerShape(8.dp),
                            color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f),
                            modifier = Modifier.fillMaxWidth().clickable { action(); onDismiss() }
                        ) {
                            Text(label, style = MaterialTheme.typography.bodyMedium, modifier = Modifier.padding(12.dp))
                        }
                    }
                }
            }
        },
        confirmButton = {}
    )
}
