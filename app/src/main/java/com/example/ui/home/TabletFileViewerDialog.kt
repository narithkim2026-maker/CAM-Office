package com.example.ui.home

import android.graphics.Bitmap
import android.graphics.pdf.PdfRenderer
import android.net.Uri
import android.os.ParcelFileDescriptor
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.NavigateBefore
import androidx.compose.material.icons.automirrored.rounded.NavigateNext
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Description
import androidx.compose.material.icons.rounded.IosShare
import androidx.compose.material.icons.rounded.OpenInNew
import androidx.compose.material.icons.rounded.PictureAsPdf
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import com.example.data.TabletFileAccess
import com.example.data.TabletFileEntry
import com.example.ui.theme.PdfRed
import com.example.ui.theme.WriterBlue
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

@Composable
fun TabletFileViewerDialog(
    file: TabletFileEntry,
    onDismiss: () -> Unit,
    onImportToEditor: () -> Unit,
    onToast: (String) -> Unit
) {
    val context = LocalContext.current

    AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    modifier = Modifier.weight(1f),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Icon(
                        if (file.isPdf) Icons.Rounded.PictureAsPdf else Icons.Rounded.Description,
                        contentDescription = null,
                        tint = if (file.isPdf) PdfRed else WriterBlue
                    )
                    Column {
                        Text(file.name, style = MaterialTheme.typography.titleSmall, maxLines = 1)
                        Text(
                            "${file.extension.uppercase().ifBlank { "FILE" }}  •  ${TabletFileAccess.formatFileSize(file.sizeBytes)}",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
                IconButton(onClick = onDismiss) { Icon(Icons.Rounded.Close, contentDescription = "Close") }
            }
        },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                when {
                    file.isPdf -> RealPdfPreviewPane(Uri.parse(file.uriString))
                    file.isImage -> {
                        Surface(
                            shape = RoundedCornerShape(8.dp),
                            border = BorderStroke(1.dp, Color(0xFFE2E8F0)),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            AsyncImage(
                                model = Uri.parse(file.uriString),
                                contentDescription = file.name,
                                contentScale = ContentScale.Fit,
                                modifier = Modifier.fillMaxWidth().heightIn(max = 300.dp).padding(6.dp)
                            )
                        }
                    }
                    else -> {
                        Surface(
                            shape = RoundedCornerShape(10.dp),
                            color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                val fmtLabel = file.detectedFormat?.let { "${it.displayName} (${it.extLabel})" } ?: file.mimeType
                                Text("Format: $fmtLabel", style = MaterialTheme.typography.bodySmall, fontWeight = FontWeight.SemiBold)
                                Text("Size: ${TabletFileAccess.formatFileSize(file.sizeBytes)}", style = MaterialTheme.typography.bodySmall)
                                Text(
                                    if (file.isImportableToWriter || file.isCsv)
                                        "Opens directly in CAM-Office and saves edits back to this exact file format on your tablet."
                                    else "Open with a compatible tablet app or share this file.",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = WriterBlue,
                                    fontWeight = FontWeight.Medium
                                )
                            }
                        }
                    }
                }

                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedButton(
                        onClick = {
                            if (!TabletFileAccess.openWithExternalApp(context, file)) {
                                onToast("No app found to open this file type")
                            }
                        },
                        modifier = Modifier.weight(1f)
                    ) {
                        Icon(Icons.Rounded.OpenInNew, null, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(4.dp))
                        Text("Open App")
                    }
                    OutlinedButton(
                        onClick = {
                            if (!TabletFileAccess.shareFile(context, file)) {
                                onToast("Cannot share file")
                            }
                        },
                        modifier = Modifier.weight(1f)
                    ) {
                        Icon(Icons.Rounded.IosShare, null, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(4.dp))
                        Text("Share")
                    }
                }
            }
        },
        confirmButton = {
            if (file.isImportableToWriter || file.isCsv) {
                Button(onClick = {
                    onImportToEditor()
                    onDismiss()
                }) {
                    Text(if (file.isCsv) "Open in Sheet" else "Edit in Writer")
                }
            } else {
                TextButton(onClick = onDismiss) { Text("Done") }
            }
        },
        dismissButton = {
            if (file.isImportableToWriter || file.isCsv) {
                TextButton(onClick = onDismiss) { Text("Close") }
            }
        }
    )
}

@Composable
private fun RealPdfPreviewPane(uri: Uri) {
    val context = LocalContext.current
    var pfd by remember(uri) { mutableStateOf<ParcelFileDescriptor?>(null) }
    var renderer by remember(uri) { mutableStateOf<PdfRenderer?>(null) }
    var pageCount by remember(uri) { mutableIntStateOf(0) }
    var pageIndex by remember(uri) { mutableIntStateOf(0) }
    var pageBitmap by remember(uri) { mutableStateOf<Bitmap?>(null) }
    var errorMsg by remember(uri) { mutableStateOf<String?>(null) }

    DisposableEffect(uri) {
        val opened = runCatching {
            val descriptor = context.contentResolver.openFileDescriptor(uri, "r")
                ?: error("Cannot open PDF file")
            val r = PdfRenderer(descriptor)
            pfd = descriptor
            renderer = r
            pageCount = r.pageCount
        }
        opened.onFailure { errorMsg = it.localizedMessage ?: "PDF preview unavailable" }
        onDispose {
            runCatching { renderer?.close() }
            runCatching { pfd?.close() }
            renderer = null
            pfd = null
        }
    }

    LaunchedEffect(renderer, pageIndex) {
        val r = renderer ?: return@LaunchedEffect
        if (pageCount <= 0) return@LaunchedEffect
        val bmp = withContext(Dispatchers.IO) {
            runCatching {
                r.openPage(pageIndex.coerceIn(0, pageCount - 1)).use { page ->
                    val w = (page.width * 1.4f).toInt().coerceIn(300, 1400)
                    val h = (page.height * 1.4f).toInt().coerceIn(300, 1900)
                    val b = Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888)
                    b.eraseColor(android.graphics.Color.WHITE)
                    page.render(b, null, null, PdfRenderer.Page.RENDER_MODE_FOR_DISPLAY)
                    b
                }
            }.getOrNull()
        }
        pageBitmap = bmp
    }

    Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Surface(
            shape = RoundedCornerShape(8.dp),
            color = Color.White,
            border = BorderStroke(1.dp, Color(0xFFCBD5E1)),
            modifier = Modifier.fillMaxWidth().heightIn(min = 200.dp, max = 330.dp)
        ) {
            when {
                errorMsg != null -> Box(contentAlignment = Alignment.Center, modifier = Modifier.padding(16.dp)) {
                    Text(errorMsg!!, style = MaterialTheme.typography.bodySmall, color = PdfRed)
                }
                pageBitmap == null -> Box(contentAlignment = Alignment.Center, modifier = Modifier.height(220.dp)) {
                    CircularProgressIndicator(modifier = Modifier.size(26.dp), strokeWidth = 2.dp)
                }
                else -> Image(
                    bitmap = pageBitmap!!.asImageBitmap(),
                    contentDescription = "PDF page ${pageIndex + 1}",
                    contentScale = ContentScale.Fit,
                    modifier = Modifier.fillMaxWidth().background(Color.White).padding(4.dp)
                )
            }
        }
        if (pageCount > 1) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                IconButton(enabled = pageIndex > 0, onClick = { pageIndex-- }) {
                    Icon(Icons.AutoMirrored.Rounded.NavigateBefore, contentDescription = "Previous page")
                }
                Text("Page ${pageIndex + 1} / $pageCount", style = MaterialTheme.typography.labelMedium)
                IconButton(enabled = pageIndex < pageCount - 1, onClick = { pageIndex++ }) {
                    Icon(Icons.AutoMirrored.Rounded.NavigateNext, contentDescription = "Next page")
                }
            }
        }
    }
}
