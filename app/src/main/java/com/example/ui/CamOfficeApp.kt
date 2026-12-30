package com.example.ui

import android.content.Intent
import android.net.Uri
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.displayCutout
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.ime
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.union
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.Logout
import androidx.compose.material.icons.rounded.CloudDone
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.History
import androidx.compose.material.icons.rounded.Home
import androidx.compose.material.icons.rounded.Star
import androidx.compose.material.icons.rounded.ViewQuilt
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import androidx.credentials.CredentialManager
import androidx.lifecycle.ViewModelProvider.AndroidViewModelFactory.Companion.APPLICATION_KEY
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.example.R
import com.example.data.DocType
import com.example.data.HomeSection
import com.example.data.OfficeFormatEngine
import com.example.data.OfficeRepository
import com.example.data.TabletFileAccess
import com.example.data.TabletFileEntry
import com.example.data.TabletFileLinkStore
import com.example.ui.auth.AuthScreen
import com.example.ui.auth.signOutUser
import com.example.ui.components.OfficeTopTabStrip
import com.example.ui.home.HomeHubScreen
import com.example.ui.home.TabletFileViewerDialog
import com.example.ui.pdf.PdfStudioScreen
import kotlinx.coroutines.launch
import com.example.ui.presentation.PresentationEditorScreen
import com.example.ui.spreadsheet.SpreadsheetEditorScreen
import com.example.ui.theme.CamOfficeHeritageTheme
import com.example.ui.theme.CamOfficeTheme
import com.example.ui.theme.HeritageThemeSelectorBar
import com.example.ui.theme.HeritageThemeStore
import com.example.ui.theme.LocalHeritageTheme
import com.example.ui.theme.PdfRed
import com.example.ui.writer.WriterEditorScreen
import androidx.compose.runtime.CompositionLocalProvider
import com.google.firebase.Firebase
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.auth
import com.google.firebase.firestore.FirebaseFirestore

@Composable
fun CamOfficeApp(
    incomingFileUri: Uri? = null,
    onConsumeIncomingUri: () -> Unit = {}
) {
    val context = LocalContext.current
    var currentUser by remember { mutableStateOf(Firebase.auth.currentUser) }
    var heritageTheme by remember(context) { mutableStateOf(HeritageThemeStore.load(context)) }
    val onChangeHeritage: (CamOfficeHeritageTheme) -> Unit = { chosen ->
        heritageTheme = chosen
        HeritageThemeStore.save(context, chosen)
    }

    DisposableEffect(Unit) {
        val listener = FirebaseAuth.AuthStateListener { auth ->
            currentUser = auth.currentUser
        }
        Firebase.auth.addAuthStateListener(listener)
        onDispose { Firebase.auth.removeAuthStateListener(listener) }
    }

    CompositionLocalProvider(LocalHeritageTheme provides heritageTheme) {
        val user = currentUser
        if (user == null) {
            CamOfficeTheme(darkTheme = false) {
                AuthScreen(
                    heritageTheme = heritageTheme,
                    onSelectHeritageTheme = onChangeHeritage,
                    onAuthSuccess = { currentUser = Firebase.auth.currentUser }
                )
            }
        } else {
            key(user.uid) {
                val vm: OfficeViewModel = viewModel(
                    key = user.uid,
                    factory = viewModelFactory {
                        initializer {
                            val app = checkNotNull(this[APPLICATION_KEY]) {
                                "APPLICATION_KEY missing from CreationExtras"
                            }
                            val databaseId = app.getString(R.string.firestore_database_id)
                            val db = FirebaseFirestore.getInstance(databaseId)
                            OfficeViewModel(
                                repository = OfficeRepository(db),
                                currentUserId = user.uid,
                                currentUserName = user.displayName ?: user.email?.substringBefore("@") ?: "User",
                                currentUserEmail = user.email ?: ""
                            )
                        }
                    }
                )
                AuthenticatedWorkspace(
                    viewModel = vm,
                    heritageTheme = heritageTheme,
                    onSelectHeritageTheme = onChangeHeritage,
                    incomingFileUri = incomingFileUri,
                    onConsumeIncomingUri = onConsumeIncomingUri
                )
            }
        }
    }
}

@Composable
private fun AuthenticatedWorkspace(
    viewModel: OfficeViewModel,
    heritageTheme: CamOfficeHeritageTheme,
    onSelectHeritageTheme: (CamOfficeHeritageTheme) -> Unit,
    incomingFileUri: Uri? = null,
    onConsumeIncomingUri: () -> Unit = {}
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val credentialManager = remember(context) { CredentialManager.create(context) }

    val docsState by viewModel.documentsState.collectAsStateWithLifecycle()
    val prefs by viewModel.preferences.collectAsStateWithLifecycle()
    val homeSection by viewModel.homeSection.collectAsStateWithLifecycle()
    val openTabIds by viewModel.openTabIds.collectAsStateWithLifecycle()
    val activeDocId by viewModel.activeDocId.collectAsStateWithLifecycle()
    val searchQuery by viewModel.searchQuery.collectAsStateWithLifecycle()
    val typeFilter by viewModel.typeFilter.collectAsStateWithLifecycle()
    val folderFilter by viewModel.folderFilter.collectAsStateWithLifecycle()
    val sortOrder by viewModel.sortOrder.collectAsStateWithLifecycle()
    val gridView by viewModel.gridView.collectAsStateWithLifecycle()
    val isSaving by viewModel.isSaving.collectAsStateWithLifecycle()
    val statusMessage by viewModel.statusMessage.collectAsStateWithLifecycle()

    val writerBlocks by viewModel.activeWriterBlocks.collectAsStateWithLifecycle()
    val sheetCells by viewModel.activeSheetCells.collectAsStateWithLifecycle()
    val slides by viewModel.activeSlides.collectAsStateWithLifecycle()
    val pdfAnnotations by viewModel.activePdfAnnotations.collectAsStateWithLifecycle()
    val comments by viewModel.activeComments.collectAsStateWithLifecycle()

    var showSettings by remember { mutableStateOf(false) }
    var recentTabletFiles by remember(context) { mutableStateOf(TabletFileAccess.loadRecents(context)) }
    var activeTabletFile by remember { mutableStateOf<TabletFileEntry?>(null) }
    var writerHasUnsavedChanges by remember { mutableStateOf(false) }
    var pendingWriterExitAction by remember { mutableStateOf<(() -> Unit)?>(null) }
    val snackbarHostState = remember { SnackbarHostState() }

    // Helper to open any tablet file directly in its existing editable format without duplicating
    val openTabletFileDirectly: (TabletFileEntry, Boolean) -> Unit = { file, canWrite ->
        val uri = Uri.parse(file.uriString)
        val existingDocs = (docsState as? UiState.Success)?.data.orEmpty()
        val existingDocId = TabletFileLinkStore.findDocIdByUri(context, file.uriString)
        val existingDoc = existingDocId?.let { id -> existingDocs.firstOrNull { it.id == id } }
        val baseTitle = file.name.substringBeforeLast(".").ifBlank { file.name }
        if (existingDoc != null) {
            viewModel.openDocument(existingDoc.id)
            viewModel.showMessage("Opened ${file.name} (linked editable)")
        } else {
            when {
                file.isCsv -> scope.launch {
                    TabletFileAccess.readTextFile(context, uri)
                        .onSuccess { csv -> viewModel.importCsvToSheet(baseTitle, csv) }
                        .onFailure { activeTabletFile = file }
                }
                file.isImage -> viewModel.importImageToWriter(baseTitle, file.uriString)
                file.isImportableToWriter -> scope.launch {
                    OfficeFormatEngine.parseDocument(context, uri, file)
                        .onSuccess { parsed ->
                            viewModel.importParsedDocument(baseTitle, parsed) { docId ->
                                TabletFileLinkStore.linkDocument(context, docId, file, writable = canWrite)
                                if (parsed.headerText.isNotBlank() || parsed.footerText.isNotBlank()) {
                                    TabletFileLinkStore.saveHeaderFooter(context, docId, parsed.headerText, parsed.footerText)
                                }
                            }
                        }
                        .onFailure { activeTabletFile = file }
                }
                else -> activeTabletFile = file
            }
        }
    }

    // Zero-permission SAF browser allowing access to ALL file types on the tablet
    val tabletFileLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument()
    ) { uri ->
        if (uri != null) {
            val canWrite = TabletFileLinkStore.takeReadWritePermission(context, uri)
            val entry = TabletFileAccess.inspectUri(context, uri)
            recentTabletFiles = TabletFileAccess.saveRecent(context, entry)
            if (entry.isImportableToWriter || entry.isCsv) {
                openTabletFileDirectly(entry, canWrite)
            } else {
                activeTabletFile = entry
            }
        }
    }

    // Automatically open files tapped directly from tablet file managers / mail / downloads
    LaunchedEffect(incomingFileUri) {
        val uri = incomingFileUri ?: return@LaunchedEffect
        val canWrite = TabletFileLinkStore.takeReadWritePermission(context, uri)
        val file = TabletFileAccess.inspectUri(context, uri)
        recentTabletFiles = TabletFileAccess.saveRecent(context, file)
        openTabletFileDirectly(file, canWrite)
        onConsumeIncomingUri()
    }

    LaunchedEffect(statusMessage) {
        statusMessage?.let { msg ->
            snackbarHostState.showSnackbar(msg)
            viewModel.clearMessage()
        }
    }

    val allDocs = (docsState as? UiState.Success)?.data.orEmpty()
    val openTabs = remember(openTabIds, allDocs) {
        openTabIds.mapNotNull { id -> allDocs.firstOrNull { it.id == id } }
    }
    val activeDoc = remember(activeDocId, allDocs) {
        activeDocId?.let { id -> allDocs.firstOrNull { it.id == id } }
    }

    val guardUnsavedWriter: (() -> Unit) -> Unit = { action ->
        if (activeDoc?.type == DocType.WRITER && writerHasUnsavedChanges) {
            pendingWriterExitAction = action
        } else {
            action()
        }
    }

    // Handle Android Back button when inside an editor tab
    BackHandler(enabled = activeDoc != null) {
        guardUnsavedWriter { viewModel.activateHomeTab() }
    }

    CamOfficeTheme(darkTheme = prefs.darkMode) {
        Scaffold(
            modifier = Modifier
                .fillMaxSize()
                .windowInsetsPadding(WindowInsets.displayCutout.union(WindowInsets.ime)),
            snackbarHost = { SnackbarHost(snackbarHostState) },
            topBar = {
                OfficeTopTabStrip(
                    openTabs = openTabs,
                    activeDocId = activeDoc?.id,
                    onHomeClick = { guardUnsavedWriter { viewModel.activateHomeTab() } },
                    onSelectTab = { targetId ->
                        if (targetId == activeDoc?.id) Unit
                        else guardUnsavedWriter { viewModel.openDocument(targetId) }
                    },
                    onCloseTab = { tabId ->
                        if (tabId == activeDoc?.id) {
                            guardUnsavedWriter { viewModel.closeTab(tabId) }
                        } else {
                            viewModel.closeTab(tabId)
                        }
                    },
                    onCreateNew = { type ->
                        guardUnsavedWriter { viewModel.createNewDocument(type) }
                    }
                )
            },
            bottomBar = {
                // On compact screens while on Home hub, show standard Material 3 bottom NavigationBar
                if (activeDoc == null) {
                    CompactBottomNavIfNarrow(
                        section = homeSection,
                        onSelect = { viewModel.selectHomeSection(it) }
                    )
                }
            }
        ) { innerPadding ->
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(innerPadding)
            ) {
                if (activeDoc == null) {
                    HomeHubScreen(
                        docsState = docsState,
                        section = homeSection,
                        searchQuery = searchQuery,
                        typeFilter = typeFilter,
                        folderFilter = folderFilter,
                        sortOrder = sortOrder,
                        gridView = gridView,
                        userName = viewModel.currentUserName,
                        onSelectSection = viewModel::selectHomeSection,
                        onSearchChange = viewModel::setSearchQuery,
                        onTypeFilter = viewModel::setTypeFilter,
                        onFolderFilter = viewModel::setFolderFilter,
                        onSortChange = viewModel::setSortOrder,
                        onToggleGrid = viewModel::toggleGridView,
                        onOpenDoc = viewModel::openDocument,
                        onCreateNew = { type -> viewModel.createNewDocument(type) },
                        onCreateTemplate = viewModel::createFromTemplate,
                        onLoadStarter = viewModel::loadStarterWorkspace,
                        onToggleStar = viewModel::toggleStar,
                        onRenameDoc = viewModel::renameDocument,
                        onMoveDoc = viewModel::moveDocumentToFolder,
                        onDuplicateDoc = viewModel::duplicateDocument,
                        onTrashDoc = viewModel::setTrashed,
                        onDeleteForever = viewModel::deleteForever,
                        onOpenSettings = { showSettings = true },
                        recentTabletFiles = recentTabletFiles,
                        onOpenTabletFilePicker = { tabletFileLauncher.launch(arrayOf("*/*")) },
                        onSelectTabletFile = { activeTabletFile = it },
                        onClearRecentHistory = {
                            TabletFileAccess.clearRecents(context)
                            recentTabletFiles = emptyList()
                            viewModel.showMessage("Cleared recent file history")
                        },
                        onClearAllFiles = {
                            viewModel.clearAllDocuments()
                        },
                        onEmptyTrash = {
                            viewModel.emptyTrash()
                        },
                        heritageTheme = heritageTheme,
                        onSelectHeritageTheme = onSelectHeritageTheme
                    )
                } else {
                    when (activeDoc.type) {
                        DocType.WRITER -> WriterEditorScreen(
                            doc = activeDoc,
                            blocks = writerBlocks,
                            comments = comments,
                            isSaving = isSaving,
                            autoSave = prefs.autoSave,
                            showRulerDefault = prefs.showRuler,
                            ribbonCompact = prefs.ribbonCompact,
                            onToggleAutoSave = { viewModel.updatePreferences(autoSave = it) },
                            onRenameDoc = { newTitle -> viewModel.renameDocument(activeDoc.id, newTitle) },
                            onNewBlankDoc = { guardUnsavedWriter { viewModel.createNewDocument(DocType.WRITER) } },
                            onSaveBlock = { blk, rec -> viewModel.saveWriterBlock(activeDoc.id, blk, rec) },
                            onAddBlock = { t, txt -> viewModel.addWriterBlock(activeDoc.id, t, txt) },
                            onDeleteBlock = { bid -> viewModel.deleteWriterBlock(activeDoc.id, bid) },
                            onMoveBlock = { blk, up -> viewModel.moveWriterBlock(activeDoc.id, blk, up) },
                            onUndo = { viewModel.undoWriter(activeDoc.id) },
                            onRedo = { viewModel.redoWriter(activeDoc.id) },
                            onFindReplace = { f, r -> viewModel.findAndReplaceAll(activeDoc.id, f, r) },
                            onZoomChange = { z -> viewModel.updateZoom(activeDoc.id, z) },
                            onThemeChange = { th -> viewModel.updateTheme(activeDoc.id, th) },
                            onUpdatePageCount = { count -> viewModel.updatePageCount(activeDoc.id, count) },
                            onAddComment = { txt, anchor -> viewModel.addComment(activeDoc.id, txt, anchor) },
                            onToggleCommentResolved = { c -> viewModel.toggleCommentResolved(activeDoc.id, c) },
                            onDeleteComment = { cid -> viewModel.deleteComment(activeDoc.id, cid) },
                            onToast = viewModel::showMessage,
                            onOpenTabletFile = { tabletFileLauncher.launch(arrayOf("*/*")) },
                            onDirtyStateChanged = { dirty -> writerHasUnsavedChanges = dirty },
                            pendingExitAction = pendingWriterExitAction,
                            onClearPendingExit = { pendingWriterExitAction = null }
                        )
                        DocType.SPREADSHEET -> SpreadsheetEditorScreen(
                            doc = activeDoc,
                            cells = sheetCells,
                            comments = comments,
                            isSaving = isSaving,
                            ribbonCompact = prefs.ribbonCompact,
                            onSaveCell = { cell -> viewModel.saveSheetCell(activeDoc.id, cell) },
                            onAddSheetTab = { viewModel.addSheetTab(activeDoc) },
                            onSortColumn = { s, c, asc -> viewModel.sortColumn(activeDoc.id, s, c, asc) },
                            onZoomChange = { z -> viewModel.updateZoom(activeDoc.id, z) },
                            onAddComment = { txt, anchor -> viewModel.addComment(activeDoc.id, txt, anchor) },
                            onToggleCommentResolved = { c -> viewModel.toggleCommentResolved(activeDoc.id, c) },
                            onDeleteComment = { cid -> viewModel.deleteComment(activeDoc.id, cid) },
                            onToast = viewModel::showMessage
                        )
                        DocType.PRESENTATION -> PresentationEditorScreen(
                            doc = activeDoc,
                            slides = slides,
                            comments = comments,
                            isSaving = isSaving,
                            ribbonCompact = prefs.ribbonCompact,
                            onSaveSlide = { s -> viewModel.saveSlide(activeDoc.id, s) },
                            onAddSlide = { layout -> viewModel.addSlide(activeDoc.id, layout) },
                            onDuplicateSlide = { s -> viewModel.duplicateSlide(activeDoc.id, s) },
                            onDeleteSlide = { sid -> viewModel.deleteSlide(activeDoc.id, sid) },
                            onMoveSlide = { s, up -> viewModel.moveSlide(activeDoc.id, s, up) },
                            onZoomChange = { z -> viewModel.updateZoom(activeDoc.id, z) },
                            onAddComment = { txt, anchor -> viewModel.addComment(activeDoc.id, txt, anchor) },
                            onToggleCommentResolved = { c -> viewModel.toggleCommentResolved(activeDoc.id, c) },
                            onDeleteComment = { cid -> viewModel.deleteComment(activeDoc.id, cid) },
                            onToast = viewModel::showMessage
                        )
                        DocType.PDF -> PdfStudioScreen(
                            doc = activeDoc,
                            annotations = pdfAnnotations,
                            isSaving = isSaving,
                            ribbonCompact = prefs.ribbonCompact,
                            onAddAnnotation = { ann -> viewModel.addPdfAnnotation(activeDoc.id, ann) },
                            onDeleteAnnotation = { id -> viewModel.deletePdfAnnotation(activeDoc.id, id) },
                            onAddPage = { viewModel.addPdfPage(activeDoc) },
                            onZoomChange = { z -> viewModel.updateZoom(activeDoc.id, z) },
                            onToast = viewModel::showMessage
                        )
                    }
                }
            }
        }

        if (showSettings) {
            AlertDialog(
                onDismissRequest = { showSettings = false },
                title = { Text("Workspace Settings") },
                text = {
                    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                        Column {
                            Text(viewModel.currentUserName, style = MaterialTheme.typography.titleMedium)
                            Text(viewModel.currentUserEmail, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                        HorizontalDivider()
                        SettingSwitchRow("Dark Mode", prefs.darkMode) { viewModel.updatePreferences(darkMode = it) }
                        SettingSwitchRow("Auto-Save to Cloud", prefs.autoSave) { viewModel.updatePreferences(autoSave = it) }
                        SettingSwitchRow("Show Document Ruler", prefs.showRuler) { viewModel.updatePreferences(showRuler = it) }
                        SettingSwitchRow("Compact Ribbon Toolbar", prefs.ribbonCompact) { viewModel.updatePreferences(ribbonCompact = it) }
                        HorizontalDivider()
                        Text("CAM-Office Theme", style = MaterialTheme.typography.labelLarge)
                        HeritageThemeSelectorBar(
                            selected = heritageTheme,
                            onDarkBackground = false,
                            onSelect = onSelectHeritageTheme
                        )
                        Spacer(modifier = Modifier.height(4.dp))
                        OutlinedButton(
                            onClick = {
                                TabletFileAccess.clearRecents(context)
                                recentTabletFiles = emptyList()
                                showSettings = false
                                viewModel.showMessage("Cleared recent file history")
                            },
                            shape = RoundedCornerShape(10.dp),
                            modifier = Modifier.fillMaxWidth().testTag("settings_clear_history_button")
                        ) {
                            Icon(Icons.Rounded.History, contentDescription = null)
                            Spacer(modifier = Modifier.padding(4.dp))
                            Text("Clear Recent History")
                        }
                        OutlinedButton(
                            onClick = {
                                showSettings = false
                                signOutUser(credentialManager, scope)
                            },
                            shape = RoundedCornerShape(10.dp),
                            colors = ButtonDefaults.outlinedButtonColors(contentColor = PdfRed),
                            modifier = Modifier.fillMaxWidth().testTag("sign_out_button")
                        ) {
                            Icon(Icons.AutoMirrored.Rounded.Logout, contentDescription = null)
                            Spacer(modifier = Modifier.padding(4.dp))
                            Text("Sign out")
                        }
                    }
                },
                confirmButton = {
                    TextButton(onClick = { showSettings = false }) { Text("Done") }
                }
            )
        }
        activeTabletFile?.let { file ->
            TabletFileViewerDialog(
                file = file,
                onDismiss = { activeTabletFile = null },
                onImportToEditor = {
                    val uri = Uri.parse(file.uriString)
                    val canWrite = TabletFileLinkStore.takeReadWritePermission(context, uri)
                    openTabletFileDirectly(file, canWrite)
                },
                onToast = viewModel::showMessage
            )
        }
    }
}

@Composable
private fun CompactBottomNavIfNarrow(
    section: HomeSection,
    onSelect: (HomeSection) -> Unit
) {
    // Only render on compact portrait screens (< 680dp width)
    androidx.compose.foundation.layout.BoxWithConstraints(modifier = Modifier.fillMaxWidth()) {
        if (maxWidth < 680.dp) {
            NavigationBar {
                NavigationBarItem(
                    selected = section == HomeSection.HOME,
                    onClick = { onSelect(HomeSection.HOME) },
                    icon = { Icon(Icons.Rounded.Home, contentDescription = "Home") },
                    label = { Text("Home") }
                )
                NavigationBarItem(
                    selected = section == HomeSection.RECENT,
                    onClick = { onSelect(HomeSection.RECENT) },
                    icon = { Icon(Icons.Rounded.History, contentDescription = "Recent") },
                    label = { Text("Recent") }
                )
                NavigationBarItem(
                    selected = section == HomeSection.CLOUD,
                    onClick = { onSelect(HomeSection.CLOUD) },
                    icon = { Icon(Icons.Rounded.CloudDone, contentDescription = "Cloud") },
                    label = { Text("Cloud") }
                )
                NavigationBarItem(
                    selected = section == HomeSection.TEMPLATES,
                    onClick = { onSelect(HomeSection.TEMPLATES) },
                    icon = { Icon(Icons.Rounded.ViewQuilt, contentDescription = "Templates") },
                    label = { Text("Templates") }
                )
                NavigationBarItem(
                    selected = section == HomeSection.STARRED,
                    onClick = { onSelect(HomeSection.STARRED) },
                    icon = { Icon(Icons.Rounded.Star, contentDescription = "Starred") },
                    label = { Text("Starred") }
                )
            }
        }
    }
}

@Composable
private fun SettingSwitchRow(label: String, checked: Boolean, onChange: (Boolean) -> Unit) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(label, style = MaterialTheme.typography.bodyMedium)
        Switch(checked = checked, onCheckedChange = onChange)
    }
}
