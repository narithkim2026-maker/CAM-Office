package com.example.ui.writer

import android.content.Context
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.Redo
import androidx.compose.material.icons.automirrored.rounded.Undo
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.AutoFixHigh
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.Draw
import androidx.compose.material.icons.rounded.Functions
import androidx.compose.material.icons.rounded.GridOn
import androidx.compose.material.icons.rounded.HelpOutline
import androidx.compose.material.icons.rounded.KeyboardArrowDown
import androidx.compose.material.icons.rounded.PlayCircleOutline
import androidx.compose.material.icons.rounded.RotateRight
import androidx.compose.material.icons.rounded.Straighten
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Slider
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.VerticalDivider
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.ui.theme.JetBrainsMonoFontFamily
import com.example.ui.theme.LocalOfficeChromeColors
import com.example.ui.theme.WriterBlue
import com.example.ui.theme.parseHexColor
import kotlinx.coroutines.delay
import org.json.JSONArray
import org.json.JSONObject
import java.util.UUID
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.hypot
import kotlin.math.max
import kotlin.math.min
import kotlin.math.roundToInt
import kotlin.math.sin

enum class DrawToolType(val label: String) {
    SELECT("Select"),
    LASSO("Lasso"),
    ERASER("Eraser"),
    PEN("Pen")
}

enum class DrawPenKind(val label: String) {
    PEN("Pen"),
    PENCIL("Pencil"),
    HIGHLIGHTER("Highlighter"),
    FOUNTAIN("Fountain Pen"),
    BRUSH("Marker"),
    GALAXY("Galaxy Pen")
}

enum class DrawBackgroundStyle(val label: String, val isGrid: Boolean = false, val isDots: Boolean = false, val spacingDp: Float = 24f) {
    NONE("No Lines"),
    NARROW_RULED("Narrow Ruled", spacingDp = 18f),
    COLLEGE_RULED("College Ruled", spacingDp = 24f),
    WIDE_RULED("Wide Ruled", spacingDp = 32f),
    SMALL_GRID("Small Grid", isGrid = true, spacingDp = 14f),
    MEDIUM_GRID("Medium Grid", isGrid = true, spacingDp = 22f),
    LARGE_GRID("Large Grid", isGrid = true, spacingDp = 32f),
    DOTTED("Dot Grid", isDots = true, spacingDp = 20f)
}

data class DrawPenSpec(
    val id: String,
    val label: String,
    val kind: DrawPenKind,
    val colorHex: String,
    val strokeWidthDp: Float,
    val alpha: Float = 1f,
    val isSparkle: Boolean = false
)

data class InkPoint(val x: Float, val y: Float)

data class InkStroke(
    val id: String = UUID.randomUUID().toString(),
    val points: List<InkPoint>,
    val colorHex: String,
    val strokeWidth: Float,
    val alpha: Float = 1f,
    val isSparkle: Boolean = false
)

val defaultDrawPens: List<DrawPenSpec> = listOf(
    DrawPenSpec("pen_black", "Black Pen", DrawPenKind.PEN, "#0F172A", 2.4f),
    DrawPenSpec("pen_red", "Red Pen", DrawPenKind.PEN, "#DC2626", 2.4f),
    DrawPenSpec("pen_highlight", "Yellow Highlighter", DrawPenKind.HIGHLIGHTER, "#FACC15", 15f, alpha = 0.42f),
    DrawPenSpec("pen_blue_fountain", "Blue Fountain Pen", DrawPenKind.FOUNTAIN, "#1D4ED8", 3.4f),
    DrawPenSpec("pen_green_brush", "Green Brush", DrawPenKind.BRUSH, "#15803D", 6.5f, alpha = 0.9f),
    DrawPenSpec("pen_galaxy", "Galaxy Pen", DrawPenKind.GALAXY, "#2563EB", 3.6f, isSparkle = true)
)

data class WriterDrawState(
    val activeTool: DrawToolType = DrawToolType.SELECT,
    val activePenId: String = "pen_black",
    val pens: List<DrawPenSpec> = defaultDrawPens,
    val strokes: List<InkStroke> = emptyList(),
    val redoStrokes: List<InkStroke> = emptyList(),
    val showRuler: Boolean = false,
    val rulerYOffset: Float = 260f,
    val rulerAngleDeg: Float = 0f,
    val backgroundStyle: DrawBackgroundStyle = DrawBackgroundStyle.NONE,
    val backgroundLineColorHex: String = "#93C5FD",
    val isReplaying: Boolean = false,
    val replayVisibleCount: Int = Int.MAX_VALUE
) {
    val activePen: DrawPenSpec
        get() = pens.firstOrNull { it.id == activePenId } ?: pens.first()
}

/**
 * Lightweight per-document ink stroke persistence so drawings survive reopening.
 */
object InkStrokesStore {
    private const val PREFS_NAME = "cam_office_ink_strokes"
    private const val KEY_PREFIX = "ink_"

    fun load(context: Context, docId: String): List<InkStroke> {
        val raw = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
            .getString("$KEY_PREFIX$docId", null) ?: return emptyList()
        return runCatching {
            val arr = JSONArray(raw)
            buildList {
                for (i in 0 until arr.length()) {
                    val o = arr.getJSONObject(i)
                    val ptsArr = o.getJSONArray("pts")
                    val pts = buildList(ptsArr.length()) {
                        for (j in 0 until ptsArr.length()) {
                            val p = ptsArr.getJSONArray(j)
                            add(InkPoint(p.getDouble(0).toFloat(), p.getDouble(1).toFloat()))
                        }
                    }
                    if (pts.isNotEmpty()) {
                        add(
                            InkStroke(
                                id = o.optString("id", UUID.randomUUID().toString()),
                                points = pts,
                                colorHex = o.optString("c", "#0F172A"),
                                strokeWidth = o.optDouble("w", 2.5).toFloat(),
                                alpha = o.optDouble("a", 1.0).toFloat(),
                                isSparkle = o.optBoolean("s", false)
                            )
                        )
                    }
                }
            }
        }.getOrDefault(emptyList())
    }

    fun save(context: Context, docId: String, strokes: List<InkStroke>) {
        val arr = JSONArray()
        strokes.takeLast(250).forEach { s ->
            val ptsArr = JSONArray()
            s.points.take(600).forEach { p ->
                ptsArr.put(JSONArray().put(p.x.toDouble()).put(p.y.toDouble()))
            }
            arr.put(
                JSONObject().apply {
                    put("id", s.id)
                    put("c", s.colorHex)
                    put("w", s.strokeWidth.toDouble())
                    put("a", s.alpha.toDouble())
                    put("s", s.isSparkle)
                    put("pts", ptsArr)
                }
            )
        }
        context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
            .edit().putString("$KEY_PREFIX$docId", arr.toString()).apply()
    }
}

/**
 * Full Draw tab matching Microsoft Word's desktop Draw ribbon:
 * Undo | Drawing Tools | Stencils | Edit | Convert | Insert | Replay | Help
 * (No inner horizontalScroll — scrolls smoothly via parent WordRibbonContentDeck.)
 */
@Composable
fun WriterDrawRibbon(
    state: WriterDrawState,
    onUpdateState: (WriterDrawState) -> Unit,
    onUndoStroke: () -> Unit,
    onRedoStroke: () -> Unit,
    onAddCustomPen: (DrawPenKind) -> Unit,
    onInkToShape: () -> Unit,
    onInkToMath: () -> Unit,
    onInsertDrawingCanvas: () -> Unit,
    onStartInkReplay: () -> Unit,
    onOpenInkHelp: () -> Unit,
    onToast: (String) -> Unit
) {
    val chrome = LocalOfficeChromeColors.current
    var showAddPenMenu by remember { mutableStateOf(false) }
    var showBackgroundMenu by remember { mutableStateOf(false) }

    Row(
        modifier = Modifier
            .height(82.dp)
            .padding(horizontal = 6.dp, vertical = 2.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(2.dp)
    ) {
        // 1. Undo Group
        DrawRibbonGroup(label = "Undo") {
            Column(
                verticalArrangement = Arrangement.spacedBy(2.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Box(
                    modifier = Modifier
                        .minimumInteractiveComponentSize()
                        .size(28.dp)
                        .clip(RoundedCornerShape(5.dp))
                        .clickable(enabled = state.strokes.isNotEmpty(), onClick = onUndoStroke)
                        .testTag("draw_undo_stroke_btn"),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        Icons.AutoMirrored.Rounded.Undo,
                        contentDescription = "Undo stroke",
                        tint = if (state.strokes.isNotEmpty()) MaterialTheme.colorScheme.onSurface else chrome.textMuted.copy(alpha = 0.45f),
                        modifier = Modifier.size(18.dp)
                    )
                }
                Box(
                    modifier = Modifier
                        .minimumInteractiveComponentSize()
                        .size(28.dp)
                        .clip(RoundedCornerShape(5.dp))
                        .clickable(enabled = state.redoStrokes.isNotEmpty(), onClick = onRedoStroke)
                        .testTag("draw_redo_stroke_btn"),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        Icons.AutoMirrored.Rounded.Redo,
                        contentDescription = "Redo stroke",
                        tint = if (state.redoStrokes.isNotEmpty()) MaterialTheme.colorScheme.onSurface else chrome.textMuted.copy(alpha = 0.45f),
                        modifier = Modifier.size(18.dp)
                    )
                }
            }
        }

        DrawGroupDivider()

        // 2. Drawing Tools Group (Select | Lasso | Eraser | 6 Pens + custom | + Add ▾)
        DrawRibbonGroup(label = "Drawing Tools") {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(2.dp)
            ) {
                // Select Arrow
                DrawToolTile(
                    selected = state.activeTool == DrawToolType.SELECT,
                    contentDesc = "Select tool",
                    testTag = "draw_tool_select",
                    onClick = {
                        onUpdateState(state.copy(activeTool = DrawToolType.SELECT))
                        onToast("Select mode: click anywhere to type & edit text")
                    }
                ) {
                    SelectCursorIcon(tint = MaterialTheme.colorScheme.onSurface)
                }

                // Lasso Select
                DrawToolTile(
                    selected = state.activeTool == DrawToolType.LASSO,
                    contentDesc = "Lasso Select",
                    testTag = "draw_tool_lasso",
                    onClick = {
                        onUpdateState(state.copy(activeTool = DrawToolType.LASSO))
                        onToast("Lasso Select: circle strokes to remove selection")
                    }
                ) {
                    LassoIcon(tint = MaterialTheme.colorScheme.onSurface)
                }

                // Eraser
                DrawToolTile(
                    selected = state.activeTool == DrawToolType.ERASER,
                    contentDesc = "Eraser",
                    testTag = "draw_tool_eraser",
                    onClick = {
                        onUpdateState(state.copy(activeTool = DrawToolType.ERASER))
                        onToast("Eraser active: drag across ink strokes to erase")
                    }
                ) {
                    EraserIcon()
                }

                // All pens (exact 6 default Word pens + any user-added custom pens)
                state.pens.forEach { pen ->
                    val isActive = state.activeTool == DrawToolType.PEN && state.activePenId == pen.id
                    DrawToolTile(
                        selected = isActive,
                        contentDesc = pen.label,
                        testTag = "draw_pen_${pen.id}",
                        onClick = {
                            onUpdateState(state.copy(activeTool = DrawToolType.PEN, activePenId = pen.id))
                            onToast("${pen.label} ready — draw directly on the page")
                        }
                    ) {
                        WordStylusPenIcon(pen = pen, elevated = isActive)
                    }
                }

                // + Add ▾
                Box {
                    Column(
                        modifier = Modifier
                            .minimumInteractiveComponentSize()
                            .width(42.dp)
                            .height(54.dp)
                            .clip(RoundedCornerShape(6.dp))
                            .clickable { showAddPenMenu = true }
                            .padding(2.dp)
                            .testTag("draw_add_pen_btn"),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.Center
                    ) {
                        Icon(
                            Icons.Rounded.Add,
                            contentDescription = "Add pen",
                            tint = Color(0xFF16A34A),
                            modifier = Modifier.size(26.dp)
                        )
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Text("Add", style = MaterialTheme.typography.labelSmall.copy(fontSize = 9.5.sp))
                            Icon(Icons.Rounded.KeyboardArrowDown, contentDescription = null, modifier = Modifier.size(11.dp))
                        }
                    }
                    DropdownMenu(expanded = showAddPenMenu, onDismissRequest = { showAddPenMenu = false }) {
                        DropdownMenuItem(
                            text = { Text("Pencil (fine graphite)") },
                            onClick = { showAddPenMenu = false; onAddCustomPen(DrawPenKind.PENCIL) }
                        )
                        DropdownMenuItem(
                            text = { Text("Pen (ballpoint)") },
                            onClick = { showAddPenMenu = false; onAddCustomPen(DrawPenKind.PEN) }
                        )
                        DropdownMenuItem(
                            text = { Text("Highlighter (wide tint)") },
                            onClick = { showAddPenMenu = false; onAddCustomPen(DrawPenKind.HIGHLIGHTER) }
                        )
                        DropdownMenuItem(
                            text = { Text("Fountain Pen (calligraphy)") },
                            onClick = { showAddPenMenu = false; onAddCustomPen(DrawPenKind.FOUNTAIN) }
                        )
                    }
                }
            }
        }

        DrawGroupDivider()

        // 3. Stencils Group (Ruler)
        DrawRibbonGroup(label = "Stencils") {
            DrawActionTile(
                icon = Icons.Rounded.Straighten,
                label = "Ruler",
                active = state.showRuler,
                tint = if (state.showRuler) WriterBlue else MaterialTheme.colorScheme.onSurface,
                testTag = "draw_ruler_btn",
                onClick = {
                    val next = !state.showRuler
                    onUpdateState(state.copy(showRuler = next))
                    onToast(if (next) "Drawing ruler shown — drag or rotate to align lines" else "Drawing ruler hidden")
                }
            )
        }

        DrawGroupDivider()

        // 4. Edit Group (Format Background ▾)
        DrawRibbonGroup(label = "Edit") {
            Box {
                DrawActionTile(
                    icon = Icons.Rounded.GridOn,
                    label = "Format\nBackground ▾",
                    active = state.backgroundStyle != DrawBackgroundStyle.NONE,
                    tint = WriterBlue,
                    testTag = "draw_format_bg_btn",
                    onClick = { showBackgroundMenu = true }
                )
                DropdownMenu(expanded = showBackgroundMenu, onDismissRequest = { showBackgroundMenu = false }) {
                    DrawBackgroundStyle.entries.forEach { bg ->
                        DropdownMenuItem(
                            text = {
                                Text(
                                    if (state.backgroundStyle == bg) "✓ ${bg.label}" else bg.label,
                                    fontWeight = if (state.backgroundStyle == bg) FontWeight.Bold else FontWeight.Normal
                                )
                            },
                            onClick = {
                                showBackgroundMenu = false
                                onUpdateState(state.copy(backgroundStyle = bg))
                                onToast("Background: ${bg.label}")
                            }
                        )
                    }
                    HorizontalDivider()
                    listOf(
                        "Blue Lines" to "#93C5FD",
                        "Slate Gray" to "#CBD5E1",
                        "Emerald Tint" to "#86EFAC",
                        "Warm Gold" to "#FCD34D"
                    ).forEach { (label, hex) ->
                        DropdownMenuItem(
                            text = {
                                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                    Box(Modifier.size(12.dp).clip(CircleShape).background(parseHexColor(hex, WriterBlue)))
                                    Text("Line Color: $label")
                                }
                            },
                            onClick = {
                                showBackgroundMenu = false
                                val targetStyle = if (state.backgroundStyle == DrawBackgroundStyle.NONE) DrawBackgroundStyle.COLLEGE_RULED else state.backgroundStyle
                                onUpdateState(state.copy(backgroundStyle = targetStyle, backgroundLineColorHex = hex))
                                onToast("Background color: $label")
                            }
                        )
                    }
                }
            }
        }

        DrawGroupDivider()

        // 5. Convert Group (Ink to Shape | Ink to Math)
        DrawRibbonGroup(label = "Convert") {
            Row(horizontalArrangement = Arrangement.spacedBy(2.dp)) {
                DrawActionTile(
                    icon = Icons.Rounded.AutoFixHigh,
                    label = "Ink to\nShape",
                    tint = WriterBlue,
                    testTag = "draw_ink_to_shape_btn",
                    onClick = onInkToShape
                )
                DrawActionTile(
                    icon = Icons.Rounded.Functions,
                    label = "Ink to\nMath",
                    tint = WriterBlue,
                    testTag = "draw_ink_to_math_btn",
                    onClick = onInkToMath
                )
            }
        }

        DrawGroupDivider()

        // 6. Insert Group (Drawing Canvas)
        DrawRibbonGroup(label = "Insert") {
            DrawActionTile(
                icon = Icons.Rounded.Draw,
                label = "Drawing\nCanvas",
                tint = Color(0xFF16A34A),
                testTag = "draw_insert_canvas_btn",
                onClick = onInsertDrawingCanvas
            )
        }

        DrawGroupDivider()

        // 7. Replay Group (Ink Replay)
        DrawRibbonGroup(label = "Replay") {
            DrawActionTile(
                icon = Icons.Rounded.PlayCircleOutline,
                label = "Ink\nReplay",
                active = state.isReplaying,
                tint = Color(0xFF15803D),
                testTag = "draw_ink_replay_btn",
                onClick = onStartInkReplay
            )
        }

        DrawGroupDivider()

        // 8. Help Group (Ink Help)
        DrawRibbonGroup(label = "Help") {
            DrawActionTile(
                icon = Icons.Rounded.HelpOutline,
                label = "Ink\nHelp",
                tint = WriterBlue,
                testTag = "draw_ink_help_btn",
                onClick = onOpenInkHelp
            )
        }
    }
}

@Composable
private fun DrawRibbonGroup(label: String, content: @Composable () -> Unit) {
    val chrome = LocalOfficeChromeColors.current
    Column(
        modifier = Modifier.height(78.dp).padding(horizontal = 4.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.SpaceBetween
    ) {
        Box(
            modifier = Modifier.weight(1f),
            contentAlignment = Alignment.Center
        ) {
            content()
        }
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall.copy(fontSize = 8.5.sp),
            color = chrome.textMuted,
            maxLines = 1
        )
    }
}

@Composable
private fun DrawGroupDivider() {
    VerticalDivider(
        modifier = Modifier.height(58.dp).padding(horizontal = 1.dp),
        color = LocalOfficeChromeColors.current.border.copy(alpha = 0.7f)
    )
}

@Composable
private fun DrawToolTile(
    selected: Boolean,
    contentDesc: String,
    testTag: String,
    onClick: () -> Unit,
    content: @Composable () -> Unit
) {
    Box(
        modifier = Modifier
            .minimumInteractiveComponentSize()
            .width(38.dp)
            .height(54.dp)
            .clip(RoundedCornerShape(6.dp))
            .background(if (selected) WriterBlue.copy(alpha = 0.14f) else Color.Transparent)
            .border(
                width = if (selected) 1.5.dp else 0.dp,
                color = if (selected) WriterBlue else Color.Transparent,
                shape = RoundedCornerShape(6.dp)
            )
            .clickable(onClick = onClick)
            .testTag(testTag),
        contentAlignment = Alignment.Center
    ) {
        content()
    }
}

@Composable
private fun DrawActionTile(
    icon: ImageVector,
    label: String,
    tint: Color,
    active: Boolean = false,
    testTag: String,
    onClick: () -> Unit
) {
    Column(
        modifier = Modifier
            .minimumInteractiveComponentSize()
            .width(58.dp)
            .height(56.dp)
            .clip(RoundedCornerShape(6.dp))
            .background(if (active) WriterBlue.copy(alpha = 0.13f) else Color.Transparent)
            .clickable(onClick = onClick)
            .padding(horizontal = 2.dp, vertical = 2.dp)
            .testTag(testTag),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center
    ) {
        Icon(icon, contentDescription = label, tint = tint, modifier = Modifier.size(21.dp))
        Spacer(Modifier.height(2.dp))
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
private fun SelectCursorIcon(tint: Color) {
    Canvas(modifier = Modifier.size(26.dp)) {
        val path = Path().apply {
            moveTo(size.width * 0.25f, size.height * 0.14f)
            lineTo(size.width * 0.25f, size.height * 0.84f)
            lineTo(size.width * 0.45f, size.height * 0.65f)
            lineTo(size.width * 0.62f, size.height * 0.88f)
            lineTo(size.width * 0.72f, size.height * 0.82f)
            lineTo(size.width * 0.56f, size.height * 0.60f)
            lineTo(size.width * 0.80f, size.height * 0.56f)
            close()
        }
        drawPath(path, color = Color.White)
        drawPath(path, color = tint, style = Stroke(width = 2.4f, join = StrokeJoin.Round))
    }
}

@Composable
private fun LassoIcon(tint: Color) {
    Canvas(modifier = Modifier.size(26.dp)) {
        val dash = PathEffect.dashPathEffect(floatArrayOf(5f, 4f), 0f)
        drawOval(
            color = tint,
            topLeft = Offset(size.width * 0.14f, size.height * 0.18f),
            size = Size(size.width * 0.72f, size.height * 0.56f),
            style = Stroke(width = 2.2f, pathEffect = dash)
        )
        drawCircle(
            color = tint,
            radius = 3.2f,
            center = Offset(size.width * 0.5f, size.height * 0.74f),
            style = Stroke(width = 2f)
        )
        drawLine(
            color = tint,
            start = Offset(size.width * 0.54f, size.height * 0.76f),
            end = Offset(size.width * 0.78f, size.height * 0.88f),
            strokeWidth = 2f,
            cap = StrokeCap.Round
        )
    }
}

@Composable
private fun EraserIcon() {
    Canvas(modifier = Modifier.size(width = 22.dp, height = 38.dp)) {
        // Gray handle
        drawRect(
            color = Color(0xFFD1D5DB),
            topLeft = Offset(3f, 2f),
            size = Size(size.width - 6f, size.height * 0.56f)
        )
        // White collar
        drawRect(
            color = Color.White,
            topLeft = Offset(3f, size.height * 0.56f),
            size = Size(size.width - 6f, size.height * 0.15f)
        )
        // Pink tip
        drawRect(
            color = Color(0xFFE879F9),
            topLeft = Offset(3f, size.height * 0.71f),
            size = Size(size.width - 6f, size.height * 0.22f)
        )
        drawRect(
            color = Color(0xFF334155),
            topLeft = Offset(3f, 2f),
            size = Size(size.width - 6f, size.height * 0.91f),
            style = Stroke(width = 2f)
        )
        drawLine(Color(0xFF334155), Offset(3f, size.height * 0.56f), Offset(size.width - 3f, size.height * 0.56f), strokeWidth = 1.6f)
        drawLine(Color(0xFF334155), Offset(3f, size.height * 0.71f), Offset(size.width - 3f, size.height * 0.71f), strokeWidth = 1.6f)
    }
}

@Composable
private fun WordStylusPenIcon(pen: DrawPenSpec, elevated: Boolean) {
    val barrelColor = parseHexColor(pen.colorHex, WriterBlue)
    val yShift = if (elevated) (-2).dp else 2.dp
    Canvas(
        modifier = Modifier
            .offset(y = yShift)
            .size(width = 22.dp, height = 40.dp)
    ) {
        val w = size.width
        val h = size.height
        val tipY = h * 0.62f
        // Barrel
        if (pen.isSparkle) {
            drawRect(
                brush = Brush.verticalGradient(listOf(Color(0xFF60A5FA), Color(0xFF1D4ED8), Color(0xFF312E81))),
                topLeft = Offset(w * 0.2f, 2f),
                size = Size(w * 0.6f, tipY - 2f)
            )
        } else {
            drawRect(
                color = barrelColor,
                topLeft = Offset(w * 0.2f, 2f),
                size = Size(w * 0.6f, tipY - 2f)
            )
        }
        drawRect(
            color = Color(0xFF1E293B),
            topLeft = Offset(w * 0.2f, 2f),
            size = Size(w * 0.6f, tipY - 2f),
            style = Stroke(width = 1.6f)
        )
        // Tip geometry based on pen kind
        val tipPath = Path().apply {
            when (pen.kind) {
                DrawPenKind.HIGHLIGHTER -> {
                    moveTo(w * 0.22f, tipY)
                    lineTo(w * 0.78f, tipY)
                    lineTo(w * 0.72f, h * 0.84f)
                    lineTo(w * 0.28f, h * 0.92f)
                    close()
                }
                else -> {
                    moveTo(w * 0.2f, tipY)
                    lineTo(w * 0.8f, tipY)
                    lineTo(w * 0.5f, h * 0.93f)
                    close()
                }
            }
        }
        drawPath(tipPath, color = if (pen.kind == DrawPenKind.HIGHLIGHTER) barrelColor else Color.White)
        drawPath(tipPath, color = Color(0xFF1E293B), style = Stroke(width = 1.6f, join = StrokeJoin.Round))
        if (pen.kind != DrawPenKind.HIGHLIGHTER) {
            drawCircle(
                color = barrelColor,
                radius = 2.6f,
                center = Offset(w * 0.5f, h * 0.86f)
            )
        }
        if (pen.isSparkle) {
            drawCircle(color = Color.White, radius = 2.2f, center = Offset(w * 0.35f, h * 0.25f))
            drawCircle(color = Color(0xFFFDE047), radius = 1.8f, center = Offset(w * 0.65f, h * 0.42f))
        }
    }
}

/**
 * Paper background ruled / grid / dot overlay (Draw → Edit → Format Background).
 */
@Composable
fun DrawBackgroundPatternOverlay(
    style: DrawBackgroundStyle,
    lineColorHex: String,
    isDarkPaper: Boolean,
    modifier: Modifier = Modifier
) {
    if (style == DrawBackgroundStyle.NONE) return
    val baseColor = parseHexColor(lineColorHex, Color(0xFF93C5FD))
    val paintColor = if (isDarkPaper) baseColor.copy(alpha = 0.28f) else baseColor.copy(alpha = 0.55f)
    Canvas(modifier = modifier) {
        val step = style.spacingDp.dp.toPx()
        if (style.isDots) {
            var y = step
            while (y < size.height) {
                var x = step
                while (x < size.width) {
                    drawCircle(paintColor, radius = 1.7f, center = Offset(x, y))
                    x += step
                }
                y += step
            }
        } else {
            var y = step
            while (y < size.height) {
                drawLine(paintColor, Offset(0f, y), Offset(size.width, y), strokeWidth = 1f)
                y += step
            }
            if (style.isGrid) {
                var x = step
                while (x < size.width) {
                    drawLine(paintColor, Offset(x, 0f), Offset(x, size.height), strokeWidth = 1f)
                    x += step
                }
            }
        }
    }
}

/**
 * Live interactive ink layer rendered over the Word paper sheet.
 * When activeTool == PEN / ERASER / LASSO and drawing is enabled, captures drags smoothly.
 * When activeTool == SELECT, lets all taps pass directly through to text editing!
 */
@Composable
fun DrawInkCanvasOverlay(
    state: WriterDrawState,
    drawingEnabled: Boolean,
    onAddStroke: (InkStroke) -> Unit,
    onEraseNear: (Offset) -> Unit,
    onLassoDelete: (List<InkPoint>) -> Unit,
    modifier: Modifier = Modifier
) {
    var activePoints by remember { mutableStateOf<List<InkPoint>>(emptyList()) }
    val lassoPathPoints = remember { mutableStateListOf<InkPoint>() }

    // Ink Replay animation step
    val visibleStrokes = if (state.isReplaying) {
        state.strokes.take(state.replayVisibleCount.coerceAtLeast(0))
    } else {
        state.strokes
    }

    val interactive = drawingEnabled && state.activeTool != DrawToolType.SELECT

    Canvas(
        modifier = modifier.then(
            if (interactive) {
                Modifier.pointerInput(state.activeTool, state.activePenId, state.showRuler, state.rulerYOffset, state.rulerAngleDeg) {
                    detectDragGestures(
                        onDragStart = { start ->
                            when (state.activeTool) {
                                DrawToolType.PEN -> activePoints = listOf(InkPoint(start.x, start.y))
                                DrawToolType.ERASER -> onEraseNear(start)
                                DrawToolType.LASSO -> {
                                    lassoPathPoints.clear()
                                    lassoPathPoints.add(InkPoint(start.x, start.y))
                                }
                                DrawToolType.SELECT -> Unit
                            }
                        },
                        onDrag = { change, _ ->
                            change.consume()
                            val pt = change.position
                            when (state.activeTool) {
                                DrawToolType.PEN -> activePoints = activePoints + InkPoint(pt.x, pt.y)
                                DrawToolType.ERASER -> onEraseNear(pt)
                                DrawToolType.LASSO -> lassoPathPoints.add(InkPoint(pt.x, pt.y))
                                DrawToolType.SELECT -> Unit
                            }
                        },
                        onDragEnd = {
                            when (state.activeTool) {
                                DrawToolType.PEN -> {
                                    if (activePoints.size >= 2) {
                                        val pen = state.activePen
                                        onAddStroke(
                                            InkStroke(
                                                points = activePoints,
                                                colorHex = pen.colorHex,
                                                strokeWidth = pen.strokeWidthDp,
                                                alpha = pen.alpha,
                                                isSparkle = pen.isSparkle
                                            )
                                        )
                                    }
                                    activePoints = emptyList()
                                }
                                DrawToolType.LASSO -> {
                                    if (lassoPathPoints.size >= 3) {
                                        onLassoDelete(lassoPathPoints.toList())
                                    }
                                    lassoPathPoints.clear()
                                }
                                else -> Unit
                            }
                        },
                        onDragCancel = {
                            activePoints = emptyList()
                            lassoPathPoints.clear()
                        }
                    )
                }
            } else {
                Modifier
            }
        )
    ) {
        fun drawInkStroke(stroke: InkStroke) {
            if (stroke.points.size < 2) return
            val path = Path().apply {
                moveTo(stroke.points.first().x, stroke.points.first().y)
                for (i in 1 until stroke.points.size) {
                    val prev = stroke.points[i - 1]
                    val cur = stroke.points[i]
                    quadraticTo(prev.x, prev.y, (prev.x + cur.x) / 2f, (prev.y + cur.y) / 2f)
                }
                val last = stroke.points.last()
                lineTo(last.x, last.y)
            }
            val color = parseHexColor(stroke.colorHex, Color.Black).copy(alpha = stroke.alpha)
            val widthPx = stroke.strokeWidth.dp.toPx()
            if (stroke.isSparkle) {
                drawPath(
                    path = path,
                    brush = Brush.linearGradient(
                        listOf(Color(0xFF3B82F6), Color(0xFF8B5CF6), Color(0xFFEC4899), Color(0xFF06B6D4))
                    ),
                    style = Stroke(width = widthPx, cap = StrokeCap.Round, join = StrokeJoin.Round)
                )
            } else {
                drawPath(
                    path = path,
                    color = color,
                    style = Stroke(width = widthPx, cap = StrokeCap.Round, join = StrokeJoin.Round)
                )
            }
        }

        visibleStrokes.forEach { drawInkStroke(it) }

        if (activePoints.size >= 2) {
            val pen = state.activePen
            drawInkStroke(
                InkStroke(
                    points = activePoints,
                    colorHex = pen.colorHex,
                    strokeWidth = pen.strokeWidthDp,
                    alpha = pen.alpha,
                    isSparkle = pen.isSparkle
                )
            )
        }

        if (lassoPathPoints.size >= 2) {
            val lp = Path().apply {
                moveTo(lassoPathPoints.first().x, lassoPathPoints.first().y)
                lassoPathPoints.drop(1).forEach { lineTo(it.x, it.y) }
            }
            drawPath(
                path = lp,
                color = WriterBlue,
                style = Stroke(width = 2.dp.toPx(), pathEffect = PathEffect.dashPathEffect(floatArrayOf(8f, 6f), 0f))
            )
        }
    }
}

/**
 * Interactive rotatable/draggable drawing ruler stencil overlay (Draw → Stencils → Ruler).
 */
@Composable
fun DrawRulerStencilOverlay(
    yOffsetPx: Float,
    angleDeg: Float,
    onMoveY: (Float) -> Unit,
    onRotate: (Float) -> Unit,
    onClose: () -> Unit
) {
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .offset { IntOffset(0, yOffsetPx.roundToInt()) }
            .rotate(angleDeg)
            .pointerInput(Unit) {
                detectDragGestures { change, dragAmount ->
                    change.consume()
                    onMoveY(dragAmount.y)
                }
            }
            .padding(horizontal = 8.dp)
            .testTag("draw_ruler_stencil")
    ) {
        Surface(
            color = Color(0xFFF8FAFC).copy(alpha = 0.88f),
            border = BorderStroke(1.dp, Color(0xFF64748B).copy(alpha = 0.6f)),
            shape = RoundedCornerShape(4.dp),
            shadowElevation = 4.dp,
            modifier = Modifier.fillMaxWidth().height(54.dp)
        ) {
            Box(Modifier.fillMaxSize()) {
                Canvas(modifier = Modifier.fillMaxSize()) {
                    val step = 12.dp.toPx()
                    var x = 8.dp.toPx()
                    var idx = 0
                    while (x < size.width - 8.dp.toPx()) {
                        val tickH = if (idx % 4 == 0) 14.dp.toPx() else if (idx % 2 == 0) 9.dp.toPx() else 5.dp.toPx()
                        drawLine(Color(0xFF334155), Offset(x, 0f), Offset(x, tickH), strokeWidth = 1.2f)
                        drawLine(Color(0xFF334155), Offset(x, size.height), Offset(x, size.height - tickH), strokeWidth = 1.2f)
                        x += step
                        idx++
                    }
                }
                Row(
                    modifier = Modifier.align(Alignment.Center).background(Color.White.copy(alpha = 0.85f), RoundedCornerShape(12.dp)).padding(horizontal = 6.dp, vertical = 2.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    Text(
                        "${angleDeg.roundToInt()}°",
                        style = MaterialTheme.typography.labelSmall.copy(fontFamily = JetBrainsMonoFontFamily, fontWeight = FontWeight.Bold),
                        color = WriterBlue
                    )
                    listOf(-15f, 15f).forEach { delta ->
                        Text(
                            if (delta < 0) "↺" else "↻",
                            style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                            color = MaterialTheme.colorScheme.onSurface,
                            modifier = Modifier
                                .clickable { onRotate((angleDeg + delta) % 360f) }
                                .padding(horizontal = 6.dp, vertical = 2.dp)
                        )
                    }
                    Icon(
                        Icons.Rounded.Close,
                        contentDescription = "Hide ruler",
                        tint = Color(0xFF64748B),
                        modifier = Modifier
                            .size(16.dp)
                            .clickable(onClick = onClose)
                    )
                }
            }
        }
    }
}

fun detectStrokeDistance(stroke: InkStroke, point: Offset): Float =
    stroke.points.minOfOrNull { p -> hypot(p.x - point.x, p.y - point.y) } ?: Float.MAX_VALUE

fun isStrokeInsideLasso(stroke: InkStroke, lasso: List<InkPoint>): Boolean {
    if (lasso.size < 3 || stroke.points.isEmpty()) return false
    val minX = lasso.minOf { it.x }
    val maxX = lasso.maxOf { it.x }
    val minY = lasso.minOf { it.y }
    val maxY = lasso.maxOf { it.y }
    val mid = stroke.points[stroke.points.size / 2]
    return mid.x in minX..maxX && mid.y in minY..maxY
}

fun classifyInkToShape(stroke: InkStroke?): String {
    if (stroke == null || stroke.points.size < 4) return "RECTANGLE"
    val minX = stroke.points.minOf { it.x }
    val maxX = stroke.points.maxOf { it.x }
    val minY = stroke.points.minOf { it.y }
    val maxY = stroke.points.maxOf { it.y }
    val w = max(1f, maxX - minX)
    val h = max(1f, maxY - minY)
    val start = stroke.points.first()
    val end = stroke.points.last()
    val closedDist = hypot(start.x - end.x, start.y - end.y)
    val diag = hypot(w, h)
    return when {
        h < w * 0.22f || w < h * 0.22f -> "LINE"
        closedDist > diag * 0.45f -> "ARROW"
        abs(w - h) < diag * 0.28f -> "CIRCLE"
        else -> "RECTANGLE"
    }
}

@Composable
fun DrawAddPenDialog(
    initialKind: DrawPenKind,
    onDismiss: () -> Unit,
    onAdd: (DrawPenSpec) -> Unit
) {
    val swatches = listOf("#0F172A", "#2563EB", "#DC2626", "#15803D", "#7C3AED", "#EA580C", "#0D9488", "#FACC15")
    var chosenColor by remember { mutableStateOf(if (initialKind == DrawPenKind.HIGHLIGHTER) "#FACC15" else "#7C3AED") }
    var thickness by remember {
        mutableFloatStateOf(
            when (initialKind) {
                DrawPenKind.HIGHLIGHTER -> 14f
                DrawPenKind.BRUSH -> 6f
                DrawPenKind.PENCIL -> 1.8f
                else -> 3f
            }
        )
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Add ${initialKind.label}") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                Text("Color", style = MaterialTheme.typography.labelLarge)
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    swatches.forEach { hex ->
                        val active = chosenColor == hex
                        Box(
                            modifier = Modifier
                                .size(30.dp)
                                .clip(CircleShape)
                                .background(parseHexColor(hex, Color.Black))
                                .border(if (active) 2.5.dp else 1.dp, if (active) WriterBlue else Color(0xFFCBD5E1), CircleShape)
                                .clickable { chosenColor = hex }
                        )
                    }
                }
                Text("Thickness: ${thickness.roundToInt()} dp", style = MaterialTheme.typography.labelLarge)
                Slider(value = thickness, onValueChange = { thickness = it }, valueRange = 1.2f..22f)
            }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Cancel") } },
        confirmButton = {
            Button(
                onClick = {
                    val spec = DrawPenSpec(
                        id = "custom_${UUID.randomUUID().toString().take(6)}",
                        label = "Custom ${initialKind.label}",
                        kind = initialKind,
                        colorHex = chosenColor,
                        strokeWidthDp = thickness,
                        alpha = if (initialKind == DrawPenKind.HIGHLIGHTER) 0.42f else 1f
                    )
                    onAdd(spec)
                }
            ) { Text("Add Pen") }
        }
    )
}

@Composable
fun DrawInkToMathDialog(
    onDismiss: () -> Unit,
    onInsertEquation: (String) -> Unit
) {
    var formula by remember { mutableStateOf("x = (-b ± √(b² - 4ac)) / 2a") }
    val presets = listOf(
        "Quadratic" to "x = (-b ± √(b² - 4ac)) / 2a",
        "Pythagorean" to "a² + b² = c²",
        "Area of Circle" to "A = πr²",
        "Integral" to "∫ f(x) dx = F(x) + C",
        "Summation" to "∑(i=1..n) i = n(n + 1) / 2"
    )
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Ink to Math") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text("Convert handwritten math or select a formula to insert onto your page:", style = MaterialTheme.typography.bodySmall)
                OutlinedTextField(
                    value = formula,
                    onValueChange = { formula = it },
                    label = { Text("Equation") },
                    modifier = Modifier.fillMaxWidth()
                )
                Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    presets.forEach { (name, expr) ->
                        OutlinedButton(
                            onClick = { formula = expr },
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Text("$name:  $expr", maxLines = 1)
                        }
                    }
                }
            }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Cancel") } },
        confirmButton = {
            Button(onClick = { onInsertEquation(formula.ifBlank { "E = mc²" }) }) {
                Text("Insert Equation")
            }
        }
    )
}

@Composable
fun DrawInkHelpDialog(onDismiss: () -> Unit) {
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Draw & Ink Guide") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text("• Select: Return to normal typing and click anywhere on the paper.", style = MaterialTheme.typography.bodySmall)
                Text("• Pens & Highlighter: Pick any pen in Drawing Tools and sketch directly with your finger or stylus.", style = MaterialTheme.typography.bodySmall)
                Text("• + Add ▾: Create custom Pencils, Pens, Highlighters, or Fountain Pens with your preferred color and thickness.", style = MaterialTheme.typography.bodySmall)
                Text("• Eraser & Lasso: Drag Eraser over strokes to remove them, or circle multiple strokes with Lasso Select.", style = MaterialTheme.typography.bodySmall)
                Text("• Ruler Stencil: Drag vertically or tap ↺ / ↻ to rotate the drawing guide.", style = MaterialTheme.typography.bodySmall)
                Text("• Format Background: Switch between ruled lines, graph grids, and dot grids.", style = MaterialTheme.typography.bodySmall)
                Text("• Ink to Shape / Math & Replay: Convert strokes to clean shapes or equations and replay drawings anytime.", style = MaterialTheme.typography.bodySmall)
            }
        },
        confirmButton = { Button(onClick = onDismiss) { Text("Got It") } }
    )
}
