package org.signal.core.ui.compose.theme

import android.content.res.Configuration
import androidx.compose.foundation.layout.Column
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.Typography
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.text.font.Font
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.Hyphens
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.sp
import org.signal.core.ui.CoreUiDependencies
import org.signal.core.ui.HueFont
import org.signal.core.ui.R
import org.signal.core.ui.compose.ProvideIncognitoKeyboard

/** Hue: the app's typeface. */
val HueFontFamily = FontFamily(
  Font(R.font.hue_regular, FontWeight.Normal),
  Font(R.font.hue_medium, FontWeight.Medium),
  Font(R.font.hue_semibold, FontWeight.SemiBold),
  Font(R.font.hue_bold, FontWeight.Bold)
)

/** Hue: [HueFontFamily], or the phone's typeface if the app's own is turned off. */
fun currentHueFontFamily(): FontFamily = if (HueFont.isAppFontOn) HueFontFamily else FontFamily.Default

/**
 * Headings and labels hyphenate a word too long for its line, rather than breaking it at an arbitrary letter. This also
 * lets lines break at a hyphen already in the text, which they otherwise don't. Body text is left alone.
 */
private fun createTypography(fontFamily: FontFamily): Typography = Typography().run {
  copy(
    displayLarge = displayLarge.copy(fontFamily = fontFamily, fontWeight = FontWeight.Bold, hyphens = Hyphens.Auto),
    displayMedium = displayMedium.copy(fontFamily = fontFamily, fontWeight = FontWeight.Bold, hyphens = Hyphens.Auto),
    displaySmall = displaySmall.copy(fontFamily = fontFamily, fontWeight = FontWeight.Bold, hyphens = Hyphens.Auto),
    headlineLarge = headlineLarge.copy(
      fontFamily = fontFamily,
      fontWeight = FontWeight.Bold,
      fontSize = 32.sp,
      lineHeight = 40.sp,
      letterSpacing = 0.sp,
      hyphens = Hyphens.Auto
    ),
    headlineMedium = headlineMedium.copy(
      fontFamily = fontFamily,
      fontWeight = FontWeight.Bold,
      fontSize = 28.sp,
      lineHeight = 36.sp,
      letterSpacing = 0.sp,
      hyphens = Hyphens.Auto
    ),
    headlineSmall = headlineSmall.copy(fontFamily = fontFamily, fontWeight = FontWeight.Bold, hyphens = Hyphens.Auto),
    titleLarge = titleLarge.copy(
      fontFamily = fontFamily,
      fontWeight = FontWeight.Bold,
      fontSize = 22.sp,
      lineHeight = 28.sp,
      letterSpacing = 0.sp,
      hyphens = Hyphens.Auto
    ),
    titleMedium = titleMedium.copy(
      fontFamily = fontFamily,
      fontSize = 18.sp,
      lineHeight = 24.sp,
      letterSpacing = 0.0125.sp,
      fontStyle = FontStyle.Normal,
      hyphens = Hyphens.Auto
    ),
    titleSmall = titleSmall.copy(
      fontFamily = fontFamily,
      fontSize = 16.sp,
      lineHeight = 22.sp,
      letterSpacing = 0.0125.sp,
      hyphens = Hyphens.Auto
    ),
    bodyLarge = bodyLarge.copy(
      fontFamily = fontFamily,
      fontSize = 16.sp,
      lineHeight = 22.sp,
      letterSpacing = 0.0125.sp
    ),
    bodyMedium = bodyMedium.copy(
      fontFamily = fontFamily,
      fontSize = 14.sp,
      lineHeight = 20.sp,
      letterSpacing = 0.0107.sp
    ),
    bodySmall = bodySmall.copy(
      fontFamily = fontFamily,
      fontSize = 13.sp,
      lineHeight = 16.sp,
      letterSpacing = 0.0192.sp
    ),
    labelLarge = labelLarge.copy(
      fontFamily = fontFamily,
      fontSize = 14.sp,
      lineHeight = 20.sp,
      letterSpacing = 0.0107.sp,
      hyphens = Hyphens.Auto
    ),
    labelMedium = labelMedium.copy(
      fontFamily = fontFamily,
      fontSize = 13.sp,
      lineHeight = 16.sp,
      letterSpacing = 0.0192.sp,
      hyphens = Hyphens.Auto
    ),
    labelSmall = labelSmall.copy(
      fontFamily = fontFamily,
      fontSize = 12.sp,
      lineHeight = 16.sp,
      letterSpacing = 0.025.sp,
      hyphens = Hyphens.Auto
    )
  )
}

private val hueTypography = createTypography(HueFontFamily)
private val systemTypography = createTypography(FontFamily.Default)

private val lightColorScheme = lightColorScheme(
  primary = Color(0xFF000000),
  primaryContainer = Color(0xFFE6E6E6),
  secondary = Color(0xFF595959),
  secondaryContainer = Color(0xFFE9E9E9),
  surface = Color(0xFFFFFFFF),
  surfaceContainerLow = Color(0xFFF6F6F6),
  surfaceContainerHighest = Color(0xFFEDEDED),
  surfaceVariant = Color(0xFFEDEDED),
  background = Color(0xFFFFFFFF),
  error = Color(0xFFBA1B1B),
  errorContainer = Color(0xFFFFDAD4),
  onPrimary = Color(0xFFFFFFFF),
  onPrimaryContainer = Color(0xFF000000),
  onSecondary = Color(0xFFFFFFFF),
  onSecondaryContainer = Color(0xFF000000),
  onSurface = Color(0xFF000000),
  onSurfaceVariant = Color(0xFF595959),
  onBackground = Color(0xFF000000),
  outline = Color(0xFF808080)
)

private val lightExtendedColors = ExtendedColors(
  neutralSurface = Color(0x99FFFFFF),
  neutralFill = Color(0x1A000000),
  colorOnCustom = Color(0xFFFFFFFF),
  colorOnCustomVariant = Color(0xB3FFFFFF),
  colorSecondaryContainer1 = Color(0xFFF6F6F6),
  colorSurface1 = Color(0xFFF6F6F6),
  colorSurface2 = Color(0xFFF1F1F1),
  colorSurface3 = Color(0xFFECECEC),
  colorSurface4 = Color(0xFFE8E8E8),
  colorSurface5 = Color(0xFFE3E3E3),
  colorSurfaceVariantFill = Color(0xCCFFFFFF),
  colorTransparent1 = Color(0x14FFFFFF),
  colorTransparent2 = Color(0x29FFFFFF),
  colorTransparent3 = Color(0x8FFFFFFF),
  colorTransparent4 = Color(0xB8FFFFFF),
  colorTransparent5 = Color(0xF5FFFFFF),
  colorNeutral = Color(0xFFFFFFFF),
  colorNeutralVariant = Color(0xB8FFFFFF),
  colorTransparentInverse1 = Color(0x0A000000),
  colorTransparentInverse2 = Color(0x14000000),
  colorTransparentInverse3 = Color(0x66000000),
  colorTransparentInverse4 = Color(0xB8000000),
  colorTransparentInverse5 = Color(0xE0000000),
  colorNeutralInverse = Color(0xFF121212),
  colorNeutralVariantInverse = Color(0xFF5C5C5C),
  colorWarning = Color(0x1FB44828),
  colorOnWarning = Color(0xFFB44828),
  colorAlert = Color(0xFFEF5350),
  colorAlertDisabled = Color(0x80EF5350)
)

private val darkExtendedColors = ExtendedColors(
  neutralSurface = Color(0x14FFFFFF),
  neutralFill = Color(0x33FFFFFF),
  colorOnCustom = Color(0xFFFFFFFF),
  colorOnCustomVariant = Color(0x18FFFFFF),
  colorSecondaryContainer1 = Color(0xFF4A4A4A),
  colorSurface1 = Color(0xFF161616),
  colorSurface2 = Color(0xFF1C1C1C),
  colorSurface3 = Color(0xFF222222),
  colorSurface4 = Color(0xFF262626),
  colorSurface5 = Color(0xFF2B2B2B),
  colorSurfaceVariantFill = Color(0x33FFFFFF),
  colorTransparent1 = Color(0x0AFFFFFF),
  colorTransparent2 = Color(0x1FFFFFFF),
  colorTransparent3 = Color(0x29FFFFFF),
  colorTransparent4 = Color(0x7AFFFFFF),
  colorTransparent5 = Color(0xB8FFFFFF),
  colorNeutral = Color(0xFF121212),
  colorNeutralVariant = Color(0xFF5C5C5C),
  colorTransparentInverse1 = Color(0x0A000000),
  colorTransparentInverse2 = Color(0x14000000),
  colorTransparentInverse3 = Color(0x29000000),
  colorTransparentInverse4 = Color(0xB8000000),
  colorTransparentInverse5 = Color(0xF5000000),
  colorNeutralInverse = Color(0xE0FFFFFF),
  colorNeutralVariantInverse = Color(0xA3FFFFFF),
  colorWarning = Color(0x1FEB977D),
  colorOnWarning = Color(0xFFEB977D),
  colorAlert = Color(0xFFF44336),
  colorAlertDisabled = Color(0x80F44336)
)

private val darkColorScheme = darkColorScheme(
  primary = Color(0xFFFFFFFF),
  primaryContainer = Color(0xFF3A3A3A),
  secondary = Color(0xFFC8C8C8),
  secondaryContainer = Color(0xFF383838),
  surface = Color(0xFF000000),
  surfaceContainerLow = Color(0xFF161616),
  surfaceContainerHighest = Color(0xFF262626),
  surfaceVariant = Color(0xFF262626),
  background = Color(0xFF000000),
  error = Color(0xFFFFB4A9),
  errorContainer = Color(0xFF930006),
  onPrimary = Color(0xFF000000),
  onPrimaryContainer = Color(0xFFFFFFFF),
  onSecondary = Color(0xFF1A1A1A),
  onSecondaryContainer = Color(0xFFFFFFFF),
  onSurface = Color(0xFFFFFFFF),
  onSurfaceVariant = Color(0xFFB3B3B3),
  onBackground = Color(0xFFFFFFFF),
  outline = Color(0xFF6E6E6E)
)

private val lightSnackbarColors = SnackbarColors(
  color = darkColorScheme.surface,
  contentColor = darkColorScheme.onSurface,
  actionColor = darkColorScheme.primary,
  actionContentColor = darkColorScheme.primary,
  dismissActionContentColor = darkColorScheme.onSurface
)

private val darkSnackbarColors = SnackbarColors(
  color = darkColorScheme.surfaceVariant,
  contentColor = darkColorScheme.onSurfaceVariant,
  actionColor = darkColorScheme.primary,
  actionContentColor = darkColorScheme.primary,
  dismissActionContentColor = darkColorScheme.onSurfaceVariant
)

@Composable
fun SignalTheme(
  isDarkMode: Boolean = LocalConfiguration.current.uiMode and Configuration.UI_MODE_NIGHT_MASK == Configuration.UI_MODE_NIGHT_YES,
  incognitoKeyboardEnabled: Boolean = CoreUiDependencies.isIncognitoKeyboardEnabled,
  content: @Composable () -> Unit
) {
  val extendedColors = if (isDarkMode) darkExtendedColors else lightExtendedColors
  val snackbarColors = if (isDarkMode) darkSnackbarColors else lightSnackbarColors

  ProvideIncognitoKeyboard(enabled = incognitoKeyboardEnabled) {
    CompositionLocalProvider(LocalExtendedColors provides extendedColors, LocalSnackbarColors provides snackbarColors) {
      MaterialTheme(
        colorScheme = if (isDarkMode) darkColorScheme else lightColorScheme,
        typography = if (HueFont.isAppFontOn) hueTypography else systemTypography,
        content = content
      )
    }
  }
}

/**
 * Applies the light color scheme to [content] regardless of the ambient theme, leaving typography and shapes untouched.
 */
@Composable
fun ForceLightColors(content: @Composable () -> Unit) {
  CompositionLocalProvider(LocalExtendedColors provides lightExtendedColors) {
    MaterialTheme(
      colorScheme = lightColorScheme,
      content = content
    )
  }
}

@Preview(showBackground = true)
@Composable
private fun TypographyPreview() {
  SignalTheme(
    isDarkMode = false,
    incognitoKeyboardEnabled = false
  ) {
    Column {
      Text(
        text = "Headline Small",
        style = MaterialTheme.typography.headlineLarge
      )
      Text(
        text = "Headline Small",
        style = MaterialTheme.typography.headlineMedium
      )
      Text(
        text = "Headline Small",
        style = MaterialTheme.typography.headlineSmall
      )
      Text(
        text = "Title Large",
        style = MaterialTheme.typography.titleLarge
      )
      Text(
        text = "Title Medium",
        style = MaterialTheme.typography.titleMedium
      )
      Text(
        text = "Title Small",
        style = MaterialTheme.typography.titleSmall
      )
      Text(
        text = "Body Large",
        style = MaterialTheme.typography.bodyLarge
      )
      Text(
        text = "Body Medium",
        style = MaterialTheme.typography.bodyMedium
      )
      Text(
        text = "Body Small",
        style = MaterialTheme.typography.bodySmall
      )
      Text(
        text = "Label Large",
        style = MaterialTheme.typography.labelLarge
      )
      Text(
        text = "Label Medium",
        style = MaterialTheme.typography.labelMedium
      )
      Text(
        text = "Label Small",
        style = MaterialTheme.typography.labelSmall
      )
    }
  }
}

object SignalTheme {
  val colors: ExtendedColors
    @Composable
    get() = LocalExtendedColors.current
}
