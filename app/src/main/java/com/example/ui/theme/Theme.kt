package com.example.ui.theme

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.ReadOnlyComposable
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp

data class SemanticLedgerColors(
    val income: Color,
    val incomeContainer: Color,
    val expense: Color,
    val expenseContainer: Color,
    val previousBalance: Color,
    val previousBalanceContainer: Color,
    val cardBorder: Color,
    val heroStart: Color,
    val heroEnd: Color,
    val onHero: Color,
    val onHeroMuted: Color,
    val goldAccent: Color,
    val isDark: Boolean
)

private val LightSemanticColors = SemanticLedgerColors(
    income = IncomeEmerald,
    incomeContainer = IncomeContainerLight,
    expense = ExpenseCrimson,
    expenseContainer = ExpenseContainerLight,
    previousBalance = NeutralBalance,
    previousBalanceContainer = NeutralContainerLight,
    cardBorder = HairlineBorder,
    heroStart = ForestEmerald,
    heroEnd = DeepJade,
    onHero = Color(0xFFFDFCF9),
    onHeroMuted = Color(0xFFCDE2DB),
    goldAccent = ChampagneGold,
    isDark = false
)

private val DarkSemanticColors = SemanticLedgerColors(
    income = IncomeBright,
    incomeContainer = IncomeContainerDark,
    expense = ExpenseBright,
    expenseContainer = ExpenseContainerDark,
    previousBalance = DarkInkSecondary,
    previousBalanceContainer = NeutralContainerDark,
    cardBorder = ObsidianBorder,
    heroStart = Color(0xFF0A2A25),
    heroEnd = Color(0xFF145248),
    onHero = Color(0xFFF4F7F6),
    onHeroMuted = Color(0xFFB3CEC6),
    goldAccent = ChampagneGold,
    isDark = true
)

val LocalLedgerColors = staticCompositionLocalOf { LightSemanticColors }

private val LightColorScheme = lightColorScheme(
    primary = ForestEmerald,
    onPrimary = Color.White,
    primaryContainer = SageTint,
    onPrimaryContainer = ForestEmerald,
    secondary = DeepJade,
    onSecondary = Color.White,
    secondaryContainer = ParchmentSurface,
    onSecondaryContainer = InkPrimary,
    tertiary = ChampagneGold,
    onTertiary = InkPrimary,
    background = PaperBackground,
    onBackground = InkPrimary,
    surface = PureCard,
    onSurface = InkPrimary,
    surfaceVariant = ParchmentSurface,
    onSurfaceVariant = InkSecondary,
    outline = HairlineBorder,
    outlineVariant = Color(0xFFEBE7DE),
    error = ExpenseCrimson,
    onError = Color.White,
    errorContainer = ExpenseContainerLight,
    onErrorContainer = ExpenseCrimson
)

private val DarkColorScheme = darkColorScheme(
    primary = SoftMint,
    onPrimary = Color(0xFF06211B),
    primaryContainer = Color(0xFF13453C),
    onPrimaryContainer = Color(0xFFB3F2DD),
    secondary = ChampagneGold,
    onSecondary = Color(0xFF2B2317),
    secondaryContainer = ObsidianElevated,
    onSecondaryContainer = DarkInkPrimary,
    tertiary = ChampagneGold,
    onTertiary = Color(0xFF2B2317),
    background = ObsidianBackground,
    onBackground = DarkInkPrimary,
    surface = ObsidianCard,
    onSurface = DarkInkPrimary,
    surfaceVariant = ObsidianElevated,
    onSurfaceVariant = DarkInkSecondary,
    outline = ObsidianBorder,
    outlineVariant = Color(0xFF1E2B28),
    error = ExpenseBright,
    onError = Color(0xFF3E0F0B),
    errorContainer = ExpenseContainerDark,
    onErrorContainer = ExpenseBright
)

private val SaldoClaroShapes = Shapes(
    small = RoundedCornerShape(10.dp),
    medium = RoundedCornerShape(16.dp),
    large = RoundedCornerShape(22.dp),
    extraLarge = RoundedCornerShape(28.dp)
)

object SaldoClaroTheme {
    val ledgerColors: SemanticLedgerColors
        @Composable
        @ReadOnlyComposable
        get() = LocalLedgerColors.current
}

@Composable
fun MyApplicationTheme(
    darkTheme: Boolean = isSystemInDarkTheme(),
    content: @Composable () -> Unit
) {
    val colorScheme = if (darkTheme) DarkColorScheme else LightColorScheme
    val semanticColors = if (darkTheme) DarkSemanticColors else LightSemanticColors

    CompositionLocalProvider(LocalLedgerColors provides semanticColors) {
        MaterialTheme(
            colorScheme = colorScheme,
            typography = Typography,
            shapes = SaldoClaroShapes,
            content = content
        )
    }
}
