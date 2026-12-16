// SPDX-License-Identifier: GPL-3.0-only
package helium314.keyboard.latin.utils

import android.os.Build
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Typography
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.dynamicDarkColorScheme
import androidx.compose.material3.dynamicLightColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.colorResource
import androidx.compose.ui.text.font.FontWeight
import helium314.keyboard.latin.R

@Composable
fun Theme(dark: Boolean = isSystemInDarkTheme(), content: @Composable () -> Unit) {
    val material3 = Typography()
    // Wboard: postavke uvijek u Wboardovim bojama (tamno, narančasti naglasak)
    helium314.keyboard.latin.WbAccentState.ensure(LocalContext.current.prefs())
    val acc = helium314.keyboard.latin.WbAccentState.value
    val colorScheme = darkColorScheme(
        primary = androidx.compose.ui.graphics.Color(acc),
        onPrimary = androidx.compose.ui.graphics.Color(0xFF17181B),
        primaryContainer = androidx.compose.ui.graphics.Color(androidx.core.graphics.ColorUtils.blendARGB(acc, 0xFF17181B.toInt(), 0.65f)),
        onPrimaryContainer = androidx.compose.ui.graphics.Color(0xFFFFE9D6),
        secondary = androidx.compose.ui.graphics.Color(acc),
        onSecondary = androidx.compose.ui.graphics.Color(0xFF17181B),
        secondaryContainer = androidx.compose.ui.graphics.Color(0xFF3A3B40),
        onSecondaryContainer = androidx.compose.ui.graphics.Color(0xFFEDEDED),
        tertiary = androidx.compose.ui.graphics.Color(androidx.core.graphics.ColorUtils.blendARGB(acc, 0xFFFFFFFF.toInt(), 0.25f)),
        background = androidx.compose.ui.graphics.Color(0xFF17181B),
        onBackground = androidx.compose.ui.graphics.Color(0xFFEDEDED),
        surface = androidx.compose.ui.graphics.Color(0xFF17181B),
        onSurface = androidx.compose.ui.graphics.Color(0xFFEDEDED),
        surfaceVariant = androidx.compose.ui.graphics.Color(0xFF232428),
        onSurfaceVariant = androidx.compose.ui.graphics.Color(0xFFA9AAAF),
        surfaceContainer = androidx.compose.ui.graphics.Color(0xFF1F2023),
        surfaceContainerHigh = androidx.compose.ui.graphics.Color(0xFF232428),
        surfaceContainerHighest = androidx.compose.ui.graphics.Color(0xFF2A2B2F),
        surfaceContainerLow = androidx.compose.ui.graphics.Color(0xFF1B1C1F),
        outline = androidx.compose.ui.graphics.Color(0xFF3A3B40),
        outlineVariant = androidx.compose.ui.graphics.Color(0xFF2C2D31),
    )
    MaterialTheme(
        colorScheme = colorScheme,
        typography = Typography(
            titleLarge = material3.titleLarge.copy(fontWeight = FontWeight.Bold),
            titleMedium = material3.titleMedium.copy(fontWeight = FontWeight.Bold),
            titleSmall = material3.titleSmall.copy(fontWeight = FontWeight.Bold)
        ),
        //shapes = Shapes(),
        content = content
    )
}

const val previewDark = true
