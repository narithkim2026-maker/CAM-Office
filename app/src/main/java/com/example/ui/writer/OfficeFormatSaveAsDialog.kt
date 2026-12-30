package com.example.ui.writer

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Description
import androidx.compose.material.icons.rounded.PictureAsPdf
import androidx.compose.material.icons.rounded.SaveAs
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.data.OfficeDocumentFormat
import com.example.data.OfficeFormatCategory
import com.example.ui.theme.JetBrainsMonoFontFamily
import com.example.ui.theme.LocalOfficeChromeColors
import com.example.ui.theme.PdfRed
import com.example.ui.theme.SheetGreen
import com.example.ui.theme.WriterBlue

@Composable
fun OfficeSaveAsFormatDialog(
    docTitle: String,
    onDismiss: () -> Unit,
    onSelectFormat: (OfficeDocumentFormat) -> Unit
) {
    val chrome = LocalOfficeChromeColors.current
    var selectedCategory by remember { mutableStateOf(OfficeFormatCategory.ALL) }
    val formats = remember(selectedCategory) {
        OfficeDocumentFormat.entries.filter { selectedCategory == OfficeFormatCategory.ALL || it.category == selectedCategory }
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Icon(Icons.Rounded.SaveAs, contentDescription = null, tint = WriterBlue)
                    Column {
                        Text("Save As / Export Format", style = MaterialTheme.typography.titleMedium)
                        Text(docTitle, style = MaterialTheme.typography.labelSmall, color = chrome.textMuted, maxLines = 1)
                    }
                }
                IconButton(onClick = onDismiss) { Icon(Icons.Rounded.Close, contentDescription = "Close") }
            }
        },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Row(modifier = Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    OfficeFormatCategory.entries.forEach { cat ->
                        FilterChip(
                            selected = selectedCategory == cat,
                            onClick = { selectedCategory = cat },
                            label = { Text(cat.label) }
                        )
                    }
                }
                HorizontalDivider(color = chrome.border)
                LazyColumn(
                    modifier = Modifier.heightIn(max = 360.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    items(formats) { fmt ->
                        val tint = when (fmt.category) {
                            OfficeFormatCategory.FIXED -> PdfRed
                            OfficeFormatCategory.TEMPLATES -> Color(0xFFB8862D)
                            OfficeFormatCategory.WEB -> SheetGreen
                            else -> WriterBlue
                        }
                        Surface(
                            shape = RoundedCornerShape(8.dp),
                            color = chrome.ribbon,
                            border = BorderStroke(1.dp, chrome.border),
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable {
                                    onSelectFormat(fmt)
                                    onDismiss()
                                }
                                .testTag("save_format_${fmt.name.lowercase()}")
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 9.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                Icon(
                                    if (fmt == OfficeDocumentFormat.PDF) Icons.Rounded.PictureAsPdf else Icons.Rounded.Description,
                                    contentDescription = null,
                                    tint = tint,
                                    modifier = Modifier.size(20.dp)
                                )
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(fmt.displayName, style = MaterialTheme.typography.labelLarge)
                                    if (fmt.notes.isNotBlank()) {
                                        Text(fmt.notes, style = MaterialTheme.typography.bodySmall, color = chrome.textMuted)
                                    }
                                }
                                Surface(shape = RoundedCornerShape(5.dp), color = tint.copy(alpha = 0.12f)) {
                                    Text(
                                        fmt.extLabel,
                                        style = MaterialTheme.typography.labelSmall.copy(fontFamily = JetBrainsMonoFontFamily, fontWeight = FontWeight.Bold),
                                        color = tint,
                                        modifier = Modifier.padding(horizontal = 6.dp, vertical = 3.dp)
                                    )
                                }
                            }
                        }
                    }
                }
            }
        },
        confirmButton = { TextButton(onClick = onDismiss) { Text("Cancel") } }
    )
}
