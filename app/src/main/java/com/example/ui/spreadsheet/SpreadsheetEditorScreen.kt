package com.example.ui.spreadsheet

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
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
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.FormatAlignLeft
import androidx.compose.material.icons.automirrored.rounded.FormatAlignRight
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.BarChart
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Comment
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.FormatAlignCenter
import androidx.compose.material.icons.rounded.FormatBold
import androidx.compose.material.icons.rounded.FormatItalic
import androidx.compose.material.icons.rounded.Functions
import androidx.compose.material.icons.rounded.IosShare
import androidx.compose.material.icons.rounded.ShowChart
import androidx.compose.material.icons.rounded.SortByAlpha
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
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
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.CellNumberFormat
import com.example.data.DocComment
import com.example.data.DocumentExporter
import com.example.data.OfficeDocument
import com.example.data.SheetCell
import com.example.data.SpreadsheetEngine
import com.example.ui.components.CommentsInspectorPane
import com.example.ui.components.OfficeStatusBar
import com.example.ui.components.RibbonActionChip
import com.example.ui.components.RibbonDivider
import com.example.ui.components.RibbonSurface
import com.example.ui.components.RibbonTabBar
import com.example.ui.theme.JetBrainsMonoFontFamily
import com.example.ui.theme.LocalOfficeChromeColors
import com.example.ui.theme.PaperInk
import com.example.ui.theme.PaperWhite
import com.example.ui.theme.SheetGreen
import com.example.ui.theme.SlidesOrange
import com.example.ui.theme.WriterBlue
import com.example.ui.theme.parseHexColor
import kotlin.math.max

private val sheetRibbonTabs = listOf("Home", "Formulas", "Data", "Insert", "View")
private val fillSwatches = listOf("", "#ECFDF5", "#EFF6FF", "#FEF3C7", "#FEE2E2", "#F1F5F9")
private val chartColors = listOf(SheetGreen, WriterBlue, SlidesOrange, Color(0xFF8B5CF6), Color(0xFF0D9488), Color(0xFFDC2626))

private enum class ChartKind(val label: String) { BAR("Bar Chart"), LINE("Line Chart"), DONUT("Donut") }

@Composable
fun SpreadsheetEditorScreen(
    doc: OfficeDocument,
    cells: List<SheetCell>,
    comments: List<DocComment>,
    isSaving: Boolean,
    ribbonCompact: Boolean,
    onSaveCell: (SheetCell) -> Unit,
    onAddSheetTab: () -> Unit,
    onSortColumn: (sheetName: String, col: Int, ascending: Boolean) -> Unit,
    onZoomChange: (Long) -> Unit,
    onAddComment: (String, String) -> Unit,
    onToggleCommentResolved: (DocComment) -> Unit,
    onDeleteComment: (String) -> Unit,
    onToast: (String) -> Unit
) {
    val context = LocalContext.current
    val chrome = LocalOfficeChromeColors.current
    val sheetNames = doc.sheetNames.ifEmpty { listOf("Sheet1") }

    var activeSheet by remember(doc.id, sheetNames) { mutableStateOf(sheetNames.first()) }
    var ribbonTab by remember { mutableStateOf("Home") }
    var selRow by remember { mutableIntStateOf(1) }
    var selCol by remember { mutableIntStateOf(1) }
    var formulaText by remember { mutableStateOf("") }
    var showFormulas by remember { mutableStateOf(false) }
    var showGridlines by remember { mutableStateOf(true) }
    var showChart by remember { mutableStateOf(false) }
    var chartKind by remember { mutableStateOf(ChartKind.BAR) }
    var showComments by remember { mutableStateOf(false) }
    var showFnMenu by remember { mutableStateOf(false) }

    val sheetCells = remember(cells, activeSheet) {
        cells.filter { it.sheetName == activeSheet }
    }
    val cellByCoord = remember(sheetCells) {
        sheetCells.associateBy { Pair(it.row.toInt(), it.col.toInt()) }
    }
    val rawGridMap = remember(sheetCells) {
        sheetCells.associate { Pair(it.row.toInt(), it.col.toInt()) to it.rawValue }
    }

    val selectedCell = cellByCoord[Pair(selRow, selCol)]
    LaunchedEffect(selRow, selCol, selectedCell?.rawValue, activeSheet) {
        formulaText = selectedCell?.rawValue ?: ""
    }

    fun commitFormula(value: String) {
        val base = selectedCell ?: SheetCell(sheetName = activeSheet, row = selRow.toLong(), col = selCol.toLong())
        onSaveCell(base.copy(rawValue = value))
    }

    fun updateSelectedStyle(transform: (SheetCell) -> SheetCell) {
        val base = selectedCell ?: SheetCell(sheetName = activeSheet, row = selRow.toLong(), col = selCol.toLong())
        onSaveCell(transform(base))
    }

    val selectedColNums = remember(rawGridMap, selCol) {
        (0 until SpreadsheetEngine.DEFAULT_ROWS).mapNotNull { r ->
            rawGridMap[Pair(r, selCol)]?.let { raw ->
                SpreadsheetEngine.evaluateNumberOrNull(raw, rawGridMap)
            }
        }
    }

    val colWidthDp = (114 * (doc.zoomPercent / 100f)).coerceIn(82f, 168f).dp
    val rowHeightDp = (38 * (doc.zoomPercent / 100f)).coerceIn(32f, 52f).dp

    val horizontalScroll = rememberScrollState()

    Column(modifier = Modifier.fillMaxSize().background(chrome.canvas)) {
        // Ribbon Tabs
        RibbonTabBar(
            tabs = sheetRibbonTabs,
            selectedTab = ribbonTab,
            accent = SheetGreen,
            onSelect = { ribbonTab = it },
            trailingContent = {
                IconButton(onClick = { showComments = !showComments }) {
                    Icon(
                        Icons.Rounded.Comment,
                        contentDescription = "Comments",
                        tint = if (showComments) SheetGreen else MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.size(18.dp)
                    )
                }
            }
        )

        // Ribbon Toolbar
        RibbonSurface(compact = ribbonCompact) {
            when (ribbonTab) {
                "Home" -> {
                    RibbonActionChip("B", Icons.Rounded.FormatBold, selectedCell?.bold == true, SheetGreen) {
                        updateSelectedStyle { it.copy(bold = !it.bold) }
                    }
                    RibbonActionChip("I", Icons.Rounded.FormatItalic, selectedCell?.italic == true, SheetGreen) {
                        updateSelectedStyle { it.copy(italic = !it.italic) }
                    }
                    RibbonDivider()
                    RibbonActionChip("L", Icons.AutoMirrored.Rounded.FormatAlignLeft, selectedCell?.align == "LEFT", SheetGreen) {
                        updateSelectedStyle { it.copy(align = "LEFT") }
                    }
                    RibbonActionChip("C", Icons.Rounded.FormatAlignCenter, selectedCell?.align == "CENTER", SheetGreen) {
                        updateSelectedStyle { it.copy(align = "CENTER") }
                    }
                    RibbonActionChip("R", Icons.AutoMirrored.Rounded.FormatAlignRight, selectedCell?.align == "RIGHT", SheetGreen) {
                        updateSelectedStyle { it.copy(align = "RIGHT") }
                    }
                    RibbonDivider()
                    CellNumberFormat.entries.forEach { fmt ->
                        val short = when (fmt) {
                            CellNumberFormat.CURRENCY -> "$"
                            CellNumberFormat.PERCENT -> "%"
                            CellNumberFormat.INTEGER -> "123"
                            CellNumberFormat.DECIMAL -> "0.00"
                            CellNumberFormat.GENERAL -> "Gen"
                        }
                        RibbonActionChip(short, selected = selectedCell?.format == fmt, accent = SheetGreen) {
                            updateSelectedStyle { it.copy(numberFormat = fmt.name) }
                        }
                    }
                    RibbonDivider()
                    fillSwatches.forEach { hex ->
                        Surface(
                            shape = CircleShape,
                            color = if (hex.isEmpty()) PaperWhite else parseHexColor(hex, PaperWhite),
                            border = BorderStroke(1.dp, chrome.borderStrong),
                            modifier = Modifier
                                .minimumInteractiveComponentSize()
                                .size(22.dp)
                                .clickable { updateSelectedStyle { it.copy(bgColorHex = hex) } }
                        ) {}
                    }
                    RibbonDivider()
                    RibbonActionChip("Clear", Icons.Rounded.DeleteOutline, accent = Color(0xFFDC2626)) {
                        commitFormula("")
                        formulaText = ""
                    }
                }
                "Formulas" -> {
                    listOf(
                        "AutoSum Σ" to "=SUM(B2:B5)",
                        "AVERAGE" to "=AVERAGE(B2:B5)",
                        "MIN" to "=MIN(B2:B5)",
                        "MAX" to "=MAX(B2:B5)",
                        "COUNT" to "=COUNT(B2:B5)",
                        "IF" to "=IF(B2>100000,\"High\",\"Normal\")"
                    ).forEach { (label, expr) ->
                        RibbonActionChip(label, Icons.Rounded.Functions, accent = SheetGreen) {
                            formulaText = expr
                            commitFormula(expr)
                        }
                    }
                    RibbonDivider()
                    RibbonActionChip("Show Formulas", selected = showFormulas, accent = SheetGreen) {
                        showFormulas = !showFormulas
                    }
                }
                "Data" -> {
                    RibbonActionChip("Sort A → Z", Icons.Rounded.SortByAlpha, accent = SheetGreen) {
                        onSortColumn(activeSheet, selCol, true)
                    }
                    RibbonActionChip("Sort Z → A", Icons.Rounded.SortByAlpha, accent = SheetGreen) {
                        onSortColumn(activeSheet, selCol, false)
                    }
                    RibbonDivider()
                    Text(
                        "Active Col: ${SpreadsheetEngine.colLabel(selCol)} (${selectedColNums.size} numeric cells)",
                        style = MaterialTheme.typography.labelMedium,
                        color = chrome.textMuted
                    )
                }
                "Insert" -> {
                    RibbonActionChip("Bar Chart", Icons.Rounded.BarChart, showChart && chartKind == ChartKind.BAR, SheetGreen, testTag = "sheet_bar_chart_button") {
                        chartKind = ChartKind.BAR
                        showChart = true
                    }
                    RibbonActionChip("Line Chart", Icons.Rounded.ShowChart, showChart && chartKind == ChartKind.LINE, SheetGreen) {
                        chartKind = ChartKind.LINE
                        showChart = true
                    }
                    RibbonActionChip("Donut Chart", Icons.Rounded.BarChart, showChart && chartKind == ChartKind.DONUT, SheetGreen) {
                        chartKind = ChartKind.DONUT
                        showChart = true
                    }
                    if (showChart) {
                        RibbonActionChip("Hide Chart", Icons.Rounded.Close, accent = chrome.textMuted) {
                            showChart = false
                        }
                    }
                }
                "View" -> {
                    RibbonActionChip("Gridlines", selected = showGridlines, accent = SheetGreen) {
                        showGridlines = !showGridlines
                    }
                    RibbonActionChip("Show Chart", Icons.Rounded.BarChart, showChart, SheetGreen) {
                        showChart = !showChart
                    }
                    RibbonActionChip("Export CSV", Icons.Rounded.IosShare, accent = SheetGreen, testTag = "sheet_export_csv") {
                        DocumentExporter.exportSpreadsheetCsv(context, doc, activeSheet, cells)
                            .onSuccess { onToast("Exported ${it.name}") }
                            .onFailure { onToast("Export failed: ${it.localizedMessage}") }
                    }
                }
            }
        }

        // Formula Bar (Address Badge | fx picker | Input | Check/Cancel)
        Surface(
            color = MaterialTheme.colorScheme.surface,
            border = BorderStroke(1.dp, chrome.border),
            modifier = Modifier.fillMaxWidth()
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 10.dp, vertical = 4.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Surface(
                    shape = RoundedCornerShape(6.dp),
                    color = SheetGreen.copy(alpha = 0.10f),
                    border = BorderStroke(1.dp, SheetGreen.copy(alpha = 0.4f))
                ) {
                    Text(
                        text = SpreadsheetEngine.cellAddress(selRow, selCol),
                        style = MaterialTheme.typography.labelLarge.copy(fontFamily = JetBrainsMonoFontFamily),
                        color = SheetGreen,
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp)
                    )
                }

                Box {
                    IconButton(onClick = { showFnMenu = true }, modifier = Modifier.testTag("formula_fx_button")) {
                        Icon(Icons.Rounded.Functions, contentDescription = "Insert formula", tint = SheetGreen)
                    }
                    DropdownMenu(expanded = showFnMenu, onDismissRequest = { showFnMenu = false }) {
                        listOf("=SUM(B2:B5)", "=AVERAGE(B2:B5)", "=MIN(B2:B5)", "=MAX(B2:B5)", "=COUNT(B2:B5)", "=ROUND(B2,2)").forEach { expr ->
                            DropdownMenuItem(
                                text = { Text(expr, fontFamily = JetBrainsMonoFontFamily) },
                                onClick = {
                                    showFnMenu = false
                                    formulaText = expr
                                    commitFormula(expr)
                                }
                            )
                        }
                    }
                }

                Box(
                    modifier = Modifier
                        .weight(1f)
                        .clip(RoundedCornerShape(6.dp))
                        .background(chrome.ribbon)
                        .border(1.dp, chrome.border, RoundedCornerShape(6.dp))
                        .padding(horizontal = 10.dp, vertical = 9.dp)
                ) {
                    BasicTextField(
                        value = formulaText,
                        onValueChange = { formulaText = it },
                        singleLine = true,
                        textStyle = TextStyle(
                            fontFamily = JetBrainsMonoFontFamily,
                            fontSize = 13.sp,
                            color = MaterialTheme.colorScheme.onSurface
                        ),
                        cursorBrush = SolidColor(SheetGreen),
                        modifier = Modifier.fillMaxWidth().testTag("formula_bar_input"),
                        decorationBox = { inner ->
                            if (formulaText.isEmpty()) {
                                Text("Enter value or formula (e.g. =SUM(B2:B5))", style = MaterialTheme.typography.bodySmall, color = chrome.textMuted)
                            }
                            inner()
                        }
                    )
                }

                IconButton(onClick = { formulaText = selectedCell?.rawValue ?: "" }) {
                    Icon(Icons.Rounded.Close, contentDescription = "Cancel edit", tint = chrome.textMuted, modifier = Modifier.size(18.dp))
                }
                IconButton(onClick = { commitFormula(formulaText) }, modifier = Modifier.testTag("formula_commit_button")) {
                    Icon(Icons.Rounded.Check, contentDescription = "Commit cell", tint = SheetGreen, modifier = Modifier.size(20.dp))
                }
            }
        }

        // Main Workspace: Grid + Optional Live Chart + Optional Comments
        Row(modifier = Modifier.weight(1f).fillMaxWidth()) {
            Column(modifier = Modifier.weight(1f).fillMaxHeight()) {
                // Live Native Canvas Chart Panel
                AnimatedVisibility(visible = showChart) {
                    LiveSpreadsheetChartCard(
                        sheetName = activeSheet,
                        rawGridMap = rawGridMap,
                        chartKind = chartKind,
                        onClose = { showChart = false }
                    )
                }

                // Spreadsheet Grid
                Column(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxWidth()
                        .background(PaperWhite)
                ) {
                    // Sticky Column Header Row
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .background(Color(0xFFF1F5F9))
                    ) {
                        // Corner box
                        Box(
                            modifier = Modifier
                                .width(46.dp)
                                .height(34.dp)
                                .border(0.5.dp, Color(0xFFCBD5E1)),
                            contentAlignment = Alignment.Center
                        ) {
                            Text("◢", fontSize = 10.sp, color = Color(0xFF94A3B8))
                        }
                        Row(modifier = Modifier.horizontalScroll(horizontalScroll)) {
                            for (c in 0 until SpreadsheetEngine.DEFAULT_COLS) {
                                val isColSelected = c == selCol
                                Box(
                                    modifier = Modifier
                                        .width(colWidthDp)
                                        .height(34.dp)
                                        .background(if (isColSelected) SheetGreen.copy(alpha = 0.14f) else Color(0xFFF1F5F9))
                                        .border(0.5.dp, Color(0xFFCBD5E1))
                                        .clickable { selCol = c },
                                    contentAlignment = Alignment.Center
                                ) {
                                    Text(
                                        text = SpreadsheetEngine.colLabel(c),
                                        style = MaterialTheme.typography.labelMedium.copy(
                                            fontWeight = if (isColSelected) FontWeight.Bold else FontWeight.SemiBold,
                                            fontFamily = JetBrainsMonoFontFamily
                                        ),
                                        color = if (isColSelected) SheetGreen else Color(0xFF475569)
                                    )
                                }
                            }
                        }
                    }

                    // Scrollable Data Rows
                    LazyColumn(modifier = Modifier.weight(1f).fillMaxWidth()) {
                        items(SpreadsheetEngine.DEFAULT_ROWS) { r ->
                            val isRowSelected = r == selRow
                            Row(modifier = Modifier.fillMaxWidth()) {
                                // Row Header
                                Box(
                                    modifier = Modifier
                                        .width(46.dp)
                                        .height(rowHeightDp)
                                        .background(if (isRowSelected) SheetGreen.copy(alpha = 0.14f) else Color(0xFFF8FAFC))
                                        .border(0.5.dp, Color(0xFFCBD5E1))
                                        .clickable { selRow = r },
                                    contentAlignment = Alignment.Center
                                ) {
                                    Text(
                                        text = "${r + 1}",
                                        style = MaterialTheme.typography.labelSmall.copy(fontFamily = JetBrainsMonoFontFamily),
                                        color = if (isRowSelected) SheetGreen else Color(0xFF64748B)
                                    )
                                }
                                // Data Cells
                                Row(modifier = Modifier.horizontalScroll(horizontalScroll)) {
                                    for (c in 0 until SpreadsheetEngine.DEFAULT_COLS) {
                                        val cell = cellByCoord[Pair(r, c)]
                                        val active = r == selRow && c == selCol
                                        val display = cell?.let {
                                            SpreadsheetEngine.evaluateDisplay(
                                                rawValue = it.rawValue,
                                                format = it.format,
                                                gridMap = rawGridMap,
                                                showFormulas = showFormulas
                                            )
                                        } ?: ""
                                        val bg = if (cell?.bgColorHex?.isNotBlank() == true) {
                                            parseHexColor(cell.bgColorHex, PaperWhite)
                                        } else {
                                            if (r % 2 == 1 && !showGridlines) Color(0xFFF8FAFC) else PaperWhite
                                        }
                                        val textColor = if (display.startsWith("#")) Color(0xFFDC2626)
                                        else parseHexColor(cell?.textColorHex, PaperInk)

                                        val align = when (cell?.align) {
                                            "RIGHT" -> Alignment.CenterEnd
                                            "CENTER" -> Alignment.Center
                                            else -> Alignment.CenterStart
                                        }
                                        val tAlign = when (cell?.align) {
                                            "RIGHT" -> TextAlign.End
                                            "CENTER" -> TextAlign.Center
                                            else -> TextAlign.Start
                                        }

                                        Box(
                                            modifier = Modifier
                                                .width(colWidthDp)
                                                .height(rowHeightDp)
                                                .background(bg)
                                                .border(
                                                    width = if (active) 2.dp else if (showGridlines) 0.5.dp else 0.dp,
                                                    color = if (active) SheetGreen else Color(0xFFE2E8F0)
                                                )
                                                .clickable {
                                                    selRow = r
                                                    selCol = c
                                                }
                                                .padding(horizontal = 8.dp),
                                            contentAlignment = align
                                        ) {
                                            Text(
                                                text = display,
                                                fontSize = 12.sp,
                                                fontWeight = if (cell?.bold == true) FontWeight.Bold else FontWeight.Normal,
                                                fontStyle = if (cell?.italic == true) FontStyle.Italic else FontStyle.Normal,
                                                fontFamily = if (cell?.rawValue?.startsWith("=") == true || display.startsWith("$") || display.endsWith("%"))
                                                    JetBrainsMonoFontFamily else MaterialTheme.typography.bodySmall.fontFamily,
                                                color = textColor,
                                                textAlign = tAlign,
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }
                }

                // Multi-Sheet Tab Strip at Bottom
                Surface(
                    color = chrome.ribbon,
                    border = BorderStroke(1.dp, chrome.border),
                    modifier = Modifier.fillMaxWidth().height(42.dp)
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .horizontalScroll(rememberScrollState())
                            .padding(horizontal = 8.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        sheetNames.forEach { name ->
                            val selected = name == activeSheet
                            Surface(
                                shape = RoundedCornerShape(topStart = 8.dp, topEnd = 8.dp),
                                color = if (selected) PaperWhite else Color.Transparent,
                                border = if (selected) BorderStroke(1.dp, SheetGreen) else null,
                                modifier = Modifier
                                    .minimumInteractiveComponentSize()
                                    .clickable { activeSheet = name }
                                    .padding(horizontal = 12.dp, vertical = 6.dp)
                            ) {
                                Text(
                                    text = name,
                                    style = MaterialTheme.typography.labelMedium.copy(
                                        fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium
                                    ),
                                    color = if (selected) SheetGreen else MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                        IconButton(onClick = onAddSheetTab, modifier = Modifier.testTag("add_sheet_button")) {
                            Icon(Icons.Rounded.Add, contentDescription = "Add sheet tab", tint = SheetGreen, modifier = Modifier.size(18.dp))
                        }
                    }
                }
            }

            if (showComments) {
                CommentsInspectorPane(
                    comments = comments,
                    anchorPlaceholder = "$activeSheet!${SpreadsheetEngine.cellAddress(selRow, selCol)}",
                    accent = SheetGreen,
                    onAddComment = onAddComment,
                    onToggleResolved = onToggleCommentResolved,
                    onDeleteComment = onDeleteComment,
                    onClose = { showComments = false },
                    modifier = Modifier.width(280.dp)
                )
            }
        }

        val statsSummary = if (selectedColNums.isNotEmpty()) {
            val sum = SpreadsheetEngine.formatNumber(selectedColNums.sum(), CellNumberFormat.DECIMAL)
            val avg = SpreadsheetEngine.formatNumber(selectedColNums.average(), CellNumberFormat.DECIMAL)
            "Count: ${selectedColNums.size}  •  Sum: $sum  •  Avg: $avg"
        } else {
            "$activeSheet  •  ${sheetCells.size} cells"
        }

        OfficeStatusBar(
            leftSummary = statsSummary,
            isSaving = isSaving,
            zoomPercent = doc.zoomPercent,
            onZoomChange = onZoomChange,
            accent = SheetGreen
        )
    }
}

@Composable
private fun LiveSpreadsheetChartCard(
    sheetName: String,
    rawGridMap: Map<Pair<Int, Int>, String>,
    chartKind: ChartKind,
    onClose: () -> Unit
) {
    val chrome = LocalOfficeChromeColors.current
    // Extract (label, value) from columns A & B (skipping header row 0 and "Total" row)
    val points = remember(rawGridMap) {
        (1..12).mapNotNull { r ->
            val label = rawGridMap[Pair(r, 0)]?.takeIf { it.isNotBlank() && !it.equals("Total", true) } ?: return@mapNotNull null
            val rawNum = rawGridMap[Pair(r, 1)] ?: return@mapNotNull null
            val value = SpreadsheetEngine.evaluateNumberOrNull(rawNum, rawGridMap) ?: return@mapNotNull null
            label to value.coerceAtLeast(0.0)
        }
    }

    Surface(
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(1.dp, chrome.border),
        modifier = Modifier
            .fillMaxWidth()
            .padding(10.dp),
        shape = RoundedCornerShape(12.dp)
    ) {
        Column(modifier = Modifier.padding(14.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text("$sheetName — ${chartKind.label}", style = MaterialTheme.typography.titleSmall)
                IconButton(onClick = onClose) {
                    Icon(Icons.Rounded.Close, contentDescription = "Close chart", modifier = Modifier.size(16.dp))
                }
            }
            if (points.isEmpty()) {
                Text(
                    "Enter category labels in column A and numeric values in column B (rows 2+) to render a live chart.",
                    style = MaterialTheme.typography.bodySmall,
                    color = chrome.textMuted
                )
            } else {
                val maxVal = max(points.maxOf { it.second }, 1.0)
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(145.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(16.dp)
                ) {
                    Canvas(modifier = Modifier.weight(1.3f).fillMaxHeight().padding(vertical = 8.dp)) {
                        when (chartKind) {
                            ChartKind.BAR -> {
                                val slotW = size.width / points.size
                                val barW = slotW * 0.58f
                                points.forEachIndexed { idx, (_, v) ->
                                    val barH = ((v / maxVal) * size.height * 0.88f).toFloat()
                                    val left = idx * slotW + (slotW - barW) / 2f
                                    drawRoundRect(
                                        color = chartColors[idx % chartColors.size],
                                        topLeft = Offset(left, size.height - barH),
                                        size = Size(barW, barH),
                                        cornerRadius = androidx.compose.ui.geometry.CornerRadius(6f, 6f)
                                    )
                                }
                            }
                            ChartKind.LINE -> {
                                val path = Path()
                                val stepX = if (points.size > 1) size.width / (points.size - 1) else size.width / 2f
                                points.forEachIndexed { idx, (_, v) ->
                                    val x = idx * stepX
                                    val y = size.height - ((v / maxVal) * size.height * 0.82f).toFloat() - 8f
                                    if (idx == 0) path.moveTo(x, y) else path.lineTo(x, y)
                                    drawCircle(color = SheetGreen, radius = 6f, center = Offset(x, y))
                                }
                                drawPath(path = path, color = WriterBlue, style = Stroke(width = 3.5f))
                            }
                            ChartKind.DONUT -> {
                                val total = points.sumOf { it.second }.coerceAtLeast(1.0)
                                val diam = minOf(size.width, size.height) * 0.88f
                                val tl = Offset((size.width - diam) / 2f, (size.height - diam) / 2f)
                                var start = -90f
                                points.forEachIndexed { idx, (_, v) ->
                                    val sweep = ((v / total) * 360.0).toFloat()
                                    drawArc(
                                        color = chartColors[idx % chartColors.size],
                                        startAngle = start,
                                        sweepAngle = sweep,
                                        useCenter = false,
                                        topLeft = tl,
                                        size = Size(diam, diam),
                                        style = Stroke(width = 24f)
                                    )
                                    start += sweep
                                }
                            }
                        }
                    }

                    // Legend
                    Column(modifier = Modifier.weight(0.7f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        points.take(5).forEachIndexed { idx, (label, v) ->
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(10.dp)
                                        .clip(CircleShape)
                                        .background(chartColors[idx % chartColors.size])
                                )
                                Text(
                                    "$label: ${SpreadsheetEngine.formatNumber(v, CellNumberFormat.INTEGER)}",
                                    style = MaterialTheme.typography.labelSmall,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}
