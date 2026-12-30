package com.example.ui.writer

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AddBox
import androidx.compose.material.icons.rounded.Apps
import androidx.compose.material.icons.rounded.BarChart
import androidx.compose.material.icons.rounded.Bookmark
import androidx.compose.material.icons.rounded.CalendarToday
import androidx.compose.material.icons.rounded.Category
import androidx.compose.material.icons.rounded.Comment
import androidx.compose.material.icons.rounded.DataObject
import androidx.compose.material.icons.rounded.Description
import androidx.compose.material.icons.rounded.Draw
import androidx.compose.material.icons.rounded.EmojiSymbols
import androidx.compose.material.icons.rounded.Functions
import androidx.compose.material.icons.rounded.HorizontalRule
import androidx.compose.material.icons.rounded.Hub
import androidx.compose.material.icons.rounded.Image
import androidx.compose.material.icons.rounded.KeyboardArrowDown
import androidx.compose.material.icons.rounded.Link
import androidx.compose.material.icons.rounded.NoteAdd
import androidx.compose.material.icons.rounded.Numbers
import androidx.compose.material.icons.rounded.OndemandVideo
import androidx.compose.material.icons.rounded.Palette
import androidx.compose.material.icons.rounded.Screenshot
import androidx.compose.material.icons.rounded.SentimentSatisfied
import androidx.compose.material.icons.rounded.TableChart
import androidx.compose.material.icons.rounded.TextFields
import androidx.compose.material.icons.rounded.Title
import androidx.compose.material.icons.rounded.ViewInAr
import androidx.compose.material.icons.rounded.Widgets
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.VerticalDivider
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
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
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.ui.theme.LocalOfficeChromeColors
import com.example.ui.theme.SheetGreen
import com.example.ui.theme.WriterBlue

/**
 * Full desktop-parity Insert Tab groups matching the reference ribbon layout:
 * Pages | Tables | Illustrations | Media | Links | Comments | Header & Footer | Text | Symbols | eSignature | Icon Pack
 */
@Composable
fun WriterInsertRibbonGroups(
    dropCapMode: DropCapMode,
    pageNumberPos: PageNumberPosition,
    onCoverPage: () -> Unit,
    onBlankPage: () -> Unit,
    onPageBreak: () -> Unit,
    onTableDialog: () -> Unit,
    onQuickTable: (Int, Int) -> Unit,
    onPickPicture: () -> Unit,
    onShapes: () -> Unit,
    onIcons: () -> Unit,
    onModel3D: () -> Unit,
    onSmartArt: () -> Unit,
    onChart: () -> Unit,
    onScreenshot: () -> Unit,
    onOnlineVideo: () -> Unit,
    onHyperlink: () -> Unit,
    onBookmark: () -> Unit,
    onCrossRef: () -> Unit,
    onAddComment: () -> Unit,
    onHeaderPreset: (String) -> Unit,
    onFooterPreset: (String) -> Unit,
    onOpenHeaderFooterCustom: () -> Unit,
    onChangePageNumber: (PageNumberPosition) -> Unit,
    onTextBox: () -> Unit,
    onQuickParts: () -> Unit,
    onWordArt: () -> Unit,
    onChangeDropCap: (DropCapMode) -> Unit,
    onSignatureLine: (Boolean) -> Unit,
    onDateTime: () -> Unit,
    onObject: () -> Unit,
    onEquation: () -> Unit,
    onSymbol: () -> Unit,
    onESignature: () -> Unit,
    onIconPack: () -> Unit
) {
    var showTableMenu by remember { mutableStateOf(false) }
    var showHeaderMenu by remember { mutableStateOf(false) }
    var showFooterMenu by remember { mutableStateOf(false) }
    var showPageNumMenu by remember { mutableStateOf(false) }
    var showDropCapMenu by remember { mutableStateOf(false) }
    var showSigMenu by remember { mutableStateOf(false) }

    // 1. PAGES
    InsertGroup("Pages") {
        Row(horizontalArrangement = Arrangement.spacedBy(2.dp), verticalAlignment = Alignment.CenterVertically) {
            InsertBigBtn("Cover\nPage", Icons.Rounded.Description, WriterBlue, true, "insert_cover_page", onCoverPage)
            InsertBigBtn("Blank\nPage", Icons.Rounded.NoteAdd, testTag = "insert_blank_page", onClick = onBlankPage)
            InsertBigBtn("Page\nBreak", Icons.Rounded.HorizontalRule, WriterBlue, testTag = "insert_page_break", onClick = onPageBreak)
        }
    }

    // 2. TABLES
    InsertGroup("Tables") {
        Box {
            InsertBigBtn("Table", Icons.Rounded.TableChart, WriterBlue, true, "insert_table_btn") {
                showTableMenu = true
            }
            DropdownMenu(showTableMenu, { showTableMenu = false }) {
                DropdownMenuItem(text = { Text("2 × 2 Quick Table") }, onClick = { showTableMenu = false; onQuickTable(2, 2) })
                DropdownMenuItem(text = { Text("3 × 3 Quick Table") }, onClick = { showTableMenu = false; onQuickTable(3, 3) })
                DropdownMenuItem(text = { Text("4 × 4 Matrix Table") }, onClick = { showTableMenu = false; onQuickTable(4, 4) })
                DropdownMenuItem(text = { Text("Custom Grid Size…") }, onClick = { showTableMenu = false; onTableDialog() })
            }
        }
    }

    // 3. ILLUSTRATIONS
    InsertGroup("Illustrations") {
        Row(horizontalArrangement = Arrangement.spacedBy(2.dp), verticalAlignment = Alignment.CenterVertically) {
            InsertBigBtn("Pictures", Icons.Rounded.Image, WriterBlue, true, "insert_pictures", onPickPicture)
            InsertBigBtn("Shapes", Icons.Rounded.Category, WriterBlue, true, "insert_shapes", onShapes)
            InsertBigBtn("Icons", Icons.Rounded.SentimentSatisfied, Color(0xFF0284C7), testTag = "insert_icons", onClick = onIcons)
            InsertBigBtn("3D\nModels", Icons.Rounded.ViewInAr, WriterBlue, true, "insert_3d_models", onModel3D)
            InsertBigBtn("SmartArt", Icons.Rounded.Hub, SheetGreen, testTag = "insert_smartart", onClick = onSmartArt)
            InsertBigBtn("Chart", Icons.Rounded.BarChart, WriterBlue, testTag = "insert_chart", onClick = onChart)
            InsertBigBtn("Screenshot", Icons.Rounded.Screenshot, SheetGreen, true, "insert_screenshot", onScreenshot)
        }
    }

    // 4. MEDIA
    InsertGroup("Media") {
        InsertBigBtn("Online\nVideos", Icons.Rounded.OndemandVideo, WriterBlue, testTag = "insert_online_videos", onClick = onOnlineVideo)
    }

    // 5. LINKS
    InsertGroup("Links") {
        Row(horizontalArrangement = Arrangement.spacedBy(2.dp), verticalAlignment = Alignment.CenterVertically) {
            InsertBigBtn("Link", Icons.Rounded.Link, hasArrow = true, testTag = "insert_link", onClick = onHyperlink)
            InsertBigBtn("Bookmark", Icons.Rounded.Bookmark, WriterBlue, testTag = "insert_bookmark", onClick = onBookmark)
            InsertBigBtn("Cross-\nreference", Icons.Rounded.Description, Color(0xFFDC2626), testTag = "insert_cross_ref", onClick = onCrossRef)
        }
    }

    // 6. COMMENTS
    InsertGroup("Comments") {
        InsertBigBtn("Comment", Icons.Rounded.Comment, SheetGreen, testTag = "insert_comment", onClick = onAddComment)
    }

    // 7. HEADER & FOOTER
    InsertGroup("Header & Footer") {
        Row(horizontalArrangement = Arrangement.spacedBy(2.dp), verticalAlignment = Alignment.CenterVertically) {
            Box {
                InsertBigBtn("Header", Icons.Rounded.Title, Color(0xFFD97706), true, "insert_header") { showHeaderMenu = true }
                DropdownMenu(showHeaderMenu, { showHeaderMenu = false }) {
                    DropdownMenuItem(text = { Text("Blank (Clear)") }, onClick = { showHeaderMenu = false; onHeaderPreset("") })
                    DropdownMenuItem(text = { Text("Document Title Header") }, onClick = { showHeaderMenu = false; onHeaderPreset("TITLE_DATE") })
                    DropdownMenuItem(text = { Text("Confidential Header") }, onClick = { showHeaderMenu = false; onHeaderPreset("CONFIDENTIAL  •  A4 OFFICIAL") })
                    DropdownMenuItem(text = { Text("Edit Custom Header…") }, onClick = { showHeaderMenu = false; onOpenHeaderFooterCustom() })
                }
            }
            Box {
                InsertBigBtn("Footer", Icons.Rounded.Description, Color(0xFFD97706), true, "insert_footer") { showFooterMenu = true }
                DropdownMenu(showFooterMenu, { showFooterMenu = false }) {
                    DropdownMenuItem(text = { Text("Blank (Clear)") }, onClick = { showFooterMenu = false; onFooterPreset("") })
                    DropdownMenuItem(text = { Text("A4 Spec Footer") }, onClick = { showFooterMenu = false; onFooterPreset("A4_SPEC") })
                    DropdownMenuItem(text = { Text("Prepared with CAM-Office") }, onClick = { showFooterMenu = false; onFooterPreset("Prepared with CAM-Office") })
                    DropdownMenuItem(text = { Text("Edit Custom Footer…") }, onClick = { showFooterMenu = false; onOpenHeaderFooterCustom() })
                }
            }
            Box {
                InsertBigBtn("Page\nNumber", Icons.Rounded.Numbers, WriterBlue, true, "insert_page_num") { showPageNumMenu = true }
                DropdownMenu(showPageNumMenu, { showPageNumMenu = false }) {
                    PageNumberPosition.entries.forEach { pos ->
                        DropdownMenuItem(
                            text = { Text(if (pos == pageNumberPos) "✓ ${pos.label}" else pos.label) },
                            onClick = { showPageNumMenu = false; onChangePageNumber(pos) }
                        )
                    }
                }
            }
        }
    }

    // 8. TEXT
    InsertGroup("Text") {
        Row(horizontalArrangement = Arrangement.spacedBy(4.dp), verticalAlignment = Alignment.CenterVertically) {
            InsertBigBtn("Text\nBox", Icons.Rounded.AddBox, WriterBlue, true, "insert_text_box", onTextBox)
            InsertBigBtn("Quick\nParts", Icons.Rounded.Widgets, WriterBlue, true, "insert_quick_parts", onQuickParts)
            InsertBigBtn("WordArt", Icons.Rounded.TextFields, WriterBlue, true, "insert_wordart", onWordArt)
            Box {
                InsertBigBtn(
                    "Drop\nCap",
                    Icons.Rounded.Palette,
                    if (dropCapMode != DropCapMode.NONE) WriterBlue else Color(0xFF94A3B8),
                    true,
                    "insert_drop_cap"
                ) { showDropCapMenu = true }
                DropdownMenu(showDropCapMenu, { showDropCapMenu = false }) {
                    DropCapMode.entries.forEach { m ->
                        DropdownMenuItem(
                            text = { Text(if (m == dropCapMode) "✓ ${m.label}" else m.label) },
                            onClick = { showDropCapMenu = false; onChangeDropCap(m) }
                        )
                    }
                }
            }
            Column(verticalArrangement = Arrangement.spacedBy(1.dp)) {
                Box {
                    InsertMiniRow("Signature Line", Icons.Rounded.Draw, true) { showSigMenu = true }
                    DropdownMenu(showSigMenu, { showSigMenu = false }) {
                        DropdownMenuItem(text = { Text("Single Signature Line") }, onClick = { showSigMenu = false; onSignatureLine(false) })
                        DropdownMenuItem(text = { Text("Dual Sign-off Lines") }, onClick = { showSigMenu = false; onSignatureLine(true) })
                    }
                }
                InsertMiniRow("Date & Time", Icons.Rounded.CalendarToday, false, onDateTime)
                InsertMiniRow("Object", Icons.Rounded.DataObject, true, onObject)
            }
        }
    }

    // 9. SYMBOLS
    InsertGroup("Symbols") {
        Row(horizontalArrangement = Arrangement.spacedBy(2.dp), verticalAlignment = Alignment.CenterVertically) {
            InsertBigBtn("Equation", Icons.Rounded.Functions, hasArrow = true, testTag = "insert_equation", onClick = onEquation)
            InsertBigBtn("Symbol", Icons.Rounded.EmojiSymbols, testTag = "insert_symbol", onClick = onSymbol)
        }
    }

    // 10. eSIGNATURE
    InsertGroup("eSignature") {
        InsertBigBtn("eSignature\nfields", Icons.Rounded.Draw, WriterBlue, testTag = "insert_esignature", onClick = onESignature)
    }

    // 11. ICON PACK
    InsertGroup("Icon Pack", showDivider = false) {
        InsertBigBtn("Icons", Icons.Rounded.Apps, Color(0xFF0F172A), testTag = "insert_icon_pack", onClick = onIconPack)
    }
}

@Composable
private fun InsertGroup(label: String, showDivider: Boolean = true, content: @Composable () -> Unit) {
    val chrome = LocalOfficeChromeColors.current
    Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.fillMaxHeight()) {
        Column(
            modifier = Modifier.fillMaxHeight().padding(horizontal = 6.dp),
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
            VerticalDivider(modifier = Modifier.fillMaxHeight(0.84f), color = chrome.border)
        }
    }
}

@Composable
private fun InsertBigBtn(
    label: String,
    icon: ImageVector,
    tint: Color = MaterialTheme.colorScheme.onSurfaceVariant,
    hasArrow: Boolean = false,
    testTag: String = "",
    onClick: () -> Unit
) {
    Column(
        modifier = Modifier
            .minimumInteractiveComponentSize()
            .clip(RoundedCornerShape(7.dp))
            .clickable(onClick = onClick)
            .padding(horizontal = 6.dp, vertical = 2.dp)
            .then(if (testTag.isNotEmpty()) Modifier.testTag(testTag) else Modifier),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center
    ) {
        Icon(icon, contentDescription = label.replace("\n", " "), tint = tint, modifier = Modifier.size(21.dp))
        Spacer(modifier = Modifier.height(1.dp))
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text(
                text = label,
                style = MaterialTheme.typography.labelSmall.copy(fontSize = 8.5.sp, lineHeight = 9.5.sp),
                color = MaterialTheme.colorScheme.onSurface,
                textAlign = TextAlign.Center,
                maxLines = 2
            )
            if (hasArrow) {
                Icon(Icons.Rounded.KeyboardArrowDown, contentDescription = null, modifier = Modifier.size(10.dp), tint = MaterialTheme.colorScheme.onSurfaceVariant)
            }
        }
    }
}

@Composable
private fun InsertMiniRow(
    label: String,
    icon: ImageVector,
    hasArrow: Boolean,
    onClick: () -> Unit
) {
    Row(
        modifier = Modifier
            .clip(RoundedCornerShape(4.dp))
            .clickable(onClick = onClick)
            .padding(horizontal = 5.dp, vertical = 1.5.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(4.dp)
    ) {
        Icon(icon, contentDescription = label, tint = WriterBlue, modifier = Modifier.size(13.dp))
        Text(label, style = MaterialTheme.typography.labelSmall.copy(fontSize = 9.5.sp, fontWeight = FontWeight.Medium), color = MaterialTheme.colorScheme.onSurface, maxLines = 1)
        if (hasArrow) {
            Icon(Icons.Rounded.KeyboardArrowDown, contentDescription = null, modifier = Modifier.size(11.dp), tint = MaterialTheme.colorScheme.onSurfaceVariant)
        }
    }
}
