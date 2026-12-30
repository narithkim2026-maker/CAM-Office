package com.example.ui.theme

import android.content.Context
import androidx.annotation.DrawableRes
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.R

/**
 * Cambodian heritage themes for CAM-Office: Angkor Wat, Bayon, and Reamke.
 */
enum class CamOfficeHeritageTheme(
    val id: String,
    val displayName: String,
    val badgeTitle: String,
    val subtitle: String,
    val accentHex: String,
    val accentDeepHex: String,
    val backdropHex: String,
    @DrawableRes val welcomeDrawable: Int,
    @DrawableRes val bannerDrawable: Int
) {
    ANGKOR_WAT(
        id = "ANGKOR_WAT",
        displayName = "Angkor Wat",
        badgeTitle = "ANGKOR WAT EDITION",
        subtitle = "Warm sandstone gold over sunrise lotus reflection",
        accentHex = "#D4A13B",
        accentDeepHex = "#B8862D",
        backdropHex = "#0E1B33",
        welcomeDrawable = R.drawable.img_angkor_welcome,
        bannerDrawable = R.drawable.img_angkor_banner
    ),
    BAYON(
        id = "BAYON",
        displayName = "Bayon",
        badgeTitle = "BAYON SANCTUARY EDITION",
        subtitle = "Misty jade slate inspired by smiling carved stone towers",
        accentHex = "#7DA396",
        accentDeepHex = "#3D6B5E",
        backdropHex = "#102120",
        welcomeDrawable = R.drawable.img_bayon_theme,
        bannerDrawable = R.drawable.img_bayon_theme
    ),
    REAMKE(
        id = "REAMKE",
        displayName = "Reamke",
        badgeTitle = "REAMKE ROYAL EDITION",
        subtitle = "Burnished Khmer gold and crimson lacquer royal heritage",
        accentHex = "#E09F3E",
        accentDeepHex = "#9E2A2B",
        backdropHex = "#241118",
        welcomeDrawable = R.drawable.img_reamke_theme,
        bannerDrawable = R.drawable.img_reamke_theme
    );

    val accentColor: Color get() = parseHexColor(accentHex, Color(0xFFD4A13B))
    val accentDeepColor: Color get() = parseHexColor(accentDeepHex, Color(0xFFB8862D))
    val backdropColor: Color get() = parseHexColor(backdropHex, Color(0xFF0E1B33))

    companion object {
        fun fromId(id: String?): CamOfficeHeritageTheme =
            entries.firstOrNull { it.id.equals(id, ignoreCase = true) } ?: ANGKOR_WAT
    }
}

val LocalHeritageTheme = staticCompositionLocalOf { CamOfficeHeritageTheme.ANGKOR_WAT }

object HeritageThemeStore {
    private const val PREFS = "cam_office_heritage"
    private const val KEY = "selected_theme"

    fun load(context: Context): CamOfficeHeritageTheme {
        val raw = context.getSharedPreferences(PREFS, Context.MODE_PRIVATE).getString(KEY, null)
        return CamOfficeHeritageTheme.fromId(raw)
    }

    fun save(context: Context, theme: CamOfficeHeritageTheme) {
        context.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
            .edit().putString(KEY, theme.id).apply()
    }
}

@Composable
fun HeritageThemeSelectorBar(
    selected: CamOfficeHeritageTheme,
    onDarkBackground: Boolean,
    onSelect: (CamOfficeHeritageTheme) -> Unit,
    modifier: Modifier = Modifier
) {
    Row(
        modifier = modifier.horizontalScroll(rememberScrollState()),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        CamOfficeHeritageTheme.entries.forEach { theme ->
            val active = theme == selected
            val bg = when {
                active && onDarkBackground -> theme.accentColor.copy(alpha = 0.28f)
                active -> theme.accentDeepColor.copy(alpha = 0.14f)
                onDarkBackground -> Color.White.copy(alpha = 0.12f)
                else -> MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.65f)
            }
            val border = when {
                active -> theme.accentColor
                onDarkBackground -> Color.White.copy(alpha = 0.28f)
                else -> MaterialTheme.colorScheme.outline
            }
            val textColor = when {
                onDarkBackground -> Color.White
                active -> theme.accentDeepColor
                else -> MaterialTheme.colorScheme.onSurface
            }
            Surface(
                shape = RoundedCornerShape(20.dp),
                color = bg,
                border = BorderStroke(if (active) 1.5.dp else 1.dp, border),
                modifier = Modifier
                    .minimumInteractiveComponentSize()
                    .clickable { onSelect(theme) }
                    .testTag("heritage_theme_${theme.id.lowercase()}")
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .size(10.dp)
                            .clip(CircleShape)
                            .background(if (active) theme.accentColor else theme.accentDeepColor)
                    )
                    Text(
                        text = theme.displayName,
                        style = MaterialTheme.typography.labelMedium.copy(
                            fontWeight = if (active) FontWeight.Bold else FontWeight.Medium
                        ),
                        color = textColor,
                        maxLines = 1
                    )
                }
            }
        }
    }
}
