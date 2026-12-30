package com.example.ui.writer

import android.content.Context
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
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ListAlt
import androidx.compose.material.icons.automirrored.rounded.MenuBook
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.BookmarkAdd
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.Description
import androidx.compose.material.icons.rounded.FormatQuote
import androidx.compose.material.icons.rounded.Gavel
import androidx.compose.material.icons.rounded.Image
import androidx.compose.material.icons.rounded.KeyboardArrowDown
import androidx.compose.material.icons.rounded.Link
import androidx.compose.material.icons.rounded.ManageSearch
import androidx.compose.material.icons.rounded.NoteAdd
import androidx.compose.material.icons.rounded.OpenInFull
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.ShortText
import androidx.compose.material.icons.rounded.SwapHoriz
import androidx.compose.material.icons.rounded.Title
import androidx.compose.material.icons.rounded.Visibility
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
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
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.VerticalDivider
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.BlockType
import com.example.data.WriterBlock
import com.example.ui.theme.LocalOfficeChromeColors
import com.example.ui.theme.WriterBlue
import org.json.JSONArray
import org.json.JSONObject
import java.util.UUID

enum class ReferenceCitationStyle(val label: String) {
    APA("APA"),
    MLA("MLA"),
    CHICAGO("Chicago"),
    IEEE("IEEE"),
    HARVARD("Harvard"),
    TURABIAN("Turabian"),
    ISO_690("ISO 690")
}

enum class ReferenceProvider(val label: String) {
    BUILTIN("CAM-Office Built-in"),
    MENDELEY("Mendeley"),
    ZOTERO("Zotero"),
    ENDNOTE("EndNote")
}

enum class AuthorityCategory(val label: String) {
    CASES("Cases"),
    STATUTES("Statutes"),
    OTHER("Other Authorities"),
    RULES("Rules"),
    TREATISES("Treatises"),
    REGULATIONS("Regulations")
}

data class ReferenceSource(
    val id: String = UUID.randomUUID().toString().take(8),
    val type: String = "Book",
    val author: String,
    val title: String,
    val year: String,
    val publisher: String = ""
) {
    fun formatInText(style: ReferenceCitationStyle, index: Int): String {
        val lastName = author.substringBefore(",").substringAfterLast(" ").ifBlank { author }.trim()
        return when (style) {
            ReferenceCitationStyle.APA -> "($lastName, $year)"
            ReferenceCitationStyle.MLA -> "($lastName)"
            ReferenceCitationStyle.CHICAGO -> "($lastName $year)"
            ReferenceCitationStyle.IEEE -> "[$index]"
            ReferenceCitationStyle.HARVARD -> "($lastName, $year)"
            ReferenceCitationStyle.TURABIAN -> "($lastName $year)"
            ReferenceCitationStyle.ISO_690 -> "($lastName, $year)"
        }
    }

    fun formatBibliography(style: ReferenceCitationStyle, index: Int): String {
        val pub = if (publisher.isNotBlank()) " $publisher." else ""
        return when (style) {
            ReferenceCitationStyle.IEEE -> "[$index] $author, \"$title,\" $year.$pub"
            ReferenceCitationStyle.MLA -> "$author. $title.$pub $year."
            ReferenceCitationStyle.CHICAGO -> "$author. $year. $title.$pub"
            else -> "$author ($year). $title.$pub"
        }
    }
}

data class FootnoteOptions(
    val location: String = "Bottom of page",
    val numberFormat: String = "1, 2, 3",
    val startAt: Int = 1,
    val continuous: Boolean = true
)

data class WriterReferencesState(
    val style: ReferenceCitationStyle = ReferenceCitationStyle.APA,
    val provider: ReferenceProvider = ReferenceProvider.BUILTIN,
    val sources: List<ReferenceSource> = emptyList(),
    val footnoteOptions: FootnoteOptions = FootnoteOptions(),
    val showNotesPane: Boolean = false
)

object ReferenceSourcesStore {
    private const val PREFS_NAME = "cam_office_references"
    private const val KEY_PREFIX = "sources_"

    fun load(context: Context, docId: String): List<ReferenceSource> {
        val raw = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
            .getString("$KEY_PREFIX$docId", null) ?: return defaultSources()
        return runCatching {
            val arr = JSONArray(raw)
            (0 until arr.length()).mapNotNull { i ->
                val o = arr.optJSONObject(i) ?: return@mapNotNull null
                ReferenceSource(
                    id = o.optString("id", UUID.randomUUID().toString().take(8)),
                    type = o.optString("type", "Book"),
                    author = o.optString("author"),
                    title = o.optString("title"),
                    year = o.optString("year"),
                    publisher = o.optString("publisher")
                )
            }
        }.getOrDefault(defaultSources())
    }

    fun save(context: Context, docId: String, sources: List<ReferenceSource>) {
        val arr = JSONArray()
        sources.forEach { s ->
            arr.put(
                JSONObject().apply {
                    put("id", s.id)
                    put("type", s.type)
                    put("author", s.author)
                    put("title", s.title)
                    put("year", s.year)
                    put("publisher", s.publisher)
                }
            )
        }
        context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
            .edit().putString("$KEY_PREFIX$docId", arr.toString()).apply()
    }

    private fun defaultSources(): List<ReferenceSource> = emptyList()
}

// ==================== BUILDERS FOR LIVE REFERENCE BLOCKS ====================

object WriterReferencesBuilder {
    const val TOC_HEADER = "Table of Contents"
    const val TOF_HEADER = "Table of Figures"
    const val INDEX_HEADER = "Index"
    const val TOA_HEADER = "Table of Authorities"
    const val FOOTNOTE_PREFIX = "[Footnote "
    const val ENDNOTE_PREFIX = "[Endnote "
    const val INDEX_ENTRY_PREFIX = "[Index Entry: "
    const val AUTHORITY_PREFIX = "[Authority: "

    fun buildToc(blocks: List<WriterBlock>, variant: String): String {
        val headings = blocks.sortedBy { it.order }.filter {
            it.type in listOf(BlockType.TITLE, BlockType.H1, BlockType.H2, BlockType.H3) &&
                it.text.isNotBlank() &&
                !RichBlockCodec.isRichMarker(it.text) &&
                !it.text.startsWith(TOC_HEADER) &&
                !it.text.startsWith(TOF_HEADER) &&
                !it.text.startsWith(INDEX_HEADER) &&
                !it.text.startsWith(TOA_HEADER)
        }
        val title = when (variant) {
            "AUTO2" -> "Contents"
            "MANUAL" -> "Table of Contents (Manual)"
            else -> TOC_HEADER
        }
        if (headings.isEmpty()) {
            return "$title\nAdd Heading 1, 2, or 3 text (via Add Text) then click Update Table."
        }
        return buildString {
            appendLine(title)
            headings.forEachIndexed { idx, h ->
                val indent = when (h.type) {
                    BlockType.H2 -> "    "
                    BlockType.H3 -> "        "
                    else -> ""
                }
                val clean = h.text.replace("\n", " ").trim().take(65)
                val estPage = ((idx / 4) + 1)
                appendLine("$indent$clean  ······  $estPage")
            }
        }.trimEnd()
    }

    fun buildTableOfFigures(blocks: List<WriterBlock>): String {
        val captions = blocks.sortedBy { it.order }.filter {
            val t = it.text.trim()
            (t.startsWith("Figure ") || t.startsWith("Table ") || t.startsWith("Equation ")) &&
                t.contains(":")
        }
        if (captions.isEmpty()) {
            return "$TOF_HEADER\nNo captions found yet. Use Insert Caption to label figures or tables."
        }
        return buildString {
            appendLine(TOF_HEADER)
            captions.forEachIndexed { idx, c ->
                val clean = c.text.lines().firstOrNull().orEmpty().trim()
                appendLine("$clean  ······  ${(idx / 3) + 1}")
            }
        }.trimEnd()
    }

    fun buildIndex(blocks: List<WriterBlock>): String {
        val entries = blocks.mapNotNull { b ->
            val t = b.text.trim()
            if (t.startsWith(INDEX_ENTRY_PREFIX) && t.endsWith("]")) {
                t.removePrefix(INDEX_ENTRY_PREFIX).removeSuffix("]").trim()
            } else null
        }.sortedBy { it.lowercase() }
        if (entries.isEmpty()) {
            return "$INDEX_HEADER\nNo index entries marked yet. Select Mark Entry to tag keywords."
        }
        val grouped = entries.groupBy { it.firstOrNull()?.uppercaseChar() ?: '#' }
        return buildString {
            appendLine(INDEX_HEADER)
            grouped.forEach { (letter, list) ->
                appendLine(letter.toString())
                list.forEach { item -> appendLine("  $item") }
            }
        }.trimEnd()
    }

    fun buildTableOfAuthorities(blocks: List<WriterBlock>): String {
        val entries = blocks.mapNotNull { b ->
            val t = b.text.trim()
            if (t.startsWith(AUTHORITY_PREFIX) && t.endsWith("]")) {
                val inner = t.removePrefix(AUTHORITY_PREFIX).removeSuffix("]")
                val cat = inner.substringBefore("|", "Cases").trim()
                val cite = inner.substringAfter("|", inner).trim()
                cat to cite
            } else null
        }
        if (entries.isEmpty()) {
            return "$TOA_HEADER\nNo citations marked yet. Use Mark Citation to add legal or formal authorities."
        }
        return buildString {
            appendLine(TOA_HEADER)
            entries.groupBy { it.first }.forEach { (cat, list) ->
                appendLine(cat)
                list.sortedBy { it.second.lowercase() }.forEach { (_, cite) ->
                    appendLine("  $cite")
                }
            }
        }.trimEnd()
    }

    fun buildBibliography(heading: String, sources: List<ReferenceSource>, style: ReferenceCitationStyle): String {
        if (sources.isEmpty()) {
            return "$heading\nNo sources added yet. Use Insert Citation → Add New Source or Manage Sources."
        }
        return buildString {
            appendLine(heading)
            sources.sortedBy { it.author.lowercase() }.forEachIndexed { idx, s ->
                appendLine(s.formatBibliography(style, idx + 1))
            }
        }.trimEnd()
    }

    fun countFootnotes(blocks: List<WriterBlock>): Int =
        blocks.count { it.text.trimStart().startsWith(FOOTNOTE_PREFIX) }

    fun countEndnotes(blocks: List<WriterBlock>): Int =
        blocks.count { it.text.trimStart().startsWith(ENDNOTE_PREFIX) }

    fun countCaptions(blocks: List<WriterBlock>, label: String): Int =
        blocks.count { it.text.trimStart().startsWith("$label ") && it.text.contains(":") }
}

// ==================== REFERENCES RIBBON (6 GROUPS) ====================

/**
 * Full desktop-parity Word References tab matching the screenshot:
 * 1. Table of Contents  (Table of Contents ▾ | Add Text ▾ | Update Table)
 * 2. Footnotes          (Insert Footnote | Insert Endnote | Next Footnote ▾ | Show Notes) ⤢
 * 3. Citations & Bib    (Insert Citation ▾ | Manage Sources | Style ▾ | Bibliography ▾ | Change Provider ▾)
 * 4. Captions           (Insert Caption | Insert Table of Figures | Update Table | Cross-reference)
 * 5. Index              (Mark Entry | Insert Index | Update Index)
 * 6. Table of Authorities (Mark Citation | Insert Table of Authorities | Update Table)
 */
@Composable
fun WriterReferencesRibbon(
    state: WriterReferencesState,
    blocks: List<WriterBlock>,
    selectedBlock: WriterBlock?,
    onUpdateState: (WriterReferencesState) -> Unit,
    onInsertOrUpdateToc: (String) -> Unit,
    onSetHeadingLevel: (BlockType) -> Unit,
    onInsertFootnote: () -> Unit,
    onInsertEndnote: () -> Unit,
    onNavigateNote: (String) -> Unit,
    onOpenFootnoteSettings: () -> Unit,
    onOpenAddSource: () -> Unit,
    onOpenManageSources: () -> Unit,
    onInsertInTextCitation: (ReferenceSource) -> Unit,
    onInsertBibliography: (String) -> Unit,
    onOpenInsertCaption: () -> Unit,
    onInsertOrUpdateTableOfFigures: () -> Unit,
    onOpenCrossRef: () -> Unit,
    onOpenMarkIndex: () -> Unit,
    onInsertOrUpdateIndex: () -> Unit,
    onOpenMarkAuthority: () -> Unit,
    onInsertOrUpdateToa: () -> Unit,
    onToast: (String) -> Unit
) {
    val chrome = LocalOfficeChromeColors.current
    var showTocMenu by remember { mutableStateOf(false) }
    var showAddTextMenu by remember { mutableStateOf(false) }
    var showNextNoteMenu by remember { mutableStateOf(false) }
    var showCiteMenu by remember { mutableStateOf(false) }
    var showStyleMenu by remember { mutableStateOf(false) }
    var showBibMenu by remember { mutableStateOf(false) }
    var showProviderMenu by remember { mutableStateOf(false) }

    val hasNotes = blocks.any {
        it.text.trimStart().startsWith(WriterReferencesBuilder.FOOTNOTE_PREFIX) ||
            it.text.trimStart().startsWith(WriterReferencesBuilder.ENDNOTE_PREFIX)
    }
    val hasTof = blocks.any { it.text.trimStart().startsWith(WriterReferencesBuilder.TOF_HEADER) }
    val hasIndex = blocks.any { it.text.trimStart().startsWith(WriterReferencesBuilder.INDEX_HEADER) }
    val hasToa = blocks.any { it.text.trimStart().startsWith(WriterReferencesBuilder.TOA_HEADER) }

    Row(
        verticalAlignment = Alignment.CenterVertically,
        modifier = Modifier.fillMaxHeight()
    ) {
        // 1. Table of Contents
        RefRibbonGroup("Table of Contents") {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                Box {
                    RefBigButton(
                        label = "Table of\nContents",
                        icon = Icons.AutoMirrored.Rounded.ListAlt,
                        hasDropdown = true,
                        tint = WriterBlue,
                        tag = "ref_toc_btn"
                    ) { showTocMenu = true }
                    DropdownMenu(showTocMenu, { showTocMenu = false }) {
                        DropdownMenuItem(text = { Text("Automatic Table 1 (Contents)") }, onClick = { showTocMenu = false; onInsertOrUpdateToc("AUTO1") })
                        DropdownMenuItem(text = { Text("Automatic Table 2 (Compact)") }, onClick = { showTocMenu = false; onInsertOrUpdateToc("AUTO2") })
                        DropdownMenuItem(text = { Text("Manual Table") }, onClick = { showTocMenu = false; onInsertOrUpdateToc("MANUAL") })
                        DropdownMenuItem(text = { Text("Remove Table of Contents") }, onClick = { showTocMenu = false; onInsertOrUpdateToc("REMOVE") })
                    }
                }
                Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                    Box {
                        RefSmallRowButton("Add Text", Icons.Rounded.Title, hasDropdown = true) { showAddTextMenu = true }
                        DropdownMenu(showAddTextMenu, { showAddTextMenu = false }) {
                            DropdownMenuItem(text = { Text("Do Not Show in TOC") }, onClick = { showAddTextMenu = false; onSetHeadingLevel(BlockType.PARAGRAPH) })
                            DropdownMenuItem(text = { Text("Level 1 (Heading 1)") }, onClick = { showAddTextMenu = false; onSetHeadingLevel(BlockType.H1) })
                            DropdownMenuItem(text = { Text("Level 2 (Heading 2)") }, onClick = { showAddTextMenu = false; onSetHeadingLevel(BlockType.H2) })
                            DropdownMenuItem(text = { Text("Level 3 (Heading 3)") }, onClick = { showAddTextMenu = false; onSetHeadingLevel(BlockType.H3) })
                        }
                    }
                    RefSmallRowButton("Update Table", Icons.Rounded.Refresh) {
                        onInsertOrUpdateToc("UPDATE")
                    }
                }
            }
        }

        // 2. Footnotes
        RefRibbonGroup("Footnotes", onDialogLaunch = onOpenFootnoteSettings) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                RefBigButton(
                    label = "Insert\nFootnote",
                    icon = Icons.Rounded.NoteAdd,
                    tint = Color(0xFFB91C1C),
                    tag = "ref_insert_footnote"
                ) { onInsertFootnote() }
                Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                    RefSmallRowButton("Insert Endnote", Icons.Rounded.Description) { onInsertEndnote() }
                    Box {
                        RefSmallRowButton("Next Footnote", Icons.Rounded.KeyboardArrowDown, hasDropdown = true) { showNextNoteMenu = true }
                        DropdownMenu(showNextNoteMenu, { showNextNoteMenu = false }) {
                            DropdownMenuItem(text = { Text("Next Footnote") }, onClick = { showNextNoteMenu = false; onNavigateNote("NEXT_FN") })
                            DropdownMenuItem(text = { Text("Previous Footnote") }, onClick = { showNextNoteMenu = false; onNavigateNote("PREV_FN") })
                            DropdownMenuItem(text = { Text("Next Endnote") }, onClick = { showNextNoteMenu = false; onNavigateNote("NEXT_EN") })
                            DropdownMenuItem(text = { Text("Previous Endnote") }, onClick = { showNextNoteMenu = false; onNavigateNote("PREV_EN") })
                        }
                    }
                    RefSmallRowButton(
                        label = "Show Notes",
                        icon = Icons.Rounded.Visibility,
                        enabled = hasNotes,
                        active = state.showNotesPane
                    ) {
                        onUpdateState(state.copy(showNotesPane = !state.showNotesPane))
                    }
                }
            }
        }

        // 3. Citations & Bibliography
        RefRibbonGroup("Citations & Bibliography") {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(5.dp)) {
                Box {
                    RefBigButton(
                        label = "Insert\nCitation",
                        icon = Icons.Rounded.FormatQuote,
                        hasDropdown = true,
                        tint = Color(0xFF047857),
                        tag = "ref_insert_citation"
                    ) { showCiteMenu = true }
                    DropdownMenu(showCiteMenu, { showCiteMenu = false }) {
                        state.sources.forEach { src ->
                            DropdownMenuItem(
                                text = { Text("${src.author} (${src.year}) — ${src.title.take(24)}") },
                                onClick = { showCiteMenu = false; onInsertInTextCitation(src) }
                            )
                        }
                        if (state.sources.isNotEmpty()) HorizontalDivider()
                        DropdownMenuItem(
                            text = { Text("+ Add New Source…", fontWeight = FontWeight.SemiBold, color = WriterBlue) },
                            onClick = { showCiteMenu = false; onOpenAddSource() }
                        )
                    }
                }
                Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                    RefSmallRowButton("Manage Sources", Icons.Rounded.ManageSearch) { onOpenManageSources() }
                    Box {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(4.dp),
                            modifier = Modifier
                                .clickable { showStyleMenu = true }
                                .padding(horizontal = 2.dp, vertical = 1.dp)
                        ) {
                            Text("Style:", style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.sp), color = chrome.textMuted)
                            Surface(
                                shape = RoundedCornerShape(4.dp),
                                border = BorderStroke(1.dp, chrome.border),
                                color = MaterialTheme.colorScheme.surface
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    modifier = Modifier.padding(horizontal = 6.dp, vertical = 1.dp)
                                ) {
                                    Text(state.style.label, style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.sp, fontWeight = FontWeight.SemiBold))
                                    Icon(Icons.Rounded.KeyboardArrowDown, null, modifier = Modifier.size(12.dp))
                                }
                            }
                        }
                        DropdownMenu(showStyleMenu, { showStyleMenu = false }) {
                            ReferenceCitationStyle.entries.forEach { st ->
                                DropdownMenuItem(
                                    text = { Text(st.label) },
                                    onClick = {
                                        showStyleMenu = false
                                        onUpdateState(state.copy(style = st))
                                        onToast("Citation style set to ${st.label}")
                                    }
                                )
                            }
                        }
                    }
                    Box {
                        RefSmallRowButton("Bibliography", Icons.AutoMirrored.Rounded.MenuBook, hasDropdown = true) { showBibMenu = true }
                        DropdownMenu(showBibMenu, { showBibMenu = false }) {
                            DropdownMenuItem(text = { Text("Bibliography") }, onClick = { showBibMenu = false; onInsertBibliography("Bibliography") })
                            DropdownMenuItem(text = { Text("References") }, onClick = { showBibMenu = false; onInsertBibliography("References") })
                            DropdownMenuItem(text = { Text("Works Cited") }, onClick = { showBibMenu = false; onInsertBibliography("Works Cited") })
                        }
                    }
                }
                Box {
                    RefBigButton(
                        label = "Change\nProvider",
                        icon = Icons.Rounded.SwapHoriz,
                        hasDropdown = true,
                        tint = WriterBlue
                    ) { showProviderMenu = true }
                    DropdownMenu(showProviderMenu, { showProviderMenu = false }) {
                        ReferenceProvider.entries.forEach { p ->
                            DropdownMenuItem(
                                text = { Text(if (p == state.provider) "✓ ${p.label}" else p.label) },
                                onClick = {
                                    showProviderMenu = false
                                    onUpdateState(state.copy(provider = p))
                                    onToast("Reference provider: ${p.label}")
                                }
                            )
                        }
                    }
                }
            }
        }

        // 4. Captions
        RefRibbonGroup("Captions") {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                RefBigButton(
                    label = "Insert\nCaption",
                    icon = Icons.Rounded.Image,
                    tint = WriterBlue,
                    tag = "ref_insert_caption"
                ) { onOpenInsertCaption() }
                Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                    RefSmallRowButton("Insert Table of Figures", Icons.AutoMirrored.Rounded.ListAlt) { onInsertOrUpdateTableOfFigures() }
                    RefSmallRowButton("Update Table", Icons.Rounded.Refresh, enabled = hasTof) { onInsertOrUpdateTableOfFigures() }
                    RefSmallRowButton("Cross-reference", Icons.Rounded.Link) { onOpenCrossRef() }
                }
            }
        }

        // 5. Index
        RefRibbonGroup("Index") {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                RefBigButton(
                    label = "Mark\nEntry",
                    icon = Icons.Rounded.BookmarkAdd,
                    tint = Color(0xFF047857),
                    tag = "ref_mark_entry"
                ) { onOpenMarkIndex() }
                Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                    RefSmallRowButton("Insert Index", Icons.AutoMirrored.Rounded.ListAlt) { onInsertOrUpdateIndex() }
                    RefSmallRowButton("Update Index", Icons.Rounded.Refresh, enabled = hasIndex) { onInsertOrUpdateIndex() }
                }
            }
        }

        // 6. Table of Authorities
        RefRibbonGroup("Table of Authorities", showDivider = false) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                RefBigButton(
                    label = "Mark\nCitation",
                    icon = Icons.Rounded.Gavel,
                    tint = Color(0xFF0F766E),
                    tag = "ref_mark_authority"
                ) { onOpenMarkAuthority() }
                Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                    RefSmallRowButton("Insert Table of Authorities", Icons.AutoMirrored.Rounded.MenuBook) { onInsertOrUpdateToa() }
                    RefSmallRowButton("Update Table", Icons.Rounded.Refresh, enabled = hasToa) { onInsertOrUpdateToa() }
                }
            }
        }
    }
}

@Composable
private fun RefRibbonGroup(
    label: String,
    showDivider: Boolean = true,
    onDialogLaunch: (() -> Unit)? = null,
    content: @Composable () -> Unit
) {
    val chrome = LocalOfficeChromeColors.current
    Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.fillMaxHeight()) {
        Column(
            modifier = Modifier
                .fillMaxHeight()
                .padding(horizontal = 8.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.SpaceBetween
        ) {
            Box(modifier = Modifier.weight(1f), contentAlignment = Alignment.Center) {
                content()
            }
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                Text(
                    text = label,
                    style = MaterialTheme.typography.labelSmall.copy(fontSize = 9.sp),
                    color = chrome.textMuted,
                    maxLines = 1
                )
                if (onDialogLaunch != null) {
                    Icon(
                        imageVector = Icons.Rounded.OpenInFull,
                        contentDescription = "$label options",
                        tint = chrome.textMuted,
                        modifier = Modifier
                            .size(11.dp)
                            .clickable(onClick = onDialogLaunch)
                    )
                }
            }
        }
        if (showDivider) {
            VerticalDivider(
                color = chrome.border,
                modifier = Modifier
                    .fillMaxHeight(0.84f)
                    .padding(vertical = 4.dp)
            )
        }
    }
}

@Composable
private fun RefBigButton(
    label: String,
    icon: ImageVector,
    tint: Color = WriterBlue,
    hasDropdown: Boolean = false,
    tag: String? = null,
    onClick: () -> Unit
) {
    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center,
        modifier = Modifier
            .then(if (tag != null) Modifier.testTag(tag) else Modifier)
            .clickable(onClick = onClick)
            .padding(horizontal = 5.dp, vertical = 2.dp)
    ) {
        Icon(icon, contentDescription = label.replace("\n", " "), tint = tint, modifier = Modifier.size(21.dp))
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text(
                text = label,
                style = MaterialTheme.typography.labelSmall.copy(fontSize = 9.sp, lineHeight = 10.sp),
                textAlign = TextAlign.Center,
                maxLines = 2
            )
            if (hasDropdown) Icon(Icons.Rounded.KeyboardArrowDown, null, modifier = Modifier.size(11.dp))
        }
    }
}

@Composable
private fun RefSmallRowButton(
    label: String,
    icon: ImageVector,
    hasDropdown: Boolean = false,
    enabled: Boolean = true,
    active: Boolean = false,
    onClick: () -> Unit
) {
    val chrome = LocalOfficeChromeColors.current
    val tint = when {
        !enabled -> chrome.textMuted.copy(alpha = 0.45f)
        active -> WriterBlue
        else -> MaterialTheme.colorScheme.onSurface
    }
    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(3.dp),
        modifier = Modifier
            .background(if (active) WriterBlue.copy(alpha = 0.12f) else Color.Transparent, RoundedCornerShape(4.dp))
            .clickable(enabled = enabled, onClick = onClick)
            .padding(horizontal = 4.dp, vertical = 1.dp)
    ) {
        Icon(icon, null, tint = tint, modifier = Modifier.size(12.dp))
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.sp),
            color = tint,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
        if (hasDropdown) Icon(Icons.Rounded.KeyboardArrowDown, null, tint = tint, modifier = Modifier.size(11.dp))
    }
}

// ==================== NOTES INSPECTOR PANE ====================

@Composable
fun WriterNotesPane(
    blocks: List<WriterBlock>,
    onJumpToBlock: (String) -> Unit,
    onDeleteNote: (String) -> Unit,
    onClose: () -> Unit,
    modifier: Modifier = Modifier
) {
    val chrome = LocalOfficeChromeColors.current
    val notes = remember(blocks) {
        blocks.sortedBy { it.order }.filter {
            val t = it.text.trimStart()
            t.startsWith(WriterReferencesBuilder.FOOTNOTE_PREFIX) ||
                t.startsWith(WriterReferencesBuilder.ENDNOTE_PREFIX)
        }
    }

    Surface(
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(1.dp, chrome.border),
        modifier = modifier.fillMaxHeight()
    ) {
        Column {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 12.dp, vertical = 8.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text("Footnotes & Endnotes", style = MaterialTheme.typography.titleSmall)
                IconButton(onClick = onClose) {
                    Icon(Icons.Rounded.Close, contentDescription = "Close notes pane")
                }
            }
            HorizontalDivider(color = chrome.border)
            if (notes.isEmpty()) {
                Box(modifier = Modifier.fillMaxWidth().padding(20.dp), contentAlignment = Alignment.Center) {
                    Text(
                        "No footnotes or endnotes yet.",
                        style = MaterialTheme.typography.bodySmall,
                        color = chrome.textMuted
                    )
                }
            } else {
                LazyColumn(modifier = Modifier.weight(1f).padding(8.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    itemsIndexed(notes, key = { _, n -> n.id }) { _, note ->
                        Surface(
                            shape = RoundedCornerShape(8.dp),
                            border = BorderStroke(1.dp, chrome.border),
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable { onJumpToBlock(note.id) }
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = note.text.take(80),
                                    style = MaterialTheme.typography.bodySmall,
                                    maxLines = 2,
                                    overflow = TextOverflow.Ellipsis,
                                    modifier = Modifier.weight(1f)
                                )
                                IconButton(onClick = { onDeleteNote(note.id) }) {
                                    Icon(Icons.Rounded.DeleteOutline, contentDescription = "Delete note", tint = Color(0xFFDC2626), modifier = Modifier.size(16.dp))
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

// ==================== DIALOGS ====================

@Composable
fun FootnoteSettingsDialog(
    options: FootnoteOptions,
    onDismiss: () -> Unit,
    onApply: (FootnoteOptions) -> Unit
) {
    var location by remember { mutableStateOf(options.location) }
    var format by remember { mutableStateOf(options.numberFormat) }
    var startAt by remember { mutableIntStateOf(options.startAt) }
    var continuous by remember { mutableStateOf(options.continuous) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Footnote and Endnote Settings") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text("Location", style = MaterialTheme.typography.labelLarge)
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    listOf("Bottom of page", "Below text").forEach { loc ->
                        FilterChip(selected = location == loc, onClick = { location = loc }, label = { Text(loc) })
                    }
                }
                Text("Number format", style = MaterialTheme.typography.labelLarge)
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp), modifier = Modifier.horizontalScroll(rememberScrollState())) {
                    listOf("1, 2, 3", "i, ii, iii", "a, b, c", "*, †, ‡").forEach { fmt ->
                        FilterChip(selected = format == fmt, onClick = { format = fmt }, label = { Text(fmt) })
                    }
                }
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text("Start at: $startAt", style = MaterialTheme.typography.bodyMedium)
                    Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                        OutlinedButton(onClick = { if (startAt > 1) startAt-- }) { Text("-") }
                        OutlinedButton(onClick = { startAt++ }) { Text("+") }
                    }
                }
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text("Continuous numbering", style = MaterialTheme.typography.bodyMedium)
                    Switch(checked = continuous, onCheckedChange = { continuous = it })
                }
            }
        },
        confirmButton = {
            Button(onClick = {
                onApply(FootnoteOptions(location, format, startAt, continuous))
                onDismiss()
            }) { Text("Apply") }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Cancel") } }
    )
}

@Composable
fun AddSourceDialog(
    onDismiss: () -> Unit,
    onAdd: (ReferenceSource, Boolean) -> Unit
) {
    var type by remember { mutableStateOf("Book") }
    var author by remember { mutableStateOf("") }
    var title by remember { mutableStateOf("") }
    var year by remember { mutableStateOf("2026") }
    var publisher by remember { mutableStateOf("") }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Create Citation Source") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp), modifier = Modifier.horizontalScroll(rememberScrollState())) {
                    listOf("Book", "Journal", "Website", "Report").forEach { t ->
                        FilterChip(selected = type == t, onClick = { type = t }, label = { Text(t) })
                    }
                }
                OutlinedTextField(value = author, onValueChange = { author = it }, label = { Text("Author") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                OutlinedTextField(value = title, onValueChange = { title = it }, label = { Text("Title") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(value = year, onValueChange = { year = it }, label = { Text("Year") }, singleLine = true, modifier = Modifier.weight(0.4f))
                    OutlinedTextField(value = publisher, onValueChange = { publisher = it }, label = { Text("Publisher / Journal") }, singleLine = true, modifier = Modifier.weight(0.6f))
                }
            }
        },
        confirmButton = {
            Button(
                enabled = author.isNotBlank() && title.isNotBlank(),
                onClick = {
                    onAdd(
                        ReferenceSource(
                            type = type,
                            author = author.trim(),
                            title = title.trim(),
                            year = year.trim().ifBlank { "n.d." },
                            publisher = publisher.trim()
                        ),
                        true
                    )
                    onDismiss()
                }
            ) { Text("Save & Cite") }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Cancel") } }
    )
}

@Composable
fun ManageSourcesDialog(
    sources: List<ReferenceSource>,
    style: ReferenceCitationStyle,
    onDismiss: () -> Unit,
    onAddNew: () -> Unit,
    onCite: (ReferenceSource) -> Unit,
    onDelete: (String) -> Unit
) {
    val chrome = LocalOfficeChromeColors.current
    AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                Text("Source Manager (${sources.size})")
                TextButton(onClick = onAddNew) {
                    Icon(Icons.Rounded.Add, null, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(4.dp))
                    Text("New")
                }
            }
        },
        text = {
            if (sources.isEmpty()) {
                Text("No sources saved for this document yet. Tap New to add a citation source.", style = MaterialTheme.typography.bodySmall, color = chrome.textMuted)
            } else {
                LazyColumn(modifier = Modifier.heightIn(max = 280.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    itemsIndexed(sources, key = { _, s -> s.id }) { idx, src ->
                        Surface(shape = RoundedCornerShape(8.dp), border = BorderStroke(1.dp, chrome.border), modifier = Modifier.fillMaxWidth()) {
                            Row(
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text("${src.author} (${src.year})", style = MaterialTheme.typography.labelLarge)
                                    Text(src.formatBibliography(style, idx + 1), style = MaterialTheme.typography.bodySmall, maxLines = 2, overflow = TextOverflow.Ellipsis)
                                }
                                TextButton(onClick = { onCite(src); onDismiss() }) { Text("Cite") }
                                IconButton(onClick = { onDelete(src.id) }) {
                                    Icon(Icons.Rounded.DeleteOutline, "Delete source", tint = Color(0xFFDC2626), modifier = Modifier.size(18.dp))
                                }
                            }
                        }
                    }
                }
            }
        },
        confirmButton = { TextButton(onClick = onDismiss) { Text("Close") } }
    )
}

@Composable
fun InsertCaptionDialog(
    blocks: List<WriterBlock>,
    onDismiss: () -> Unit,
    onInsert: (String) -> Unit
) {
    var label by remember { mutableStateOf("Figure") }
    var description by remember { mutableStateOf("") }
    val nextNum = WriterReferencesBuilder.countCaptions(blocks, label) + 1

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Insert Caption") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text("Label", style = MaterialTheme.typography.labelLarge)
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    listOf("Figure", "Table", "Equation").forEach { lbl ->
                        FilterChip(selected = label == lbl, onClick = { label = lbl }, label = { Text(lbl) })
                    }
                }
                Text("Preview: $label $nextNum: ${description.ifBlank { "Description" }}", style = MaterialTheme.typography.bodySmall, color = WriterBlue)
                OutlinedTextField(
                    value = description,
                    onValueChange = { description = it },
                    label = { Text("Caption text") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
            }
        },
        confirmButton = {
            Button(onClick = {
                val text = "$label $nextNum: ${description.trim().ifBlank { "Summary" }}"
                onInsert(text)
                onDismiss()
            }) { Text("Insert") }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Cancel") } }
    )
}

@Composable
fun MarkIndexEntryDialog(
    initialText: String,
    onDismiss: () -> Unit,
    onMark: (String) -> Unit
) {
    var mainEntry by remember { mutableStateOf(initialText.take(40)) }
    var subEntry by remember { mutableStateOf("") }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Mark Index Entry") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedTextField(value = mainEntry, onValueChange = { mainEntry = it }, label = { Text("Main entry") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                OutlinedTextField(value = subEntry, onValueChange = { subEntry = it }, label = { Text("Subentry (optional)") }, singleLine = true, modifier = Modifier.fillMaxWidth())
            }
        },
        confirmButton = {
            Button(
                enabled = mainEntry.isNotBlank(),
                onClick = {
                    val combined = if (subEntry.isNotBlank()) "${mainEntry.trim()}: ${subEntry.trim()}" else mainEntry.trim()
                    onMark("${WriterReferencesBuilder.INDEX_ENTRY_PREFIX}$combined]")
                    onDismiss()
                }
            ) { Text("Mark") }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Cancel") } }
    )
}

@Composable
fun MarkAuthorityDialog(
    initialText: String,
    onDismiss: () -> Unit,
    onMark: (String) -> Unit
) {
    var citation by remember { mutableStateOf(initialText.take(60)) }
    var category by remember { mutableStateOf(AuthorityCategory.CASES) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Mark Citation (Table of Authorities)") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedTextField(value = citation, onValueChange = { citation = it }, label = { Text("Short / Long Citation") }, modifier = Modifier.fillMaxWidth())
                Text("Category", style = MaterialTheme.typography.labelLarge)
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp), modifier = Modifier.horizontalScroll(rememberScrollState())) {
                    AuthorityCategory.entries.forEach { cat ->
                        FilterChip(selected = category == cat, onClick = { category = cat }, label = { Text(cat.label) })
                    }
                }
            }
        },
        confirmButton = {
            Button(
                enabled = citation.isNotBlank(),
                onClick = {
                    onMark("${WriterReferencesBuilder.AUTHORITY_PREFIX}${category.label} | ${citation.trim()}]")
                    onDismiss()
                }
            ) { Text("Mark") }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Cancel") } }
    )
}
