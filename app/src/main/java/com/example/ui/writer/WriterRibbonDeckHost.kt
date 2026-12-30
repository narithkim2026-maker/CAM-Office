package com.example.ui.writer

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.content.Intent
import androidx.compose.runtime.Composable
import androidx.compose.runtime.NonSkippableComposable
import com.example.data.BlockType
import com.example.data.DocComment
import com.example.data.DocumentExporter
import com.example.data.OfficeDocument
import com.example.data.TextAlignMode
import com.example.data.WriterBlock
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

internal class WriterRibbonActions(
    private val context: Context,
    private val doc: OfficeDocument,
    private val sortedBlocks: List<WriterBlock>,
    private val selectedBlock: WriterBlock?,
    private val comments: List<DocComment>,
    private val layout: WriterLayoutConfig,
    private val dlg: WriterDialogFlags,
    private val getDesignState: () -> WriterDesignState,
    private val setDesignState: (WriterDesignState) -> Unit,
    private val setLineSpacing: (Float) -> Unit,
    private val getAdvLayout: () -> WriterAdvancedLayoutState,
    private val setAdvLayout: (WriterAdvancedLayoutState) -> Unit,
    private val getReferencesState: () -> WriterReferencesState,
    private val setReferencesState: (WriterReferencesState) -> Unit,
    private val getMailingsState: () -> WriterMailingsState,
    private val getReviewState: () -> WriterReviewState,
    private val setReviewState: (WriterReviewState) -> Unit,
    private val getDeveloperState: () -> WriterDeveloperState,
    private val setDeveloperState: (WriterDeveloperState) -> Unit,
    private val getClipboardText: () -> String,
    private val setClipboardText: (String) -> Unit,
    private val getCopiedStyle: () -> CopiedBlockStyle?,
    private val setCopiedStyle: (CopiedBlockStyle?) -> Unit,
    private val getSubscript: () -> Boolean,
    private val setSubscript: (Boolean) -> Unit,
    private val getSuperscript: () -> Boolean,
    private val setSuperscript: (Boolean) -> Unit,
    private val getHeaderText: () -> String,
    private val setHeaderText: (String) -> Unit,
    private val setFooterText: (String) -> Unit,
    private val setPageNumberPos: (PageNumberPosition) -> Unit,
    private val setDropCapMode: (DropCapMode) -> Unit,
    private val setSelectedBlockId: (String?) -> Unit,
    private val setBlockBorder: (String, WriterBorderMode) -> Unit,
    private val setRibbonMode: (RibbonDisplayMode) -> Unit,
    private val setRibbonExpanded: (Boolean) -> Unit,
    private val getActiveSelectionText: () -> String,
    private val onReplaceActiveSelection: (String) -> Boolean,
    private val onTriggerSelectAll: () -> Unit,
    private val onSaveBlock: (WriterBlock, Boolean) -> Unit,
    private val onAddBlock: (BlockType, String) -> Unit,
    private val onDeleteBlock: (String) -> Unit,
    private val onMoveBlock: (WriterBlock, Boolean) -> Unit,
    private val onUpdatePageCount: (Long) -> Unit,
    private val onDeleteComment: (String) -> Unit,
    private val onUpdateLayout: (WriterLayoutConfig) -> Unit,
    private val onLaunchPhotoPicker: (String) -> Unit,
    private val onToast: (String) -> Unit
) {
    private fun readClipboard(): String {
        val cm = context.getSystemService(ClipboardManager::class.java)
        val systemText = cm?.primaryClip?.takeIf { it.itemCount > 0 }
            ?.getItemAt(0)?.coerceToText(context)?.toString().orEmpty()
        return systemText.ifEmpty { getClipboardText() }
    }

    private fun writeClipboard(text: String) {
        setClipboardText(text)
        runCatching {
            val cm = context.getSystemService(ClipboardManager::class.java)
            cm?.setPrimaryClip(ClipData.newPlainText("CAM-Office", text))
        }
    }

    fun onPaste() {
        val clip = readClipboard()
        if (clip.isEmpty()) {
            onToast("Clipboard is empty")
        } else if (!onReplaceActiveSelection(clip)) {
            val target = selectedBlock
            if (target != null && target.type != BlockType.DIVIDER) {
                val sep = if (target.text.isBlank()) "" else " "
                onSaveBlock(target.copy(text = "${target.text}$sep$clip"), true)
            } else {
                onAddBlock(BlockType.PARAGRAPH, clip)
            }
            onToast("Pasted from clipboard")
        } else {
            onToast("Pasted from clipboard")
        }
    }

    fun onCut() {
        val partial = getActiveSelectionText()
        if (partial.isNotEmpty()) {
            writeClipboard(partial)
            onReplaceActiveSelection("")
            onToast("Cut selection to clipboard")
        } else {
            selectedBlock?.let {
                writeClipboard(it.text)
                onSaveBlock(it.copy(text = ""), true)
                onToast("Cut to clipboard")
            }
        }
    }

    fun onCopy() {
        val partial = getActiveSelectionText()
        if (partial.isNotEmpty()) {
            writeClipboard(partial)
            onToast("Copied selection to clipboard")
        } else {
            selectedBlock?.let {
                writeClipboard(it.text)
                onToast("Copied to clipboard")
            }
        }
    }

    fun onToggleFormatPainter() {
        if (getCopiedStyle() != null) {
            setCopiedStyle(null)
        } else {
            selectedBlock?.let {
                setCopiedStyle(
                    CopiedBlockStyle(
                        bold = it.bold,
                        italic = it.italic,
                        underline = it.underline,
                        strikethrough = it.strikethrough,
                        fontSize = it.fontSize,
                        fontFamily = it.fontFamily,
                        textColorHex = it.textColorHex,
                        highlightHex = it.highlightHex,
                        align = it.align
                    )
                )
                onToast("Tap another block to paste formatting")
            }
        }
    }

    fun onToggleSubscript() {
        val next = !getSubscript()
        setSubscript(next)
        if (next) setSuperscript(false)
    }

    fun onToggleSuperscript() {
        val next = !getSuperscript()
        setSuperscript(next)
        if (next) setSubscript(false)
    }

    fun onDecreaseIndent() {
        val adv = getAdvLayout()
        val next = (adv.indentLeftCm - 0.635f).coerceIn(0f, 6f)
        setAdvLayout(adv.copy(indentLeftCm = next))
        onToast("Left indent: ${String.format(Locale.US, "%.2f", next)} cm")
    }

    fun onIncreaseIndent() {
        val adv = getAdvLayout()
        val next = (adv.indentLeftCm + 0.635f).coerceIn(0f, 6f)
        setAdvLayout(adv.copy(indentLeftCm = next))
        onToast("Left indent: ${String.format(Locale.US, "%.2f", next)} cm")
    }

    fun onAdjustSpaceBefore(pt: Float) {
        val adv = getAdvLayout()
        val next = pt.toInt().coerceIn(0, 72)
        setAdvLayout(adv.copy(spaceBeforePt = next))
        onToast(if (next > 0) "Added $next pt before paragraph" else "Removed space before paragraph")
    }

    fun onAdjustSpaceAfter(pt: Float) {
        val adv = getAdvLayout()
        val next = pt.toInt().coerceIn(0, 72)
        setAdvLayout(adv.copy(spaceAfterPt = next))
        onToast(if (next > 0) "Added $next pt after paragraph" else "Removed space after paragraph")
    }

    fun onSetBlockBorder(mode: WriterBorderMode) {
        if (mode == WriterBorderMode.HORIZONTAL_LINE) {
            onAddBlock(BlockType.DIVIDER, "")
            onToast("Inserted horizontal line")
        } else {
            selectedBlock?.let { setBlockBorder(it.id, mode) }
            onToast("Border: ${mode.label}")
        }
    }

    fun onSelectAll() {
        val allText = sortedBlocks.filterNot { RichBlockCodec.isRichMarker(it.text) }.joinToString("\n") { it.text }
        writeClipboard(allText)
        onTriggerSelectAll()
        onToast("Selected all ${allText.length} characters")
    }

    fun onTogglePageBorder() {
        dlg.showPageBorder = !dlg.showPageBorder
        val ds = getDesignState()
        val nextSetting = if (dlg.showPageBorder) "BOX" else "NONE"
        setDesignState(
            ds.copy(
                border = ds.border.copy(setting = nextSetting, colorHex = ds.palette.primaryHex)
            )
        )
    }

    fun onToggleTrackChanges() {
        dlg.trackChanges = !dlg.trackChanges
        onToast(if (dlg.trackChanges) "Track Changes ON" else "Track Changes OFF")
    }

    fun onApplyStamp(stampName: String) {
        val preset = WatermarkPreset.entries.firstOrNull { it.name.equals(stampName, ignoreCase = true) }
            ?: WatermarkPreset.DRAFT
        onUpdateLayout(layout.copy(watermark = preset))
        onToast("Watermark set to ${preset.label}")
    }

    fun onInsertBlankPage() {
        onAddBlock(BlockType.PARAGRAPH, RichBlockCodec.PAGE_BREAK)
        onAddBlock(BlockType.PARAGRAPH, "")
        onUpdatePageCount(doc.pageCount + 1L)
        onToast("Inserted blank ${layout.paperSize.label} page")
    }

    fun onInsertPageBreak() {
        onAddBlock(BlockType.PARAGRAPH, RichBlockCodec.PAGE_BREAK)
        onUpdatePageCount(doc.pageCount + 1L)
        onToast("Inserted page break")
    }

    fun onQuickTable(cols: Int, rows: Int) {
        val hdr = (1..cols).joinToString(" | ") { "Col $it" }
        val body = (1 until rows).joinToString("\n") { r ->
            (1..cols).joinToString(" | ") { c -> "R${r}C$c" }
        }
        onAddBlock(BlockType.TABLE, "$hdr\n$body")
        onToast("Inserted $cols × $rows table")
    }

    fun onHeaderPreset(preset: String) {
        val next = when (preset) {
            "TITLE_DATE" -> "${doc.title}  •  ${SimpleDateFormat("MMM d, yyyy", Locale.US).format(Date())}"
            else -> preset
        }
        setHeaderText(next)
        onToast(if (getHeaderText().isBlank()) "Header cleared" else "Header updated")
    }

    fun onFooterPreset(preset: String) {
        val next = when (preset) {
            "A4_SPEC" -> "${layout.paperSize.label} (${layout.paperSize.sizeMm})"
            else -> preset
        }
        setFooterText(next)
        onToast(if (next.isBlank()) "Footer cleared" else "Footer updated")
    }

    fun onChangePageNumber(pos: PageNumberPosition) {
        setPageNumberPos(pos)
        onToast("Page number: ${pos.label}")
    }

    fun onChangeDropCap(mode: DropCapMode) {
        setDropCapMode(mode)
        onToast("Drop Cap: ${mode.label}")
    }

    fun onInsertSigLineDual(dual: Boolean) {
        val d = SimpleDateFormat("yyyy-MM-dd", Locale.US).format(Date())
        val text = if (dual) {
            "Prepared By: __________________  Approved By: __________________  Date: $d"
        } else {
            "Authorized Signature: ______________________   Date: $d"
        }
        onAddBlock(BlockType.CALLOUT, text)
        onToast("Signature line inserted")
    }

    fun onUpdateDesign(next: WriterDesignState) {
        setDesignState(next)
        setLineSpacing(next.spacing.lineMult)
        dlg.showPageBorder = next.border.setting != "NONE"
    }

    fun onSetDesignDefault() {
        WriterDesignDefaultsStore.saveDefault(context, getDesignState())
        onToast("Saved current Design as default for new documents")
    }

    fun onInsertLayoutBreak(code: String) {
        when (code) {
            "PAGE", "SEC_NEXT", "SEC_EVEN", "SEC_ODD" -> {
                onAddBlock(BlockType.PARAGRAPH, RichBlockCodec.PAGE_BREAK)
                onUpdatePageCount(doc.pageCount + 1L)
                onToast("Inserted $code break")
            }
            "COLUMN" -> {
                onAddBlock(BlockType.DIVIDER, "")
                onToast("Inserted column break")
            }
            "SEC_CONT" -> {
                onAddBlock(BlockType.DIVIDER, "")
                onToast("Inserted continuous section break")
            }
            else -> {
                selectedBlock?.let { b -> onSaveBlock(b.copy(text = b.text + "\n"), true) }
                onToast("Inserted text wrapping break")
            }
        }
    }

    fun onBringForward() {
        selectedBlock?.let { onMoveBlock(it, true) } ?: onToast("Select a block or object first")
    }

    fun onSendBackward() {
        selectedBlock?.let { onMoveBlock(it, false) } ?: onToast("Select a block or object first")
    }

    fun onAlignBlock(mode: TextAlignMode) {
        selectedBlock?.let {
            onSaveBlock(it.copy(align = mode.name), true)
            onToast("Aligned ${mode.name.lowercase()}")
        } ?: onToast("Select a paragraph first")
    }

    fun onGroupBlocks() {
        setAdvLayout(getAdvLayout().copy(groupedLabel = "Group (${sortedBlocks.size} items)"))
        onToast("Grouped current selection")
    }

    fun onUpdateReferences(next: WriterReferencesState) {
        setReferencesState(next)
        ReferenceSourcesStore.save(context, doc.id, next.sources)
    }

    fun onInsertOrUpdateToc(mode: String) {
        if (mode == "REMOVE") {
            val existing = sortedBlocks.firstOrNull {
                val t = it.text.trimStart()
                t.startsWith(WriterReferencesBuilder.TOC_HEADER) || t.startsWith("Contents\n")
            }
            if (existing != null) {
                onDeleteBlock(existing.id)
                onToast("Table of Contents removed")
            } else {
                onToast("No Table of Contents found")
            }
        } else {
            val tocText = WriterReferencesBuilder.buildToc(sortedBlocks, mode)
            val existing = sortedBlocks.firstOrNull {
                val t = it.text.trimStart()
                t.startsWith(WriterReferencesBuilder.TOC_HEADER) || t.startsWith("Contents\n")
            }
            if (existing != null) {
                onSaveBlock(existing.copy(text = tocText), true)
                onToast("Table of Contents updated")
            } else {
                onAddBlock(BlockType.CALLOUT, tocText)
                onToast("Table of Contents inserted")
            }
        }
    }

    fun onSetHeadingLevel(type: BlockType) {
        val target = selectedBlock
        if (target != null) {
            val sz = when (type) {
                BlockType.H1 -> 18L
                BlockType.H2 -> 15L
                BlockType.H3 -> 13L
                else -> 12L
            }
            onSaveBlock(target.copy(blockType = type.name, fontSize = sz, bold = type != BlockType.PARAGRAPH), true)
            onToast("Paragraph set to ${type.label}")
        } else {
            onAddBlock(type, if (type == BlockType.PARAGRAPH) "Body text" else type.label)
        }
    }

    fun onInsertFootnote() {
        val num = WriterReferencesBuilder.countFootnotes(sortedBlocks) + getReferencesState().footnoteOptions.startAt
        onAddBlock(BlockType.PARAGRAPH, "${WriterReferencesBuilder.FOOTNOTE_PREFIX}$num] Enter footnote text here.")
        onToast("Inserted Footnote $num")
    }

    fun onInsertEndnote() {
        val num = WriterReferencesBuilder.countEndnotes(sortedBlocks) + getReferencesState().footnoteOptions.startAt
        onAddBlock(BlockType.PARAGRAPH, "${WriterReferencesBuilder.ENDNOTE_PREFIX}$num] Enter endnote text here.")
        onToast("Inserted Endnote $num")
    }

    fun onNavigateNote(dir: String) {
        val isEndnote = dir.endsWith("EN")
        val prefix = if (isEndnote) WriterReferencesBuilder.ENDNOTE_PREFIX else WriterReferencesBuilder.FOOTNOTE_PREFIX
        val notes = sortedBlocks.filter { it.text.trimStart().startsWith(prefix) }
        if (notes.isEmpty()) {
            onToast(if (isEndnote) "No endnotes yet" else "No footnotes yet")
        } else {
            val delta = if (dir.startsWith("PREV")) -1 else 1
            dlg.noteNavCursor = (dlg.noteNavCursor + delta + notes.size) % notes.size
            val target = notes[dlg.noteNavCursor]
            setSelectedBlockId(target.id)
            setReferencesState(getReferencesState().copy(showNotesPane = true))
            onToast("Jumped to note ${dlg.noteNavCursor + 1} of ${notes.size}")
        }
    }

    fun onInsertInTextCitation(src: ReferenceSource) {
        val refs = getReferencesState()
        val idx = (refs.sources.indexOfFirst { it.id == src.id } + 1).coerceAtLeast(1)
        val cite = src.formatInText(refs.style, idx)
        val target = selectedBlock
        if (target != null && !RichBlockCodec.isRichMarker(target.text) && target.type != BlockType.DIVIDER) {
            val sep = if (target.text.isBlank() || target.text.endsWith(" ")) "" else " "
            onSaveBlock(target.copy(text = "${target.text}$sep$cite"), true)
        } else {
            onAddBlock(BlockType.PARAGRAPH, cite)
        }
        onToast("Inserted citation $cite (${refs.style.label})")
    }

    fun onInsertBibliography(heading: String) {
        val refs = getReferencesState()
        val bibText = WriterReferencesBuilder.buildBibliography(heading, refs.sources, refs.style)
        val existing = sortedBlocks.firstOrNull {
            val t = it.text.trimStart()
            t.startsWith("Bibliography") || t.startsWith("References\n") || t.startsWith("Works Cited")
        }
        if (existing != null) {
            onSaveBlock(existing.copy(text = bibText), true)
            onToast("$heading updated")
        } else {
            onAddBlock(BlockType.CALLOUT, bibText)
            onToast("$heading inserted")
        }
    }

    fun onInsertOrUpdateTableOfFigures() {
        val tofText = WriterReferencesBuilder.buildTableOfFigures(sortedBlocks)
        val existing = sortedBlocks.firstOrNull { it.text.trimStart().startsWith(WriterReferencesBuilder.TOF_HEADER) }
        if (existing != null) {
            onSaveBlock(existing.copy(text = tofText), true)
            onToast("Table of Figures updated")
        } else {
            onAddBlock(BlockType.CALLOUT, tofText)
            onToast("Table of Figures inserted")
        }
    }

    fun onInsertOrUpdateIndex() {
        val idxText = WriterReferencesBuilder.buildIndex(sortedBlocks)
        val existing = sortedBlocks.firstOrNull { it.text.trimStart().startsWith(WriterReferencesBuilder.INDEX_HEADER) }
        if (existing != null) {
            onSaveBlock(existing.copy(text = idxText), true)
            onToast("Index updated")
        } else {
            onAddBlock(BlockType.CALLOUT, idxText)
            onToast("Index inserted")
        }
    }

    fun onInsertOrUpdateToa() {
        val toaText = WriterReferencesBuilder.buildTableOfAuthorities(sortedBlocks)
        val existing = sortedBlocks.firstOrNull { it.text.trimStart().startsWith(WriterReferencesBuilder.TOA_HEADER) }
        if (existing != null) {
            onSaveBlock(existing.copy(text = toaText), true)
            onToast("Table of Authorities updated")
        } else {
            onAddBlock(BlockType.CALLOUT, toaText)
            onToast("Table of Authorities inserted")
        }
    }

    fun onInsertMergeField(token: String) {
        val target = selectedBlock
        if (target != null && !RichBlockCodec.isRichMarker(target.text) && target.type != BlockType.DIVIDER) {
            val sep = if (target.text.isBlank() || target.text.endsWith(" ")) "" else " "
            onSaveBlock(target.copy(text = "${target.text}$sep$token"), true)
        } else {
            onAddBlock(BlockType.PARAGRAPH, token)
        }
        onToast("Inserted merge field $token")
    }

    fun onInsertAddressBlock() {
        val addr = "«FirstName» «LastName»\n«Company»\n«Address»\n«City», «Country»"
        onAddBlock(BlockType.PARAGRAPH, addr)
        onToast("Address Block inserted")
    }

    fun onInsertMergeRule(token: String) {
        onAddBlock(BlockType.PARAGRAPH, token)
        onToast("Inserted rule: $token")
    }

    fun onUpdateLabels() {
        val active = getMailingsState().activeRecipients
        if (active.isEmpty()) {
            onToast("Add recipients first")
        } else {
            val grid = active.chunked(2).joinToString("\n") { pair ->
                pair.joinToString(" | ") { "${it.fullName}, ${it.company} (${it.city})" }
            }
            onAddBlock(BlockType.TABLE, grid)
            onToast("Updated labels for ${active.size} recipient(s)")
        }
    }

    fun onCheckMergeErrors() {
        dlg.mailMergeErrors = MailingsMergeEngine.checkErrors(sortedBlocks, getMailingsState())
    }

    fun onFinishMergeAction(action: String) {
        val rec = getMailingsState().currentRecipient
        when (action) {
            "APPLY" -> {
                if (rec == null) {
                    onToast("No active recipient selected")
                } else {
                    sortedBlocks.forEach { blk ->
                        val resolved = MailingsMergeEngine.resolveText(blk.text, rec)
                        if (resolved != blk.text) onSaveBlock(blk.copy(text = resolved), true)
                    }
                    onToast("Merged fields for ${rec.fullName}")
                }
            }
            "PDF" -> {
                val mergedBlocks = sortedBlocks.map { it.copy(text = MailingsMergeEngine.resolveText(it.text, rec)) }
                DocumentExporter.exportWriterAsPdf(context, doc, mergedBlocks)
                    .onSuccess { onToast("Merged PDF exported: ${it.name}") }
                    .onFailure { onToast("Merged PDF failed: ${it.localizedMessage}") }
            }
            "EMAIL" -> {
                val targetEmail = rec?.email.orEmpty()
                val body = sortedBlocks.joinToString("\n\n") { MailingsMergeEngine.resolveText(it.text, rec) }
                val sendIntent = Intent(Intent.ACTION_SEND).apply {
                    type = "text/plain"
                    if (targetEmail.isNotBlank()) putExtra(Intent.EXTRA_EMAIL, arrayOf(targetEmail))
                    putExtra(Intent.EXTRA_SUBJECT, doc.title)
                    putExtra(Intent.EXTRA_TEXT, body)
                }
                runCatching { context.startActivity(Intent.createChooser(sendIntent, "Send Merged Message")) }
                    .onFailure { onToast("No email app available") }
            }
        }
    }

    fun onMergeToPdf() {
        val rec = getMailingsState().currentRecipient
        val mergedBlocks = sortedBlocks.map { it.copy(text = MailingsMergeEngine.resolveText(it.text, rec)) }
        DocumentExporter.exportWriterAsPdf(context, doc, mergedBlocks)
            .onSuccess { onToast("Merged to Adobe PDF: ${it.name}") }
            .onFailure { onToast("Merge to PDF failed: ${it.localizedMessage}") }
    }

    fun onDeleteCommentAction(deleteAll: Boolean) {
        if (comments.isEmpty()) {
            onToast("No comments to delete")
        } else if (deleteAll) {
            comments.forEach { onDeleteComment(it.id) }
            setReviewState(getReviewState().copy(commentCursor = 0))
            onToast("Deleted all comments")
        } else {
            val rs = getReviewState()
            val idx = rs.commentCursor.coerceIn(0, comments.lastIndex)
            onDeleteComment(comments[idx].id)
            setReviewState(rs.copy(commentCursor = (idx - 1).coerceAtLeast(0)))
            onToast("Deleted comment #${idx + 1}")
        }
    }

    fun onNavigateComment(delta: Int) {
        if (comments.isEmpty()) {
            onToast("No comments in document")
        } else {
            val rs = getReviewState()
            val nextIdx = (rs.commentCursor + delta + comments.size) % comments.size
            setReviewState(rs.copy(commentCursor = nextIdx))
            dlg.showComments = true
            onToast("Comment ${nextIdx + 1} of ${comments.size}: ${comments[nextIdx].authorName}")
        }
    }

    fun onAcceptChange(action: String) {
        val rs = getReviewState()
        when (action) {
            "ALL" -> {
                dlg.trackChanges = false
                setReviewState(rs.copy(markupMode = ReviewMarkupMode.NO_MARKUP))
                onToast("Accepted all changes")
            }
            "ALL_STOP" -> {
                dlg.trackChanges = false
                setReviewState(rs.copy(markupMode = ReviewMarkupMode.ALL_MARKUP))
                onToast("Accepted all changes and stopped tracking")
            }
            else -> {
                if (sortedBlocks.isNotEmpty()) {
                    val nextIdx = (rs.changeCursor + 1) % sortedBlocks.size
                    setReviewState(rs.copy(changeCursor = nextIdx))
                    setSelectedBlockId(sortedBlocks[nextIdx].id)
                }
                onToast("Accepted change")
            }
        }
    }

    fun onRejectChange(action: String) {
        val rs = getReviewState()
        when (action) {
            "ALL" -> {
                dlg.trackChanges = false
                setReviewState(rs.copy(markupMode = ReviewMarkupMode.ORIGINAL))
                onToast("Rejected all changes (showing Original)")
            }
            "ALL_STOP" -> {
                dlg.trackChanges = false
                setReviewState(rs.copy(markupMode = ReviewMarkupMode.ALL_MARKUP))
                onToast("Rejected all changes and stopped tracking")
            }
            else -> {
                if (sortedBlocks.isNotEmpty()) {
                    val nextIdx = (rs.changeCursor + 1) % sortedBlocks.size
                    setReviewState(rs.copy(changeCursor = nextIdx))
                    setSelectedBlockId(sortedBlocks[nextIdx].id)
                }
                onToast("Rejected change")
            }
        }
    }

    fun onNavigateChange(delta: Int) {
        val textBlocks = sortedBlocks.filter { !RichBlockCodec.isRichMarker(it.text) && it.text.isNotBlank() }
        if (textBlocks.isEmpty()) {
            onToast("No tracked changes to navigate")
        } else {
            val rs = getReviewState()
            val nextIdx = (rs.changeCursor + delta + textBlocks.size) % textBlocks.size
            setReviewState(rs.copy(changeCursor = nextIdx))
            setSelectedBlockId(textBlocks[nextIdx].id)
            onToast("Change ${nextIdx + 1} of ${textBlocks.size}")
        }
    }

    fun onDeleteAllInk() {
        val inkBlocks = sortedBlocks.filter {
            it.text.contains("Signature", ignoreCase = true) || it.text.startsWith("[INK]")
        }
        inkBlocks.forEach { onDeleteBlock(it.id) }
        onToast(if (inkBlocks.isEmpty()) "No ink markings found" else "Deleted ${inkBlocks.size} ink marking(s)")
    }

    fun onInsertDevControl(kind: String) {
        val prefix = if (getDeveloperState().designMode) "[$kind Control] " else ""
        when (kind) {
            "RICH_TEXT" -> onAddBlock(BlockType.CALLOUT, "${prefix}Click or tap here to enter formatted text.")
            "PLAIN_TEXT" -> onAddBlock(BlockType.CALLOUT, "${prefix}Click or tap here to enter plain text.")
            "PICTURE" -> onLaunchPhotoPicker("Picture Content Control")
            "BUILDING_BLOCK" -> onAddBlock(BlockType.CALLOUT, "${prefix}Building Block: [Select reusable content]")
            "CHECKBOX" -> onAddBlock(BlockType.CHECKLIST, "${prefix}Form check box option")
            "COMBO_BOX" -> onAddBlock(BlockType.CALLOUT, "${prefix}Combo Box: [Type or choose an item ▾]")
            "DROPDOWN" -> onAddBlock(BlockType.CALLOUT, "${prefix}Drop-Down List: [Choose an item ▾]")
            "DATE_PICKER" -> onAddBlock(BlockType.PARAGRAPH, "${prefix}Date Picker: [ YYYY-MM-DD ]")
            "REPEATING" -> onAddBlock(BlockType.CALLOUT, "${prefix}Repeating Section: [Item 1] / [Item 2]")
            else -> onAddBlock(BlockType.CALLOUT, "${prefix}Form Field")
        }
        onToast("Inserted ${kind.lowercase().replace('_', ' ')} control")
    }

    fun onOpenControlProperties() {
        setDeveloperState(
            getDeveloperState().copy(
                controlTitle = selectedBlock?.type?.label ?: "Content Control",
                controlTag = selectedBlock?.id?.take(8) ?: "ctrl_tag"
            )
        )
        dlg.showControlPropertiesDialog = true
    }

    fun onSelectRibbonMode(mode: RibbonDisplayMode) {
        setRibbonMode(mode)
        RibbonDisplayStore.save(context, mode)
        setRibbonExpanded(mode == RibbonDisplayMode.ALWAYS_SHOW)
        onToast("Ribbon: ${mode.label}")
    }

    fun onCollapseRibbonNow() {
        setRibbonMode(RibbonDisplayMode.SHOW_TABS_ONLY)
        RibbonDisplayStore.save(context, RibbonDisplayMode.SHOW_TABS_ONLY)
        setRibbonExpanded(false)
        onToast("Ribbon set to Show Tabs Only")
    }

    fun openFontPicker() { dlg.showFontPickerDialog = true }
    fun toggleMarks() { dlg.showMarks = !dlg.showMarks }
    fun toggleFindBar() { dlg.showFindBar = !dlg.showFindBar }
    fun openEditor() { dlg.showProofingDialog = true }
    fun openAddIns() { dlg.showAddInsDialog = true }
    fun openTableDialog() { dlg.showTableDialog = true }
    fun openHeaderFooter() { dlg.showHeaderFooterDialog = true }
    fun openMailMerge() { dlg.showMailMergeDialog = true }
    fun openWordCount() { dlg.showWordCountDialog = true }
    fun toggleOutline() { dlg.showOutline = !dlg.showOutline }
    fun openHelp() { dlg.showHelpDialog = true }
    fun openCoverPage() { dlg.showCoverPageDialog = true }
    fun openShapes() { dlg.showShapesDialog = true }
    fun openIcons() { dlg.showIconsDialog = true }
    fun openModel3D() { dlg.showModel3DDialog = true }
    fun openSmartArt() { dlg.showSmartArtDialog = true }
    fun openChart() { dlg.showChartDialog = true }
    fun openOnlineVideo() { dlg.showOnlineVideoDialog = true }
    fun openLink() { dlg.showLinkDialog = true }
    fun openBookmark() { dlg.showBookmarkDialog = true }
    fun openCrossRef() { dlg.showCrossRefDialog = true }
    fun openComments() { dlg.showComments = true }
    fun openTextBox() { dlg.showTextBoxDialog = true }
    fun openQuickParts() { dlg.showQuickPartsDialog = true }
    fun openWordArt() { dlg.showWordArtDialog = true }
    fun openDateTime() { dlg.showDateTimeDialog = true }
    fun openObject() { dlg.showObjectDialog = true }
    fun openEquation() { dlg.showEquationDialog = true }
    fun openSymbol() { dlg.showSymbolDialog = true }
    fun openESignature() { dlg.showESignatureDialog = true }
    fun openIconPack() { dlg.showIconPackDialog = true }
    fun openCustomWatermark() { dlg.showCustomWatermarkDialog = true }
    fun openPageBorders() { dlg.showPageBordersDialog = true }
    fun openPageSetup() { dlg.showPageSetupDialog = true }
    fun openParagraph() { dlg.showParagraphDialog = true }
    fun openFootnoteSettings() { dlg.showFootnoteSettingsDialog = true }
    fun openAddSource() { dlg.showAddSourceDialog = true }
    fun openManageSources() { dlg.showManageSourcesDialog = true }
    fun openInsertCaption() { dlg.showInsertCaptionDialog = true }
    fun openMarkIndex() { dlg.showMarkIndexDialog = true }
    fun openMarkAuthority() { dlg.showMarkAuthorityDialog = true }
    fun openEnvelopes() { dlg.showEnvelopesDialog = true }
    fun openLabels() { dlg.showLabelsDialog = true }
    fun openNewRecipient() { dlg.showNewRecipientDialog = true }
    fun openEditRecipients() { dlg.showEditRecipientsDialog = true }
    fun openGreetingLine() { dlg.showGreetingLineDialog = true }
    fun openMatchFields() { dlg.showMatchFieldsDialog = true }
    fun openFindRecipient() { dlg.showFindRecipientDialog = true }
    fun openSpellingGrammar(mode: ReviewProofingMode) {
        dlg.activeProofingMode = mode
        dlg.showSpellingDialog = true
    }
    fun openThesaurus() { dlg.showThesaurusDialog = true }
    fun openAccessibility() { dlg.showAccessibilityDialog = true }
    fun openTranslate(selOnly: Boolean) {
        dlg.translateSelectionOnly = selOnly
        dlg.showTranslateDialog = true
    }
    fun openLanguage() { dlg.showLanguageDialog = true }
    fun onNewComment() {
        dlg.showComments = true
        onToast("Type your review note in the Comments pane")
    }
    fun toggleCommentsPane() { dlg.showComments = !dlg.showComments }
    fun openMarkupOptions() { dlg.showMarkupOptionsDialog = true }
    fun openCompare() { dlg.showCompareDialog = true }
    fun openRestrictEditing() { dlg.showRestrictEditingDialog = true }
    fun openDefinedTerms() { dlg.showDefinedTermsDialog = true }
    fun openLinkedNotes() { dlg.showLinkedNotesDialog = true }
    fun openZoomDialog() { dlg.showZoomDialog = true }
    fun openMacros() { dlg.showMacrosDialog = true }
    fun openProperties() { dlg.showPropertiesDialog = true }
    fun switchToHome() { dlg.showFileDialog = true }
    fun openVisualBasic() { dlg.showVisualBasicDialog = true }
    fun openMacroSecurity() { dlg.showMacroSecurityDialog = true }
    fun openWordAddIns() { dlg.showWordAddInsDialog = true }
    fun openComAddIns() { dlg.showComAddInsDialog = true }
    fun openTemplateDialog() { dlg.showTemplateDialog = true }
    fun addCustomPen(kind: DrawPenKind) {
        dlg.pendingDrawPenKind = kind
        dlg.showDrawAddPenDialog = true
    }
    fun openInkToMath() { dlg.showInkToMathDialog = true }
    fun openInkHelp() { dlg.showInkHelpDialog = true }
    fun pickPicture() { onLaunchPhotoPicker("Inserted Picture") }
    fun insertScreenshot() { onLaunchPhotoPicker("Screen Clipping") }
}

@Composable
@NonSkippableComposable
internal fun WriterRibbonDeckHost(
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
    formatPainterActive: Boolean,
    hasClipboard: Boolean,
    subscriptActive: Boolean,
    superscriptActive: Boolean,
    sortedBlocks: List<WriterBlock>,
    referencesState: WriterReferencesState,
    mailingsState: WriterMailingsState,
    reviewState: WriterReviewState,
    commentsCount: Int,
    viewState: WriterViewState,
    docTitle: String,
    developerState: WriterDeveloperState,
    drawState: WriterDrawState,
    ribbonDisplayMode: RibbonDisplayMode,
    dlg: WriterDialogFlags,
    actions: WriterRibbonActions,
    onUpdateBlock: (WriterBlock) -> Unit,
    onAddBlock: (BlockType, String) -> Unit,
    onSortParagraphs: () -> Unit,
    onLineSpacingChange: (Float) -> Unit,
    onExportPdf: () -> Unit,
    onInsertSignatureLine: () -> Unit,
    onDictate: () -> Unit,
    onUpdateLayout: (WriterLayoutConfig) -> Unit,
    onInsertToc: () -> Unit,
    onReadAloud: () -> Unit,
    onChangeViewLayout: (WriterViewLayout) -> Unit,
    onToggleRuler: () -> Unit,
    onZoomPreset: (Long) -> Unit,
    onLaunchPhotoPicker: (String) -> Unit,
    onUpdateAdvLayout: (WriterAdvancedLayoutState) -> Unit,
    onUpdateMailings: (WriterMailingsState) -> Unit,
    onPickRecipientCsv: () -> Unit,
    onUpdateReviewState: (WriterReviewState) -> Unit,
    onUpdateViewState: (WriterViewState) -> Unit,
    onNewWindow: () -> Unit,
    onUpdateDeveloperState: (WriterDeveloperState) -> Unit,
    onUpdateDrawState: (WriterDrawState) -> Unit,
    onUndoStroke: () -> Unit,
    onRedoStroke: () -> Unit,
    onInkToShape: () -> Unit,
    onInsertDrawingCanvas: () -> Unit,
    onStartInkReplay: () -> Unit,
    onToast: (String) -> Unit
) {
    WordRibbonContentDeck(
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
        showOutline = dlg.showOutline,
        showMarks = dlg.showMarks,
        showPageBorder = dlg.showPageBorder,
        trackChanges = dlg.trackChanges,
        formatPainterActive = formatPainterActive,
        hasClipboard = hasClipboard,
        subscriptActive = subscriptActive,
        superscriptActive = superscriptActive,
        onPaste = actions::onPaste,
        onCut = actions::onCut,
        onCopy = actions::onCopy,
        onToggleFormatPainter = actions::onToggleFormatPainter,
        onOpenFontPicker = actions::openFontPicker,
        onUpdateBlock = onUpdateBlock,
        onAddBlock = onAddBlock,
        onSortParagraphs = onSortParagraphs,
        onToggleMarks = actions::toggleMarks,
        onToggleSubscript = actions::onToggleSubscript,
        onToggleSuperscript = actions::onToggleSuperscript,
        onLineSpacingChange = onLineSpacingChange,
        onSetBlockBorder = actions::onSetBlockBorder,
        onOpenFind = actions::toggleFindBar,
        onSelectAll = actions::onSelectAll,
        onExportPdf = onExportPdf,
        onInsertSignatureLine = onInsertSignatureLine,
        onDictate = onDictate,
        onOpenEditor = actions::openEditor,
        onOpenAddIns = actions::openAddIns,
        onOpenTableDialog = actions::openTableDialog,
        onOpenHeaderFooter = actions::openHeaderFooter,
        onUpdateLayout = onUpdateLayout,
        onTogglePageBorder = actions::onTogglePageBorder,
        onInsertToc = onInsertToc,
        onOpenMailMerge = actions::openMailMerge,
        onToggleTrackChanges = actions::onToggleTrackChanges,
        onReadAloud = onReadAloud,
        onOpenWordCount = actions::openWordCount,
        onChangeViewLayout = onChangeViewLayout,
        onToggleRuler = onToggleRuler,
        onToggleOutline = actions::toggleOutline,
        onZoomPreset = onZoomPreset,
        onOpenHelp = actions::openHelp,
        onApplyStamp = actions::onApplyStamp,
        onInsertCoverPage = actions::openCoverPage,
        onInsertBlankPage = actions::onInsertBlankPage,
        onInsertPageBreak = actions::onInsertPageBreak,
        onQuickTable = actions::onQuickTable,
        onPickPicture = actions::pickPicture,
        onInsertShapes = actions::openShapes,
        onInsertIcons = actions::openIcons,
        onInsertModel3D = actions::openModel3D,
        onInsertSmartArt = actions::openSmartArt,
        onInsertChart = actions::openChart,
        onInsertScreenshot = actions::insertScreenshot,
        onInsertOnlineVideo = actions::openOnlineVideo,
        onInsertLink = actions::openLink,
        onInsertBookmark = actions::openBookmark,
        onInsertCrossRef = actions::openCrossRef,
        onOpenComments = actions::openComments,
        onHeaderPreset = actions::onHeaderPreset,
        onFooterPreset = actions::onFooterPreset,
        onChangePageNumber = actions::onChangePageNumber,
        onInsertTextBox = actions::openTextBox,
        onInsertQuickParts = actions::openQuickParts,
        onInsertWordArt = actions::openWordArt,
        onChangeDropCap = actions::onChangeDropCap,
        onInsertSigLineDual = actions::onInsertSigLineDual,
        onInsertDateTime = actions::openDateTime,
        onInsertObject = actions::openObject,
        onInsertEquation = actions::openEquation,
        onInsertSymbol = actions::openSymbol,
        onInsertESignature = actions::openESignature,
        onInsertIconPack = actions::openIconPack,
        onUpdateDesign = actions::onUpdateDesign,
        onOpenCustomWatermark = actions::openCustomWatermark,
        onOpenPageBorders = actions::openPageBorders,
        onSetDesignDefault = actions::onSetDesignDefault,
        onUpdateAdvLayout = onUpdateAdvLayout,
        onInsertLayoutBreak = actions::onInsertLayoutBreak,
        onOpenPageSetupDialog = actions::openPageSetup,
        onOpenParagraphDialog = actions::openParagraph,
        onBringForward = actions::onBringForward,
        onSendBackward = actions::onSendBackward,
        onAlignBlock = actions::onAlignBlock,
        onGroupBlocks = actions::onGroupBlocks,
        referencesState = referencesState,
        allBlocks = sortedBlocks,
        onUpdateReferences = actions::onUpdateReferences,
        onInsertOrUpdateToc = actions::onInsertOrUpdateToc,
        onSetHeadingLevel = actions::onSetHeadingLevel,
        onInsertFootnote = actions::onInsertFootnote,
        onInsertEndnote = actions::onInsertEndnote,
        onNavigateNote = actions::onNavigateNote,
        onOpenFootnoteSettings = actions::openFootnoteSettings,
        onOpenAddSource = actions::openAddSource,
        onOpenManageSources = actions::openManageSources,
        onInsertInTextCitation = actions::onInsertInTextCitation,
        onInsertBibliography = actions::onInsertBibliography,
        onOpenInsertCaption = actions::openInsertCaption,
        onInsertOrUpdateTableOfFigures = actions::onInsertOrUpdateTableOfFigures,
        onOpenMarkIndex = actions::openMarkIndex,
        onInsertOrUpdateIndex = actions::onInsertOrUpdateIndex,
        onOpenMarkAuthority = actions::openMarkAuthority,
        onInsertOrUpdateToa = actions::onInsertOrUpdateToa,
        mailingsState = mailingsState,
        onUpdateMailings = onUpdateMailings,
        onOpenEnvelopes = actions::openEnvelopes,
        onOpenLabels = actions::openLabels,
        onOpenNewRecipient = actions::openNewRecipient,
        onPickRecipientCsv = onPickRecipientCsv,
        onOpenEditRecipients = actions::openEditRecipients,
        onInsertMergeField = actions::onInsertMergeField,
        onInsertAddressBlock = actions::onInsertAddressBlock,
        onOpenGreetingLine = actions::openGreetingLine,
        onInsertMergeRule = actions::onInsertMergeRule,
        onOpenMatchFields = actions::openMatchFields,
        onUpdateLabels = actions::onUpdateLabels,
        onOpenFindRecipient = actions::openFindRecipient,
        onCheckMergeErrors = actions::onCheckMergeErrors,
        onFinishMergeAction = actions::onFinishMergeAction,
        onMergeToPdf = actions::onMergeToPdf,
        reviewState = reviewState,
        showCommentsPane = dlg.showComments,
        commentsCount = commentsCount,
        onUpdateReviewState = onUpdateReviewState,
        onOpenSpellingGrammar = actions::openSpellingGrammar,
        onOpenThesaurus = actions::openThesaurus,
        onCheckAccessibility = actions::openAccessibility,
        onOpenTranslate = actions::openTranslate,
        onOpenLanguage = actions::openLanguage,
        onNewComment = actions::onNewComment,
        onDeleteCommentAction = actions::onDeleteCommentAction,
        onNavigateComment = actions::onNavigateComment,
        onToggleCommentsPane = actions::toggleCommentsPane,
        onOpenMarkupOptions = actions::openMarkupOptions,
        onAcceptChange = actions::onAcceptChange,
        onRejectChange = actions::onRejectChange,
        onNavigateChange = actions::onNavigateChange,
        onOpenCompare = actions::openCompare,
        onOpenRestrictEditing = actions::openRestrictEditing,
        onDeleteAllInk = actions::onDeleteAllInk,
        onOpenDefinedTerms = actions::openDefinedTerms,
        onOpenLinkedNotes = actions::openLinkedNotes,
        viewState = viewState,
        docTitle = docTitle,
        onUpdateViewState = onUpdateViewState,
        onOpenZoomDialog = actions::openZoomDialog,
        onNewWindow = onNewWindow,
        onOpenMacros = actions::openMacros,
        onOpenProperties = actions::openProperties,
        onSwitchToHome = actions::switchToHome,
        developerState = developerState,
        onUpdateDeveloperState = onUpdateDeveloperState,
        onOpenVisualBasic = actions::openVisualBasic,
        onOpenMacroSecurity = actions::openMacroSecurity,
        onOpenWordAddIns = actions::openWordAddIns,
        onOpenComAddIns = actions::openComAddIns,
        onInsertDevControl = actions::onInsertDevControl,
        onOpenControlProperties = actions::onOpenControlProperties,
        onOpenTemplateDialog = actions::openTemplateDialog,
        drawState = drawState,
        onUpdateDrawState = onUpdateDrawState,
        onUndoStroke = onUndoStroke,
        onRedoStroke = onRedoStroke,
        onAddCustomPen = actions::addCustomPen,
        onInkToShape = onInkToShape,
        onInkToMath = actions::openInkToMath,
        onInsertDrawingCanvas = onInsertDrawingCanvas,
        onStartInkReplay = onStartInkReplay,
        onOpenInkHelp = actions::openInkHelp,
        ribbonDisplayMode = ribbonDisplayMode,
        onSelectRibbonMode = actions::onSelectRibbonMode,
        onCollapseRibbonNow = actions::onCollapseRibbonNow,
        ribbonActions = actions,
        onToast = onToast
    )
}
