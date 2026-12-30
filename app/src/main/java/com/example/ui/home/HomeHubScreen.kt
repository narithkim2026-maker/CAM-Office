package com.example.ui.home

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.CloudDone
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.DeleteSweep
import androidx.compose.material.icons.rounded.Description
import androidx.compose.material.icons.rounded.DriveFileMove
import androidx.compose.material.icons.rounded.DriveFileRenameOutline
import androidx.compose.material.icons.rounded.FileCopy
import androidx.compose.material.icons.rounded.FolderOpen
import androidx.compose.material.icons.rounded.GridOn
import androidx.compose.material.icons.rounded.GridView
import androidx.compose.material.icons.rounded.InsertDriveFile
import androidx.compose.material.icons.rounded.History
import androidx.compose.material.icons.rounded.Home
import androidx.compose.material.icons.rounded.MoreVert
import androidx.compose.material.icons.rounded.PictureAsPdf
import androidx.compose.material.icons.rounded.RestoreFromTrash
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material.icons.rounded.Slideshow
import androidx.compose.material.icons.rounded.Sort
import androidx.compose.material.icons.rounded.Star
import androidx.compose.material.icons.rounded.StarOutline
import androidx.compose.material.icons.rounded.ViewAgenda
import androidx.compose.material.icons.rounded.ViewQuilt
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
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
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalInspectionMode
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import com.example.R
import com.example.data.DocType
import com.example.data.HomeSection
import com.example.data.OfficeDocument
import com.example.data.OfficeTemplates
import com.example.data.TabletFileAccess
import com.example.data.TabletFileEntry
import com.example.data.TemplateSpec
import com.example.ui.SortOrder
import com.example.ui.UiState
import com.example.ui.components.DocTypeBadge
import com.example.ui.components.docTypeIcon
import com.example.ui.theme.AccentGold
import com.example.ui.theme.BrandNavy
import com.example.ui.theme.CamOfficeHeritageTheme
import com.example.ui.theme.HeritageThemeSelectorBar
import com.example.ui.theme.LocalOfficeChromeColors
import com.example.ui.theme.PdfRed
import com.example.ui.theme.SheetGreen
import com.example.ui.theme.SlidesOrange
import com.example.ui.theme.WriterBlue
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

private val defaultFolders = listOf("My Documents", "Work", "Finance", "Sales", "Legal", "Personal")

@Composable
fun HomeHubScreen(
    docsState: UiState<List<OfficeDocument>>,
    section: HomeSection,
    searchQuery: String,
    typeFilter: DocType?,
    folderFilter: String?,
    sortOrder: SortOrder,
    gridView: Boolean,
    userName: String,
    onSelectSection: (HomeSection) -> Unit,
    onSearchChange: (String) -> Unit,
    onTypeFilter: (DocType?) -> Unit,
    onFolderFilter: (String?) -> Unit,
    onSortChange: (SortOrder) -> Unit,
    onToggleGrid: () -> Unit,
    onOpenDoc: (String) -> Unit,
    onCreateNew: (DocType) -> Unit,
    onCreateTemplate: (TemplateSpec) -> Unit,
    onLoadStarter: () -> Unit,
    onToggleStar: (OfficeDocument) -> Unit,
    onRenameDoc: (String, String) -> Unit,
    onMoveDoc: (String, String) -> Unit,
    onDuplicateDoc: (OfficeDocument) -> Unit,
    onTrashDoc: (OfficeDocument, Boolean) -> Unit,
    onDeleteForever: (String) -> Unit,
    onOpenSettings: () -> Unit,
    recentTabletFiles: List<TabletFileEntry> = emptyList(),
    onOpenTabletFilePicker: () -> Unit = {},
    onSelectTabletFile: (TabletFileEntry) -> Unit = {},
    onClearRecentHistory: () -> Unit = {},
    onClearAllFiles: () -> Unit = {},
    onEmptyTrash: () -> Unit = {},
    heritageTheme: CamOfficeHeritageTheme = CamOfficeHeritageTheme.ANGKOR_WAT,
    onSelectHeritageTheme: (CamOfficeHeritageTheme) -> Unit = {}
) {
    val chrome = LocalOfficeChromeColors.current
    var renameTarget by remember { mutableStateOf<OfficeDocument?>(null) }
    var moveTarget by remember { mutableStateOf<OfficeDocument?>(null) }
    var showSortMenu by remember { mutableStateOf(false) }
    var showClearHistoryConfirm by remember { mutableStateOf(false) }
    var showClearFilesConfirm by remember { mutableStateOf(false) }
    var showEmptyTrashConfirm by remember { mutableStateOf(false) }

    BoxWithConstraints(modifier = Modifier.fillMaxSize().background(chrome.canvas)) {
        val isTablet = maxWidth >= 680.dp

        Row(modifier = Modifier.fillMaxSize()) {
            // Persistent Tablet Left Navigation Rail
            if (isTablet) {
                Surface(
                    color = chrome.rail,
                    border = BorderStroke(1.dp, chrome.border),
                    modifier = Modifier
                        .width(86.dp)
                        .fillMaxHeight()
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxHeight()
                            .padding(vertical = 12.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        RailNavItem(Icons.Rounded.Home, "Home", section == HomeSection.HOME) { onSelectSection(HomeSection.HOME) }
                        RailNavItem(Icons.Rounded.History, "Recent", section == HomeSection.RECENT) { onSelectSection(HomeSection.RECENT) }
                        RailNavItem(Icons.Rounded.CloudDone, "Cloud", section == HomeSection.CLOUD) { onSelectSection(HomeSection.CLOUD) }
                        RailNavItem(Icons.Rounded.ViewQuilt, "Templates", section == HomeSection.TEMPLATES) { onSelectSection(HomeSection.TEMPLATES) }
                        RailNavItem(Icons.Rounded.Star, "Starred", section == HomeSection.STARRED) { onSelectSection(HomeSection.STARRED) }
                        RailNavItem(Icons.Rounded.FolderOpen, "Files", false, onClick = onOpenTabletFilePicker)
                        RailNavItem(Icons.Rounded.DeleteOutline, "Trash", section == HomeSection.TRASH) { onSelectSection(HomeSection.TRASH) }

                        Spacer(modifier = Modifier.weight(1f))

                        IconButton(
                            onClick = onOpenSettings,
                            modifier = Modifier.testTag("settings_button")
                        ) {
                            Icon(Icons.Rounded.Settings, contentDescription = "Settings and account", tint = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                        Box(
                            modifier = Modifier
                                .minimumInteractiveComponentSize()
                                .size(34.dp)
                                .clip(CircleShape)
                                .background(WriterBlue)
                                .clickable(onClick = onOpenSettings)
                                .testTag("account_avatar_button"),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                text = userName.firstOrNull()?.uppercase() ?: "U",
                                style = MaterialTheme.typography.labelLarge,
                                color = Color.White
                            )
                        }
                    }
                }
            }

            // Main Hub Workspace Content
            Column(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxHeight()
                    .padding(horizontal = if (isTablet) 24.dp else 14.dp, vertical = 14.dp)
            ) {
                // Top Search & Controls Bar
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    OutlinedTextField(
                        value = searchQuery,
                        onValueChange = onSearchChange,
                        placeholder = {
                            Text(
                                "Search documents, spreadsheets, slides, or PDFs",
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        },
                        leadingIcon = { Icon(Icons.Rounded.Search, contentDescription = null) },
                        singleLine = true,
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier
                            .weight(1f)
                            .testTag("hub_search_input")
                    )

                    Box {
                        IconButton(onClick = { showSortMenu = true }, modifier = Modifier.testTag("sort_button")) {
                            Icon(Icons.Rounded.Sort, contentDescription = "Sort documents")
                        }
                        DropdownMenu(expanded = showSortMenu, onDismissRequest = { showSortMenu = false }) {
                            SortOrder.entries.forEach { order ->
                                DropdownMenuItem(
                                    text = { Text(order.label) },
                                    onClick = {
                                        showSortMenu = false
                                        onSortChange(order)
                                    }
                                )
                            }
                        }
                    }

                    IconButton(onClick = onToggleGrid, modifier = Modifier.testTag("toggle_view_button")) {
                        Icon(
                            imageVector = if (gridView) Icons.Rounded.ViewAgenda else Icons.Rounded.GridView,
                            contentDescription = if (gridView) "Switch to list view" else "Switch to grid view"
                        )
                    }

                    if (!isTablet) {
                        IconButton(onClick = onOpenSettings) {
                            Icon(Icons.Rounded.Settings, contentDescription = "Settings")
                        }
                    }
                }

                Spacer(modifier = Modifier.height(14.dp))

                // If Templates view is selected, display full Template Gallery
                if (section == HomeSection.TEMPLATES) {
                    TemplateGallerySection(
                        typeFilter = typeFilter,
                        onTypeFilter = onTypeFilter,
                        onCreateTemplate = onCreateTemplate,
                        isTablet = isTablet
                    )
                } else {
                    // Hero Banner & Quick-Create Strip on Home
                    if (section == HomeSection.HOME) {
                        HomeHeroBanner(
                            userName = userName,
                            heritageTheme = heritageTheme,
                            onSelectHeritageTheme = onSelectHeritageTheme,
                            onCreateNew = onCreateNew,
                            onOpenTemplates = { onSelectSection(HomeSection.TEMPLATES) },
                            onOpenTabletFilePicker = onOpenTabletFilePicker
                        )
                        Spacer(modifier = Modifier.height(12.dp))
                        if (recentTabletFiles.isNotEmpty()) {
                            RecentTabletFilesStrip(
                                files = recentTabletFiles,
                                onOpenPicker = onOpenTabletFilePicker,
                                onSelectFile = onSelectTabletFile,
                                onClearHistory = { showClearHistoryConfirm = true }
                            )
                            Spacer(modifier = Modifier.height(10.dp))
                        }
                    } else {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = section.label,
                                style = MaterialTheme.typography.headlineMedium,
                                color = MaterialTheme.colorScheme.onBackground
                            )
                            Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                if (section == HomeSection.RECENT && recentTabletFiles.isNotEmpty()) {
                                    TextButton(
                                        onClick = { showClearHistoryConfirm = true },
                                        colors = ButtonDefaults.textButtonColors(contentColor = PdfRed),
                                        modifier = Modifier.testTag("clear_history_button")
                                    ) {
                                        Icon(Icons.Rounded.DeleteSweep, contentDescription = null, modifier = Modifier.size(18.dp))
                                        Spacer(modifier = Modifier.width(4.dp))
                                        Text("Clear History")
                                    }
                                }
                                if (section == HomeSection.RECENT || section == HomeSection.CLOUD) {
                                    val hasDocs = (docsState as? UiState.Success)?.data?.any { !it.trashed } == true
                                    if (hasDocs) {
                                        TextButton(
                                            onClick = { showClearFilesConfirm = true },
                                            colors = ButtonDefaults.textButtonColors(contentColor = PdfRed),
                                            modifier = Modifier.testTag("clear_files_button")
                                        ) {
                                            Icon(Icons.Rounded.DeleteSweep, contentDescription = null, modifier = Modifier.size(18.dp))
                                            Spacer(modifier = Modifier.width(4.dp))
                                            Text("Clear Files")
                                        }
                                    }
                                }
                                if (section == HomeSection.TRASH) {
                                    val hasTrash = (docsState as? UiState.Success)?.data?.any { it.trashed } == true
                                    if (hasTrash) {
                                        TextButton(
                                            onClick = { showEmptyTrashConfirm = true },
                                            colors = ButtonDefaults.textButtonColors(contentColor = PdfRed),
                                            modifier = Modifier.testTag("empty_trash_button")
                                        ) {
                                            Icon(Icons.Rounded.DeleteSweep, contentDescription = null, modifier = Modifier.size(18.dp))
                                            Spacer(modifier = Modifier.width(4.dp))
                                            Text("Empty Trash")
                                        }
                                    }
                                }
                            }
                        }
                        Spacer(modifier = Modifier.height(8.dp))
                        if (section == HomeSection.RECENT && recentTabletFiles.isNotEmpty()) {
                            RecentTabletFilesStrip(
                                files = recentTabletFiles,
                                onOpenPicker = onOpenTabletFilePicker,
                                onSelectFile = onSelectTabletFile,
                                onClearHistory = { showClearHistoryConfirm = true }
                            )
                            Spacer(modifier = Modifier.height(8.dp))
                        }
                    }

                    // Module & Folder Filter Row
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        FilterChip(
                            selected = typeFilter == null,
                            onClick = { onTypeFilter(null) },
                            label = { Text("All") }
                        )
                        DocType.entries.forEach { t ->
                            FilterChip(
                                selected = typeFilter == t,
                                onClick = { onTypeFilter(if (typeFilter == t) null else t) },
                                label = { Text(t.displayName) },
                                leadingIcon = {
                                    Icon(
                                        imageVector = docTypeIcon(t),
                                        contentDescription = null,
                                        tint = t.accent,
                                        modifier = Modifier.size(16.dp)
                                    )
                                }
                            )
                        }
                        if (section == HomeSection.CLOUD) {
                            Spacer(modifier = Modifier.width(6.dp))
                            defaultFolders.forEach { folder ->
                                FilterChip(
                                    selected = folderFilter == folder,
                                    onClick = { onFolderFilter(if (folderFilter == folder) null else folder) },
                                    label = { Text(folder) },
                                    leadingIcon = { Icon(Icons.Rounded.FolderOpen, contentDescription = null, modifier = Modifier.size(15.dp)) }
                                )
                            }
                        }
                    }

                    Spacer(modifier = Modifier.height(10.dp))

                    // Documents List / Grid
                    when (docsState) {
                        is UiState.Loading -> {
                            Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                                CircularProgressIndicator()
                            }
                        }
                        is UiState.Error -> {
                            Surface(
                                color = MaterialTheme.colorScheme.errorContainer,
                                shape = RoundedCornerShape(12.dp),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Text(
                                    text = docsState.message,
                                    color = MaterialTheme.colorScheme.onErrorContainer,
                                    modifier = Modifier.padding(16.dp)
                                )
                            }
                        }
                        is UiState.Success -> {
                            val filtered = docsState.data
                                .filter { doc ->
                                    when (section) {
                                        HomeSection.TRASH -> doc.trashed
                                        HomeSection.STARRED -> !doc.trashed && doc.starred
                                        else -> !doc.trashed
                                    }
                                }
                                .filter { doc -> typeFilter == null || doc.type == typeFilter }
                                .filter { doc ->
                                    if (section == HomeSection.CLOUD && folderFilter != null) doc.folder == folderFilter else true
                                }
                                .filter { doc ->
                                    searchQuery.isBlank() ||
                                        doc.title.contains(searchQuery, ignoreCase = true) ||
                                        doc.previewText.contains(searchQuery, ignoreCase = true) ||
                                        doc.folder.contains(searchQuery, ignoreCase = true)
                                }
                                .let { list ->
                                    when (sortOrder) {
                                        SortOrder.MODIFIED -> list
                                        SortOrder.TITLE -> list.sortedBy { it.title.lowercase() }
                                        SortOrder.TYPE -> list.sortedBy { it.docType }
                                    }
                                }

                            if (filtered.isEmpty()) {
                                EmptyHubState(
                                    isTrash = section == HomeSection.TRASH,
                                    onLoadStarter = onLoadStarter,
                                    onCreateNew = { onCreateNew(DocType.WRITER) }
                                )
                            } else if (gridView) {
                                LazyVerticalGrid(
                                    columns = GridCells.Adaptive(minSize = 230.dp),
                                    contentPadding = PaddingValues(bottom = 24.dp),
                                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                                    verticalArrangement = Arrangement.spacedBy(12.dp),
                                    modifier = Modifier.fillMaxSize()
                                ) {
                                    items(filtered, key = { it.id }) { doc ->
                                        DocumentGridCard(
                                            doc = doc,
                                            isTrash = section == HomeSection.TRASH,
                                            onOpen = { onOpenDoc(doc.id) },
                                            onToggleStar = { onToggleStar(doc) },
                                            onRename = { renameTarget = doc },
                                            onMove = { moveTarget = doc },
                                            onDuplicate = { onDuplicateDoc(doc) },
                                            onTrash = { onTrashDoc(doc, true) },
                                            onRestore = { onTrashDoc(doc, false) },
                                            onDeleteForever = { onDeleteForever(doc.id) }
                                        )
                                    }
                                }
                            } else {
                                LazyColumn(
                                    contentPadding = PaddingValues(bottom = 24.dp),
                                    verticalArrangement = Arrangement.spacedBy(8.dp),
                                    modifier = Modifier.fillMaxSize()
                                ) {
                                    items(filtered, key = { it.id }) { doc ->
                                        DocumentListRow(
                                            doc = doc,
                                            isTrash = section == HomeSection.TRASH,
                                            onOpen = { onOpenDoc(doc.id) },
                                            onToggleStar = { onToggleStar(doc) },
                                            onRename = { renameTarget = doc },
                                            onMove = { moveTarget = doc },
                                            onDuplicate = { onDuplicateDoc(doc) },
                                            onTrash = { onTrashDoc(doc, true) },
                                            onRestore = { onTrashDoc(doc, false) },
                                            onDeleteForever = { onDeleteForever(doc.id) }
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    // Rename Dialog
    renameTarget?.let { target ->
        var text by remember(target.id) { mutableStateOf(target.title) }
        AlertDialog(
            onDismissRequest = { renameTarget = null },
            title = { Text("Rename Document") },
            text = {
                OutlinedTextField(
                    value = text,
                    onValueChange = { text = it },
                    singleLine = true,
                    label = { Text("Title") },
                    modifier = Modifier.fillMaxWidth()
                )
            },
            confirmButton = {
                Button(onClick = {
                    if (text.isNotBlank()) onRenameDoc(target.id, text)
                    renameTarget = null
                }) { Text("Save") }
            },
            dismissButton = { TextButton(onClick = { renameTarget = null }) { Text("Cancel") } }
        )
    }

    if (showClearHistoryConfirm) {
        AlertDialog(
            onDismissRequest = { showClearHistoryConfirm = false },
            title = { Text("Clear Recent History?") },
            text = { Text("This removes recent tablet file shortcuts from CAM-Office. Your original files on the tablet are NOT deleted.") },
            confirmButton = {
                Button(
                    onClick = {
                        showClearHistoryConfirm = false
                        onClearRecentHistory()
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = PdfRed)
                ) { Text("Clear History") }
            },
            dismissButton = { TextButton(onClick = { showClearHistoryConfirm = false }) { Text("Cancel") } }
        )
    }

    if (showClearFilesConfirm) {
        AlertDialog(
            onDismissRequest = { showClearFilesConfirm = false },
            title = { Text("Clear All Files?") },
            text = { Text("This permanently deletes all saved documents in CAM-Office and clears recent file history. Original files saved to your tablet folders are kept safe.") },
            confirmButton = {
                Button(
                    onClick = {
                        showClearFilesConfirm = false
                        onClearAllFiles()
                        onClearRecentHistory()
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = PdfRed)
                ) { Text("Clear All") }
            },
            dismissButton = { TextButton(onClick = { showClearFilesConfirm = false }) { Text("Cancel") } }
        )
    }

    if (showEmptyTrashConfirm) {
        AlertDialog(
            onDismissRequest = { showEmptyTrashConfirm = false },
            title = { Text("Empty Trash?") },
            text = { Text("All documents in Trash will be permanently deleted.") },
            confirmButton = {
                Button(
                    onClick = {
                        showEmptyTrashConfirm = false
                        onEmptyTrash()
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = PdfRed)
                ) { Text("Empty Trash") }
            },
            dismissButton = { TextButton(onClick = { showEmptyTrashConfirm = false }) { Text("Cancel") } }
        )
    }

    // Move Folder Dialog
    moveTarget?.let { target ->
        AlertDialog(
            onDismissRequest = { moveTarget = null },
            title = { Text("Move to Folder") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    defaultFolders.forEach { folder ->
                        Surface(
                            shape = RoundedCornerShape(8.dp),
                            color = if (target.folder == folder) WriterBlue.copy(alpha = 0.12f) else Color.Transparent,
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable {
                                    onMoveDoc(target.id, folder)
                                    moveTarget = null
                                }
                        ) {
                            Row(
                                modifier = Modifier.padding(12.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                Icon(Icons.Rounded.FolderOpen, contentDescription = null, tint = WriterBlue)
                                Text(folder, style = MaterialTheme.typography.bodyLarge)
                            }
                        }
                    }
                }
            },
            confirmButton = {},
            dismissButton = { TextButton(onClick = { moveTarget = null }) { Text("Close") } }
        )
    }
}

@Composable
private fun RailNavItem(
    icon: ImageVector,
    label: String,
    selected: Boolean,
    onClick: () -> Unit
) {
    val activeColor = MaterialTheme.colorScheme.primary
    Column(
        modifier = Modifier
            .minimumInteractiveComponentSize()
            .width(72.dp)
            .clip(RoundedCornerShape(12.dp))
            .background(if (selected) activeColor.copy(alpha = 0.12f) else Color.Transparent)
            .clickable(onClick = onClick)
            .padding(vertical = 8.dp)
            .testTag("rail_${label.lowercase()}"),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(3.dp)
    ) {
        Icon(
            imageVector = icon,
            contentDescription = label,
            tint = if (selected) activeColor else MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.size(22.dp)
        )
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall.copy(
                fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium
            ),
            color = if (selected) activeColor else MaterialTheme.colorScheme.onSurfaceVariant,
            maxLines = 1
        )
    }
}

@Composable
private fun HomeHeroBanner(
    userName: String,
    heritageTheme: CamOfficeHeritageTheme,
    onSelectHeritageTheme: (CamOfficeHeritageTheme) -> Unit,
    onCreateNew: (DocType) -> Unit,
    onOpenTemplates: () -> Unit,
    onOpenTabletFilePicker: () -> Unit
) {
    val previewBanner = if (LocalInspectionMode.current) painterResource(heritageTheme.bannerDrawable) else null
    val angkorGold = heritageTheme.accentColor
    val templeIndigo = heritageTheme.backdropColor

    Surface(
        shape = RoundedCornerShape(18.dp),
        color = templeIndigo,
        border = BorderStroke(1.dp, angkorGold.copy(alpha = 0.65f)),
        modifier = Modifier.fillMaxWidth()
    ) {
        Box(modifier = Modifier.fillMaxWidth()) {
            AsyncImage(
                model = heritageTheme.bannerDrawable,
                contentDescription = "${heritageTheme.displayName} workspace banner",
                placeholder = previewBanner,
                error = previewBanner,
                contentScale = ContentScale.Crop,
                modifier = Modifier.matchParentSize()
            )
            Box(
                modifier = Modifier
                    .matchParentSize()
                    .background(
                        Brush.horizontalGradient(
                            listOf(
                                templeIndigo.copy(alpha = 0.94f),
                                templeIndigo.copy(alpha = 0.68f),
                                angkorGold.copy(alpha = 0.16f)
                            )
                        )
                    )
            )
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(20.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "CAM-OFFICE • ${heritageTheme.badgeTitle}",
                            style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                            color = angkorGold
                        )
                        Spacer(modifier = Modifier.height(2.dp))
                        Text(
                            text = "Welcome back, ${userName.substringBefore(" ").ifBlank { "Creator" }}",
                            style = MaterialTheme.typography.headlineMedium,
                            color = Color.White
                        )
                        Text(
                            text = "Blank A4 writing & full support for all 17 Office file formats.",
                            style = MaterialTheme.typography.bodySmall,
                            color = Color.White.copy(alpha = 0.85f)
                        )
                    }
                    OutlinedButton(
                        onClick = onOpenTemplates,
                        border = BorderStroke(1.dp, angkorGold.copy(alpha = 0.7f)),
                        colors = ButtonDefaults.outlinedButtonColors(contentColor = Color.White),
                        shape = RoundedCornerShape(10.dp),
                        modifier = Modifier.testTag("browse_templates_button")
                    ) {
                        Icon(Icons.Rounded.ViewQuilt, contentDescription = null, modifier = Modifier.size(16.dp), tint = angkorGold)
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("Templates")
                    }
                }

                // Live Heritage Theme Switcher (Angkor Wat | Bayon | Reamke)
                HeritageThemeSelectorBar(
                    selected = heritageTheme,
                    onDarkBackground = true,
                    onSelect = onSelectHeritageTheme
                )

                // Quick Create Module Strip + Tablet All-File Picker
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    QuickCreatePill("New Writer", "Blank A4", Icons.Rounded.Description, WriterBlue) { onCreateNew(DocType.WRITER) }
                    QuickCreatePill("New Sheet", ".xlsx", Icons.Rounded.GridOn, SheetGreen) { onCreateNew(DocType.SPREADSHEET) }
                    QuickCreatePill("New Slides", ".pptx", Icons.Rounded.Slideshow, SlidesOrange) { onCreateNew(DocType.PRESENTATION) }
                    QuickCreatePill("New PDF", ".pdf", Icons.Rounded.PictureAsPdf, PdfRed) { onCreateNew(DocType.PDF) }
                    QuickCreatePill("Open File", "All Office", Icons.Rounded.FolderOpen, heritageTheme.accentDeepColor, onOpenTabletFilePicker)
                }
            }
        }
    }
}

@Composable
private fun RecentTabletFilesStrip(
    files: List<TabletFileEntry>,
    onOpenPicker: () -> Unit,
    onSelectFile: (TabletFileEntry) -> Unit,
    onClearHistory: () -> Unit = {}
) {
    val chrome = LocalOfficeChromeColors.current
    val angkorGold = Color(0xFFB8862D)
    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text("Tablet Files", style = MaterialTheme.typography.titleSmall, color = MaterialTheme.colorScheme.onBackground)
            Row(verticalAlignment = Alignment.CenterVertically) {
                TextButton(onClick = onClearHistory, modifier = Modifier.testTag("clear_recent_tablet_history")) {
                    Icon(Icons.Rounded.DeleteSweep, contentDescription = null, tint = PdfRed, modifier = Modifier.size(16.dp))
                    Spacer(modifier = Modifier.width(4.dp))
                    Text("Clear History", color = PdfRed)
                }
                TextButton(onClick = onOpenPicker, modifier = Modifier.testTag("browse_all_tablet_files")) {
                    Icon(Icons.Rounded.FolderOpen, contentDescription = null, tint = angkorGold, modifier = Modifier.size(16.dp))
                    Spacer(modifier = Modifier.width(4.dp))
                    Text("Browse All", color = angkorGold)
                }
            }
        }
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            files.take(10).forEach { file ->
                val tint = when {
                    file.isPdf -> PdfRed
                    file.isCsv -> SheetGreen
                    file.isDocx || file.isPlainText -> WriterBlue
                    else -> angkorGold
                }
                Surface(
                    shape = RoundedCornerShape(10.dp),
                    color = MaterialTheme.colorScheme.surface,
                    border = BorderStroke(1.dp, chrome.border),
                    modifier = Modifier
                        .minimumInteractiveComponentSize()
                        .clickable { onSelectFile(file) }
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Icon(
                            if (file.isPdf) Icons.Rounded.PictureAsPdf else Icons.Rounded.InsertDriveFile,
                            contentDescription = null,
                            tint = tint,
                            modifier = Modifier.size(18.dp)
                        )
                        Column {
                            Text(
                                text = file.name,
                                style = MaterialTheme.typography.labelMedium,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                                modifier = Modifier.width(140.dp)
                            )
                            Text(
                                text = "${file.extension.uppercase().ifBlank { "FILE" }} • ${TabletFileAccess.formatFileSize(file.sizeBytes)}",
                                style = MaterialTheme.typography.labelSmall,
                                color = chrome.textMuted
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun QuickCreatePill(
    label: String,
    ext: String,
    icon: ImageVector,
    accent: Color,
    onClick: () -> Unit
) {
    Surface(
        shape = RoundedCornerShape(12.dp),
        color = Color.White.copy(alpha = 0.96f),
        modifier = Modifier
            .minimumInteractiveComponentSize()
            .clickable(onClick = onClick)
            .testTag("quick_create_${label.lowercase().replace(" ", "_")}")
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Box(
                modifier = Modifier
                    .size(32.dp)
                    .clip(RoundedCornerShape(8.dp))
                    .background(accent.copy(alpha = 0.14f)),
                contentAlignment = Alignment.Center
            ) {
                Icon(icon, contentDescription = null, tint = accent, modifier = Modifier.size(18.dp))
            }
            Column {
                Text(label, style = MaterialTheme.typography.labelLarge, color = BrandNavy)
                Text(ext, style = MaterialTheme.typography.labelSmall, color = Color(0xFF64748B))
            }
        }
    }
}

@Composable
private fun DocumentGridCard(
    doc: OfficeDocument,
    isTrash: Boolean,
    onOpen: () -> Unit,
    onToggleStar: () -> Unit,
    onRename: () -> Unit,
    onMove: () -> Unit,
    onDuplicate: () -> Unit,
    onTrash: () -> Unit,
    onRestore: () -> Unit,
    onDeleteForever: () -> Unit
) {
    val chrome = LocalOfficeChromeColors.current
    var menuExpanded by remember { mutableStateOf(false) }

    Surface(
        shape = RoundedCornerShape(14.dp),
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(1.dp, chrome.border),
        modifier = Modifier
            .fillMaxWidth()
            .clickable(enabled = !isTrash, onClick = onOpen)
            .testTag("doc_card_${doc.id}")
    ) {
        Column {
            // Subtle module color strip at top
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(4.dp)
                    .background(doc.type.accent)
            )
            Column(modifier = Modifier.padding(14.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    DocTypeBadge(doc.type, sizeDp = 36)
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        if (!isTrash) {
                            IconButton(onClick = onToggleStar) {
                                Icon(
                                    imageVector = if (doc.starred) Icons.Rounded.Star else Icons.Rounded.StarOutline,
                                    contentDescription = if (doc.starred) "Unstar" else "Star",
                                    tint = if (doc.starred) AccentGold else chrome.textMuted,
                                    modifier = Modifier.size(18.dp)
                                )
                            }
                        }
                        Box {
                            IconButton(onClick = { menuExpanded = true }) {
                                Icon(Icons.Rounded.MoreVert, contentDescription = "More actions", modifier = Modifier.size(18.dp))
                            }
                            DocumentActionsMenu(
                                expanded = menuExpanded,
                                isTrash = isTrash,
                                onDismiss = { menuExpanded = false },
                                onOpen = onOpen,
                                onRename = onRename,
                                onMove = onMove,
                                onDuplicate = onDuplicate,
                                onTrash = onTrash,
                                onRestore = onRestore,
                                onDeleteForever = onDeleteForever
                            )
                        }
                    }
                }
                Spacer(modifier = Modifier.height(10.dp))
                Text(
                    text = doc.title,
                    style = MaterialTheme.typography.titleMedium,
                    color = MaterialTheme.colorScheme.onSurface,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Spacer(modifier = Modifier.height(4.dp))
                Text(
                    text = doc.previewText.ifBlank { "${doc.type.displayName} • ${doc.folder}" },
                    style = MaterialTheme.typography.bodySmall,
                    color = chrome.textMuted,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.height(32.dp)
                )
                Spacer(modifier = Modifier.height(10.dp))
                HorizontalDivider(color = chrome.border)
                Spacer(modifier = Modifier.height(8.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = doc.folder,
                        style = MaterialTheme.typography.labelSmall,
                        color = doc.type.accent
                    )
                    Text(
                        text = formatDocDate(doc.updatedAt?.toDate() ?: doc.createdAt?.toDate()),
                        style = MaterialTheme.typography.labelSmall,
                        color = chrome.textMuted
                    )
                }
            }
        }
    }
}

@Composable
private fun DocumentListRow(
    doc: OfficeDocument,
    isTrash: Boolean,
    onOpen: () -> Unit,
    onToggleStar: () -> Unit,
    onRename: () -> Unit,
    onMove: () -> Unit,
    onDuplicate: () -> Unit,
    onTrash: () -> Unit,
    onRestore: () -> Unit,
    onDeleteForever: () -> Unit
) {
    val chrome = LocalOfficeChromeColors.current
    var menuExpanded by remember { mutableStateOf(false) }

    Surface(
        shape = RoundedCornerShape(12.dp),
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(1.dp, chrome.border),
        modifier = Modifier
            .fillMaxWidth()
            .clickable(enabled = !isTrash, onClick = onOpen)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 12.dp, vertical = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            DocTypeBadge(doc.type, sizeDp = 36)
            Column(modifier = Modifier.weight(1f)) {
                Text(doc.title, style = MaterialTheme.typography.titleSmall, maxLines = 1, overflow = TextOverflow.Ellipsis)
                Text(
                    "${doc.type.shortLabel}  •  ${doc.folder}  •  ${formatDocDate(doc.updatedAt?.toDate())}",
                    style = MaterialTheme.typography.bodySmall,
                    color = chrome.textMuted,
                    maxLines = 1
                )
            }
            if (!isTrash) {
                IconButton(onClick = onToggleStar) {
                    Icon(
                        imageVector = if (doc.starred) Icons.Rounded.Star else Icons.Rounded.StarOutline,
                        contentDescription = "Star",
                        tint = if (doc.starred) AccentGold else chrome.textMuted,
                        modifier = Modifier.size(18.dp)
                    )
                }
            }
            Box {
                IconButton(onClick = { menuExpanded = true }) {
                    Icon(Icons.Rounded.MoreVert, contentDescription = "More actions", modifier = Modifier.size(18.dp))
                }
                DocumentActionsMenu(
                    expanded = menuExpanded,
                    isTrash = isTrash,
                    onDismiss = { menuExpanded = false },
                    onOpen = onOpen,
                    onRename = onRename,
                    onMove = onMove,
                    onDuplicate = onDuplicate,
                    onTrash = onTrash,
                    onRestore = onRestore,
                    onDeleteForever = onDeleteForever
                )
            }
        }
    }
}

@Composable
private fun DocumentActionsMenu(
    expanded: Boolean,
    isTrash: Boolean,
    onDismiss: () -> Unit,
    onOpen: () -> Unit,
    onRename: () -> Unit,
    onMove: () -> Unit,
    onDuplicate: () -> Unit,
    onTrash: () -> Unit,
    onRestore: () -> Unit,
    onDeleteForever: () -> Unit
) {
    DropdownMenu(expanded = expanded, onDismissRequest = onDismiss) {
        if (!isTrash) {
            DropdownMenuItem(text = { Text("Open in Tab") }, onClick = { onDismiss(); onOpen() })
            DropdownMenuItem(
                text = { Text("Rename") },
                leadingIcon = { Icon(Icons.Rounded.DriveFileRenameOutline, null) },
                onClick = { onDismiss(); onRename() }
            )
            DropdownMenuItem(
                text = { Text("Move to Folder") },
                leadingIcon = { Icon(Icons.Rounded.DriveFileMove, null) },
                onClick = { onDismiss(); onMove() }
            )
            DropdownMenuItem(
                text = { Text("Duplicate") },
                leadingIcon = { Icon(Icons.Rounded.FileCopy, null) },
                onClick = { onDismiss(); onDuplicate() }
            )
            DropdownMenuItem(
                text = { Text("Move to Trash", color = PdfRed) },
                leadingIcon = { Icon(Icons.Rounded.DeleteOutline, null, tint = PdfRed) },
                onClick = { onDismiss(); onTrash() }
            )
        } else {
            DropdownMenuItem(
                text = { Text("Restore") },
                leadingIcon = { Icon(Icons.Rounded.RestoreFromTrash, null, tint = SheetGreen) },
                onClick = { onDismiss(); onRestore() }
            )
            DropdownMenuItem(
                text = { Text("Delete Permanently", color = PdfRed) },
                leadingIcon = { Icon(Icons.Rounded.DeleteOutline, null, tint = PdfRed) },
                onClick = { onDismiss(); onDeleteForever() }
            )
        }
    }
}

@Composable
private fun TemplateGallerySection(
    typeFilter: DocType?,
    onTypeFilter: (DocType?) -> Unit,
    onCreateTemplate: (TemplateSpec) -> Unit,
    isTablet: Boolean
) {
    val chrome = LocalOfficeChromeColors.current
    Column(modifier = Modifier.fillMaxSize()) {
        Text("Template Gallery", style = MaterialTheme.typography.headlineMedium)
        Text(
            "Start faster with professionally structured Writer, Spreadsheet, Presentation, and PDF templates.",
            style = MaterialTheme.typography.bodySmall,
            color = chrome.textMuted
        )
        Spacer(modifier = Modifier.height(10.dp))
        Row(
            modifier = Modifier.horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            FilterChip(selected = typeFilter == null, onClick = { onTypeFilter(null) }, label = { Text("All") })
            DocType.entries.forEach { t ->
                FilterChip(
                    selected = typeFilter == t,
                    onClick = { onTypeFilter(if (typeFilter == t) null else t) },
                    label = { Text(t.displayName) }
                )
            }
        }
        Spacer(modifier = Modifier.height(12.dp))
        val items = OfficeTemplates.all.filter { typeFilter == null || it.docType == typeFilter }
        LazyVerticalGrid(
            columns = GridCells.Adaptive(minSize = if (isTablet) 250.dp else 210.dp),
            horizontalArrangement = Arrangement.spacedBy(12.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
            contentPadding = PaddingValues(bottom = 24.dp),
            modifier = Modifier.fillMaxSize()
        ) {
            items(items, key = { it.id }) { tpl ->
                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = MaterialTheme.colorScheme.surface,
                    border = BorderStroke(1.dp, chrome.border),
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable { onCreateTemplate(tpl) }
                        .testTag("template_${tpl.id}")
                ) {
                    Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            DocTypeBadge(tpl.docType, sizeDp = 38)
                            Surface(
                                shape = RoundedCornerShape(6.dp),
                                color = tpl.docType.accent.copy(alpha = 0.12f)
                            ) {
                                Text(
                                    tpl.badge,
                                    style = MaterialTheme.typography.labelSmall,
                                    color = tpl.docType.accent,
                                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                                )
                            }
                        }
                        Text(tpl.title, style = MaterialTheme.typography.titleMedium)
                        Text(
                            tpl.subtitle,
                            style = MaterialTheme.typography.bodySmall,
                            color = chrome.textMuted,
                            maxLines = 2
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun EmptyHubState(
    isTrash: Boolean,
    onLoadStarter: () -> Unit,
    onCreateNew: () -> Unit
) {
    val chrome = LocalOfficeChromeColors.current
    Surface(
        shape = RoundedCornerShape(16.dp),
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(1.dp, chrome.border),
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 12.dp)
    ) {
        Column(
            modifier = Modifier.padding(32.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Icon(
                imageVector = if (isTrash) Icons.Rounded.DeleteOutline else Icons.Rounded.AutoAwesome,
                contentDescription = null,
                tint = if (isTrash) chrome.textMuted else WriterBlue,
                modifier = Modifier.size(44.dp)
            )
            Text(
                text = if (isTrash) "Trash is empty" else "Your cloud workspace is ready",
                style = MaterialTheme.typography.titleLarge
            )
            Text(
                text = if (isTrash) "Documents you move to Trash stay here until restored or deleted."
                else "Create a blank document or generate a 4-file starter workspace with Writer, Budget Sheet, Keynote Deck, and Contract PDF.",
                style = MaterialTheme.typography.bodyMedium,
                color = chrome.textMuted
            )
            if (!isTrash) {
                Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                    Button(
                        onClick = onLoadStarter,
                        modifier = Modifier.testTag("create_starter_workspace_button")
                    ) {
                        Text("Create Starter Workspace")
                    }
                    OutlinedButton(onClick = onCreateNew) {
                        Text("Blank Document")
                    }
                }
            }
        }
    }
}

private fun formatDocDate(date: Date?): String {
    if (date == null) return "Just now"
    return SimpleDateFormat("MMM d, HH:mm", Locale.US).format(date)
}
