package com.example.ui.writer

import android.content.Context
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.ArrowForward
import androidx.compose.material.icons.automirrored.rounded.Rule
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Badge
import androidx.compose.material.icons.rounded.CheckCircleOutline
import androidx.compose.material.icons.rounded.CompareArrows
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.EditNote
import androidx.compose.material.icons.rounded.Email
import androidx.compose.material.icons.rounded.FindInPage
import androidx.compose.material.icons.rounded.FirstPage
import androidx.compose.material.icons.rounded.GroupAdd
import androidx.compose.material.icons.rounded.Highlight
import androidx.compose.material.icons.rounded.Input
import androidx.compose.material.icons.rounded.KeyboardArrowDown
import androidx.compose.material.icons.rounded.Label
import androidx.compose.material.icons.rounded.LastPage
import androidx.compose.material.icons.rounded.MarkEmailRead
import androidx.compose.material.icons.rounded.PictureAsPdf
import androidx.compose.material.icons.rounded.Preview
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Send
import androidx.compose.material.icons.rounded.WavingHand
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Checkbox
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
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
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.WriterBlock
import com.example.ui.theme.LocalOfficeChromeColors
import com.example.ui.theme.PdfRed
import com.example.ui.theme.WriterBlue
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import java.util.UUID

// ==================== RIBBON DISPLAY MODE ====================

enum class RibbonDisplayMode(val label: String, val desc: String) {
    ALWAYS_SHOW("Always Show Ribbon", "Keep ribbon tabs and commands visible"),
    SHOW_TABS_ONLY("Show Tabs Only", "Hide commands until you tap a tab")
}

object RibbonDisplayStore {
    private const val PREFS = "cam_office_ribbon_prefs"
    private const val KEY_MODE = "ribbon_display_mode"

    fun load(context: Context): RibbonDisplayMode {
        val raw = context.getSharedPreferences(PREFS, Context.MODE_PRIVATE).getString(KEY_MODE, null)
        return RibbonDisplayMode.entries.firstOrNull { it.name == raw } ?: RibbonDisplayMode.ALWAYS_SHOW
    }

    fun save(context: Context, mode: RibbonDisplayMode) {
        context.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
            .edit().putString(KEY_MODE, mode.name).apply()
    }
}

// ==================== MAILINGS MODELS & ENGINE ====================

data class MailingRecipient(
    val id: String = UUID.randomUUID().toString().take(8),
    val firstName: String,
    val lastName: String = "",
    val company: String = "",
    val role: String = "",
    val email: String = "",
    val address: String = "",
    val city: String = "",
    val country: String = "",
    val included: Boolean = true
) {
    val fullName: String get() = "$firstName $lastName".trim().ifBlank { company.ifBlank { "Recipient" } }
}

data class WriterMailingsState(
    val mergeType: String = "Letters",
    val recipients: List<MailingRecipient> = emptyList(),
    val highlightFields: Boolean = false,
    val previewResults: Boolean = false,
    val activeRecordIndex: Int = 0,
    val fieldMapping: Map<String, String> = defaultFieldMapping()
) {
    val activeRecipients: List<MailingRecipient> get() = recipients.filter { it.included }
    val currentRecipient: MailingRecipient?
        get() = activeRecipients.takeIf { it.isNotEmpty() }?.let { list ->
            list[activeRecordIndex.coerceIn(0, list.lastIndex)]
        }

    companion object {
        val standardFields = listOf(
            "FirstName", "LastName", "Company", "Role", "Email", "Address", "City", "Country", "Date"
        )

        fun defaultFieldMapping(): Map<String, String> =
            standardFields.associateWith { it }
    }
}

object MailingsMergeEngine {
    fun resolveText(text: String, recipient: MailingRecipient?): String {
        if (recipient == null) return text
        val today = SimpleDateFormat("yyyy-MM-dd", Locale.US).format(Date())
        return text
            .replace("«FirstName»", recipient.firstName)
            .replace("«LastName»", recipient.lastName)
            .replace("«Company»", recipient.company)
            .replace("«Role»", recipient.role)
            .replace("«Email»", recipient.email)
            .replace("«Address»", recipient.address)
            .replace("«City»", recipient.city)
            .replace("«Country»", recipient.country)
            .replace("«Date»", today)
            .replace("{{RecipientName}}", recipient.fullName)
            .replace("{{FirstName}}", recipient.firstName)
            .replace("{{Company}}", recipient.company)
            .replace("{{Role}}", recipient.role)
            .replace("{{StreetAddress}}", recipient.address)
            .replace("{{City}}", recipient.city)
            .replace("{{PostalCode}}", recipient.country)
    }

    fun parseCsv(raw: String): List<MailingRecipient> {
        val lines = raw.lines().filter { it.isNotBlank() }
        if (lines.isEmpty()) return emptyList()
        val sep = if (lines.first().contains('\t')) '\t' else ','
        val headers = lines.first().split(sep).map { it.trim().trim('"').lowercase(Locale.ROOT) }
        val hasHeader = headers.any { it.contains("name") || it.contains("email") || it.contains("company") || it.contains("city") }
        val dataLines = if (hasHeader) lines.drop(1) else lines

        fun col(vals: List<String>, keys: List<String>, fallbackIdx: Int): String {
            if (hasHeader) {
                val idx = headers.indexOfFirst { h -> keys.any { k -> h.contains(k) } }
                if (idx in vals.indices) return vals[idx].trim().trim('"')
            }
            return vals.getOrElse(fallbackIdx) { "" }.trim().trim('"')
        }

        return dataLines.mapNotNull { line ->
            val vals = line.split(sep)
            val first = col(vals, listOf("first", "name"), 0)
            if (first.isBlank()) return@mapNotNull null
            MailingRecipient(
                firstName = first,
                lastName = col(vals, listOf("last", "surname"), 1),
                company = col(vals, listOf("company", "org"), 2),
                role = col(vals, listOf("role", "title"), 3),
                email = col(vals, listOf("email", "mail"), 4),
                address = col(vals, listOf("address", "street"), 5),
                city = col(vals, listOf("city"), 6),
                country = col(vals, listOf("country", "postal", "zip"), 7)
            )
        }
    }

    fun sampleRecipients(): List<MailingRecipient> = listOf(
        MailingRecipient(firstName = "Sokha", lastName = "Chan", company = "Angkor Logistics", role = "Operations Director", email = "sokha@angkorlog.example", address = "42 Preah Monivong Blvd", city = "Phnom Penh", country = "Cambodia"),
        MailingRecipient(firstName = "Dara", lastName = "Lim", company = "Bayon Ventures", role = "Managing Partner", email = "dara@bayonventures.example", address = "18 Sivutha Blvd", city = "Siem Reap", country = "Cambodia"),
        MailingRecipient(firstName = "Vanna", lastName = "Meas", company = "Mekong Tech", role = "Head of Product", email = "vanna@mekongtech.example", address = "91 Norodom Blvd", city = "Phnom Penh", country = "Cambodia")
    )

    fun checkErrors(blocks: List<WriterBlock>, state: WriterMailingsState): List<String> {
        val issues = mutableListOf<String>()
        if (state.activeRecipients.isEmpty()) {
            issues.add("No active recipients selected. Use Select Recipients to add a list.")
        } else {
            state.activeRecipients.forEach { r ->
                if (r.email.isBlank()) issues.add("${r.fullName}: missing email address")
                if (r.address.isBlank()) issues.add("${r.fullName}: missing street address")
            }
        }
        blocks.forEachIndexed { idx, b ->
            val openGuillemet = b.text.count { it == '«' }
            val closeGuillemet = b.text.count { it == '»' }
            if (openGuillemet != closeGuillemet) {
                issues.add("Block ${idx + 1}: unclosed merge field marker (« / »)")
            }
        }
        return issues
    }
}

// ==================== MAILINGS RIBBON (6 GROUPS) ====================

/**
 * Full desktop-parity Word Mailings tab matching the screenshot:
 * 1. Create                (Envelopes | Labels)
 * 2. Start Mail Merge      (Start Mail Merge ▾ | Select Recipients ▾ | Edit Recipient List)
 * 3. Write & Insert Fields (Highlight Merge Fields | Address Block | Greeting Line | Insert Merge Field ▾ | Rules ▾ | Match Fields | Update Labels)
 * 4. Preview Results       (Preview Results | |< < [1] > >| | Find Recipient | Check for Errors)
 * 5. Finish                (Finish & Merge ▾)
 * 6. Acrobat               (Merge to Adobe PDF)
 */
@Composable
fun WriterMailingsRibbon(
    state: WriterMailingsState,
    onUpdateState: (WriterMailingsState) -> Unit,
    onOpenEnvelopes: () -> Unit,
    onOpenLabels: () -> Unit,
    onOpenNewRecipient: () -> Unit,
    onPickRecipientCsv: () -> Unit,
    onOpenEditRecipients: () -> Unit,
    onInsertField: (String) -> Unit,
    onInsertAddressBlock: () -> Unit,
    onOpenGreetingLine: () -> Unit,
    onInsertRule: (String) -> Unit,
    onOpenMatchFields: () -> Unit,
    onUpdateLabels: () -> Unit,
    onOpenFindRecipient: () -> Unit,
    onCheckErrors: () -> Unit,
    onFinishMergeAction: (String) -> Unit,
    onMergeToPdf: () -> Unit,
    onToast: (String) -> Unit
) {
    val chrome = LocalOfficeChromeColors.current
    val hasRecipients = state.activeRecipients.isNotEmpty()
    val totalActive = state.activeRecipients.size
    val displayIdx = if (hasRecipients) state.activeRecordIndex.coerceIn(0, totalActive - 1) + 1 else 0

    var showStartMenu by remember { mutableStateOf(false) }
    var showRecipientsMenu by remember { mutableStateOf(false) }
    var showFieldMenu by remember { mutableStateOf(false) }
    var showRulesMenu by remember { mutableStateOf(false) }
    var showFinishMenu by remember { mutableStateOf(false) }

    Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.fillMaxHeight()) {
        // 1. Create
        MailRibbonGroup("Create") {
            Row(horizontalArrangement = Arrangement.spacedBy(4.dp), verticalAlignment = Alignment.CenterVertically) {
                MailBigButton("Envelopes", Icons.Rounded.Email, WriterBlue, tag = "mail_envelopes_btn", onClick = onOpenEnvelopes)
                MailBigButton("Labels", Icons.Rounded.Label, Color(0xFF0369A1), tag = "mail_labels_btn", onClick = onOpenLabels)
            }
        }

        // 2. Start Mail Merge
        MailRibbonGroup("Start Mail Merge") {
            Row(horizontalArrangement = Arrangement.spacedBy(4.dp), verticalAlignment = Alignment.CenterVertically) {
                Box {
                    MailBigButton("Start Mail\nMerge", Icons.Rounded.MarkEmailRead, WriterBlue, hasDropdown = true, tag = "mail_start_merge_btn") {
                        showStartMenu = true
                    }
                    DropdownMenu(showStartMenu, { showStartMenu = false }) {
                        listOf("Letters", "E-mail Messages", "Envelopes", "Labels", "Directory", "Normal Word Document").forEach { mode ->
                            DropdownMenuItem(
                                text = { Text(if (state.mergeType == mode) "✓ $mode" else mode) },
                                onClick = {
                                    showStartMenu = false
                                    onUpdateState(state.copy(mergeType = mode))
                                    onToast("Mail Merge format: $mode")
                                }
                            )
                        }
                    }
                }
                Box {
                    MailBigButton("Select\nRecipients", Icons.Rounded.GroupAdd, WriterBlue, hasDropdown = true, tag = "mail_select_recipients_btn") {
                        showRecipientsMenu = true
                    }
                    DropdownMenu(showRecipientsMenu, { showRecipientsMenu = false }) {
                        DropdownMenuItem(
                            text = { Text("Type a New List…") },
                            onClick = { showRecipientsMenu = false; onOpenNewRecipient() }
                        )
                        DropdownMenuItem(
                            text = { Text("Use an Existing List (CSV/TXT)…") },
                            onClick = { showRecipientsMenu = false; onPickRecipientCsv() }
                        )
                        HorizontalDivider()
                        DropdownMenuItem(
                            text = { Text("Load Sample Recipients (3)") },
                            onClick = {
                                showRecipientsMenu = false
                                onUpdateState(state.copy(recipients = MailingsMergeEngine.sampleRecipients(), activeRecordIndex = 0))
                                onToast("Loaded 3 sample recipients")
                            }
                        )
                    }
                }
                MailBigButton(
                    label = "Edit\nRecipient List",
                    icon = Icons.Rounded.EditNote,
                    tint = if (hasRecipients) WriterBlue else chrome.textMuted,
                    enabled = state.recipients.isNotEmpty(),
                    tag = "mail_edit_recipients_btn",
                    onClick = onOpenEditRecipients
                )
            }
        }

        // 3. Write & Insert Fields
        MailRibbonGroup("Write & Insert Fields") {
            Row(horizontalArrangement = Arrangement.spacedBy(4.dp), verticalAlignment = Alignment.CenterVertically) {
                MailBigButton(
                    label = "Highlight\nMerge Fields",
                    icon = Icons.Rounded.Highlight,
                    tint = if (state.highlightFields) Color(0xFFB45309) else WriterBlue,
                    enabled = hasRecipients,
                    active = state.highlightFields
                ) {
                    onUpdateState(state.copy(highlightFields = !state.highlightFields))
                    onToast(if (!state.highlightFields) "Merge field highlighting ON" else "Merge field highlighting OFF")
                }
                MailBigButton("Address\nBlock", Icons.Rounded.Badge, WriterBlue, enabled = hasRecipients, onClick = onInsertAddressBlock)
                MailBigButton("Greeting\nLine", Icons.Rounded.WavingHand, WriterBlue, enabled = hasRecipients, onClick = onOpenGreetingLine)
                Box {
                    MailBigButton("Insert Merge\nField", Icons.Rounded.Input, WriterBlue, hasDropdown = true, enabled = hasRecipients, tag = "mail_insert_field_btn") {
                        showFieldMenu = true
                    }
                    DropdownMenu(showFieldMenu, { showFieldMenu = false }) {
                        WriterMailingsState.standardFields.forEach { fld ->
                            DropdownMenuItem(
                                text = { Text("«$fld»") },
                                onClick = { showFieldMenu = false; onInsertField("«$fld»") }
                            )
                        }
                    }
                }
                Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                    Box {
                        MailSmallRowButton("Rules", Icons.AutoMirrored.Rounded.Rule, hasDropdown = true, enabled = hasRecipients) {
                            showRulesMenu = true
                        }
                        DropdownMenu(showRulesMenu, { showRulesMenu = false }) {
                            listOf(
                                "If...Then...Else..." to "«IF Condition THEN Result ELSE Other»",
                                "Fill-in..." to "[Fill-in: Prompt response]",
                                "Ask..." to "[Ask: Bookmark response]",
                                "Skip Record If..." to "[Skip Record If: Field = Value]",
                                "Next Record" to "«Next Record»"
                            ).forEach { (lbl, token) ->
                                DropdownMenuItem(
                                    text = { Text(lbl) },
                                    onClick = { showRulesMenu = false; onInsertRule(token) }
                                )
                            }
                        }
                    }
                    MailSmallRowButton("Match Fields", Icons.Rounded.CompareArrows, enabled = hasRecipients, onClick = onOpenMatchFields)
                    MailSmallRowButton("Update Labels", Icons.Rounded.Refresh, enabled = hasRecipients, onClick = onUpdateLabels)
                }
            }
        }

        // 4. Preview Results
        MailRibbonGroup("Preview Results") {
            Row(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalAlignment = Alignment.CenterVertically) {
                MailBigButton(
                    label = "Preview\nResults",
                    icon = Icons.Rounded.Preview,
                    tint = if (state.previewResults) Color(0xFF047857) else WriterBlue,
                    enabled = hasRecipients,
                    active = state.previewResults,
                    tag = "mail_preview_btn"
                ) {
                    onUpdateState(state.copy(previewResults = !state.previewResults))
                }
                Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                    // Navigation row: |< < [ 1 ] > >|
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(1.dp)) {
                        NavStepIcon(Icons.Rounded.FirstPage, "First", hasRecipients) {
                            onUpdateState(state.copy(activeRecordIndex = 0))
                        }
                        NavStepIcon(Icons.AutoMirrored.Rounded.ArrowBack, "Previous", hasRecipients) {
                            val next = (state.activeRecordIndex - 1).coerceAtLeast(0)
                            onUpdateState(state.copy(activeRecordIndex = next))
                        }
                        Surface(
                            shape = RoundedCornerShape(4.dp),
                            border = BorderStroke(1.dp, chrome.border),
                            color = MaterialTheme.colorScheme.surface
                        ) {
                            Text(
                                text = "$displayIdx",
                                style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.sp, fontWeight = FontWeight.SemiBold),
                                textAlign = TextAlign.Center,
                                modifier = Modifier.width(34.dp).padding(vertical = 2.dp)
                            )
                        }
                        NavStepIcon(Icons.AutoMirrored.Rounded.ArrowForward, "Next", hasRecipients) {
                            val next = (state.activeRecordIndex + 1).coerceAtMost((totalActive - 1).coerceAtLeast(0))
                            onUpdateState(state.copy(activeRecordIndex = next))
                        }
                        NavStepIcon(Icons.Rounded.LastPage, "Last", hasRecipients) {
                            onUpdateState(state.copy(activeRecordIndex = (totalActive - 1).coerceAtLeast(0)))
                        }
                    }
                    MailSmallRowButton("Find Recipient", Icons.Rounded.FindInPage, enabled = hasRecipients, onClick = onOpenFindRecipient)
                    MailSmallRowButton("Check for Errors", Icons.Rounded.CheckCircleOutline, enabled = hasRecipients, onClick = onCheckErrors)
                }
            }
        }

        // 5. Finish
        MailRibbonGroup("Finish") {
            Box {
                MailBigButton(
                    label = "Finish &\nMerge",
                    icon = Icons.Rounded.Send,
                    tint = Color(0xFF047857),
                    hasDropdown = true,
                    enabled = hasRecipients,
                    tag = "mail_finish_merge_btn"
                ) { showFinishMenu = true }
                DropdownMenu(showFinishMenu, { showFinishMenu = false }) {
                    DropdownMenuItem(text = { Text("Edit Individual Documents") }, onClick = { showFinishMenu = false; onFinishMergeAction("APPLY") })
                    DropdownMenuItem(text = { Text("Print / Export Merged PDF") }, onClick = { showFinishMenu = false; onFinishMergeAction("PDF") })
                    DropdownMenuItem(text = { Text("Send E-mail Messages…") }, onClick = { showFinishMenu = false; onFinishMergeAction("EMAIL") })
                }
            }
        }

        // 6. Acrobat
        MailRibbonGroup("Acrobat", showDivider = false) {
            MailBigButton(
                label = "Merge to\nAdobe PDF",
                icon = Icons.Rounded.PictureAsPdf,
                tint = PdfRed,
                tag = "mail_merge_pdf_btn",
                onClick = onMergeToPdf
            )
        }
    }
}

@Composable
private fun MailRibbonGroup(label: String, showDivider: Boolean = true, content: @Composable () -> Unit) {
    val chrome = LocalOfficeChromeColors.current
    Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.fillMaxHeight()) {
        Column(
            modifier = Modifier.fillMaxHeight().padding(horizontal = 8.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.SpaceBetween
        ) {
            Box(modifier = Modifier.weight(1f), contentAlignment = Alignment.Center) {
                content()
            }
            Text(
                text = label,
                style = MaterialTheme.typography.labelSmall.copy(fontSize = 9.sp),
                color = chrome.textMuted,
                maxLines = 1
            )
        }
        if (showDivider) {
            VerticalDivider(color = chrome.border, modifier = Modifier.fillMaxHeight(0.84f).padding(vertical = 4.dp))
        }
    }
}

@Composable
private fun MailBigButton(
    label: String,
    icon: ImageVector,
    tint: Color = WriterBlue,
    hasDropdown: Boolean = false,
    enabled: Boolean = true,
    active: Boolean = false,
    tag: String? = null,
    onClick: () -> Unit
) {
    val chrome = LocalOfficeChromeColors.current
    val resolvedTint = if (enabled) tint else chrome.textMuted.copy(alpha = 0.45f)
    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center,
        modifier = Modifier
            .then(if (tag != null) Modifier.testTag(tag) else Modifier)
            .background(if (active) WriterBlue.copy(alpha = 0.12f) else Color.Transparent, RoundedCornerShape(6.dp))
            .clickable(enabled = enabled, onClick = onClick)
            .padding(horizontal = 5.dp, vertical = 2.dp)
    ) {
        Icon(icon, contentDescription = label.replace("\n", " "), tint = resolvedTint, modifier = Modifier.size(21.dp))
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text(
                text = label,
                style = MaterialTheme.typography.labelSmall.copy(fontSize = 9.sp, lineHeight = 10.sp),
                color = if (enabled) MaterialTheme.colorScheme.onSurface else chrome.textMuted.copy(alpha = 0.55f),
                textAlign = TextAlign.Center,
                maxLines = 2
            )
            if (hasDropdown) Icon(Icons.Rounded.KeyboardArrowDown, null, tint = resolvedTint, modifier = Modifier.size(11.dp))
        }
    }
}

@Composable
private fun MailSmallRowButton(
    label: String,
    icon: ImageVector,
    hasDropdown: Boolean = false,
    enabled: Boolean = true,
    onClick: () -> Unit
) {
    val chrome = LocalOfficeChromeColors.current
    val tint = if (enabled) MaterialTheme.colorScheme.onSurface else chrome.textMuted.copy(alpha = 0.45f)
    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(3.dp),
        modifier = Modifier
            .clickable(enabled = enabled, onClick = onClick)
            .padding(horizontal = 4.dp, vertical = 1.dp)
    ) {
        Icon(icon, null, tint = tint, modifier = Modifier.size(12.dp))
        Text(label, style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.sp), color = tint, maxLines = 1, overflow = TextOverflow.Ellipsis)
        if (hasDropdown) Icon(Icons.Rounded.KeyboardArrowDown, null, tint = tint, modifier = Modifier.size(11.dp))
    }
}

@Composable
private fun NavStepIcon(icon: ImageVector, desc: String, enabled: Boolean, onClick: () -> Unit) {
    val chrome = LocalOfficeChromeColors.current
    Box(
        modifier = Modifier
            .clickable(enabled = enabled, onClick = onClick)
            .padding(2.dp),
        contentAlignment = Alignment.Center
    ) {
        Icon(icon, contentDescription = desc, tint = if (enabled) WriterBlue else chrome.textMuted.copy(alpha = 0.4f), modifier = Modifier.size(15.dp))
    }
}

// ==================== DIALOGS ====================

@Composable
fun EnvelopesDialog(
    defaultDelivery: String,
    onDismiss: () -> Unit,
    onInsert: (String) -> Unit
) {
    var delivery by remember { mutableStateOf(defaultDelivery) }
    var returnAddr by remember { mutableStateOf("") }
    var envSize by remember { mutableStateOf("DL (110 × 220 mm)") }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Envelopes") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedTextField(value = delivery, onValueChange = { delivery = it }, label = { Text("Delivery address") }, minLines = 2, modifier = Modifier.fillMaxWidth())
                OutlinedTextField(value = returnAddr, onValueChange = { returnAddr = it }, label = { Text("Return address (optional)") }, minLines = 2, modifier = Modifier.fillMaxWidth())
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp), modifier = Modifier.horizontalScroll(rememberScrollState())) {
                    listOf("DL (110 × 220 mm)", "C5 (162 × 229 mm)", "Size 10 (4⅛ × 9½ in)").forEach { sz ->
                        FilterChip(selected = envSize == sz, onClick = { envSize = sz }, label = { Text(sz) })
                    }
                }
            }
        },
        confirmButton = {
            Button(onClick = {
                val txt = buildString {
                    appendLine("ENVELOPE — $envSize")
                    if (returnAddr.isNotBlank()) appendLine("FROM: ${returnAddr.trim()}")
                    append("TO: ${delivery.trim().ifBlank { "«FirstName» «LastName»\n«Address»\n«City», «Country»" }}")
                }
                onInsert(txt)
                onDismiss()
            }) { Text("Add to Document") }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Cancel") } }
    )
}

@Composable
fun LabelsDialog(
    defaultAddress: String,
    onDismiss: () -> Unit,
    onInsert: (String) -> Unit
) {
    var address by remember { mutableStateOf(defaultAddress) }
    var perPage by remember { mutableStateOf("Full page (2 × 2)") }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Labels") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedTextField(value = address, onValueChange = { address = it }, label = { Text("Address / label text") }, minLines = 2, modifier = Modifier.fillMaxWidth())
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    listOf("Single label", "Full page (2 × 2)").forEach { opt ->
                        FilterChip(selected = perPage == opt, onClick = { perPage = opt }, label = { Text(opt) })
                    }
                }
            }
        },
        confirmButton = {
            Button(onClick = {
                val clean = address.trim().ifBlank { "«FirstName» «LastName» — «Company»" }.replace("\n", ", ")
                val out = if (perPage.startsWith("Single")) clean else "$clean | $clean\n$clean | $clean"
                onInsert(out)
                onDismiss()
            }) { Text("Insert Labels") }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Cancel") } }
    )
}

@Composable
fun NewRecipientDialog(
    onDismiss: () -> Unit,
    onAdd: (MailingRecipient) -> Unit
) {
    var first by remember { mutableStateOf("") }
    var last by remember { mutableStateOf("") }
    var company by remember { mutableStateOf("") }
    var email by remember { mutableStateOf("") }
    var address by remember { mutableStateOf("") }
    var city by remember { mutableStateOf("") }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("New Address List Entry") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    OutlinedTextField(value = first, onValueChange = { first = it }, label = { Text("First Name") }, singleLine = true, modifier = Modifier.weight(1f))
                    OutlinedTextField(value = last, onValueChange = { last = it }, label = { Text("Last Name") }, singleLine = true, modifier = Modifier.weight(1f))
                }
                OutlinedTextField(value = company, onValueChange = { company = it }, label = { Text("Company") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                OutlinedTextField(value = email, onValueChange = { email = it }, label = { Text("E-mail") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    OutlinedTextField(value = address, onValueChange = { address = it }, label = { Text("Address") }, singleLine = true, modifier = Modifier.weight(1.2f))
                    OutlinedTextField(value = city, onValueChange = { city = it }, label = { Text("City") }, singleLine = true, modifier = Modifier.weight(0.8f))
                }
            }
        },
        confirmButton = {
            Button(
                enabled = first.isNotBlank() || company.isNotBlank(),
                onClick = {
                    onAdd(
                        MailingRecipient(
                            firstName = first.trim(),
                            lastName = last.trim(),
                            company = company.trim(),
                            email = email.trim(),
                            address = address.trim(),
                            city = city.trim()
                        )
                    )
                    onDismiss()
                }
            ) { Text("Add Recipient") }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Cancel") } }
    )
}

@Composable
fun EditRecipientListDialog(
    recipients: List<MailingRecipient>,
    onDismiss: () -> Unit,
    onAddNew: () -> Unit,
    onUpdate: (List<MailingRecipient>) -> Unit
) {
    val chrome = LocalOfficeChromeColors.current
    AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                Text("Mail Merge Recipients (${recipients.count { it.included }}/${recipients.size})")
                TextButton(onClick = onAddNew) {
                    Icon(Icons.Rounded.Add, null, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(4.dp))
                    Text("Add")
                }
            }
        },
        text = {
            if (recipients.isEmpty()) {
                Text("No recipients loaded yet.", style = MaterialTheme.typography.bodySmall, color = chrome.textMuted)
            } else {
                LazyColumn(modifier = Modifier.heightIn(max = 280.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    itemsIndexed(recipients, key = { _, r -> r.id }) { _, r ->
                        Surface(shape = RoundedCornerShape(8.dp), border = BorderStroke(1.dp, chrome.border), modifier = Modifier.fillMaxWidth()) {
                            Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.padding(horizontal = 6.dp, vertical = 4.dp)) {
                                Checkbox(
                                    checked = r.included,
                                    onCheckedChange = { checked ->
                                        onUpdate(recipients.map { if (it.id == r.id) it.copy(included = checked) else it })
                                    }
                                )
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(r.fullName, style = MaterialTheme.typography.labelLarge)
                                    Text("${r.company} · ${r.email.ifBlank { "no email" }}", style = MaterialTheme.typography.bodySmall, color = chrome.textMuted, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                }
                                IconButton(onClick = { onUpdate(recipients.filterNot { it.id == r.id }) }) {
                                    Icon(Icons.Rounded.DeleteOutline, "Remove recipient", tint = Color(0xFFDC2626), modifier = Modifier.size(18.dp))
                                }
                            }
                        }
                    }
                }
            }
        },
        confirmButton = { TextButton(onClick = onDismiss) { Text("Done") } }
    )
}

@Composable
fun GreetingLineDialog(
    onDismiss: () -> Unit,
    onInsert: (String) -> Unit
) {
    var salutation by remember { mutableStateOf("Dear") }
    var ending by remember { mutableStateOf(",") }
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Insert Greeting Line") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    listOf("Dear", "Hello", "To").forEach { s ->
                        FilterChip(selected = salutation == s, onClick = { salutation = s }, label = { Text(s) })
                    }
                }
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    listOf("," to "Comma (,)", ":" to "Colon (:)").forEach { (sym, lbl) ->
                        FilterChip(selected = ending == sym, onClick = { ending = sym }, label = { Text(lbl) })
                    }
                }
                Text("Preview: $salutation «FirstName»$ending", style = MaterialTheme.typography.bodySmall, color = WriterBlue)
            }
        },
        confirmButton = {
            Button(onClick = {
                onInsert("$salutation «FirstName»$ending")
                onDismiss()
            }) { Text("Insert") }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Cancel") } }
    )
}

@Composable
fun MatchFieldsDialog(
    mapping: Map<String, String>,
    onDismiss: () -> Unit,
    onSave: (Map<String, String>) -> Unit
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Match Fields") },
        text = {
            LazyColumn(modifier = Modifier.heightIn(max = 260.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                itemsIndexed(WriterMailingsState.standardFields) { _, field ->
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                        Text(field, style = MaterialTheme.typography.bodySmall, fontWeight = FontWeight.SemiBold)
                        Surface(shape = RoundedCornerShape(6.dp), color = WriterBlue.copy(alpha = 0.08f)) {
                            Text("«${mapping[field] ?: field}»", style = MaterialTheme.typography.labelSmall, color = WriterBlue, modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp))
                        }
                    }
                }
            }
        },
        confirmButton = {
            Button(onClick = { onSave(mapping); onDismiss() }) { Text("Confirm") }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Close") } }
    )
}

@Composable
fun FindRecipientDialog(
    recipients: List<MailingRecipient>,
    onDismiss: () -> Unit,
    onFound: (Int) -> Unit
) {
    var query by remember { mutableStateOf("") }
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Find Recipient") },
        text = {
            OutlinedTextField(value = query, onValueChange = { query = it }, label = { Text("Name, company, email, or city") }, singleLine = true, modifier = Modifier.fillMaxWidth())
        },
        confirmButton = {
            Button(onClick = {
                val idx = recipients.indexOfFirst {
                    it.fullName.contains(query, true) || it.company.contains(query, true) ||
                        it.email.contains(query, true) || it.city.contains(query, true)
                }
                onFound(idx)
                onDismiss()
            }) { Text("Find") }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Cancel") } }
    )
}
