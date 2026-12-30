package com.example.ui.writer

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.FormatAlignLeft
import androidx.compose.material.icons.automirrored.rounded.FormatAlignRight
import androidx.compose.material.icons.automirrored.rounded.FormatIndentDecrease
import androidx.compose.material.icons.automirrored.rounded.FormatIndentIncrease
import androidx.compose.material.icons.automirrored.rounded.WrapText
import androidx.compose.material.icons.rounded.AlignHorizontalCenter
import androidx.compose.material.icons.rounded.ArrowDownward
import androidx.compose.material.icons.rounded.ArrowUpward
import androidx.compose.material.icons.rounded.BorderAll
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.Description
import androidx.compose.material.icons.rounded.FlipToBack
import androidx.compose.material.icons.rounded.FlipToFront
import androidx.compose.material.icons.rounded.FormatLineSpacing
import androidx.compose.material.icons.rounded.FormatListNumbered
import androidx.compose.material.icons.rounded.GroupWork
import androidx.compose.material.icons.rounded.InsertPageBreak
import androidx.compose.material.icons.rounded.KeyboardArrowDown
import androidx.compose.material.icons.rounded.KeyboardArrowUp
import androidx.compose.material.icons.rounded.Layers
import androidx.compose.material.icons.rounded.OpenInFull
import androidx.compose.material.icons.rounded.PictureInPicture
import androidx.compose.material.icons.rounded.RotateRight
import androidx.compose.material.icons.rounded.ScreenRotation
import androidx.compose.material.icons.rounded.ShortText
import androidx.compose.material.icons.rounded.ViewColumn
import androidx.compose.material.icons.rounded.Visibility
import androidx.compose.material.icons.rounded.VisibilityOff
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.VerticalDivider
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.TextAlignMode
import com.example.data.WriterBlock
import com.example.ui.theme.JetBrainsMonoFontFamily
import com.example.ui.theme.LocalOfficeChromeColors
import com.example.ui.theme.WriterBlue
import java.util.Locale

enum class WriterColumnsPreset(val label: String, val count: Int) {
    ONE("One", 1),
    TWO("Two", 2),
    THREE("Three", 3),
    LEFT("Left (Narrow + Wide)", 2),
    RIGHT("Right (Wide + Narrow)", 2)
}

enum class WriterLineNumbersMode(val label: String) {
    NONE("None"),
    CONTINUOUS("Continuous"),
    RESTART_PAGE("Restart Each Page"),
    RESTART_SECTION("Restart Each Section"),
    SUPPRESS_CURRENT("Suppress for Current")
}

enum class WriterHyphenationMode(val label: String) {
    NONE("None"),
    AUTOMATIC("Automatic"),
    MANUAL("Manual")
}

enum class WriterObjectPosition(val label: String) {
    INLINE("In Line with Text"),
    TOP_LEFT("Top Left"),
    TOP_CENTER("Top Center"),
    TOP_RIGHT("Top Right"),
    MIDDLE_CENTER("Middle Center"),
    BOTTOM_LEFT("Bottom Left"),
    BOTTOM_RIGHT("Bottom Right")
}

enum class WriterWrapTextMode(val label: String) {
    INLINE("In Line with Text"),
    SQUARE("Square"),
    TIGHT("Tight"),
    THROUGH("Through"),
    TOP_BOTTOM("Top and Bottom"),
    BEHIND("Behind Text"),
    IN_FRONT("In Front of Text")
}

data class WriterAdvancedLayoutState(
    val columns: WriterColumnsPreset = WriterColumnsPreset.ONE,
    val lineNumbers: WriterLineNumbersMode = WriterLineNumbersMode.NONE,
    val hyphenation: WriterHyphenationMode = WriterHyphenationMode.NONE,
    val indentLeftCm: Float = 0f,
    val indentRightCm: Float = 0f,
    val spaceBeforePt: Int = 0,
    val spaceAfterPt: Int = 8,
    val objectPosition: WriterObjectPosition = WriterObjectPosition.INLINE,
    val wrapText: WriterWrapTextMode = WriterWrapTextMode.INLINE,
    val rotationDeg: Float = 0f,
    val flipHorizontal: Boolean = false,
    val flipVertical: Boolean = false,
    val mirroredMargins: Boolean = false,
    val customMarginCm: Float? = null,
    val hiddenBlockIds: Set<String> = emptySet(),
    val showSelectionPane: Boolean = false,
    val groupedLabel: String? = null
)

/**
 * Full desktop-parity Word Layout ribbon matching screenshot:
 * Page Setup (Margins | Orientation | Size | Columns | Breaks / Line Numbers / Hyphenation) ⤢
 * Paragraph  (Indent Left/Right | Spacing Before/After) ⤢
 * Arrange    (Position | Wrap Text | Bring Forward | Send Backward | Selection Pane | Align / Group / Rotate)
 */
@Composable
fun WriterLayoutRibbonGroups(
    layout: WriterLayoutConfig,
    adv: WriterAdvancedLayoutState,
    selectedBlock: WriterBlock?,
    onUpdateLayout: (WriterLayoutConfig) -> Unit,
    onUpdateAdv: (WriterAdvancedLayoutState) -> Unit,
    onInsertBreak: (String) -> Unit,
    onOpenPageSetupDialog: () -> Unit,
    onOpenParagraphDialog: () -> Unit,
    onBringForward: () -> Unit,
    onSendBackward: () -> Unit,
    onAlignBlock: (TextAlignMode) -> Unit,
    onGroupBlocks: () -> Unit,
    onToast: (String) -> Unit
) {
    val chrome = LocalOfficeChromeColors.current
    var showMargins by remember { mutableStateOf(false) }
    var showOrientation by remember { mutableStateOf(false) }
    var showSize by remember { mutableStateOf(false) }
    var showColumns by remember { mutableStateOf(false) }
    var showBreaks by remember { mutableStateOf(false) }
    var showLineNum by remember { mutableStateOf(false) }
    var showHyphen by remember { mutableStateOf(false) }
    var showPosition by remember { mutableStateOf(false) }
    var showWrap by remember { mutableStateOf(false) }
    var showBring by remember { mutableStateOf(false) }
    var showSend by remember { mutableStateOf(false) }
    var showAlign by remember { mutableStateOf(false) }
    var showGroup by remember { mutableStateOf(false) }
    var showRotate by remember { mutableStateOf(false) }

    // --- 1. PAGE SETUP ---
    LayoutRibbonGroup("Page Setup", onLaunch = onOpenPageSetupDialog) {
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(2.dp)) {
            Box {
                LayoutBigBtn("Margins", Icons.Rounded.BorderAll, WriterBlue, true, "layout_margins") { showMargins = true }
                DropdownMenu(showMargins, { showMargins = false }) {
                    MarginPreset.entries.forEach { m ->
                        DropdownMenuItem(
                            text = { Text("${m.label} (${m.cmLabel})") },
                            onClick = {
                                showMargins = false
                                onUpdateLayout(layout.copy(margin = m))
                                onUpdateAdv(adv.copy(customMarginCm = null, mirroredMargins = false))
                                onToast("Margins: ${m.label}")
                            }
                        )
                    }
                    DropdownMenuItem(
                        text = { Text("Moderate (1.91 cm)") },
                        onClick = {
                            showMargins = false
                            onUpdateLayout(layout.copy(margin = MarginPreset.NORMAL))
                            onUpdateAdv(adv.copy(customMarginCm = 1.91f))
                            onToast("Margins: Moderate")
                        }
                    )
                    DropdownMenuItem(
                        text = { Text("Mirrored (Book fold)") },
                        onClick = {
                            showMargins = false
                            onUpdateAdv(adv.copy(mirroredMargins = !adv.mirroredMargins))
                            onToast(if (!adv.mirroredMargins) "Mirrored margins ON" else "Mirrored margins OFF")
                        }
                    )
                    HorizontalDivider()
                    DropdownMenuItem(text = { Text("Custom Margins…") }, onClick = { showMargins = false; onOpenPageSetupDialog() })
                }
            }

            Box {
                LayoutBigBtn("Orientation", Icons.Rounded.ScreenRotation, Color(0xFF334155), true, "layout_orientation") { showOrientation = true }
                DropdownMenu(showOrientation, { showOrientation = false }) {
                    PageOrientation.entries.forEach { o ->
                        DropdownMenuItem(
                            text = { Text(o.label + if (layout.orientation == o) "  ✓" else "") },
                            onClick = {
                                showOrientation = false
                                onUpdateLayout(layout.copy(orientation = o))
                                onToast("Orientation: ${o.label}")
                            }
                        )
                    }
                }
            }

            Box {
                LayoutBigBtn("Size", Icons.Rounded.Description, WriterBlue, true, "layout_size") { showSize = true }
                DropdownMenu(showSize, { showSize = false }) {
                    PaperSizePreset.entries.forEach { ps ->
                        val defaultBadge = if (ps == PaperSizePreset.A4) " (Default)" else ""
                        val check = if (layout.paperSize == ps) "  ✓" else ""
                        DropdownMenuItem(
                            text = {
                                Column {
                                    Text("${ps.label}$defaultBadge$check", fontWeight = FontWeight.Medium)
                                    Text(ps.sizeMm, style = MaterialTheme.typography.labelSmall, color = chrome.textMuted)
                                }
                            },
                            onClick = {
                                showSize = false
                                onUpdateLayout(layout.copy(paperSize = ps))
                                onToast("Paper size: ${ps.label} (${ps.sizeMm})")
                            }
                        )
                    }
                    HorizontalDivider()
                    DropdownMenuItem(text = { Text("More Paper Sizes…") }, onClick = { showSize = false; onOpenPageSetupDialog() })
                }
            }

            Box {
                LayoutBigBtn("Columns", Icons.Rounded.ViewColumn, WriterBlue, true, "layout_columns") { showColumns = true }
                DropdownMenu(showColumns, { showColumns = false }) {
                    WriterColumnsPreset.entries.forEach { col ->
                        DropdownMenuItem(
                            text = { Text(col.label + if (adv.columns == col) "  ✓" else "") },
                            onClick = {
                                showColumns = false
                                onUpdateAdv(adv.copy(columns = col))
                                onToast("Columns: ${col.label}")
                            }
                        )
                    }
                }
            }

            Spacer(Modifier.width(4.dp))
            Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Box {
                    LayoutMiniRow("Breaks", Icons.Rounded.InsertPageBreak, true, "layout_breaks") { showBreaks = true }
                    DropdownMenu(showBreaks, { showBreaks = false }) {
                        listOf(
                            "Page Break" to "PAGE",
                            "Column Break" to "COLUMN",
                            "Text Wrapping Break" to "WRAP",
                            "Section: Next Page" to "SEC_NEXT",
                            "Section: Continuous" to "SEC_CONT",
                            "Section: Even Page" to "SEC_EVEN",
                            "Section: Odd Page" to "SEC_ODD"
                        ).forEach { (lbl, code) ->
                            DropdownMenuItem(
                                text = { Text(lbl) },
                                onClick = { showBreaks = false; onInsertBreak(code) }
                            )
                        }
                    }
                }
                Box {
                    LayoutMiniRow("Line Numbers", Icons.Rounded.FormatListNumbered, true, "layout_line_numbers") { showLineNum = true }
                    DropdownMenu(showLineNum, { showLineNum = false }) {
                        WriterLineNumbersMode.entries.forEach { mode ->
                            DropdownMenuItem(
                                text = { Text(mode.label + if (adv.lineNumbers == mode) "  ✓" else "") },
                                onClick = {
                                    showLineNum = false
                                    onUpdateAdv(adv.copy(lineNumbers = mode))
                                    onToast("Line numbers: ${mode.label}")
                                }
                            )
                        }
                    }
                }
                Box {
                    LayoutMiniRow("Hyphenation", Icons.Rounded.ShortText, true, "layout_hyphenation") { showHyphen = true }
                    DropdownMenu(showHyphen, { showHyphen = false }) {
                        WriterHyphenationMode.entries.forEach { mode ->
                            DropdownMenuItem(
                                text = { Text(mode.label + if (adv.hyphenation == mode) "  ✓" else "") },
                                onClick = {
                                    showHyphen = false
                                    onUpdateAdv(adv.copy(hyphenation = mode))
                                    onToast("Hyphenation: ${mode.label}")
                                }
                            )
                        }
                    }
                }
            }
        }
    }

    // --- 2. PARAGRAPH (Indent Left/Right + Spacing Before/After) ---
    LayoutRibbonGroup("Paragraph", onLaunch = onOpenParagraphDialog) {
        Row(horizontalArrangement = Arrangement.spacedBy(10.dp), verticalAlignment = Alignment.CenterVertically) {
            Column(verticalArrangement = Arrangement.spacedBy(3.dp)) {
                Text("Indent", style = MaterialTheme.typography.labelSmall.copy(fontSize = 9.sp, fontWeight = FontWeight.SemiBold), color = chrome.textMuted)
                LayoutStepperBox(
                    icon = Icons.AutoMirrored.Rounded.FormatIndentIncrease,
                    label = "Left:",
                    valueText = String.format(Locale.US, "%.1f cm", adv.indentLeftCm).replace(".0 ", " "),
                    onInc = { onUpdateAdv(adv.copy(indentLeftCm = (adv.indentLeftCm + 0.5f).coerceAtMost(6f))) },
                    onDec = { onUpdateAdv(adv.copy(indentLeftCm = (adv.indentLeftCm - 0.5f).coerceAtLeast(0f))) }
                )
                LayoutStepperBox(
                    icon = Icons.AutoMirrored.Rounded.FormatIndentDecrease,
                    label = "Right:",
                    valueText = String.format(Locale.US, "%.1f cm", adv.indentRightCm).replace(".0 ", " "),
                    onInc = { onUpdateAdv(adv.copy(indentRightCm = (adv.indentRightCm + 0.5f).coerceAtMost(6f))) },
                    onDec = { onUpdateAdv(adv.copy(indentRightCm = (adv.indentRightCm - 0.5f).coerceAtLeast(0f))) }
                )
            }
            Column(verticalArrangement = Arrangement.spacedBy(3.dp)) {
                Text("Spacing", style = MaterialTheme.typography.labelSmall.copy(fontSize = 9.sp, fontWeight = FontWeight.SemiBold), color = chrome.textMuted)
                LayoutStepperBox(
                    icon = Icons.Rounded.FormatLineSpacing,
                    label = "Before:",
                    valueText = "${adv.spaceBeforePt} pt",
                    onInc = { onUpdateAdv(adv.copy(spaceBeforePt = (adv.spaceBeforePt + 2).coerceAtMost(48))) },
                    onDec = { onUpdateAdv(adv.copy(spaceBeforePt = (adv.spaceBeforePt - 2).coerceAtLeast(0))) }
                )
                LayoutStepperBox(
                    icon = Icons.Rounded.FormatLineSpacing,
                    label = "After:",
                    valueText = "${adv.spaceAfterPt} pt",
                    onInc = { onUpdateAdv(adv.copy(spaceAfterPt = (adv.spaceAfterPt + 2).coerceAtMost(48))) },
                    onDec = { onUpdateAdv(adv.copy(spaceAfterPt = (adv.spaceAfterPt - 2).coerceAtLeast(0))) }
                )
            }
        }
    }

    // --- 3. ARRANGE ---
    LayoutRibbonGroup("Arrange", showDivider = false) {
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(2.dp)) {
            Box {
                LayoutBigBtn("Position", Icons.Rounded.PictureInPicture, if (selectedBlock != null) Color(0xFF334155) else Color(0xFF94A3B8), true, "layout_position") {
                    showPosition = true
                }
                DropdownMenu(showPosition, { showPosition = false }) {
                    WriterObjectPosition.entries.forEach { p ->
                        DropdownMenuItem(
                            text = { Text(p.label + if (adv.objectPosition == p) "  ✓" else "") },
                            onClick = {
                                showPosition = false
                                onUpdateAdv(adv.copy(objectPosition = p))
                                onToast("Position: ${p.label}")
                            }
                        )
                    }
                }
            }

            Box {
                LayoutBigBtn("Wrap\nText", Icons.AutoMirrored.Rounded.WrapText, if (selectedBlock != null) Color(0xFF334155) else Color(0xFF94A3B8), true, "layout_wrap_text") {
                    showWrap = true
                }
                DropdownMenu(showWrap, { showWrap = false }) {
                    WriterWrapTextMode.entries.forEach { w ->
                        DropdownMenuItem(
                            text = { Text(w.label + if (adv.wrapText == w) "  ✓" else "") },
                            onClick = {
                                showWrap = false
                                onUpdateAdv(adv.copy(wrapText = w))
                                onToast("Wrap Text: ${w.label}")
                            }
                        )
                    }
                }
            }

            Box {
                LayoutBigBtn("Bring\nForward", Icons.Rounded.FlipToFront, Color(0xFF475569), true, "layout_bring_forward") {
                    showBring = true
                }
                DropdownMenu(showBring, { showBring = false }) {
                    DropdownMenuItem(text = { Text("Bring Forward") }, onClick = { showBring = false; onBringForward() })
                    DropdownMenuItem(text = { Text("Bring to Front") }, onClick = { showBring = false; onBringForward(); onToast("Moved forward") })
                }
            }

            Box {
                LayoutBigBtn("Send\nBackward", Icons.Rounded.FlipToBack, Color(0xFF475569), true, "layout_send_backward") {
                    showSend = true
                }
                DropdownMenu(showSend, { showSend = false }) {
                    DropdownMenuItem(text = { Text("Send Backward") }, onClick = { showSend = false; onSendBackward() })
                    DropdownMenuItem(text = { Text("Send to Back") }, onClick = { showSend = false; onSendBackward(); onToast("Moved backward") })
                }
            }

            // Selection Pane (highlighted amber like screenshot when open)
            Surface(
                shape = RoundedCornerShape(7.dp),
                color = if (adv.showSelectionPane) Color(0xFFFEF3C7) else Color.Transparent,
                border = if (adv.showSelectionPane) BorderStroke(1.dp, Color(0xFFD97706)) else null,
                modifier = Modifier
                    .minimumInteractiveComponentSize()
                    .clickable { onUpdateAdv(adv.copy(showSelectionPane = !adv.showSelectionPane)) }
                    .testTag("layout_selection_pane")
            ) {
                Column(
                    modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.Center
                ) {
                    Icon(Icons.Rounded.Layers, contentDescription = "Selection Pane", tint = if (adv.showSelectionPane) Color(0xFFB45309) else Color(0xFFD97706), modifier = Modifier.size(21.dp))
                    Text("Selection\nPane", style = MaterialTheme.typography.labelSmall.copy(fontSize = 8.5.sp, lineHeight = 9.5.sp), textAlign = TextAlign.Center, maxLines = 2)
                }
            }

            Spacer(Modifier.width(4.dp))
            Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Box {
                    LayoutMiniRow("Align", Icons.AutoMirrored.Rounded.FormatAlignLeft, true, "layout_align") { showAlign = true }
                    DropdownMenu(showAlign, { showAlign = false }) {
                        DropdownMenuItem(text = { Text("Align Left") }, leadingIcon = { Icon(Icons.AutoMirrored.Rounded.FormatAlignLeft, null) }, onClick = { showAlign = false; onAlignBlock(TextAlignMode.LEFT) })
                        DropdownMenuItem(text = { Text("Align Center") }, leadingIcon = { Icon(Icons.Rounded.AlignHorizontalCenter, null) }, onClick = { showAlign = false; onAlignBlock(TextAlignMode.CENTER) })
                        DropdownMenuItem(text = { Text("Align Right") }, leadingIcon = { Icon(Icons.AutoMirrored.Rounded.FormatAlignRight, null) }, onClick = { showAlign = false; onAlignBlock(TextAlignMode.RIGHT) })
                        DropdownMenuItem(text = { Text("Justify") }, onClick = { showAlign = false; onAlignBlock(TextAlignMode.JUSTIFY) })
                    }
                }
                Box {
                    LayoutMiniRow("Group", Icons.Rounded.GroupWork, true, "layout_group") { showGroup = true }
                    DropdownMenu(showGroup, { showGroup = false }) {
                        DropdownMenuItem(text = { Text("Group Selection") }, onClick = { showGroup = false; onGroupBlocks() })
                        DropdownMenuItem(text = { Text("Ungroup") }, onClick = { showGroup = false; onUpdateAdv(adv.copy(groupedLabel = null)); onToast("Selection ungrouped") })
                    }
                }
                Box {
                    LayoutMiniRow("Rotate", Icons.Rounded.RotateRight, true, "layout_rotate") { showRotate = true }
                    DropdownMenu(showRotate, { showRotate = false }) {
                        DropdownMenuItem(text = { Text("Rotate Right 90°") }, onClick = { showRotate = false; onUpdateAdv(adv.copy(rotationDeg = (adv.rotationDeg + 90f) % 360f)) })
                        DropdownMenuItem(text = { Text("Rotate Left 90°") }, onClick = { showRotate = false; onUpdateAdv(adv.copy(rotationDeg = (adv.rotationDeg + 270f) % 360f)) })
                        DropdownMenuItem(text = { Text("Flip Vertical") }, onClick = { showRotate = false; onUpdateAdv(adv.copy(flipVertical = !adv.flipVertical)) })
                        DropdownMenuItem(text = { Text("Flip Horizontal") }, onClick = { showRotate = false; onUpdateAdv(adv.copy(flipHorizontal = !adv.flipHorizontal)) })
                        HorizontalDivider()
                        DropdownMenuItem(text = { Text("Reset Rotation") }, onClick = { showRotate = false; onUpdateAdv(adv.copy(rotationDeg = 0f, flipHorizontal = false, flipVertical = false)) })
                    }
                }
            }
        }
    }
}

/**
 * Interactive right-side Selection Pane listing every block & inserted object on the A4 sheet.
 */
@Composable
fun WriterSelectionPane(
    blocks: List<WriterBlock>,
    selectedBlockId: String?,
    hiddenIds: Set<String>,
    onSelect: (String) -> Unit,
    onToggleHidden: (String) -> Unit,
    onMoveUp: (WriterBlock) -> Unit,
    onMoveDown: (WriterBlock) -> Unit,
    onDelete: (String) -> Unit,
    onShowAll: () -> Unit,
    onHideAll: () -> Unit,
    onClose: () -> Unit,
    modifier: Modifier = Modifier
) {
    val chrome = LocalOfficeChromeColors.current
    Surface(
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(1.dp, chrome.border),
        modifier = modifier.fillMaxHeight()
    ) {
        Column(modifier = Modifier.padding(10.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                Text("Selection", style = MaterialTheme.typography.titleSmall)
                IconButton(onClick = onClose) { Icon(Icons.Rounded.Close, contentDescription = "Close Selection Pane") }
            }
            Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                TextButton(onClick = onShowAll) { Text("Show All", fontSize = 11.sp) }
                TextButton(onClick = onHideAll) { Text("Hide All", fontSize = 11.sp) }
            }
            HorizontalDivider(color = chrome.border)
            LazyColumn(verticalArrangement = Arrangement.spacedBy(5.dp), modifier = Modifier.weight(1f)) {
                itemsIndexed(blocks, key = { _, b -> b.id }) { idx, b ->
                    val isSel = b.id == selectedBlockId
                    val isHidden = b.id in hiddenIds
                    val summary = RichBlockCodec.extractPlainSummary(b.text).ifBlank { "(Blank ${b.type.label})" }
                    Surface(
                        shape = RoundedCornerShape(7.dp),
                        color = if (isSel) WriterBlue.copy(alpha = 0.1f) else chrome.ribbon,
                        border = BorderStroke(1.dp, if (isSel) WriterBlue else chrome.border),
                        modifier = Modifier.fillMaxWidth().clickable { onSelect(b.id) }
                    ) {
                        Row(
                            modifier = Modifier.padding(start = 8.dp, end = 2.dp, top = 4.dp, bottom = 4.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = "${idx + 1}. ${if (RichBlockCodec.isRichMarker(b.text)) "Object" else b.type.label}",
                                    style = MaterialTheme.typography.labelSmall,
                                    fontWeight = FontWeight.Bold,
                                    color = if (isSel) WriterBlue else MaterialTheme.colorScheme.onSurface
                                )
                                Text(summary, style = MaterialTheme.typography.bodySmall, maxLines = 1, overflow = TextOverflow.Ellipsis, color = chrome.textMuted)
                            }
                            IconButton(onClick = { onMoveUp(b) }) { Icon(Icons.Rounded.ArrowUpward, "Move up", modifier = Modifier.size(14.dp)) }
                            IconButton(onClick = { onMoveDown(b) }) { Icon(Icons.Rounded.ArrowDownward, "Move down", modifier = Modifier.size(14.dp)) }
                            IconButton(onClick = { onToggleHidden(b.id) }) {
                                Icon(if (isHidden) Icons.Rounded.VisibilityOff else Icons.Rounded.Visibility, "Toggle visibility", modifier = Modifier.size(15.dp))
                            }
                            IconButton(onClick = { onDelete(b.id) }) {
                                Icon(Icons.Rounded.DeleteOutline, "Delete", tint = Color(0xFFDC2626), modifier = Modifier.size(15.dp))
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun PageSetupDialog(
    layout: WriterLayoutConfig,
    adv: WriterAdvancedLayoutState,
    onDismiss: () -> Unit,
    onApply: (WriterLayoutConfig, WriterAdvancedLayoutState) -> Unit
) {
    var paper by remember { mutableStateOf(layout.paperSize) }
    var orient by remember { mutableStateOf(layout.orientation) }
    var margin by remember { mutableStateOf(layout.margin) }
    var cols by remember { mutableStateOf(adv.columns) }
    var mirrored by remember { mutableStateOf(adv.mirroredMargins) }
    var lineNum by remember { mutableStateOf(adv.lineNumbers) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Page Setup") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text("Paper Size", style = MaterialTheme.typography.labelMedium)
                Row(modifier = Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    PaperSizePreset.entries.forEach { ps ->
                        FilterChip(selected = paper == ps, onClick = { paper = ps }, label = { Text("${ps.label} (${ps.sizeMm.substringBefore(" ")})") })
                    }
                }
                Text("Orientation", style = MaterialTheme.typography.labelMedium)
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    PageOrientation.entries.forEach { o ->
                        FilterChip(selected = orient == o, onClick = { orient = o }, label = { Text(o.label) })
                    }
                }
                Text("Margins", style = MaterialTheme.typography.labelMedium)
                Row(modifier = Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    MarginPreset.entries.forEach { m ->
                        FilterChip(selected = margin == m, onClick = { margin = m }, label = { Text("${m.label} (${m.cmLabel})") })
                    }
                }
                Text("Columns", style = MaterialTheme.typography.labelMedium)
                Row(modifier = Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    WriterColumnsPreset.entries.forEach { c ->
                        FilterChip(selected = cols == c, onClick = { cols = c }, label = { Text(c.label) })
                    }
                }
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                    Text("Mirrored margins", style = MaterialTheme.typography.bodySmall)
                    Switch(checked = mirrored, onCheckedChange = { mirrored = it })
                }
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                    Text("Continuous line numbers", style = MaterialTheme.typography.bodySmall)
                    Switch(
                        checked = lineNum != WriterLineNumbersMode.NONE,
                        onCheckedChange = { lineNum = if (it) WriterLineNumbersMode.CONTINUOUS else WriterLineNumbersMode.NONE }
                    )
                }
            }
        },
        confirmButton = {
            Button(onClick = {
                onApply(
                    layout.copy(paperSize = paper, orientation = orient, margin = margin),
                    adv.copy(columns = cols, mirroredMargins = mirrored, lineNumbers = lineNum)
                )
                onDismiss()
            }) { Text("Apply") }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Cancel") } }
    )
}

@Composable
fun ParagraphSetupDialog(
    adv: WriterAdvancedLayoutState,
    onDismiss: () -> Unit,
    onApply: (WriterAdvancedLayoutState) -> Unit
) {
    var left by remember { mutableFloatStateOf(adv.indentLeftCm) }
    var right by remember { mutableFloatStateOf(adv.indentRightCm) }
    var before by remember { mutableIntStateOf(adv.spaceBeforePt) }
    var after by remember { mutableIntStateOf(adv.spaceAfterPt) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Paragraph Indents & Spacing") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text("Indentation (cm)", style = MaterialTheme.typography.labelMedium)
                Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                    LayoutStepperBox(Icons.AutoMirrored.Rounded.FormatIndentIncrease, "Left:", String.format(Locale.US, "%.1f cm", left), { left = (left + 0.5f).coerceAtMost(6f) }, { left = (left - 0.5f).coerceAtLeast(0f) })
                    LayoutStepperBox(Icons.AutoMirrored.Rounded.FormatIndentDecrease, "Right:", String.format(Locale.US, "%.1f cm", right), { right = (right + 0.5f).coerceAtMost(6f) }, { right = (right - 0.5f).coerceAtLeast(0f) })
                }
                Text("Spacing (pt)", style = MaterialTheme.typography.labelMedium)
                Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                    LayoutStepperBox(Icons.Rounded.FormatLineSpacing, "Before:", "$before pt", { before = (before + 2).coerceAtMost(48) }, { before = (before - 2).coerceAtLeast(0) })
                    LayoutStepperBox(Icons.Rounded.FormatLineSpacing, "After:", "$after pt", { after = (after + 2).coerceAtMost(48) }, { after = (after - 2).coerceAtLeast(0) })
                }
            }
        },
        confirmButton = {
            Button(onClick = {
                onApply(adv.copy(indentLeftCm = left, indentRightCm = right, spaceBeforePt = before, spaceAfterPt = after))
                onDismiss()
            }) { Text("Apply") }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Cancel") } }
    )
}

@Composable
private fun LayoutRibbonGroup(
    label: String,
    showDivider: Boolean = true,
    onLaunch: (() -> Unit)? = null,
    content: @Composable () -> Unit
) {
    val chrome = LocalOfficeChromeColors.current
    Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.fillMaxHeight()) {
        Column(
            modifier = Modifier.fillMaxHeight().padding(horizontal = 6.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.SpaceBetween
        ) {
            Box(modifier = Modifier.weight(1f), contentAlignment = Alignment.Center) { content() }
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(4.dp),
                modifier = if (onLaunch != null) Modifier.clickable(onClick = onLaunch).padding(horizontal = 4.dp) else Modifier
            ) {
                Text(label, style = MaterialTheme.typography.labelSmall.copy(fontSize = 9.sp), color = chrome.textMuted, maxLines = 1)
                if (onLaunch != null) {
                    Icon(Icons.Rounded.OpenInFull, contentDescription = "Open $label settings", tint = chrome.textMuted, modifier = Modifier.size(10.dp))
                }
            }
        }
        if (showDivider) VerticalDivider(modifier = Modifier.fillMaxHeight(0.84f), color = chrome.border)
    }
}

@Composable
private fun LayoutBigBtn(label: String, icon: ImageVector, tint: Color, hasArrow: Boolean, testTag: String, onClick: () -> Unit) {
    Column(
        modifier = Modifier
            .minimumInteractiveComponentSize()
            .clip(RoundedCornerShape(7.dp))
            .clickable(onClick = onClick)
            .padding(horizontal = 6.dp, vertical = 2.dp)
            .testTag(testTag),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center
    ) {
        Icon(icon, contentDescription = label.replace("\n", " "), tint = tint, modifier = Modifier.size(21.dp))
        Spacer(Modifier.height(1.dp))
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text(label, style = MaterialTheme.typography.labelSmall.copy(fontSize = 8.5.sp, lineHeight = 9.5.sp), color = MaterialTheme.colorScheme.onSurface, textAlign = TextAlign.Center, maxLines = 2)
            if (hasArrow) Icon(Icons.Rounded.KeyboardArrowDown, null, modifier = Modifier.size(10.dp), tint = MaterialTheme.colorScheme.onSurfaceVariant)
        }
    }
}

@Composable
private fun LayoutMiniRow(label: String, icon: ImageVector, hasArrow: Boolean, testTag: String, onClick: () -> Unit) {
    Row(
        modifier = Modifier
            .clip(RoundedCornerShape(4.dp))
            .clickable(onClick = onClick)
            .padding(horizontal = 5.dp, vertical = 1.5.dp)
            .testTag(testTag),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(4.dp)
    ) {
        Icon(icon, contentDescription = label, tint = WriterBlue, modifier = Modifier.size(13.dp))
        Text(label, style = MaterialTheme.typography.labelSmall.copy(fontSize = 9.5.sp, fontWeight = FontWeight.Medium), color = MaterialTheme.colorScheme.onSurface, maxLines = 1)
        if (hasArrow) Icon(Icons.Rounded.KeyboardArrowDown, null, modifier = Modifier.size(11.dp), tint = MaterialTheme.colorScheme.onSurfaceVariant)
    }
}

@Composable
private fun LayoutStepperBox(
    icon: ImageVector,
    label: String,
    valueText: String,
    onInc: () -> Unit,
    onDec: () -> Unit
) {
    val chrome = LocalOfficeChromeColors.current
    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(3.dp)
    ) {
        Icon(icon, contentDescription = null, tint = WriterBlue, modifier = Modifier.size(13.dp))
        Text(label, style = MaterialTheme.typography.labelSmall.copy(fontSize = 9.sp), modifier = Modifier.width(34.dp), maxLines = 1)
        Surface(
            shape = RoundedCornerShape(4.dp),
            color = MaterialTheme.colorScheme.surface,
            border = BorderStroke(1.dp, chrome.border)
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(
                    valueText,
                    style = MaterialTheme.typography.labelSmall.copy(fontFamily = JetBrainsMonoFontFamily, fontSize = 9.5.sp),
                    modifier = Modifier.width(46.dp).padding(start = 5.dp),
                    maxLines = 1
                )
                Column {
                    Box(
                        modifier = Modifier
                            .size(width = 16.dp, height = 11.dp)
                            .clickable(onClick = onInc),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(Icons.Rounded.KeyboardArrowUp, contentDescription = "Increase $label", modifier = Modifier.size(11.dp))
                    }
                    Box(
                        modifier = Modifier
                            .size(width = 16.dp, height = 11.dp)
                            .clickable(onClick = onDec),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(Icons.Rounded.KeyboardArrowDown, contentDescription = "Decrease $label", modifier = Modifier.size(11.dp))
                    }
                }
            }
        }
    }
}
