package com.example.ui.writer

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AccountTree
import androidx.compose.material.icons.rounded.Apps
import androidx.compose.material.icons.rounded.ArrowDropDownCircle
import androidx.compose.material.icons.rounded.Build
import androidx.compose.material.icons.rounded.CalendarMonth
import androidx.compose.material.icons.rounded.CheckBox
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Code
import androidx.compose.material.icons.rounded.Description
import androidx.compose.material.icons.rounded.DesignServices
import androidx.compose.material.icons.rounded.Extension
import androidx.compose.material.icons.rounded.FiberManualRecord
import androidx.compose.material.icons.rounded.GroupWork
import androidx.compose.material.icons.rounded.Image
import androidx.compose.material.icons.rounded.Layers
import androidx.compose.material.icons.rounded.List
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.LockOpen
import androidx.compose.material.icons.rounded.Pause
import androidx.compose.material.icons.rounded.PersonOff
import androidx.compose.material.icons.rounded.RadioButtonChecked
import androidx.compose.material.icons.rounded.Repeat
import androidx.compose.material.icons.rounded.Security
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material.icons.rounded.Terminal
import androidx.compose.material.icons.rounded.TextFields
import androidx.compose.material.icons.rounded.Tune
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Checkbox
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.RadioButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.VerticalDivider
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.OfficeDocument
import com.example.data.WriterBlock
import com.example.ui.theme.LocalOfficeChromeColors
import com.example.ui.theme.WriterBlue

// ==================== DEVELOPER TAB MODELS ====================

enum class MacroSecurityLevel(val label: String, val desc: String) {
    DISABLE_SILENT("Disable without notification", "Block all macros silently"),
    DISABLE_NOTIFY("Disable with notification", "Ask before running unsigned macros (Recommended)"),
    SIGNED_ONLY("Disable except digitally signed", "Only allow trusted signed macros"),
    ENABLE_ALL("Enable all macros", "Not recommended for untrusted files")
}

data class WriterDeveloperState(
    val designMode: Boolean = false,
    val showXmlMappingPane: Boolean = false,
    val macroRecording: Boolean = false,
    val macroPaused: Boolean = false,
    val macroSecurity: MacroSecurityLevel = MacroSecurityLevel.DISABLE_NOTIFY,
    val attachedTemplate: String = "Normal.dotm",
    val controlTitle: String = "",
    val controlTag: String = "",
    val controlLocked: Boolean = false,
    val enabledWordAddIns: Set<String> = setOf("CAM-Office Spell Helper", "Khmer Font Utility"),
    val enabledComAddIns: Set<String> = setOf("PDF Maker Bridge", "Office Format Sync")
)

val developerTemplateCatalog = listOf(
    "Normal.dotm" to "Default blank A4 document template",
    "Corporate_Report.dotx" to "Executive report with navy headers & tables",
    "Executive_Memo.dotx" to "Clean TO/FROM/DATE/SUBJECT memo layout",
    "Academic_Paper.dotx" to "Double-spaced APA/IEEE manuscript template",
    "Angkor_Letterhead.dotx" to "CAM-Office heritage letterhead (Gold & Terracotta)"
)

// ==================== DEVELOPER RIBBON (NO NESTED horizontalScroll!) ====================

@Composable
fun WriterDeveloperRibbon(
    state: WriterDeveloperState,
    reviewState: WriterReviewState,
    hasSelectedBlock: Boolean,
    onUpdateState: (WriterDeveloperState) -> Unit,
    onUpdateReviewState: (WriterReviewState) -> Unit,
    onOpenVisualBasic: () -> Unit,
    onOpenMacros: () -> Unit,
    onOpenMacroSecurity: () -> Unit,
    onOpenAddIns: () -> Unit,
    onOpenWordAddIns: () -> Unit,
    onOpenComAddIns: () -> Unit,
    onInsertControl: (String) -> Unit,
    onOpenControlProperties: () -> Unit,
    onOpenRestrictEditing: () -> Unit,
    onOpenTemplateDialog: () -> Unit,
    onToast: (String) -> Unit
) {
    val chrome = LocalOfficeChromeColors.current
    var showLegacyMenu by remember { mutableStateOf(false) }
    var showGroupMenu by remember { mutableStateOf(false) }
    var showBlockAuthorsMenu by remember { mutableStateOf(false) }

    val propsEnabled = state.designMode || hasSelectedBlock

    Row(
        modifier = Modifier.fillMaxHeight(),
        verticalAlignment = Alignment.CenterVertically
    ) {
        // 1. CODE
        DevGroup("Code") {
            Row(horizontalArrangement = Arrangement.spacedBy(3.dp), verticalAlignment = Alignment.CenterVertically) {
                DevBigBtn("Visual\nBasic", Icons.Rounded.Code, Color(0xFF7C3AED), tag = "dev_vb", onClick = onOpenVisualBasic)
                DevBigBtn("Macros", Icons.Rounded.Terminal, WriterBlue, tag = "dev_macros", onClick = onOpenMacros)
                Column(verticalArrangement = Arrangement.spacedBy(1.dp)) {
                    DevMiniRow(
                        label = if (state.macroRecording) "Stop Recording" else "Record Macro",
                        icon = Icons.Rounded.FiberManualRecord,
                        tint = if (state.macroRecording) Color(0xFFDC2626) else Color(0xFFB91C1C),
                        onClick = {
                            if (state.macroRecording) {
                                onUpdateState(state.copy(macroRecording = false, macroPaused = false))
                                onOpenMacros()
                            } else {
                                onUpdateState(state.copy(macroRecording = true, macroPaused = false))
                                onToast("Macro recording started")
                            }
                        }
                    )
                    DevMiniRow(
                        label = if (state.macroPaused) "Resume Recording" else "Pause Recording",
                        icon = Icons.Rounded.Pause,
                        enabled = state.macroRecording,
                        tint = chrome.textMuted,
                        onClick = {
                            val next = !state.macroPaused
                            onUpdateState(state.copy(macroPaused = next))
                            onToast(if (next) "Macro paused" else "Macro resumed")
                        }
                    )
                    DevMiniRow(
                        label = "Macro Security",
                        icon = Icons.Rounded.Security,
                        tint = Color(0xFFD97706),
                        onClick = onOpenMacroSecurity
                    )
                }
            }
        }

        // 2. ADD-INS
        DevGroup("Add-ins") {
            Row(horizontalArrangement = Arrangement.spacedBy(2.dp), verticalAlignment = Alignment.CenterVertically) {
                DevBigBtn("Add-\nins", Icons.Rounded.Apps, Color(0xFF0284C7), tag = "dev_addins", onClick = onOpenAddIns)
                DevBigBtn("Word\nAdd-ins", Icons.Rounded.Settings, chrome.textMuted, tag = "dev_word_addins", onClick = onOpenWordAddIns)
                DevBigBtn("COM\nAdd-ins", Icons.Rounded.Extension, Color(0xFF0284C7), tag = "dev_com_addins", onClick = onOpenComAddIns)
            }
        }

        // 3. CONTROLS
        DevGroup("Controls") {
            Row(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalAlignment = Alignment.CenterVertically) {
                // 3-row compact content-control icon matrix matching Word Developer tab
                Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                    Row(horizontalArrangement = Arrangement.spacedBy(3.dp)) {
                        DevTinyBtn(Icons.Rounded.TextFields, "Rich Text Content Control") { onInsertControl("RICH_TEXT") }
                        DevTinyBtn(Icons.Rounded.RadioButtonChecked, "Plain Text Content Control") { onInsertControl("PLAIN_TEXT") }
                        DevTinyBtn(Icons.Rounded.Image, "Picture Content Control") { onInsertControl("PICTURE") }
                        DevTinyBtn(Icons.Rounded.Layers, "Building Block Gallery") { onInsertControl("BUILDING_BLOCK") }
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(3.dp)) {
                        DevTinyBtn(Icons.Rounded.CheckBox, "Check Box Content Control") { onInsertControl("CHECKBOX") }
                        DevTinyBtn(Icons.Rounded.List, "Combo Box Content Control") { onInsertControl("COMBO_BOX") }
                        DevTinyBtn(Icons.Rounded.ArrowDropDownCircle, "Drop-Down List Control") { onInsertControl("DROPDOWN") }
                        DevTinyBtn(Icons.Rounded.CalendarMonth, "Date Picker Control") { onInsertControl("DATE_PICKER") }
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(3.dp)) {
                        DevTinyBtn(Icons.Rounded.Repeat, "Repeating Section Control") { onInsertControl("REPEATING") }
                        Box {
                            DevTinyBtn(Icons.Rounded.Build, "Legacy Tools") { showLegacyMenu = true }
                            DropdownMenu(showLegacyMenu, { showLegacyMenu = false }) {
                                DropdownMenuItem(text = { Text("Legacy Text Form Field") }, onClick = { showLegacyMenu = false; onInsertControl("PLAIN_TEXT") })
                                DropdownMenuItem(text = { Text("Legacy Check Box Form Field") }, onClick = { showLegacyMenu = false; onInsertControl("CHECKBOX") })
                                DropdownMenuItem(text = { Text("Legacy Drop-Down Form Field") }, onClick = { showLegacyMenu = false; onInsertControl("DROPDOWN") })
                                DropdownMenuItem(text = { Text("Legacy Frame Container") }, onClick = { showLegacyMenu = false; onInsertControl("REPEATING") })
                            }
                        }
                    }
                }

                Column(verticalArrangement = Arrangement.spacedBy(1.dp)) {
                    DevMiniRow(
                        label = "Design Mode",
                        icon = Icons.Rounded.DesignServices,
                        active = state.designMode,
                        tint = if (state.designMode) WriterBlue else chrome.textMuted,
                        onClick = {
                            val next = !state.designMode
                            onUpdateState(state.copy(designMode = next))
                            onToast(if (next) "Design Mode ON — control tags visible" else "Design Mode OFF")
                        }
                    )
                    DevMiniRow(
                        label = "Properties",
                        icon = Icons.Rounded.Tune,
                        enabled = propsEnabled,
                        tint = chrome.textMuted,
                        onClick = onOpenControlProperties
                    )
                    Box {
                        DevMiniRow(
                            label = "Group ▾",
                            icon = Icons.Rounded.GroupWork,
                            enabled = propsEnabled,
                            tint = chrome.textMuted,
                            onClick = { showGroupMenu = true }
                        )
                        DropdownMenu(showGroupMenu, { showGroupMenu = false }) {
                            DropdownMenuItem(text = { Text("Group Controls") }, onClick = { showGroupMenu = false; onToast("Selected control grouped & protected") })
                            DropdownMenuItem(text = { Text("Ungroup Controls") }, onClick = { showGroupMenu = false; onToast("Controls ungrouped") })
                        }
                    }
                }
            }
        }

        // 4. MAPPING
        DevGroup("Mapping") {
            DevBigBtn(
                label = "XML Mapping\nPane",
                icon = Icons.Rounded.AccountTree,
                tint = if (state.showXmlMappingPane) WriterBlue else Color(0xFF0284C7),
                active = state.showXmlMappingPane,
                tag = "dev_xml_mapping",
                onClick = {
                    val next = !state.showXmlMappingPane
                    onUpdateState(state.copy(showXmlMappingPane = next))
                }
            )
        }

        // 5. PROTECT
        DevGroup("Protect") {
            Row(horizontalArrangement = Arrangement.spacedBy(2.dp), verticalAlignment = Alignment.CenterVertically) {
                Box {
                    DevBigBtn(
                        "Block\nAuthors ▾",
                        Icons.Rounded.PersonOff,
                        if (reviewState.blockAuthors) Color(0xFFD97706) else chrome.textMuted,
                        active = reviewState.blockAuthors,
                        tag = "dev_block_authors"
                    ) { showBlockAuthorsMenu = true }
                    DropdownMenu(showBlockAuthorsMenu, { showBlockAuthorsMenu = false }) {
                        DropdownMenuItem(
                            text = { Text(if (reviewState.blockAuthors) "Unblock Authors" else "Block Authors on Selected Area") },
                            onClick = {
                                showBlockAuthorsMenu = false
                                onUpdateReviewState(reviewState.copy(blockAuthors = !reviewState.blockAuthors))
                                onToast(if (!reviewState.blockAuthors) "Area locked from other authors" else "Author block removed")
                            }
                        )
                    }
                }
                DevBigBtn(
                    "Restrict\nEditing",
                    if (reviewState.restrictMode == ReviewRestrictionMode.NONE) Icons.Rounded.LockOpen else Icons.Rounded.Lock,
                    if (reviewState.restrictMode == ReviewRestrictionMode.NONE) Color(0xFFD97706) else Color(0xFFDC2626),
                    active = reviewState.restrictMode != ReviewRestrictionMode.NONE,
                    tag = "dev_restrict_editing",
                    onClick = onOpenRestrictEditing
                )
            }
        }

        // 6. TEMPLATES
        DevGroup("Templates", showDivider = false) {
            DevBigBtn(
                label = "Document\nTemplate",
                icon = Icons.Rounded.Description,
                tint = WriterBlue,
                tag = "dev_doc_template",
                onClick = onOpenTemplateDialog
            )
        }
    }
}

@Composable
private fun DevGroup(label: String, showDivider: Boolean = true, content: @Composable () -> Unit) {
    val chrome = LocalOfficeChromeColors.current
    Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.fillMaxHeight()) {
        Column(
            modifier = Modifier
                .fillMaxHeight()
                .padding(horizontal = 6.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.SpaceBetween
        ) {
            Box(modifier = Modifier.weight(1f), contentAlignment = Alignment.Center) {
                content()
            }
            Text(
                text = label,
                style = MaterialTheme.typography.labelSmall.copy(fontSize = 8.5.sp),
                color = chrome.textMuted,
                maxLines = 1
            )
        }
        if (showDivider) {
            VerticalDivider(modifier = Modifier.fillMaxHeight(0.78f), color = chrome.border)
        }
    }
}

@Composable
private fun DevBigBtn(
    label: String,
    icon: ImageVector,
    tint: Color,
    active: Boolean = false,
    tag: String = "",
    onClick: () -> Unit
) {
    Column(
        modifier = Modifier
            .clip(RoundedCornerShape(6.dp))
            .background(if (active) WriterBlue.copy(alpha = 0.14f) else Color.Transparent)
            .border(
                width = if (active) 1.dp else 0.dp,
                color = if (active) WriterBlue.copy(alpha = 0.45f) else Color.Transparent,
                shape = RoundedCornerShape(6.dp)
            )
            .clickable(onClick = onClick)
            .padding(horizontal = 6.dp, vertical = 3.dp)
            .then(if (tag.isNotBlank()) Modifier.testTag(tag) else Modifier),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center
    ) {
        Icon(icon, contentDescription = label.replace("\n", " "), tint = tint, modifier = Modifier.size(19.dp))
        Spacer(modifier = Modifier.height(2.dp))
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall.copy(fontSize = 8.5.sp, lineHeight = 9.5.sp),
            color = MaterialTheme.colorScheme.onSurface,
            textAlign = TextAlign.Center,
            maxLines = 2
        )
    }
}

@Composable
private fun DevMiniRow(
    label: String,
    icon: ImageVector,
    enabled: Boolean = true,
    active: Boolean = false,
    tint: Color,
    onClick: () -> Unit
) {
    Row(
        modifier = Modifier
            .alpha(if (enabled) 1f else 0.42f)
            .clip(RoundedCornerShape(4.dp))
            .background(if (active) WriterBlue.copy(alpha = 0.14f) else Color.Transparent)
            .clickable(enabled = enabled, onClick = onClick)
            .padding(horizontal = 4.dp, vertical = 1.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(4.dp)
    ) {
        Icon(icon, contentDescription = label, tint = tint, modifier = Modifier.size(12.dp))
        Text(label, fontSize = 9.5.sp, color = MaterialTheme.colorScheme.onSurface, maxLines = 1)
    }
}

@Composable
private fun DevTinyBtn(icon: ImageVector, desc: String, onClick: () -> Unit) {
    Box(
        modifier = Modifier
            .size(19.dp)
            .clip(RoundedCornerShape(4.dp))
            .background(MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.55f))
            .clickable(onClick = onClick),
        contentAlignment = Alignment.Center
    ) {
        Icon(icon, contentDescription = desc, tint = WriterBlue, modifier = Modifier.size(13.dp))
    }
}

// ==================== XML MAPPING PANE ====================

@Composable
fun WriterXmlMappingPane(
    doc: OfficeDocument,
    blocks: List<WriterBlock>,
    attachedTemplate: String,
    onInsertXmlNode: (String) -> Unit,
    onClose: () -> Unit,
    modifier: Modifier = Modifier
) {
    val chrome = LocalOfficeChromeColors.current
    Surface(
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(1.dp, chrome.border),
        modifier = modifier.fillMaxHeight()
    ) {
        Column(modifier = Modifier.padding(10.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text("XML Mapping", style = MaterialTheme.typography.titleSmall, maxLines = 1)
                IconButton(onClick = onClose, modifier = Modifier.testTag("close_xml_pane_btn")) {
                    Icon(Icons.Rounded.Close, contentDescription = "Close XML mapping pane", modifier = Modifier.size(16.dp))
                }
            }
            HorizontalDivider(color = chrome.border)
            Spacer(modifier = Modifier.height(6.dp))
            Text("Custom XML Part: coreProperties", fontSize = 10.sp, color = WriterBlue, fontWeight = FontWeight.Bold)
            Spacer(modifier = Modifier.height(6.dp))
            LazyColumn(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                val coreNodes = listOf(
                    "dc:title" to doc.title,
                    "dc:template" to attachedTemplate,
                    "cp:pages" to doc.pageCount.toString(),
                    "cp:zoom" to "${doc.zoomPercent}%"
                )
                items(coreNodes) { (tag, valText) ->
                    Surface(
                        shape = RoundedCornerShape(6.dp),
                        color = WriterBlue.copy(alpha = 0.06f),
                        modifier = Modifier.fillMaxWidth().clickable { onInsertXmlNode("<$tag>$valText</$tag>") }
                    ) {
                        Column(modifier = Modifier.padding(8.dp)) {
                            Text("<$tag>", fontSize = 10.sp, fontFamily = FontFamily.Monospace, color = WriterBlue, fontWeight = FontWeight.Bold)
                            Text(valText, fontSize = 10.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
                        }
                    }
                }
                item {
                    Spacer(modifier = Modifier.height(6.dp))
                    Text("w:body Nodes (${blocks.size})", fontSize = 10.sp, color = chrome.textMuted, fontWeight = FontWeight.Bold)
                }
                itemsIndexed(blocks.take(40)) { idx, b ->
                    Surface(
                        shape = RoundedCornerShape(6.dp),
                        color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.4f),
                        modifier = Modifier.fillMaxWidth().clickable {
                            onInsertXmlNode("<w:p type=\"${b.type.name}\">${b.text.take(80)}</w:p>")
                        }
                    ) {
                        Text(
                            text = "${idx + 1}. <w:${b.type.name.lowercase()}> ${b.text.take(36)}",
                            fontSize = 9.5.sp,
                            fontFamily = FontFamily.Monospace,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 5.dp)
                        )
                    }
                }
            }
            Text("Tap any XML node to insert its tag into the document.", fontSize = 9.5.sp, color = chrome.textMuted)
        }
    }
}

// ==================== DEVELOPER DIALOGS ====================

@Composable
fun DeveloperVisualBasicDialog(
    docTitle: String,
    onDismiss: () -> Unit,
    onRunScript: (name: String, outputText: String) -> Unit
) {
    var code by remember {
        mutableStateOf(
            "Sub InsertHeaderSummary()\n" +
                "  ' CAM-Office Automation Script\n" +
                "  Selection.TypeText \"Approved Summary — $docTitle\"\n" +
                "End Sub"
        )
    }
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Visual Basic / Script Editor") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text("Edit the automation macro snippet and tap Run to insert output into your document:", style = MaterialTheme.typography.bodySmall)
                OutlinedTextField(
                    value = code,
                    onValueChange = { code = it },
                    textStyle = MaterialTheme.typography.bodySmall.copy(fontFamily = FontFamily.Monospace, fontSize = 11.sp),
                    modifier = Modifier.fillMaxWidth().height(160.dp)
                )
            }
        },
        confirmButton = {
            Button(onClick = {
                val quoted = Regex("\"([^\"]+)\"").find(code)?.groupValues?.get(1)
                    ?: "Script output generated for $docTitle"
                onRunScript("VBA Script", quoted)
                onDismiss()
            }) { Text("Run Script") }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Close") } }
    )
}

@Composable
fun DeveloperMacroSecurityDialog(
    current: MacroSecurityLevel,
    onDismiss: () -> Unit,
    onSelect: (MacroSecurityLevel) -> Unit
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Trust Center — Macro Security") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                MacroSecurityLevel.entries.forEach { lvl ->
                    Row(
                        modifier = Modifier.fillMaxWidth().clickable { onSelect(lvl); onDismiss() }.padding(vertical = 4.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        RadioButton(selected = current == lvl, onClick = { onSelect(lvl); onDismiss() })
                        Column {
                            Text(lvl.label, style = MaterialTheme.typography.bodySmall, fontWeight = FontWeight.SemiBold)
                            Text(lvl.desc, fontSize = 10.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                    }
                }
            }
        },
        confirmButton = { TextButton(onClick = onDismiss) { Text("Close") } }
    )
}

@Composable
fun DeveloperAddInsDialog(
    title: String,
    items: List<String>,
    enabledItems: Set<String>,
    onDismiss: () -> Unit,
    onSave: (Set<String>) -> Unit
) {
    var draft by remember { mutableStateOf(enabledItems) }
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(title) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                items.forEach { name ->
                    val checked = name in draft
                    Row(
                        modifier = Modifier.fillMaxWidth().clickable {
                            draft = if (checked) draft - name else draft + name
                        },
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Checkbox(checked = checked, onCheckedChange = {
                            draft = if (it) draft + name else draft - name
                        })
                        Text(name, style = MaterialTheme.typography.bodySmall)
                    }
                }
            }
        },
        confirmButton = { Button(onClick = { onSave(draft); onDismiss() }) { Text("OK") } },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Cancel") } }
    )
}

@Composable
fun DeveloperControlPropertiesDialog(
    title: String,
    tag: String,
    locked: Boolean,
    onDismiss: () -> Unit,
    onApply: (title: String, tag: String, locked: Boolean) -> Unit
) {
    var t by remember { mutableStateOf(title) }
    var tg by remember { mutableStateOf(tag) }
    var lk by remember { mutableStateOf(locked) }
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Content Control Properties") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedTextField(t, { t = it }, label = { Text("Title") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                OutlinedTextField(tg, { tg = it }, label = { Text("Tag / XML Key") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.clickable { lk = !lk }) {
                    Checkbox(checked = lk, onCheckedChange = { lk = it })
                    Text("Lock control content from deletion", style = MaterialTheme.typography.bodySmall)
                }
            }
        },
        confirmButton = { Button(onClick = { onApply(t, tg, lk); onDismiss() }) { Text("OK") } },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Cancel") } }
    )
}

@Composable
fun DeveloperTemplateDialog(
    currentTemplate: String,
    onDismiss: () -> Unit,
    onSelect: (String) -> Unit
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Document Template") },
        text = {
            LazyColumn(modifier = Modifier.heightIn(max = 260.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                items(developerTemplateCatalog) { (name, desc) ->
                    Row(
                        modifier = Modifier.fillMaxWidth().clickable { onSelect(name); onDismiss() }.padding(vertical = 4.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        RadioButton(selected = currentTemplate == name, onClick = { onSelect(name); onDismiss() })
                        Column {
                            Text(name, style = MaterialTheme.typography.bodySmall, fontWeight = FontWeight.SemiBold)
                            Text(desc, fontSize = 10.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                    }
                }
            }
        },
        confirmButton = { TextButton(onClick = onDismiss) { Text("Close") } }
    )
}
