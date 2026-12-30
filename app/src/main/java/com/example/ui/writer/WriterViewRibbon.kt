package com.example.ui.writer

import android.content.Context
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
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ListAlt
import androidx.compose.material.icons.automirrored.rounded.MenuBook
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.AutoStories
import androidx.compose.material.icons.rounded.CenterFocusStrong
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.Description
import androidx.compose.material.icons.rounded.FitScreen
import androidx.compose.material.icons.rounded.GridOn
import androidx.compose.material.icons.rounded.HorizontalSplit
import androidx.compose.material.icons.rounded.Info
import androidx.compose.material.icons.rounded.Language
import androidx.compose.material.icons.rounded.MenuBook
import androidx.compose.material.icons.rounded.OpenInNew
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.RestartAlt
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.SwapHoriz
import androidx.compose.material.icons.rounded.Sync
import androidx.compose.material.icons.rounded.Terminal
import androidx.compose.material.icons.rounded.VerticalSplit
import androidx.compose.material.icons.rounded.ViewAgenda
import androidx.compose.material.icons.rounded.ViewStream
import androidx.compose.material.icons.rounded.ViewWeek
import androidx.compose.material.icons.rounded.VolumeUp
import androidx.compose.material.icons.rounded.ZoomIn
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
import androidx.compose.material3.RadioButton
import androidx.compose.material3.Slider
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.VerticalDivider
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableLongStateOf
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
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.OfficeDocument
import com.example.data.WriterBlock
import com.example.ui.theme.LocalOfficeChromeColors
import com.example.ui.theme.SheetGreen
import com.example.ui.theme.WriterBlue
import org.json.JSONArray
import org.json.JSONObject
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import java.util.UUID

// ==================== VIEW TAB MODELS ====================

enum class PageMovementMode(val label: String) {
    VERTICAL("Vertical"),
    SIDE_TO_SIDE("Side to Side")
}

enum class WriterZoomFitMode(val label: String) {
    CUSTOM("Custom"),
    ONE_PAGE("One Page"),
    MULTIPLE_PAGES("Multiple Pages"),
    PAGE_WIDTH("Page Width")
}

enum class ImmersiveTheme(val label: String, val bg: Color, val fg: Color) {
    WHITE("White", Color(0xFFFFFFFF), Color(0xFF111827)),
    SEPIA("Sepia", Color(0xFFFDF6E3), Color(0xFF3F2E1A)),
    MINT("Mint", Color(0xFFECFDF5), Color(0xFF064E3B)),
    NIGHT("Night", Color(0xFF0F172A), Color(0xFFF1F5F9))
}

data class WriterViewState(
    val pageMovement: PageMovementMode = PageMovementMode.VERTICAL,
    val showGridlines: Boolean = false,
    val zoomFitMode: WriterZoomFitMode = WriterZoomFitMode.CUSTOM,
    val splitViewActive: Boolean = false,
    val sideBySideActive: Boolean = false,
    val syncScrolling: Boolean = false,
    val showImmersiveReader: Boolean = false,
    val isRecordingMacro: Boolean = false,
    val isDraftMode: Boolean = false,
    val isWebLayout: Boolean = false,
    val isReadMode: Boolean = false
)

data class WriterViewMacro(
    val id: String = UUID.randomUUID().toString().take(8),
    val name: String,
    val description: String,
    val insertText: String,
    val builtIn: Boolean = false
)

object WriterMacrosStore {
    private const val PREFS = "cam_office_macros"
    private const val KEY = "saved_macros"

    private val builtIns = listOf(
        WriterViewMacro(
            id = "builtin_memo",
            name = "Executive Memo Header",
            description = "Inserts a clean TO / FROM / DATE / SUBJECT header block.",
            insertText = "MEMORANDUM\nTO: Executive Team\nFROM: Management\nDATE: ${SimpleDateFormat("MMM d, yyyy", Locale.US).format(Date())}\nSUBJECT: Quarterly Review",
            builtIn = true
        ),
        WriterViewMacro(
            id = "builtin_sig",
            name = "Approval Signature Block",
            description = "Inserts dual prepared/approved signature lines.",
            insertText = "Prepared By: ___________________   Date: ___________\nApproved By: ___________________   Date: ___________",
            builtIn = true
        ),
        WriterViewMacro(
            id = "builtin_minutes",
            name = "Meeting Minutes Template",
            description = "Adds structured agenda, decisions, and action items.",
            insertText = "Meeting Minutes\n• Attendees:\n• Key Decisions:\n• Action Items & Owners:\n• Next Follow-Up Date:",
            builtIn = true
        ),
        WriterViewMacro(
            id = "builtin_date",
            name = "Insert Today's Date",
            description = "Inserts the formatted current date.",
            insertText = SimpleDateFormat("EEEE, MMMM d, yyyy", Locale.US).format(Date()),
            builtIn = true
        )
    )

    fun loadAll(context: Context): List<WriterViewMacro> {
        val raw = context.getSharedPreferences(PREFS, Context.MODE_PRIVATE).getString(KEY, null)
            ?: return builtIns
        val custom = runCatching {
            val arr = JSONArray(raw)
            (0 until arr.length()).map { i ->
                val o = arr.getJSONObject(i)
                WriterViewMacro(
                    id = o.optString("id"),
                    name = o.optString("name"),
                    description = o.optString("description"),
                    insertText = o.optString("insertText"),
                    builtIn = false
                )
            }
        }.getOrDefault(emptyList())
        return builtIns + custom
    }

    fun saveCustom(context: Context, macros: List<WriterViewMacro>) {
        val arr = JSONArray()
        macros.filterNot { it.builtIn }.forEach { m ->
            arr.put(JSONObject().apply {
                put("id", m.id)
                put("name", m.name)
                put("description", m.description)
                put("insertText", m.insertText)
            })
        }
        context.getSharedPreferences(PREFS, Context.MODE_PRIVATE).edit().putString(KEY, arr.toString()).apply()
    }
}

// ==================== VIEW RIBBON UI (NO NESTED horizontalScroll!) ====================

@Composable
fun WriterViewRibbon(
    viewLayout: WriterViewLayout,
    viewState: WriterViewState,
    showRuler: Boolean,
    showOutline: Boolean,
    docTitle: String,
    onChangeViewLayout: (WriterViewLayout) -> Unit,
    onUpdateViewState: (WriterViewState) -> Unit,
    onToggleRuler: () -> Unit,
    onToggleOutline: () -> Unit,
    onOpenZoomDialog: () -> Unit,
    onZoomPreset: (Long) -> Unit,
    onNewWindow: () -> Unit,
    onOpenMacros: () -> Unit,
    onOpenProperties: () -> Unit,
    onSwitchToHome: () -> Unit,
    onToast: (String) -> Unit
) {
    val chrome = LocalOfficeChromeColors.current
    var showSwitchWindowMenu by remember { mutableStateOf(false) }
    var showMacrosMenu by remember { mutableStateOf(false) }

    val isPrintActive = viewLayout == WriterViewLayout.PRINT_LAYOUT && !viewState.isReadMode && !viewState.isWebLayout && !viewState.isDraftMode
    val isFocusActive = viewLayout == WriterViewLayout.FOCUS_MODE

    Row(
        modifier = Modifier.fillMaxHeight(),
        verticalAlignment = Alignment.CenterVertically
    ) {
        // 1. VIEWS
        ViewGroup("Views") {
            Row(horizontalArrangement = Arrangement.spacedBy(2.dp), verticalAlignment = Alignment.CenterVertically) {
                ViewBigBtn(
                    "Read\nMode",
                    Icons.AutoMirrored.Rounded.MenuBook,
                    if (viewState.isReadMode) WriterBlue else chrome.textMuted,
                    active = viewState.isReadMode,
                    tag = "view_read_mode"
                ) {
                    val next = !viewState.isReadMode
                    onUpdateViewState(viewState.copy(isReadMode = next, isWebLayout = false, isDraftMode = false))
                    onChangeViewLayout(if (next) WriterViewLayout.FOCUS_MODE else WriterViewLayout.PRINT_LAYOUT)
                    onToast(if (next) "Read Mode enabled" else "Print Layout")
                }
                ViewBigBtn(
                    "Print\nLayout",
                    Icons.Rounded.Description,
                    if (isPrintActive) WriterBlue else chrome.textMuted,
                    active = isPrintActive,
                    tag = "view_print_layout"
                ) {
                    onUpdateViewState(viewState.copy(isReadMode = false, isWebLayout = false, isDraftMode = false))
                    onChangeViewLayout(WriterViewLayout.PRINT_LAYOUT)
                }
                ViewBigBtn(
                    "Web\nLayout",
                    Icons.Rounded.Language,
                    if (viewState.isWebLayout) WriterBlue else Color(0xFF0284C7),
                    active = viewState.isWebLayout,
                    tag = "view_web_layout"
                ) {
                    onUpdateViewState(viewState.copy(isWebLayout = true, isReadMode = false, isDraftMode = false))
                    onChangeViewLayout(WriterViewLayout.WEB_LAYOUT)
                }
                Column(verticalArrangement = Arrangement.spacedBy(3.dp)) {
                    ViewMiniRow(
                        "Outline",
                        Icons.AutoMirrored.Rounded.ListAlt,
                        active = showOutline
                    ) { onToggleOutline() }
                    ViewMiniRow(
                        "Draft",
                        Icons.Rounded.ViewStream,
                        active = viewState.isDraftMode
                    ) {
                        val next = !viewState.isDraftMode
                        onUpdateViewState(viewState.copy(isDraftMode = next, isWebLayout = false, isReadMode = false))
                        onChangeViewLayout(WriterViewLayout.PRINT_LAYOUT)
                    }
                }
            }
        }

        // 2. IMMERSIVE
        ViewGroup("Immersive") {
            Row(horizontalArrangement = Arrangement.spacedBy(3.dp), verticalAlignment = Alignment.CenterVertically) {
                ViewBigBtn(
                    "Focus",
                    Icons.Rounded.CenterFocusStrong,
                    if (isFocusActive) WriterBlue else Color(0xFF1F2937),
                    active = isFocusActive,
                    tag = "view_focus"
                ) {
                    val next = if (isFocusActive) WriterViewLayout.PRINT_LAYOUT else WriterViewLayout.FOCUS_MODE
                    onChangeViewLayout(next)
                    onToast(if (next == WriterViewLayout.FOCUS_MODE) "Focus Mode enabled" else "Exited Focus Mode")
                }
                ViewBigBtn(
                    "Immersive\nReader",
                    Icons.Rounded.AutoStories,
                    WriterBlue,
                    active = viewState.showImmersiveReader,
                    tag = "view_immersive_reader"
                ) {
                    onUpdateViewState(viewState.copy(showImmersiveReader = true))
                }
            }
        }

        // 3. PAGE MOVEMENT
        ViewGroup("Page Movement") {
            Row(horizontalArrangement = Arrangement.spacedBy(2.dp), verticalAlignment = Alignment.CenterVertically) {
                ViewBigBtn(
                    "Vertical",
                    Icons.Rounded.ViewAgenda,
                    if (viewState.pageMovement == PageMovementMode.VERTICAL) WriterBlue else chrome.textMuted,
                    active = viewState.pageMovement == PageMovementMode.VERTICAL,
                    tag = "view_move_vertical"
                ) {
                    onUpdateViewState(viewState.copy(pageMovement = PageMovementMode.VERTICAL))
                    onToast("Page movement: Vertical")
                }
                ViewBigBtn(
                    "Side\nto Side",
                    Icons.Rounded.ViewWeek,
                    if (viewState.pageMovement == PageMovementMode.SIDE_TO_SIDE) WriterBlue else Color(0xFF0284C7),
                    active = viewState.pageMovement == PageMovementMode.SIDE_TO_SIDE,
                    tag = "view_move_side"
                ) {
                    onUpdateViewState(viewState.copy(pageMovement = PageMovementMode.SIDE_TO_SIDE))
                    onToast("Page movement: Side to Side")
                }
            }
        }

        // 4. SHOW
        ViewGroup("Show") {
            Column(verticalArrangement = Arrangement.spacedBy(1.dp)) {
                ViewCheckRow("Ruler", showRuler, "view_chk_ruler", onToggleRuler)
                ViewCheckRow("Gridlines", viewState.showGridlines, "view_chk_gridlines") {
                    onUpdateViewState(viewState.copy(showGridlines = !viewState.showGridlines))
                }
                ViewCheckRow("Navigation Pane", showOutline, "view_chk_nav_pane", onToggleOutline)
            }
        }

        // 5. ZOOM
        ViewGroup("Zoom") {
            Row(horizontalArrangement = Arrangement.spacedBy(4.dp), verticalAlignment = Alignment.CenterVertically) {
                ViewBigBtn("Zoom", Icons.Rounded.ZoomIn, chrome.textMuted, tag = "view_zoom_dialog", onClick = onOpenZoomDialog)
                ViewBigBtn("100%", Icons.Rounded.FitScreen, WriterBlue, tag = "view_zoom_100") {
                    onUpdateViewState(viewState.copy(zoomFitMode = WriterZoomFitMode.CUSTOM))
                    onZoomPreset(100L)
                    onToast("Zoom reset to 100%")
                }
                Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                    ViewMiniRow(
                        "One Page",
                        Icons.Rounded.Description,
                        active = viewState.zoomFitMode == WriterZoomFitMode.ONE_PAGE
                    ) {
                        onUpdateViewState(viewState.copy(zoomFitMode = WriterZoomFitMode.ONE_PAGE))
                        onZoomPreset(85L)
                    }
                    ViewMiniRow(
                        "Multiple Pages",
                        Icons.Rounded.MenuBook,
                        active = viewState.zoomFitMode == WriterZoomFitMode.MULTIPLE_PAGES
                    ) {
                        onUpdateViewState(viewState.copy(zoomFitMode = WriterZoomFitMode.MULTIPLE_PAGES, pageMovement = PageMovementMode.SIDE_TO_SIDE))
                        onZoomPreset(70L)
                    }
                    ViewMiniRow(
                        "Page Width",
                        Icons.Rounded.SwapHoriz,
                        active = viewState.zoomFitMode == WriterZoomFitMode.PAGE_WIDTH
                    ) {
                        onUpdateViewState(viewState.copy(zoomFitMode = WriterZoomFitMode.PAGE_WIDTH))
                        onZoomPreset(115L)
                    }
                }
            }
        }

        // 6. WINDOW
        ViewGroup("Window") {
            Row(horizontalArrangement = Arrangement.spacedBy(3.dp), verticalAlignment = Alignment.CenterVertically) {
                ViewBigBtn("New\nWindow", Icons.Rounded.OpenInNew, SheetGreen, tag = "view_new_window", onClick = onNewWindow)
                ViewBigBtn(
                    "Arrange\nAll",
                    Icons.Rounded.GridOn,
                    if (viewState.sideBySideActive) WriterBlue else chrome.textMuted,
                    active = viewState.sideBySideActive,
                    tag = "view_arrange_all"
                ) {
                    val next = !viewState.sideBySideActive
                    onUpdateViewState(viewState.copy(sideBySideActive = next, splitViewActive = next))
                    onToast(if (next) "Arranged document split windows" else "Closed arranged view")
                }
                ViewBigBtn(
                    if (viewState.splitViewActive) "Remove\nSplit" else "Split",
                    Icons.Rounded.HorizontalSplit,
                    if (viewState.splitViewActive) WriterBlue else chrome.textMuted,
                    active = viewState.splitViewActive,
                    tag = "view_split"
                ) {
                    val next = !viewState.splitViewActive
                    onUpdateViewState(viewState.copy(splitViewActive = next))
                    onToast(if (next) "Split View enabled" else "Split View closed")
                }
                Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                    ViewMiniRow(
                        "View Side by Side",
                        Icons.Rounded.VerticalSplit,
                        enabled = true,
                        active = viewState.sideBySideActive
                    ) {
                        val next = !viewState.sideBySideActive
                        onUpdateViewState(viewState.copy(sideBySideActive = next, pageMovement = if (next) PageMovementMode.SIDE_TO_SIDE else PageMovementMode.VERTICAL))
                        onToast(if (next) "Side by Side enabled" else "Side by Side off")
                    }
                    ViewMiniRow(
                        "Synchronous Scrolling",
                        Icons.Rounded.Sync,
                        enabled = viewState.sideBySideActive || viewState.splitViewActive,
                        active = viewState.syncScrolling
                    ) {
                        onUpdateViewState(viewState.copy(syncScrolling = !viewState.syncScrolling))
                    }
                    ViewMiniRow(
                        "Reset Window Position",
                        Icons.Rounded.RestartAlt,
                        enabled = viewState.sideBySideActive || viewState.splitViewActive
                    ) {
                        onUpdateViewState(viewState.copy(sideBySideActive = false, splitViewActive = false, syncScrolling = false, pageMovement = PageMovementMode.VERTICAL))
                        onZoomPreset(100L)
                        onToast("Window layout reset")
                    }
                }
                Box {
                    ViewBigBtn("Switch\nWindows ▾", Icons.Rounded.SwapHoriz, Color(0xFF0284C7), tag = "view_switch_win") {
                        showSwitchWindowMenu = true
                    }
                    DropdownMenu(showSwitchWindowMenu, { showSwitchWindowMenu = false }) {
                        DropdownMenuItem(
                            text = { Text("✓ $docTitle (Active)") },
                            onClick = { showSwitchWindowMenu = false }
                        )
                        DropdownMenuItem(
                            text = { Text(if (viewState.splitViewActive) "Close Split Window" else "Open Split Window") },
                            onClick = {
                                showSwitchWindowMenu = false
                                onUpdateViewState(viewState.copy(splitViewActive = !viewState.splitViewActive))
                            }
                        )
                        DropdownMenuItem(
                            text = { Text("Open New Document Window") },
                            onClick = { showSwitchWindowMenu = false; onNewWindow() }
                        )
                        HorizontalDivider()
                        DropdownMenuItem(
                            text = { Text("Return to Home Library") },
                            onClick = { showSwitchWindowMenu = false; onSwitchToHome() }
                        )
                    }
                }
            }
        }

        // 7. MACROS
        ViewGroup("Macros") {
            Box {
                ViewBigBtn(
                    if (viewState.isRecordingMacro) "Recording…" else "Macros ▾",
                    Icons.Rounded.Terminal,
                    if (viewState.isRecordingMacro) Color(0xFFDC2626) else Color(0xFF7C3AED),
                    active = viewState.isRecordingMacro,
                    tag = "view_macros"
                ) { showMacrosMenu = true }
                DropdownMenu(showMacrosMenu, { showMacrosMenu = false }) {
                    DropdownMenuItem(
                        text = { Text("View & Run Macros…") },
                        onClick = { showMacrosMenu = false; onOpenMacros() }
                    )
                    DropdownMenuItem(
                        text = { Text(if (viewState.isRecordingMacro) "Stop Recording Macro" else "Record Macro…") },
                        onClick = {
                            showMacrosMenu = false
                            if (viewState.isRecordingMacro) {
                                onUpdateViewState(viewState.copy(isRecordingMacro = false))
                                onOpenMacros()
                            } else {
                                onUpdateViewState(viewState.copy(isRecordingMacro = true))
                                onToast("Macro recording active — tap Macros to finish & save")
                            }
                        }
                    )
                }
            }
        }

        // 8. SHAREPOINT
        ViewGroup("SharePoint", showDivider = false) {
            ViewBigBtn("Properties", Icons.Rounded.Info, Color(0xFF0D9488), tag = "view_properties", onClick = onOpenProperties)
        }
    }
}

@Composable
private fun ViewGroup(label: String, showDivider: Boolean = true, content: @Composable () -> Unit) {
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
private fun ViewBigBtn(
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
            .padding(horizontal = 6.dp, vertical = 4.dp)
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
private fun ViewMiniRow(
    label: String,
    icon: ImageVector,
    enabled: Boolean = true,
    active: Boolean = false,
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
        Icon(icon, contentDescription = label, tint = if (active) WriterBlue else MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.size(12.dp))
        Text(label, fontSize = 9.5.sp, color = MaterialTheme.colorScheme.onSurface, maxLines = 1)
    }
}

@Composable
private fun ViewCheckRow(label: String, checked: Boolean, tag: String, onToggle: () -> Unit) {
    Row(
        modifier = Modifier
            .clip(RoundedCornerShape(4.dp))
            .clickable(onClick = onToggle)
            .padding(horizontal = 3.dp, vertical = 0.dp)
            .testTag(tag),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(2.dp)
    ) {
        Box(modifier = Modifier.size(18.dp), contentAlignment = Alignment.Center) {
            Checkbox(checked = checked, onCheckedChange = { onToggle() })
        }
        Spacer(modifier = Modifier.width(3.dp))
        Text(label, fontSize = 9.5.sp, color = MaterialTheme.colorScheme.onSurface, maxLines = 1)
    }
}

// ==================== VIEW DIALOGS & IMMERSIVE READER ====================

@Composable
fun ViewZoomDialog(
    currentZoom: Long,
    currentFit: WriterZoomFitMode,
    onDismiss: () -> Unit,
    onApply: (zoom: Long, fit: WriterZoomFitMode) -> Unit
) {
    var zoom by remember { mutableLongStateOf(currentZoom) }
    var fit by remember { mutableStateOf(currentFit) }
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Zoom") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text("Zoom to:", style = MaterialTheme.typography.labelSmall, fontWeight = FontWeight.Bold)
                listOf(200L, 150L, 125L, 100L, 75L, 50L).forEach { pct ->
                    Row(
                        modifier = Modifier.fillMaxWidth().clickable { zoom = pct; fit = WriterZoomFitMode.CUSTOM }.padding(vertical = 2.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        RadioButton(selected = zoom == pct && fit == WriterZoomFitMode.CUSTOM, onClick = { zoom = pct; fit = WriterZoomFitMode.CUSTOM })
                        Text("$pct%", style = MaterialTheme.typography.bodySmall)
                    }
                }
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    listOf(
                        WriterZoomFitMode.PAGE_WIDTH to 115L,
                        WriterZoomFitMode.ONE_PAGE to 85L,
                        WriterZoomFitMode.MULTIPLE_PAGES to 70L
                    ).forEach { (mode, pct) ->
                        FilterChip(
                            selected = fit == mode,
                            onClick = { fit = mode; zoom = pct },
                            label = { Text(mode.label, fontSize = 10.sp) }
                        )
                    }
                }
                Text("Custom: $zoom%", style = MaterialTheme.typography.labelMedium)
                Slider(
                    value = zoom.toFloat(),
                    onValueChange = { zoom = it.toLong(); fit = WriterZoomFitMode.CUSTOM },
                    valueRange = 50f..200f
                )
            }
        },
        confirmButton = { Button(onClick = { onApply(zoom, fit); onDismiss() }) { Text("OK") } },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Cancel") } }
    )
}

@Composable
fun ViewMacrosDialog(
    macros: List<WriterViewMacro>,
    onDismiss: () -> Unit,
    onRunMacro: (WriterViewMacro) -> Unit,
    onCreateMacro: (name: String, desc: String, text: String) -> Unit,
    onDeleteMacro: (String) -> Unit
) {
    var showCreate by remember { mutableStateOf(false) }
    var newName by remember { mutableStateOf("") }
    var newDesc by remember { mutableStateOf("") }
    var newText by remember { mutableStateOf("") }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Macros") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                if (showCreate) {
                    OutlinedTextField(newName, { newName = it }, label = { Text("Macro name") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                    OutlinedTextField(newDesc, { newDesc = it }, label = { Text("Description") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                    OutlinedTextField(newText, { newText = it }, label = { Text("Text to insert") }, maxLines = 4, modifier = Modifier.fillMaxWidth())
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        Button(onClick = {
                            if (newName.isNotBlank() && newText.isNotBlank()) {
                                onCreateMacro(newName.trim(), newDesc.trim().ifBlank { "Custom macro" }, newText)
                                newName = ""; newDesc = ""; newText = ""; showCreate = false
                            }
                        }) { Text("Save Macro") }
                        TextButton(onClick = { showCreate = false }) { Text("Cancel") }
                    }
                } else {
                    OutlinedButton(onClick = { showCreate = true }, modifier = Modifier.fillMaxWidth()) {
                        Icon(Icons.Rounded.Add, null, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(4.dp))
                        Text("Create New Macro")
                    }
                    LazyColumn(modifier = Modifier.heightIn(max = 260.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        items(macros, key = { it.id }) { m ->
                            Surface(
                                shape = RoundedCornerShape(8.dp),
                                color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.45f),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Row(
                                    modifier = Modifier.padding(10.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.SpaceBetween
                                ) {
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(m.name, fontWeight = FontWeight.SemiBold, fontSize = 12.sp)
                                        Text(m.description, fontSize = 10.sp, color = MaterialTheme.colorScheme.onSurfaceVariant, maxLines = 2)
                                    }
                                    IconButton(onClick = { onRunMacro(m); onDismiss() }) {
                                        Icon(Icons.Rounded.PlayArrow, contentDescription = "Run ${m.name}", tint = SheetGreen)
                                    }
                                    if (!m.builtIn) {
                                        IconButton(onClick = { onDeleteMacro(m.id) }) {
                                            Icon(Icons.Rounded.DeleteOutline, contentDescription = "Delete ${m.name}", tint = Color(0xFFDC2626))
                                        }
                                    }
                                }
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
fun ViewPropertiesDialog(
    doc: OfficeDocument,
    layout: WriterLayoutConfig,
    wordCount: Int,
    charCount: Int,
    blockCount: Int,
    proofingLanguage: String,
    linkedFileName: String?,
    onDismiss: () -> Unit
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Document Properties") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                PropertyRow("Title", doc.title)
                PropertyRow("Linked File", linkedFileName ?: "CAM-Office Cloud Document")
                PropertyRow("Paper Size", "${layout.paperSize.label} (${layout.paperSize.sizeMm})")
                PropertyRow("Orientation", layout.orientation.label)
                PropertyRow("Pages", "${doc.pageCount}")
                PropertyRow("Paragraphs / Blocks", "$blockCount")
                PropertyRow("Words", "$wordCount")
                PropertyRow("Characters", "$charCount")
                PropertyRow("Proofing Language", proofingLanguage)
                PropertyRow("Zoom", "${doc.zoomPercent}%")
                PropertyRow("Last Updated", SimpleDateFormat("MMM d, yyyy HH:mm", Locale.US).format(Date()))
            }
        },
        confirmButton = { Button(onClick = onDismiss) { Text("Close") } }
    )
}

@Composable
private fun PropertyRow(label: String, value: String) {
    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
        Text(label, fontSize = 11.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
        Text(value, fontSize = 11.sp, fontWeight = FontWeight.SemiBold, maxLines = 1, overflow = TextOverflow.Ellipsis, modifier = Modifier.padding(start = 12.dp))
    }
}

@Composable
fun ImmersiveReaderOverlay(
    docTitle: String,
    blocks: List<WriterBlock>,
    isReadingAloud: Boolean,
    onToggleReadAloud: () -> Unit,
    onClose: () -> Unit
) {
    var theme by remember { mutableStateOf(ImmersiveTheme.SEPIA) }
    var textSize by remember { mutableFloatStateOf(19f) }
    var wideSpacing by remember { mutableStateOf(true) }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(theme.bg)
    ) {
        Column(modifier = Modifier.fillMaxSize()) {
            // Sleek reader top bar
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(theme.fg.copy(alpha = 0.06f))
                    .padding(horizontal = 16.dp, vertical = 10.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Icon(Icons.Rounded.AutoStories, null, tint = theme.fg)
                    Text("Immersive Reader", fontWeight = FontWeight.Bold, color = theme.fg)
                }
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    ImmersiveTheme.entries.forEach { t ->
                        Surface(
                            shape = RoundedCornerShape(50),
                            color = t.bg,
                            border = BorderStroke(if (theme == t) 2.dp else 1.dp, if (theme == t) WriterBlue else theme.fg.copy(alpha = 0.3f)),
                            modifier = Modifier.size(26.dp).clickable { theme = t }
                        ) {}
                    }
                    FilterChip(
                        selected = wideSpacing,
                        onClick = { wideSpacing = !wideSpacing },
                        label = { Text("Spacing", fontSize = 11.sp) }
                    )
                    Button(onClick = onToggleReadAloud) {
                        Icon(Icons.Rounded.VolumeUp, null, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(4.dp))
                        Text(if (isReadingAloud) "Stop" else "Read Aloud", fontSize = 12.sp)
                    }
                    IconButton(onClick = onClose) {
                        Icon(Icons.Rounded.Close, contentDescription = "Exit Immersive Reader", tint = theme.fg)
                    }
                }
            }
            Row(
                modifier = Modifier.fillMaxWidth().padding(horizontal = 24.dp, vertical = 6.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Text("A-", color = theme.fg, fontSize = 12.sp)
                Slider(value = textSize, onValueChange = { textSize = it }, valueRange = 14f..32f, modifier = Modifier.width(180.dp))
                Text("A+", color = theme.fg, fontSize = 18.sp, fontWeight = FontWeight.Bold)
            }
            Column(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState())
                    .padding(horizontal = 56.dp, vertical = 20.dp),
                verticalArrangement = Arrangement.spacedBy(if (wideSpacing) 18.dp else 8.dp)
            ) {
                Text(docTitle, fontSize = (textSize + 8f).sp, fontWeight = FontWeight.Bold, color = theme.fg)
                HorizontalDivider(color = theme.fg.copy(alpha = 0.15f))
                blocks.filter { !RichBlockCodec.isRichMarker(it.text) && it.text.isNotBlank() }.forEach { b ->
                    Text(
                        text = b.text,
                        fontSize = textSize.sp,
                        lineHeight = (textSize * if (wideSpacing) 1.7f else 1.3f).sp,
                        color = theme.fg
                    )
                }
            }
        }
    }
}
