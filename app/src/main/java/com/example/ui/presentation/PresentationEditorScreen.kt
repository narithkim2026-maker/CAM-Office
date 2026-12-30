package com.example.ui.presentation

import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.NavigateBefore
import androidx.compose.material.icons.automirrored.rounded.NavigateNext
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.ArrowDownward
import androidx.compose.material.icons.rounded.ArrowUpward
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Comment
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.FileCopy
import androidx.compose.material.icons.rounded.IosShare
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.SpeakerNotes
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalInspectionMode
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.compose.AsyncImage
import com.example.R
import com.example.data.DocComment
import com.example.data.DocumentExporter
import com.example.data.OfficeDocument
import com.example.data.PresentationSlide
import com.example.data.SlideBgStyle
import com.example.data.SlideLayoutType
import com.example.data.SlideTransition
import com.example.ui.components.CommentsInspectorPane
import com.example.ui.components.OfficeStatusBar
import com.example.ui.components.RibbonActionChip
import com.example.ui.components.RibbonDivider
import com.example.ui.components.RibbonSurface
import com.example.ui.components.RibbonTabBar
import com.example.ui.theme.BrandNavy
import com.example.ui.theme.JetBrainsMonoFontFamily
import com.example.ui.theme.LocalOfficeChromeColors
import com.example.ui.theme.SlidesOrange
import com.example.ui.theme.parseHexColor
import kotlinx.coroutines.delay

private val slideRibbonTabs = listOf("Home", "Insert", "Design", "Transitions", "Slide Show")
private val slideAccents = listOf("#EA580C", "#2563EB", "#059669", "#0F172A", "#D97706", "#DC2626")

@Composable
fun PresentationEditorScreen(
    doc: OfficeDocument,
    slides: List<PresentationSlide>,
    comments: List<DocComment>,
    isSaving: Boolean,
    ribbonCompact: Boolean,
    onSaveSlide: (PresentationSlide) -> Unit,
    onAddSlide: (SlideLayoutType) -> Unit,
    onDuplicateSlide: (PresentationSlide) -> Unit,
    onDeleteSlide: (String) -> Unit,
    onMoveSlide: (PresentationSlide, Boolean) -> Unit,
    onZoomChange: (Long) -> Unit,
    onAddComment: (String, String) -> Unit,
    onToggleCommentResolved: (DocComment) -> Unit,
    onDeleteComment: (String) -> Unit,
    onToast: (String) -> Unit
) {
    val context = LocalContext.current
    val chrome = LocalOfficeChromeColors.current
    val sortedSlides = remember(slides) { slides.sortedBy { it.order } }

    var ribbonTab by remember { mutableStateOf("Home") }
    var selectedSlideIndex by remember(doc.id) { mutableIntStateOf(0) }
    var showNotes by remember { mutableStateOf(true) }
    var showComments by remember { mutableStateOf(false) }
    var isPresenting by remember { mutableStateOf(false) }

    val safeIndex = selectedSlideIndex.coerceIn(0, (sortedSlides.size - 1).coerceAtLeast(0))
    val activeSlide = sortedSlides.getOrNull(safeIndex)

    if (isPresenting && sortedSlides.isNotEmpty()) {
        BackHandler { isPresenting = false }
        SlideShowPresenterOverlay(
            slides = sortedSlides,
            initialIndex = safeIndex,
            onExit = { isPresenting = false }
        )
        return
    }

    Column(modifier = Modifier.fillMaxSize().background(chrome.canvas)) {
        RibbonTabBar(
            tabs = slideRibbonTabs,
            selectedTab = ribbonTab,
            accent = SlidesOrange,
            onSelect = { ribbonTab = it },
            trailingContent = {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    IconButton(onClick = { isPresenting = true }, modifier = Modifier.testTag("start_slideshow_button")) {
                        Icon(Icons.Rounded.PlayArrow, contentDescription = "Present slideshow", tint = SlidesOrange)
                    }
                    IconButton(onClick = { showComments = !showComments }) {
                        Icon(
                            Icons.Rounded.Comment,
                            contentDescription = "Comments",
                            tint = if (showComments) SlidesOrange else MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.size(18.dp)
                        )
                    }
                }
            }
        )

        RibbonSurface(compact = ribbonCompact) {
            when (ribbonTab) {
                "Home" -> {
                    RibbonActionChip("New Slide", Icons.Rounded.Add, accent = SlidesOrange, testTag = "add_slide_button") {
                        onAddSlide(SlideLayoutType.BULLET_CONTENT)
                        selectedSlideIndex = sortedSlides.size
                    }
                    if (activeSlide != null) {
                        RibbonActionChip("Duplicate", Icons.Rounded.FileCopy, accent = SlidesOrange) {
                            onDuplicateSlide(activeSlide)
                        }
                        RibbonActionChip("Up", Icons.Rounded.ArrowUpward, enabled = safeIndex > 0, accent = SlidesOrange) {
                            onMoveSlide(activeSlide, true)
                            selectedSlideIndex = (safeIndex - 1).coerceAtLeast(0)
                        }
                        RibbonActionChip("Down", Icons.Rounded.ArrowDownward, enabled = safeIndex < sortedSlides.lastIndex, accent = SlidesOrange) {
                            onMoveSlide(activeSlide, false)
                            selectedSlideIndex = (safeIndex + 1).coerceAtMost(sortedSlides.lastIndex)
                        }
                        RibbonActionChip("Delete", Icons.Rounded.DeleteOutline, enabled = sortedSlides.size > 1, accent = Color(0xFFDC2626)) {
                            onDeleteSlide(activeSlide.id)
                            selectedSlideIndex = (safeIndex - 1).coerceAtLeast(0)
                        }
                    }
                }
                "Insert" -> {
                    SlideLayoutType.entries.forEach { layout ->
                        RibbonActionChip(layout.label, Icons.Rounded.Add, accent = SlidesOrange) {
                            onAddSlide(layout)
                            selectedSlideIndex = sortedSlides.size
                        }
                    }
                    if (activeSlide != null) {
                        RibbonDivider()
                        RibbonActionChip("+ Bullet", accent = SlidesOrange) {
                            if (activeSlide.bullets.size < 12) {
                                onSaveSlide(activeSlide.copy(bullets = activeSlide.bullets + "New bullet point"))
                            }
                        }
                    }
                }
                "Design" -> {
                    if (activeSlide != null) {
                        SlideBgStyle.entries.forEach { bg ->
                            RibbonActionChip(bg.label, selected = activeSlide.bg == bg, accent = SlidesOrange) {
                                onSaveSlide(activeSlide.copy(bgStyle = bg.name))
                            }
                        }
                        RibbonDivider()
                        slideAccents.forEach { hex ->
                            Box(
                                modifier = Modifier
                                    .minimumInteractiveComponentSize()
                                    .size(22.dp)
                                    .clip(CircleShape)
                                    .background(parseHexColor(hex, SlidesOrange))
                                    .clickable { onSaveSlide(activeSlide.copy(accentHex = hex)) }
                            )
                        }
                    }
                }
                "Transitions" -> {
                    if (activeSlide != null) {
                        SlideTransition.entries.forEach { tr ->
                            RibbonActionChip(tr.label, selected = activeSlide.transitionType == tr, accent = SlidesOrange) {
                                onSaveSlide(activeSlide.copy(transition = tr.name))
                            }
                        }
                    }
                }
                "Slide Show" -> {
                    RibbonActionChip("Present from Current", Icons.Rounded.PlayArrow, accent = SlidesOrange) {
                        isPresenting = true
                    }
                    RibbonActionChip("Speaker Notes", Icons.Rounded.SpeakerNotes, showNotes, SlidesOrange) {
                        showNotes = !showNotes
                    }
                    RibbonActionChip("Export Deck PDF", Icons.Rounded.IosShare, accent = SlidesOrange, testTag = "slides_export_pdf") {
                        DocumentExporter.exportPresentationAsPdf(context, doc, sortedSlides)
                            .onSuccess { onToast("Exported ${it.name}") }
                            .onFailure { onToast("Export failed: ${it.localizedMessage}") }
                    }
                }
            }
        }

        BoxWithConstraints(modifier = Modifier.weight(1f).fillMaxWidth()) {
            val wide = maxWidth >= 680.dp

            Row(modifier = Modifier.fillMaxSize()) {
                // Left Slide Thumbnail Sorter
                Surface(
                    color = MaterialTheme.colorScheme.surface,
                    border = BorderStroke(1.dp, chrome.border),
                    modifier = Modifier.width(if (wide) 196.dp else 118.dp).fillMaxHeight()
                ) {
                    Column(modifier = Modifier.padding(10.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text("Slides (${sortedSlides.size})", style = MaterialTheme.typography.labelLarge)
                            IconButton(onClick = { onAddSlide(SlideLayoutType.BULLET_CONTENT) }) {
                                Icon(Icons.Rounded.Add, contentDescription = "Add slide", tint = SlidesOrange, modifier = Modifier.size(18.dp))
                            }
                        }
                        LazyColumn(
                            verticalArrangement = Arrangement.spacedBy(10.dp),
                            modifier = Modifier.weight(1f)
                        ) {
                            itemsIndexed(sortedSlides, key = { _, s -> s.id }) { idx, slide ->
                                val selected = idx == safeIndex
                                Column(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .clickable { selectedSlideIndex = idx }
                                ) {
                                    Text(
                                        text = "${idx + 1}",
                                        style = MaterialTheme.typography.labelSmall.copy(fontFamily = JetBrainsMonoFontFamily),
                                        color = if (selected) SlidesOrange else chrome.textMuted
                                    )
                                    Surface(
                                        shape = RoundedCornerShape(8.dp),
                                        color = if (slide.bg == SlideBgStyle.DARK) BrandNavy else Color.White,
                                        border = BorderStroke(if (selected) 2.dp else 1.dp, if (selected) SlidesOrange else chrome.border),
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .aspectRatio(16f / 9f)
                                    ) {
                                        Column(
                                            modifier = Modifier.padding(8.dp),
                                            verticalArrangement = Arrangement.Center
                                        ) {
                                            Text(
                                                text = slide.title.ifBlank { "Untitled" },
                                                fontSize = 9.sp,
                                                fontWeight = FontWeight.Bold,
                                                color = if (slide.bg == SlideBgStyle.DARK) Color.White else BrandNavy,
                                                maxLines = 2,
                                                overflow = TextOverflow.Ellipsis
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }
                }

                // Center Slide Stage + Speaker Notes
                Column(modifier = Modifier.weight(1f).fillMaxHeight()) {
                    if (activeSlide != null) {
                        Column(
                            modifier = Modifier
                                .weight(1f)
                                .fillMaxWidth()
                                .verticalScroll(rememberScrollState())
                                .padding(18.dp),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.Center
                        ) {
                            EditableSlideCanvas(
                                slide = activeSlide,
                                slideNumber = safeIndex + 1,
                                totalSlides = sortedSlides.size,
                                onSave = onSaveSlide,
                                modifier = Modifier
                                    .widthIn(max = 820.dp)
                                    .fillMaxWidth()
                                    .aspectRatio(16f / 9f)
                            )
                        }

                        if (showNotes) {
                            var notesDraft by remember(activeSlide.id, activeSlide.speakerNotes) {
                                mutableStateOf(activeSlide.speakerNotes)
                            }
                            LaunchedEffect(notesDraft) {
                                if (notesDraft != activeSlide.speakerNotes) {
                                    delay(500)
                                    onSaveSlide(activeSlide.copy(speakerNotes = notesDraft))
                                }
                            }
                            Surface(
                                color = MaterialTheme.colorScheme.surface,
                                border = BorderStroke(1.dp, chrome.border),
                                modifier = Modifier.fillMaxWidth().height(92.dp)
                            ) {
                                Column(modifier = Modifier.padding(horizontal = 14.dp, vertical = 8.dp)) {
                                    Text("Speaker Notes", style = MaterialTheme.typography.labelMedium, color = chrome.textMuted)
                                    Spacer(modifier = Modifier.height(4.dp))
                                    BasicTextField(
                                        value = notesDraft,
                                        onValueChange = { notesDraft = it },
                                        textStyle = TextStyle(
                                            fontSize = 13.sp,
                                            color = MaterialTheme.colorScheme.onSurface
                                        ),
                                        cursorBrush = SolidColor(SlidesOrange),
                                        modifier = Modifier.fillMaxSize(),
                                        decorationBox = { inner ->
                                            if (notesDraft.isEmpty()) {
                                                Text("Click to add presenter notes…", style = MaterialTheme.typography.bodySmall, color = chrome.textMuted)
                                            }
                                            inner()
                                        }
                                    )
                                }
                            }
                        }
                    } else {
                        Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                            TextButton(onClick = { onAddSlide(SlideLayoutType.TITLE_COVER) }) {
                                Text("Add your first slide")
                            }
                        }
                    }
                }

                if (showComments) {
                    CommentsInspectorPane(
                        comments = comments,
                        anchorPlaceholder = "Slide ${safeIndex + 1}",
                        accent = SlidesOrange,
                        onAddComment = onAddComment,
                        onToggleResolved = onToggleCommentResolved,
                        onDeleteComment = onDeleteComment,
                        onClose = { showComments = false },
                        modifier = Modifier.width(270.dp)
                    )
                }
            }
        }

        OfficeStatusBar(
            leftSummary = "Slide ${safeIndex + 1} of ${sortedSlides.size}  •  Transition: ${activeSlide?.transitionType?.label ?: "None"}  •  16:9",
            isSaving = isSaving,
            zoomPercent = doc.zoomPercent,
            onZoomChange = onZoomChange,
            accent = SlidesOrange
        )
    }
}

@Composable
private fun EditableSlideCanvas(
    slide: PresentationSlide,
    slideNumber: Int,
    totalSlides: Int,
    onSave: (PresentationSlide) -> Unit,
    modifier: Modifier = Modifier
) {
    val accent = parseHexColor(slide.accentHex, SlidesOrange)
    val isDark = slide.bg == SlideBgStyle.DARK
    val isAccent = slide.bg == SlideBgStyle.ACCENT
    val isArtwork = slide.bg == SlideBgStyle.ARTWORK
    val inkColor = if (isDark || isAccent) Color.White else BrandNavy
    val subColor = if (isDark || isAccent) Color.White.copy(alpha = 0.82f) else Color(0xFF475569)

    var titleDraft by remember(slide.id, slide.title) { mutableStateOf(slide.title) }
    var subDraft by remember(slide.id, slide.subtitle) { mutableStateOf(slide.subtitle) }
    LaunchedEffect(titleDraft, subDraft) {
        if (titleDraft != slide.title || subDraft != slide.subtitle) {
            delay(500)
            onSave(slide.copy(title = titleDraft, subtitle = subDraft))
        }
    }

    val previewArt = if (LocalInspectionMode.current) painterResource(R.drawable.img_template_deck) else null

    Surface(
        shape = RoundedCornerShape(10.dp),
        color = when {
            isDark -> BrandNavy
            isAccent -> accent
            else -> Color.White
        },
        modifier = modifier.shadow(6.dp, RoundedCornerShape(10.dp))
    ) {
        Box(modifier = Modifier.fillMaxSize()) {
            if (isArtwork) {
                AsyncImage(
                    model = R.drawable.img_template_deck,
                    contentDescription = "Keynote slide artwork",
                    placeholder = previewArt,
                    error = previewArt,
                    contentScale = ContentScale.Crop,
                    modifier = Modifier.matchParentSize()
                )
            } else {
                // Crisp architectural accent bar
                Box(
                    modifier = Modifier
                        .width(10.dp)
                        .fillMaxHeight()
                        .background(if (isAccent) Color.White.copy(alpha = 0.35f) else accent)
                )
            }

            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(horizontal = 36.dp, vertical = 28.dp),
                verticalArrangement = if (slide.layoutType == SlideLayoutType.TITLE_COVER || slide.layoutType == SlideLayoutType.CLOSING)
                    Arrangement.Center else Arrangement.Top
            ) {
                BasicTextField(
                    value = titleDraft,
                    onValueChange = { titleDraft = it },
                    textStyle = TextStyle(
                        fontSize = if (slide.layoutType == SlideLayoutType.TITLE_COVER) 30.sp else 24.sp,
                        fontWeight = FontWeight.Bold,
                        color = inkColor
                    ),
                    cursorBrush = SolidColor(accent),
                    modifier = Modifier.fillMaxWidth()
                )
                Spacer(modifier = Modifier.height(6.dp))
                BasicTextField(
                    value = subDraft,
                    onValueChange = { subDraft = it },
                    textStyle = TextStyle(
                        fontSize = 15.sp,
                        color = subColor
                    ),
                    cursorBrush = SolidColor(accent),
                    modifier = Modifier.fillMaxWidth()
                )

                if (slide.layoutType != SlideLayoutType.TITLE_COVER && slide.layoutType != SlideLayoutType.CLOSING) {
                    Spacer(modifier = Modifier.height(18.dp))
                    when (slide.layoutType) {
                        SlideLayoutType.KEY_METRICS -> {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(12.dp)
                            ) {
                                slide.bullets.take(4).forEachIndexed { idx, metric ->
                                    Surface(
                                        shape = RoundedCornerShape(10.dp),
                                        color = if (isDark) Color.White.copy(alpha = 0.1f) else accent.copy(alpha = 0.08f),
                                        modifier = Modifier.weight(1f)
                                    ) {
                                        Column(modifier = Modifier.padding(12.dp)) {
                                            Text("0${idx + 1}", style = MaterialTheme.typography.labelSmall, color = accent)
                                            Spacer(modifier = Modifier.height(6.dp))
                                            Text(metric, style = MaterialTheme.typography.labelLarge, color = inkColor, maxLines = 3)
                                        }
                                    }
                                }
                            }
                        }
                        else -> {
                            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                slide.bullets.forEachIndexed { idx, b ->
                                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                        Box(
                                            modifier = Modifier
                                                .size(7.dp)
                                                .clip(CircleShape)
                                                .background(if (isAccent) Color.White else accent)
                                        )
                                        Text(
                                            text = b,
                                            style = MaterialTheme.typography.bodyMedium,
                                            color = inkColor,
                                            modifier = Modifier.weight(1f)
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }

            // Slide footer counter
            Text(
                text = "$slideNumber / $totalSlides",
                style = MaterialTheme.typography.labelSmall.copy(fontFamily = JetBrainsMonoFontFamily),
                color = subColor.copy(alpha = 0.7f),
                modifier = Modifier
                    .align(Alignment.BottomEnd)
                    .padding(14.dp)
            )
        }
    }
}

@Composable
private fun SlideShowPresenterOverlay(
    slides: List<PresentationSlide>,
    initialIndex: Int,
    onExit: () -> Unit
) {
    var index by remember { mutableIntStateOf(initialIndex) }
    var elapsedSec by remember { mutableIntStateOf(0) }
    var showNotes by remember { mutableStateOf(false) }

    LaunchedEffect(Unit) {
        while (true) {
            delay(1000)
            elapsedSec++
        }
    }

    val current = slides[index.coerceIn(0, slides.lastIndex)]
    val mm = elapsedSec / 60
    val ss = elapsedSec % 60

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Color.Black)
    ) {
        AnimatedContent(
            targetState = index,
            transitionSpec = {
                when (current.transitionType) {
                    SlideTransition.SLIDE -> slideInHorizontally { it } togetherWith slideOutHorizontally { -it }
                    SlideTransition.ZOOM -> (scaleIn(initialScale = 0.9f) + fadeIn()) togetherWith fadeOut()
                    SlideTransition.NONE -> fadeIn(initialAlpha = 1f) togetherWith fadeOut(targetAlpha = 0f)
                    SlideTransition.FADE -> fadeIn() togetherWith fadeOut()
                }
            },
            label = "slide_transition",
            modifier = Modifier
                .fillMaxSize()
                .padding(horizontal = 24.dp, vertical = 56.dp)
        ) { targetIdx ->
            val slide = slides[targetIdx.coerceIn(0, slides.lastIndex)]
            Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                EditableSlideCanvas(
                    slide = slide,
                    slideNumber = targetIdx + 1,
                    totalSlides = slides.size,
                    onSave = {},
                    modifier = Modifier
                        .fillMaxWidth()
                        .aspectRatio(16f / 9f)
                )
            }
        }

        // Top Presenter Bar
        Row(
            modifier = Modifier
                .align(Alignment.TopCenter)
                .fillMaxWidth()
                .padding(16.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Surface(color = Color.White.copy(alpha = 0.14f), shape = RoundedCornerShape(8.dp)) {
                Text(
                    text = String.format("%02d:%02d  •  Slide %d / %d", mm, ss, index + 1, slides.size),
                    style = MaterialTheme.typography.labelLarge.copy(fontFamily = JetBrainsMonoFontFamily),
                    color = Color.White,
                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp)
                )
            }
            Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                IconButton(onClick = { showNotes = !showNotes }) {
                    Icon(Icons.Rounded.SpeakerNotes, contentDescription = "Toggle notes", tint = Color.White)
                }
                IconButton(onClick = onExit, modifier = Modifier.testTag("exit_slideshow_button")) {
                    Icon(Icons.Rounded.Close, contentDescription = "Exit slideshow", tint = Color.White)
                }
            }
        }

        if (showNotes && current.speakerNotes.isNotBlank()) {
            Surface(
                color = Color(0xCC0F172A),
                shape = RoundedCornerShape(10.dp),
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .padding(bottom = 78.dp, start = 32.dp, end = 32.dp)
                    .widthIn(max = 680.dp)
            ) {
                Text(
                    text = current.speakerNotes,
                    style = MaterialTheme.typography.bodyMedium,
                    color = Color.White,
                    modifier = Modifier.padding(14.dp)
                )
            }
        }

        // Bottom Playback Controls
        Row(
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .padding(16.dp),
            horizontalArrangement = Arrangement.spacedBy(16.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Surface(shape = CircleShape, color = Color.White.copy(alpha = 0.18f)) {
                IconButton(onClick = { if (index > 0) index-- }, enabled = index > 0) {
                    Icon(Icons.AutoMirrored.Rounded.NavigateBefore, contentDescription = "Previous slide", tint = Color.White)
                }
            }
            Surface(shape = CircleShape, color = SlidesOrange) {
                IconButton(onClick = { if (index < slides.lastIndex) index++ }, enabled = index < slides.lastIndex) {
                    Icon(Icons.AutoMirrored.Rounded.NavigateNext, contentDescription = "Next slide", tint = Color.White)
                }
            }
        }
    }
}
