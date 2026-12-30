package com.example.ui.writer

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.Comment
import androidx.compose.material.icons.automirrored.rounded.FormatAlignLeft
import androidx.compose.material.icons.automirrored.rounded.FormatAlignRight
import androidx.compose.material.icons.automirrored.rounded.FormatIndentDecrease
import androidx.compose.material.icons.automirrored.rounded.FormatIndentIncrease
import androidx.compose.material.icons.automirrored.rounded.FormatListBulleted
import androidx.compose.material.icons.automirrored.rounded.Redo
import androidx.compose.material.icons.automirrored.rounded.Undo
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.ContentCopy
import androidx.compose.material.icons.rounded.ContentCut
import androidx.compose.material.icons.rounded.ContentPaste
import androidx.compose.material.icons.rounded.FitScreen
import androidx.compose.material.icons.rounded.FormatAlignCenter
import androidx.compose.material.icons.rounded.FormatAlignJustify
import androidx.compose.material.icons.rounded.FormatBold
import androidx.compose.material.icons.rounded.FormatColorText
import androidx.compose.material.icons.rounded.FormatItalic
import androidx.compose.material.icons.rounded.FormatListNumbered
import androidx.compose.material.icons.rounded.FormatStrikethrough
import androidx.compose.material.icons.rounded.FormatUnderlined
import androidx.compose.material.icons.rounded.Highlight
import androidx.compose.material.icons.rounded.InsertPageBreak
import androidx.compose.material.icons.rounded.Remove
import androidx.compose.material.icons.rounded.SelectAll
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.VerticalDivider
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.BlockType
import com.example.data.TextAlignMode
import com.example.data.WriterBlock
import com.example.ui.theme.JetBrainsMonoFontFamily
import com.example.ui.theme.LocalOfficeChromeColors
import com.example.ui.theme.WriterBlue
import kotlin.math.roundToInt

/**
 * Translucent HUD pill shown while pinching to zoom on the Writer canvas.
 */
@Composable
fun WriterZoomHudBadge(
    visible: Boolean,
    zoomPercent: Float,
    onReset100: () -> Unit,
    modifier: Modifier = Modifier
) {
    AnimatedVisibility(
        visible = visible,
        enter = fadeIn(),
        exit = fadeOut(),
        modifier = modifier
    ) {
        Surface(
            shape = RoundedCornerShape(20.dp),
            color = Color(0xD90F172A),
            shadowElevation = 6.dp
        ) {
            Row(
                modifier = Modifier
                    .clickable { onReset100() }
                    .padding(horizontal = 16.dp, vertical = 8.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Icon(
                    imageVector = Icons.Rounded.FitScreen,
                    contentDescription = null,
                    tint = Color.White,
                    modifier = Modifier.size(16.dp)
                )
                Text(
                    text = "${zoomPercent.roundToInt()}%",
                    style = MaterialTheme.typography.titleSmall.copy(
                        fontFamily = JetBrainsMonoFontFamily,
                        fontWeight = FontWeight.Bold,
                        color = Color.White
                    )
                )
                if (zoomPercent.roundToInt() != 100) {
                    Text(
                        text = "• Tap for 100%",
                        style = MaterialTheme.typography.labelSmall,
                        color = Color(0xFF93C5FD)
                    )
                }
            }
        }
    }
}

/**
 * MS Word Desktop / Huawei WPS Office style mini floating toolbar shown when text is selected.
 */
@Composable
fun WriterSelectionMiniToolbar(
    visible: Boolean,
    block: WriterBlock?,
    accent: Color = WriterBlue,
    onApplyBlock: (WriterBlock) -> Unit,
    onCopy: () -> Unit,
    onCut: () -> Unit,
    onPaste: () -> Unit,
    onComment: () -> Unit,
    modifier: Modifier = Modifier
) {
    val chrome = LocalOfficeChromeColors.current
    AnimatedVisibility(
        visible = visible && block != null,
        enter = fadeIn() + slideInVertically { -it / 2 },
        exit = fadeOut() + slideOutVertically { -it / 2 },
        modifier = modifier
    ) {
        if (block != null) {
            Surface(
                shape = RoundedCornerShape(12.dp),
                color = MaterialTheme.colorScheme.surface,
                border = BorderStroke(1.dp, chrome.border),
                shadowElevation = 8.dp,
                modifier = Modifier.testTag("writer_selection_mini_bar")
            ) {
                Row(
                    modifier = Modifier
                        .horizontalScroll(rememberScrollState())
                        .padding(horizontal = 6.dp, vertical = 2.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(2.dp)
                ) {
                    MiniBarIcon(Icons.Rounded.FormatBold, "Bold", block.bold, accent) {
                        onApplyBlock(block.copy(bold = !block.bold))
                    }
                    MiniBarIcon(Icons.Rounded.FormatItalic, "Italic", block.italic, accent) {
                        onApplyBlock(block.copy(italic = !block.italic))
                    }
                    MiniBarIcon(Icons.Rounded.FormatUnderlined, "Underline", block.underline, accent) {
                        onApplyBlock(block.copy(underline = !block.underline))
                    }
                    MiniBarIcon(
                        Icons.Rounded.Highlight,
                        "Highlight Yellow",
                        block.highlightHex.equals("#FEF08A", true),
                        Color(0xFFCA8A04)
                    ) {
                        val nextHl = if (block.highlightHex.equals("#FEF08A", true)) "" else "#FEF08A"
                        onApplyBlock(block.copy(highlightHex = nextHl))
                    }
                    VerticalDivider(modifier = Modifier.height(20.dp).padding(horizontal = 2.dp), color = chrome.border)
                    // Quick Word text colors
                    listOf("#0F172A", "#1E40AF", "#DC2626", "#059669").forEach { hex ->
                        val active = block.textColorHex.equals(hex, true)
                        Box(
                            modifier = Modifier
                                .minimumInteractiveComponentSize()
                                .clip(CircleShape)
                                .clickable { onApplyBlock(block.copy(textColorHex = hex)) }
                                .padding(6.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(if (active) 16.dp else 13.dp)
                                    .clip(CircleShape)
                                    .background(parseMiniHex(hex))
                                    .padding(2.dp)
                            )
                        }
                    }
                    VerticalDivider(modifier = Modifier.height(20.dp).padding(horizontal = 2.dp), color = chrome.border)
                    MiniBarIcon(Icons.Rounded.ContentCopy, "Copy", false, accent, onClick = onCopy)
                    MiniBarIcon(Icons.Rounded.ContentCut, "Cut", false, accent, onClick = onCut)
                    MiniBarIcon(Icons.Rounded.ContentPaste, "Paste", false, accent, onClick = onPaste)
                    VerticalDivider(modifier = Modifier.height(20.dp).padding(horizontal = 2.dp), color = chrome.border)
                    MiniBarIcon(Icons.AutoMirrored.Rounded.Comment, "Comment", false, accent, onClick = onComment)
                }
            }
        }
    }
}

/**
 * Huawei WPS Office / MS Word tablet quick-edit bar docked right above the status bar.
 * Keeps essential editing & formatting controls one tap away even when the ribbon is collapsed
 * or the tablet keyboard is open.
 */
@Composable
fun WriterWpsQuickEditStrip(
    block: WriterBlock?,
    zoomPercent: Float,
    canEdit: Boolean,
    accent: Color = WriterBlue,
    onUndo: () -> Unit,
    onRedo: () -> Unit,
    onApplyBlock: (WriterBlock) -> Unit,
    onSelectAll: () -> Unit,
    onDecreaseIndent: () -> Unit,
    onIncreaseIndent: () -> Unit,
    onInsertPageBreak: () -> Unit,
    onResetZoom100: () -> Unit,
    modifier: Modifier = Modifier
) {
    val chrome = LocalOfficeChromeColors.current
    Surface(
        color = MaterialTheme.colorScheme.surface,
        modifier = modifier.fillMaxWidth().testTag("writer_wps_quick_edit_strip")
    ) {
        ColumnLike {
            HorizontalDivider(color = chrome.border)
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(40.dp)
                    .horizontalScroll(rememberScrollState())
                    .padding(horizontal = 6.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(2.dp)
            ) {
                MiniBarIcon(Icons.AutoMirrored.Rounded.Undo, "Undo", false, accent, enabled = canEdit, onClick = onUndo)
                MiniBarIcon(Icons.AutoMirrored.Rounded.Redo, "Redo", false, accent, enabled = canEdit, onClick = onRedo)
                MiniBarIcon(Icons.Rounded.SelectAll, "Select All", false, accent, enabled = canEdit, onClick = onSelectAll)

                VerticalDivider(modifier = Modifier.height(22.dp).padding(horizontal = 3.dp), color = chrome.border)

                val b = block
                MiniBarIcon(Icons.Rounded.FormatBold, "Bold", b?.bold == true, accent, enabled = canEdit && b != null) {
                    if (b != null) onApplyBlock(b.copy(bold = !b.bold))
                }
                MiniBarIcon(Icons.Rounded.FormatItalic, "Italic", b?.italic == true, accent, enabled = canEdit && b != null) {
                    if (b != null) onApplyBlock(b.copy(italic = !b.italic))
                }
                MiniBarIcon(Icons.Rounded.FormatUnderlined, "Underline", b?.underline == true, accent, enabled = canEdit && b != null) {
                    if (b != null) onApplyBlock(b.copy(underline = !b.underline))
                }
                MiniBarIcon(Icons.Rounded.FormatStrikethrough, "Strikethrough", b?.strikethrough == true, accent, enabled = canEdit && b != null) {
                    if (b != null) onApplyBlock(b.copy(strikethrough = !b.strikethrough))
                }

                VerticalDivider(modifier = Modifier.height(22.dp).padding(horizontal = 3.dp), color = chrome.border)

                // Font Size Stepper (A- | 11 | A+)
                MiniBarIcon(Icons.Rounded.Remove, "Decrease font size", false, accent, enabled = canEdit && b != null) {
                    if (b != null) onApplyBlock(b.copy(fontSize = (b.fontSize - 1L).coerceAtLeast(8L)))
                }
                Text(
                    text = "${b?.fontSize ?: 11}",
                    style = MaterialTheme.typography.labelMedium.copy(
                        fontFamily = JetBrainsMonoFontFamily,
                        fontWeight = FontWeight.SemiBold,
                        fontSize = 11.sp
                    ),
                    color = MaterialTheme.colorScheme.onSurface,
                    modifier = Modifier.padding(horizontal = 2.dp)
                )
                MiniBarIcon(Icons.Rounded.Add, "Increase font size", false, accent, enabled = canEdit && b != null) {
                    if (b != null) onApplyBlock(b.copy(fontSize = (b.fontSize + 1L).coerceAtMost(72L)))
                }

                VerticalDivider(modifier = Modifier.height(22.dp).padding(horizontal = 3.dp), color = chrome.border)

                // Text Color Quick Cycle + Highlight Toggle
                val textColorCycle = listOf("#0F172A", "#1E40AF", "#DC2626", "#059669", "#7C3AED")
                MiniBarIcon(
                    Icons.Rounded.FormatColorText,
                    "Text color",
                    false,
                    parseMiniHex(b?.textColorHex ?: "#0F172A"),
                    enabled = canEdit && b != null
                ) {
                    if (b != null) {
                        val idx = textColorCycle.indexOfFirst { it.equals(b.textColorHex, true) }
                        val nextHex = textColorCycle[(idx + 1) % textColorCycle.size]
                        onApplyBlock(b.copy(textColorHex = nextHex))
                    }
                }
                MiniBarIcon(
                    Icons.Rounded.Highlight,
                    "Highlight",
                    !b?.highlightHex.isNullOrBlank(),
                    Color(0xFFCA8A04),
                    enabled = canEdit && b != null
                ) {
                    if (b != null) {
                        val nextHl = if (b.highlightHex.isNotBlank()) "" else "#FEF08A"
                        onApplyBlock(b.copy(highlightHex = nextHl))
                    }
                }

                VerticalDivider(modifier = Modifier.height(22.dp).padding(horizontal = 3.dp), color = chrome.border)

                // Alignment Group
                MiniBarIcon(Icons.AutoMirrored.Rounded.FormatAlignLeft, "Align Left", b?.alignMode == TextAlignMode.LEFT, accent, enabled = canEdit && b != null) {
                    if (b != null) onApplyBlock(b.copy(align = TextAlignMode.LEFT.name))
                }
                MiniBarIcon(Icons.Rounded.FormatAlignCenter, "Align Center", b?.alignMode == TextAlignMode.CENTER, accent, enabled = canEdit && b != null) {
                    if (b != null) onApplyBlock(b.copy(align = TextAlignMode.CENTER.name))
                }
                MiniBarIcon(Icons.AutoMirrored.Rounded.FormatAlignRight, "Align Right", b?.alignMode == TextAlignMode.RIGHT, accent, enabled = canEdit && b != null) {
                    if (b != null) onApplyBlock(b.copy(align = TextAlignMode.RIGHT.name))
                }
                MiniBarIcon(Icons.Rounded.FormatAlignJustify, "Justify", b?.alignMode == TextAlignMode.JUSTIFY, accent, enabled = canEdit && b != null) {
                    if (b != null) onApplyBlock(b.copy(align = TextAlignMode.JUSTIFY.name))
                }

                VerticalDivider(modifier = Modifier.height(22.dp).padding(horizontal = 3.dp), color = chrome.border)

                // Lists & Indents
                MiniBarIcon(
                    Icons.AutoMirrored.Rounded.FormatListBulleted,
                    "Bullet list",
                    b?.type == BlockType.BULLET,
                    accent,
                    enabled = canEdit && b != null
                ) {
                    if (b != null) {
                        val next = if (b.type == BlockType.BULLET) BlockType.PARAGRAPH else BlockType.BULLET
                        onApplyBlock(b.copy(blockType = next.name))
                    }
                }
                MiniBarIcon(
                    Icons.Rounded.FormatListNumbered,
                    "Numbered list",
                    b?.type == BlockType.NUMBERED,
                    accent,
                    enabled = canEdit && b != null
                ) {
                    if (b != null) {
                        val next = if (b.type == BlockType.NUMBERED) BlockType.PARAGRAPH else BlockType.NUMBERED
                        onApplyBlock(b.copy(blockType = next.name))
                    }
                }
                MiniBarIcon(Icons.AutoMirrored.Rounded.FormatIndentDecrease, "Decrease indent", false, accent, enabled = canEdit, onClick = onDecreaseIndent)
                MiniBarIcon(Icons.AutoMirrored.Rounded.FormatIndentIncrease, "Increase indent", false, accent, enabled = canEdit, onClick = onIncreaseIndent)

                VerticalDivider(modifier = Modifier.height(22.dp).padding(horizontal = 3.dp), color = chrome.border)

                MiniBarIcon(Icons.Rounded.InsertPageBreak, "Insert page break", false, accent, enabled = canEdit, onClick = onInsertPageBreak)

                Spacer(modifier = Modifier.width(4.dp))
                Surface(
                    shape = RoundedCornerShape(6.dp),
                    color = if (zoomPercent.roundToInt() != 100) accent.copy(alpha = 0.12f) else MaterialTheme.colorScheme.surfaceVariant,
                    modifier = Modifier
                        .minimumInteractiveComponentSize()
                        .clip(RoundedCornerShape(6.dp))
                        .clickable { onResetZoom100() }
                        .testTag("wps_zoom_fit_btn")
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(3.dp)
                    ) {
                        Icon(
                            Icons.Rounded.FitScreen,
                            contentDescription = "Fit page width",
                            tint = if (zoomPercent.roundToInt() != 100) accent else chrome.textMuted,
                            modifier = Modifier.size(14.dp)
                        )
                        Text(
                            text = "${zoomPercent.roundToInt()}%",
                            style = MaterialTheme.typography.labelSmall.copy(
                                fontFamily = JetBrainsMonoFontFamily,
                                fontWeight = FontWeight.Medium,
                                fontSize = 10.sp
                            ),
                            color = if (zoomPercent.roundToInt() != 100) accent else MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun ColumnLike(content: @Composable () -> Unit) {
    androidx.compose.foundation.layout.Column(modifier = Modifier.fillMaxWidth()) {
        content()
    }
}

@Composable
private fun MiniBarIcon(
    icon: ImageVector,
    contentDescription: String,
    active: Boolean,
    accent: Color,
    enabled: Boolean = true,
    onClick: () -> Unit
) {
    val bg = if (active) accent.copy(alpha = 0.16f) else Color.Transparent
    val tint = when {
        !enabled -> MaterialTheme.colorScheme.onSurface.copy(alpha = 0.28f)
        active -> accent
        else -> MaterialTheme.colorScheme.onSurface
    }
    Box(
        modifier = Modifier
            .minimumInteractiveComponentSize()
            .clip(RoundedCornerShape(6.dp))
            .background(bg)
            .clickable(enabled = enabled, onClick = onClick)
            .padding(horizontal = 7.dp, vertical = 5.dp),
        contentAlignment = Alignment.Center
    ) {
        Icon(
            imageVector = icon,
            contentDescription = contentDescription,
            tint = tint,
            modifier = Modifier.size(18.dp)
        )
    }
}

private fun parseMiniHex(hex: String): Color = runCatching {
    val clean = hex.trim().removePrefix("#")
    Color(android.graphics.Color.parseColor("#$clean"))
}.getOrDefault(Color(0xFF0F172A))
