package com.example.ui.writer

import android.app.Activity
import android.content.ActivityNotFoundException
import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.content.Intent
import android.speech.RecognizerIntent
import android.speech.tts.TextToSpeech
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.calculateZoom
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.PaddingValues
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
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.ArrowDownward
import androidx.compose.material.icons.rounded.ArrowUpward
import androidx.compose.material.icons.rounded.Brush
import androidx.compose.material.icons.rounded.CheckBox
import androidx.compose.material.icons.rounded.CheckBoxOutlineBlank
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.TextButton
import androidx.compose.material3.VerticalDivider
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.PointerEventPass
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import androidx.compose.ui.platform.testTag
import kotlin.math.roundToLong
import androidx.compose.ui.text.TextRange
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.TextFieldValue
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.text.style.BaselineShift
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlinx.coroutines.launch
import com.example.data.BlockType
import com.example.data.DocComment
import com.example.data.DocFontFamily
import com.example.data.DocumentExporter
import com.example.data.OfficeDocument
import com.example.data.OfficeDocumentFormat
import com.example.data.OfficeFormatEngine
import com.example.data.TabletFileAccess
import com.example.data.TabletFileEntry
import com.example.data.TabletFileLinkStore
import com.example.data.TabletLinkedFile
import com.example.data.TextAlignMode
import com.example.data.WriterBlock
import com.example.ui.components.CommentsInspectorPane
import com.example.ui.components.OfficeStatusBar
import com.example.ui.theme.InterFontFamily
import com.example.ui.theme.JetBrainsMonoFontFamily
import com.example.ui.theme.LocalOfficeChromeColors
import com.example.ui.theme.PaperInk
import com.example.ui.theme.PaperWhite
import com.example.ui.theme.SourceSerifFontFamily
import com.example.ui.theme.WriterBlue
import com.example.ui.theme.parseHexColor
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

internal data class CopiedBlockStyle(
    val bold: Boolean,
    val italic: Boolean,
    val underline: Boolean,
    val strikethrough: Boolean,
    val fontSize: Long,
    val fontFamily: String,
    val textColorHex: String,
    val highlightHex: String,
    val align: String
)

@Composable
fun WriterEditorScreen(
    doc: OfficeDocument,
    blocks: List<WriterBlock>,
    comments: List<DocComment>,
    isSaving: Boolean,
    autoSave: Boolean,
    showRulerDefault: Boolean,
    ribbonCompact: Boolean,
    onToggleAutoSave: (Boolean) -> Unit,
    onRenameDoc: (String) -> Unit,
    onNewBlankDoc: () -> Unit,
    onSaveBlock: (WriterBlock, Boolean) -> Unit,
    onAddBlock: (BlockType, String) -> Unit,
    onDeleteBlock: (String) -> Unit,
    onMoveBlock: (WriterBlock, Boolean) -> Unit,
    onUndo: () -> Unit,
    onRedo: () -> Unit,
    onFindReplace: (String, String) -> Int,
    onZoomChange: (Long) -> Unit,
    onThemeChange: (String) -> Unit,
    onUpdatePageCount: (Long) -> Unit,
    onAddComment: (String, String) -> Unit,
    onToggleCommentResolved: (DocComment) -> Unit,
    onDeleteComment: (String) -> Unit,
    onToast: (String) -> Unit,
    onOpenTabletFile: () -> Unit = {},
    onDirtyStateChanged: (Boolean) -> Unit = {},
    pendingExitAction: (() -> Unit)? = null,
    onClearPendingExit: () -> Unit = {}
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val chrome = LocalOfficeChromeColors.current

    val layout = remember(doc.themeId) { WriterLayoutConfig.decode(doc.themeId) }

    var selectedTab by remember { mutableStateOf("Home") }
    var selectedBlockId by remember(doc.id) { mutableStateOf<String?>(null) }
    var editMode by remember { mutableStateOf(WriterEditMode.EDITING) }
    var viewLayout by remember { mutableStateOf(WriterViewLayout.PRINT_LAYOUT) }

    val dlg = remember(doc.id) { WriterDialogFlags() }
    with(dlg) {
    var showRuler by remember(showRulerDefault) { mutableStateOf(showRulerDefault) }
    var designState by remember(doc.id) { mutableStateOf(WriterDesignDefaultsStore.loadDefault(context)) }
    var lineSpacing by remember(doc.id) { mutableFloatStateOf(designState.spacing.lineMult) }
    var advLayout by remember(doc.id) { mutableStateOf(WriterAdvancedLayoutState()) }

    // References tab state (sources persisted per document)
    var referencesState by remember(doc.id) {
        mutableStateOf(
            WriterReferencesState(
                sources = ReferenceSourcesStore.load(context, doc.id)
            )
        )
    }
    // Ribbon display mode (Always Show Ribbon vs Show Tabs Only)
    var ribbonDisplayMode by remember(context) { mutableStateOf(RibbonDisplayStore.load(context)) }
    var ribbonExpanded by remember { mutableStateOf(ribbonDisplayMode == RibbonDisplayMode.ALWAYS_SHOW) }

    // Mailings tab state
    var mailingsState by remember(doc.id) { mutableStateOf(WriterMailingsState()) }

    // Review tab state
    var reviewState by remember(doc.id) { mutableStateOf(WriterReviewState()) }
    var linkedNotes by remember(doc.id) { mutableStateOf(LinkedNotesStore.load(context, doc.id)) }

    // View tab state
    var viewState by remember(doc.id) { mutableStateOf(WriterViewState()) }
    var macrosList by remember(context) { mutableStateOf(WriterMacrosStore.loadAll(context)) }

    // Developer tab state
    var developerState by remember(doc.id) { mutableStateOf(WriterDeveloperState()) }

    // Draw tab state (strokes persisted per document)
    var drawState by remember(doc.id) {
        mutableStateOf(WriterDrawState(strokes = InkStrokesStore.load(context, doc.id)))
    }

    // Linked tablet file for direct editing & save-in-place preserving original format
    var linkedTabletFile by remember(doc.id) { mutableStateOf(TabletFileLinkStore.getLink(context, doc.id)) }
    var isSyncingTabletFile by remember(doc.id) { mutableStateOf(false) }
    var tabletFileSavedOnce by remember(doc.id) { mutableStateOf(false) }
    var savedContentSignature by remember(doc.id) { mutableStateOf<String?>(null) }
    var pendingAfterSaveAction by remember(doc.id) { mutableStateOf<(() -> Unit)?>(null) }

    val savedHeaderFooter = remember(doc.id) { TabletFileLinkStore.getHeaderFooter(context, doc.id) }
    var headerText by remember(doc.id) { mutableStateOf(savedHeaderFooter.first) }
    var footerText by remember(doc.id) { mutableStateOf(savedHeaderFooter.second) }
    var pageNumberPos by remember(doc.id) {
        mutableStateOf(PageNumberPosition.HIDDEN)
    }
    var dropCapMode by remember(doc.id) { mutableStateOf(DropCapMode.NONE) }

    var clipboardText by remember { mutableStateOf("") }
    var copiedStyle by remember { mutableStateOf<CopiedBlockStyle?>(null) }
    var subscriptActive by remember { mutableStateOf(false) }
    var superscriptActive by remember { mutableStateOf(false) }
    val blockBorders = remember(doc.id) { mutableStateMapOf<String, WriterBorderMode>() }

    // Real text selection & Select All state (supports partial copy/cut/paste/case + full-doc formatting)
    var selectAllRevision by remember(doc.id) { mutableIntStateOf(0) }
    var selectAllActive by remember(doc.id) { mutableStateOf(false) }
    var activeSelectionBlockId by remember(doc.id) { mutableStateOf<String?>(null) }
    var activeSelectionRange by remember(doc.id) { mutableStateOf(TextRange.Zero) }
    var activeSelectionText by remember(doc.id) { mutableStateOf("") }
    var currentTotalPages by remember(doc.id) { mutableIntStateOf(doc.pageCount.toInt().coerceAtLeast(1)) }
    val canvasFocusRequester = remember(doc.id) { FocusRequester() }

    // Tablet fonts state
    var docDefaultFontId by remember(doc.id) { mutableStateOf(TabletFontManager.getDocDefaultFontId(context, doc.id)) }
    val blockFontOverrides = remember(doc.id) { mutableStateMapOf<String, String>() }
    var fontRefreshNonce by remember { mutableIntStateOf(0) }

    // Preload tablet system fonts once in background so names & previews are ready
    LaunchedEffect(context) {
        TabletFontManager.loadAllFonts(context)
        fontRefreshNonce++
    }

    // Find/replace query inputs
    var findQuery by remember { mutableStateOf("") }
    var replaceQuery by remember { mutableStateOf("") }

    val sortedBlocks = remember(blocks) { blocks.sortedBy { it.order } }
    val currentContentSignature = remember(sortedBlocks, headerText, footerText, doc.themeId) {
        buildString {
            append(doc.themeId).append('|').append(headerText).append('|').append(footerText).append('|')
            sortedBlocks.forEach { b ->
                append(b.id).append(':').append(b.blockType).append(':').append(b.bold).append(':')
                    .append(b.italic).append(':').append(b.underline).append(':').append(b.strikethrough).append(':')
                    .append(b.fontSize).append(':').append(b.fontFamily).append(':').append(b.align).append(':')
                    .append(b.textColorHex).append(':').append(b.highlightHex).append(':').append(b.text).append(';')
            }
        }
    }
    LaunchedEffect(doc.id, currentContentSignature, sortedBlocks.size) {
        if (sortedBlocks.isNotEmpty() && savedContentSignature == null) {
            savedContentSignature = currentContentSignature
        }
        val dirty = savedContentSignature != null && currentContentSignature != savedContentSignature
        onDirtyStateChanged(dirty)
    }
    DisposableEffect(doc.id) {
        onDispose { onDirtyStateChanged(false) }
    }
    // Auto-focus cursor on a freshly created blank Word page
    LaunchedEffect(doc.id) {
        if (sortedBlocks.size == 1 && sortedBlocks.first().text.isBlank()) {
            selectedBlockId = sortedBlocks.first().id
            kotlinx.coroutines.delay(180)
            runCatching { canvasFocusRequester.requestFocus() }
        }
    }
    val selectedBlock = sortedBlocks.firstOrNull { it.id == selectedBlockId } ?: sortedBlocks.firstOrNull()
    val activeBlockFontId = selectedBlock?.let {
        blockFontOverrides[it.id] ?: TabletFontManager.getBlockFontId(context, it.id) ?: docDefaultFontId
    } ?: docDefaultFontId
    val activeFontName = remember(activeBlockFontId, selectedBlock?.fontFamily, fontRefreshNonce) {
        TabletFontManager.getDisplayName(activeBlockFontId, selectedBlock?.family ?: DocFontFamily.SANS)
    }
    val activeAccentColor = if (designState.palette != WriterColorPalette.CLASSIC) designState.palette.accentColor else layout.themeAccent
    val activeWatermark = designState.customWatermark.ifBlank { layout.watermark.display }
    val paperBgColor = parseHexColor(designState.pageColorHex, PaperWhite)
    val isDarkPaper = designState.isDarkPaper
    val effectiveLineSpacing = lineSpacing.coerceAtLeast(0.95f)

    val wordCount = remember(sortedBlocks) {
        sortedBlocks.sumOf { b -> b.text.trim().split(Regex("\\s+")).count { it.isNotBlank() } }
    }
    val charCount = remember(sortedBlocks) { sortedBlocks.sumOf { it.text.length } }
    val openCommentsCount = remember(comments) { comments.count { !it.resolved } }
    var liveZoomPercent by remember(doc.id) { mutableFloatStateOf(doc.zoomPercent.toFloat().coerceIn(50f, 250f)) }
    var isPinchingZoom by remember { mutableStateOf(false) }
    var showZoomHud by remember { mutableStateOf(false) }
    val horizontalDeskScroll = rememberScrollState()
    LaunchedEffect(doc.zoomPercent) {
        if (!isPinchingZoom) {
            liveZoomPercent = doc.zoomPercent.toFloat().coerceIn(50f, 250f)
        }
    }
    LaunchedEffect(isPinchingZoom, liveZoomPercent) {
        if (isPinchingZoom) {
            showZoomHud = true
        } else if (showZoomHud) {
            kotlinx.coroutines.delay(1100)
            showZoomHud = false
        }
    }
    val zoomScale = (liveZoomPercent / 100f).coerceIn(0.50f, 2.50f)

    // Real Android TextToSpeech for Read Aloud
    var ttsEngine by remember { mutableStateOf<TextToSpeech?>(null) }
    var ttsReady by remember { mutableStateOf(false) }
    DisposableEffect(context) {
        var instance: TextToSpeech? = null
        instance = TextToSpeech(context) { status ->
            if (status == TextToSpeech.SUCCESS) {
                instance?.language = Locale.getDefault()
                ttsReady = true
            }
        }
        ttsEngine = instance
        onDispose {
            instance?.stop()
            instance?.shutdown()
            ttsReady = false
            ttsEngine = null
        }
    }

    // Real Android SpeechRecognizer launcher for Dictate
    val dictateLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.StartActivityForResult()
    ) { result ->
        if (result.resultCode == Activity.RESULT_OK) {
            val matches = result.data?.getStringArrayListExtra(RecognizerIntent.EXTRA_RESULTS)
            val spoken = matches?.firstOrNull()?.trim().orEmpty()
            if (spoken.isNotEmpty()) {
                val target = selectedBlock
                if (target != null && target.type != BlockType.DIVIDER) {
                    val joined = if (target.text.isBlank()) spoken else "${target.text.trimEnd()} $spoken"
                    onSaveBlock(target.copy(text = joined), true)
                } else {
                    onAddBlock(BlockType.PARAGRAPH, spoken)
                }
                onToast("Dictated text added")
            }
        }
    }

    // Zero-permission Android Photo Picker for Pictures & Screenshots
    val photoPickerLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia()
    ) { uri ->
        if (uri != null) {
            runCatching {
                context.contentResolver.takePersistableUriPermission(
                    uri,
                    Intent.FLAG_GRANT_READ_URI_PERMISSION
                )
            }
            onAddBlock(BlockType.PARAGRAPH, RichBlockCodec.picture(uri.toString(), pendingImageCaption))
            onToast("$pendingImageCaption inserted")
        }
    }

    // Zero-permission SAF OpenMultipleDocuments launcher for importing one or multiple .ttf/.otf fonts
    val fontImportLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenMultipleDocuments()
    ) { uris ->
        if (uris.isNotEmpty()) {
            scope.launch {
                val imported = mutableListOf<TabletFontEntry>()
                var failed = 0
                uris.forEach { uri ->
                    TabletFontManager.importFontFromUri(context, uri)
                        .onSuccess { imported += it }
                        .onFailure { failed++ }
                }
                if (imported.isNotEmpty()) {
                    fontRefreshNonce++
                    val primary = imported.first()
                    selectedBlock?.let { blk ->
                        TabletFontManager.setBlockFontId(context, blk.id, primary.id)
                        blockFontOverrides[blk.id] = primary.id
                        onSaveBlock(blk.copy(fontFamily = primary.fallbackFamily.name), true)
                    }
                    val msg = buildString {
                        if (imported.size == 1) append("Imported font: ${primary.displayName}")
                        else append("Imported ${imported.size} fonts (active: ${primary.displayName})")
                        if (failed > 0) append(" • $failed skipped")
                    }
                    onToast(msg)
                } else {
                    onToast("No valid .ttf/.otf font files were selected")
                }
            }
        }
    }

    // Zero-permission SAF OpenDocument launcher for embedding text snippets via Insert → Object
    val objectFileLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument()
    ) { uri ->
        if (uri != null) {
            runCatching {
                val text = context.contentResolver.openInputStream(uri)?.bufferedReader()?.use { it.readText().take(900) }.orEmpty()
                val title = uri.lastPathSegment?.substringAfterLast("/") ?: "Embedded File"
                onAddBlock(BlockType.PARAGRAPH, RichBlockCodec.embedObject("FILE", title, text.ifBlank { "(Empty file)" }))
                onToast("Embedded $title")
            }.onFailure { onToast("Could not read file") }
        }
    }

    var pendingSaveFormat by remember { mutableStateOf<OfficeDocumentFormat?>(null) }
    val saveAsTabletLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.CreateDocument("*/*")
    ) { uri ->
        val fmt = pendingSaveFormat
        pendingSaveFormat = null
        if (uri != null && fmt != null) {
            val writable = TabletFileLinkStore.takeReadWritePermission(context, uri)
            scope.launch {
                TabletFileLinkStore.saveHeaderFooter(context, doc.id, headerText, footerText)
                OfficeFormatEngine.exportWriterDocument(
                    context = context,
                    format = fmt,
                    doc = doc,
                    blocks = sortedBlocks,
                    targetUri = uri,
                    headerText = headerText,
                    footerText = footerText
                )
                    .onSuccess {
                        val inspected = TabletFileAccess.inspectUri(context, uri)
                        val entry = inspected.copy(
                            name = inspected.name.ifBlank { "${doc.title}.${fmt.extension}" },
                            mimeType = fmt.mimeType
                        )
                        val link = TabletFileLinkStore.linkDocument(context, doc.id, entry, writable = writable)
                        linkedTabletFile = TabletFileLinkStore.markSaved(context, doc.id) ?: link
                        tabletFileSavedOnce = true
                        savedContentSignature = currentContentSignature
                        onDirtyStateChanged(false)
                        onToast("Saved & linked ${entry.name} (${fmt.extLabel})")
                        val nextAction = pendingAfterSaveAction
                        pendingAfterSaveAction = null
                        onClearPendingExit()
                        nextAction?.invoke()
                    }
                    .onFailure {
                        pendingAfterSaveAction = null
                        onToast("Save failed: ${it.localizedMessage}")
                    }
            }
        } else {
            pendingAfterSaveAction = null
        }
    }

    // Zero-permission SAF CSV/TXT picker for Mailings → Select Recipients → Use an Existing List
    val recipientCsvLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument()
    ) { uri ->
        if (uri != null) {
            runCatching {
                val raw = context.contentResolver.openInputStream(uri)?.bufferedReader()?.use { it.readText() }.orEmpty()
                val parsed = MailingsMergeEngine.parseCsv(raw)
                if (parsed.isEmpty()) {
                    onToast("No recipients found in selected file")
                } else {
                    mailingsState = mailingsState.copy(recipients = parsed, activeRecordIndex = 0)
                    onToast("Loaded ${parsed.size} recipient(s) from tablet file")
                }
            }.onFailure { onToast("Could not read recipient list: ${it.localizedMessage}") }
        }
    }

    val exportPdf: () -> Unit = {
        DocumentExporter.exportWriterAsPdf(context, doc, sortedBlocks)
            .onSuccess { onToast("Exported ${it.name} (${layout.paperSize.label})") }
            .onFailure { onToast("Export failed: ${it.localizedMessage}") }
    }

    val sharePlainText: () -> Unit = {
        val body = buildString {
            appendLine(doc.title)
            appendLine()
            sortedBlocks.forEach { b ->
                val summary = RichBlockCodec.extractPlainSummary(b.text)
                if (summary.isNotBlank()) appendLine(summary)
            }
        }
        val intent = Intent(Intent.ACTION_SEND).apply {
            type = "text/plain"
            putExtra(Intent.EXTRA_SUBJECT, doc.title)
            putExtra(Intent.EXTRA_TEXT, body)
        }
        try {
            context.startActivity(Intent.createChooser(intent, "Share ${doc.title}"))
        } catch (_: ActivityNotFoundException) {
            onToast("No share target available")
        }
    }

    val triggerDictate: () -> Unit = {
        val intent = Intent(RecognizerIntent.ACTION_RECOGNIZE_SPEECH).apply {
            putExtra(RecognizerIntent.EXTRA_LANGUAGE_MODEL, RecognizerIntent.LANGUAGE_MODEL_FREE_FORM)
            putExtra(RecognizerIntent.EXTRA_PROMPT, "Speak to dictate into ${doc.title}")
        }
        try {
            dictateLauncher.launch(intent)
        } catch (_: ActivityNotFoundException) {
            onToast("Speech dictation service not installed on this device")
        }
    }

    val triggerReadAloud: () -> Unit = {
        if (reviewState.isReadingAloud) {
            ttsEngine?.stop()
            reviewState = reviewState.copy(isReadingAloud = false)
            onToast("Stopped Read Aloud")
        } else {
            val fullText = sortedBlocks.joinToString(". ") { it.text }.trim()
            if (fullText.isBlank()) {
                onToast("Document is empty")
            } else if (ttsReady && ttsEngine != null) {
                ttsEngine?.speak(fullText.take(3500), TextToSpeech.QUEUE_FLUSH, null, "writer_read_aloud")
                reviewState = reviewState.copy(isReadingAloud = true)
                onToast("Reading document aloud…")
            } else {
                onToast("Text-to-Speech initializing, please try again")
            }
        }
    }

    val insertSignatureLine: () -> Unit = {
        val dateStr = SimpleDateFormat("yyyy-MM-dd", Locale.US).format(Date())
        onAddBlock(BlockType.CALLOUT, "Authorized Signature: ______________________   Date: $dateStr")
        onToast("Signature line inserted")
    }

    val insertToc: () -> Unit = {
        val headings = sortedBlocks.filter {
            it.type in listOf(BlockType.TITLE, BlockType.H1, BlockType.H2, BlockType.H3)
        }
        val tocBody = if (headings.isEmpty()) {
            "Table of Contents\n(Add Heading 1 / Heading 2 blocks to populate)"
        } else {
            buildString {
                appendLine("Table of Contents")
                headings.forEachIndexed { idx, h ->
                    val prefix = when (h.type) {
                        BlockType.H2 -> "   "
                        BlockType.H3 -> "      "
                        else -> ""
                    }
                    appendLine("$prefix${idx + 1}. ${h.text.ifBlank { h.type.label }}")
                }
            }.trimEnd()
        }
        onAddBlock(BlockType.CALLOUT, tocBody)
        onToast("Table of Contents inserted")
    }

    val sortParagraphs: () -> Unit = {
        val sortable = sortedBlocks.filter { it.type in listOf(BlockType.PARAGRAPH, BlockType.BULLET, BlockType.NUMBERED, BlockType.CHECKLIST) }
        if (sortable.size < 2) {
            onToast("Add at least two paragraphs or list items to sort")
        } else {
            val orderedTexts = sortable.map { it.text }.sortedBy { it.lowercase(Locale.getDefault()) }
            sortable.forEachIndexed { idx, block ->
                if (block.text != orderedTexts[idx]) {
                    onSaveBlock(block.copy(text = orderedTexts[idx]), true)
                }
            }
            onToast("Paragraphs sorted A–Z")
        }
    }

    val handleSelectBlock: (WriterBlock) -> Unit = { block ->
        val painter = copiedStyle
        if (painter != null && block.id != selectedBlockId) {
            onSaveBlock(
                block.copy(
                    bold = painter.bold,
                    italic = painter.italic,
                    underline = painter.underline,
                    strikethrough = painter.strikethrough,
                    fontSize = painter.fontSize,
                    fontFamily = painter.fontFamily,
                    textColorHex = painter.textColorHex,
                    highlightHex = painter.highlightHex,
                    align = painter.align
                ),
                true
            )
            copiedStyle = null
            onToast("Format applied")
        }
        selectedBlockId = block.id
        if (selectAllActive) selectAllActive = false
    }

    val applyBlockUpdate: (WriterBlock) -> Unit = { updated ->
        val orig = selectedBlock
        if (selectAllActive && orig != null && updated.text == orig.text) {
            sortedBlocks.filterNot { RichBlockCodec.isRichMarker(it.text) || it.type == BlockType.DIVIDER }.forEach { b ->
                onSaveBlock(
                    b.copy(
                        bold = if (updated.bold != orig.bold) updated.bold else b.bold,
                        italic = if (updated.italic != orig.italic) updated.italic else b.italic,
                        underline = if (updated.underline != orig.underline) updated.underline else b.underline,
                        strikethrough = if (updated.strikethrough != orig.strikethrough) updated.strikethrough else b.strikethrough,
                        fontSize = if (updated.fontSize != orig.fontSize) updated.fontSize else b.fontSize,
                        fontFamily = if (updated.fontFamily != orig.fontFamily) updated.fontFamily else b.fontFamily,
                        textColorHex = if (updated.textColorHex != orig.textColorHex) updated.textColorHex else b.textColorHex,
                        highlightHex = if (updated.highlightHex != orig.highlightHex) updated.highlightHex else b.highlightHex,
                        align = if (updated.align != orig.align) updated.align else b.align,
                        blockType = if (updated.blockType != orig.blockType) updated.blockType else b.blockType
                    ),
                    true
                )
            }
        } else if (
            orig != null &&
            activeSelectionBlockId == orig.id &&
            !activeSelectionRange.collapsed &&
            updated.text != orig.text &&
            updated.text.equals(orig.text, ignoreCase = true)
        ) {
            // Change Case applied to partial highlighted text selection only
            val s = activeSelectionRange.min.coerceIn(0, orig.text.length)
            val e = activeSelectionRange.max.coerceIn(s, orig.text.length)
            val transformedSlice = updated.text.substring(s, e)
            val merged = orig.text.replaceRange(s, e, transformedSlice)
            onSaveBlock(updated.copy(text = merged), true)
        } else {
            onSaveBlock(updated, true)
        }
    }

    val replaceActiveSelection: (String) -> Boolean = { replacement ->
        val selId = activeSelectionBlockId
        val selRange = activeSelectionRange
        if (selectAllActive) {
            val editable = sortedBlocks.filterNot { RichBlockCodec.isRichMarker(it.text) || it.type == BlockType.DIVIDER }
            if (editable.isNotEmpty()) {
                onSaveBlock(editable.first().copy(text = replacement), true)
                editable.drop(1).forEach { onDeleteBlock(it.id) }
            }
            selectAllActive = false
            activeSelectionRange = TextRange.Zero
            activeSelectionText = ""
            true
        } else if (selId != null && !selRange.collapsed) {
            val blk = sortedBlocks.firstOrNull { it.id == selId }
            if (blk != null) {
                val s = selRange.min.coerceIn(0, blk.text.length)
                val e = selRange.max.coerceIn(s, blk.text.length)
                onSaveBlock(blk.copy(text = blk.text.replaceRange(s, e, replacement)), true)
                activeSelectionRange = TextRange.Zero
                activeSelectionText = ""
                true
            } else false
        } else false
    }

    val updateLayout: (WriterLayoutConfig) -> Unit = { next ->
        onThemeChange(next.encode())
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(chrome.canvas)
    ) {
        // 1. Top Quick Access Bar
        WordQuickAccessBar(
            docTitle = doc.title,
            autoSave = autoSave,
            onToggleAutoSave = onToggleAutoSave,
            onSaveClick = {
                selectedBlock?.let { onSaveBlock(it, false) }
                onToast(if (autoSave) "Synced to cloud" else "Document saved")
            },
            onUndo = onUndo,
            onRedo = onRedo,
            onTitleClick = { showFileDialog = true },
            onSearchClick = { showSearchDialog = true }
        )

        // 2. 12-Tab Strip + Right Action Pills (Comments | Editing | Share | Ribbon Display Options)
        WordRibbonTabStrip(
            selectedTab = selectedTab,
            editMode = editMode,
            openCommentsCount = openCommentsCount,
            ribbonDisplayMode = ribbonDisplayMode,
            ribbonExpanded = ribbonExpanded,
            onSelectTab = { tab ->
                if (tab == "File") {
                    showFileDialog = true
                } else {
                    if (ribbonDisplayMode == RibbonDisplayMode.SHOW_TABS_ONLY) {
                        ribbonExpanded = if (selectedTab == tab) !ribbonExpanded else true
                    } else {
                        ribbonExpanded = true
                    }
                    selectedTab = tab
                    if (viewLayout == WriterViewLayout.FOCUS_MODE) {
                        viewLayout = WriterViewLayout.PRINT_LAYOUT
                    }
                }
            },
            onToggleComments = { showComments = !showComments },
            onChangeEditMode = { mode ->
                editMode = mode
                if (mode == WriterEditMode.REVIEWING) showComments = true
                onToast("${mode.label} mode enabled")
            },
            onShareClick = sharePlainText,
            onSelectRibbonMode = { mode ->
                ribbonDisplayMode = mode
                RibbonDisplayStore.save(context, mode)
                ribbonExpanded = (mode == RibbonDisplayMode.ALWAYS_SHOW)
                onToast("Ribbon: ${mode.label}")
            }
        )

        // 3. Grouped Ribbon Deck (hidden in Focus mode or collapsed in Show Tabs Only)
        val ribbonActions = WriterRibbonActions(
            context = context,
            doc = doc,
            sortedBlocks = sortedBlocks,
            selectedBlock = selectedBlock,
            comments = comments,
            layout = layout,
            dlg = dlg,
            getDesignState = { designState },
            setDesignState = { designState = it },
            setLineSpacing = { lineSpacing = it },
            getAdvLayout = { advLayout },
            setAdvLayout = { advLayout = it },
            getReferencesState = { referencesState },
            setReferencesState = { referencesState = it },
            getMailingsState = { mailingsState },
            getReviewState = { reviewState },
            setReviewState = { reviewState = it },
            getDeveloperState = { developerState },
            setDeveloperState = { developerState = it },
            getClipboardText = { clipboardText },
            setClipboardText = { clipboardText = it },
            getCopiedStyle = { copiedStyle },
            setCopiedStyle = { copiedStyle = it },
            getSubscript = { subscriptActive },
            setSubscript = { subscriptActive = it },
            getSuperscript = { superscriptActive },
            setSuperscript = { superscriptActive = it },
            getHeaderText = { headerText },
            setHeaderText = {
                headerText = it
                TabletFileLinkStore.saveHeaderFooter(context, doc.id, it, footerText)
            },
            setFooterText = {
                footerText = it
                TabletFileLinkStore.saveHeaderFooter(context, doc.id, headerText, it)
            },
            setPageNumberPos = { pageNumberPos = it },
            setDropCapMode = { dropCapMode = it },
            setSelectedBlockId = { selectedBlockId = it },
            setBlockBorder = { id, mode -> blockBorders[id] = mode },
            setRibbonMode = { ribbonDisplayMode = it },
            setRibbonExpanded = { ribbonExpanded = it },
            getActiveSelectionText = {
                if (selectAllActive) sortedBlocks.filterNot { RichBlockCodec.isRichMarker(it.text) }.joinToString("\n") { it.text }
                else activeSelectionText
            },
            onReplaceActiveSelection = replaceActiveSelection,
            onTriggerSelectAll = {
                selectAllActive = true
                selectAllRevision++
                runCatching { canvasFocusRequester.requestFocus() }
            },
            onSaveBlock = onSaveBlock,
            onAddBlock = onAddBlock,
            onDeleteBlock = onDeleteBlock,
            onMoveBlock = onMoveBlock,
            onUpdatePageCount = onUpdatePageCount,
            onDeleteComment = onDeleteComment,
            onUpdateLayout = updateLayout,
            onLaunchPhotoPicker = { caption ->
                pendingImageCaption = caption
                photoPickerLauncher.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly))
            },
            onToast = onToast
        )
        AnimatedVisibility(visible = viewLayout != WriterViewLayout.FOCUS_MODE && ribbonExpanded) {
            WriterRibbonDeckHost(
                selectedTab = selectedTab,
                selectedBlock = selectedBlock,
                activeFontName = activeFontName,
                dropCapMode = dropCapMode,
                pageNumberPos = pageNumberPos,
                designState = designState,
                layout = layout,
                advLayout = advLayout,
                viewLayout = viewLayout,
                showRuler = showRuler,
                formatPainterActive = copiedStyle != null,
                hasClipboard = clipboardText.isNotEmpty(),
                subscriptActive = subscriptActive,
                superscriptActive = superscriptActive,
                sortedBlocks = sortedBlocks,
                referencesState = referencesState,
                mailingsState = mailingsState,
                reviewState = reviewState,
                commentsCount = comments.size,
                viewState = viewState,
                docTitle = doc.title,
                developerState = developerState,
                drawState = drawState,
                ribbonDisplayMode = ribbonDisplayMode,
                dlg = dlg,
                actions = ribbonActions,
                onUpdateBlock = applyBlockUpdate,
                onAddBlock = onAddBlock,
                onSortParagraphs = sortParagraphs,
                onLineSpacingChange = { lineSpacing = it },
                onExportPdf = exportPdf,
                onInsertSignatureLine = insertSignatureLine,
                onDictate = triggerDictate,
                onUpdateLayout = updateLayout,
                onInsertToc = insertToc,
                onReadAloud = triggerReadAloud,
                onChangeViewLayout = { viewLayout = it },
                onToggleRuler = { showRuler = !showRuler },
                onZoomPreset = onZoomChange,
                onLaunchPhotoPicker = { caption ->
                    pendingImageCaption = caption
                    photoPickerLauncher.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly))
                },
                onUpdateAdvLayout = { advLayout = it },
                onUpdateMailings = { mailingsState = it },
                onPickRecipientCsv = { recipientCsvLauncher.launch(arrayOf("text/csv", "text/plain", "text/*")) },
                onUpdateReviewState = { reviewState = it },
                onUpdateViewState = { viewState = it },
                onNewWindow = onNewBlankDoc,
                onUpdateDeveloperState = { developerState = it },
                onUpdateDrawState = { drawState = it },
                onUndoStroke = {
                    if (drawState.strokes.isNotEmpty()) {
                        val last = drawState.strokes.last()
                        val remaining = drawState.strokes.dropLast(1)
                        drawState = drawState.copy(strokes = remaining, redoStrokes = drawState.redoStrokes + last)
                        InkStrokesStore.save(context, doc.id, remaining)
                    }
                },
                onRedoStroke = {
                    if (drawState.redoStrokes.isNotEmpty()) {
                        val next = drawState.redoStrokes.last()
                        val updated = drawState.strokes + next
                        drawState = drawState.copy(strokes = updated, redoStrokes = drawState.redoStrokes.dropLast(1))
                        InkStrokesStore.save(context, doc.id, updated)
                    }
                },
                onInkToShape = {
                    val last = drawState.strokes.lastOrNull()
                    if (last == null) {
                        onToast("Draw a shape on the page first, then tap Ink to Shape")
                    } else {
                        val shapeName = classifyInkToShape(last)
                        val remaining = drawState.strokes.dropLast(1)
                        drawState = drawState.copy(strokes = remaining)
                        InkStrokesStore.save(context, doc.id, remaining)
                        onAddBlock(BlockType.PARAGRAPH, RichBlockCodec.shape(shapeName, shapeName.lowercase().replaceFirstChar { it.uppercase() }, designState.palette.primaryHex))
                        onToast("Converted ink stroke to $shapeName")
                    }
                },
                onInsertDrawingCanvas = {
                    onAddBlock(BlockType.CALLOUT, "Drawing Canvas — switch to the Draw tab and pick a pen to sketch freely.")
                    onToast("Inserted Drawing Canvas")
                },
                onStartInkReplay = {
                    if (drawState.strokes.isEmpty()) {
                        onToast("No ink strokes to replay yet")
                    } else {
                        scope.launch {
                            val total = drawState.strokes.size
                            drawState = drawState.copy(isReplaying = true, replayVisibleCount = 0)
                            for (i in 1..total) {
                                kotlinx.coroutines.delay(240L)
                                drawState = drawState.copy(isReplaying = true, replayVisibleCount = i)
                            }
                            kotlinx.coroutines.delay(350L)
                            drawState = drawState.copy(isReplaying = false, replayVisibleCount = Int.MAX_VALUE)
                        }
                        onToast("Replaying ${drawState.strokes.size} ink stroke(s)…")
                    }
                },
                onToast = onToast
            )
        }

        // Auto-save edits directly back to linked tablet file in its exact existing format
        val saveNowToLinkedFile: (Boolean) -> Unit = { silent ->
            val currentLink = linkedTabletFile
            if (currentLink != null && !isSyncingTabletFile) {
                isSyncingTabletFile = true
                scope.launch {
                    TabletFileLinkStore.saveHeaderFooter(context, doc.id, headerText, footerText)
                    TabletFileLinkStore.saveToLinkedFile(context, doc.id, doc, sortedBlocks)
                        .onSuccess { updated ->
                            linkedTabletFile = updated
                            savedContentSignature = currentContentSignature
                            onDirtyStateChanged(false)
                            if (!silent) onToast("Saved directly to ${updated.name} (${updated.format.extLabel})")
                        }
                        .onFailure { err ->
                            if (!silent) onToast("Tablet file save failed: ${err.localizedMessage}")
                        }
                    isSyncingTabletFile = false
                }
            }
        }

        LaunchedEffect(sortedBlocks, linkedTabletFile?.uriString) {
            val link = linkedTabletFile ?: return@LaunchedEffect
            if (!link.writable) return@LaunchedEffect
            if (!tabletFileSavedOnce) {
                tabletFileSavedOnce = true
                return@LaunchedEffect
            }
            kotlinx.coroutines.delay(1_400)
            saveNowToLinkedFile(true)
        }

        // Linked Tablet File Direct-Edit & Save Banner
        linkedTabletFile?.let { link ->
            Surface(
                color = if (link.writable) Color(0xFFECFDF5) else Color(0xFFFFFBEB),
                border = BorderStroke(1.dp, if (link.writable) Color(0xFFA7F3D0) else Color(0xFFFDE68A)),
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 14.dp, vertical = 4.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        modifier = Modifier.weight(1f)
                    ) {
                        val badge = link.format.extension.uppercase(Locale.ROOT)
                        Surface(shape = RoundedCornerShape(4.dp), color = WriterBlue) {
                            Text(
                                text = badge,
                                style = MaterialTheme.typography.labelSmall.copy(fontSize = 9.sp, fontWeight = FontWeight.Bold),
                                color = Color.White,
                                modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                            )
                        }
                        val statusTxt = when {
                            isSyncingTabletFile -> "Saving to tablet…"
                            link.lastSavedAtMillis > 0L -> "Saved to ${link.name} · ${SimpleDateFormat("HH:mm", Locale.US).format(Date(link.lastSavedAtMillis))}"
                            link.writable -> "Direct edit linked: ${link.name}"
                            else -> "Read-only tablet file: ${link.name} (use Save As)"
                        }
                        Text(
                            text = statusTxt,
                            style = MaterialTheme.typography.labelSmall,
                            color = if (link.writable) Color(0xFF065F46) else Color(0xFF92400E),
                            maxLines = 1
                        )
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalAlignment = Alignment.CenterVertically) {
                        if (link.writable) {
                            Text(
                                text = "Save to File",
                                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                color = Color(0xFF047857),
                                modifier = Modifier
                                    .clickable { saveNowToLinkedFile(false) }
                                    .padding(horizontal = 8.dp, vertical = 4.dp)
                                    .testTag("save_linked_tablet_file_btn")
                            )
                        }
                        Text(
                            text = "Save As",
                            style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold),
                            color = WriterBlue,
                            modifier = Modifier
                                .clickable { showSaveAsFormatDialog = true }
                                .padding(horizontal = 6.dp, vertical = 4.dp)
                        )
                    }
                }
            }
        }

        // Live Mail Merge Preview / Highlight Banner
        AnimatedVisibility(visible = mailingsState.previewResults && mailingsState.currentRecipient != null) {
            mailingsState.currentRecipient?.let { rec ->
                Surface(color = Color(0xFFEFF6FF), border = BorderStroke(1.dp, Color(0xFFBFDBFE)), modifier = Modifier.fillMaxWidth()) {
                    Row(
                        modifier = Modifier.padding(horizontal = 14.dp, vertical = 4.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text(
                            text = "Mail Merge Preview (${mailingsState.activeRecordIndex + 1}/${mailingsState.activeRecipients.size}): ${rec.fullName} · ${rec.company} · ${rec.email.ifBlank { rec.city }}",
                            style = MaterialTheme.typography.labelSmall,
                            color = WriterBlue,
                            maxLines = 1
                        )
                        Text(
                            text = "Exit Preview",
                            style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                            color = WriterBlue,
                            modifier = Modifier.clickable { mailingsState = mailingsState.copy(previewResults = false) }
                        )
                    }
                }
            }
        }

        // Contextual Banners
        AnimatedVisibility(visible = trackChanges) {
            Surface(color = Color(0xFFFEF2F2), modifier = Modifier.fillMaxWidth()) {
                Row(
                    modifier = Modifier.padding(horizontal = 14.dp, vertical = 5.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Icon(Icons.Rounded.Edit, null, tint = Color(0xFFDC2626), modifier = Modifier.size(15.dp))
                    Text("Tracking Changes active — edits highlighted for review", style = MaterialTheme.typography.labelSmall, color = Color(0xFF991B1B))
                }
            }
        }

        AnimatedVisibility(visible = copiedStyle != null) {
            Surface(color = WriterBlue.copy(alpha = 0.1f), modifier = Modifier.fillMaxWidth()) {
                Row(
                    modifier = Modifier.padding(horizontal = 14.dp, vertical = 5.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        Icon(Icons.Rounded.Brush, null, tint = WriterBlue, modifier = Modifier.size(15.dp))
                        Text("Format Painter active — tap any block to apply style", style = MaterialTheme.typography.labelSmall, color = WriterBlue)
                    }
                    Text("Cancel", style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold), color = WriterBlue, modifier = Modifier.clickable { copiedStyle = null })
                }
            }
        }

        // Optional Find & Replace Bar
        AnimatedVisibility(visible = showFindBar) {
            Surface(color = MaterialTheme.colorScheme.surface, border = BorderStroke(1.dp, chrome.border), modifier = Modifier.fillMaxWidth()) {
                Row(
                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    OutlinedTextField(
                        value = findQuery,
                        onValueChange = { findQuery = it },
                        placeholder = { Text("Find text…") },
                        singleLine = true,
                        modifier = Modifier.weight(1f)
                    )
                    OutlinedTextField(
                        value = replaceQuery,
                        onValueChange = { replaceQuery = it },
                        placeholder = { Text("Replace with…") },
                        singleLine = true,
                        modifier = Modifier.weight(1f)
                    )
                    Button(onClick = {
                        val count = onFindReplace(findQuery, replaceQuery)
                        onToast("Replaced $count occurrence(s)")
                    }) { Text("Replace All") }
                    IconButton(onClick = { showFindBar = false }) {
                        Icon(Icons.Rounded.Close, contentDescription = "Close find bar")
                    }
                }
            }
        }

        // 4. Main Workspace (Outline | Dual Rulers + A4 Sheet | Comments Inspector)
        BoxWithConstraints(modifier = Modifier.weight(1f).fillMaxWidth()) {
            val wide = maxWidth >= 700.dp
            val unscaledBasePaperWidth = if (layout.orientation == PageOrientation.PORTRAIT) 794f else 1060f
            val unscaledPaperWidthDp = unscaledBasePaperWidth.dp
            val unscaledPaperMinHeightDp = (unscaledPaperWidthDp / layout.effectiveAspectRatio).coerceIn(520.dp, 1300.dp)
            val unscaledMarginH = advLayout.customMarginCm?.let { (it * 18f).dp } ?: layout.margin.dpValue
            val unscaledMarginStart = if (advLayout.mirroredMargins) unscaledMarginH + 10.dp else unscaledMarginH
            val unscaledMarginV = layout.margin.dpValue.coerceAtLeast(28.dp)

            val visibleBlocks = remember(sortedBlocks, advLayout.hiddenBlockIds, reviewState.hideInk) {
                sortedBlocks.filterNot { b ->
                    b.id in advLayout.hiddenBlockIds ||
                        (reviewState.hideInk && (b.text.startsWith("[INK]") || b.text.startsWith("[[SIG|") || (b.text.startsWith("[[PIC|") && b.text.contains("Signature", ignoreCase = true))))
                }
            }
            // Keep pagination locked to unscaled desktop page dimensions so zooming never reflows lines or page breaks
            val usableHeightDp = (unscaledPaperMinHeightDp - unscaledMarginV * 2).value.coerceAtLeast(260f)
            val usableWidthDp = (unscaledPaperWidthDp - unscaledMarginStart - unscaledMarginH).value.coerceAtLeast(180f)
            val pagedDocs = remember(visibleBlocks, usableHeightDp, usableWidthDp, effectiveLineSpacing, advLayout.spaceAfterPt) {
                WriterPaginationEngine.paginate(visibleBlocks, usableHeightDp, usableWidthDp, effectiveLineSpacing, advLayout.spaceAfterPt.toFloat())
            }
            val overflowExtraPages = remember(visibleBlocks, pagedDocs.size, usableHeightDp, usableWidthDp, effectiveLineSpacing, advLayout.spaceAfterPt) {
                if (pagedDocs.size == 1 && visibleBlocks.size == 1 && !RichBlockCodec.isRichMarker(visibleBlocks.first().text)) {
                    (WriterPaginationEngine.computeOverflowExtraPages(visibleBlocks, usableHeightDp, usableWidthDp, effectiveLineSpacing, advLayout.spaceAfterPt.toFloat()) - 1).coerceAtLeast(0)
                } else 0
            }
            val totalPageCount = (pagedDocs.size + overflowExtraPages).coerceAtLeast(1)

            val paperWidthDp = (unscaledBasePaperWidth * zoomScale).dp
            val paperMinHeightDp = (paperWidthDp / layout.effectiveAspectRatio).coerceIn(360.dp, 2600.dp)
            val effectiveMarginH = unscaledMarginH * zoomScale
            val effectiveMarginStart = unscaledMarginStart * zoomScale
            val effectiveMarginV = (unscaledMarginV * zoomScale).coerceAtLeast(16.dp)

            LaunchedEffect(totalPageCount) {
                currentTotalPages = totalPageCount
                if (totalPageCount.toLong() != doc.pageCount && totalPageCount >= 1) {
                    onUpdatePageCount(totalPageCount.toLong())
                }
            }

            Row(modifier = Modifier.fillMaxSize()) {
                // Left Document Outline / Navigation Pane (show & hide on all tablet sizes)
                if (showOutline && viewLayout != WriterViewLayout.FOCUS_MODE) {
                    val headings = sortedBlocks.filter {
                        it.type in listOf(BlockType.TITLE, BlockType.H1, BlockType.H2, BlockType.H3)
                    }
                    Surface(
                        color = MaterialTheme.colorScheme.surface,
                        border = BorderStroke(1.dp, chrome.border),
                        modifier = Modifier.width(if (wide) 210.dp else 175.dp).fillMaxHeight()
                    ) {
                        Column(modifier = Modifier.padding(10.dp)) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text("Navigation", style = MaterialTheme.typography.titleSmall)
                                IconButton(
                                    onClick = { showOutline = false },
                                    modifier = Modifier.testTag("close_navigation_pane_btn")
                                ) {
                                    Icon(Icons.Rounded.Close, contentDescription = "Hide Navigation Pane", modifier = Modifier.size(16.dp))
                                }
                            }
                            HorizontalDivider(color = chrome.border)
                            Spacer(modifier = Modifier.height(6.dp))
                            if (headings.isEmpty()) {
                                Text("Add Title or Heading blocks to build an outline.", style = MaterialTheme.typography.bodySmall, color = chrome.textMuted)
                            } else {
                                LazyColumn(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                    itemsIndexed(headings) { _, h ->
                                        val indent = when (h.type) {
                                            BlockType.H2 -> 12.dp
                                            BlockType.H3 -> 22.dp
                                            else -> 0.dp
                                        }
                                        Text(
                                            text = h.text.ifBlank { h.type.label },
                                            style = if (h.type == BlockType.TITLE || h.type == BlockType.H1)
                                                MaterialTheme.typography.labelLarge else MaterialTheme.typography.bodySmall,
                                            color = if (h.id == selectedBlockId) WriterBlue else MaterialTheme.colorScheme.onSurfaceVariant,
                                            maxLines = 2,
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .clickable { selectedBlockId = h.id }
                                                .padding(start = indent, top = 4.dp, bottom = 4.dp)
                                        )
                                    }
                                }
                            }
                        }
                    }
                }

                // Center A4 Sheet Area with Dual Rulers
                Column(modifier = Modifier.weight(1f).fillMaxHeight()) {
                    val showDualRulers = showRuler && viewLayout == WriterViewLayout.PRINT_LAYOUT
                    if (showDualRulers) {
                        WriterHorizontalRuler(
                            paperWidthDp = paperWidthDp,
                            marginDp = layout.margin.dpValue,
                            paperSize = layout.paperSize
                        )
                    }

                    Row(modifier = Modifier.weight(1f).fillMaxWidth()) {
                        if (showDualRulers && wide) {
                            WriterVerticalRuler(marginDp = layout.margin.dpValue)
                        }

                        BoxWithConstraints(
                            modifier = Modifier
                                .weight(1f)
                                .fillMaxHeight()
                                .background(if (chrome.isDark) Color(0xFF0B1220) else Color(0xFFECEFF3))
                                .pointerInput(doc.id) {
                                    awaitEachGesture {
                                        var pinched = false
                                        while (true) {
                                            val event = awaitPointerEvent(pass = PointerEventPass.Initial)
                                            val pressedCount = event.changes.count { it.pressed }
                                            if (pressedCount >= 2) {
                                                val zf = event.calculateZoom()
                                                if (zf != 1f) {
                                                    pinched = true
                                                    isPinchingZoom = true
                                                    liveZoomPercent = (liveZoomPercent * zf).coerceIn(50f, 250f)
                                                    event.changes.forEach { it.consume() }
                                                }
                                            }
                                            if (pressedCount == 0) break
                                        }
                                        if (pinched) {
                                            isPinchingZoom = false
                                            onZoomChange(liveZoomPercent.roundToLong().coerceIn(50L, 250L))
                                        }
                                    }
                                },
                            contentAlignment = Alignment.TopCenter
                        ) {
                            val deskWidthDp = maxWidth
                            val scrollContentWidth = if (viewLayout == WriterViewLayout.WEB_LAYOUT) deskWidthDp else maxOf(deskWidthDp, paperWidthDp + 40.dp)
                            Box(
                                modifier = Modifier
                                    .fillMaxSize()
                                    .horizontalScroll(horizontalDeskScroll, enabled = !isPinchingZoom && viewLayout != WriterViewLayout.WEB_LAYOUT && paperWidthDp + 24.dp > deskWidthDp),
                                contentAlignment = Alignment.TopCenter
                            ) {
                                LazyColumn(
                                    userScrollEnabled = !isPinchingZoom,
                                    contentPadding = PaddingValues(
                                        vertical = if (viewLayout == WriterViewLayout.WEB_LAYOUT) 12.dp else 22.dp,
                                        horizontal = if (viewLayout == WriterViewLayout.WEB_LAYOUT) 10.dp else 20.dp
                                    ),
                                    verticalArrangement = Arrangement.spacedBy(if (viewLayout == WriterViewLayout.WEB_LAYOUT) 8.dp else 20.dp),
                                    horizontalAlignment = Alignment.CenterHorizontally,
                                    modifier = Modifier.width(scrollContentWidth).fillMaxHeight()
                                ) {
                                pagedDocs.forEachIndexed { pageIdx, pageItems ->
                                    item(key = "page_$pageIdx") {
                                        val borderCfg = designState.border
                                        val effectiveBorderSetting = when {
                                            borderCfg.setting != "NONE" -> borderCfg.setting
                                            showPageBorder -> "BOX"
                                            designState.effect == WriterPageEffect.CRISP_FRAME -> "BOX"
                                            else -> "NONE"
                                        }
                                        val borderColor = parseHexColor(borderCfg.colorHex, activeAccentColor)
                                        val sheetBorder = when (effectiveBorderSetting) {
                                            "BOX" -> BorderStroke(borderCfg.widthDp.dp.coerceAtLeast(1.dp), borderColor)
                                            "DOUBLE" -> BorderStroke((borderCfg.widthDp + 2f).dp, borderColor)
                                            "SHADOW" -> BorderStroke(1.5.dp, borderColor)
                                            else -> BorderStroke(
                                                1.dp,
                                                if (isDarkPaper) Color(0xFF334155) else chrome.border
                                            )
                                        }
                                        val sheetShadow = when {
                                            viewLayout == WriterViewLayout.WEB_LAYOUT -> 1.dp
                                            designState.effect == WriterPageEffect.FLAT -> 0.dp
                                            designState.effect == WriterPageEffect.ELEVATED || effectiveBorderSetting == "SHADOW" -> 12.dp
                                            else -> 5.dp
                                        }
                                        val isLastPage = pageIdx == pagedDocs.lastIndex
                                        val singleBlankOrTailIdx = sortedBlocks.indexOfLast {
                                            !RichBlockCodec.isRichMarker(it.text) &&
                                                it.type in listOf(BlockType.PARAGRAPH, BlockType.TITLE, BlockType.H1, BlockType.H2, BlockType.H3)
                                        }
                                        val freeFormHeight = (paperMinHeightDp - 140.dp).coerceAtLeast(380.dp)

                                        Surface(
                                            color = paperBgColor,
                                            shape = RoundedCornerShape(if (viewLayout == WriterViewLayout.WEB_LAYOUT) 4.dp else 2.dp),
                                            border = sheetBorder,
                                            modifier = Modifier
                                                .then(
                                                    if (viewLayout == WriterViewLayout.WEB_LAYOUT) Modifier.fillMaxWidth()
                                                    else Modifier.width(paperWidthDp)
                                                )
                                                .heightIn(min = paperMinHeightDp)
                                                .shadow(sheetShadow)
                                                .clickable(
                                                    enabled = editMode != WriterEditMode.VIEWING,
                                                    indication = null,
                                                    interactionSource = remember { androidx.compose.foundation.interaction.MutableInteractionSource() }
                                                ) {
                                                    val tail = pageItems.lastOrNull()?.block ?: sortedBlocks.getOrNull(singleBlankOrTailIdx)
                                                    if (tail != null) {
                                                        selectedBlockId = tail.id
                                                        if (isLastPage) runCatching { canvasFocusRequester.requestFocus() }
                                                    } else {
                                                        onAddBlock(BlockType.PARAGRAPH, "")
                                                    }
                                                }
                                                .testTag(if (pageIdx == 0) "writer_a4_sheet" else "writer_a4_sheet_$pageIdx")
                                        ) {
                                            Box(
                                                modifier = Modifier
                                                    .fillMaxWidth()
                                                    .heightIn(min = paperMinHeightDp)
                                                    .then(
                                                        if (effectiveBorderSetting == "DOUBLE")
                                                            Modifier.padding(5.dp).border(1.dp, borderColor.copy(alpha = 0.75f))
                                                        else Modifier
                                                    )
                                            ) {
                                                // Optional Left Accent Page Border Bar
                                                if (effectiveBorderSetting == "LEFT_ACCENT") {
                                                    Box(
                                                        modifier = Modifier
                                                            .width(borderCfg.widthDp.dp.coerceAtLeast(4.dp))
                                                            .matchParentSize()
                                                            .align(Alignment.CenterStart)
                                                            .background(borderColor)
                                                    )
                                                }

                                                // Decorative Header Band effect
                                                if (designState.effect == WriterPageEffect.DECORATIVE) {
                                                    Box(
                                                        modifier = Modifier
                                                            .fillMaxWidth()
                                                            .height(10.dp)
                                                            .align(Alignment.TopCenter)
                                                            .background(activeAccentColor)
                                                    )
                                                }

                                                // Optional Gridlines overlay from View → Show → Gridlines
                                                if (viewState.showGridlines) {
                                                    val gridColor = if (isDarkPaper) Color.White.copy(alpha = 0.08f) else WriterBlue.copy(alpha = 0.14f)
                                                    Canvas(modifier = Modifier.matchParentSize()) {
                                                        val step = 20.dp.toPx()
                                                        var x = 0f
                                                        while (x <= size.width) {
                                                            drawLine(gridColor, Offset(x, 0f), Offset(x, size.height), strokeWidth = 0.8f)
                                                            x += step
                                                        }
                                                        var y = 0f
                                                        while (y <= size.height) {
                                                            drawLine(gridColor, Offset(0f, y), Offset(size.width, y), strokeWidth = 0.8f)
                                                            y += step
                                                        }
                                                    }
                                                }

                                                // Optional ruled / grid / dotted background (Draw → Edit → Format Background)
                                                DrawBackgroundPatternOverlay(
                                                    style = drawState.backgroundStyle,
                                                    lineColorHex = drawState.backgroundLineColorHex,
                                                    isDarkPaper = isDarkPaper,
                                                    modifier = Modifier.matchParentSize()
                                                )

                                                // Diagonal Watermark Layer (preset or custom)
                                                if (activeWatermark.isNotBlank()) {
                                                    Text(
                                                        text = activeWatermark,
                                                        fontSize = 64.sp,
                                                        fontWeight = FontWeight.Black,
                                                        color = activeAccentColor,
                                                        modifier = Modifier
                                                            .align(Alignment.Center)
                                                            .rotate(-32f)
                                                            .alpha(if (isDarkPaper) 0.14f else 0.08f)
                                                    )
                                                }

                                                Column(
                                                    modifier = Modifier
                                                        .fillMaxWidth()
                                                        .heightIn(min = paperMinHeightDp)
                                                        .padding(
                                                            start = effectiveMarginStart,
                                                            end = effectiveMarginH,
                                                            top = effectiveMarginV,
                                                            bottom = effectiveMarginV
                                                        ),
                                                    verticalArrangement = Arrangement.SpaceBetween
                                                ) {
                                                    Column(verticalArrangement = Arrangement.spacedBy(if (designState.styleSet == WriterStyleSet.DEFAULT) 4.dp else (designState.styleSet.blockGapDp * 0.6f).dp)) {
                                                        // Optional Header / Top Page Number
                                                        if (headerText.isNotBlank() || pageNumberPos == PageNumberPosition.TOP_LEFT || pageNumberPos == PageNumberPosition.TOP_RIGHT) {
                                                            Row(
                                                                modifier = Modifier.fillMaxWidth(),
                                                                horizontalArrangement = Arrangement.SpaceBetween,
                                                                verticalAlignment = Alignment.CenterVertically
                                                            ) {
                                                                Text(
                                                                    text = if (pageNumberPos == PageNumberPosition.TOP_LEFT) "Page ${pageIdx + 1} of $totalPageCount" else headerText,
                                                                    style = MaterialTheme.typography.labelSmall,
                                                                    color = if (isDarkPaper) Color(0xFF94A3B8) else Color(0xFF64748B)
                                                                )
                                                                if (pageNumberPos == PageNumberPosition.TOP_RIGHT) {
                                                                    Text(
                                                                        text = "Page ${pageIdx + 1} of $totalPageCount",
                                                                        style = MaterialTheme.typography.labelSmall.copy(fontFamily = JetBrainsMonoFontFamily),
                                                                        color = if (isDarkPaper) Color(0xFF94A3B8) else Color(0xFF64748B)
                                                                    )
                                                                }
                                                            }
                                                            HorizontalDivider(color = if (isDarkPaper) Color(0xFF334155) else Color(0xFFE2E8F0))
                                                        }

                                                        // Theme Accent Top Bar (only when the chosen Design style explicitly enables it)
                                                        if (pageIdx == 0 && designState.styleSet.hasTopRule) {
                                                            Box(
                                                                modifier = Modifier
                                                                    .fillMaxWidth()
                                                                    .height(3.dp)
                                                                    .background(activeAccentColor, RoundedCornerShape(2.dp))
                                                            )
                                                        }

                                                        // Multi-column layout badge when columns > 1
                                                        if (pageIdx == 0 && advLayout.columns != WriterColumnsPreset.ONE) {
                                                            Surface(
                                                                shape = RoundedCornerShape(4.dp),
                                                                color = activeAccentColor.copy(alpha = 0.08f)
                                                            ) {
                                                                Text(
                                                                    "Columns: ${advLayout.columns.label}",
                                                                    style = MaterialTheme.typography.labelSmall,
                                                                    color = activeAccentColor,
                                                                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp)
                                                                )
                                                            }
                                                        }

                                                        // Document Blocks — supports multi-column split, indent, spacing, line numbers, rotate/flip & free-form blank canvas
                                                        if (advLayout.columns != WriterColumnsPreset.ONE && pageItems.size >= 2) {
                                                            val chunkSize = advLayout.columns.count.coerceIn(2, 3)
                                                            pageItems.chunked(chunkSize).forEach { rowBlocks ->
                                                                Row(
                                                                    modifier = Modifier.fillMaxWidth(),
                                                                    horizontalArrangement = Arrangement.spacedBy(16.dp)
                                                                ) {
                                                                    rowBlocks.forEachIndexed { colIdx, item ->
                                                                        val block = item.block
                                                                        val colWeight = when {
                                                                            advLayout.columns == WriterColumnsPreset.LEFT && colIdx == 0 -> 0.65f
                                                                            advLayout.columns == WriterColumnsPreset.RIGHT && colIdx == 1 -> 0.65f
                                                                            else -> 1f
                                                                        }
                                                                        val blockFontId = blockFontOverrides[block.id]
                                                                            ?: TabletFontManager.getBlockFontId(context, block.id)
                                                                            ?: docDefaultFontId
                                                                        val resolvedFamily = remember(blockFontId, block.fontFamily, fontRefreshNonce) {
                                                                            TabletFontManager.resolveFontFamily(blockFontId, block.family)
                                                                        }
                                                                        Box(modifier = Modifier.weight(colWeight)) {
                                                                            WriterBlockEditorRow(
                                                                                block = block,
                                                                                index = item.globalIndex,
                                                                                listNumber = item.listNumber,
                                                                                isSelected = block.id == selectedBlockId,
                                                                                readOnly = editMode == WriterEditMode.VIEWING || reviewState.restrictMode == ReviewRestrictionMode.READ_ONLY || reviewState.restrictMode == ReviewRestrictionMode.COMMENTS_ONLY,
                                                                                showMarks = showMarks,
                                                                                mergePreviewRecipient = if (mailingsState.previewResults) mailingsState.currentRecipient else null,
                                                                                highlightMergeFields = mailingsState.highlightFields,
                                                                                trackChanges = trackChanges && reviewState.markupMode != ReviewMarkupMode.NO_MARKUP && reviewState.markupMode != ReviewMarkupMode.ORIGINAL && reviewState.showInsertionsDeletions && !reviewState.filterCommentsOnly,
                                                                                dropCapMode = DropCapMode.NONE,
                                                                                resolvedFontFamily = resolvedFamily,
                                                                                borderMode = blockBorders[block.id] ?: WriterBorderMode.NONE,
                                                                                subscriptActive = subscriptActive && block.id == selectedBlockId,
                                                                                superscriptActive = superscriptActive && block.id == selectedBlockId,
                                                                                lineSpacing = effectiveLineSpacing,
                                                                                themeAccent = activeAccentColor,
                                                                                styleSet = designState.styleSet,
                                                                                isDarkPaper = isDarkPaper,
                                                                                isFreeFormTail = false,
                                                                                isOnlyBlankBlock = false,
                                                                                focusRequester = null,
                                                                                selectAllRevision = selectAllRevision,
                                                                                zoomScale = zoomScale,
                                                                                advLayout = advLayout,
                                                                                onSelect = { handleSelectBlock(block) },
                                                                                onSelectionChanged = { bid, range, slice ->
                                                                                    activeSelectionBlockId = bid
                                                                                    activeSelectionRange = range
                                                                                    activeSelectionText = slice
                                                                                },
                                                                                onClearSelectAll = { if (selectAllActive) selectAllActive = false },
                                                                                onJumpToBlock = { targetId -> selectedBlockId = targetId },
                                                                                onSave = { updated -> onSaveBlock(updated, true) },
                                                                                onMoveUp = { onMoveBlock(block, true) },
                                                                                onMoveDown = { onMoveBlock(block, false) },
                                                                                onDelete = { onDeleteBlock(block.id) },
                                                                                onToast = onToast
                                                                            )
                                                                        }
                                                                    }
                                                                }
                                                            }
                                                        } else {
                                                            pageItems.forEach { item ->
                                                                val block = item.block
                                                                val blockFontId = blockFontOverrides[block.id]
                                                                    ?: TabletFontManager.getBlockFontId(context, block.id)
                                                                    ?: docDefaultFontId
                                                                val resolvedFamily = remember(blockFontId, block.fontFamily, fontRefreshNonce) {
                                                                    TabletFontManager.resolveFontFamily(blockFontId, block.family)
                                                                }
                                                                val isFreeFormTail = isLastPage && block.id == sortedBlocks.getOrNull(singleBlankOrTailIdx)?.id &&
                                                                    !RichBlockCodec.isRichMarker(block.text) &&
                                                                    block.type == BlockType.PARAGRAPH
                                                                val isOnlyBlankBlock = visibleBlocks.size == 1 && block.text.isBlank() && block.type == BlockType.PARAGRAPH

                                                                WriterBlockEditorRow(
                                                                    block = block,
                                                                    index = item.globalIndex,
                                                                    listNumber = item.listNumber,
                                                                    isSelected = block.id == selectedBlockId,
                                                                    readOnly = editMode == WriterEditMode.VIEWING || reviewState.restrictMode == ReviewRestrictionMode.READ_ONLY || reviewState.restrictMode == ReviewRestrictionMode.COMMENTS_ONLY,
                                                                    showMarks = showMarks,
                                                                    mergePreviewRecipient = if (mailingsState.previewResults) mailingsState.currentRecipient else null,
                                                                    highlightMergeFields = mailingsState.highlightFields,
                                                                    trackChanges = trackChanges && reviewState.markupMode != ReviewMarkupMode.NO_MARKUP && reviewState.markupMode != ReviewMarkupMode.ORIGINAL && reviewState.showInsertionsDeletions && !reviewState.filterCommentsOnly,
                                                                    dropCapMode = if (block.id == selectedBlockId && block.type == BlockType.PARAGRAPH && !RichBlockCodec.isRichMarker(block.text)) dropCapMode else DropCapMode.NONE,
                                                                    resolvedFontFamily = resolvedFamily,
                                                                    borderMode = blockBorders[block.id] ?: WriterBorderMode.NONE,
                                                                    subscriptActive = subscriptActive && block.id == selectedBlockId,
                                                                    superscriptActive = superscriptActive && block.id == selectedBlockId,
                                                                    lineSpacing = effectiveLineSpacing,
                                                                    themeAccent = activeAccentColor,
                                                                    styleSet = designState.styleSet,
                                                                    isDarkPaper = isDarkPaper,
                                                                    isFreeFormTail = isFreeFormTail,
                                                                    isOnlyBlankBlock = isOnlyBlankBlock,
                                                                    focusRequester = if (isFreeFormTail) canvasFocusRequester else null,
                                                                    selectAllRevision = selectAllRevision,
                                                                    zoomScale = zoomScale,
                                                                    advLayout = advLayout,
                                                                    onSelect = { handleSelectBlock(block) },
                                                                    onSelectionChanged = { bid, range, slice ->
                                                                        activeSelectionBlockId = bid
                                                                        activeSelectionRange = range
                                                                        activeSelectionText = slice
                                                                    },
                                                                    onClearSelectAll = { if (selectAllActive) selectAllActive = false },
                                                                    onJumpToBlock = { targetId -> selectedBlockId = targetId },
                                                                    onSave = { updated -> onSaveBlock(updated, true) },
                                                                    onMoveUp = { onMoveBlock(block, true) },
                                                                    onMoveDown = { onMoveBlock(block, false) },
                                                                    onDelete = { onDeleteBlock(block.id) },
                                                                    onToast = onToast
                                                                )
                                                            }
                                                        }

                                                        // If page is blank / user deleted all blocks, provide an instant full-sheet tap area
                                                        if ((sortedBlocks.isEmpty() || pageItems.isEmpty()) && editMode != WriterEditMode.VIEWING) {
                                                            Box(
                                                                modifier = Modifier
                                                                    .fillMaxWidth()
                                                                    .heightIn(min = freeFormHeight)
                                                                    .clickable { onAddBlock(BlockType.PARAGRAPH, "") }
                                                                    .testTag("writer_blank_canvas")
                                                            )
                                                        }
                                                    }

                                                    // Page Footer (hidden on fresh blank Word pages unless enabled)
                                                    if (footerText.isNotBlank() || pageNumberPos == PageNumberPosition.BOTTOM_CENTER || pageNumberPos == PageNumberPosition.BOTTOM_RIGHT) {
                                                        Column {
                                                            HorizontalDivider(color = Color(0xFFE2E8F0), modifier = Modifier.padding(top = 18.dp, bottom = 6.dp))
                                                            if (pageNumberPos == PageNumberPosition.BOTTOM_CENTER) {
                                                                Text(
                                                                    text = "Page ${pageIdx + 1} of $totalPageCount",
                                                                    style = MaterialTheme.typography.labelSmall.copy(fontFamily = JetBrainsMonoFontFamily),
                                                                    color = Color(0xFF64748B),
                                                                    textAlign = TextAlign.Center,
                                                                    modifier = Modifier.fillMaxWidth()
                                                                )
                                                            } else {
                                                                Row(
                                                                    modifier = Modifier.fillMaxWidth(),
                                                                    horizontalArrangement = Arrangement.SpaceBetween
                                                                ) {
                                                                    Text(
                                                                        text = footerText,
                                                                        style = MaterialTheme.typography.labelSmall,
                                                                        color = Color(0xFF94A3B8)
                                                                    )
                                                                    if (pageNumberPos == PageNumberPosition.BOTTOM_RIGHT) {
                                                                        Text(
                                                                            text = "Page ${pageIdx + 1} of $totalPageCount",
                                                                            style = MaterialTheme.typography.labelSmall.copy(fontFamily = JetBrainsMonoFontFamily),
                                                                            color = Color(0xFF64748B)
                                                                        )
                                                                    }
                                                                }
                                                            }
                                                        }
                                                    }
                                                }

                                                // Freehand Ink Drawing Layer (interactive on active paper when Draw tab + pen/eraser/lasso is active)
                                                if (pageIdx == 0) {
                                                    DrawInkCanvasOverlay(
                                                        state = drawState,
                                                        drawingEnabled = selectedTab == "Draw" && editMode != WriterEditMode.VIEWING,
                                                        onAddStroke = { stroke ->
                                                            val next = drawState.strokes + stroke
                                                            drawState = drawState.copy(strokes = next, redoStrokes = emptyList())
                                                            InkStrokesStore.save(context, doc.id, next)
                                                        },
                                                        onEraseNear = { offset ->
                                                            val filtered = drawState.strokes.filter { detectStrokeDistance(it, offset) > 28f }
                                                            if (filtered.size != drawState.strokes.size) {
                                                                drawState = drawState.copy(strokes = filtered)
                                                                InkStrokesStore.save(context, doc.id, filtered)
                                                            }
                                                        },
                                                        onLassoDelete = { lassoPts ->
                                                            val remaining = drawState.strokes.filterNot { isStrokeInsideLasso(it, lassoPts) }
                                                            val removed = drawState.strokes.size - remaining.size
                                                            if (removed > 0) {
                                                                drawState = drawState.copy(strokes = remaining)
                                                                InkStrokesStore.save(context, doc.id, remaining)
                                                                onToast("Removed $removed selected stroke(s)")
                                                            } else {
                                                                onToast("No ink strokes inside lasso")
                                                            }
                                                        },
                                                        modifier = Modifier.matchParentSize()
                                                    )

                                                    // Interactive Rotatable Drawing Ruler Stencil (Draw → Stencils → Ruler)
                                                    if (drawState.showRuler) {
                                                        DrawRulerStencilOverlay(
                                                            yOffsetPx = drawState.rulerYOffset,
                                                            angleDeg = drawState.rulerAngleDeg,
                                                            onMoveY = { dy ->
                                                                drawState = drawState.copy(
                                                                    rulerYOffset = (drawState.rulerYOffset + dy).coerceIn(20f, 1200f)
                                                                )
                                                            },
                                                            onRotate = { nextAngle ->
                                                                drawState = drawState.copy(rulerAngleDeg = nextAngle)
                                                            },
                                                            onClose = { drawState = drawState.copy(showRuler = false) }
                                                        )
                                                    }
                                                }
                                            }
                                        }
                                    }
                                }
                                // Automatic continuation page sheets when continuous typing/Enter overflows page height
                                items(overflowExtraPages, key = { "overflow_page_$it" }) { extraIdx ->
                                    val nextNum = pagedDocs.size + extraIdx + 1
                                    Surface(
                                        color = paperBgColor,
                                        shape = RoundedCornerShape(if (viewLayout == WriterViewLayout.WEB_LAYOUT) 4.dp else 2.dp),
                                        border = BorderStroke(1.dp, if (isDarkPaper) Color(0xFF334155) else chrome.border),
                                        modifier = Modifier
                                            .then(
                                                if (viewLayout == WriterViewLayout.WEB_LAYOUT) Modifier.fillMaxWidth()
                                                else Modifier.width(paperWidthDp)
                                            )
                                            .height(paperMinHeightDp)
                                            .shadow(if (viewLayout == WriterViewLayout.WEB_LAYOUT) 1.dp else 5.dp)
                                            .clickable(
                                                enabled = editMode != WriterEditMode.VIEWING,
                                                indication = null,
                                                interactionSource = remember { androidx.compose.foundation.interaction.MutableInteractionSource() }
                                            ) {
                                                onAddBlock(BlockType.PARAGRAPH, "")
                                                onToast("Added Page $nextNum")
                                            }
                                    ) {
                                        Box(modifier = Modifier.fillMaxSize().padding(effectiveMarginV)) {
                                            if (pageNumberPos == PageNumberPosition.BOTTOM_CENTER || pageNumberPos == PageNumberPosition.BOTTOM_RIGHT) {
                                                Text(
                                                    text = "Page $nextNum of $totalPageCount",
                                                    style = MaterialTheme.typography.labelSmall.copy(fontFamily = JetBrainsMonoFontFamily),
                                                    color = Color(0xFF64748B),
                                                    modifier = Modifier.align(
                                                        if (pageNumberPos == PageNumberPosition.BOTTOM_CENTER) Alignment.BottomCenter else Alignment.BottomEnd
                                                    )
                                                )
                                            }
                                        }
                                    }
                                }
                                }
                            }

                            // MS Word Desktop / Huawei WPS Office floating mini bar when text is selected
                            WriterSelectionMiniToolbar(
                                visible = !selectAllActive && activeSelectionText.isNotEmpty() && editMode != WriterEditMode.VIEWING,
                                block = selectedBlock,
                                accent = activeAccentColor,
                                onApplyBlock = applyBlockUpdate,
                                onCopy = {
                                    val cm = context.getSystemService(Context.CLIPBOARD_SERVICE) as? ClipboardManager
                                    cm?.setPrimaryClip(ClipData.newPlainText("CAM-Office", activeSelectionText))
                                    clipboardText = activeSelectionText
                                    onToast("Copied selection")
                                },
                                onCut = {
                                    val cm = context.getSystemService(Context.CLIPBOARD_SERVICE) as? ClipboardManager
                                    cm?.setPrimaryClip(ClipData.newPlainText("CAM-Office", activeSelectionText))
                                    clipboardText = activeSelectionText
                                    replaceActiveSelection("")
                                    onToast("Cut selection")
                                },
                                onPaste = {
                                    val cm = context.getSystemService(Context.CLIPBOARD_SERVICE) as? ClipboardManager
                                    val clip = cm?.primaryClip?.getItemAt(0)?.coerceToText(context)?.toString().orEmpty().ifBlank { clipboardText }
                                    if (clip.isNotEmpty()) {
                                        if (!replaceActiveSelection(clip)) {
                                            val blk = selectedBlock
                                            if (blk != null) onSaveBlock(blk.copy(text = blk.text + clip), true)
                                            else onAddBlock(BlockType.PARAGRAPH, clip)
                                        }
                                        onToast("Pasted")
                                    }
                                },
                                onComment = { showComments = true },
                                modifier = Modifier.align(Alignment.TopCenter).padding(top = 10.dp, start = 12.dp, end = 12.dp)
                            )

                            // Translucent Pinch-to-Zoom percentage HUD badge
                            WriterZoomHudBadge(
                                visible = showZoomHud,
                                zoomPercent = liveZoomPercent,
                                onReset100 = {
                                    liveZoomPercent = 100f
                                    onZoomChange(100L)
                                },
                                modifier = Modifier.align(Alignment.BottomCenter).padding(bottom = 14.dp)
                            )
                        }
                    }
                }

                // Right Selection Pane (Layout → Selection Pane)
                if (advLayout.showSelectionPane) {
                    WriterSelectionPane(
                        blocks = sortedBlocks,
                        selectedBlockId = selectedBlockId,
                        hiddenIds = advLayout.hiddenBlockIds,
                        onSelect = { id -> selectedBlockId = id },
                        onToggleHidden = { id ->
                            val next = if (id in advLayout.hiddenBlockIds) advLayout.hiddenBlockIds - id else advLayout.hiddenBlockIds + id
                            advLayout = advLayout.copy(hiddenBlockIds = next)
                        },
                        onMoveUp = { b -> onMoveBlock(b, true) },
                        onMoveDown = { b -> onMoveBlock(b, false) },
                        onDelete = onDeleteBlock,
                        onShowAll = { advLayout = advLayout.copy(hiddenBlockIds = emptySet()) },
                        onHideAll = { advLayout = advLayout.copy(hiddenBlockIds = sortedBlocks.map { it.id }.toSet()) },
                        onClose = { advLayout = advLayout.copy(showSelectionPane = false) },
                        modifier = Modifier.width(if (wide) 270.dp else 220.dp)
                    )
                }

                // Right Notes Pane (Footnotes & Endnotes)
                if (referencesState.showNotesPane) {
                    WriterNotesPane(
                        blocks = sortedBlocks,
                        onJumpToBlock = { bid -> selectedBlockId = bid },
                        onDeleteNote = onDeleteBlock,
                        onClose = { referencesState = referencesState.copy(showNotesPane = false) },
                        modifier = Modifier.width(if (wide) 270.dp else 220.dp)
                    )
                }

                // Right XML Mapping Pane (Developer → Mapping)
                if (developerState.showXmlMappingPane) {
                    WriterXmlMappingPane(
                        doc = doc,
                        blocks = sortedBlocks,
                        attachedTemplate = developerState.attachedTemplate,
                        onInsertXmlNode = { xmlTag ->
                            onAddBlock(BlockType.PARAGRAPH, xmlTag)
                            onToast("Inserted XML node")
                        },
                        onClose = { developerState = developerState.copy(showXmlMappingPane = false) },
                        modifier = Modifier.width(if (wide) 260.dp else 210.dp)
                    )
                }

                // Right Reviewing Pane (Vertical)
                if (reviewState.reviewingPaneMode == ReviewingPaneMode.VERTICAL) {
                    WriterReviewingPane(
                        mode = ReviewingPaneMode.VERTICAL,
                        blocks = sortedBlocks,
                        comments = comments,
                        trackChanges = trackChanges,
                        onJumpToBlock = { bid -> selectedBlockId = bid },
                        onAcceptAll = {
                            trackChanges = false
                            reviewState = reviewState.copy(markupMode = ReviewMarkupMode.NO_MARKUP)
                            onToast("Accepted all changes")
                        },
                        onRejectAll = {
                            trackChanges = false
                            reviewState = reviewState.copy(markupMode = ReviewMarkupMode.ORIGINAL)
                            onToast("Rejected all changes")
                        },
                        onClose = { reviewState = reviewState.copy(reviewingPaneMode = ReviewingPaneMode.CLOSED) },
                        modifier = Modifier.width(if (wide) 270.dp else 220.dp).fillMaxHeight()
                    )
                }

                // Right Comments Inspector
                if (showComments) {
                    CommentsInspectorPane(
                        comments = comments,
                        anchorPlaceholder = selectedBlock?.type?.label ?: "Document",
                        accent = WriterBlue,
                        onAddComment = onAddComment,
                        onToggleResolved = onToggleCommentResolved,
                        onDeleteComment = onDeleteComment,
                        onClose = { showComments = false },
                        modifier = Modifier.width(if (wide) 290.dp else 240.dp)
                    )
                }
            }
        }

        // Optional Horizontal Reviewing Pane above the thin Status Bar
        if (reviewState.reviewingPaneMode == ReviewingPaneMode.HORIZONTAL) {
            WriterReviewingPane(
                mode = ReviewingPaneMode.HORIZONTAL,
                blocks = sortedBlocks,
                comments = comments,
                trackChanges = trackChanges,
                onJumpToBlock = { bid -> selectedBlockId = bid },
                onAcceptAll = {
                    trackChanges = false
                    reviewState = reviewState.copy(markupMode = ReviewMarkupMode.NO_MARKUP)
                    onToast("Accepted all changes")
                },
                onRejectAll = {
                    trackChanges = false
                    reviewState = reviewState.copy(markupMode = ReviewMarkupMode.ORIGINAL)
                    onToast("Rejected all changes")
                },
                onClose = { reviewState = reviewState.copy(reviewingPaneMode = ReviewingPaneMode.CLOSED) },
                modifier = Modifier.fillMaxWidth()
            )
        }

        // Optional Split View Lower Pane (from View → Window → Split)
        if (viewState.splitViewActive) {
            Surface(
                color = MaterialTheme.colorScheme.surface,
                border = BorderStroke(1.dp, chrome.border),
                modifier = Modifier.fillMaxWidth().height(155.dp)
            ) {
                Column(modifier = Modifier.padding(horizontal = 16.dp, vertical = 6.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "Split View — ${doc.title}${if (viewState.syncScrolling) " (Sync)" else ""}",
                            style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                            color = WriterBlue
                        )
                        TextButton(onClick = { viewState = viewState.copy(splitViewActive = false) }) {
                            Text("Remove Split", fontSize = 11.sp)
                        }
                    }
                    HorizontalDivider(color = chrome.border)
                    Column(
                        modifier = Modifier
                            .weight(1f)
                            .fillMaxWidth()
                            .verticalScroll(rememberScrollState())
                            .padding(vertical = 6.dp),
                        verticalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        sortedBlocks.filter { !RichBlockCodec.isRichMarker(it.text) && it.text.isNotBlank() }.forEach { b ->
                            Text(
                                text = b.text,
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clickable { selectedBlockId = b.id }
                                    .padding(vertical = 2.dp)
                            )
                        }
                    }
                }
            }
        }

        // 4.5 Huawei WPS Office / MS Word Quick-Edit Strip (always handy even with ribbon collapsed or keyboard open)
        if (editMode != WriterEditMode.VIEWING && viewLayout != WriterViewLayout.FOCUS_MODE) {
            WriterWpsQuickEditStrip(
                block = selectedBlock,
                zoomPercent = liveZoomPercent,
                canEdit = reviewState.restrictMode != ReviewRestrictionMode.READ_ONLY && reviewState.restrictMode != ReviewRestrictionMode.COMMENTS_ONLY,
                accent = activeAccentColor,
                onUndo = onUndo,
                onRedo = onRedo,
                onApplyBlock = applyBlockUpdate,
                onSelectAll = {
                    selectAllActive = true
                    selectAllRevision++
                    onToast("Selected all text")
                },
                onDecreaseIndent = {
                    val next = (advLayout.indentLeftCm - 0.5f).coerceAtLeast(0f)
                    advLayout = advLayout.copy(indentLeftCm = next)
                },
                onIncreaseIndent = {
                    val next = (advLayout.indentLeftCm + 0.5f).coerceAtMost(8f)
                    advLayout = advLayout.copy(indentLeftCm = next)
                },
                onInsertPageBreak = {
                    onAddBlock(BlockType.PARAGRAPH, RichBlockCodec.PAGE_BREAK)
                    onToast("Inserted Page Break")
                },
                onResetZoom100 = {
                    liveZoomPercent = 100f
                    onZoomChange(100L)
                    onToast("Zoom reset to 100%")
                }
            )
        }

        // 5. Bottom Status Bar
        OfficeStatusBar(
            leftSummary = "Page 1 of $currentTotalPages  •  ${layout.paperSize.label} ${layout.orientation.label}  •  $wordCount words  •  $charCount chars",
            isSaving = isSaving,
            zoomPercent = liveZoomPercent.roundToLong().coerceIn(50L, 250L),
            onZoomChange = { nextZ ->
                val clamped = nextZ.coerceIn(50L, 250L)
                liveZoomPercent = clamped.toFloat()
                onZoomChange(clamped)
            },
            accent = WriterBlue
        )
    }

    // Dialogs
    if (showFileDialog) {
        FileBackstageDialog(
            doc = doc,
            layout = layout,
            wordCount = wordCount,
            blockCount = sortedBlocks.size,
            onDismiss = { showFileDialog = false },
            onSaveNow = {
                selectedBlock?.let { onSaveBlock(it, false) }
                val link = linkedTabletFile
                if (link != null && link.writable) {
                    scope.launch {
                        TabletFileLinkStore.saveToLinkedFile(context, doc.id, doc, sortedBlocks)
                            .onSuccess { updated ->
                                linkedTabletFile = updated
                                onToast("Saved to cloud & ${updated.name}")
                            }
                            .onFailure { onToast("Saved to cloud (tablet file write failed)") }
                    }
                } else {
                    onToast("Saved to cloud")
                }
            },
            onRename = onRenameDoc,
            onExportPdf = exportPdf,
            onSharePlainText = sharePlainText,
            onShowStats = { showWordCountDialog = true },
            onNewBlank = onNewBlankDoc,
            onOpenTabletFile = onOpenTabletFile,
            onOpenSaveAsFormats = { showSaveAsFormatDialog = true }
        )
    }
    if (showPageSetupDialog) {
        PageSetupDialog(
            layout = layout,
            adv = advLayout,
            onDismiss = { showPageSetupDialog = false },
            onApply = { nextLayout, nextAdv ->
                updateLayout(nextLayout)
                advLayout = nextAdv
                onToast("Page setup updated (${nextLayout.paperSize.label} ${nextLayout.orientation.label})")
            }
        )
    }
    if (showParagraphDialog) {
        ParagraphSetupDialog(
            adv = advLayout,
            onDismiss = { showParagraphDialog = false },
            onApply = { nextAdv ->
                advLayout = nextAdv
                onToast("Paragraph indents & spacing applied")
            }
        )
    }
    if (showSaveAsFormatDialog) {
        OfficeSaveAsFormatDialog(
            docTitle = doc.title,
            onDismiss = {
                showSaveAsFormatDialog = false
                if (pendingSaveFormat == null) pendingAfterSaveAction = null
            },
            onSelectFormat = { fmt ->
                if (fmt == OfficeDocumentFormat.PDF) {
                    TabletFileLinkStore.saveHeaderFooter(context, doc.id, headerText, footerText)
                    OfficeFormatEngine.exportWriterDocument(
                        context = context,
                        format = fmt,
                        doc = doc,
                        blocks = sortedBlocks,
                        headerText = headerText,
                        footerText = footerText
                    )
                        .onSuccess { fileName ->
                            savedContentSignature = currentContentSignature
                            onDirtyStateChanged(false)
                            onToast("Saved $fileName (${fmt.displayName})")
                            val nextAction = pendingAfterSaveAction
                            pendingAfterSaveAction = null
                            onClearPendingExit()
                            nextAction?.invoke()
                        }
                        .onFailure {
                            pendingAfterSaveAction = null
                            onToast("Export failed: ${it.localizedMessage}")
                        }
                } else {
                    pendingSaveFormat = fmt
                    val safeName = doc.title.replace(Regex("[^A-Za-z0-9._ -]"), "_").ifBlank { "CAM_Document" }
                    saveAsTabletLauncher.launch("$safeName.${fmt.extension}")
                }
            }
        )
    }
    if (pendingExitAction != null) {
        val linked = linkedTabletFile
        AlertDialog(
            onDismissRequest = onClearPendingExit,
            title = { Text("Save changes to \"${doc.title}\"?") },
            text = {
                Text(
                    if (linked != null && linked.writable) {
                        "Your latest changes haven't been saved to ${linked.name} yet. Choose Save to update it, Save As to pick a new location on your tablet, or Don't Save to discard changes."
                    } else {
                        "This document hasn't been saved to a location on your tablet yet. Choose Save or Save As to pick the file format and folder where you want to save it."
                    }
                )
            },
            confirmButton = {
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    TextButton(
                        onClick = {
                            pendingAfterSaveAction = pendingExitAction
                            showSaveAsFormatDialog = true
                        }
                    ) { Text("Save As…") }
                    Button(
                        onClick = {
                            val afterAction = pendingExitAction
                            if (linked != null && linked.writable) {
                                scope.launch {
                                    TabletFileLinkStore.saveHeaderFooter(context, doc.id, headerText, footerText)
                                    TabletFileLinkStore.saveToLinkedFile(context, doc.id, doc, sortedBlocks)
                                        .onSuccess { updated ->
                                            linkedTabletFile = updated
                                            savedContentSignature = currentContentSignature
                                            onDirtyStateChanged(false)
                                            onToast("Saved ${updated.name}")
                                            onClearPendingExit()
                                            afterAction()
                                        }
                                        .onFailure {
                                            onToast("Could not save in place; choose a save location")
                                            pendingAfterSaveAction = afterAction
                                            showSaveAsFormatDialog = true
                                        }
                                }
                            } else {
                                pendingAfterSaveAction = afterAction
                                showSaveAsFormatDialog = true
                            }
                        }
                    ) { Text("Save") }
                }
            },
            dismissButton = {
                Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                    TextButton(
                        onClick = {
                            val afterAction = pendingExitAction
                            savedContentSignature = currentContentSignature
                            onDirtyStateChanged(false)
                            onClearPendingExit()
                            afterAction()
                        },
                        colors = ButtonDefaults.textButtonColors(contentColor = Color(0xFFDC2626))
                    ) { Text("Don't Save") }
                    TextButton(onClick = onClearPendingExit) { Text("Cancel") }
                }
            }
        )
    }
    if (showFootnoteSettingsDialog) {
        FootnoteSettingsDialog(
            options = referencesState.footnoteOptions,
            onDismiss = { showFootnoteSettingsDialog = false },
            onApply = { opts ->
                referencesState = referencesState.copy(footnoteOptions = opts)
                onToast("Footnote settings updated (${opts.numberFormat})")
            }
        )
    }
    if (showAddSourceDialog) {
        AddSourceDialog(
            onDismiss = { showAddSourceDialog = false },
            onAdd = { src, citeNow ->
                val updatedSources = referencesState.sources + src
                referencesState = referencesState.copy(sources = updatedSources)
                ReferenceSourcesStore.save(context, doc.id, updatedSources)
                if (citeNow) {
                    val cite = src.formatInText(referencesState.style, updatedSources.size)
                    val target = selectedBlock
                    if (target != null && !RichBlockCodec.isRichMarker(target.text) && target.type != BlockType.DIVIDER) {
                        val sep = if (target.text.isBlank() || target.text.endsWith(" ")) "" else " "
                        onSaveBlock(target.copy(text = "${target.text}$sep$cite"), true)
                    } else {
                        onAddBlock(BlockType.PARAGRAPH, cite)
                    }
                    onToast("Saved source & inserted $cite")
                }
            }
        )
    }
    if (showManageSourcesDialog) {
        ManageSourcesDialog(
            sources = referencesState.sources,
            style = referencesState.style,
            onDismiss = { showManageSourcesDialog = false },
            onAddNew = { showAddSourceDialog = true },
            onCite = { src ->
                val idx = (referencesState.sources.indexOfFirst { it.id == src.id } + 1).coerceAtLeast(1)
                val cite = src.formatInText(referencesState.style, idx)
                val target = selectedBlock
                if (target != null && !RichBlockCodec.isRichMarker(target.text) && target.type != BlockType.DIVIDER) {
                    val sep = if (target.text.isBlank() || target.text.endsWith(" ")) "" else " "
                    onSaveBlock(target.copy(text = "${target.text}$sep$cite"), true)
                } else {
                    onAddBlock(BlockType.PARAGRAPH, cite)
                }
                onToast("Inserted citation $cite")
            },
            onDelete = { srcId ->
                val updatedSources = referencesState.sources.filterNot { it.id == srcId }
                referencesState = referencesState.copy(sources = updatedSources)
                ReferenceSourcesStore.save(context, doc.id, updatedSources)
                onToast("Source removed")
            }
        )
    }
    if (showInsertCaptionDialog) {
        InsertCaptionDialog(
            blocks = sortedBlocks,
            onDismiss = { showInsertCaptionDialog = false },
            onInsert = { cap ->
                onAddBlock(BlockType.PARAGRAPH, cap)
                onToast("Inserted caption")
            }
        )
    }
    if (showMarkIndexDialog) {
        MarkIndexEntryDialog(
            initialText = selectedBlock?.text?.takeIf { !RichBlockCodec.isRichMarker(it) }.orEmpty(),
            onDismiss = { showMarkIndexDialog = false },
            onMark = { marker ->
                onAddBlock(BlockType.PARAGRAPH, marker)
                onToast("Index entry marked")
            }
        )
    }
    if (showMarkAuthorityDialog) {
        MarkAuthorityDialog(
            initialText = selectedBlock?.text?.takeIf { !RichBlockCodec.isRichMarker(it) }.orEmpty(),
            onDismiss = { showMarkAuthorityDialog = false },
            onMark = { marker ->
                onAddBlock(BlockType.PARAGRAPH, marker)
                onToast("Authority citation marked")
            }
        )
    }
    if (showEnvelopesDialog) {
        val defaultDelivery = mailingsState.currentRecipient?.let { "${it.fullName}\n${it.company}\n${it.address}\n${it.city}" }.orEmpty()
        EnvelopesDialog(
            defaultDelivery = defaultDelivery,
            onDismiss = { showEnvelopesDialog = false },
            onInsert = { txt ->
                onAddBlock(BlockType.CALLOUT, txt)
                onToast("Envelope added to document")
            }
        )
    }
    if (showLabelsDialog) {
        val defaultAddr = mailingsState.currentRecipient?.let { "${it.fullName}\n${it.company}\n${it.city}" }.orEmpty()
        LabelsDialog(
            defaultAddress = defaultAddr,
            onDismiss = { showLabelsDialog = false },
            onInsert = { tbl ->
                onAddBlock(if (tbl.contains("|")) BlockType.TABLE else BlockType.CALLOUT, tbl)
                onToast("Labels inserted")
            }
        )
    }
    if (showNewRecipientDialog) {
        NewRecipientDialog(
            onDismiss = { showNewRecipientDialog = false },
            onAdd = { r ->
                val updated = mailingsState.recipients + r
                mailingsState = mailingsState.copy(recipients = updated, activeRecordIndex = updated.lastIndex.coerceAtLeast(0))
                onToast("Added recipient: ${r.fullName}")
            }
        )
    }
    if (showEditRecipientsDialog) {
        EditRecipientListDialog(
            recipients = mailingsState.recipients,
            onDismiss = { showEditRecipientsDialog = false },
            onAddNew = { showNewRecipientDialog = true },
            onUpdate = { updated ->
                mailingsState = mailingsState.copy(recipients = updated, activeRecordIndex = 0)
            }
        )
    }
    if (showGreetingLineDialog) {
        GreetingLineDialog(
            onDismiss = { showGreetingLineDialog = false },
            onInsert = { line ->
                onAddBlock(BlockType.PARAGRAPH, line)
                onToast("Greeting line inserted")
            }
        )
    }
    if (showMatchFieldsDialog) {
        MatchFieldsDialog(
            mapping = mailingsState.fieldMapping,
            onDismiss = { showMatchFieldsDialog = false },
            onSave = { next ->
                mailingsState = mailingsState.copy(fieldMapping = next)
                onToast("Field mappings saved")
            }
        )
    }
    if (showFindRecipientDialog) {
        FindRecipientDialog(
            recipients = mailingsState.activeRecipients,
            onDismiss = { showFindRecipientDialog = false },
            onFound = { idx ->
                if (idx >= 0) {
                    mailingsState = mailingsState.copy(activeRecordIndex = idx, previewResults = true)
                    onToast("Found recipient #${idx + 1}")
                } else {
                    onToast("No matching recipient found")
                }
            }
        )
    }
    mailMergeErrors?.let { issues ->
        AlertDialog(
            onDismissRequest = { mailMergeErrors = null },
            title = { Text("Mail Merge Error Check") },
            text = {
                Text(
                    if (issues.isEmpty()) "No merge errors detected. All active recipients and merge fields are valid."
                    else issues.joinToString("\n• ", prefix = "• "),
                    style = MaterialTheme.typography.bodySmall
                )
            },
            confirmButton = { TextButton(onClick = { mailMergeErrors = null }) { Text("OK") } }
        )
    }
    if (showSpellingDialog) {
        ReviewSpellingGrammarDialog(
            blocks = sortedBlocks,
            mode = activeProofingMode,
            onDismiss = { showSpellingDialog = false },
            onApplyFix = { blockId, badWord, replacement ->
                sortedBlocks.firstOrNull { it.id == blockId }?.let { b ->
                    val updated = if (badWord == b.text.trimEnd()) replacement else b.text.replaceFirst(badWord, replacement)
                    onSaveBlock(b.copy(text = updated), true)
                    onToast("Fixed: \"$replacement\"")
                }
            },
            onJumpToBlock = { bid -> selectedBlockId = bid }
        )
    }
    if (showThesaurusDialog) {
        val sampleWord = selectedBlock?.text?.split(Regex("\\s+"))
            ?.firstOrNull { it.replace(Regex("[^A-Za-z]"), "").length >= 3 }
            ?.replace(Regex("[^A-Za-z]"), "")
            .orEmpty()
        ReviewThesaurusDialog(
            initialWord = sampleWord.ifBlank { "good" },
            onDismiss = { showThesaurusDialog = false },
            onReplaceWord = { oldWord, newWord ->
                val target = selectedBlock
                if (target != null && oldWord.isNotBlank() && target.text.contains(oldWord, ignoreCase = true)) {
                    onSaveBlock(target.copy(text = target.text.replaceFirst(Regex("\\b${Regex.escape(oldWord)}\\b", RegexOption.IGNORE_CASE), newWord)), true)
                    onToast("Replaced \"$oldWord\" with \"$newWord\"")
                } else {
                    clipboardText = newWord
                    onToast("Copied synonym \"$newWord\"")
                }
            }
        )
    }
    if (showAccessibilityDialog) {
        ReviewAccessibilityDialog(
            blocks = sortedBlocks,
            docTitle = doc.title,
            onDismiss = { showAccessibilityDialog = false },
            onJumpToBlock = { bid -> selectedBlockId = bid }
        )
    }
    if (showTranslateDialog) {
        val src = if (translateSelectionOnly) {
            selectedBlock?.text?.takeIf { !RichBlockCodec.isRichMarker(it) }.orEmpty()
        } else {
            sortedBlocks.filter { !RichBlockCodec.isRichMarker(it.text) }.joinToString("\n") { it.text }
        }
        ReviewTranslateDialog(
            selectionOnly = translateSelectionOnly,
            sourceText = src,
            onDismiss = { showTranslateDialog = false },
            onInsertTranslation = { tr ->
                val target = selectedBlock
                if (translateSelectionOnly && target != null && !RichBlockCodec.isRichMarker(target.text)) {
                    onSaveBlock(target.copy(text = tr), true)
                    onToast("Translated block updated")
                } else {
                    onAddBlock(BlockType.PARAGRAPH, tr)
                    onToast("Inserted translation")
                }
            }
        )
    }
    if (showLanguageDialog) {
        ReviewLanguageDialog(
            currentLanguage = reviewState.proofingLanguage,
            onDismiss = { showLanguageDialog = false },
            onSelect = { lang ->
                reviewState = reviewState.copy(proofingLanguage = lang)
                onToast("Proofing language: $lang")
            }
        )
    }
    if (showCompareDialog) {
        val docText = sortedBlocks.filter { !RichBlockCodec.isRichMarker(it.text) }.joinToString("\n") { it.text }
        ReviewCompareDialog(
            currentDocumentText = docText,
            onDismiss = { showCompareDialog = false }
        )
    }
    if (showRestrictEditingDialog) {
        ReviewRestrictEditingDialog(
            currentMode = reviewState.restrictMode,
            hasPin = reviewState.restrictPin.isNotBlank(),
            onDismiss = { showRestrictEditingDialog = false },
            onApply = { mode, pin ->
                if (reviewState.restrictPin.isNotBlank() && mode == ReviewRestrictionMode.NONE && pin != reviewState.restrictPin) {
                    onToast("Incorrect PIN — protection remains active")
                } else {
                    reviewState = reviewState.copy(
                        restrictMode = mode,
                        restrictPin = if (mode == ReviewRestrictionMode.NONE) "" else pin.ifBlank { reviewState.restrictPin }
                    )
                    when (mode) {
                        ReviewRestrictionMode.READ_ONLY -> editMode = WriterEditMode.VIEWING
                        ReviewRestrictionMode.COMMENTS_ONLY -> {
                            editMode = WriterEditMode.REVIEWING
                            showComments = true
                        }
                        ReviewRestrictionMode.TRACKED_CHANGES -> {
                            trackChanges = true
                            editMode = WriterEditMode.EDITING
                        }
                        ReviewRestrictionMode.NONE -> editMode = WriterEditMode.EDITING
                    }
                    onToast("Protection: ${mode.label}")
                }
            }
        )
    }
    if (showDefinedTermsDialog) {
        ReviewDefinedTermsDialog(
            blocks = sortedBlocks,
            onDismiss = { showDefinedTermsDialog = false },
            onJumpToBlock = { bid -> selectedBlockId = bid }
        )
    }
    if (showLinkedNotesDialog) {
        ReviewLinkedNotesDialog(
            notes = linkedNotes,
            onDismiss = { showLinkedNotesDialog = false },
            onAddNote = { title, content ->
                val next = listOf(LinkedNoteEntry(title = title, content = content)) + linkedNotes
                linkedNotes = next
                LinkedNotesStore.save(context, doc.id, next)
                onToast("Linked note saved")
            },
            onDeleteNote = { id ->
                val next = linkedNotes.filterNot { it.id == id }
                linkedNotes = next
                LinkedNotesStore.save(context, doc.id, next)
                onToast("Linked note removed")
            }
        )
    }
    if (showMarkupOptionsDialog) {
        ReviewMarkupOptionsDialog(
            state = reviewState,
            onDismiss = { showMarkupOptionsDialog = false },
            onApply = { updated ->
                reviewState = updated
                onToast("Markup options updated")
            }
        )
    }
    if (showZoomDialog) {
        ViewZoomDialog(
            currentZoom = doc.zoomPercent,
            currentFit = viewState.zoomFitMode,
            onDismiss = { showZoomDialog = false },
            onApply = { zoom, fit ->
                viewState = viewState.copy(zoomFitMode = fit)
                onZoomChange(zoom)
                onToast("Zoom set to $zoom%")
            }
        )
    }
    if (showMacrosDialog) {
        ViewMacrosDialog(
            macros = macrosList,
            onDismiss = { showMacrosDialog = false },
            onRunMacro = { macro ->
                onAddBlock(BlockType.PARAGRAPH, macro.insertText)
                onToast("Ran macro: ${macro.name}")
            },
            onCreateMacro = { name, desc, text ->
                val updated = macrosList + WriterViewMacro(name = name, description = desc, insertText = text, builtIn = false)
                macrosList = updated
                WriterMacrosStore.saveCustom(context, updated)
                onToast("Saved macro: $name")
            },
            onDeleteMacro = { id ->
                val updated = macrosList.filterNot { it.id == id }
                macrosList = updated
                WriterMacrosStore.saveCustom(context, updated)
                onToast("Macro deleted")
            }
        )
    }
    if (showPropertiesDialog) {
        ViewPropertiesDialog(
            doc = doc,
            layout = layout,
            wordCount = wordCount,
            charCount = charCount,
            blockCount = sortedBlocks.size,
            proofingLanguage = reviewState.proofingLanguage,
            linkedFileName = linkedTabletFile?.name,
            onDismiss = { showPropertiesDialog = false }
        )
    }
    if (showVisualBasicDialog) {
        DeveloperVisualBasicDialog(
            docTitle = doc.title,
            onDismiss = { showVisualBasicDialog = false },
            onRunScript = { name, outputText ->
                onAddBlock(BlockType.PARAGRAPH, outputText)
                onToast("Ran $name")
            }
        )
    }
    if (showMacroSecurityDialog) {
        DeveloperMacroSecurityDialog(
            current = developerState.macroSecurity,
            onDismiss = { showMacroSecurityDialog = false },
            onSelect = { lvl ->
                developerState = developerState.copy(macroSecurity = lvl)
                onToast("Macro security: ${lvl.label}")
            }
        )
    }
    if (showWordAddInsDialog) {
        DeveloperAddInsDialog(
            title = "Word Add-ins & Global Templates",
            items = listOf("CAM-Office Spell Helper", "Khmer Font Utility", "APA Citation Pack", "Legal Numbering Tools"),
            enabledItems = developerState.enabledWordAddIns,
            onDismiss = { showWordAddInsDialog = false },
            onSave = { updated ->
                developerState = developerState.copy(enabledWordAddIns = updated)
                onToast("Word add-ins updated (${updated.size} enabled)")
            }
        )
    }
    if (showComAddInsDialog) {
        DeveloperAddInsDialog(
            title = "COM Add-ins",
            items = listOf("PDF Maker Bridge", "Office Format Sync", "Signature Certificate Plugin", "Barcode & QR Helper"),
            enabledItems = developerState.enabledComAddIns,
            onDismiss = { showComAddInsDialog = false },
            onSave = { updated ->
                developerState = developerState.copy(enabledComAddIns = updated)
                onToast("COM add-ins updated (${updated.size} enabled)")
            }
        )
    }
    if (showControlPropertiesDialog) {
        DeveloperControlPropertiesDialog(
            title = developerState.controlTitle,
            tag = developerState.controlTag,
            locked = developerState.controlLocked,
            onDismiss = { showControlPropertiesDialog = false },
            onApply = { title, tag, locked ->
                developerState = developerState.copy(controlTitle = title, controlTag = tag, controlLocked = locked)
                onToast("Updated control properties ($title)")
            }
        )
    }
    if (showTemplateDialog) {
        DeveloperTemplateDialog(
            currentTemplate = developerState.attachedTemplate,
            onDismiss = { showTemplateDialog = false },
            onSelect = { tpl ->
                developerState = developerState.copy(attachedTemplate = tpl)
                onToast("Attached template: $tpl")
            }
        )
    }
    if (viewState.showImmersiveReader) {
        Dialog(
            onDismissRequest = { viewState = viewState.copy(showImmersiveReader = false) },
            properties = DialogProperties(usePlatformDefaultWidth = false)
        ) {
            ImmersiveReaderOverlay(
                docTitle = doc.title,
                blocks = sortedBlocks,
                isReadingAloud = reviewState.isReadingAloud,
                onToggleReadAloud = triggerReadAloud,
                onClose = { viewState = viewState.copy(showImmersiveReader = false) }
            )
        }
    }
    if (showCustomWatermarkDialog) {
        CustomWatermarkDialog(
            currentText = designState.customWatermark,
            onDismiss = { showCustomWatermarkDialog = false },
            onApply = { txt ->
                designState = designState.copy(customWatermark = txt)
                if (txt.isBlank()) updateLayout(layout.copy(watermark = WatermarkPreset.NONE))
                onToast(if (txt.isBlank()) "Watermark removed" else "Watermark updated")
            }
        )
    }
    if (showPageBordersDialog) {
        PageBordersDialog(
            current = designState.border,
            accentHex = designState.palette.primaryHex,
            onDismiss = { showPageBordersDialog = false },
            onApply = { cfg ->
                designState = designState.copy(border = cfg)
                showPageBorder = cfg.setting != "NONE"
                onToast("Page borders updated")
            }
        )
    }
    if (showTableDialog) {
        InsertTableDialog(
            onDismiss = { showTableDialog = false },
            onInsert = { tableText -> onAddBlock(BlockType.TABLE, tableText) }
        )
    }
    if (showHeaderFooterDialog) {
        HeaderFooterDialog(
            currentHeader = headerText,
            currentFooter = footerText,
            showPageNumbers = pageNumberPos != PageNumberPosition.HIDDEN,
            onDismiss = { showHeaderFooterDialog = false },
            onApply = { h, f, pn ->
                headerText = h
                footerText = f
                TabletFileLinkStore.saveHeaderFooter(context, doc.id, h, f)
                pageNumberPos = if (pn) PageNumberPosition.BOTTOM_RIGHT else PageNumberPosition.HIDDEN
                onToast("Header & Footer updated")
            }
        )
    }
    if (showFontPickerDialog) {
        TabletFontPickerDialog(
            currentFontId = activeBlockFontId,
            refreshNonce = fontRefreshNonce,
            onDismiss = { showFontPickerDialog = false },
            onSelectFont = { entry, applyAsDefault ->
                if (applyAsDefault) {
                    TabletFontManager.setDocDefaultFontId(context, doc.id, entry.id)
                    docDefaultFontId = entry.id
                    onToast("Default document font set to ${entry.displayName}")
                } else {
                    selectedBlock?.let { blk ->
                        TabletFontManager.setBlockFontId(context, blk.id, entry.id)
                        blockFontOverrides[blk.id] = entry.id
                        onSaveBlock(blk.copy(fontFamily = entry.fallbackFamily.name), true)
                    }
                    onToast("Applied font: ${entry.displayName}")
                }
            },
            onImportFontClick = {
                fontImportLauncher.launch(arrayOf("font/*", "application/x-font-ttf", "application/x-font-otf", "application/octet-stream"))
            }
        )
    }
    if (showCoverPageDialog) {
        CoverPageDialog(onDismiss = { showCoverPageDialog = false }) { title, subtitle, style ->
            onAddBlock(BlockType.TITLE, RichBlockCodec.wordArt(style, title))
            onAddBlock(BlockType.CALLOUT, subtitle)
            onAddBlock(BlockType.PARAGRAPH, RichBlockCodec.PAGE_BREAK)
            onUpdatePageCount(doc.pageCount + 1L)
            onToast("Cover page inserted")
        }
    }
    if (showShapesDialog) {
        ShapesDialog(onDismiss = { showShapesDialog = false }) { kind, label, hex ->
            onAddBlock(BlockType.PARAGRAPH, RichBlockCodec.shape(kind, label, hex))
            onToast("Shape inserted")
        }
    }
    if (showIconsDialog) {
        IconPickerDialog(isPack = false, onDismiss = { showIconsDialog = false }) { sym, label, hex ->
            onAddBlock(BlockType.PARAGRAPH, RichBlockCodec.iconBadge(sym, label, hex))
            onToast("Icon inserted")
        }
    }
    if (showIconPackDialog) {
        IconPickerDialog(isPack = true, onDismiss = { showIconPackDialog = false }) { sym, label, hex ->
            onAddBlock(BlockType.PARAGRAPH, RichBlockCodec.iconBadge(sym, label, hex))
            onToast("Icon Pack badge inserted")
        }
    }
    if (showModel3DDialog) {
        Model3DDialog(onDismiss = { showModel3DDialog = false }) { kind, label ->
            onAddBlock(BlockType.PARAGRAPH, RichBlockCodec.model3D(kind, label))
            onToast("3D Model inserted")
        }
    }
    if (showSmartArtDialog) {
        SmartArtDialog(onDismiss = { showSmartArtDialog = false }) { layoutType, csv ->
            onAddBlock(BlockType.PARAGRAPH, RichBlockCodec.smartArt(layoutType, csv))
            onToast("SmartArt inserted")
        }
    }
    if (showChartDialog) {
        ChartBuilderDialog(onDismiss = { showChartDialog = false }) { kind, title, csv ->
            onAddBlock(BlockType.PARAGRAPH, RichBlockCodec.chart(kind, title, csv))
            onToast("Chart inserted")
        }
    }
    if (showOnlineVideoDialog) {
        OnlineVideoDialog(onDismiss = { showOnlineVideoDialog = false }) { url, title ->
            onAddBlock(BlockType.PARAGRAPH, RichBlockCodec.video(url, title))
            onToast("Online video link inserted")
        }
    }
    if (showLinkDialog) {
        HyperlinkDialog(onDismiss = { showLinkDialog = false }) { url, label ->
            onAddBlock(BlockType.PARAGRAPH, RichBlockCodec.link(url, label))
            onToast("Link inserted")
        }
    }
    if (showBookmarkDialog) {
        BookmarkDialog(onDismiss = { showBookmarkDialog = false }) { name, note ->
            onAddBlock(BlockType.PARAGRAPH, RichBlockCodec.bookmark(name, note))
            onToast("Bookmark \"$name\" added")
        }
    }
    if (showCrossRefDialog) {
        CrossReferenceDialog(sortedBlocks, onDismiss = { showCrossRefDialog = false }) { targetId, label ->
            onAddBlock(BlockType.PARAGRAPH, RichBlockCodec.crossRef(targetId, label))
            onToast("Cross-reference inserted")
        }
    }
    if (showTextBoxDialog) {
        TextBoxDialog(onDismiss = { showTextBoxDialog = false }) { style, body ->
            onAddBlock(BlockType.PARAGRAPH, RichBlockCodec.textBox(style, body))
            onToast("Text Box inserted")
        }
    }
    if (showQuickPartsDialog) {
        QuickPartsDialog(doc.title, layout.paperSize.label, onDismiss = { showQuickPartsDialog = false }) { text ->
            onAddBlock(BlockType.CALLOUT, text)
            onToast("Quick Part inserted")
        }
    }
    if (showWordArtDialog) {
        WordArtDialog(onDismiss = { showWordArtDialog = false }) { style, text ->
            onAddBlock(BlockType.TITLE, RichBlockCodec.wordArt(style, text))
            onToast("WordArt inserted")
        }
    }
    if (showDateTimeDialog) {
        DateTimeDialog(onDismiss = { showDateTimeDialog = false }) { dateStr ->
            val target = selectedBlock
            if (target != null && !RichBlockCodec.isRichMarker(target.text) && target.type != BlockType.DIVIDER) {
                val sep = if (target.text.isBlank()) "" else " "
                onSaveBlock(target.copy(text = "${target.text}$sep$dateStr"), true)
            } else {
                onAddBlock(BlockType.PARAGRAPH, dateStr)
            }
            onToast("Date inserted")
        }
    }
    if (showObjectDialog) {
        ObjectEmbedDialog(
            onDismiss = { showObjectDialog = false },
            onInsertCode = { title, payload ->
                onAddBlock(BlockType.PARAGRAPH, RichBlockCodec.embedObject("CODE", title, payload))
                onToast("Object inserted")
            },
            onPickFile = {
                objectFileLauncher.launch(arrayOf("text/*", "application/json", "application/xml"))
            }
        )
    }
    if (showEquationDialog) {
        EquationDialog(onDismiss = { showEquationDialog = false }) { formula, caption ->
            onAddBlock(BlockType.PARAGRAPH, RichBlockCodec.equation(formula, caption))
            onToast("Equation inserted")
        }
    }
    if (showSymbolDialog) {
        SymbolPickerDialog(onDismiss = { showSymbolDialog = false }) { sym ->
            val target = selectedBlock
            if (target != null && !RichBlockCodec.isRichMarker(target.text) && target.type != BlockType.DIVIDER) {
                onSaveBlock(target.copy(text = "${target.text}$sym"), true)
            } else {
                onAddBlock(BlockType.PARAGRAPH, sym)
            }
            onToast("Symbol $sym inserted")
        }
    }
    if (showESignatureDialog) {
        ESignatureDialog(onDismiss = { showESignatureDialog = false }) { name, role, dateStr, strokes ->
            onAddBlock(BlockType.PARAGRAPH, RichBlockCodec.signature(name, role, dateStr, strokes))
            onToast("eSignature field inserted")
        }
    }
    if (showProofingDialog) {
        EditorProofingDialog(
            blocks = sortedBlocks,
            wordCount = wordCount,
            charCount = charCount,
            onDismiss = { showProofingDialog = false },
            onJumpToBlock = { id -> selectedBlockId = id }
        )
    }
    if (showMailMergeDialog) {
        MailMergeDialog(
            onDismiss = { showMailMergeDialog = false },
            onInsertTemplateLetter = { r ->
                onAddBlock(
                    BlockType.PARAGRAPH,
                    "Dear ${r.firstName},\n\nThank you for collaborating with us in your role as ${r.role} at ${r.company}. Please review the attached A4 document and confirm your approval.\n\nBest regards,\nCAM-Office Team"
                )
                onToast("Mail merge letter inserted")
            }
        )
    }
    if (showAddInsDialog) {
        AddInsDialog(
            onDismiss = { showAddInsDialog = false },
            onInsertBlock = { label, text ->
                val type = if (label.contains("Table", ignoreCase = true)) BlockType.TABLE else BlockType.CALLOUT
                onAddBlock(type, text)
                onToast("Inserted $label")
            }
        )
    }
    if (showHelpDialog) {
        HelpShortcutsDialog(onDismiss = { showHelpDialog = false })
    }
    if (showSearchDialog) {
        SearchCommandsDialog(
            onDismiss = { showSearchDialog = false },
            onJumpTab = { t ->
                selectedTab = t
                if (viewLayout == WriterViewLayout.FOCUS_MODE) viewLayout = WriterViewLayout.PRINT_LAYOUT
            },
            onOpenFind = { showFindBar = true },
            onExportPdf = exportPdf,
            onOpenProofing = { showProofingDialog = true }
        )
    }
    if (showWordCountDialog) {
        AlertDialog(
            onDismissRequest = { showWordCountDialog = false },
            title = { Text("Document Statistics") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    StatLine("Paper Setup", "${layout.paperSize.label} (${layout.paperSize.sizeMm})")
                    StatLine("Orientation", layout.orientation.label)
                    StatLine("Blocks / Paragraphs", "${sortedBlocks.size}")
                    StatLine("Words", "$wordCount")
                    StatLine("Characters", "$charCount")
                    StatLine("Est. Reading Time", "${(wordCount / 200).coerceAtLeast(1)} min")
                    StatLine("Review Comments", "${comments.size} ($openCommentsCount open)")
                }
            },
            confirmButton = { Button(onClick = { showWordCountDialog = false }) { Text("Done") } }
        )
    }

    // Draw tab dialogs
    if (showDrawAddPenDialog) {
        DrawAddPenDialog(
            initialKind = pendingDrawPenKind,
            onDismiss = { showDrawAddPenDialog = false },
            onAdd = { spec ->
                drawState = drawState.copy(
                    pens = drawState.pens + spec,
                    activeTool = DrawToolType.PEN,
                    activePenId = spec.id
                )
                showDrawAddPenDialog = false
                onToast("Added ${spec.label}")
            }
        )
    }
    if (showInkToMathDialog) {
        DrawInkToMathDialog(
            onDismiss = { showInkToMathDialog = false },
            onInsertEquation = { expr ->
                onAddBlock(BlockType.PARAGRAPH, RichBlockCodec.equation(expr, "Ink Equation"))
                showInkToMathDialog = false
                onToast("Inserted equation")
            }
        )
    }
    if (showInkHelpDialog) {
        DrawInkHelpDialog(onDismiss = { showInkHelpDialog = false })
    }
    }
}

@Composable
private fun StatLine(label: String, value: String) {
    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
        Text(label, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
        Text(value, style = MaterialTheme.typography.labelLarge.copy(fontFamily = JetBrainsMonoFontFamily))
    }
}

@Composable
private fun WriterBlockEditorRow(
    block: WriterBlock,
    index: Int,
    listNumber: Int = index + 1,
    isSelected: Boolean,
    readOnly: Boolean,
    showMarks: Boolean,
    trackChanges: Boolean,
    dropCapMode: DropCapMode,
    resolvedFontFamily: FontFamily,
    borderMode: WriterBorderMode,
    subscriptActive: Boolean,
    superscriptActive: Boolean,
    lineSpacing: Float,
    themeAccent: Color,
    styleSet: WriterStyleSet,
    isDarkPaper: Boolean,
    isFreeFormTail: Boolean,
    isOnlyBlankBlock: Boolean,
    focusRequester: FocusRequester?,
    selectAllRevision: Int = 0,
    zoomScale: Float = 1f,
    advLayout: WriterAdvancedLayoutState = WriterAdvancedLayoutState(),
    mergePreviewRecipient: MailingRecipient? = null,
    highlightMergeFields: Boolean = false,
    onSelect: () -> Unit,
    onSelectionChanged: (String, TextRange, String) -> Unit = { _, _, _ -> },
    onClearSelectAll: () -> Unit = {},
    onJumpToBlock: (String) -> Unit,
    onSave: (WriterBlock) -> Unit,
    onMoveUp: () -> Unit,
    onMoveDown: () -> Unit,
    onDelete: () -> Unit,
    onToast: (String) -> Unit
) {
    val context = LocalContext.current
    var tfv by remember(block.id, block.text) {
        mutableStateOf(TextFieldValue(text = block.text, selection = TextRange(block.text.length)))
    }
    val localText = tfv.text

    LaunchedEffect(selectAllRevision) {
        if (selectAllRevision > 0 && !RichBlockCodec.isRichMarker(block.text) && block.type != BlockType.DIVIDER) {
            tfv = tfv.copy(selection = TextRange(0, tfv.text.length))
        }
    }

    LaunchedEffect(localText) {
        if (!readOnly && !RichBlockCodec.isRichMarker(block.text) && localText != block.text) {
            kotlinx.coroutines.delay(550)
            onSave(block.copy(text = localText))
        }
    }

    val isHeading = block.type in listOf(BlockType.TITLE, BlockType.H1, BlockType.H2, BlockType.H3)
    val textAlign = when {
        styleSet.titleCentered && block.type in listOf(BlockType.TITLE, BlockType.H1) -> TextAlign.Center
        block.alignMode == TextAlignMode.CENTER -> TextAlign.Center
        block.alignMode == TextAlignMode.RIGHT -> TextAlign.End
        block.alignMode == TextAlignMode.JUSTIFY -> TextAlign.Justify
        else -> TextAlign.Start
    }
    val textColor = when {
        trackChanges -> if (isDarkPaper) Color(0xFFFCA5A5) else Color(0xFFB91C1C)
        block.checked && block.type == BlockType.CHECKLIST -> Color(0xFF94A3B8)
        isDarkPaper && (block.textColorHex.isBlank() || block.textColorHex.equals("#111827", true) || block.textColorHex.equals("#0F172A", true) || block.textColorHex.equals("#1F2937", true)) -> Color(0xFFF8FAFC)
        else -> parseHexColor(block.textColorHex, if (isDarkPaper) Color(0xFFF8FAFC) else PaperInk)
    }
    val hasMergeTokens = localText.contains("«") || localText.contains("{{")
    val bgColor = when {
        block.highlightHex.isNotBlank() -> parseHexColor(block.highlightHex, Color.Transparent)
        highlightMergeFields && hasMergeTokens -> Color(0xFFFEF08A).copy(alpha = if (isDarkPaper) 0.35f else 0.55f)
        styleSet.shadedHeading && isHeading -> themeAccent.copy(alpha = if (isDarkPaper) 0.24f else 0.12f)
        block.type == BlockType.CALLOUT -> themeAccent.copy(alpha = 0.08f)
        block.type == BlockType.TABLE -> if (isDarkPaper) Color(0xFF334155) else Color(0xFFF8FAFC)
        else -> Color.Transparent
    }
    val deco = TextDecoration.combine(
        listOfNotNull(
            if (block.underline || trackChanges) TextDecoration.Underline else null,
            if (block.strikethrough || (block.checked && block.type == BlockType.CHECKLIST)) TextDecoration.LineThrough else null
        )
    )
    val shift = when {
        subscriptActive -> BaselineShift.Subscript
        superscriptActive -> BaselineShift.Superscript
        else -> BaselineShift.None
    }

    val borderMod = when (borderMode) {
        WriterBorderMode.BOX, WriterBorderMode.ALL -> Modifier.border(1.dp, Color(0xFF64748B), RoundedCornerShape(2.dp))
        WriterBorderMode.BOTTOM, WriterBorderMode.TOP, WriterBorderMode.HORIZONTAL_LINE -> Modifier.padding(vertical = 2.dp)
        WriterBorderMode.LEFT_ACCENT -> Modifier.padding(start = 6.dp)
        WriterBorderMode.RIGHT -> Modifier.padding(end = 6.dp)
        WriterBorderMode.NONE -> Modifier
    }

    val isRich = RichBlockCodec.isRichMarker(block.text)
    val isNonTextObject = isRich || block.type in listOf(BlockType.DIVIDER, BlockType.TABLE)
    // Pure desktop Word feel: ZERO boxes, tints, labels, or floating chrome around paragraphs/headings/lists!
    val showObjectToolbar = isSelected && !readOnly && isNonTextObject

    val indentStartDp = (advLayout.indentLeftCm * 18f * zoomScale).dp
    val indentEndDp = (advLayout.indentRightCm * 18f * zoomScale).dp
    val spaceBeforeDp = (advLayout.spaceBeforePt * 0.45f * zoomScale).dp
    val spaceAfterDp = (advLayout.spaceAfterPt * 0.45f * zoomScale).dp

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .graphicsLayer {
                if (isSelected && isNonTextObject) {
                    rotationZ = advLayout.rotationDeg
                    scaleX = if (advLayout.flipHorizontal) -1f else 1f
                    scaleY = if (advLayout.flipVertical) -1f else 1f
                }
            }
            .padding(
                start = indentStartDp,
                end = indentEndDp,
                top = spaceBeforeDp,
                bottom = spaceAfterDp
            )
            .clickable(
                indication = null,
                interactionSource = remember { androidx.compose.foundation.interaction.MutableInteractionSource() },
                onClick = onSelect
            )
    ) {
        if (isRich) {
            WriterRichBlockCard(
                context = context,
                rawText = block.text,
                accent = themeAccent,
                onJumpToBlock = onJumpToBlock,
                onToast = onToast
            )
        } else if (block.type == BlockType.DIVIDER) {
            HorizontalDivider(
                modifier = Modifier.padding(vertical = 10.dp),
                thickness = 1.5.dp,
                color = if (isDarkPaper) Color(0xFF475569) else Color(0xFFCBD5E1)
            )
        } else if (block.type == BlockType.TABLE && localText.contains("|")) {
            WriterFormattedTable(
                rawText = localText,
                fontSizeSp = (block.fontSize.toFloat().coerceIn(9f, 18f) * zoomScale),
                resolvedFontFamily = resolvedFontFamily,
                textColor = textColor,
                themeAccent = themeAccent,
                isDarkPaper = isDarkPaper,
                readOnly = readOnly,
                onSelect = onSelect,
                onTextChange = { updated -> if (!readOnly) tfv = tfv.copy(text = updated) }
            )
        } else {
            if (borderMode == WriterBorderMode.TOP) {
                HorizontalDivider(color = Color(0xFF64748B), thickness = 1.dp)
            }
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .then(borderMod)
                    .background(
                        bgColor,
                        if (block.type == BlockType.CALLOUT || borderMode == WriterBorderMode.BOX || borderMode == WriterBorderMode.ALL) {
                            RoundedCornerShape(4.dp)
                        } else {
                            RoundedCornerShape(0.dp)
                        }
                    )
                    .padding(
                        horizontal = if (block.type == BlockType.CALLOUT || borderMode == WriterBorderMode.BOX || borderMode == WriterBorderMode.ALL) 10.dp else 0.dp,
                        vertical = if (block.type == BlockType.CALLOUT || borderMode == WriterBorderMode.BOX || borderMode == WriterBorderMode.ALL) 6.dp else 1.dp
                    ),
                verticalAlignment = Alignment.Top
            ) {
                if (advLayout.lineNumbers != WriterLineNumbersMode.NONE) {
                    Text(
                        text = "${index + 1}",
                        style = MaterialTheme.typography.labelSmall.copy(fontFamily = JetBrainsMonoFontFamily, fontSize = 9.sp),
                        color = Color(0xFF94A3B8),
                        modifier = Modifier.width(22.dp).padding(top = 4.dp, end = 4.dp)
                    )
                }
                if (dropCapMode != DropCapMode.NONE && localText.isNotEmpty()) {
                    Text(
                        text = localText.first().uppercase(),
                        fontFamily = resolvedFontFamily,
                        fontSize = (block.fontSize * 2.6f).sp,
                        fontWeight = FontWeight.Black,
                        color = themeAccent,
                        modifier = Modifier.padding(end = if (dropCapMode == DropCapMode.IN_MARGIN) 12.dp else 6.dp)
                    )
                }
                when {
                    block.type == BlockType.QUOTE || borderMode == WriterBorderMode.LEFT_ACCENT -> {
                        Box(
                            modifier = Modifier
                                .width(3.dp)
                                .height(26.dp)
                                .background(themeAccent, RoundedCornerShape(2.dp))
                        )
                        Spacer(modifier = Modifier.width(10.dp))
                    }
                    block.type == BlockType.BULLET -> {
                        Text("•", fontSize = (16f * zoomScale).sp, color = themeAccent, modifier = Modifier.padding(end = (10f * zoomScale).dp))
                    }
                    block.type == BlockType.NUMBERED -> {
                        Text("$listNumber.", fontSize = (13f * zoomScale).sp, fontWeight = FontWeight.SemiBold, color = themeAccent, modifier = Modifier.padding(end = (8f * zoomScale).dp, top = (2f * zoomScale).dp))
                    }
                    block.type == BlockType.CHECKLIST -> {
                        IconButton(
                            onClick = { if (!readOnly) onSave(block.copy(checked = !block.checked)) },
                            modifier = Modifier.testTag("checklist_toggle_${block.id}")
                        ) {
                            Icon(
                                imageVector = if (block.checked) Icons.Rounded.CheckBox else Icons.Rounded.CheckBoxOutlineBlank,
                                contentDescription = "Toggle task",
                                tint = if (block.checked) Color(0xFF059669) else Color(0xFF64748B),
                                modifier = Modifier.size(20.dp)
                            )
                        }
                    }
                }

                val effectiveReadOnly = readOnly || mergePreviewRecipient != null
                val fieldValue = if (mergePreviewRecipient != null) {
                    val resolved = MailingsMergeEngine.resolveText(localText, mergePreviewRecipient)
                    TextFieldValue(text = resolved)
                } else if (styleSet.titleCaps && isHeading && effectiveReadOnly) {
                    TextFieldValue(text = localText.uppercase())
                } else {
                    tfv
                }

                BasicTextField(
                    value = fieldValue,
                    onValueChange = { next ->
                        if (!effectiveReadOnly) {
                            if (next.text != tfv.text) onClearSelectAll()
                            tfv = next
                            val s = next.selection.min.coerceIn(0, next.text.length)
                            val e = next.selection.max.coerceIn(s, next.text.length)
                            val slice = if (s < e) next.text.substring(s, e) else ""
                            onSelectionChanged(block.id, next.selection, slice)
                        }
                    },
                    readOnly = effectiveReadOnly,
                    visualTransformation = if (showMarks) WriterPaginationEngine.formattingMarksTransformation else VisualTransformation.None,
                    textStyle = TextStyle(
                        fontFamily = resolvedFontFamily,
                        fontSize = (block.fontSize.toFloat() * zoomScale).sp,
                        lineHeight = (block.fontSize * lineSpacing * zoomScale).sp,
                        fontWeight = if (block.bold) FontWeight.Bold else FontWeight.Normal,
                        fontStyle = if (block.italic) FontStyle.Italic else FontStyle.Normal,
                        color = textColor,
                        textAlign = textAlign,
                        textDecoration = deco,
                        baselineShift = shift
                    ),
                    cursorBrush = SolidColor(themeAccent),
                    decorationBox = { innerTextField ->
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .then(if (isFreeFormTail) Modifier.heightIn(min = (380f * zoomScale).dp) else Modifier)
                        ) {
                            innerTextField()
                        }
                    },
                    modifier = Modifier
                        .weight(1f)
                        .then(if (focusRequester != null) Modifier.focusRequester(focusRequester) else Modifier)
                        .onFocusChanged { if (it.isFocused) onSelect() }
                        .padding(vertical = 2.dp)
                        .testTag(if (isFreeFormTail) "writer_freeform_editor" else "writer_block_${block.id}")
                )

                if (borderMode == WriterBorderMode.RIGHT) {
                    Spacer(modifier = Modifier.width(8.dp))
                    Box(
                        modifier = Modifier
                            .width(3.dp)
                            .height(26.dp)
                            .background(Color(0xFF64748B), RoundedCornerShape(2.dp))
                    )
                }

                if (showMarks && localText.isNotBlank()) {
                    Text(
                        text = "¶",
                        color = Color(0xFF94A3B8),
                        fontSize = 12.sp,
                        modifier = Modifier.padding(start = 4.dp, top = 2.dp)
                    )
                }
            }
            if (borderMode == WriterBorderMode.BOTTOM || borderMode == WriterBorderMode.HORIZONTAL_LINE || (styleSet.hasBottomRule && isHeading)) {
                HorizontalDivider(color = if (styleSet.hasBottomRule && isHeading) themeAccent else Color(0xFF64748B), thickness = 1.dp)
            }
        }

        if (showObjectToolbar) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.End,
                verticalAlignment = Alignment.CenterVertically
            ) {
                IconButton(onClick = onMoveUp) {
                    Icon(Icons.Rounded.ArrowUpward, contentDescription = "Move up", modifier = Modifier.size(16.dp))
                }
                IconButton(onClick = onMoveDown) {
                    Icon(Icons.Rounded.ArrowDownward, contentDescription = "Move down", modifier = Modifier.size(16.dp))
                }
                IconButton(onClick = onDelete) {
                    Icon(Icons.Rounded.DeleteOutline, contentDescription = "Delete", tint = Color(0xFFDC2626), modifier = Modifier.size(16.dp))
                }
            }
        }
    }
}

@Composable
private fun WriterFormattedTable(
    rawText: String,
    fontSizeSp: Float,
    resolvedFontFamily: FontFamily,
    textColor: Color,
    themeAccent: Color,
    isDarkPaper: Boolean,
    readOnly: Boolean,
    onSelect: () -> Unit,
    onTextChange: (String) -> Unit
) {
    val parsedRows = remember(rawText) {
        val rawRows = rawText.split("\n")
            .filter { it.isNotBlank() }
            .map { line -> line.split("|").map { it.trim() } }
        val maxCols = rawRows.maxOfOrNull { it.size }?.coerceAtLeast(1) ?: 1
        rawRows.map { r -> (0 until maxCols).map { idx -> r.getOrElse(idx) { "" } } }
    }
    if (parsedRows.isEmpty()) return

    val borderColor = if (isDarkPaper) Color(0xFF475569) else Color(0xFFCBD5E1)
    val headerBg = themeAccent.copy(alpha = if (isDarkPaper) 0.25f else 0.10f)
    val cellBg = if (isDarkPaper) Color(0xFF1E293B) else Color.White
    val colCount = parsedRows.first().size.coerceAtLeast(1)

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 4.dp)
            .clip(RoundedCornerShape(4.dp))
            .border(1.dp, borderColor, RoundedCornerShape(4.dp))
    ) {
        parsedRows.forEachIndexed { rIdx, row ->
            val isHeader = rIdx == 0
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(IntrinsicSize.Min)
                    .background(if (isHeader) headerBg else cellBg)
            ) {
                for (cIdx in 0 until colCount) {
                    val cellValue = row.getOrElse(cIdx) { "" }
                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .fillMaxHeight()
                            .padding(horizontal = 8.dp, vertical = 6.dp),
                        contentAlignment = Alignment.CenterStart
                    ) {
                        BasicTextField(
                            value = cellValue,
                            onValueChange = { nextCell ->
                                if (!readOnly) {
                                    val clean = nextCell.replace("|", "/").replace("\n", " ")
                                    val updated = parsedRows.mapIndexed { ri, r ->
                                        if (ri == rIdx) {
                                            r.mapIndexed { ci, c -> if (ci == cIdx) clean else c }
                                        } else r
                                    }.joinToString("\n") { it.joinToString(" | ") }
                                    onTextChange(updated)
                                }
                            },
                            readOnly = readOnly,
                            textStyle = TextStyle(
                                fontFamily = resolvedFontFamily,
                                fontSize = fontSizeSp.sp,
                                lineHeight = (fontSizeSp * 1.35f).sp,
                                fontWeight = if (isHeader) FontWeight.SemiBold else FontWeight.Normal,
                                color = if (isHeader && !isDarkPaper) themeAccent else textColor
                            ),
                            cursorBrush = SolidColor(themeAccent),
                            modifier = Modifier
                                .fillMaxWidth()
                                .onFocusChanged { if (it.isFocused) onSelect() }
                                .testTag("writer_table_cell_${rIdx}_${cIdx}")
                        )
                    }
                    if (cIdx < colCount - 1) {
                        VerticalDivider(
                            color = borderColor,
                            thickness = 1.dp,
                            modifier = Modifier.fillMaxHeight()
                        )
                    }
                }
            }
            if (rIdx < parsedRows.lastIndex) {
                HorizontalDivider(color = borderColor, thickness = 1.dp)
            }
        }
    }
}

