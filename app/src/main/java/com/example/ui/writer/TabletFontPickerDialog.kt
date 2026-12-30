package com.example.ui.writer

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.FontDownload
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.DocFontFamily
import com.example.ui.theme.LocalOfficeChromeColors
import com.example.ui.theme.WriterBlue
import java.util.Locale

@Composable
fun TabletFontPickerDialog(
    currentFontId: String?,
    refreshNonce: Int,
    onDismiss: () -> Unit,
    onSelectFont: (entry: TabletFontEntry, applyAsDefault: Boolean) -> Unit,
    onImportFontClick: () -> Unit
) {
    val context = LocalContext.current
    val chrome = LocalOfficeChromeColors.current

    var fonts by remember { mutableStateOf<List<TabletFontEntry>>(emptyList()) }
    var isLoading by remember { mutableStateOf(true) }
    var searchQuery by remember { mutableStateOf("") }
    var selectedCategory by remember { mutableStateOf(TabletFontCategory.ALL) }
    var manualRefresh by remember { mutableStateOf(0) }

    LaunchedEffect(refreshNonce, manualRefresh) {
        isLoading = true
        fonts = TabletFontManager.loadAllFonts(context, forceRefresh = (refreshNonce > 0 || manualRefresh > 0))
        isLoading = false
    }

    val filtered = remember(fonts, searchQuery, selectedCategory) {
        val q = searchQuery.trim().lowercase(Locale.ROOT)
        fonts.filter { entry ->
            val catMatch = when (selectedCategory) {
                TabletFontCategory.ALL -> true
                TabletFontCategory.SERIF -> entry.fallbackFamily == DocFontFamily.SERIF || entry.displayName.contains("serif", true)
                TabletFontCategory.MONO -> entry.fallbackFamily == DocFontFamily.MONO || entry.displayName.contains("mono", true)
                else -> entry.category == selectedCategory
            }
            val qMatch = q.isEmpty() || entry.displayName.lowercase(Locale.ROOT).contains(q)
            catMatch && qMatch
        }
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Icon(Icons.Rounded.FontDownload, contentDescription = null, tint = WriterBlue)
                    Column {
                        Text("Tablet Fonts", style = MaterialTheme.typography.titleMedium)
                        Text(
                            "${fonts.size} fonts • Import supports multi-select (.ttf/.otf)",
                            style = MaterialTheme.typography.labelSmall,
                            color = chrome.textMuted
                        )
                    }
                }
                Row {
                    IconButton(onClick = { manualRefresh++ }) {
                        Icon(Icons.Rounded.Refresh, contentDescription = "Rescan tablet fonts")
                    }
                    IconButton(onClick = onDismiss) {
                        Icon(Icons.Rounded.Close, contentDescription = "Close")
                    }
                }
            }
        },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                    OutlinedTextField(
                        value = searchQuery,
                        onValueChange = { searchQuery = it },
                        placeholder = { Text("Search installed fonts…") },
                        leadingIcon = { Icon(Icons.Rounded.Search, null, modifier = Modifier.size(18.dp)) },
                        singleLine = true,
                        modifier = Modifier.weight(1f).testTag("font_search_input")
                    )
                    OutlinedButton(
                        onClick = onImportFontClick,
                        modifier = Modifier.testTag("import_font_button")
                    ) {
                        Icon(Icons.Rounded.Add, null, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(4.dp))
                        Text("Import Fonts")
                    }
                }

                Row(
                    modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    TabletFontCategory.entries.forEach { cat ->
                        FilterChip(
                            selected = selectedCategory == cat,
                            onClick = { selectedCategory = cat },
                            label = { Text(cat.label, style = MaterialTheme.typography.labelSmall) }
                        )
                    }
                }

                if (isLoading) {
                    Row(
                        modifier = Modifier.fillMaxWidth().height(160.dp),
                        horizontalArrangement = Arrangement.Center,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        CircularProgressIndicator(modifier = Modifier.size(24.dp), strokeWidth = 2.dp)
                        Spacer(Modifier.width(10.dp))
                        Text("Scanning tablet fonts…", style = MaterialTheme.typography.bodySmall)
                    }
                } else if (filtered.isEmpty()) {
                    Text(
                        "No fonts match \"$searchQuery\". Try importing a .ttf or .otf file.",
                        style = MaterialTheme.typography.bodySmall,
                        color = chrome.textMuted,
                        modifier = Modifier.padding(vertical = 24.dp)
                    )
                } else {
                    LazyColumn(
                        modifier = Modifier.fillMaxWidth().heightIn(max = 310.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        items(filtered, key = { it.id }) { entry ->
                            val selected = entry.id == currentFontId
                            val family = remember(entry.id) { TabletFontManager.resolveFontFamily(entry) }
                            Surface(
                                shape = RoundedCornerShape(8.dp),
                                color = if (selected) WriterBlue.copy(alpha = 0.08f) else chrome.ribbon,
                                border = BorderStroke(if (selected) 1.5.dp else 1.dp, if (selected) WriterBlue else chrome.border),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clickable {
                                        onSelectFont(entry, false)
                                        onDismiss()
                                    }
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.SpaceBetween
                                ) {
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(
                                            text = entry.displayName,
                                            fontFamily = family,
                                            fontSize = 16.sp,
                                            fontWeight = FontWeight.Normal,
                                            color = MaterialTheme.colorScheme.onSurface,
                                            maxLines = 1
                                        )
                                        Text(
                                            text = "${entry.category.label}  •  AaBbCc 123",
                                            fontFamily = family,
                                            fontSize = 11.sp,
                                            color = chrome.textMuted,
                                            maxLines = 1
                                        )
                                    }
                                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                                        TextButton(onClick = {
                                            onSelectFont(entry, true)
                                            onDismiss()
                                        }) {
                                            Text("Default", style = MaterialTheme.typography.labelSmall)
                                        }
                                        if (selected) {
                                            Icon(Icons.Rounded.Check, contentDescription = "Selected", tint = WriterBlue, modifier = Modifier.size(18.dp))
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }
        },
        confirmButton = {
            TextButton(onClick = onDismiss) { Text("Close") }
        }
    )
}
