package com.example.ui.writer

import android.content.Context
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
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
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.ArrowForward
import androidx.compose.material.icons.automirrored.rounded.Comment
import androidx.compose.material.icons.automirrored.rounded.MenuBook
import androidx.compose.material.icons.rounded.AccessibilityNew
import androidx.compose.material.icons.rounded.AddComment
import androidx.compose.material.icons.rounded.Cancel
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Compare
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.Draw
import androidx.compose.material.icons.rounded.EditNote
import androidx.compose.material.icons.rounded.FilterAlt
import androidx.compose.material.icons.rounded.FormatListNumbered
import androidx.compose.material.icons.rounded.GTranslate
import androidx.compose.material.icons.rounded.HideImage
import androidx.compose.material.icons.rounded.KeyboardArrowDown
import androidx.compose.material.icons.rounded.Language
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.LockOpen
import androidx.compose.material.icons.rounded.NoteAlt
import androidx.compose.material.icons.rounded.OpenInNew
import androidx.compose.material.icons.rounded.PersonOff
import androidx.compose.material.icons.rounded.RateReview
import androidx.compose.material.icons.rounded.Spellcheck
import androidx.compose.material.icons.rounded.Translate
import androidx.compose.material.icons.rounded.VerticalSplit
import androidx.compose.material.icons.rounded.VolumeUp
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Checkbox
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.RadioButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.VerticalDivider
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.BlockType
import com.example.data.DocComment
import com.example.data.WriterBlock
import com.example.ui.theme.LocalOfficeChromeColors
import com.example.ui.theme.SheetGreen
import com.example.ui.theme.WriterBlue
import org.json.JSONArray
import org.json.JSONObject
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import java.util.UUID

// ==================== REVIEW MODELS & STATE ====================

enum class ReviewMarkupMode(val label: String) {
    SIMPLE_MARKUP("Simple Markup"),
    ALL_MARKUP("All Markup"),
    NO_MARKUP("No Markup"),
    ORIGINAL("Original")
}

enum class ReviewingPaneMode(val label: String) {
    CLOSED("Closed"),
    VERTICAL("Reviewing Pane Vertical"),
    HORIZONTAL("Reviewing Pane Horizontal")
}

enum class ReviewRestrictionMode(val label: String, val desc: String) {
    NONE("No Restrictions", "Anyone can edit text, formatting, and comments"),
    READ_ONLY("Read-Only", "Prevent text edits; document opens for reading"),
    COMMENTS_ONLY("Comments Only", "Allow reviewers to add comments only"),
    TRACKED_CHANGES("Tracked Changes", "Force Track Changes on all edits")
}

enum class ReviewProofingMode(val label: String) {
    ALL("Spelling & Grammar"),
    SPELLING_ONLY("Spelling Only"),
    GRAMMAR_STYLE("Grammar & Style")
}

data class WriterReviewState(
    val markupMode: ReviewMarkupMode = ReviewMarkupMode.ALL_MARKUP,
    val showCommentsMarkup: Boolean = true,
    val showInkMarkup: Boolean = true,
    val showInsertionsDeletions: Boolean = true,
    val showFormattingMarkup: Boolean = true,
    val filterCommentsOnly: Boolean = false,
    val reviewingPaneMode: ReviewingPaneMode = ReviewingPaneMode.CLOSED,
    val proofingLanguage: String = "English (United States)",
    val trackForEveryone: Boolean = false,
    val trackingLocked: Boolean = false,
    val blockAuthors: Boolean = false,
    val hideInk: Boolean = false,
    val restrictMode: ReviewRestrictionMode = ReviewRestrictionMode.NONE,
    val restrictPin: String = "",
    val commentDisplayMode: String = "Contextual",
    val commentCursor: Int = 0,
    val changeCursor: Int = 0,
    val isReadingAloud: Boolean = false
)

data class LinkedNoteEntry(
    val id: String = UUID.randomUUID().toString().take(8),
    val title: String,
    val content: String,
    val timestamp: String = SimpleDateFormat("MMM d, HH:mm", Locale.US).format(Date())
)

object LinkedNotesStore {
    private const val PREFS = "cam_office_linked_notes"

    fun load(context: Context, docId: String): List<LinkedNoteEntry> {
        val raw = context.getSharedPreferences(PREFS, Context.MODE_PRIVATE).getString("notes_$docId", null)
            ?: return emptyList()
        return runCatching {
            val arr = JSONArray(raw)
            (0 until arr.length()).map { i ->
                val obj = arr.getJSONObject(i)
                LinkedNoteEntry(
                    id = obj.optString("id"),
                    title = obj.optString("title"),
                    content = obj.optString("content"),
                    timestamp = obj.optString("timestamp")
                )
            }
        }.getOrDefault(emptyList())
    }

    fun save(context: Context, docId: String, notes: List<LinkedNoteEntry>) {
        val arr = JSONArray()
        notes.forEach { n ->
            arr.put(JSONObject().apply {
                put("id", n.id)
                put("title", n.title)
                put("content", n.content)
                put("timestamp", n.timestamp)
            })
        }
        context.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
            .edit().putString("notes_$docId", arr.toString()).apply()
    }
}

// ==================== REVIEW ANALYSIS ENGINES ====================

data class ProofingFinding(
    val blockId: String,
    val kind: String,
    val issue: String,
    val snippet: String,
    val badWord: String = "",
    val suggestion: String = ""
)

data class AccessibilityFinding(
    val blockId: String?,
    val severity: String,
    val title: String,
    val tip: String
)

data class DefinedTermItem(
    val blockId: String,
    val term: String,
    val contextSnippet: String
)

data class DiffRow(
    val kind: String, // "SAME", "ADD", "DEL"
    val line: String
)

object ReviewEngines {
    private val spellingFixes = mapOf(
        "teh" to "the",
        "recieve" to "receive",
        "seperate" to "separate",
        "occured" to "occurred",
        "definately" to "definitely",
        "untill" to "until",
        "wich" to "which",
        "accomodate" to "accommodate",
        "enviroment" to "environment",
        "goverment" to "government",
        "managment" to "management",
        "succesful" to "successful",
        "wierd" to "weird",
        "acheive" to "achieve",
        "calender" to "calendar",
        "adress" to "address",
        "tommorow" to "tomorrow",
        "begining" to "beginning",
        "responsable" to "responsible",
        "neccessary" to "necessary",
        "documnet" to "document",
        "imporant" to "important",
        "bussiness" to "business",
        "persistant" to "persistent"
    )

    private val thesaurus = mapOf(
        "good" to listOf("effective", "strong", "reliable", "favorable", "solid", "commendable"),
        "bad" to listOf("poor", "weak", "adverse", "unfavorable", "substandard"),
        "big" to listOf("substantial", "major", "extensive", "significant", "large-scale"),
        "small" to listOf("compact", "modest", "concise", "minor", "streamlined"),
        "fast" to listOf("rapid", "swift", "efficient", "prompt", "expedited"),
        "important" to listOf("critical", "essential", "vital", "key", "pivotal", "notable"),
        "show" to listOf("demonstrate", "present", "illustrate", "display", "highlight"),
        "make" to listOf("create", "produce", "develop", "build", "prepare"),
        "use" to listOf("apply", "utilize", "employ", "adopt", "leverage"),
        "help" to listOf("assist", "support", "facilitate", "enable", "guide"),
        "report" to listOf("summary", "brief", "document", "analysis", "update"),
        "plan" to listOf("strategy", "roadmap", "proposal", "blueprint", "schedule"),
        "team" to listOf("group", "unit", "department", "crew", "staff"),
        "change" to listOf("revise", "update", "adjust", "modify", "refine"),
        "start" to listOf("begin", "launch", "initiate", "commence", "establish"),
        "end" to listOf("conclude", "complete", "finalize", "finish", "wrap up"),
        "need" to listOf("require", "request", "call for", "depend on"),
        "new" to listOf("recent", "updated", "fresh", "modern", "latest"),
        "clear" to listOf("concise", "transparent", "explicit", "evident", "straightforward"),
        "work" to listOf("operate", "collaborate", "execute", "perform", "function"),
        "issue" to listOf("challenge", "concern", "matter", "obstacle", "problem"),
        "review" to listOf("evaluate", "inspect", "assess", "examine", "audit")
    )

    private val officeGlossary: Map<String, Map<String, String>> = mapOf(
        "Khmer (ខ្មែរ)" to mapOf(
            "hello" to "សួស្តី",
            "welcome" to "សូមស្វាគមន៍",
            "thank you" to "សូមអរគុណ",
            "document" to "ឯកសារ",
            "report" to "របាយការណ៍",
            "office" to "ការិយាល័យ",
            "meeting" to "កិច្ចប្រជុំ",
            "project" to "គម្រោង",
            "summary" to "សេចក្តីសង្ខេប",
            "approved" to "បានអនុម័ត",
            "date" to "កាលបរិច្ឆេទ",
            "name" to "ឈ្មោះ",
            "page" to "ទំព័រ",
            "cambodia" to "កម្ពុជា",
            "angkor" to "អង្គរ"
        ),
        "French" to mapOf(
            "hello" to "bonjour",
            "welcome" to "bienvenue",
            "thank you" to "merci",
            "document" to "document",
            "report" to "rapport",
            "office" to "bureau",
            "meeting" to "réunion",
            "project" to "projet",
            "summary" to "résumé",
            "approved" to "approuvé",
            "date" to "date",
            "name" to "nom",
            "page" to "page"
        ),
        "Chinese (中文)" to mapOf(
            "hello" to "你好",
            "welcome" to "欢迎",
            "thank you" to "谢谢",
            "document" to "文档",
            "report" to "报告",
            "office" to "办公室",
            "meeting" to "会议",
            "project" to "项目",
            "summary" to "摘要",
            "approved" to "已批准",
            "date" to "日期",
            "name" to "姓名",
            "page" to "页"
        ),
        "Spanish" to mapOf(
            "hello" to "hola",
            "welcome" to "bienvenido",
            "thank you" to "gracias",
            "document" to "documento",
            "report" to "informe",
            "office" to "oficina",
            "meeting" to "reunión",
            "project" to "proyecto",
            "summary" to "resumen",
            "approved" to "aprobado",
            "date" to "fecha",
            "name" to "nombre",
            "page" to "página"
        ),
        "Japanese (日本語)" to mapOf(
            "hello" to "こんにちは",
            "welcome" to "ようこそ",
            "thank you" to "ありがとう",
            "document" to "文書",
            "report" to "レポート",
            "office" to "オフィス",
            "meeting" to "会議",
            "project" to "プロジェクト",
            "summary" to "概要",
            "approved" to "承認済み",
            "date" to "日付",
            "name" to "名前",
            "page" to "ページ"
        )
    )

    val supportedLanguages = listOf(
        "English (United States)",
        "English (United Kingdom)",
        "Khmer (Cambodia) — ភាសាខ្មែរ",
        "French (France)",
        "Chinese (Simplified)",
        "Spanish (International)",
        "Japanese (Japan)",
        "Thai (Thailand)",
        "Vietnamese (Vietnam)"
    )

    val translateTargets = officeGlossary.keys.toList()

    fun runSpellingAndGrammar(blocks: List<WriterBlock>, mode: ReviewProofingMode): List<ProofingFinding> {
        val findings = mutableListOf<ProofingFinding>()
        val doubleWordRegex = Regex("\\b([A-Za-z]+)\\s+\\1\\b", RegexOption.IGNORE_CASE)
        val wordRegex = Regex("\\b[A-Za-z]+\\b")
        blocks.forEach { block ->
            if (RichBlockCodec.isRichMarker(block.text) || block.type == BlockType.DIVIDER) return@forEach
            val text = block.text
            if (text.isBlank()) return@forEach

            if (mode == ReviewProofingMode.ALL || mode == ReviewProofingMode.SPELLING_ONLY) {
                wordRegex.findAll(text).forEach { m ->
                    val w = m.value
                    val fix = spellingFixes[w.lowercase()]
                    if (fix != null) {
                        val cased = if (w.first().isUpperCase()) fix.replaceFirstChar { it.uppercase() } else fix
                        findings += ProofingFinding(
                            blockId = block.id,
                            kind = "Spelling",
                            issue = "Possible misspelling: \"$w\" → \"$cased\"",
                            snippet = text.take(80),
                            badWord = w,
                            suggestion = cased
                        )
                    }
                }
            }

            if (mode == ReviewProofingMode.ALL || mode == ReviewProofingMode.GRAMMAR_STYLE) {
                doubleWordRegex.find(text)?.let { m ->
                    findings += ProofingFinding(
                        blockId = block.id,
                        kind = "Grammar",
                        issue = "Repeated word: \"${m.value}\"",
                        snippet = text.take(80),
                        badWord = m.value,
                        suggestion = m.groupValues[1]
                    )
                }
                if (text.contains("  ")) {
                    findings += ProofingFinding(
                        blockId = block.id,
                        kind = "Style",
                        issue = "Multiple consecutive spaces detected",
                        snippet = text.take(80),
                        badWord = "  ",
                        suggestion = " "
                    )
                }
                if (block.type == BlockType.PARAGRAPH && text.trim().length > 25 &&
                    text.trim().last() !in listOf('.', '!', '?', ':', ';', '"', ')', '។')
                ) {
                    findings += ProofingFinding(
                        blockId = block.id,
                        kind = "Grammar",
                        issue = "Sentence may be missing end punctuation",
                        snippet = text.take(80),
                        badWord = text.trimEnd(),
                        suggestion = text.trimEnd() + "."
                    )
                }
                val trimmed = text.trim()
                if (block.type == BlockType.PARAGRAPH && trimmed.firstOrNull()?.isLowerCase() == true) {
                    findings += ProofingFinding(
                        blockId = block.id,
                        kind = "Style",
                        issue = "Paragraph starts with a lowercase letter",
                        snippet = trimmed.take(80)
                    )
                }
            }
        }
        return findings
    }

    fun lookupSynonyms(word: String): List<String> {
        val clean = word.trim().lowercase().replace(Regex("[^a-z]"), "")
        if (clean.isBlank()) return emptyList()
        thesaurus[clean]?.let { return it }
        // Reverse lookup: find any key whose list contains the word
        thesaurus.entries.firstOrNull { (_, vals) -> clean in vals }?.let { (key, vals) ->
            return (listOf(key) + vals.filterNot { it == clean }).distinct()
        }
        return emptyList()
    }

    fun translateTextOffline(text: String, targetLang: String): String {
        val dict = officeGlossary[targetLang] ?: return text
        var output = text
        dict.entries.sortedByDescending { it.key.length }.forEach { (en, tr) ->
            output = Regex("\\b${Regex.escape(en)}\\b", RegexOption.IGNORE_CASE).replace(output, tr)
        }
        return output
    }

    fun runAccessibilityCheck(blocks: List<WriterBlock>, docTitle: String): List<AccessibilityFinding> {
        val findings = mutableListOf<AccessibilityFinding>()
        if (docTitle.isBlank() || docTitle.equals("Untitled", true)) {
            findings += AccessibilityFinding(null, "Warning", "Generic document title", "Give the document a descriptive title so screen readers identify it clearly.")
        }
        val hasHeading = blocks.any { it.type in listOf(BlockType.TITLE, BlockType.H1, BlockType.H2) }
        if (blocks.isNotEmpty() && !hasHeading) {
            findings += AccessibilityFinding(null, "Error", "Missing heading structure", "Add a Title or Heading 1 so readers can navigate using the document outline.")
        }
        blocks.forEachIndexed { idx, b ->
            if (b.text.startsWith("[[PIC|") && b.text.removePrefix("[[").removeSuffix("]]").split("|").getOrNull(2).isNullOrBlank()) {
                findings += AccessibilityFinding(b.id, "Error", "Missing alternative text on image", "Add a caption or description to Image at block #${idx + 1}.")
            } else if (!RichBlockCodec.isRichMarker(b.text) && b.type == BlockType.PARAGRAPH) {
                val words = b.text.trim().split(Regex("\\s+")).filter { it.isNotBlank() }.size
                if (words > 90) {
                    findings += AccessibilityFinding(b.id, "Tip", "Long paragraph ($words words)", "Consider splitting into shorter paragraphs or bullet points for readability.")
                }
                if (b.fontSize in 1L..9L) {
                    findings += AccessibilityFinding(b.id, "Warning", "Small text size (${b.fontSize}pt)", "Use at least 11pt body text for comfortable tablet reading.")
                }
                if (b.text.length >= 20 && b.text == b.text.uppercase() && b.text.any { it.isLetter() }) {
                    findings += AccessibilityFinding(b.id, "Tip", "Block written in ALL CAPS", "Sentence case is easier to scan and read aloud cleanly.")
                }
            }
        }
        return findings
    }

    fun extractDefinedTerms(blocks: List<WriterBlock>): List<DefinedTermItem> {
        val out = mutableListOf<DefinedTermItem>()
        val seen = mutableSetOf<String>()
        val defRegex = Regex("[\"“]([A-Za-z][A-Za-z0-9\\s-]{1,28})[\"”]|\\b([A-Za-z][A-Za-z0-9\\s-]{2,24})\\s+(?:means|is defined as|refers to)\\b")
        val acronymRegex = Regex("\\b[A-Z]{2,6}\\b")
        blocks.forEach { b ->
            if (RichBlockCodec.isRichMarker(b.text) || b.text.isBlank()) return@forEach
            defRegex.findAll(b.text).forEach { m ->
                val term = (m.groupValues[1].ifBlank { m.groupValues[2] }).trim()
                if (term.length >= 2 && seen.add(term.lowercase())) {
                    out += DefinedTermItem(b.id, term, b.text.take(90))
                }
            }
            acronymRegex.findAll(b.text).forEach { m ->
                val acr = m.value
                if (acr !in setOf("THE", "AND", "FOR", "PDF", "NOT", "YES") && seen.add(acr.lowercase())) {
                    out += DefinedTermItem(b.id, acr, b.text.take(90))
                }
            }
        }
        return out
    }

    fun diffLines(originalText: String, currentText: String): List<DiffRow> {
        val oldLines = originalText.lines().map { it.trimEnd() }
        val newLines = currentText.lines().map { it.trimEnd() }
        val maxLen = maxOf(oldLines.size, newLines.size)
        val rows = mutableListOf<DiffRow>()
        for (i in 0 until maxLen) {
            val o = oldLines.getOrNull(i)
            val n = newLines.getOrNull(i)
            when {
                o == n && o != null -> rows += DiffRow("SAME", o)
                o == null && n != null -> rows += DiffRow("ADD", n)
                o != null && n == null -> rows += DiffRow("DEL", o)
                o != null && n != null -> {
                    rows += DiffRow("DEL", o)
                    rows += DiffRow("ADD", n)
                }
            }
        }
        return rows
    }
}

// ==================== REVIEW RIBBON UI ====================

@Composable
fun WriterReviewRibbon(
    state: WriterReviewState,
    trackChanges: Boolean,
    showCommentsPane: Boolean,
    commentsCount: Int,
    onUpdateState: (WriterReviewState) -> Unit,
    onOpenEditor: () -> Unit,
    onOpenSpellingGrammar: (ReviewProofingMode) -> Unit,
    onOpenThesaurus: () -> Unit,
    onOpenWordCount: () -> Unit,
    onReadAloud: () -> Unit,
    onCheckAccessibility: () -> Unit,
    onOpenTranslate: (Boolean) -> Unit,
    onOpenLanguage: () -> Unit,
    onNewComment: () -> Unit,
    onDeleteComment: (Boolean) -> Unit,
    onNavigateComment: (Int) -> Unit,
    onToggleCommentsPane: () -> Unit,
    onOpenMarkupOptions: () -> Unit,
    onToggleTrackChanges: () -> Unit,
    onAcceptChange: (String) -> Unit,
    onRejectChange: (String) -> Unit,
    onNavigateChange: (Int) -> Unit,
    onOpenCompare: () -> Unit,
    onOpenRestrictEditing: () -> Unit,
    onDeleteAllInk: () -> Unit,
    onOpenDefinedTerms: () -> Unit,
    onOpenLinkedNotes: () -> Unit,
    onToast: (String) -> Unit
) {
    val chrome = LocalOfficeChromeColors.current
    var showSpellingMenu by remember { mutableStateOf(false) }
    var showAccessMenu by remember { mutableStateOf(false) }
    var showTranslateMenu by remember { mutableStateOf(false) }
    var showLangMenu by remember { mutableStateOf(false) }
    var showDelCommentMenu by remember { mutableStateOf(false) }
    var showCommentsViewMenu by remember { mutableStateOf(false) }
    var showFilterMarkupMenu by remember { mutableStateOf(false) }
    var showMarkupModeMenu by remember { mutableStateOf(false) }
    var showShowMarkupMenu by remember { mutableStateOf(false) }
    var showReviewingPaneMenu by remember { mutableStateOf(false) }
    var showTrackMenu by remember { mutableStateOf(false) }
    var showAcceptMenu by remember { mutableStateOf(false) }
    var showRejectMenu by remember { mutableStateOf(false) }
    var showCompareMenu by remember { mutableStateOf(false) }
    var showBlockAuthorsMenu by remember { mutableStateOf(false) }
    var showHideInkMenu by remember { mutableStateOf(false) }

    val hasComments = commentsCount > 0

    Row(
        modifier = Modifier.fillMaxHeight(),
        verticalAlignment = Alignment.CenterVertically
    ) {
        // 1. PROOFING
        ReviewGroup("Proofing") {
            Row(horizontalArrangement = Arrangement.spacedBy(2.dp), verticalAlignment = Alignment.CenterVertically) {
                ReviewBigBtn("Editor", Icons.Rounded.Spellcheck, WriterBlue, tag = "rev_editor", onClick = onOpenEditor)
                Box {
                    ReviewBigBtn(
                        "Spelling and\nGrammar ▾",
                        Icons.Rounded.Spellcheck,
                        Color(0xFF059669),
                        tag = "rev_spelling"
                    ) { showSpellingMenu = true }
                    DropdownMenu(showSpellingMenu, { showSpellingMenu = false }) {
                        ReviewProofingMode.entries.forEach { m ->
                            DropdownMenuItem(
                                text = { Text("Check: ${m.label}") },
                                onClick = { showSpellingMenu = false; onOpenSpellingGrammar(m) }
                            )
                        }
                    }
                }
                ReviewBigBtn("Thesaurus", Icons.AutoMirrored.Rounded.MenuBook, Color(0xFFB45309), tag = "rev_thesaurus", onClick = onOpenThesaurus)
                ReviewBigBtn("Word\nCount", Icons.Rounded.FormatListNumbered, WriterBlue, tag = "rev_word_count", onClick = onOpenWordCount)
            }
        }

        // 2. SPEECH
        ReviewGroup("Speech") {
            ReviewBigBtn(
                label = if (state.isReadingAloud) "Stop\nReading" else "Read\nAloud",
                icon = Icons.Rounded.VolumeUp,
                tint = if (state.isReadingAloud) Color(0xFFDC2626) else WriterBlue,
                active = state.isReadingAloud,
                tag = "rev_read_aloud",
                onClick = onReadAloud
            )
        }

        // 3. ACCESSIBILITY
        ReviewGroup("Accessibility") {
            Box {
                ReviewBigBtn(
                    "Check\nAccessibility ▾",
                    Icons.Rounded.AccessibilityNew,
                    WriterBlue,
                    tag = "rev_accessibility"
                ) { showAccessMenu = true }
                DropdownMenu(showAccessMenu, { showAccessMenu = false }) {
                    DropdownMenuItem(
                        text = { Text("Check Accessibility") },
                        onClick = { showAccessMenu = false; onCheckAccessibility() }
                    )
                    DropdownMenuItem(
                        text = { Text("Accessibility Tips: Use Heading 1 & Alt Text") },
                        onClick = { showAccessMenu = false; onToast("Tip: Use Heading styles and descriptive image captions.") }
                    )
                }
            }
        }

        // 4. LANGUAGE
        ReviewGroup("Language") {
            Row(horizontalArrangement = Arrangement.spacedBy(2.dp), verticalAlignment = Alignment.CenterVertically) {
                Box {
                    ReviewBigBtn("Translate ▾", Icons.Rounded.GTranslate, Color(0xFF0284C7), tag = "rev_translate") {
                        showTranslateMenu = true
                    }
                    DropdownMenu(showTranslateMenu, { showTranslateMenu = false }) {
                        DropdownMenuItem(
                            text = { Text("Translate Selection") },
                            onClick = { showTranslateMenu = false; onOpenTranslate(true) }
                        )
                        DropdownMenuItem(
                            text = { Text("Translate Document") },
                            onClick = { showTranslateMenu = false; onOpenTranslate(false) }
                        )
                    }
                }
                Box {
                    ReviewBigBtn("Language ▾", Icons.Rounded.Translate, Color(0xFF1D4ED8), tag = "rev_language") {
                        showLangMenu = true
                    }
                    DropdownMenu(showLangMenu, { showLangMenu = false }) {
                        DropdownMenuItem(
                            text = { Text("Set Proofing Language…") },
                            onClick = { showLangMenu = false; onOpenLanguage() }
                        )
                        DropdownMenuItem(
                            text = { Text("Current: ${state.proofingLanguage}") },
                            onClick = { showLangMenu = false; onOpenLanguage() }
                        )
                    }
                }
            }
        }

        // 5. COMMENTS
        ReviewGroup("Comments") {
            Row(horizontalArrangement = Arrangement.spacedBy(2.dp), verticalAlignment = Alignment.CenterVertically) {
                ReviewBigBtn("New\nComment", Icons.Rounded.AddComment, Color(0xFF16A34A), tag = "rev_new_comment", onClick = onNewComment)
                Box {
                    ReviewBigBtn("Delete ▾", Icons.Rounded.DeleteOutline, Color(0xFFDC2626), enabled = hasComments, tag = "rev_del_comment") {
                        showDelCommentMenu = true
                    }
                    DropdownMenu(showDelCommentMenu, { showDelCommentMenu = false }) {
                        DropdownMenuItem(
                            text = { Text("Delete Current Comment") },
                            onClick = { showDelCommentMenu = false; onDeleteComment(false) }
                        )
                        DropdownMenuItem(
                            text = { Text("Delete All Comments in Document") },
                            onClick = { showDelCommentMenu = false; onDeleteComment(true) }
                        )
                    }
                }
                ReviewBigBtn("Previous", Icons.AutoMirrored.Rounded.ArrowBack, chrome.textMuted, enabled = hasComments, tag = "rev_prev_comment") {
                    onNavigateComment(-1)
                }
                ReviewBigBtn("Next", Icons.AutoMirrored.Rounded.ArrowForward, chrome.textMuted, enabled = hasComments, tag = "rev_next_comment") {
                    onNavigateComment(1)
                }
                Box {
                    ReviewBigBtn(
                        "Show\nComments ▾",
                        Icons.AutoMirrored.Rounded.Comment,
                        if (showCommentsPane) WriterBlue else chrome.textMuted,
                        active = showCommentsPane,
                        tag = "rev_show_comments"
                    ) { showCommentsViewMenu = true }
                    DropdownMenu(showCommentsViewMenu, { showCommentsViewMenu = false }) {
                        DropdownMenuItem(
                            text = { Text(if (showCommentsPane) "Hide Comments Pane" else "Show Comments Pane") },
                            onClick = { showCommentsViewMenu = false; onToggleCommentsPane() }
                        )
                        listOf("Contextual", "List").forEach { mode ->
                            DropdownMenuItem(
                                text = { Text(if (state.commentDisplayMode == mode) "✓ $mode View" else "   $mode View") },
                                onClick = {
                                    showCommentsViewMenu = false
                                    onUpdateState(state.copy(commentDisplayMode = mode))
                                    if (!showCommentsPane) onToggleCommentsPane()
                                }
                            )
                        }
                    }
                }
            }
        }

        // 6. MARKUP (with corner launcher)
        ReviewGroup("Markup", onLauncher = onOpenMarkupOptions) {
            Row(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalAlignment = Alignment.CenterVertically) {
                Box {
                    ReviewBigBtn(
                        "Filter All\nMarkup ▾",
                        Icons.Rounded.FilterAlt,
                        if (state.filterCommentsOnly) WriterBlue else chrome.textMuted,
                        active = state.filterCommentsOnly,
                        tag = "rev_filter_markup"
                    ) { showFilterMarkupMenu = true }
                    DropdownMenu(showFilterMarkupMenu, { showFilterMarkupMenu = false }) {
                        DropdownMenuItem(
                            text = { Text(if (state.filterCommentsOnly) "✓ Filter: Comments Only" else "Filter: Comments Only") },
                            onClick = {
                                showFilterMarkupMenu = false
                                onUpdateState(state.copy(filterCommentsOnly = !state.filterCommentsOnly))
                                onToast(if (!state.filterCommentsOnly) "Filtering markup to comments" else "Showing all markup")
                            }
                        )
                        DropdownMenuItem(
                            text = { Text("Reset Markup Filters") },
                            onClick = {
                                showFilterMarkupMenu = false
                                onUpdateState(state.copy(
                                    filterCommentsOnly = false,
                                    showCommentsMarkup = true,
                                    showInkMarkup = true,
                                    showInsertionsDeletions = true,
                                    showFormattingMarkup = true
                                ))
                                onToast("Markup filters reset")
                            }
                        )
                    }
                }

                Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                    Box {
                        Row(
                            modifier = Modifier
                                .width(120.dp)
                                .height(22.dp)
                                .clip(RoundedCornerShape(4.dp))
                                .background(MaterialTheme.colorScheme.surface)
                                .border(1.dp, chrome.border, RoundedCornerShape(4.dp))
                                .clickable { showMarkupModeMenu = true }
                                .padding(horizontal = 6.dp)
                                .testTag("rev_markup_mode"),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Text(state.markupMode.label, fontSize = 10.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
                            Icon(Icons.Rounded.KeyboardArrowDown, null, modifier = Modifier.size(12.dp))
                        }
                        DropdownMenu(showMarkupModeMenu, { showMarkupModeMenu = false }) {
                            ReviewMarkupMode.entries.forEach { m ->
                                DropdownMenuItem(
                                    text = { Text(if (state.markupMode == m) "✓ ${m.label}" else "   ${m.label}") },
                                    onClick = {
                                        showMarkupModeMenu = false
                                        onUpdateState(state.copy(markupMode = m))
                                        onToast("Display: ${m.label}")
                                    }
                                )
                            }
                        }
                    }
                    Box {
                        ReviewMiniRow("Show Markup ▾", Icons.Rounded.RateReview) { showShowMarkupMenu = true }
                        DropdownMenu(showShowMarkupMenu, { showShowMarkupMenu = false }) {
                            DropdownMenuItem(
                                text = { Text(if (state.showCommentsMarkup) "✓ Comments" else "   Comments") },
                                onClick = { showShowMarkupMenu = false; onUpdateState(state.copy(showCommentsMarkup = !state.showCommentsMarkup)) }
                            )
                            DropdownMenuItem(
                                text = { Text(if (state.showInkMarkup) "✓ Ink" else "   Ink") },
                                onClick = { showShowMarkupMenu = false; onUpdateState(state.copy(showInkMarkup = !state.showInkMarkup, hideInk = state.showInkMarkup)) }
                            )
                            DropdownMenuItem(
                                text = { Text(if (state.showInsertionsDeletions) "✓ Insertions and Deletions" else "   Insertions and Deletions") },
                                onClick = { showShowMarkupMenu = false; onUpdateState(state.copy(showInsertionsDeletions = !state.showInsertionsDeletions)) }
                            )
                            DropdownMenuItem(
                                text = { Text(if (state.showFormattingMarkup) "✓ Formatting" else "   Formatting") },
                                onClick = { showShowMarkupMenu = false; onUpdateState(state.copy(showFormattingMarkup = !state.showFormattingMarkup)) }
                            )
                        }
                    }
                    Box {
                        ReviewMiniRow(
                            "Reviewing Pane ▾",
                            Icons.Rounded.VerticalSplit,
                            active = state.reviewingPaneMode != ReviewingPaneMode.CLOSED
                        ) { showReviewingPaneMenu = true }
                        DropdownMenu(showReviewingPaneMenu, { showReviewingPaneMenu = false }) {
                            ReviewingPaneMode.entries.forEach { pm ->
                                DropdownMenuItem(
                                    text = { Text(if (state.reviewingPaneMode == pm) "✓ ${pm.label}" else "   ${pm.label}") },
                                    onClick = {
                                        showReviewingPaneMenu = false
                                        onUpdateState(state.copy(reviewingPaneMode = pm))
                                    }
                                )
                            }
                        }
                    }
                }
            }
        }

        // 7. TRACKING
        ReviewGroup("Tracking") {
            Row(horizontalArrangement = Arrangement.spacedBy(2.dp), verticalAlignment = Alignment.CenterVertically) {
                Box {
                    ReviewBigBtn(
                        if (trackChanges) "Track\nChanges ON" else "Track\nChanges ▾",
                        Icons.Rounded.EditNote,
                        if (trackChanges) Color(0xFFDC2626) else WriterBlue,
                        active = trackChanges,
                        tag = "rev_track_changes"
                    ) { showTrackMenu = true }
                    DropdownMenu(showTrackMenu, { showTrackMenu = false }) {
                        DropdownMenuItem(
                            text = { Text(if (trackChanges) "✓ Track Changes (On)" else "Track Changes (Off)") },
                            onClick = { showTrackMenu = false; onToggleTrackChanges() }
                        )
                        DropdownMenuItem(
                            text = { Text(if (state.trackForEveryone) "✓ For Everyone" else "For Everyone") },
                            onClick = {
                                showTrackMenu = false
                                onUpdateState(state.copy(trackForEveryone = !state.trackForEveryone))
                                if (!trackChanges) onToggleTrackChanges()
                                onToast("Tracking mode: ${if (!state.trackForEveryone) "For Everyone" else "Just Mine"}")
                            }
                        )
                        DropdownMenuItem(
                            text = { Text(if (state.trackingLocked) "Unlock Tracking" else "Lock Tracking") },
                            onClick = {
                                showTrackMenu = false
                                onUpdateState(state.copy(trackingLocked = !state.trackingLocked))
                                onToast(if (!state.trackingLocked) "Tracking locked" else "Tracking unlocked")
                            }
                        )
                    }
                }
                Box {
                    ReviewBigBtn("Accept ▾", Icons.Rounded.CheckCircle, SheetGreen, tag = "rev_accept") { showAcceptMenu = true }
                    DropdownMenu(showAcceptMenu, { showAcceptMenu = false }) {
                        DropdownMenuItem(text = { Text("Accept and Move to Next") }, onClick = { showAcceptMenu = false; onAcceptChange("NEXT") })
                        DropdownMenuItem(text = { Text("Accept This Change") }, onClick = { showAcceptMenu = false; onAcceptChange("CURRENT") })
                        DropdownMenuItem(text = { Text("Accept All Changes") }, onClick = { showAcceptMenu = false; onAcceptChange("ALL") })
                        DropdownMenuItem(text = { Text("Accept All and Stop Tracking") }, onClick = { showAcceptMenu = false; onAcceptChange("ALL_STOP") })
                    }
                }
                Box {
                    ReviewBigBtn("Reject ▾", Icons.Rounded.Cancel, Color(0xFFDC2626), tag = "rev_reject") { showRejectMenu = true }
                    DropdownMenu(showRejectMenu, { showRejectMenu = false }) {
                        DropdownMenuItem(text = { Text("Reject and Move to Next") }, onClick = { showRejectMenu = false; onRejectChange("NEXT") })
                        DropdownMenuItem(text = { Text("Reject This Change") }, onClick = { showRejectMenu = false; onRejectChange("CURRENT") })
                        DropdownMenuItem(text = { Text("Reject All Changes") }, onClick = { showRejectMenu = false; onRejectChange("ALL") })
                        DropdownMenuItem(text = { Text("Reject All and Stop Tracking") }, onClick = { showRejectMenu = false; onRejectChange("ALL_STOP") })
                    }
                }
                Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    ReviewMiniRow("Previous", Icons.AutoMirrored.Rounded.ArrowBack) { onNavigateChange(-1) }
                    ReviewMiniRow("Next", Icons.AutoMirrored.Rounded.ArrowForward) { onNavigateChange(1) }
                }
            }
        }

        // 8. COMPARE
        ReviewGroup("Compare") {
            Box {
                ReviewBigBtn("Compare ▾", Icons.Rounded.Compare, WriterBlue, tag = "rev_compare") { showCompareMenu = true }
                DropdownMenu(showCompareMenu, { showCompareMenu = false }) {
                    DropdownMenuItem(text = { Text("Compare Documents…") }, onClick = { showCompareMenu = false; onOpenCompare() })
                    DropdownMenuItem(text = { Text("Combine Revisions…") }, onClick = { showCompareMenu = false; onOpenCompare() })
                }
            }
        }

        // 9. PROTECT
        ReviewGroup("Protect") {
            Row(horizontalArrangement = Arrangement.spacedBy(2.dp), verticalAlignment = Alignment.CenterVertically) {
                Box {
                    ReviewBigBtn(
                        "Block\nAuthors ▾",
                        Icons.Rounded.PersonOff,
                        if (state.blockAuthors) Color(0xFFD97706) else chrome.textMuted,
                        active = state.blockAuthors,
                        tag = "rev_block_authors"
                    ) { showBlockAuthorsMenu = true }
                    DropdownMenu(showBlockAuthorsMenu, { showBlockAuthorsMenu = false }) {
                        DropdownMenuItem(
                            text = { Text(if (state.blockAuthors) "Unblock Authors" else "Block Authors on Selected Area") },
                            onClick = {
                                showBlockAuthorsMenu = false
                                onUpdateState(state.copy(blockAuthors = !state.blockAuthors))
                                onToast(if (!state.blockAuthors) "Selected area locked from other authors" else "Author block removed")
                            }
                        )
                    }
                }
                ReviewBigBtn(
                    "Restrict\nEditing",
                    if (state.restrictMode == ReviewRestrictionMode.NONE) Icons.Rounded.LockOpen else Icons.Rounded.Lock,
                    if (state.restrictMode == ReviewRestrictionMode.NONE) Color(0xFFD97706) else Color(0xFFDC2626),
                    active = state.restrictMode != ReviewRestrictionMode.NONE,
                    tag = "rev_restrict_editing",
                    onClick = onOpenRestrictEditing
                )
            }
        }

        // 10. INK
        ReviewGroup("Ink") {
            Box {
                ReviewBigBtn(
                    if (state.hideInk) "Show\nInk ▾" else "Hide\nInk ▾",
                    Icons.Rounded.HideImage,
                    if (state.hideInk) WriterBlue else Color(0xFFDC2626),
                    active = state.hideInk,
                    tag = "rev_hide_ink"
                ) { showHideInkMenu = true }
                DropdownMenu(showHideInkMenu, { showHideInkMenu = false }) {
                    DropdownMenuItem(
                        text = { Text(if (state.hideInk) "Show Ink Markings" else "Hide Ink Markings") },
                        onClick = {
                            showHideInkMenu = false
                            val next = !state.hideInk
                            onUpdateState(state.copy(hideInk = next, showInkMarkup = !next))
                            onToast(if (next) "Ink hidden" else "Ink visible")
                        }
                    )
                    DropdownMenuItem(
                        text = { Text("Delete All Ink in Document") },
                        onClick = { showHideInkMenu = false; onDeleteAllInk() }
                    )
                }
            }
        }

        // 11. DEFINITIONS
        ReviewGroup("Definitions") {
            ReviewBigBtn("Show Defined\nTerms", Icons.Rounded.Draw, WriterBlue, tag = "rev_defined_terms", onClick = onOpenDefinedTerms)
        }

        // 12. ONENOTE
        ReviewGroup("OneNote", showDivider = false) {
            ReviewBigBtn("Linked\nNotes", Icons.Rounded.NoteAlt, Color(0xFF7C3AED), tag = "rev_linked_notes", onClick = onOpenLinkedNotes)
        }
    }
}

@Composable
private fun ReviewGroup(
    label: String,
    showDivider: Boolean = true,
    onLauncher: (() -> Unit)? = null,
    content: @Composable () -> Unit
) {
    val chrome = LocalOfficeChromeColors.current
    Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.fillMaxHeight()) {
        Column(
            modifier = Modifier
                .fillMaxHeight()
                .padding(horizontal = 6.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.SpaceBetween
        ) {
            Box(modifier = Modifier.weight(1f), contentAlignment = Alignment.Center) {
                content()
            }
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(2.dp)
            ) {
                Text(
                    text = label,
                    style = MaterialTheme.typography.labelSmall.copy(fontSize = 9.sp),
                    color = chrome.textMuted,
                    maxLines = 1
                )
                if (onLauncher != null) {
                    Icon(
                        imageVector = Icons.Rounded.OpenInNew,
                        contentDescription = "$label options",
                        tint = chrome.textMuted,
                        modifier = Modifier
                            .size(11.dp)
                            .clickable(onClick = onLauncher)
                            .testTag("rev_markup_launcher")
                    )
                }
            }
        }
        if (showDivider) {
            VerticalDivider(modifier = Modifier.fillMaxHeight(0.82f), color = chrome.border)
        }
    }
}

@Composable
private fun ReviewBigBtn(
    label: String,
    icon: ImageVector,
    tint: Color,
    enabled: Boolean = true,
    active: Boolean = false,
    tag: String = "",
    onClick: () -> Unit
) {
    Column(
        modifier = Modifier
            .minimumInteractiveComponentSize()
            .alpha(if (enabled) 1f else 0.4f)
            .clip(RoundedCornerShape(6.dp))
            .background(if (active) WriterBlue.copy(alpha = 0.14f) else Color.Transparent)
            .border(
                width = if (active) 1.dp else 0.dp,
                color = if (active) WriterBlue.copy(alpha = 0.45f) else Color.Transparent,
                shape = RoundedCornerShape(6.dp)
            )
            .clickable(enabled = enabled, onClick = onClick)
            .padding(horizontal = 6.dp, vertical = 3.dp)
            .then(if (tag.isNotBlank()) Modifier.testTag(tag) else Modifier),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center
    ) {
        Icon(icon, contentDescription = label.replace("\n", " "), tint = tint, modifier = Modifier.size(20.dp))
        Spacer(modifier = Modifier.height(2.dp))
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall.copy(fontSize = 8.5.sp, lineHeight = 10.sp),
            color = MaterialTheme.colorScheme.onSurface,
            textAlign = TextAlign.Center,
            maxLines = 2
        )
    }
}

@Composable
private fun ReviewMiniRow(
    label: String,
    icon: ImageVector,
    active: Boolean = false,
    onClick: () -> Unit
) {
    Row(
        modifier = Modifier
            .clip(RoundedCornerShape(4.dp))
            .background(if (active) WriterBlue.copy(alpha = 0.14f) else Color.Transparent)
            .clickable(onClick = onClick)
            .padding(horizontal = 4.dp, vertical = 2.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(4.dp)
    ) {
        Icon(icon, contentDescription = label, tint = if (active) WriterBlue else MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.size(13.dp))
        Text(label, fontSize = 9.5.sp, color = MaterialTheme.colorScheme.onSurface, maxLines = 1)
    }
}

// ==================== REVIEWING PANE (VERTICAL OR HORIZONTAL) ====================

@Composable
fun WriterReviewingPane(
    mode: ReviewingPaneMode,
    blocks: List<WriterBlock>,
    comments: List<DocComment>,
    trackChanges: Boolean,
    onJumpToBlock: (String) -> Unit,
    onAcceptAll: () -> Unit,
    onRejectAll: () -> Unit,
    onClose: () -> Unit,
    modifier: Modifier = Modifier
) {
    val chrome = LocalOfficeChromeColors.current
    val isHoriz = mode == ReviewingPaneMode.HORIZONTAL
    Surface(
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(1.dp, chrome.border),
        modifier = modifier
    ) {
        Column(modifier = Modifier.padding(10.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Text(
                    text = "Reviewing Pane (${comments.size} comments • ${if (trackChanges) blocks.size else 0} tracked)",
                    style = MaterialTheme.typography.titleSmall.copy(fontSize = 12.sp),
                    color = MaterialTheme.colorScheme.onSurface,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f)
                )
                IconButton(onClick = onClose, modifier = Modifier.testTag("close_reviewing_pane_btn")) {
                    Icon(Icons.Rounded.Close, contentDescription = "Close reviewing pane", modifier = Modifier.size(16.dp))
                }
            }
            HorizontalDivider(color = chrome.border)
            Spacer(modifier = Modifier.height(6.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                OutlinedButton(onClick = onAcceptAll) {
                    Text("Accept All", fontSize = 11.sp)
                }
                OutlinedButton(onClick = onRejectAll) {
                    Text("Reject All", fontSize = 11.sp)
                }
            }
            Spacer(modifier = Modifier.height(6.dp))
            LazyColumn(
                modifier = Modifier.then(if (isHoriz) Modifier.heightIn(max = 120.dp) else Modifier.weight(1f)),
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                if (comments.isEmpty() && !trackChanges) {
                    item {
                        Text(
                            "No revisions or comments to show. Enable Track Changes or add a comment.",
                            style = MaterialTheme.typography.bodySmall,
                            color = chrome.textMuted
                        )
                    }
                }
                items(comments, key = { "rev_c_${it.id}" }) { c ->
                    Surface(
                        shape = RoundedCornerShape(6.dp),
                        color = WriterBlue.copy(alpha = 0.06f),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(modifier = Modifier.padding(8.dp)) {
                            Text("Comment • ${c.authorName}${if (c.resolved) " (Resolved)" else ""}", fontSize = 10.sp, fontWeight = FontWeight.Bold, color = WriterBlue)
                            Text(c.text, style = MaterialTheme.typography.bodySmall, maxLines = 2, overflow = TextOverflow.Ellipsis)
                        }
                    }
                }
                if (trackChanges) {
                    items(blocks.filter { !RichBlockCodec.isRichMarker(it.text) && it.text.isNotBlank() }, key = { "rev_b_${it.id}" }) { b ->
                        Surface(
                            shape = RoundedCornerShape(6.dp),
                            color = Color(0xFFDC2626).copy(alpha = 0.06f),
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable { onJumpToBlock(b.id) }
                        ) {
                            Column(modifier = Modifier.padding(8.dp)) {
                                Text("Tracked Edit • ${b.type.label}", fontSize = 10.sp, fontWeight = FontWeight.Bold, color = Color(0xFFDC2626))
                                Text(b.text, style = MaterialTheme.typography.bodySmall, maxLines = 2, overflow = TextOverflow.Ellipsis)
                            }
                        }
                    }
                }
            }
        }
    }
}

// ==================== REVIEW DIALOGS ====================

@Composable
fun ReviewSpellingGrammarDialog(
    blocks: List<WriterBlock>,
    mode: ReviewProofingMode,
    onDismiss: () -> Unit,
    onApplyFix: (blockId: String, badWord: String, replacement: String) -> Unit,
    onJumpToBlock: (String) -> Unit
) {
    val findings = remember(blocks, mode) { ReviewEngines.runSpellingAndGrammar(blocks, mode) }
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Editor — ${mode.label}") },
        text = {
            if (findings.isEmpty()) {
                Text("Everything looks great! No ${mode.label.lowercase()} issues detected.")
            } else {
                LazyColumn(
                    modifier = Modifier.heightIn(max = 320.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    itemsIndexed(findings) { _, f ->
                        Surface(
                            shape = RoundedCornerShape(8.dp),
                            color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.45f),
                            modifier = Modifier.fillMaxWidth().clickable { onJumpToBlock(f.blockId); onDismiss() }
                        ) {
                            Column(modifier = Modifier.padding(10.dp)) {
                                Text(f.kind.uppercase(), fontSize = 10.sp, fontWeight = FontWeight.Bold, color = WriterBlue)
                                Text(f.issue, style = MaterialTheme.typography.bodySmall, fontWeight = FontWeight.SemiBold)
                                Text(f.snippet, fontSize = 11.sp, color = MaterialTheme.colorScheme.onSurfaceVariant, maxLines = 2, overflow = TextOverflow.Ellipsis)
                                if (f.badWord.isNotBlank() && f.suggestion.isNotBlank()) {
                                    Spacer(modifier = Modifier.height(4.dp))
                                    TextButton(onClick = { onApplyFix(f.blockId, f.badWord, f.suggestion) }) {
                                        Text("Apply fix: \"${f.suggestion}\"")
                                    }
                                }
                            }
                        }
                    }
                }
            }
        },
        confirmButton = { Button(onClick = onDismiss) { Text("Done") } }
    )
}

@Composable
fun ReviewThesaurusDialog(
    initialWord: String,
    onDismiss: () -> Unit,
    onReplaceWord: (oldWord: String, newWord: String) -> Unit
) {
    var query by remember { mutableStateOf(initialWord) }
    val results = remember(query) { ReviewEngines.lookupSynonyms(query) }
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Thesaurus") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedTextField(
                    value = query,
                    onValueChange = { query = it },
                    label = { Text("Look up word") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                if (query.isNotBlank() && results.isEmpty()) {
                    Text("No built-in synonyms found for \"$query\". Try words like good, report, plan, important, help, review, change.", style = MaterialTheme.typography.bodySmall)
                } else {
                    LazyColumn(modifier = Modifier.heightIn(max = 220.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        items(results) { syn ->
                            Surface(
                                shape = RoundedCornerShape(6.dp),
                                color = WriterBlue.copy(alpha = 0.08f),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clickable {
                                        onReplaceWord(query.trim(), syn)
                                        onDismiss()
                                    }
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Text(syn, fontWeight = FontWeight.Medium)
                                    Text("Use", fontSize = 11.sp, color = WriterBlue)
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
fun ReviewAccessibilityDialog(
    blocks: List<WriterBlock>,
    docTitle: String,
    onDismiss: () -> Unit,
    onJumpToBlock: (String) -> Unit
) {
    val findings = remember(blocks, docTitle) { ReviewEngines.runAccessibilityCheck(blocks, docTitle) }
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Accessibility Checker") },
        text = {
            if (findings.isEmpty()) {
                Text("No accessibility issues found. Your document follows heading, readability, and caption guidelines.")
            } else {
                LazyColumn(modifier = Modifier.heightIn(max = 300.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    itemsIndexed(findings) { _, f ->
                        val badgeColor = when (f.severity) {
                            "Error" -> Color(0xFFDC2626)
                            "Warning" -> Color(0xFFD97706)
                            else -> WriterBlue
                        }
                        Surface(
                            shape = RoundedCornerShape(8.dp),
                            color = badgeColor.copy(alpha = 0.08f),
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable(enabled = f.blockId != null) {
                                    f.blockId?.let { onJumpToBlock(it) }
                                    onDismiss()
                                }
                        ) {
                            Column(modifier = Modifier.padding(10.dp)) {
                                Text(f.severity.uppercase(), fontSize = 10.sp, fontWeight = FontWeight.Bold, color = badgeColor)
                                Text(f.title, style = MaterialTheme.typography.bodySmall, fontWeight = FontWeight.SemiBold)
                                Text(f.tip, fontSize = 11.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            }
                        }
                    }
                }
            }
        },
        confirmButton = { Button(onClick = onDismiss) { Text("Close") } }
    )
}

@Composable
fun ReviewTranslateDialog(
    selectionOnly: Boolean,
    sourceText: String,
    onDismiss: () -> Unit,
    onInsertTranslation: (String) -> Unit
) {
    var targetLang by remember { mutableStateOf(ReviewEngines.translateTargets.first()) }
    val translated = remember(sourceText, targetLang) {
        ReviewEngines.translateTextOffline(sourceText, targetLang)
    }
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(if (selectionOnly) "Translate Selection" else "Translate Document") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text("Target language (offline office glossary):", style = MaterialTheme.typography.labelSmall)
                Row(modifier = Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    ReviewEngines.translateTargets.forEach { lang ->
                        FilterChip(
                            selected = targetLang == lang,
                            onClick = { targetLang = lang },
                            label = { Text(lang.substringBefore(" ("), fontSize = 11.sp) }
                        )
                    }
                }
                Text("Preview:", style = MaterialTheme.typography.labelSmall, fontWeight = FontWeight.Bold)
                Surface(
                    shape = RoundedCornerShape(8.dp),
                    color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f),
                    modifier = Modifier.fillMaxWidth().heightIn(min = 60.dp, max = 180.dp)
                ) {
                    Text(
                        text = translated.ifBlank { "No text available to translate." },
                        style = MaterialTheme.typography.bodySmall,
                        modifier = Modifier.padding(10.dp)
                    )
                }
                Text(
                    "Note: Matches common office terms offline without sending your file to external servers.",
                    fontSize = 10.sp,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        },
        confirmButton = {
            Button(onClick = {
                if (translated.isNotBlank()) onInsertTranslation(translated)
                onDismiss()
            }) { Text(if (selectionOnly) "Replace Block" else "Insert Below") }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Close") } }
    )
}

@Composable
fun ReviewLanguageDialog(
    currentLanguage: String,
    onDismiss: () -> Unit,
    onSelect: (String) -> Unit
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Set Proofing Language") },
        text = {
            LazyColumn(modifier = Modifier.heightIn(max = 300.dp)) {
                items(ReviewEngines.supportedLanguages) { lang ->
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable { onSelect(lang); onDismiss() }
                            .padding(vertical = 8.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        RadioButton(selected = currentLanguage == lang, onClick = { onSelect(lang); onDismiss() })
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(lang, style = MaterialTheme.typography.bodySmall)
                    }
                }
            }
        },
        confirmButton = { TextButton(onClick = onDismiss) { Text("Close") } }
    )
}

@Composable
fun ReviewCompareDialog(
    currentDocumentText: String,
    onDismiss: () -> Unit
) {
    var otherText by remember { mutableStateOf(currentDocumentText) }
    var diffRows by remember { mutableStateOf<List<DiffRow>?>(null) }
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Compare Documents") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                if (diffRows == null) {
                    Text("Paste another version of the document text below to compare line-by-line:", style = MaterialTheme.typography.bodySmall)
                    OutlinedTextField(
                        value = otherText,
                        onValueChange = { otherText = it },
                        modifier = Modifier.fillMaxWidth().height(150.dp),
                        textStyle = MaterialTheme.typography.bodySmall
                    )
                } else {
                    val rows = diffRows!!
                    val adds = rows.count { it.kind == "ADD" }
                    val dels = rows.count { it.kind == "DEL" }
                    Text("Changes: +$adds added, -$dels removed", style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.Bold)
                    LazyColumn(modifier = Modifier.heightIn(max = 240.dp), verticalArrangement = Arrangement.spacedBy(3.dp)) {
                        itemsIndexed(rows) { _, r ->
                            val bg = when (r.kind) {
                                "ADD" -> SheetGreen.copy(alpha = 0.16f)
                                "DEL" -> Color(0xFFDC2626).copy(alpha = 0.14f)
                                else -> Color.Transparent
                            }
                            val prefix = when (r.kind) { "ADD" -> "+ "; "DEL" -> "- "; else -> "  " }
                            Text(
                                text = "$prefix${r.line}",
                                fontSize = 11.sp,
                                modifier = Modifier.fillMaxWidth().background(bg, RoundedCornerShape(3.dp)).padding(horizontal = 6.dp, vertical = 2.dp)
                            )
                        }
                    }
                }
            }
        },
        confirmButton = {
            Button(onClick = {
                if (diffRows == null) diffRows = ReviewEngines.diffLines(otherText, currentDocumentText)
                else onDismiss()
            }) { Text(if (diffRows == null) "Compare" else "Close") }
        },
        dismissButton = {
            TextButton(onClick = {
                if (diffRows != null) diffRows = null else onDismiss()
            }) { Text(if (diffRows != null) "Edit Source" else "Cancel") }
        }
    )
}

@Composable
fun ReviewRestrictEditingDialog(
    currentMode: ReviewRestrictionMode,
    hasPin: Boolean,
    onDismiss: () -> Unit,
    onApply: (mode: ReviewRestrictionMode, pin: String) -> Unit
) {
    var mode by remember { mutableStateOf(currentMode) }
    var pin by remember { mutableStateOf("") }
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Restrict Editing") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                ReviewRestrictionMode.entries.forEach { m ->
                    Row(
                        modifier = Modifier.fillMaxWidth().clickable { mode = m }.padding(vertical = 4.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        RadioButton(selected = mode == m, onClick = { mode = m })
                        Column(modifier = Modifier.padding(start = 4.dp)) {
                            Text(m.label, style = MaterialTheme.typography.bodySmall, fontWeight = FontWeight.SemiBold)
                            Text(m.desc, fontSize = 10.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                    }
                }
                if (mode != ReviewRestrictionMode.NONE) {
                    OutlinedTextField(
                        value = pin,
                        onValueChange = { pin = it },
                        label = { Text(if (hasPin) "Enter PIN to update" else "Optional protection PIN") },
                        singleLine = true,
                        visualTransformation = PasswordVisualTransformation(),
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            }
        },
        confirmButton = {
            Button(onClick = { onApply(mode, pin); onDismiss() }) { Text("Apply") }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Cancel") } }
    )
}

@Composable
fun ReviewDefinedTermsDialog(
    blocks: List<WriterBlock>,
    onDismiss: () -> Unit,
    onJumpToBlock: (String) -> Unit
) {
    val terms = remember(blocks) { ReviewEngines.extractDefinedTerms(blocks) }
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Defined Terms & Acronyms") },
        text = {
            if (terms.isEmpty()) {
                Text("No quoted terms, definitions (\"means\", \"refers to\"), or acronyms found in this document.")
            } else {
                LazyColumn(modifier = Modifier.heightIn(max = 280.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    items(terms) { t ->
                        Surface(
                            shape = RoundedCornerShape(6.dp),
                            color = WriterBlue.copy(alpha = 0.06f),
                            modifier = Modifier.fillMaxWidth().clickable { onJumpToBlock(t.blockId); onDismiss() }
                        ) {
                            Column(modifier = Modifier.padding(8.dp)) {
                                Text(t.term, fontWeight = FontWeight.Bold, fontSize = 12.sp, color = WriterBlue)
                                Text(t.contextSnippet, fontSize = 11.sp, maxLines = 2, overflow = TextOverflow.Ellipsis)
                            }
                        }
                    }
                }
            }
        },
        confirmButton = { Button(onClick = onDismiss) { Text("Close") } }
    )
}

@Composable
fun ReviewLinkedNotesDialog(
    notes: List<LinkedNoteEntry>,
    onDismiss: () -> Unit,
    onAddNote: (title: String, content: String) -> Unit,
    onDeleteNote: (String) -> Unit
) {
    var title by remember { mutableStateOf("") }
    var body by remember { mutableStateOf("") }
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Linked Notes") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedTextField(
                    value = title,
                    onValueChange = { title = it },
                    label = { Text("Note title") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = body,
                    onValueChange = { body = it },
                    label = { Text("Note content") },
                    maxLines = 3,
                    modifier = Modifier.fillMaxWidth()
                )
                Button(
                    onClick = {
                        if (body.isNotBlank() || title.isNotBlank()) {
                            onAddNote(title.ifBlank { "Quick Note" }, body.trim())
                            title = ""
                            body = ""
                        }
                    },
                    modifier = Modifier.fillMaxWidth()
                ) { Text("Add Linked Note") }
                HorizontalDivider()
                if (notes.isEmpty()) {
                    Text("No notes linked to this document yet.", style = MaterialTheme.typography.bodySmall)
                } else {
                    LazyColumn(modifier = Modifier.heightIn(max = 180.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        items(notes, key = { it.id }) { n ->
                            Surface(
                                shape = RoundedCornerShape(6.dp),
                                color = Color(0xFF7C3AED).copy(alpha = 0.08f),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Row(
                                    modifier = Modifier.padding(8.dp),
                                    verticalAlignment = Alignment.Top,
                                    horizontalArrangement = Arrangement.SpaceBetween
                                ) {
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text("${n.title} • ${n.timestamp}", fontSize = 10.sp, fontWeight = FontWeight.Bold, color = Color(0xFF7C3AED))
                                        Text(n.content, style = MaterialTheme.typography.bodySmall)
                                    }
                                    IconButton(onClick = { onDeleteNote(n.id) }) {
                                        Icon(Icons.Rounded.DeleteOutline, contentDescription = "Delete note", modifier = Modifier.size(16.dp))
                                    }
                                }
                            }
                        }
                    }
                }
            }
        },
        confirmButton = { TextButton(onClick = onDismiss) { Text("Done") } }
    )
}

@Composable
fun ReviewMarkupOptionsDialog(
    state: WriterReviewState,
    onDismiss: () -> Unit,
    onApply: (WriterReviewState) -> Unit
) {
    var draft by remember { mutableStateOf(state) }
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Markup & Tracking Options") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.clickable { draft = draft.copy(showCommentsMarkup = !draft.showCommentsMarkup) }) {
                    Checkbox(checked = draft.showCommentsMarkup, onCheckedChange = { draft = draft.copy(showCommentsMarkup = it) })
                    Text("Show Comments markup", style = MaterialTheme.typography.bodySmall)
                }
                Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.clickable { draft = draft.copy(showInsertionsDeletions = !draft.showInsertionsDeletions) }) {
                    Checkbox(checked = draft.showInsertionsDeletions, onCheckedChange = { draft = draft.copy(showInsertionsDeletions = it) })
                    Text("Show Insertions and Deletions", style = MaterialTheme.typography.bodySmall)
                }
                Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.clickable { draft = draft.copy(showFormattingMarkup = !draft.showFormattingMarkup) }) {
                    Checkbox(checked = draft.showFormattingMarkup, onCheckedChange = { draft = draft.copy(showFormattingMarkup = it) })
                    Text("Show Formatting changes", style = MaterialTheme.typography.bodySmall)
                }
                Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.clickable { draft = draft.copy(showInkMarkup = !draft.showInkMarkup, hideInk = !draft.showInkMarkup) }) {
                    Checkbox(checked = draft.showInkMarkup, onCheckedChange = { draft = draft.copy(showInkMarkup = it, hideInk = !it) })
                    Text("Show Ink annotations", style = MaterialTheme.typography.bodySmall)
                }
            }
        },
        confirmButton = { Button(onClick = { onApply(draft); onDismiss() }) { Text("Apply") } },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Cancel") } }
    )
}
