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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.FormatAlignLeft
import androidx.compose.material.icons.automirrored.rounded.FormatAlignRight
import androidx.compose.material.icons.automirrored.rounded.FormatIndentDecrease
import androidx.compose.material.icons.automirrored.rounded.FormatIndentIncrease
import androidx.compose.material.icons.automirrored.rounded.FormatListBulleted
import androidx.compose.material.icons.automirrored.rounded.Redo
import androidx.compose.material.icons.automirrored.rounded.Undo
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Apps
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.BorderAll
import androidx.compose.material.icons.rounded.Brush
import androidx.compose.material.icons.rounded.CheckBox
import androidx.compose.material.icons.rounded.Code
import androidx.compose.material.icons.rounded.Comment
import androidx.compose.material.icons.rounded.ContentCopy
import androidx.compose.material.icons.rounded.ContentCut
import androidx.compose.material.icons.rounded.ContentPaste
import androidx.compose.material.icons.rounded.Description
import androidx.compose.material.icons.rounded.Draw
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.FindReplace
import androidx.compose.material.icons.rounded.FormatAlignCenter
import androidx.compose.material.icons.rounded.FormatAlignJustify
import androidx.compose.material.icons.rounded.FormatBold
import androidx.compose.material.icons.rounded.FormatClear
import androidx.compose.material.icons.rounded.FormatColorFill
import androidx.compose.material.icons.rounded.FormatColorText
import androidx.compose.material.icons.rounded.FormatItalic
import androidx.compose.material.icons.rounded.FormatLineSpacing
import androidx.compose.material.icons.rounded.FormatListNumbered
import androidx.compose.material.icons.rounded.FormatQuote
import androidx.compose.material.icons.rounded.FormatStrikethrough
import androidx.compose.material.icons.rounded.FormatUnderlined
import androidx.compose.material.icons.rounded.HelpOutline
import androidx.compose.material.icons.rounded.HorizontalRule
import androidx.compose.material.icons.rounded.IosShare
import androidx.compose.material.icons.rounded.KeyboardArrowDown
import androidx.compose.material.icons.rounded.MailOutline
import androidx.compose.material.icons.rounded.MenuBook
import androidx.compose.material.icons.rounded.Mic
import androidx.compose.material.icons.rounded.PictureAsPdf
import androidx.compose.material.icons.rounded.Save
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.SelectAll
import androidx.compose.material.icons.rounded.SortByAlpha
import androidx.compose.material.icons.rounded.Spellcheck
import androidx.compose.material.icons.rounded.TableChart
import androidx.compose.material.icons.rounded.Title
import androidx.compose.material.icons.rounded.Tune
import androidx.compose.material.icons.rounded.ViewSidebar
import androidx.compose.material.icons.rounded.VolumeUp
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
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
import androidx.compose.ui.draw.scale
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.BlockType
import com.example.data.DocFontFamily
import com.example.data.TextAlignMode
import com.example.data.WriterBlock
import com.example.ui.theme.JetBrainsMonoFontFamily
import com.example.ui.theme.LocalOfficeChromeColors
import com.example.ui.theme.PdfRed
import com.example.ui.theme.SourceSerifFontFamily
import com.example.ui.theme.WriterBlue
import com.example.ui.theme.parseHexColor

val wordRibbonTabs = listOf(
    "File", "Home", "Insert", "Draw", "Design", "Layout", "References",
    "Mailings", "Review", "View", "Developer", "Help", "Acrobat"
)

private val textSwatches = listOf("#0F172A", "#1E3A8A", "#2563EB", "#059669", "#EA580C", "#DC2626")
private val highlightSwatches = listOf("", "#FEF08A", "#BBF7D0", "#BFDBFE", "#FED7AA", "#FECACA")
private val shadingSwatches = listOf("", "#F8FAFC", "#E2E8F0", "#EFF6FF", "#ECFDF5", "#FEF3C7", "#FEF2F2", "#F3E8FF")

/**
 * Top Word Quick Access Bar (Icon | AutoSave | Save | Undo | Redo | Title | Search)
 */
@Composable
fun WordQuickAccessBar(
    docTitle: String,
    autoSave: Boolean,
    onToggleAutoSave: (Boolean) -> Unit,
    onSaveClick: () -> Unit,
    onUndo: () -> Unit,
    onRedo: () -> Unit,
    onTitleClick: () -> Unit,
    onSearchClick: () -> Unit
) {
    val chrome = LocalOfficeChromeColors.current
    Surface(
        color = if (chrome.isDark) Color(0xFF101929) else Color(0xFFF3F5F8),
        modifier = Modifier.fillMaxWidth().height(48.dp)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            Box(
                modifier = Modifier
                    .size(28.dp)
                    .clip(RoundedCornerShape(6.dp))
                    .background(WriterBlue),
                contentAlignment = Alignment.Center
            ) {
                Text("W", color = Color.White, fontWeight = FontWeight.Black, fontSize = 15.sp)
            }

            Spacer(modifier = Modifier.width(6.dp))

            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier.clickable { onToggleAutoSave(!autoSave) }.padding(horizontal = 4.dp)
            ) {
                Text(
                    "AutoSave",
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Spacer(modifier = Modifier.width(2.dp))
                Switch(
                    checked = autoSave,
                    onCheckedChange = onToggleAutoSave,
                    modifier = Modifier.scale(0.68f).testTag("word_autosave_switch")
                )
            }

            IconButton(onClick = onSaveClick, modifier = Modifier.testTag("word_save_button")) {
                Icon(Icons.Rounded.Save, contentDescription = "Save document", tint = Color(0xFF7E22CE), modifier = Modifier.size(19.dp))
            }
            IconButton(onClick = onUndo, modifier = Modifier.testTag("writer_undo_button")) {
                Icon(Icons.AutoMirrored.Rounded.Undo, contentDescription = "Undo", modifier = Modifier.size(19.dp))
            }
            IconButton(onClick = onRedo, modifier = Modifier.testTag("writer_redo_button")) {
                Icon(Icons.AutoMirrored.Rounded.Redo, contentDescription = "Redo", modifier = Modifier.size(19.dp))
            }

            Text(
                text = "$docTitle  -  Writer",
                style = MaterialTheme.typography.labelLarge,
                color = MaterialTheme.colorScheme.onSurface,
                maxLines = 1,
                modifier = Modifier
                    .clickable(onClick = onTitleClick)
                    .padding(horizontal = 8.dp)
                    .weight(0.9f)
            )

            // Center-right Search Pill matching desktop Word screenshot
            Surface(
                shape = RoundedCornerShape(10.dp),
                color = MaterialTheme.colorScheme.surface,
                border = BorderStroke(1.dp, chrome.border),
                modifier = Modifier
                    .weight(1f)
                    .height(34.dp)
                    .clickable(onClick = onSearchClick)
                    .testTag("word_search_pill")
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 12.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Icon(Icons.Rounded.Search, contentDescription = null, tint = chrome.textMuted, modifier = Modifier.size(16.dp))
                    Text("Search", style = MaterialTheme.typography.bodySmall, color = chrome.textMuted)
                }
            }
        }
    }
}

/**
 * Full 12-Tab Strip + Right Action Pills (Comments | Editing ▾ | Share)
 */
@Composable
fun WordRibbonTabStrip(
    selectedTab: String,
    editMode: WriterEditMode,
    openCommentsCount: Int,
    onSelectTab: (String) -> Unit,
    onToggleComments: () -> Unit,
    onChangeEditMode: (WriterEditMode) -> Unit,
    onShareClick: () -> Unit,
    ribbonDisplayMode: RibbonDisplayMode = RibbonDisplayMode.ALWAYS_SHOW,
    ribbonExpanded: Boolean = true,
    onSelectRibbonMode: (RibbonDisplayMode) -> Unit = {}
) {
    val chrome = LocalOfficeChromeColors.current
    var showModeMenu by remember { mutableStateOf(false) }
    var showRibbonDisplayMenu by remember { mutableStateOf(false) }

    Surface(color = MaterialTheme.colorScheme.surface, modifier = Modifier.fillMaxWidth()) {
        Column {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    modifier = Modifier
                        .weight(1f)
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(1.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    wordRibbonTabs.forEach { tab ->
                        val active = tab == selectedTab && tab != "File"
                        Column(
                            modifier = Modifier
                                .clip(RoundedCornerShape(topStart = 5.dp, topEnd = 5.dp))
                                .background(if (active) WriterBlue.copy(alpha = 0.06f) else Color.Transparent)
                                .clickable { onSelectTab(tab) }
                                .padding(horizontal = 9.dp, vertical = 4.dp)
                                .testTag("word_tab_${tab.lowercase()}"),
                            horizontalAlignment = Alignment.CenterHorizontally
                        ) {
                            Text(
                                text = tab,
                                style = MaterialTheme.typography.labelLarge.copy(
                                    fontSize = 11.5.sp,
                                    fontWeight = if (active) FontWeight.Bold else FontWeight.Medium
                                ),
                                color = if (active) WriterBlue else MaterialTheme.colorScheme.onSurfaceVariant,
                                maxLines = 1
                            )
                            Spacer(modifier = Modifier.height(2.dp))
                            Box(
                                modifier = Modifier
                                    .width(if (active) 24.dp else 0.dp)
                                    .height(2.dp)
                                    .clip(RoundedCornerShape(2.dp))
                                    .background(if (active) WriterBlue else Color.Transparent)
                            )
                        }
                    }
                }

                // Right-side desktop Word action controls (slim profile)
                Row(
                    horizontalArrangement = Arrangement.spacedBy(5.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier.padding(start = 6.dp, top = 2.dp, bottom = 2.dp)
                ) {
                    Surface(
                        shape = RoundedCornerShape(6.dp),
                        color = MaterialTheme.colorScheme.surface,
                        border = BorderStroke(0.8.dp, chrome.border),
                        modifier = Modifier
                            .clip(RoundedCornerShape(6.dp))
                            .clickable(onClick = onToggleComments)
                            .testTag("word_comments_pill")
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(3.dp)
                        ) {
                            Icon(Icons.Rounded.Comment, null, tint = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.size(13.dp))
                            Text(
                                text = if (openCommentsCount > 0) "Comments ($openCommentsCount)" else "Comments",
                                style = MaterialTheme.typography.labelSmall.copy(fontSize = 11.sp),
                                maxLines = 1
                            )
                        }
                    }

                    Box {
                        Surface(
                            shape = RoundedCornerShape(6.dp),
                            color = MaterialTheme.colorScheme.surface,
                            border = BorderStroke(0.8.dp, chrome.border),
                            modifier = Modifier
                                .clip(RoundedCornerShape(6.dp))
                                .clickable { showModeMenu = true }
                                .testTag("word_mode_pill")
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(3.dp)
                            ) {
                                Icon(Icons.Rounded.Edit, null, tint = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.size(13.dp))
                                Text(editMode.label, style = MaterialTheme.typography.labelSmall.copy(fontSize = 11.sp), maxLines = 1)
                                Icon(Icons.Rounded.KeyboardArrowDown, null, modifier = Modifier.size(13.dp))
                            }
                        }
                        DropdownMenu(expanded = showModeMenu, onDismissRequest = { showModeMenu = false }) {
                            WriterEditMode.entries.forEach { mode ->
                                DropdownMenuItem(
                                    text = {
                                        Column {
                                            Text(mode.label, fontWeight = FontWeight.SemiBold)
                                            Text(mode.desc, style = MaterialTheme.typography.bodySmall, color = chrome.textMuted)
                                        }
                                    },
                                    onClick = { showModeMenu = false; onChangeEditMode(mode) }
                                )
                            }
                        }
                    }

                    Surface(
                        shape = RoundedCornerShape(6.dp),
                        color = WriterBlue,
                        modifier = Modifier
                            .clip(RoundedCornerShape(6.dp))
                            .clickable(onClick = onShareClick)
                            .testTag("word_share_pill")
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(3.dp)
                        ) {
                            Icon(Icons.Rounded.IosShare, null, tint = Color.White, modifier = Modifier.size(13.dp))
                            Text("Share", style = MaterialTheme.typography.labelSmall.copy(fontSize = 11.sp, fontWeight = FontWeight.SemiBold), color = Color.White)
                        }
                    }

                    // Ribbon Display Options (Always Show Ribbon / Show Tabs Only)
                    Box {
                        Surface(
                            shape = RoundedCornerShape(6.dp),
                            color = MaterialTheme.colorScheme.surface,
                            border = BorderStroke(0.8.dp, if (ribbonDisplayMode == RibbonDisplayMode.SHOW_TABS_ONLY) WriterBlue else chrome.border),
                            modifier = Modifier
                                .clip(RoundedCornerShape(6.dp))
                                .clickable { showRibbonDisplayMenu = true }
                                .testTag("ribbon_display_options_btn")
                        ) {
                            Box(modifier = Modifier.padding(horizontal = 5.dp, vertical = 4.dp), contentAlignment = Alignment.Center) {
                                Icon(
                                    imageVector = Icons.Rounded.KeyboardArrowDown,
                                    contentDescription = "Ribbon Display Options",
                                    tint = if (ribbonDisplayMode == RibbonDisplayMode.SHOW_TABS_ONLY) WriterBlue else MaterialTheme.colorScheme.onSurfaceVariant,
                                    modifier = Modifier.size(15.dp)
                                )
                            }
                        }
                        DropdownMenu(expanded = showRibbonDisplayMenu, onDismissRequest = { showRibbonDisplayMenu = false }) {
                            RibbonDisplayMode.entries.forEach { mode ->
                                DropdownMenuItem(
                                    text = {
                                        Column {
                                            Text(
                                                text = if (ribbonDisplayMode == mode) "✓ ${mode.label}" else "   ${mode.label}",
                                                fontWeight = if (ribbonDisplayMode == mode) FontWeight.Bold else FontWeight.Medium
                                            )
                                            Text(
                                                text = "   ${mode.desc}",
                                                style = MaterialTheme.typography.bodySmall,
                                                color = chrome.textMuted
                                            )
                                        }
                                    },
                                    onClick = {
                                        showRibbonDisplayMenu = false
                                        onSelectRibbonMode(mode)
                                    }
                                )
                            }
                        }
                    }
                }
            }
            HorizontalDivider(color = chrome.border)
        }
    }
}

/**
 * Grouped Desktop Word Ribbon Deck with authentic bottom labels (Clipboard | Font | Paragraph | Styles | Editing | Adobe PDF | Voice | Editor | Add-ins)
 */
@Composable
internal fun WordRibbonContentDeck(
    selectedTab: String,
    selectedBlock: WriterBlock?,
    activeFontName: String,
    dropCapMode: DropCapMode,
    pageNumberPos: PageNumberPosition,
    designState: WriterDesignState,
    layout: WriterLayoutConfig,
    advLayout: WriterAdvancedLayoutState,
    viewLayout: WriterViewLayout,
    showRuler: Boolean,
    showOutline: Boolean,
    showMarks: Boolean,
    showPageBorder: Boolean,
    trackChanges: Boolean,
    formatPainterActive: Boolean,
    hasClipboard: Boolean,
    subscriptActive: Boolean,
    superscriptActive: Boolean,
    onPaste: () -> Unit,
    onCut: () -> Unit,
    onCopy: () -> Unit,
    onToggleFormatPainter: () -> Unit,
    onOpenFontPicker: () -> Unit,
    onUpdateBlock: (WriterBlock) -> Unit,
    onAddBlock: (BlockType, String) -> Unit,
    onSortParagraphs: () -> Unit,
    onToggleMarks: () -> Unit,
    onToggleSubscript: () -> Unit,
    onToggleSuperscript: () -> Unit,
    onLineSpacingChange: (Float) -> Unit,
    onSetBlockBorder: (WriterBorderMode) -> Unit,
    onOpenFind: () -> Unit,
    onSelectAll: () -> Unit,
    onExportPdf: () -> Unit,
    onInsertSignatureLine: () -> Unit,
    onDictate: () -> Unit,
    onOpenEditor: () -> Unit,
    onOpenAddIns: () -> Unit,
    onOpenTableDialog: () -> Unit,
    onOpenHeaderFooter: () -> Unit,
    onUpdateLayout: (WriterLayoutConfig) -> Unit,
    onTogglePageBorder: () -> Unit,
    onInsertToc: () -> Unit,
    onOpenMailMerge: () -> Unit,
    onToggleTrackChanges: () -> Unit,
    onReadAloud: () -> Unit,
    onOpenWordCount: () -> Unit,
    onChangeViewLayout: (WriterViewLayout) -> Unit,
    onToggleRuler: () -> Unit,
    onToggleOutline: () -> Unit,
    onZoomPreset: (Long) -> Unit,
    onOpenHelp: () -> Unit,
    onApplyStamp: (String) -> Unit,
    onInsertCoverPage: () -> Unit,
    onInsertBlankPage: () -> Unit,
    onInsertPageBreak: () -> Unit,
    onQuickTable: (Int, Int) -> Unit,
    onPickPicture: () -> Unit,
    onInsertShapes: () -> Unit,
    onInsertIcons: () -> Unit,
    onInsertModel3D: () -> Unit,
    onInsertSmartArt: () -> Unit,
    onInsertChart: () -> Unit,
    onInsertScreenshot: () -> Unit,
    onInsertOnlineVideo: () -> Unit,
    onInsertLink: () -> Unit,
    onInsertBookmark: () -> Unit,
    onInsertCrossRef: () -> Unit,
    onOpenComments: () -> Unit,
    onHeaderPreset: (String) -> Unit,
    onFooterPreset: (String) -> Unit,
    onChangePageNumber: (PageNumberPosition) -> Unit,
    onInsertTextBox: () -> Unit,
    onInsertQuickParts: () -> Unit,
    onInsertWordArt: () -> Unit,
    onChangeDropCap: (DropCapMode) -> Unit,
    onInsertSigLineDual: (Boolean) -> Unit,
    onInsertDateTime: () -> Unit,
    onInsertObject: () -> Unit,
    onInsertEquation: () -> Unit,
    onInsertSymbol: () -> Unit,
    onInsertESignature: () -> Unit,
    onInsertIconPack: () -> Unit,
    onUpdateDesign: (WriterDesignState) -> Unit,
    onOpenCustomWatermark: () -> Unit,
    onOpenPageBorders: () -> Unit,
    onSetDesignDefault: () -> Unit,
    onUpdateAdvLayout: (WriterAdvancedLayoutState) -> Unit,
    onInsertLayoutBreak: (String) -> Unit,
    onOpenPageSetupDialog: () -> Unit,
    onOpenParagraphDialog: () -> Unit,
    onBringForward: () -> Unit,
    onSendBackward: () -> Unit,
    onAlignBlock: (TextAlignMode) -> Unit,
    onGroupBlocks: () -> Unit,
    referencesState: WriterReferencesState = WriterReferencesState(),
    allBlocks: List<WriterBlock> = emptyList(),
    onUpdateReferences: (WriterReferencesState) -> Unit = {},
    onInsertOrUpdateToc: (String) -> Unit = {},
    onSetHeadingLevel: (BlockType) -> Unit = {},
    onInsertFootnote: () -> Unit = {},
    onInsertEndnote: () -> Unit = {},
    onNavigateNote: (String) -> Unit = {},
    onOpenFootnoteSettings: () -> Unit = {},
    onOpenAddSource: () -> Unit = {},
    onOpenManageSources: () -> Unit = {},
    onInsertInTextCitation: (ReferenceSource) -> Unit = {},
    onInsertBibliography: (String) -> Unit = {},
    onOpenInsertCaption: () -> Unit = {},
    onInsertOrUpdateTableOfFigures: () -> Unit = {},
    onOpenMarkIndex: () -> Unit = {},
    onInsertOrUpdateIndex: () -> Unit = {},
    onOpenMarkAuthority: () -> Unit = {},
    onInsertOrUpdateToa: () -> Unit = {},
    mailingsState: WriterMailingsState = WriterMailingsState(),
    onUpdateMailings: (WriterMailingsState) -> Unit = {},
    onOpenEnvelopes: () -> Unit = {},
    onOpenLabels: () -> Unit = {},
    onOpenNewRecipient: () -> Unit = {},
    onPickRecipientCsv: () -> Unit = {},
    onOpenEditRecipients: () -> Unit = {},
    onInsertMergeField: (String) -> Unit = {},
    onInsertAddressBlock: () -> Unit = {},
    onOpenGreetingLine: () -> Unit = {},
    onInsertMergeRule: (String) -> Unit = {},
    onOpenMatchFields: () -> Unit = {},
    onUpdateLabels: () -> Unit = {},
    onOpenFindRecipient: () -> Unit = {},
    onCheckMergeErrors: () -> Unit = {},
    onFinishMergeAction: (String) -> Unit = {},
    onMergeToPdf: () -> Unit = {},
    reviewState: WriterReviewState = WriterReviewState(),
    showCommentsPane: Boolean = false,
    commentsCount: Int = 0,
    onUpdateReviewState: (WriterReviewState) -> Unit = {},
    onOpenSpellingGrammar: (ReviewProofingMode) -> Unit = {},
    onOpenThesaurus: () -> Unit = {},
    onCheckAccessibility: () -> Unit = {},
    onOpenTranslate: (Boolean) -> Unit = {},
    onOpenLanguage: () -> Unit = {},
    onNewComment: () -> Unit = {},
    onDeleteCommentAction: (Boolean) -> Unit = {},
    onNavigateComment: (Int) -> Unit = {},
    onToggleCommentsPane: () -> Unit = {},
    onOpenMarkupOptions: () -> Unit = {},
    onAcceptChange: (String) -> Unit = {},
    onRejectChange: (String) -> Unit = {},
    onNavigateChange: (Int) -> Unit = {},
    onOpenCompare: () -> Unit = {},
    onOpenRestrictEditing: () -> Unit = {},
    onDeleteAllInk: () -> Unit = {},
    onOpenDefinedTerms: () -> Unit = {},
    onOpenLinkedNotes: () -> Unit = {},
    viewState: WriterViewState = WriterViewState(),
    docTitle: String = "Document",
    onUpdateViewState: (WriterViewState) -> Unit = {},
    onOpenZoomDialog: () -> Unit = {},
    onNewWindow: () -> Unit = {},
    onOpenMacros: () -> Unit = {},
    onOpenProperties: () -> Unit = {},
    onSwitchToHome: () -> Unit = {},
    developerState: WriterDeveloperState = WriterDeveloperState(),
    onUpdateDeveloperState: (WriterDeveloperState) -> Unit = {},
    onOpenVisualBasic: () -> Unit = {},
    onOpenMacroSecurity: () -> Unit = {},
    onOpenWordAddIns: () -> Unit = {},
    onOpenComAddIns: () -> Unit = {},
    onInsertDevControl: (String) -> Unit = {},
    onOpenControlProperties: () -> Unit = {},
    onOpenTemplateDialog: () -> Unit = {},
    drawState: WriterDrawState = WriterDrawState(),
    onUpdateDrawState: (WriterDrawState) -> Unit = {},
    onUndoStroke: () -> Unit = {},
    onRedoStroke: () -> Unit = {},
    onAddCustomPen: (DrawPenKind) -> Unit = {},
    onInkToShape: () -> Unit = {},
    onInkToMath: () -> Unit = {},
    onInsertDrawingCanvas: () -> Unit = {},
    onStartInkReplay: () -> Unit = {},
    onOpenInkHelp: () -> Unit = {},
    ribbonDisplayMode: RibbonDisplayMode = RibbonDisplayMode.ALWAYS_SHOW,
    onSelectRibbonMode: (RibbonDisplayMode) -> Unit = {},
    onCollapseRibbonNow: () -> Unit = {},
    ribbonActions: WriterRibbonActions? = null,
    onToast: (String) -> Unit
) {
    val chrome = LocalOfficeChromeColors.current
    var showCaseMenu by remember { mutableStateOf(false) }
    var showSizeMenu by remember { mutableStateOf(false) }
    var showSpacingMenu by remember { mutableStateOf(false) }
    var showTextColorMenu by remember { mutableStateOf(false) }
    var showHighlightMenu by remember { mutableStateOf(false) }
    var showShadingMenu by remember { mutableStateOf(false) }
    var showBorderMenu by remember { mutableStateOf(false) }
    var showCornerDisplayMenu by remember { mutableStateOf(false) }

    Box(
        modifier = Modifier
            .fillMaxWidth()
            .background(chrome.canvas)
            .padding(horizontal = 8.dp, vertical = 4.dp)
    ) {
        Surface(
            color = MaterialTheme.colorScheme.surface,
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(10.dp),
            border = BorderStroke(0.8.dp, chrome.border),
            shadowElevation = 2.dp
        ) {
            Box(modifier = Modifier.fillMaxWidth()) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(86.dp)
                        .horizontalScroll(rememberScrollState())
                        .padding(start = 6.dp, end = 26.dp, top = 4.dp, bottom = 4.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
            when (selectedTab) {
                "Home" -> {
                    // --- CLIPBOARD ---
                    RibbonGroup("Clipboard") {
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(2.dp)) {
                            BigRibbonButton("Paste", Icons.Rounded.ContentPaste, tint = if (hasClipboard) Color(0xFFD97706) else chrome.textMuted, onClick = onPaste)
                            Column(verticalArrangement = Arrangement.spacedBy(0.dp)) {
                                TinyIconBtn(Icons.Rounded.ContentCut, "Cut", onCut)
                                TinyIconBtn(Icons.Rounded.ContentCopy, "Copy", onCopy)
                                TinyIconBtn(Icons.Rounded.Brush, "Format Painter", onToggleFormatPainter, tint = if (formatPainterActive) WriterBlue else Color(0xFFD97706))
                            }
                        }
                    }

                    // --- FONT ---
                    RibbonGroup("Font") {
                        Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                            // Top row: Family | Size | A^ | Av | Aa | Clear
                            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(3.dp)) {
                                Box(modifier = Modifier.testTag("word_font_picker_btn")) {
                                    DropdownPill(activeFontName.take(14), 108.dp) {
                                        onOpenFontPicker()
                                    }
                                }
                                Box {
                                    DropdownPill("${selectedBlock?.fontSize ?: 12}", 44.dp) { showSizeMenu = true }
                                    DropdownMenu(showSizeMenu, { showSizeMenu = false }) {
                                        listOf(9L, 10L, 11L, 12L, 14L, 16L, 18L, 20L, 24L, 28L, 36L).forEach { sz ->
                                            DropdownMenuItem(text = { Text("$sz") }, onClick = {
                                                showSizeMenu = false
                                                selectedBlock?.let { onUpdateBlock(it.copy(fontSize = sz)) }
                                            })
                                        }
                                    }
                                }
                                TextToolBtn("A^", "Increase font") {
                                    selectedBlock?.let { onUpdateBlock(it.copy(fontSize = (it.fontSize + 2).coerceAtMost(44))) }
                                }
                                TextToolBtn("Aˇ", "Decrease font") {
                                    selectedBlock?.let { onUpdateBlock(it.copy(fontSize = (it.fontSize - 2).coerceAtLeast(8))) }
                                }
                                Box {
                                    TextToolBtn("Aa", "Change case") { showCaseMenu = true }
                                    DropdownMenu(showCaseMenu, { showCaseMenu = false }) {
                                        listOf("SENTENCE" to "Sentence case", "LOWER" to "lowercase", "UPPER" to "UPPERCASE", "TITLE" to "Capitalize Each Word").forEach { (m, lbl) ->
                                            DropdownMenuItem(text = { Text(lbl) }, onClick = {
                                                showCaseMenu = false
                                                selectedBlock?.let { onUpdateBlock(it.copy(text = transformCase(it.text, m))) }
                                            })
                                        }
                                    }
                                }
                                TinyIconBtn(Icons.Rounded.FormatClear, "Clear formatting", {
                                    selectedBlock?.let {
                                        onUpdateBlock(it.copy(bold = false, italic = false, underline = false, strikethrough = false, highlightHex = "", textColorHex = "#0F172A", fontSize = 11L, align = TextAlignMode.LEFT.name, fontFamily = DocFontFamily.SANS.name))
                                    }
                                })
                            }
                            // Bottom row: B I U ab x2 x2 TextColor Highlight
                            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(2.dp)) {
                                IconToggleBtn(Icons.Rounded.FormatBold, "Bold", selectedBlock?.bold == true) {
                                    selectedBlock?.let { onUpdateBlock(it.copy(bold = !it.bold)) }
                                }
                                IconToggleBtn(Icons.Rounded.FormatItalic, "Italic", selectedBlock?.italic == true) {
                                    selectedBlock?.let { onUpdateBlock(it.copy(italic = !it.italic)) }
                                }
                                IconToggleBtn(Icons.Rounded.FormatUnderlined, "Underline", selectedBlock?.underline == true) {
                                    selectedBlock?.let { onUpdateBlock(it.copy(underline = !it.underline)) }
                                }
                                IconToggleBtn(Icons.Rounded.FormatStrikethrough, "Strikethrough", selectedBlock?.strikethrough == true) {
                                    selectedBlock?.let { onUpdateBlock(it.copy(strikethrough = !it.strikethrough)) }
                                }
                                TextToggleBtn("x₂", "Subscript", subscriptActive, onToggleSubscript)
                                TextToggleBtn("x²", "Superscript", superscriptActive, onToggleSuperscript)
                                Box {
                                    TinyIconBtn(Icons.Rounded.FormatColorFill, "Highlight color", { showHighlightMenu = true }, tint = Color(0xFFCA8A04))
                                    DropdownMenu(showHighlightMenu, { showHighlightMenu = false }) {
                                        Row(modifier = Modifier.padding(8.dp), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                            highlightSwatches.forEach { hex ->
                                                Surface(
                                                    shape = CircleShape,
                                                    color = if (hex.isEmpty()) Color.White else parseHexColor(hex, Color.Yellow),
                                                    border = BorderStroke(1.dp, chrome.borderStrong),
                                                    modifier = Modifier.size(26.dp).clickable {
                                                        showHighlightMenu = false
                                                        selectedBlock?.let { onUpdateBlock(it.copy(highlightHex = hex)) }
                                                    }
                                                ) {}
                                            }
                                        }
                                    }
                                }
                                Box {
                                    TinyIconBtn(Icons.Rounded.FormatColorText, "Font color", { showTextColorMenu = true }, tint = PdfRed)
                                    DropdownMenu(showTextColorMenu, { showTextColorMenu = false }) {
                                        Row(modifier = Modifier.padding(8.dp), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                            textSwatches.forEach { hex ->
                                                Box(
                                                    modifier = Modifier.size(26.dp).clip(CircleShape).background(parseHexColor(hex, Color.Black)).clickable {
                                                        showTextColorMenu = false
                                                        selectedBlock?.let { onUpdateBlock(it.copy(textColorHex = hex)) }
                                                    }
                                                )
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    }

                    // --- PARAGRAPH ---
                    RibbonGroup("Paragraph") {
                        Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(2.dp)) {
                                IconToggleBtn(Icons.AutoMirrored.Rounded.FormatListBulleted, "Bullets", selectedBlock?.type == BlockType.BULLET) {
                                    selectedBlock?.let {
                                        val next = if (it.type == BlockType.BULLET) BlockType.PARAGRAPH else BlockType.BULLET
                                        onUpdateBlock(it.copy(blockType = next.name))
                                    }
                                }
                                IconToggleBtn(Icons.Rounded.FormatListNumbered, "Numbering", selectedBlock?.type == BlockType.NUMBERED) {
                                    selectedBlock?.let {
                                        val next = if (it.type == BlockType.NUMBERED) BlockType.PARAGRAPH else BlockType.NUMBERED
                                        onUpdateBlock(it.copy(blockType = next.name))
                                    }
                                }
                                IconToggleBtn(Icons.Rounded.CheckBox, "Checklist", selectedBlock?.type == BlockType.CHECKLIST) {
                                    selectedBlock?.let {
                                        val next = if (it.type == BlockType.CHECKLIST) BlockType.PARAGRAPH else BlockType.CHECKLIST
                                        onUpdateBlock(it.copy(blockType = next.name))
                                    }
                                }
                                TinyIconBtn(Icons.AutoMirrored.Rounded.FormatIndentDecrease, "Decrease indent", { ribbonActions?.onDecreaseIndent() })
                                TinyIconBtn(Icons.AutoMirrored.Rounded.FormatIndentIncrease, "Increase indent", { ribbonActions?.onIncreaseIndent() })
                                TinyIconBtn(Icons.Rounded.SortByAlpha, "Sort paragraphs", onSortParagraphs)
                                TextToggleBtn("¶", "Show/Hide marks", showMarks, onToggleMarks)
                            }
                            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(2.dp)) {
                                IconToggleBtn(Icons.AutoMirrored.Rounded.FormatAlignLeft, "Align left", selectedBlock?.alignMode == TextAlignMode.LEFT) {
                                    selectedBlock?.let { onUpdateBlock(it.copy(align = TextAlignMode.LEFT.name)) }
                                }
                                IconToggleBtn(Icons.Rounded.FormatAlignCenter, "Align center", selectedBlock?.alignMode == TextAlignMode.CENTER) {
                                    selectedBlock?.let { onUpdateBlock(it.copy(align = TextAlignMode.CENTER.name)) }
                                }
                                IconToggleBtn(Icons.AutoMirrored.Rounded.FormatAlignRight, "Align right", selectedBlock?.alignMode == TextAlignMode.RIGHT) {
                                    selectedBlock?.let { onUpdateBlock(it.copy(align = TextAlignMode.RIGHT.name)) }
                                }
                                IconToggleBtn(Icons.Rounded.FormatAlignJustify, "Justify", selectedBlock?.alignMode == TextAlignMode.JUSTIFY) {
                                    selectedBlock?.let { onUpdateBlock(it.copy(align = TextAlignMode.JUSTIFY.name)) }
                                }
                                Box {
                                    TinyIconBtn(Icons.Rounded.FormatLineSpacing, "Line and paragraph spacing", { showSpacingMenu = true })
                                    DropdownMenu(showSpacingMenu, { showSpacingMenu = false }) {
                                        listOf(1.0f to "1.0", 1.15f to "1.15", 1.5f to "1.5", 2.0f to "2.0", 2.5f to "2.5", 3.0f to "3.0").forEach { (v, lbl) ->
                                            DropdownMenuItem(text = { Text(lbl) }, onClick = { showSpacingMenu = false; onLineSpacingChange(v) })
                                        }
                                        HorizontalDivider()
                                        DropdownMenuItem(
                                            text = { Text(if (advLayout.spaceBeforePt > 0) "Remove Space Before Paragraph" else "Add Space Before Paragraph") },
                                            onClick = {
                                                showSpacingMenu = false
                                                ribbonActions?.onAdjustSpaceBefore(if (advLayout.spaceBeforePt > 0) 0f else 12f)
                                            }
                                        )
                                        DropdownMenuItem(
                                            text = { Text(if (advLayout.spaceAfterPt > 0) "Remove Space After Paragraph" else "Add Space After Paragraph") },
                                            onClick = {
                                                showSpacingMenu = false
                                                ribbonActions?.onAdjustSpaceAfter(if (advLayout.spaceAfterPt > 0) 0f else 8f)
                                            }
                                        )
                                        HorizontalDivider()
                                        DropdownMenuItem(
                                            text = { Text("Line Spacing Options…") },
                                            onClick = { showSpacingMenu = false; onOpenParagraphDialog() }
                                        )
                                    }
                                }
                                Box {
                                    TinyIconBtn(Icons.Rounded.FormatColorFill, "Shading", { showShadingMenu = true }, tint = WriterBlue)
                                    DropdownMenu(showShadingMenu, { showShadingMenu = false }) {
                                        Row(modifier = Modifier.padding(8.dp), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                            shadingSwatches.forEach { hex ->
                                                Surface(
                                                    shape = CircleShape,
                                                    color = if (hex.isEmpty()) Color.White else parseHexColor(hex, Color.White),
                                                    border = BorderStroke(1.dp, chrome.borderStrong),
                                                    modifier = Modifier.size(24.dp).clickable {
                                                        showShadingMenu = false
                                                        selectedBlock?.let { onUpdateBlock(it.copy(highlightHex = hex)) }
                                                    }
                                                ) {}
                                            }
                                        }
                                    }
                                }
                                Box {
                                    TinyIconBtn(Icons.Rounded.BorderAll, "Borders", { showBorderMenu = true })
                                    DropdownMenu(showBorderMenu, { showBorderMenu = false }) {
                                        WriterBorderMode.entries.forEach { m ->
                                            DropdownMenuItem(text = { Text(m.label) }, onClick = { showBorderMenu = false; onSetBlockBorder(m) })
                                        }
                                    }
                                }
                                TinyIconBtn(Icons.Rounded.Tune, "Paragraph settings", onOpenParagraphDialog)
                            }
                        }
                    }

                    // --- STYLES GALLERY ---
                    RibbonGroup("Styles") {
                        Row(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalAlignment = Alignment.CenterVertically) {
                            StyleGalleryCard("Normal", "AaBbCc", selectedBlock?.type == BlockType.PARAGRAPH && selectedBlock.fontSize == 11L, 13.sp, FontWeight.Normal, Color(0xFF0F172A)) {
                                selectedBlock?.let { onUpdateBlock(it.copy(blockType = BlockType.PARAGRAPH.name, fontSize = 11L, bold = false, fontFamily = DocFontFamily.SANS.name)) }
                            }
                            StyleGalleryCard("No Spacing", "AaBbCc", selectedBlock?.type == BlockType.PARAGRAPH && selectedBlock.fontSize == 11L, 12.sp, FontWeight.Normal, Color(0xFF334155)) {
                                selectedBlock?.let { onUpdateBlock(it.copy(blockType = BlockType.PARAGRAPH.name, fontSize = 11L, bold = false, fontFamily = DocFontFamily.SANS.name)) }
                                onLineSpacingChange(1.0f)
                                ribbonActions?.onAdjustSpaceAfter(0f)
                            }
                            StyleGalleryCard("Heading 1", "Heading", selectedBlock?.type == BlockType.H1, 15.sp, FontWeight.Bold, WriterBlue) {
                                selectedBlock?.let { onUpdateBlock(it.copy(blockType = BlockType.H1.name, fontSize = 20L, bold = true, textColorHex = "#1E3A8A", fontFamily = DocFontFamily.SANS.name)) }
                            }
                            StyleGalleryCard("Heading 2", "Heading 2", selectedBlock?.type == BlockType.H2, 13.sp, FontWeight.SemiBold, Color(0xFF1E40AF)) {
                                selectedBlock?.let { onUpdateBlock(it.copy(blockType = BlockType.H2.name, fontSize = 16L, bold = true, textColorHex = "#1E3A8A", fontFamily = DocFontFamily.SANS.name)) }
                            }
                            StyleGalleryCard("Title", "Title", selectedBlock?.type == BlockType.TITLE, 16.sp, FontWeight.Black, Color(0xFF0F172A)) {
                                selectedBlock?.let { onUpdateBlock(it.copy(blockType = BlockType.TITLE.name, fontSize = 26L, bold = true, fontFamily = DocFontFamily.SANS.name)) }
                            }
                        }
                    }

                    // --- EDITING ---
                    RibbonGroup("Editing") {
                        Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                            MiniRibbonRow("Find", Icons.Rounded.Search, onOpenFind)
                            MiniRibbonRow("Replace", Icons.Rounded.FindReplace, onOpenFind)
                            MiniRibbonRow("Select", Icons.Rounded.SelectAll, onSelectAll)
                        }
                    }

                    // --- PDF & SIGN (Acrobat group) ---
                    RibbonGroup("PDF & Sign") {
                        Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            BigRibbonButton("Create PDF", Icons.Rounded.PictureAsPdf, tint = PdfRed, onClick = onExportPdf)
                            BigRibbonButton("Signatures", Icons.Rounded.Draw, tint = WriterBlue, onClick = onInsertSignatureLine)
                        }
                    }

                    // --- VOICE ---
                    RibbonGroup("Voice") {
                        BigRibbonButton("Dictate", Icons.Rounded.Mic, tint = WriterBlue, onClick = onDictate)
                    }

                    // --- EDITOR ---
                    RibbonGroup("Editor") {
                        BigRibbonButton("Editor", Icons.Rounded.Spellcheck, tint = WriterBlue, onClick = onOpenEditor)
                    }

                    // --- ADD-INS ---
                    RibbonGroup("Add-ins", showDivider = false) {
                        BigRibbonButton("Add-ins", Icons.Rounded.Apps, tint = Color(0xFFEA580C), onClick = onOpenAddIns)
                    }
                }

                "Insert" -> {
                    WriterInsertRibbonGroups(
                        dropCapMode = dropCapMode,
                        pageNumberPos = pageNumberPos,
                        onCoverPage = onInsertCoverPage,
                        onBlankPage = onInsertBlankPage,
                        onPageBreak = onInsertPageBreak,
                        onTableDialog = onOpenTableDialog,
                        onQuickTable = onQuickTable,
                        onPickPicture = onPickPicture,
                        onShapes = onInsertShapes,
                        onIcons = onInsertIcons,
                        onModel3D = onInsertModel3D,
                        onSmartArt = onInsertSmartArt,
                        onChart = onInsertChart,
                        onScreenshot = onInsertScreenshot,
                        onOnlineVideo = onInsertOnlineVideo,
                        onHyperlink = onInsertLink,
                        onBookmark = onInsertBookmark,
                        onCrossRef = onInsertCrossRef,
                        onAddComment = onOpenComments,
                        onHeaderPreset = onHeaderPreset,
                        onFooterPreset = onFooterPreset,
                        onOpenHeaderFooterCustom = onOpenHeaderFooter,
                        onChangePageNumber = onChangePageNumber,
                        onTextBox = onInsertTextBox,
                        onQuickParts = onInsertQuickParts,
                        onWordArt = onInsertWordArt,
                        onChangeDropCap = onChangeDropCap,
                        onSignatureLine = onInsertSigLineDual,
                        onDateTime = onInsertDateTime,
                        onObject = onInsertObject,
                        onEquation = onInsertEquation,
                        onSymbol = onInsertSymbol,
                        onESignature = onInsertESignature,
                        onIconPack = onInsertIconPack
                    )
                }

                "Draw" -> {
                    WriterDrawRibbon(
                        state = drawState,
                        onUpdateState = onUpdateDrawState,
                        onUndoStroke = onUndoStroke,
                        onRedoStroke = onRedoStroke,
                        onAddCustomPen = onAddCustomPen,
                        onInkToShape = onInkToShape,
                        onInkToMath = onInkToMath,
                        onInsertDrawingCanvas = onInsertDrawingCanvas,
                        onStartInkReplay = onStartInkReplay,
                        onOpenInkHelp = onOpenInkHelp,
                        onToast = onToast
                    )
                }

                "Design" -> {
                    WriterDesignRibbonGroups(
                        design = designState,
                        layout = layout,
                        onUpdateDesign = onUpdateDesign,
                        onUpdateLayout = onUpdateLayout,
                        onOpenFontPicker = onOpenFontPicker,
                        onOpenCustomWatermark = onOpenCustomWatermark,
                        onOpenPageBorders = onOpenPageBorders,
                        onSetAsDefault = onSetDesignDefault
                    )
                }

                "Layout" -> {
                    WriterLayoutRibbonGroups(
                        layout = layout,
                        adv = advLayout,
                        selectedBlock = selectedBlock,
                        onUpdateLayout = onUpdateLayout,
                        onUpdateAdv = onUpdateAdvLayout,
                        onInsertBreak = onInsertLayoutBreak,
                        onOpenPageSetupDialog = onOpenPageSetupDialog,
                        onOpenParagraphDialog = onOpenParagraphDialog,
                        onBringForward = onBringForward,
                        onSendBackward = onSendBackward,
                        onAlignBlock = onAlignBlock,
                        onGroupBlocks = onGroupBlocks,
                        onToast = onToast
                    )
                }

                "References" -> {
                    WriterReferencesRibbon(
                        state = referencesState,
                        blocks = allBlocks,
                        selectedBlock = selectedBlock,
                        onUpdateState = onUpdateReferences,
                        onInsertOrUpdateToc = onInsertOrUpdateToc,
                        onSetHeadingLevel = onSetHeadingLevel,
                        onInsertFootnote = onInsertFootnote,
                        onInsertEndnote = onInsertEndnote,
                        onNavigateNote = onNavigateNote,
                        onOpenFootnoteSettings = onOpenFootnoteSettings,
                        onOpenAddSource = onOpenAddSource,
                        onOpenManageSources = onOpenManageSources,
                        onInsertInTextCitation = onInsertInTextCitation,
                        onInsertBibliography = onInsertBibliography,
                        onOpenInsertCaption = onOpenInsertCaption,
                        onInsertOrUpdateTableOfFigures = onInsertOrUpdateTableOfFigures,
                        onOpenCrossRef = onInsertCrossRef,
                        onOpenMarkIndex = onOpenMarkIndex,
                        onInsertOrUpdateIndex = onInsertOrUpdateIndex,
                        onOpenMarkAuthority = onOpenMarkAuthority,
                        onInsertOrUpdateToa = onInsertOrUpdateToa,
                        onToast = onToast
                    )
                }

                "Mailings" -> {
                    WriterMailingsRibbon(
                        state = mailingsState,
                        onUpdateState = onUpdateMailings,
                        onOpenEnvelopes = onOpenEnvelopes,
                        onOpenLabels = onOpenLabels,
                        onOpenNewRecipient = onOpenNewRecipient,
                        onPickRecipientCsv = onPickRecipientCsv,
                        onOpenEditRecipients = onOpenEditRecipients,
                        onInsertField = onInsertMergeField,
                        onInsertAddressBlock = onInsertAddressBlock,
                        onOpenGreetingLine = onOpenGreetingLine,
                        onInsertRule = onInsertMergeRule,
                        onOpenMatchFields = onOpenMatchFields,
                        onUpdateLabels = onUpdateLabels,
                        onOpenFindRecipient = onOpenFindRecipient,
                        onCheckErrors = onCheckMergeErrors,
                        onFinishMergeAction = onFinishMergeAction,
                        onMergeToPdf = onMergeToPdf,
                        onToast = onToast
                    )
                }

                "Review" -> {
                    WriterReviewRibbon(
                        state = reviewState,
                        trackChanges = trackChanges,
                        showCommentsPane = showCommentsPane,
                        commentsCount = commentsCount,
                        onUpdateState = onUpdateReviewState,
                        onOpenEditor = onOpenEditor,
                        onOpenSpellingGrammar = onOpenSpellingGrammar,
                        onOpenThesaurus = onOpenThesaurus,
                        onOpenWordCount = onOpenWordCount,
                        onReadAloud = onReadAloud,
                        onCheckAccessibility = onCheckAccessibility,
                        onOpenTranslate = onOpenTranslate,
                        onOpenLanguage = onOpenLanguage,
                        onNewComment = onNewComment,
                        onDeleteComment = onDeleteCommentAction,
                        onNavigateComment = onNavigateComment,
                        onToggleCommentsPane = onToggleCommentsPane,
                        onOpenMarkupOptions = onOpenMarkupOptions,
                        onToggleTrackChanges = onToggleTrackChanges,
                        onAcceptChange = onAcceptChange,
                        onRejectChange = onRejectChange,
                        onNavigateChange = onNavigateChange,
                        onOpenCompare = onOpenCompare,
                        onOpenRestrictEditing = onOpenRestrictEditing,
                        onDeleteAllInk = onDeleteAllInk,
                        onOpenDefinedTerms = onOpenDefinedTerms,
                        onOpenLinkedNotes = onOpenLinkedNotes,
                        onToast = onToast
                    )
                }

                "View" -> {
                    WriterViewRibbon(
                        viewLayout = viewLayout,
                        viewState = viewState,
                        showRuler = showRuler,
                        showOutline = showOutline,
                        docTitle = docTitle,
                        onChangeViewLayout = onChangeViewLayout,
                        onUpdateViewState = onUpdateViewState,
                        onToggleRuler = onToggleRuler,
                        onToggleOutline = onToggleOutline,
                        onOpenZoomDialog = onOpenZoomDialog,
                        onZoomPreset = onZoomPreset,
                        onNewWindow = onNewWindow,
                        onOpenMacros = onOpenMacros,
                        onOpenProperties = onOpenProperties,
                        onSwitchToHome = onSwitchToHome,
                        onToast = onToast
                    )
                }

                "Developer" -> {
                    WriterDeveloperRibbon(
                        state = developerState,
                        reviewState = reviewState,
                        hasSelectedBlock = selectedBlock != null,
                        onUpdateState = onUpdateDeveloperState,
                        onUpdateReviewState = onUpdateReviewState,
                        onOpenVisualBasic = onOpenVisualBasic,
                        onOpenMacros = onOpenMacros,
                        onOpenMacroSecurity = onOpenMacroSecurity,
                        onOpenAddIns = onOpenAddIns,
                        onOpenWordAddIns = onOpenWordAddIns,
                        onOpenComAddIns = onOpenComAddIns,
                        onInsertControl = onInsertDevControl,
                        onOpenControlProperties = onOpenControlProperties,
                        onOpenRestrictEditing = onOpenRestrictEditing,
                        onOpenTemplateDialog = onOpenTemplateDialog,
                        onToast = onToast
                    )
                }

                "Help" -> {
                    RibbonGroup("Support", showDivider = false) {
                        BigRibbonButton("Quick Guide", Icons.Rounded.HelpOutline, tint = WriterBlue, onClick = onOpenHelp)
                    }
                }

                "Acrobat" -> {
                    RibbonGroup("Adobe PDF Tools", showDivider = false) {
                        Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            BigRibbonButton("Create PDF", Icons.Rounded.PictureAsPdf, tint = PdfRed, onClick = onExportPdf)
                            BigRibbonButton("Signatures", Icons.Rounded.Draw, tint = WriterBlue, onClick = onInsertSignatureLine)
                            BigRibbonButton("Stamp Draft", Icons.Rounded.AutoAwesome, tint = Color(0xFFD97706)) { onApplyStamp("DRAFT") }
                            BigRibbonButton("Stamp Final", Icons.Rounded.AutoAwesome, tint = Color(0xFF059669)) { onApplyStamp("FINAL") }
                        }
                    }
                }
            }
            }
            Box(
                modifier = Modifier
                    .align(Alignment.BottomEnd)
                    .padding(end = 6.dp, bottom = 4.dp)
            ) {
                Icon(
                    imageVector = Icons.Rounded.KeyboardArrowDown,
                    contentDescription = "Ribbon Display Options",
                    tint = chrome.textMuted,
                    modifier = Modifier
                        .size(18.dp)
                        .clickable { showCornerDisplayMenu = true }
                        .testTag("ribbon_corner_display_btn")
                )
                DropdownMenu(expanded = showCornerDisplayMenu, onDismissRequest = { showCornerDisplayMenu = false }) {
                    RibbonDisplayMode.entries.forEach { mode ->
                        DropdownMenuItem(
                            text = { Text(if (ribbonDisplayMode == mode) "✓ ${mode.label}" else "   ${mode.label}") },
                            onClick = {
                                showCornerDisplayMenu = false
                                onSelectRibbonMode(mode)
                            }
                        )
                    }
                    HorizontalDivider()
                    DropdownMenuItem(
                        text = { Text("Collapse Ribbon") },
                        onClick = {
                            showCornerDisplayMenu = false
                            onCollapseRibbonNow()
                        }
                    )
                }
            }
        }
    }
    }
}

@Composable
private fun RibbonGroup(label: String, showDivider: Boolean = true, content: @Composable () -> Unit) {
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
            VerticalDivider(modifier = Modifier.fillMaxHeight(0.82f), color = chrome.border)
        }
    }
}

@Composable
private fun BigRibbonButton(
    label: String,
    icon: ImageVector,
    tint: Color = MaterialTheme.colorScheme.onSurfaceVariant,
    onClick: () -> Unit
) {
    Column(
        modifier = Modifier
            .minimumInteractiveComponentSize()
            .clip(RoundedCornerShape(8.dp))
            .clickable(onClick = onClick)
            .padding(horizontal = 8.dp, vertical = 4.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center
    ) {
        Icon(icon, contentDescription = label, tint = tint, modifier = Modifier.size(22.dp))
        Spacer(modifier = Modifier.height(2.dp))
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall.copy(fontSize = 9.sp),
            color = MaterialTheme.colorScheme.onSurface,
            maxLines = 2
        )
    }
}

@Composable
private fun MiniRibbonRow(label: String, icon: ImageVector, onClick: () -> Unit) {
    Row(
        modifier = Modifier
            .clip(RoundedCornerShape(4.dp))
            .clickable(onClick = onClick)
            .padding(horizontal = 6.dp, vertical = 2.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(5.dp)
    ) {
        Icon(icon, contentDescription = label, tint = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.size(14.dp))
        Text(label, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurface)
    }
}

@Composable
private fun TinyIconBtn(
    icon: ImageVector,
    desc: String,
    onClick: () -> Unit,
    tint: Color = MaterialTheme.colorScheme.onSurfaceVariant
) {
    Box(
        modifier = Modifier
            .minimumInteractiveComponentSize()
            .size(28.dp)
            .clip(RoundedCornerShape(6.dp))
            .clickable(onClick = onClick),
        contentAlignment = Alignment.Center
    ) {
        Icon(icon, contentDescription = desc, tint = tint, modifier = Modifier.size(16.dp))
    }
}

@Composable
private fun IconToggleBtn(icon: ImageVector, desc: String, active: Boolean, onClick: () -> Unit) {
    Box(
        modifier = Modifier
            .minimumInteractiveComponentSize()
            .size(28.dp)
            .clip(RoundedCornerShape(6.dp))
            .background(if (active) WriterBlue.copy(alpha = 0.16f) else Color.Transparent)
            .clickable(onClick = onClick),
        contentAlignment = Alignment.Center
    ) {
        Icon(icon, contentDescription = desc, tint = if (active) WriterBlue else MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.size(16.dp))
    }
}

@Composable
private fun TextToolBtn(label: String, desc: String, onClick: () -> Unit) {
    Box(
        modifier = Modifier
            .minimumInteractiveComponentSize()
            .height(28.dp)
            .clip(RoundedCornerShape(6.dp))
            .clickable(onClick = onClick)
            .padding(horizontal = 6.dp),
        contentAlignment = Alignment.Center
    ) {
        Text(label, style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurface)
    }
}

@Composable
private fun TextToggleBtn(label: String, desc: String, active: Boolean, onClick: () -> Unit) {
    Box(
        modifier = Modifier
            .minimumInteractiveComponentSize()
            .size(28.dp)
            .clip(RoundedCornerShape(6.dp))
            .background(if (active) WriterBlue.copy(alpha = 0.16f) else Color.Transparent)
            .clickable(onClick = onClick),
        contentAlignment = Alignment.Center
    ) {
        Text(label, style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold), color = if (active) WriterBlue else MaterialTheme.colorScheme.onSurfaceVariant)
    }
}

@Composable
private fun DropdownPill(label: String, width: androidx.compose.ui.unit.Dp, onClick: () -> Unit) {
    val chrome = LocalOfficeChromeColors.current
    Row(
        modifier = Modifier
            .width(width)
            .height(28.dp)
            .clip(RoundedCornerShape(5.dp))
            .background(MaterialTheme.colorScheme.surface)
            .border(1.dp, chrome.border, RoundedCornerShape(5.dp))
            .clickable(onClick = onClick)
            .padding(horizontal = 6.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Text(label, style = MaterialTheme.typography.labelSmall, maxLines = 1)
        Icon(Icons.Rounded.KeyboardArrowDown, contentDescription = null, modifier = Modifier.size(12.dp))
    }
}

@Composable
private fun StyleGalleryCard(
    label: String,
    sample: String,
    selected: Boolean,
    fontSize: androidx.compose.ui.unit.TextUnit,
    weight: FontWeight,
    color: Color,
    onClick: () -> Unit
) {
    val chrome = LocalOfficeChromeColors.current
    Surface(
        shape = RoundedCornerShape(6.dp),
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(if (selected) 1.5.dp else 1.dp, if (selected) WriterBlue else chrome.border),
        modifier = Modifier
            .width(80.dp)
            .height(54.dp)
            .clickable(onClick = onClick)
    ) {
        Column(
            modifier = Modifier.padding(4.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center
        ) {
            Text(sample, fontSize = fontSize, fontWeight = weight, color = color, fontFamily = SourceSerifFontFamily, maxLines = 1)
            Text(label, style = MaterialTheme.typography.labelSmall.copy(fontSize = 8.sp), color = chrome.textMuted, maxLines = 1)
        }
    }
}
