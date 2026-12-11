package com.finsnap.app.core.designsystem

import android.app.Activity
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalView
import androidx.core.view.WindowCompat

@Immutable
data class FinSnapExtendedColors(
    val income: Color,
    val incomeContainer: Color,
    val expense: Color,
    val expenseContainer: Color,
    val warning: Color,
    val warningContainer: Color
)

private val LightExtendedColors = FinSnapExtendedColors(
    income = IncomeLight,
    incomeContainer = IncomeContainerLight,
    expense = ExpenseLight,
    expenseContainer = ExpenseContainerLight,
    warning = WarningLight,
    warningContainer = WarningContainerLight
)

private val DarkExtendedColors = FinSnapExtendedColors(
    income = IncomeDark,
    incomeContainer = IncomeContainerDark,
    expense = ExpenseDark,
    expenseContainer = ExpenseContainerDark,
    warning = WarningDark,
    warningContainer = WarningContainerDark
)

val LocalFinSnapColors = staticCompositionLocalOf { LightExtendedColors }

private val LightColorScheme = lightColorScheme(
    primary = ForestPrimaryLight,
    onPrimary = OnForestPrimaryLight,
    primaryContainer = ForestContainerLight,
    onPrimaryContainer = OnForestContainerLight,
    secondary = SageSecondaryLight,
    onSecondary = OnSageSecondaryLight,
    secondaryContainer = SageContainerLight,
    onSecondaryContainer = OnSageContainerLight,
    background = PaperBackgroundLight,
    onBackground = InkOnPaperLight,
    surface = PaperBackgroundLight,
    onSurface = InkOnPaperLight,
    surfaceContainerLow = SurfaceWhiteLight,
    surfaceContainer = SurfaceTrackLight,
    surfaceContainerHigh = SurfaceHighLight,
    onSurfaceVariant = MutedInkLight,
    outlineVariant = HairlineLight,
    error = ExpenseLight,
    onError = Color.White,
    errorContainer = ExpenseContainerLight,
    onErrorContainer = ExpenseLight
)

private val DarkColorScheme = darkColorScheme(
    primary = SagePrimaryDark,
    onPrimary = OnSagePrimaryDark,
    primaryContainer = ForestContainerDark,
    onPrimaryContainer = OnForestContainerDark,
    secondary = SlateSecondaryDark,
    onSecondary = OnSlateSecondaryDark,
    secondaryContainer = SlateContainerDark,
    onSecondaryContainer = OnSlateContainerDark,
    background = PineBackgroundDark,
    onBackground = InkOnPineDark,
    surface = PineBackgroundDark,
    onSurface = InkOnPineDark,
    surfaceContainerLow = SurfacePineLowDark,
    surfaceContainer = SurfacePineTrackDark,
    surfaceContainerHigh = SurfacePineHighDark,
    onSurfaceVariant = MutedInkDark,
    outlineVariant = HairlineDark,
    error = ExpenseDark,
    onError = Color(0xFF310E08),
    errorContainer = ExpenseContainerDark,
    onErrorContainer = ExpenseDark
)

@Composable
fun FinSnapTheme(
    darkTheme: Boolean = isSystemInDarkTheme(),
    content: @Composable () -> Unit
) {
    val colorScheme = if (darkTheme) DarkColorScheme else LightColorScheme
    val extendedColors = if (darkTheme) DarkExtendedColors else LightExtendedColors

    val view = LocalView.current
    if (!view.isInEditMode) {
        SideEffect {
            val window = (view.context as? Activity)?.window ?: return@SideEffect
            WindowCompat.getInsetsController(window, view).apply {
                isAppearanceLightStatusBars = !darkTheme
                isAppearanceLightNavigationBars = !darkTheme
            }
        }
    }

    CompositionLocalProvider(LocalFinSnapColors provides extendedColors) {
        MaterialTheme(
            colorScheme = colorScheme,
            typography = FinSnapTypography,
            shapes = FinSnapShapes,
            content = content
        )
    }
}

object FinSnapTheme {
    val colors: FinSnapExtendedColors
        @Composable get() = LocalFinSnapColors.current
}
