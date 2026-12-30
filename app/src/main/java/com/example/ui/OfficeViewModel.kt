package com.example.ui

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.BlockType
import com.example.data.CellNumberFormat
import com.example.data.DocComment
import com.example.data.DocFontFamily
import com.example.data.DocType
import com.example.data.HomeSection
import com.example.data.OfficeDocument
import com.example.data.OfficeRepository
import com.example.data.PdfAnnType
import com.example.data.PdfAnnotation
import com.example.data.PresentationSlide
import com.example.data.SheetCell
import com.example.data.SlideBgStyle
import com.example.data.SlideLayoutType
import com.example.data.SlideTransition
import com.example.data.SpreadsheetEngine
import com.example.data.TemplateSpec
import com.example.data.TextAlignMode
import com.example.data.UserPreferences
import com.example.data.WriterBlock
import com.google.firebase.Timestamp
import com.google.firebase.firestore.FirebaseFirestoreException
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

sealed interface UiState<out T> {
    data object Loading : UiState<Nothing>
    data class Success<T>(val data: T) : UiState<T>
    data class Error(val message: String) : UiState<Nothing>
}

enum class SortOrder(val label: String) {
    MODIFIED("Last Modified"),
    TITLE("Title A–Z"),
    TYPE("Module Type")
}

@OptIn(ExperimentalCoroutinesApi::class)
class OfficeViewModel(
    private val repository: OfficeRepository,
    val currentUserId: String,
    val currentUserName: String,
    val currentUserEmail: String
) : ViewModel() {

    private fun <T> Flow<T>.toSafeUiState(label: String): StateFlow<UiState<T>> =
        map<T, UiState<T>> { UiState.Success(it) }
            .catch { error ->
                val firestoreError = generateSequence(error) { it.cause }
                    .filterIsInstance<FirebaseFirestoreException>()
                    .firstOrNull()
                if (firestoreError == null && error is CancellationException) throw error
                val root = firestoreError ?: error
                emit(UiState.Error(root.message ?: "Failed to load $label"))
            }
            .stateIn(
                scope = viewModelScope,
                started = SharingStarted.WhileSubscribed(5000L),
                initialValue = UiState.Loading
            )

    // --- Cloud Streams ---
    val documentsState: StateFlow<UiState<List<OfficeDocument>>> =
        repository.observeDocuments(currentUserId)
            .map { list -> list.sortedByDescending { it.updatedAt ?: it.createdAt ?: Timestamp(0, 0) } }
            .toSafeUiState("documents")

    val preferences: StateFlow<UserPreferences> =
        repository.observePreferences(currentUserId)
            .catch { error ->
                val firestoreError = generateSequence(error) { it.cause }
                    .filterIsInstance<FirebaseFirestoreException>()
                    .firstOrNull()
                if (firestoreError == null && error is CancellationException) throw error
                emit(UserPreferences(userId = currentUserId))
            }
            .stateIn(
                scope = viewModelScope,
                started = SharingStarted.WhileSubscribed(5000L),
                initialValue = UserPreferences(userId = currentUserId)
            )

    // --- Navigation & Tabs ---
    private val _homeSection = MutableStateFlow(HomeSection.HOME)
    val homeSection: StateFlow<HomeSection> = _homeSection.asStateFlow()

    private val _openTabIds = MutableStateFlow<List<String>>(emptyList())
    val openTabIds: StateFlow<List<String>> = _openTabIds.asStateFlow()

    // null means Home hub tab is active
    private val _activeDocId = MutableStateFlow<String?>(null)
    val activeDocId: StateFlow<String?> = _activeDocId.asStateFlow()

    // --- Hub Filters ---
    private val _searchQuery = MutableStateFlow("")
    val searchQuery: StateFlow<String> = _searchQuery.asStateFlow()

    private val _typeFilter = MutableStateFlow<DocType?>(null)
    val typeFilter: StateFlow<DocType?> = _typeFilter.asStateFlow()

    private val _folderFilter = MutableStateFlow<String?>(null)
    val folderFilter: StateFlow<String?> = _folderFilter.asStateFlow()

    private val _sortOrder = MutableStateFlow(SortOrder.MODIFIED)
    val sortOrder: StateFlow<SortOrder> = _sortOrder.asStateFlow()

    private val _gridView = MutableStateFlow(true)
    val gridView: StateFlow<Boolean> = _gridView.asStateFlow()

    // --- UI Feedback ---
    private val _isSaving = MutableStateFlow(false)
    val isSaving: StateFlow<Boolean> = _isSaving.asStateFlow()

    private val _statusMessage = MutableStateFlow<String?>(null)
    val statusMessage: StateFlow<String?> = _statusMessage.asStateFlow()

    // --- Active Document Subcollections ---
    val activeWriterBlocks: StateFlow<List<WriterBlock>> =
        _activeDocId.flatMapLatest { docId ->
            if (docId == null) flowOf(emptyList())
            else repository.observeWriterBlocks(currentUserId, docId)
        }.catch { error ->
            val firestoreError = generateSequence(error) { it.cause }
                .filterIsInstance<FirebaseFirestoreException>()
                .firstOrNull()
            if (firestoreError == null && error is CancellationException) throw error
            emit(emptyList())
        }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), emptyList())

    val activeSheetCells: StateFlow<List<SheetCell>> =
        _activeDocId.flatMapLatest { docId ->
            if (docId == null) flowOf(emptyList())
            else repository.observeSheetCells(currentUserId, docId)
        }.catch { error ->
            val firestoreError = generateSequence(error) { it.cause }
                .filterIsInstance<FirebaseFirestoreException>()
                .firstOrNull()
            if (firestoreError == null && error is CancellationException) throw error
            emit(emptyList())
        }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), emptyList())

    val activeSlides: StateFlow<List<PresentationSlide>> =
        _activeDocId.flatMapLatest { docId ->
            if (docId == null) flowOf(emptyList())
            else repository.observeSlides(currentUserId, docId)
        }.catch { error ->
            val firestoreError = generateSequence(error) { it.cause }
                .filterIsInstance<FirebaseFirestoreException>()
                .firstOrNull()
            if (firestoreError == null && error is CancellationException) throw error
            emit(emptyList())
        }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), emptyList())

    val activePdfAnnotations: StateFlow<List<PdfAnnotation>> =
        _activeDocId.flatMapLatest { docId ->
            if (docId == null) flowOf(emptyList())
            else repository.observePdfAnnotations(currentUserId, docId)
        }.catch { error ->
            val firestoreError = generateSequence(error) { it.cause }
                .filterIsInstance<FirebaseFirestoreException>()
                .firstOrNull()
            if (firestoreError == null && error is CancellationException) throw error
            emit(emptyList())
        }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), emptyList())

    val activeComments: StateFlow<List<DocComment>> =
        _activeDocId.flatMapLatest { docId ->
            if (docId == null) flowOf(emptyList())
            else repository.observeComments(currentUserId, docId)
        }.catch { error ->
            val firestoreError = generateSequence(error) { it.cause }
                .filterIsInstance<FirebaseFirestoreException>()
                .firstOrNull()
            if (firestoreError == null && error is CancellationException) throw error
            emit(emptyList())
        }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), emptyList())

    // --- Writer Undo Stack (per session) ---
    private val writerUndoStack = ArrayDeque<WriterBlock>()
    private val writerRedoStack = ArrayDeque<WriterBlock>()

    fun clearMessage() {
        _statusMessage.value = null
    }

    fun showMessage(msg: String) {
        _statusMessage.value = msg
    }

    fun selectHomeSection(section: HomeSection) {
        _homeSection.value = section
        _activeDocId.value = null
    }

    fun setSearchQuery(q: String) {
        _searchQuery.value = q
    }

    fun setTypeFilter(type: DocType?) {
        _typeFilter.value = type
    }

    fun setFolderFilter(folder: String?) {
        _folderFilter.value = folder
    }

    fun setSortOrder(order: SortOrder) {
        _sortOrder.value = order
    }

    fun toggleGridView() {
        _gridView.value = !_gridView.value
    }

    // --- Tab Management ---
    fun openDocument(docId: String) {
        val currentTabs = _openTabIds.value
        if (docId !in currentTabs) {
            _openTabIds.value = (currentTabs + docId).takeLast(8)
        }
        _activeDocId.value = docId
    }

    fun activateHomeTab() {
        _activeDocId.value = null
    }

    fun closeTab(docId: String) {
        val updated = _openTabIds.value.filterNot { it == docId }
        _openTabIds.value = updated
        if (_activeDocId.value == docId) {
            _activeDocId.value = updated.lastOrNull()
        }
    }

    // --- Preferences ---
    fun updatePreferences(
        darkMode: Boolean? = null,
        autoSave: Boolean? = null,
        showRuler: Boolean? = null,
        showStatusBar: Boolean? = null,
        ribbonCompact: Boolean? = null,
        defaultZoom: Long? = null
    ) {
        viewModelScope.launch {
            repository.savePreferences(darkMode, autoSave, showRuler, showStatusBar, ribbonCompact, defaultZoom)
                .onFailure { _statusMessage.value = "Could not save setting: ${it.localizedMessage}" }
        }
    }

    // --- Document Lifecycle ---
    fun createNewDocument(type: DocType, title: String? = null, folder: String = "My Documents") {
        viewModelScope.launch {
            _isSaving.value = true
            val defaultTitle = title?.trim()?.takeIf { it.isNotEmpty() } ?: when (type) {
                DocType.WRITER -> "Untitled Document"
                DocType.SPREADSHEET -> "Untitled Workbook"
                DocType.PRESENTATION -> "Untitled Presentation"
                DocType.PDF -> "Untitled PDF Review"
            }
            repository.createDocument(defaultTitle, type, folder, null)
                .onSuccess { doc ->
                    openDocument(doc.id)
                    _statusMessage.value = "Created ${doc.title}"
                }
                .onFailure { _statusMessage.value = "Create failed: ${it.localizedMessage}" }
            _isSaving.value = false
        }
    }

    fun importTextToWriter(title: String, bodyText: String) {
        viewModelScope.launch {
            _isSaving.value = true
            repository.createWriterWithContent(title, bodyText)
                .onSuccess { doc ->
                    openDocument(doc.id)
                    _statusMessage.value = "Opened $title in Writer"
                }
                .onFailure { _statusMessage.value = "Import failed: ${it.localizedMessage}" }
            _isSaving.value = false
        }
    }

    fun importParsedDocument(
        title: String,
        parsed: com.example.data.ParsedOfficeDocument,
        onCreated: (String) -> Unit = {}
    ) {
        viewModelScope.launch {
            _isSaving.value = true
            repository.createWriterFromParsedDocument(title, parsed)
                .onSuccess { doc ->
                    onCreated(doc.id)
                    openDocument(doc.id)
                    val warn = parsed.warnings.firstOrNull()?.let { " · $it" }.orEmpty()
                    _statusMessage.value = "Opened $title (${parsed.blocks.size} formatted blocks · ${parsed.formatLabel})$warn"
                }
                .onFailure { _statusMessage.value = "Import failed: ${it.localizedMessage}" }
            _isSaving.value = false
        }
    }

    fun importImageToWriter(title: String, imageUri: String) {
        importTextToWriter(title, com.example.ui.writer.RichBlockCodec.picture(imageUri, title))
    }

    fun importCsvToSheet(title: String, csvText: String) {
        viewModelScope.launch {
            _isSaving.value = true
            repository.createSpreadsheetFromCsv(title, csvText)
                .onSuccess { doc ->
                    openDocument(doc.id)
                    _statusMessage.value = "Imported $title to Spreadsheets"
                }
                .onFailure { _statusMessage.value = "CSV import failed: ${it.localizedMessage}" }
            _isSaving.value = false
        }
    }

    fun createFromTemplate(template: TemplateSpec) {
        viewModelScope.launch {
            _isSaving.value = true
            repository.createDocument(template.title, template.docType, template.folder, template.id)
                .onSuccess { doc ->
                    openDocument(doc.id)
                    _statusMessage.value = "Opened template: ${template.title}"
                }
                .onFailure { _statusMessage.value = "Template failed: ${it.localizedMessage}" }
            _isSaving.value = false
        }
    }

    fun loadStarterWorkspace() {
        viewModelScope.launch {
            _isSaving.value = true
            repository.createStarterWorkspace()
                .onSuccess { _statusMessage.value = "Starter workspace created with 4 sample files" }
                .onFailure { _statusMessage.value = "Could not create starter files: ${it.localizedMessage}" }
            _isSaving.value = false
        }
    }

    fun toggleStar(doc: OfficeDocument) {
        viewModelScope.launch {
            repository.updateDocumentMeta(doc.id, starred = !doc.starred)
                .onFailure { _statusMessage.value = "Update failed: ${it.localizedMessage}" }
        }
    }

    fun renameDocument(docId: String, newTitle: String) {
        viewModelScope.launch {
            _isSaving.value = true
            repository.updateDocumentMeta(docId, title = newTitle)
                .onSuccess { _statusMessage.value = "Renamed document" }
                .onFailure { _statusMessage.value = "Rename failed: ${it.localizedMessage}" }
            _isSaving.value = false
        }
    }

    fun moveDocumentToFolder(docId: String, folder: String) {
        viewModelScope.launch {
            repository.updateDocumentMeta(docId, folder = folder)
                .onSuccess { _statusMessage.value = "Moved to $folder" }
                .onFailure { _statusMessage.value = "Move failed: ${it.localizedMessage}" }
        }
    }

    fun setTrashed(doc: OfficeDocument, trashed: Boolean) {
        viewModelScope.launch {
            if (trashed && _activeDocId.value == doc.id) closeTab(doc.id)
            repository.updateDocumentMeta(doc.id, trashed = trashed)
                .onSuccess { _statusMessage.value = if (trashed) "Moved to Trash" else "Restored document" }
                .onFailure { _statusMessage.value = "Action failed: ${it.localizedMessage}" }
        }
    }

    fun deleteForever(docId: String) {
        viewModelScope.launch {
            closeTab(docId)
            repository.deleteDocumentPermanently(docId)
                .onSuccess { _statusMessage.value = "Deleted permanently" }
                .onFailure { _statusMessage.value = "Delete failed: ${it.localizedMessage}" }
        }
    }

    fun emptyTrash() {
        val trashedIds = (documentsState.value as? UiState.Success)?.data
            ?.filter { it.trashed }?.map { it.id }.orEmpty()
        if (trashedIds.isEmpty()) {
            _statusMessage.value = "Trash is already empty"
            return
        }
        viewModelScope.launch {
            _isSaving.value = true
            trashedIds.forEach { closeTab(it) }
            repository.deleteDocumentsBatch(trashedIds)
                .onSuccess { count -> _statusMessage.value = "Cleared $count trashed file(s)" }
                .onFailure { _statusMessage.value = "Clear trash failed: ${it.localizedMessage}" }
            _isSaving.value = false
        }
    }

    fun clearAllDocuments() {
        val allIds = (documentsState.value as? UiState.Success)?.data?.map { it.id }.orEmpty()
        if (allIds.isEmpty()) {
            _statusMessage.value = "No saved files to clear"
            return
        }
        viewModelScope.launch {
            _isSaving.value = true
            _openTabIds.value = emptyList()
            _activeDocId.value = null
            repository.deleteDocumentsBatch(allIds)
                .onSuccess { count -> _statusMessage.value = "Cleared $count file(s)" }
                .onFailure { _statusMessage.value = "Clear files failed: ${it.localizedMessage}" }
            _isSaving.value = false
        }
    }

    fun duplicateDocument(doc: OfficeDocument) {
        viewModelScope.launch {
            repository.duplicateDocument(doc)
                .onSuccess { _statusMessage.value = "Duplicated ${doc.title}" }
                .onFailure { _statusMessage.value = "Duplicate failed: ${it.localizedMessage}" }
        }
    }

    fun updateZoom(docId: String, zoom: Long) {
        viewModelScope.launch {
            repository.updateDocumentMeta(docId, zoomPercent = zoom.coerceIn(50L, 250L))
        }
    }

    fun updateTheme(docId: String, themeId: String) {
        viewModelScope.launch {
            repository.updateDocumentMeta(docId, themeId = themeId)
        }
    }

    fun updatePageCount(docId: String, pageCount: Long) {
        viewModelScope.launch {
            repository.updateDocumentMeta(docId, pageCount = pageCount.coerceAtLeast(1L))
        }
    }

    // --- Writer Actions ---
    fun saveWriterBlock(docId: String, block: WriterBlock, recordUndo: Boolean = false) {
        viewModelScope.launch {
            _isSaving.value = true
            if (recordUndo) {
                val previous = activeWriterBlocks.value.firstOrNull { it.id == block.id }
                if (previous != null) {
                    writerUndoStack.addLast(previous)
                    if (writerUndoStack.size > 25) writerUndoStack.removeFirst()
                    writerRedoStack.clear()
                }
            }
            repository.upsertWriterBlock(docId, block)
                .onSuccess {
                    // Refresh word count & preview text lazily
                    val allBlocks = activeWriterBlocks.value.map { if (it.id == block.id) block else it }
                    val wc = allBlocks.sumOf { b ->
                        b.text.trim().split(Regex("\\s+")).count { w -> w.isNotBlank() }.toLong()
                    }
                    val preview = allBlocks.firstOrNull { it.text.isNotBlank() && it.type != BlockType.TITLE }
                        ?.text?.take(140) ?: block.text.take(140)
                    repository.updateDocumentMeta(docId, wordCount = wc, previewText = preview)
                }
                .onFailure { _statusMessage.value = "Save failed: ${it.localizedMessage}" }
            _isSaving.value = false
        }
    }

    fun undoWriter(docId: String) {
        val prev = writerUndoStack.removeLastOrNull() ?: return
        val current = activeWriterBlocks.value.firstOrNull { it.id == prev.id }
        if (current != null) writerRedoStack.addLast(current)
        saveWriterBlock(docId, prev, recordUndo = false)
        _statusMessage.value = "Undid last edit"
    }

    fun redoWriter(docId: String) {
        val next = writerRedoStack.removeLastOrNull() ?: return
        val current = activeWriterBlocks.value.firstOrNull { it.id == next.id }
        if (current != null) writerUndoStack.addLast(current)
        saveWriterBlock(docId, next, recordUndo = false)
        _statusMessage.value = "Redid edit"
    }

    fun addWriterBlock(docId: String, type: BlockType, initialText: String = "") {
        val maxOrder = activeWriterBlocks.value.maxOfOrNull { it.order } ?: -1L
        val fontSize = when (type) {
            BlockType.TITLE -> 26L
            BlockType.H1 -> 20L
            BlockType.H2 -> 17L
            BlockType.H3 -> 15L
            BlockType.CALLOUT -> 13L
            else -> 14L
        }
        val bold = type in listOf(BlockType.TITLE, BlockType.H1, BlockType.H2, BlockType.H3)
        val family = when (type) {
            BlockType.TABLE -> DocFontFamily.MONO
            BlockType.PARAGRAPH, BlockType.QUOTE -> DocFontFamily.SERIF
            else -> DocFontFamily.SANS
        }
        val defaultText = initialText.ifBlank {
            when (type) {
                BlockType.TITLE -> "Document Title"
                BlockType.H1 -> "Section Heading"
                BlockType.H2 -> "Subheading"
                BlockType.H3 -> "Topic"
                BlockType.BULLET -> "New bullet point"
                BlockType.NUMBERED -> "Numbered item"
                BlockType.CHECKLIST -> "Action item"
                BlockType.QUOTE -> "Insert key quote or executive takeaway."
                BlockType.CALLOUT -> "Highlight note for reviewers."
                BlockType.TABLE -> "Column A | Column B | Column C\nValue 1 | Value 2 | Value 3"
                BlockType.DIVIDER -> ""
                BlockType.PARAGRAPH -> "Write paragraph content here."
            }
        }
        val block = WriterBlock(
            order = maxOrder + 1L,
            blockType = type.name,
            text = defaultText,
            bold = bold,
            italic = type == BlockType.QUOTE,
            fontSize = fontSize,
            fontFamily = family.name,
            align = TextAlignMode.LEFT.name,
            textColorHex = if (type == BlockType.CALLOUT) "#1E3A8A" else "#0F172A",
            highlightHex = if (type == BlockType.CALLOUT) "#EFF6FF" else ""
        )
        saveWriterBlock(docId, block)
    }

    fun deleteWriterBlock(docId: String, blockId: String) {
        viewModelScope.launch {
            repository.deleteWriterBlock(docId, blockId)
                .onFailure { _statusMessage.value = "Could not delete block: ${it.localizedMessage}" }
        }
    }

    fun moveWriterBlock(docId: String, block: WriterBlock, moveUp: Boolean) {
        val sorted = activeWriterBlocks.value.sortedBy { it.order }
        val idx = sorted.indexOfFirst { it.id == block.id }
        if (idx == -1) return
        val swapIdx = if (moveUp) idx - 1 else idx + 1
        if (swapIdx !in sorted.indices) return
        val other = sorted[swapIdx]
        viewModelScope.launch {
            repository.upsertWriterBlock(docId, block.copy(order = other.order))
            repository.upsertWriterBlock(docId, other.copy(order = block.order))
        }
    }

    fun findAndReplaceAll(docId: String, findText: String, replaceText: String): Int {
        if (findText.isBlank()) return 0
        val matches = activeWriterBlocks.value.filter { it.text.contains(findText, ignoreCase = true) }
        if (matches.isEmpty()) return 0
        viewModelScope.launch {
            matches.forEach { b ->
                val updated = b.text.replace(findText, replaceText, ignoreCase = true)
                repository.upsertWriterBlock(docId, b.copy(text = updated))
            }
            _statusMessage.value = "Replaced in ${matches.size} block(s)"
        }
        return matches.size
    }

    // --- Spreadsheet Actions ---
    fun saveSheetCell(docId: String, cell: SheetCell) {
        viewModelScope.launch {
            _isSaving.value = true
            if (cell.rawValue.isEmpty() && cell.bgColorHex.isEmpty() && !cell.bold && !cell.italic && cell.numberFormat == CellNumberFormat.GENERAL.name) {
                repository.deleteSheetCell(docId, cell.sheetName, cell.row.toInt(), cell.col.toInt())
            } else {
                repository.upsertSheetCell(docId, cell)
                    .onFailure { _statusMessage.value = "Cell save failed: ${it.localizedMessage}" }
            }
            _isSaving.value = false
        }
    }

    fun addSheetTab(doc: OfficeDocument) {
        val current = doc.sheetNames.ifEmpty { listOf("Sheet1") }
        if (current.size >= 8) {
            _statusMessage.value = "Maximum 8 sheets per workbook"
            return
        }
        val nextName = "Sheet${current.size + 1}"
        viewModelScope.launch {
            repository.updateDocumentMeta(doc.id, sheetNames = current + nextName)
                .onSuccess { _statusMessage.value = "Added $nextName" }
        }
    }

    fun sortColumn(docId: String, sheetName: String, col: Int, ascending: Boolean) {
        val sheetCells = activeSheetCells.value.filter { it.sheetName == sheetName }
        val dataRows = sheetCells.map { it.row.toInt() }.distinct().filter { it > 0 }.sorted()
        if (dataRows.size < 2) return
        val rowsMap = dataRows.associateWith { r -> sheetCells.filter { it.row.toInt() == r } }
        val sortedKeys = if (ascending) {
            dataRows.sortedBy { r -> rowsMap[r]?.firstOrNull { it.col.toInt() == col }?.rawValue?.lowercase() ?: "" }
        } else {
            dataRows.sortedByDescending { r -> rowsMap[r]?.firstOrNull { it.col.toInt() == col }?.rawValue?.lowercase() ?: "" }
        }
        viewModelScope.launch {
            _isSaving.value = true
            sortedKeys.forEachIndexed { idx, oldRow ->
                val newRow = dataRows[idx].toLong()
                rowsMap[oldRow]?.forEach { cell ->
                    repository.upsertSheetCell(docId, cell.copy(row = newRow))
                }
            }
            _statusMessage.value = "Sorted column ${SpreadsheetEngine.colLabel(col)}"
            _isSaving.value = false
        }
    }

    // --- Presentation Actions ---
    fun saveSlide(docId: String, slide: PresentationSlide) {
        viewModelScope.launch {
            _isSaving.value = true
            repository.upsertSlide(docId, slide)
                .onFailure { _statusMessage.value = "Slide save failed: ${it.localizedMessage}" }
            _isSaving.value = false
        }
    }

    fun addSlide(docId: String, layout: SlideLayoutType = SlideLayoutType.BULLET_CONTENT) {
        val maxOrder = activeSlides.value.maxOfOrNull { it.order } ?: -1L
        val slide = PresentationSlide(
            order = maxOrder + 1L,
            layout = layout.name,
            title = when (layout) {
                SlideLayoutType.TITLE_COVER -> "New Cover Slide"
                SlideLayoutType.KEY_METRICS -> "Key Highlights"
                SlideLayoutType.TWO_COLUMN -> "Comparison Overview"
                SlideLayoutType.CLOSING -> "Next Steps & Q&A"
                SlideLayoutType.BULLET_CONTENT -> "Slide Headline"
            },
            subtitle = "Add a supporting takeaway",
            bullets = listOf("Key point one", "Key point two", "Key point three"),
            speakerNotes = "",
            accentHex = "#EA580C",
            bgStyle = if (layout == SlideLayoutType.TITLE_COVER) SlideBgStyle.ARTWORK.name else SlideBgStyle.LIGHT.name,
            transition = SlideTransition.FADE.name
        )
        viewModelScope.launch {
            repository.upsertSlide(docId, slide).onSuccess {
                repository.updateDocumentMeta(docId, pageCount = (activeSlides.value.size + 1).toLong())
            }
        }
    }

    fun duplicateSlide(docId: String, source: PresentationSlide) {
        val maxOrder = activeSlides.value.maxOfOrNull { it.order } ?: 0L
        viewModelScope.launch {
            repository.upsertSlide(docId, source.copy(id = "", order = maxOrder + 1L, title = "${source.title} (Copy)"))
                .onSuccess {
                    repository.updateDocumentMeta(docId, pageCount = (activeSlides.value.size + 1).toLong())
                }
        }
    }

    fun deleteSlide(docId: String, slideId: String) {
        if (activeSlides.value.size <= 1) {
            _statusMessage.value = "A deck needs at least one slide"
            return
        }
        viewModelScope.launch {
            repository.deleteSlide(docId, slideId).onSuccess {
                repository.updateDocumentMeta(docId, pageCount = (activeSlides.value.size - 1).coerceAtLeast(1).toLong())
            }
        }
    }

    fun moveSlide(docId: String, slide: PresentationSlide, up: Boolean) {
        val sorted = activeSlides.value.sortedBy { it.order }
        val idx = sorted.indexOfFirst { it.id == slide.id }
        val targetIdx = if (up) idx - 1 else idx + 1
        if (idx == -1 || targetIdx !in sorted.indices) return
        val other = sorted[targetIdx]
        viewModelScope.launch {
            repository.upsertSlide(docId, slide.copy(order = other.order))
            repository.upsertSlide(docId, other.copy(order = slide.order))
        }
    }

    // --- PDF Actions ---
    fun addPdfAnnotation(docId: String, ann: PdfAnnotation) {
        viewModelScope.launch {
            _isSaving.value = true
            repository.addPdfAnnotation(docId, ann)
                .onSuccess { _statusMessage.value = "Added ${ann.type.label}" }
                .onFailure { _statusMessage.value = "Annotation failed: ${it.localizedMessage}" }
            _isSaving.value = false
        }
    }

    fun deletePdfAnnotation(docId: String, annId: String) {
        viewModelScope.launch {
            repository.deletePdfAnnotation(docId, annId)
                .onFailure { _statusMessage.value = "Could not delete annotation: ${it.localizedMessage}" }
        }
    }

    fun addPdfPage(doc: OfficeDocument) {
        viewModelScope.launch {
            val next = (doc.pageCount + 1L).coerceAtMost(50L)
            repository.updateDocumentMeta(doc.id, pageCount = next)
                .onSuccess { _statusMessage.value = "Added Page $next" }
        }
    }

    // --- Shared Review Comments ---
    fun addComment(docId: String, text: String, anchorLabel: String) {
        if (text.isBlank()) return
        viewModelScope.launch {
            repository.addComment(docId, currentUserName.ifBlank { "Reviewer" }, text, anchorLabel)
                .onSuccess { _statusMessage.value = "Comment posted" }
                .onFailure { _statusMessage.value = "Comment failed: ${it.localizedMessage}" }
        }
    }

    fun toggleCommentResolved(docId: String, comment: DocComment) {
        viewModelScope.launch {
            repository.toggleCommentResolved(docId, comment.id, !comment.resolved)
        }
    }

    fun deleteComment(docId: String, commentId: String) {
        viewModelScope.launch {
            repository.deleteComment(docId, commentId)
        }
    }
}
