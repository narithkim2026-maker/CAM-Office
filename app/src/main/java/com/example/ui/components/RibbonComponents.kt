package com.example.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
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
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.CloudDone
import androidx.compose.material.icons.rounded.CloudSync
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.Description
import androidx.compose.material.icons.rounded.GridOn
import androidx.compose.material.icons.rounded.Home
import androidx.compose.material.icons.rounded.PictureAsPdf
import androidx.compose.material.icons.rounded.RadioButtonUnchecked
import androidx.compose.material.icons.rounded.Remove
import androidx.compose.material.icons.rounded.Send
import androidx.compose.material.icons.rounded.Slideshow
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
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
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.DocComment
import com.example.data.DocType
import com.example.data.OfficeDocument
import com.example.ui.theme.JetBrainsMonoFontFamily
import com.example.ui.theme.LocalOfficeChromeColors
import com.example.ui.theme.SheetGreen

fun docTypeIcon(type: DocType): ImageVector = when (type) {
    DocType.WRITER -> Icons.Rounded.Description
    DocType.SPREADSHEET -> Icons.Rounded.GridOn
    DocType.PRESENTATION -> Icons.Rounded.Slideshow
    DocType.PDF -> Icons.Rounded.PictureAsPdf
}

@Composable
fun DocTypeBadge(
    type: DocType,
    sizeDp: Int = 34,
    modifier: Modifier = Modifier
) {
    Box(
        modifier = modifier
            .size(sizeDp.dp)
            .clip(RoundedCornerShape(8.dp))
            .background(type.accent.copy(alpha = 0.14f)),
        contentAlignment = Alignment.Center
    ) {
        Icon(
            imageVector = docTypeIcon(type),
            contentDescription = type.displayName,
            tint = type.accent,
            modifier = Modifier.size((sizeDp * 0.56f).dp)
        )
    }
}

/**
 * Browser-style Multi-Document Tab Strip inspired by Huawei MatePad PC-Engine WPS Office.
 */
@Composable
fun OfficeTopTabStrip(
    openTabs: List<OfficeDocument>,
    activeDocId: String?,
    onHomeClick: () -> Unit,
    onSelectTab: (String) -> Unit,
    onCloseTab: (String) -> Unit,
    onCreateNew: (DocType) -> Unit
) {
    val chrome = LocalOfficeChromeColors.current
    var showNewMenu by remember { mutableStateOf(false) }

    Surface(
        color = chrome.tabBar,
        modifier = Modifier
            .fillMaxWidth()
            .height(50.dp)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 8.dp),
            verticalAlignment = Alignment.Bottom
        ) {
            // Pinned Home Tab
            val homeActive = activeDocId == null
            Surface(
                shape = RoundedCornerShape(topStart = 10.dp, topEnd = 10.dp),
                color = if (homeActive) MaterialTheme.colorScheme.surface else Color.Transparent,
                border = if (homeActive) BorderStroke(1.dp, chrome.border) else null,
                modifier = Modifier
                    .height(44.dp)
                    .clickable(onClick = onHomeClick)
                    .testTag("tab_home")
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 14.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Home,
                        contentDescription = "Home tab",
                        tint = if (homeActive) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.size(18.dp)
                    )
                    Text(
                        text = "CAM-Office",
                        style = MaterialTheme.typography.labelLarge,
                        color = if (homeActive) MaterialTheme.colorScheme.onSurface else MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1
                    )
                }
            }

            Spacer(modifier = Modifier.width(6.dp))

            // Open Document Tabs
            Row(
                modifier = Modifier
                    .weight(1f)
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(4.dp),
                verticalAlignment = Alignment.Bottom
            ) {
                openTabs.forEach { doc ->
                    val isActive = doc.id == activeDocId
                    Surface(
                        shape = RoundedCornerShape(topStart = 10.dp, topEnd = 10.dp),
                        color = if (isActive) MaterialTheme.colorScheme.surface else MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.55f),
                        border = if (isActive) BorderStroke(1.dp, doc.type.accent.copy(alpha = 0.55f)) else null,
                        modifier = Modifier
                            .height(44.dp)
                            .widthIn(min = 128.dp, max = 210.dp)
                            .clickable { onSelectTab(doc.id) }
                            .testTag("tab_doc_${doc.id}")
                    ) {
                        Row(
                            modifier = Modifier.padding(start = 10.dp, end = 2.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(3.dp, 18.dp)
                                    .clip(RoundedCornerShape(2.dp))
                                    .background(if (isActive) doc.type.accent else Color.Transparent)
                            )
                            Icon(
                                imageVector = docTypeIcon(doc.type),
                                contentDescription = doc.type.displayName,
                                tint = doc.type.accent,
                                modifier = Modifier.size(16.dp)
                            )
                            Text(
                                text = doc.title,
                                style = MaterialTheme.typography.labelMedium.copy(
                                    fontWeight = if (isActive) FontWeight.SemiBold else FontWeight.Medium
                                ),
                                color = if (isActive) MaterialTheme.colorScheme.onSurface else MaterialTheme.colorScheme.onSurfaceVariant,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                                modifier = Modifier.weight(1f, fill = false)
                            )
                            IconButton(
                                onClick = { onCloseTab(doc.id) },
                                modifier = Modifier.testTag("close_tab_${doc.id}")
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.Close,
                                    contentDescription = "Close tab",
                                    tint = chrome.textMuted,
                                    modifier = Modifier.size(14.dp)
                                )
                            }
                        }
                    }
                }
            }

            // + New Tab Launcher
            Box {
                IconButton(
                    onClick = { showNewMenu = true },
                    modifier = Modifier.testTag("new_tab_button")
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Add,
                        contentDescription = "Create new document",
                        tint = MaterialTheme.colorScheme.onSurface
                    )
                }
                DropdownMenu(
                    expanded = showNewMenu,
                    onDismissRequest = { showNewMenu = false }
                ) {
                    DocType.entries.forEach { type ->
                        DropdownMenuItem(
                            text = { Text("New ${type.displayName} (${type.extension})") },
                            leadingIcon = {
                                Icon(docTypeIcon(type), contentDescription = null, tint = type.accent)
                            },
                            onClick = {
                                showNewMenu = false
                                onCreateNew(type)
                            }
                        )
                    }
                }
            }
        }
    }
}

/**
 * Ribbon tab selector strip (Home | Insert | Layout | Review | View).
 */
@Composable
fun RibbonTabBar(
    tabs: List<String>,
    selectedTab: String,
    accent: Color,
    onSelect: (String) -> Unit,
    trailingContent: @Composable () -> Unit = {}
) {
    val chrome = LocalOfficeChromeColors.current
    Surface(
        color = MaterialTheme.colorScheme.surface,
        modifier = Modifier.fillMaxWidth()
    ) {
        Column {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 12.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    modifier = Modifier
                        .weight(1f)
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(2.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    tabs.forEach { tab ->
                        val active = tab == selectedTab
                        Column(
                            modifier = Modifier
                                .minimumInteractiveComponentSize()
                                .clickable { onSelect(tab) }
                                .padding(horizontal = 14.dp, vertical = 10.dp)
                                .testTag("ribbon_tab_${tab.lowercase().replace(" ", "_")}"),
                            horizontalAlignment = Alignment.CenterHorizontally
                        ) {
                            Text(
                                text = tab,
                                style = MaterialTheme.typography.labelLarge.copy(
                                    fontWeight = if (active) FontWeight.Bold else FontWeight.Medium
                                ),
                                color = if (active) accent else MaterialTheme.colorScheme.onSurfaceVariant,
                                maxLines = 1
                            )
                            Spacer(modifier = Modifier.height(4.dp))
                            Box(
                                modifier = Modifier
                                    .width(if (active) 28.dp else 0.dp)
                                    .height(2.5.dp)
                                    .clip(RoundedCornerShape(2.dp))
                                    .background(if (active) accent else Color.Transparent)
                            )
                        }
                    }
                }
                trailingContent()
            }
            HorizontalDivider(color = chrome.border)
        }
    }
}

@Composable
fun RibbonSurface(
    compact: Boolean = false,
    content: @Composable () -> Unit
) {
    val chrome = LocalOfficeChromeColors.current
    Surface(
        color = chrome.ribbon,
        modifier = Modifier.fillMaxWidth()
    ) {
        Column {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState())
                    .padding(horizontal = 12.dp, vertical = if (compact) 4.dp else 8.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                content()
            }
            HorizontalDivider(color = chrome.border)
        }
    }
}

@Composable
fun RibbonDivider() {
    val chrome = LocalOfficeChromeColors.current
    VerticalDivider(
        modifier = Modifier
            .height(34.dp)
            .padding(horizontal = 4.dp),
        color = chrome.borderStrong
    )
}

@Composable
fun RibbonActionChip(
    label: String,
    icon: ImageVector? = null,
    selected: Boolean = false,
    accent: Color = MaterialTheme.colorScheme.primary,
    enabled: Boolean = true,
    testTag: String? = null,
    onClick: () -> Unit
) {
    val chrome = LocalOfficeChromeColors.current
    Surface(
        shape = RoundedCornerShape(8.dp),
        color = if (selected) accent.copy(alpha = 0.14f) else MaterialTheme.colorScheme.surface,
        border = BorderStroke(
            width = 1.dp,
            color = if (selected) accent.copy(alpha = 0.65f) else chrome.border
        ),
        modifier = Modifier
            .minimumInteractiveComponentSize()
            .then(if (testTag != null) Modifier.testTag(testTag) else Modifier)
            .clickable(enabled = enabled, onClick = onClick)
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            if (icon != null) {
                Icon(
                    imageVector = icon,
                    contentDescription = label,
                    tint = if (!enabled) chrome.textMuted.copy(alpha = 0.5f)
                    else if (selected) accent else MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.size(16.dp)
                )
            }
            Text(
                text = label,
                style = MaterialTheme.typography.labelMedium.copy(
                    fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Medium
                ),
                color = if (!enabled) chrome.textMuted.copy(alpha = 0.5f)
                else if (selected) accent else MaterialTheme.colorScheme.onSurface,
                maxLines = 1
            )
        }
    }
}

@Composable
fun OfficeStatusBar(
    leftSummary: String,
    isSaving: Boolean,
    zoomPercent: Long,
    onZoomChange: (Long) -> Unit,
    accent: Color = MaterialTheme.colorScheme.primary
) {
    val chrome = LocalOfficeChromeColors.current
    Surface(
        color = MaterialTheme.colorScheme.surface,
        modifier = Modifier.fillMaxWidth()
    ) {
        Column {
            HorizontalDivider(color = chrome.border)
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(28.dp)
                    .padding(horizontal = 10.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    modifier = Modifier.weight(1f)
                ) {
                    Text(
                        text = leftSummary,
                        style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.sp),
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(3.dp)
                    ) {
                        Icon(
                            imageVector = if (isSaving) Icons.Rounded.CloudSync else Icons.Rounded.CloudDone,
                            contentDescription = if (isSaving) "Saving" else "Synced",
                            tint = if (isSaving) accent else SheetGreen,
                            modifier = Modifier.size(12.dp)
                        )
                        Text(
                            text = if (isSaving) "Saving…" else "Synced",
                            style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.sp),
                            color = if (isSaving) accent else SheetGreen
                        )
                    }
                }

                // Compact Zoom Controls
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(2.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .minimumInteractiveComponentSize()
                            .clip(RoundedCornerShape(4.dp))
                            .clickable { onZoomChange((zoomPercent - 15L).coerceAtLeast(50L)) }
                            .padding(horizontal = 6.dp, vertical = 2.dp)
                            .testTag("zoom_out_button"),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(Icons.Rounded.Remove, contentDescription = "Zoom out", modifier = Modifier.size(13.dp))
                    }
                    Text(
                        text = "${zoomPercent}%",
                        style = MaterialTheme.typography.labelSmall.copy(fontFamily = JetBrainsMonoFontFamily, fontSize = 10.sp),
                        color = MaterialTheme.colorScheme.onSurface,
                        modifier = Modifier
                            .clip(RoundedCornerShape(4.dp))
                            .clickable { onZoomChange(100L) }
                            .padding(horizontal = 4.dp, vertical = 2.dp)
                    )
                    Box(
                        modifier = Modifier
                            .minimumInteractiveComponentSize()
                            .clip(RoundedCornerShape(4.dp))
                            .clickable { onZoomChange((zoomPercent + 15L).coerceAtMost(200L)) }
                            .padding(horizontal = 6.dp, vertical = 2.dp)
                            .testTag("zoom_in_button"),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(Icons.Rounded.Add, contentDescription = "Zoom in", modifier = Modifier.size(13.dp))
                    }
                }
            }
        }
    }
}

@Composable
fun CommentsInspectorPane(
    comments: List<DocComment>,
    anchorPlaceholder: String,
    accent: Color,
    onAddComment: (text: String, anchor: String) -> Unit,
    onToggleResolved: (DocComment) -> Unit,
    onDeleteComment: (String) -> Unit,
    onClose: () -> Unit,
    modifier: Modifier = Modifier
) {
    val chrome = LocalOfficeChromeColors.current
    var draftText by remember { mutableStateOf("") }
    var draftAnchor by remember(anchorPlaceholder) { mutableStateOf(anchorPlaceholder) }

    Surface(
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(1.dp, chrome.border),
        modifier = modifier.fillMaxHeight()
    ) {
        Column(modifier = Modifier.padding(12.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Text(
                    text = "Comments (${comments.count { !it.resolved }})",
                    style = MaterialTheme.typography.titleSmall,
                    color = MaterialTheme.colorScheme.onSurface
                )
                IconButton(onClick = onClose, modifier = Modifier.testTag("close_inspector_button")) {
                    Icon(Icons.Rounded.Close, contentDescription = "Close comments", modifier = Modifier.size(18.dp))
                }
            }
            HorizontalDivider(color = chrome.border)
            Spacer(modifier = Modifier.height(10.dp))

            OutlinedTextField(
                value = draftAnchor,
                onValueChange = { draftAnchor = it },
                label = { Text("Section / Ref") },
                singleLine = true,
                modifier = Modifier.fillMaxWidth(),
                textStyle = MaterialTheme.typography.bodySmall
            )
            Spacer(modifier = Modifier.height(6.dp))
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                OutlinedTextField(
                    value = draftText,
                    onValueChange = { draftText = it },
                    placeholder = { Text("Add review note…") },
                    modifier = Modifier.weight(1f).testTag("comment_input"),
                    maxLines = 3,
                    textStyle = MaterialTheme.typography.bodySmall
                )
                IconButton(
                    onClick = {
                        if (draftText.isNotBlank()) {
                            onAddComment(draftText, draftAnchor.ifBlank { "Document" })
                            draftText = ""
                        }
                    },
                    modifier = Modifier.testTag("post_comment_button")
                ) {
                    Icon(Icons.Rounded.Send, contentDescription = "Post comment", tint = accent)
                }
            }

            Spacer(modifier = Modifier.height(12.dp))
            HorizontalDivider(color = chrome.border)
            Spacer(modifier = Modifier.height(8.dp))

            LazyColumn(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                if (comments.isEmpty()) {
                    item {
                        Text(
                            text = "No review comments yet. Add feedback for yourself or your team above.",
                            style = MaterialTheme.typography.bodySmall,
                            color = chrome.textMuted,
                            modifier = Modifier.padding(vertical = 16.dp)
                        )
                    }
                }
                items(comments, key = { it.id }) { comment ->
                    Surface(
                        shape = RoundedCornerShape(10.dp),
                        color = if (comment.resolved) MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f)
                        else accent.copy(alpha = 0.06f),
                        border = BorderStroke(1.dp, chrome.border),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(modifier = Modifier.padding(10.dp)) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    Box(
                                        modifier = Modifier
                                            .size(22.dp)
                                            .clip(CircleShape)
                                            .background(accent.copy(alpha = 0.2f)),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        Text(
                                            text = comment.authorName.firstOrNull()?.uppercase() ?: "R",
                                            style = MaterialTheme.typography.labelSmall,
                                            color = accent
                                        )
                                    }
                                    Text(
                                        text = comment.authorName,
                                        style = MaterialTheme.typography.labelMedium,
                                        color = MaterialTheme.colorScheme.onSurface
                                    )
                                }
                                Row {
                                    IconButton(onClick = { onToggleResolved(comment) }) {
                                        Icon(
                                            imageVector = if (comment.resolved) Icons.Rounded.CheckCircle else Icons.Rounded.RadioButtonUnchecked,
                                            contentDescription = if (comment.resolved) "Reopen comment" else "Resolve comment",
                                            tint = if (comment.resolved) SheetGreen else chrome.textMuted,
                                            modifier = Modifier.size(16.dp)
                                        )
                                    }
                                    IconButton(onClick = { onDeleteComment(comment.id) }) {
                                        Icon(
                                            imageVector = Icons.Rounded.DeleteOutline,
                                            contentDescription = "Delete comment",
                                            tint = chrome.textMuted,
                                            modifier = Modifier.size(16.dp)
                                        )
                                    }
                                }
                            }
                            if (comment.anchorLabel.isNotBlank()) {
                                Text(
                                    text = comment.anchorLabel,
                                    style = MaterialTheme.typography.labelSmall,
                                    color = accent
                                )
                                Spacer(modifier = Modifier.height(2.dp))
                            }
                            Text(
                                text = comment.text,
                                style = MaterialTheme.typography.bodySmall,
                                color = if (comment.resolved) chrome.textMuted else MaterialTheme.colorScheme.onSurface
                            )
                        }
                    }
                }
            }
        }
    }
}
