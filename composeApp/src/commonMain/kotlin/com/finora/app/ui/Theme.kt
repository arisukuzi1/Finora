package com.finora.app.ui

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Typography
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import com.finora.app.res.Res
import com.finora.app.res.jakarta_bold
import com.finora.app.res.jakarta_regular
import com.finora.app.res.jakarta_semibold
import com.finora.app.res.plexmono_bold
import com.finora.app.res.plexmono_regular
import com.finora.app.res.plexmono_semibold
import org.jetbrains.compose.resources.Font

object Palette {
    val DeepForest = Color(0xFF071F1A)
    val Forest = Color(0xFF0B3D32)
    val Emerald = Color(0xFF087F5B)
    val Mint = Color(0xFF20C997)
    val SoftMint = Color(0xFFD1FAE5)
    val OffWhite = Color(0xFFF8FAFC)
    val Charcoal = Color(0xFF111827)
    val Warning = Color(0xFFF59E0B)
    val Error = Color(0xFFF87171)
    val Muted = Color(0xFF9DB8AE)
    val Glass = Color(0x0FFFFFFF)
    val GlassStrong = Color(0x1AFFFFFF)
    val Hairline = Color(0x22D1FAE5)
}

val LocalMono = staticCompositionLocalOf<FontFamily> { FontFamily.Monospace }

@Composable
fun FinoraTheme(content: @Composable () -> Unit) {
    val sans = FontFamily(
        Font(Res.font.jakarta_regular, FontWeight.Normal),
        Font(Res.font.jakarta_semibold, FontWeight.SemiBold),
        Font(Res.font.jakarta_bold, FontWeight.Bold),
    )
    val mono = FontFamily(
        Font(Res.font.plexmono_regular, FontWeight.Normal),
        Font(Res.font.plexmono_semibold, FontWeight.SemiBold),
        Font(Res.font.plexmono_bold, FontWeight.Bold),
    )
    val base = Typography()
    val typography = Typography(
        headlineMedium = base.headlineMedium.copy(fontFamily = sans, fontWeight = FontWeight.Bold),
        headlineSmall = base.headlineSmall.copy(fontFamily = sans, fontWeight = FontWeight.Bold),
        titleLarge = base.titleLarge.copy(fontFamily = sans, fontWeight = FontWeight.Bold),
        titleMedium = base.titleMedium.copy(fontFamily = sans, fontWeight = FontWeight.SemiBold),
        titleSmall = base.titleSmall.copy(fontFamily = sans, fontWeight = FontWeight.SemiBold),
        bodyLarge = base.bodyLarge.copy(fontFamily = sans),
        bodyMedium = base.bodyMedium.copy(fontFamily = sans),
        bodySmall = base.bodySmall.copy(fontFamily = sans),
        labelLarge = base.labelLarge.copy(fontFamily = sans),
        labelMedium = base.labelMedium.copy(fontFamily = sans),
        labelSmall = base.labelSmall.copy(fontFamily = sans),
    )
    val colors = darkColorScheme(
        primary = Palette.Mint,
        onPrimary = Palette.DeepForest,
        secondary = Palette.Emerald,
        background = Palette.DeepForest,
        onBackground = Palette.OffWhite,
        surface = Palette.Charcoal,
        onSurface = Palette.OffWhite,
        surfaceContainerHigh = Palette.Forest,
        onSurfaceVariant = Palette.SoftMint,
        error = Palette.Error,
    )
    MaterialTheme(colorScheme = colors, typography = typography) {
        CompositionLocalProvider(LocalMono provides mono, content = content)
    }
}
