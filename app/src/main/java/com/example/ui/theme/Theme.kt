package com.example.ui.theme

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp

@Immutable
data class DocketSemanticColors(
  val warrantBg: Color,
  val warrantFg: Color,
  val investigationBg: Color,
  val investigationFg: Color,
  val syncedBg: Color,
  val syncedFg: Color,
  val bannerScrim: Color,
)

val LocalDocketColors = staticCompositionLocalOf {
  DocketSemanticColors(
    warrantBg = WarrantBadgeBgLight,
    warrantFg = WarrantBadgeFgLight,
    investigationBg = InvestigationBadgeBgLight,
    investigationFg = InvestigationBadgeFgLight,
    syncedBg = VerifiedSyncBgLight,
    syncedFg = VerifiedSyncFgLight,
    bannerScrim = BannerScrimDark,
  )
}

private val LightColorScheme = lightColorScheme(
  primary = SlatePrimaryLight,
  onPrimary = SlateOnPrimaryLight,
  primaryContainer = SlatePrimaryContainerLight,
  onPrimaryContainer = SlateOnPrimaryContainerLight,
  secondary = AmberSecondaryLight,
  onSecondary = AmberOnSecondaryLight,
  secondaryContainer = AmberSecondaryContainerLight,
  onSecondaryContainer = AmberOnSecondaryContainerLight,
  tertiary = CyanTertiaryLight,
  onTertiary = CyanOnTertiaryLight,
  tertiaryContainer = CyanTertiaryContainerLight,
  onTertiaryContainer = CyanOnTertiaryContainerLight,
  background = BackgroundLight,
  onBackground = OnBackgroundLight,
  surface = SurfaceLight,
  onSurface = OnSurfaceLight,
  surfaceVariant = SurfaceVariantLight,
  onSurfaceVariant = OnSurfaceVariantLight,
  outline = OutlineLight,
  outlineVariant = OutlineVariantLight,
  error = ErrorLight,
  onError = OnErrorLight,
  errorContainer = ErrorContainerLight,
  onErrorContainer = OnErrorContainerLight,
)

private val DarkColorScheme = darkColorScheme(
  primary = SlatePrimaryDark,
  onPrimary = SlateOnPrimaryDark,
  primaryContainer = SlatePrimaryContainerDark,
  onPrimaryContainer = SlateOnPrimaryContainerDark,
  secondary = AmberSecondaryDark,
  onSecondary = AmberOnSecondaryDark,
  secondaryContainer = AmberSecondaryContainerDark,
  onSecondaryContainer = AmberOnSecondaryContainerDark,
  tertiary = CyanTertiaryDark,
  onTertiary = CyanOnTertiaryDark,
  tertiaryContainer = CyanTertiaryContainerDark,
  onTertiaryContainer = CyanOnTertiaryContainerDark,
  background = BackgroundDark,
  onBackground = OnBackgroundDark,
  surface = SurfaceDark,
  onSurface = OnSurfaceDark,
  surfaceVariant = SurfaceVariantDark,
  onSurfaceVariant = OnSurfaceVariantDark,
  outline = OutlineDark,
  outlineVariant = OutlineVariantDark,
  error = ErrorDark,
  onError = OnErrorDark,
  errorContainer = ErrorContainerDark,
  onErrorContainer = OnErrorContainerDark,
)

private val AppShapes = Shapes(
  small = RoundedCornerShape(8.dp),
  medium = RoundedCornerShape(14.dp),
  large = RoundedCornerShape(20.dp),
)

@Composable
fun DocketPulseTheme(
  darkTheme: Boolean = isSystemInDarkTheme(),
  content: @Composable () -> Unit,
) {
  val colorScheme = if (darkTheme) DarkColorScheme else LightColorScheme
  val semanticColors = if (darkTheme) {
    DocketSemanticColors(
      warrantBg = WarrantBadgeBgDark,
      warrantFg = WarrantBadgeFgDark,
      investigationBg = InvestigationBadgeBgDark,
      investigationFg = InvestigationBadgeFgDark,
      syncedBg = VerifiedSyncBgDark,
      syncedFg = VerifiedSyncFgDark,
      bannerScrim = BannerScrimDark,
    )
  } else {
    DocketSemanticColors(
      warrantBg = WarrantBadgeBgLight,
      warrantFg = WarrantBadgeFgLight,
      investigationBg = InvestigationBadgeBgLight,
      investigationFg = InvestigationBadgeFgLight,
      syncedBg = VerifiedSyncBgLight,
      syncedFg = VerifiedSyncFgLight,
      bannerScrim = BannerScrimDark,
    )
  }

  CompositionLocalProvider(LocalDocketColors provides semanticColors) {
    MaterialTheme(
      colorScheme = colorScheme,
      typography = Typography,
      shapes = AppShapes,
      content = content,
    )
  }
}
