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
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.BorderAll
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.FormatColorFill
import androidx.compose.material.icons.rounded.FormatLineSpacing
import androidx.compose.material.icons.rounded.KeyboardArrowDown
import androidx.compose.material.icons.rounded.Palette
import androidx.compose.material.icons.rounded.Style
import androidx.compose.material.icons.rounded.TextFields
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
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
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.ui.theme.LocalOfficeChromeColors
import com.example.ui.theme.WriterBlue
import com.example.ui.theme.parseHexColor

enum class WriterStyleSet(
    val label: String,
    val titleCaps: Boolean = false,
    val titleCentered: Boolean = false,
    val hasTopRule: Boolean = false,
    val hasBottomRule: Boolean = false,
    val shadedHeading: Boolean = false,
    val lineHeightMult: Float = 1.25f,
    val blockGapDp: Int = 8
) {
    DEFAULT("Default", lineHeightMult = 1.22f, blockGapDp = 8),
    BASIC_ELEGANT("Basic Elegant", titleCaps = true, hasTopRule = true, lineHeightMult = 1.32f, blockGapDp = 10),
    BASIC_SIMPLE("Basic Simple", lineHeightMult = 1.2f, blockGapDp = 6),
    BW_CLASSIC("B&W Classic", titleCaps = true, hasBottomRule = true, lineHeightMult = 1.28f, blockGapDp = 9),
    BW_MINIMAL("B&W Minimal", lineHeightMult = 1.22f, blockGapDp = 7),
    CASUAL("Casual", lineHeightMult = 1.38f, blockGapDp = 12),
    CENTERED("Centered", titleCentered = true, lineHeightMult = 1.35f, blockGapDp = 10),
    DISTINCTIVE("Distinctive", titleCaps = true, shadedHeading = true, lineHeightMult = 1.24f, blockGapDp = 8),
    ELEGANT("Elegant", titleCentered = true, hasTopRule = true, hasBottomRule = true, lineHeightMult = 1.4f, blockGapDp = 12),
    LINES_DISTINCT("Lines Distinct", hasTopRule = true, hasBottomRule = true, lineHeightMult = 1.28f, blockGapDp = 9),
    LINES_SIMPLE("Lines Simple", hasBottomRule = true, lineHeightMult = 1.26f, blockGapDp = 8),
    MODERN("Modern", titleCaps = true, lineHeightMult = 1.3f, blockGapDp = 10),
    SHADED("Shaded", shadedHeading = true, lineHeightMult = 1.25f, blockGapDp = 9),
    SIMPLE("Simple", lineHeightMult = 1.18f, blockGapDp = 5),
    WORD_BASIC("Clean Basic", lineHeightMult = 1.22f, blockGapDp = 8)
}

enum class WriterColorPalette(
    val id: String,
    val label: String,
    val primaryHex: String,
    val secondaryHex: String,
    val warmHex: String,
    val darkHex: String
) {
    CLASSIC("CLASSIC", "Office Classic", "#2563EB", "#1E3A8A", "#EA580C", "#0F172A"),
    ANGKOR("ANGKOR", "Angkor Sandstone", "#B8862D", "#78350F", "#D97706", "#1E1B18"),
    EXECUTIVE("EXECUTIVE", "Executive Slate", "#334155", "#0F172A", "#0284C7", "#020617"),
    FOREST("FOREST", "Emerald Forest", "#059669", "#065F46", "#D97706", "#064E3B"),
    CORAL("CORAL", "Warm Coral", "#EA580C", "#9A3412", "#2563EB", "#431407"),
    INDIGO("INDIGO", "Royal Indigo", "#4F46E5", "#312E81", "#DB2777", "#1E1B4B"),
    CRIMSON("CRIMSON", "Crimson Seal", "#DC2626", "#991B1B", "#D97706", "#450A0A"),
    TEAL("TEAL", "Ocean Teal", "#0D9488", "#115E59", "#2563EB", "#134E4A");

    val accentColor: Color get() = parseHexColor(primaryHex, WriterBlue)
    val darkColor: Color get() = parseHexColor(darkHex, Color(0xFF0F172A))
}

enum class WriterParagraphSpacingPreset(val label: String, val lineMult: Float, val gapDp: Int) {
    NO_SPACE("No Paragraph Space", 1.05f, 2),
    COMPACT("Compact", 1.12f, 4),
    TIGHT("Tight", 1.18f, 6),
    OPEN("Open (Default)", 1.25f, 9),
    RELAXED("Relaxed", 1.45f, 12),
    DOUBLE("Double", 1.85f, 16)
}

enum class WriterPageEffect(val label: String) {
    STANDARD("Standard Shadow"),
    FLAT("Flat Clean"),
    ELEVATED("Soft Elevated"),
    CRISP_FRAME("Crisp Frame"),
    DECORATIVE("Accent Header Band")
}

enum class WriterPageColorPreset(val label: String, val hex: String) {
    WHITE("White", "#FFFFFF"),
    IVORY("Warm Ivory", "#FFFDF5"),
    ANGKOR_SAND("Angkor Sand", "#FBF5E8"),
    COOL_MIST("Cool Mist", "#F1F5F9"),
    SOFT_SKY("Soft Sky", "#EFF6FF"),
    MINT("Mint Tint", "#ECFDF5"),
    ROSE("Rose Tint", "#FFF1F2"),
    DARK_SLATE("Night Paper", "#1E293B")
}

data class WriterPageBorderConfig(
    val setting: String = "NONE", // NONE, BOX, SHADOW, DOUBLE, LEFT_ACCENT
    val colorHex: String = "#94A3B8",
    val widthDp: Float = 1.5f
)

data class WriterDesignState(
    val styleSet: WriterStyleSet = WriterStyleSet.DEFAULT,
    val palette: WriterColorPalette = WriterColorPalette.CLASSIC,
    val spacing: WriterParagraphSpacingPreset = WriterParagraphSpacingPreset.OPEN,
    val effect: WriterPageEffect = WriterPageEffect.STANDARD,
    val pageColorHex: String = "#FFFFFF",
    val customWatermark: String = "",
    val border: WriterPageBorderConfig = WriterPageBorderConfig()
) {
    val isDarkPaper: Boolean get() = pageColorHex.equals("#1E293B", ignoreCase = true)
}

object WriterDesignDefaultsStore {
    private const val PREFS = "cam_office_writer_design"

    fun loadDefault(context: Context): WriterDesignState {
        val p = context.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
        val style = WriterStyleSet.entries.firstOrNull { it.name == p.getString("style", null) } ?: WriterStyleSet.DEFAULT
        val pal = WriterColorPalette.entries.firstOrNull { it.name == p.getString("palette", null) } ?: WriterColorPalette.CLASSIC
        val sp = WriterParagraphSpacingPreset.entries.firstOrNull { it.name == p.getString("spacing", null) } ?: WriterParagraphSpacingPreset.OPEN
        val eff = WriterPageEffect.entries.firstOrNull { it.name == p.getString("effect", null) } ?: WriterPageEffect.STANDARD
        return WriterDesignState(
            styleSet = style,
            palette = pal,
            spacing = sp,
            effect = eff,
            pageColorHex = p.getString("pageColor", "#FFFFFF") ?: "#FFFFFF",
            customWatermark = p.getString("watermark", "") ?: "",
            border = WriterPageBorderConfig(
                setting = p.getString("borderSetting", "NONE") ?: "NONE",
                colorHex = p.getString("borderColor", "#94A3B8") ?: "#94A3B8",
                widthDp = p.getFloat("borderWidth", 1.5f)
            )
        )
    }

    fun saveDefault(context: Context, state: WriterDesignState) {
        context.getSharedPreferences(PREFS, Context.MODE_PRIVATE).edit()
            .putString("style", state.styleSet.name)
            .putString("palette", state.palette.name)
            .putString("spacing", state.spacing.name)
            .putString("effect", state.effect.name)
            .putString("pageColor", state.pageColorHex)
            .putString("watermark", state.customWatermark)
            .putString("borderSetting", state.border.setting)
            .putString("borderColor", state.border.colorHex)
            .putFloat("borderWidth", state.border.widthDp)
            .apply()
    }
}

/**
 * Full desktop-parity Design tab ribbon matching the reference screenshot:
 * Document Formatting (Themes | Live Style Set Gallery | Colors | Fonts | Paragraph Spacing | Effects | Set as Default)
 * Page Background (Watermark | Page Color | Page Borders)
 */
@Composable
fun WriterDesignRibbonGroups(
    design: WriterDesignState,
    layout: WriterLayoutConfig,
    onUpdateDesign: (WriterDesignState) -> Unit,
    onUpdateLayout: (WriterLayoutConfig) -> Unit,
    onOpenFontPicker: () -> Unit,
    onOpenCustomWatermark: () -> Unit,
    onOpenPageBorders: () -> Unit,
    onSetAsDefault: () -> Unit
) {
    val chrome = LocalOfficeChromeColors.current
    var showThemesMenu by remember { mutableStateOf(false) }
    var showColorsMenu by remember { mutableStateOf(false) }
    var showSpacingMenu by remember { mutableStateOf(false) }
    var showEffectsMenu by remember { mutableStateOf(false) }
    var showWatermarkMenu by remember { mutableStateOf(false) }
    var showPageColorMenu by remember { mutableStateOf(false) }

    // --- DOCUMENT FORMATTING ---
    DesignGroup("Document Formatting") {
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            // Themes Dropdown
            Box {
                DesignBigBtn("Themes", Icons.Rounded.Palette, design.palette.accentColor, true, "design_themes") {
                    showThemesMenu = true
                }
                DropdownMenu(showThemesMenu, { showThemesMenu = false }) {
                    WriterColorPalette.entries.forEach { pal ->
                        DropdownMenuItem(
                            text = {
                                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                    Box(Modifier.size(14.dp).clip(CircleShape).background(pal.accentColor))
                                    Text(pal.label)
                                }
                            },
                            onClick = {
                                showThemesMenu = false
                                onUpdateDesign(design.copy(palette = pal))
                                val mappedTheme = when (pal) {
                                    WriterColorPalette.EXECUTIVE -> "EXECUTIVE"
                                    WriterColorPalette.FOREST -> "FOREST"
                                    WriterColorPalette.CORAL, WriterColorPalette.ANGKOR -> "CORAL"
                                    else -> "CLASSIC"
                                }
                                onUpdateLayout(layout.copy(themeId = mappedTheme))
                            }
                        )
                    }
                    HorizontalDivider()
                    DropdownMenuItem(
                        text = { Text("Reset to Default Theme") },
                        onClick = {
                            showThemesMenu = false
                            onUpdateDesign(WriterDesignState())
                            onUpdateLayout(layout.copy(themeId = "CLASSIC", watermark = WatermarkPreset.NONE))
                        }
                    )
                }
            }

            // Miniature Style Set Preview Gallery (matching screenshot!)
            Surface(
                shape = RoundedCornerShape(6.dp),
                color = chrome.canvas,
                border = BorderStroke(1.dp, chrome.border),
                modifier = Modifier.height(62.dp).width(330.dp)
            ) {
                Row(
                    modifier = Modifier
                        .horizontalScroll(rememberScrollState())
                        .padding(horizontal = 4.dp, vertical = 4.dp),
                    horizontalArrangement = Arrangement.spacedBy(4.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    WriterStyleSet.entries.forEach { set ->
                        StyleSetPreviewCard(
                            set = set,
                            accent = design.palette.accentColor,
                            selected = design.styleSet == set,
                            onClick = { onUpdateDesign(design.copy(styleSet = set)) }
                        )
                    }
                }
            }

            // Colors Dropdown
            Box {
                Column(
                    modifier = Modifier
                        .minimumInteractiveComponentSize()
                        .clip(RoundedCornerShape(6.dp))
                        .clickable { showColorsMenu = true }
                        .padding(horizontal = 6.dp, vertical = 4.dp)
                        .testTag("design_colors"),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Column(verticalArrangement = Arrangement.spacedBy(1.dp)) {
                        Row(horizontalArrangement = Arrangement.spacedBy(1.dp)) {
                            Box(Modifier.size(10.dp).background(parseHexColor(design.palette.darkHex, Color.Black)))
                            Box(Modifier.size(10.dp).background(parseHexColor(design.palette.primaryHex, WriterBlue)))
                        }
                        Row(horizontalArrangement = Arrangement.spacedBy(1.dp)) {
                            Box(Modifier.size(10.dp).background(parseHexColor(design.palette.secondaryHex, Color.Blue)))
                            Box(Modifier.size(10.dp).background(parseHexColor(design.palette.warmHex, Color(0xFFEA580C))))
                        }
                    }
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text("Colors", style = MaterialTheme.typography.labelSmall.copy(fontSize = 9.sp))
                        Icon(Icons.Rounded.KeyboardArrowDown, null, modifier = Modifier.size(10.dp))
                    }
                }
                DropdownMenu(showColorsMenu, { showColorsMenu = false }) {
                    WriterColorPalette.entries.forEach { pal ->
                        DropdownMenuItem(
                            text = {
                                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                    Box(Modifier.size(10.dp).background(parseHexColor(pal.darkHex, Color.Black)))
                                    Box(Modifier.size(10.dp).background(parseHexColor(pal.primaryHex, WriterBlue)))
                                    Box(Modifier.size(10.dp).background(parseHexColor(pal.warmHex, Color.Red)))
                                    Spacer(Modifier.width(4.dp))
                                    Text(pal.label)
                                }
                            },
                            onClick = { showColorsMenu = false; onUpdateDesign(design.copy(palette = pal)) }
                        )
                    }
                }
            }

            // Fonts (opens full Tablet Fonts picker!)
            DesignBigBtn("Fonts", Icons.Rounded.TextFields, design.palette.accentColor, false, "design_fonts", onOpenFontPicker)

            // Stacked mini controls: Paragraph Spacing | Effects | Set as Default
            Column(verticalArrangement = Arrangement.spacedBy(1.dp)) {
                Box {
                    DesignMiniRow("Paragraph Spacing", Icons.Rounded.FormatLineSpacing, true) { showSpacingMenu = true }
                    DropdownMenu(showSpacingMenu, { showSpacingMenu = false }) {
                        WriterParagraphSpacingPreset.entries.forEach { sp ->
                            DropdownMenuItem(
                                text = { Text(if (sp == design.spacing) "✓ ${sp.label}" else sp.label) },
                                onClick = { showSpacingMenu = false; onUpdateDesign(design.copy(spacing = sp)) }
                            )
                        }
                    }
                }
                Box {
                    DesignMiniRow("Effects", Icons.Rounded.Style, true) { showEffectsMenu = true }
                    DropdownMenu(showEffectsMenu, { showEffectsMenu = false }) {
                        WriterPageEffect.entries.forEach { ef ->
                            DropdownMenuItem(
                                text = { Text(if (ef == design.effect) "✓ ${ef.label}" else ef.label) },
                                onClick = { showEffectsMenu = false; onUpdateDesign(design.copy(effect = ef)) }
                            )
                        }
                    }
                }
                DesignMiniRow("Set as Default", Icons.Rounded.CheckCircle, false, onSetAsDefault)
            }
        }
    }

    // --- PAGE BACKGROUND ---
    DesignGroup("Page Background", showDivider = false) {
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(4.dp)) {
            Box {
                DesignBigBtn("Watermark", Icons.Rounded.AutoAwesome, Color(0xFFDC2626), true, "design_watermark") {
                    showWatermarkMenu = true
                }
                DropdownMenu(showWatermarkMenu, { showWatermarkMenu = false }) {
                    WatermarkPreset.entries.forEach { wm ->
                        DropdownMenuItem(
                            text = { Text(wm.label) },
                            onClick = {
                                showWatermarkMenu = false
                                onUpdateLayout(layout.copy(watermark = wm))
                                onUpdateDesign(design.copy(customWatermark = ""))
                            }
                        )
                    }
                    HorizontalDivider()
                    DropdownMenuItem(
                        text = { Text("Custom Watermark…") },
                        onClick = { showWatermarkMenu = false; onOpenCustomWatermark() }
                    )
                }
            }

            Box {
                DesignBigBtn("Page\nColor", Icons.Rounded.FormatColorFill, design.palette.accentColor, true, "design_page_color") {
                    showPageColorMenu = true
                }
                DropdownMenu(showPageColorMenu, { showPageColorMenu = false }) {
                    WriterPageColorPreset.entries.forEach { pc ->
                        DropdownMenuItem(
                            text = {
                                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                    Surface(shape = RoundedCornerShape(4.dp), color = parseHexColor(pc.hex, Color.White), border = BorderStroke(1.dp, chrome.borderStrong), modifier = Modifier.size(16.dp)) {}
                                    Text(pc.label)
                                }
                            },
                            onClick = { showPageColorMenu = false; onUpdateDesign(design.copy(pageColorHex = pc.hex)) }
                        )
                    }
                }
            }

            DesignBigBtn("Page\nBorders", Icons.Rounded.BorderAll, Color(0xFFD97706), false, "design_page_borders", onOpenPageBorders)
        }
    }
}

@Composable
private fun StyleSetPreviewCard(
    set: WriterStyleSet,
    accent: Color,
    selected: Boolean,
    onClick: () -> Unit
) {
    val chrome = LocalOfficeChromeColors.current
    Surface(
        shape = RoundedCornerShape(5.dp),
        color = Color.White,
        border = BorderStroke(if (selected) 2.dp else 1.dp, if (selected) accent else chrome.border),
        modifier = Modifier
            .width(66.dp)
            .height(52.dp)
            .clickable(onClick = onClick)
    ) {
        Column(
            modifier = Modifier.padding(horizontal = 5.dp, vertical = 4.dp),
            verticalArrangement = Arrangement.spacedBy(2.dp),
            horizontalAlignment = if (set.titleCentered) Alignment.CenterHorizontally else Alignment.Start
        ) {
            if (set.hasTopRule) {
                Box(Modifier.fillMaxWidth().height(1.dp).background(accent))
            }
            Text(
                text = if (set.titleCaps) "TITLE" else "Title",
                fontSize = 8.sp,
                fontWeight = FontWeight.Bold,
                color = if (set.name.startsWith("BW")) Color(0xFF0F172A) else accent,
                maxLines = 1
            )
            Box(
                modifier = Modifier
                    .fillMaxWidth(if (set.shadedHeading) 1f else 0.72f)
                    .background(if (set.shadedHeading) accent.copy(alpha = 0.2f) else Color.Transparent)
                    .padding(horizontal = if (set.shadedHeading) 2.dp else 0.dp)
            ) {
                Text(
                    text = "Heading 1",
                    fontSize = 5.5.sp,
                    fontWeight = FontWeight.SemiBold,
                    color = if (set.name.startsWith("BW")) Color(0xFF334155) else accent,
                    maxLines = 1
                )
            }
            if (set.hasBottomRule) {
                Box(Modifier.fillMaxWidth().height(0.8.dp).background(Color(0xFF94A3B8)))
            }
            Box(Modifier.fillMaxWidth(0.9f).height(2.dp).background(Color(0xFFCBD5E1), RoundedCornerShape(1.dp)))
            Box(Modifier.fillMaxWidth(0.75f).height(2.dp).background(Color(0xFFE2E8F0), RoundedCornerShape(1.dp)))
            Box(Modifier.fillMaxWidth(0.85f).height(2.dp).background(Color(0xFFE2E8F0), RoundedCornerShape(1.dp)))
        }
    }
}

@Composable
fun CustomWatermarkDialog(
    currentText: String,
    onDismiss: () -> Unit,
    onApply: (String) -> Unit
) {
    var text by remember { mutableStateOf(currentText.ifBlank { "CONFIDENTIAL" }) }
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Custom Watermark") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text("Enter watermark text displayed diagonally across your A4 page:", style = MaterialTheme.typography.bodySmall)
                OutlinedTextField(value = text, onValueChange = { text = it.take(28) }, singleLine = true, label = { Text("Watermark text") }, modifier = Modifier.fillMaxWidth())
            }
        },
        confirmButton = { Button(onClick = { onApply(text.trim()); onDismiss() }) { Text("Apply") } },
        dismissButton = { TextButton(onClick = { onApply(""); onDismiss() }) { Text("Remove") } }
    )
}

@Composable
fun PageBordersDialog(
    current: WriterPageBorderConfig,
    accentHex: String,
    onDismiss: () -> Unit,
    onApply: (WriterPageBorderConfig) -> Unit
) {
    var setting by remember { mutableStateOf(current.setting) }
    var colorHex by remember { mutableStateOf(current.colorHex) }
    var widthDp by remember { mutableStateOf(current.widthDp) }
    val settings = listOf("NONE" to "None", "BOX" to "Box", "SHADOW" to "Shadow", "DOUBLE" to "Double", "LEFT_ACCENT" to "Left Bar")
    val colors = listOf("#94A3B8", "#0F172A", accentHex, "#B8862D", "#059669", "#DC2626")

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Page Borders & Shading") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text("Setting", style = MaterialTheme.typography.labelMedium)
                Row(modifier = Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    settings.forEach { (code, lbl) ->
                        FilterChip(selected = setting == code, onClick = { setting = code }, label = { Text(lbl) })
                    }
                }
                Text("Border Color", style = MaterialTheme.typography.labelMedium)
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    colors.distinct().forEach { hex ->
                        Surface(
                            shape = CircleShape,
                            color = parseHexColor(hex, WriterBlue),
                            border = BorderStroke(if (colorHex == hex) 2.5.dp else 1.dp, if (colorHex == hex) Color(0xFF0F172A) else Color.White),
                            modifier = Modifier.size(28.dp).clickable { colorHex = hex }
                        ) {}
                    }
                }
                Text("Width", style = MaterialTheme.typography.labelMedium)
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    listOf(0.8f to "Thin", 1.5f to "Normal", 2.5f to "Medium", 4f to "Bold").forEach { (w, lbl) ->
                        FilterChip(selected = widthDp == w, onClick = { widthDp = w }, label = { Text(lbl) })
                    }
                }
            }
        },
        confirmButton = { Button(onClick = { onApply(WriterPageBorderConfig(setting, colorHex, widthDp)); onDismiss() }) { Text("Apply") } },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Cancel") } }
    )
}

@Composable
private fun DesignGroup(label: String, showDivider: Boolean = true, content: @Composable () -> Unit) {
    val chrome = LocalOfficeChromeColors.current
    Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.fillMaxHeight()) {
        Column(
            modifier = Modifier.fillMaxHeight().padding(horizontal = 6.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.SpaceBetween
        ) {
            Box(modifier = Modifier.weight(1f), contentAlignment = Alignment.Center) { content() }
            Text(label, style = MaterialTheme.typography.labelSmall.copy(fontSize = 9.sp), color = chrome.textMuted, maxLines = 1)
        }
        if (showDivider) VerticalDivider(modifier = Modifier.fillMaxHeight(0.84f), color = chrome.border)
    }
}

@Composable
private fun DesignBigBtn(label: String, icon: ImageVector, tint: Color, hasArrow: Boolean, testTag: String, onClick: () -> Unit) {
    Column(
        modifier = Modifier
            .minimumInteractiveComponentSize()
            .clip(RoundedCornerShape(7.dp))
            .clickable(onClick = onClick)
            .padding(horizontal = 6.dp, vertical = 2.dp)
            .testTag(testTag),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center
    ) {
        Icon(icon, contentDescription = label.replace("\n", " "), tint = tint, modifier = Modifier.size(21.dp))
        Spacer(modifier = Modifier.height(1.dp))
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text(label, style = MaterialTheme.typography.labelSmall.copy(fontSize = 8.5.sp, lineHeight = 9.5.sp), color = MaterialTheme.colorScheme.onSurface, textAlign = TextAlign.Center, maxLines = 2)
            if (hasArrow) Icon(Icons.Rounded.KeyboardArrowDown, null, modifier = Modifier.size(10.dp), tint = MaterialTheme.colorScheme.onSurfaceVariant)
        }
    }
}

@Composable
private fun DesignMiniRow(label: String, icon: ImageVector, hasArrow: Boolean, onClick: () -> Unit) {
    Row(
        modifier = Modifier
            .clip(RoundedCornerShape(4.dp))
            .clickable(onClick = onClick)
            .padding(horizontal = 5.dp, vertical = 1.5.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(4.dp)
    ) {
        Icon(icon, contentDescription = label, tint = WriterBlue, modifier = Modifier.size(13.dp))
        Text(label, style = MaterialTheme.typography.labelSmall.copy(fontSize = 9.5.sp, fontWeight = FontWeight.Medium), color = MaterialTheme.colorScheme.onSurface, maxLines = 1)
        if (hasArrow) Icon(Icons.Rounded.KeyboardArrowDown, null, modifier = Modifier.size(11.dp), tint = MaterialTheme.colorScheme.onSurfaceVariant)
    }
}
