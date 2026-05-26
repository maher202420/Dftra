package com.example.ui.theme

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color

// Default color schema elements
val PrimaryBlue = Color(0xFF1A237E)
val PrimaryLightBlue = Color(0xFF3F51B5)
val SecondaryGold = Color(0xFFFFD700)
val DebtRed = Color(0xFFD32F2F)
val FullyPaidGreen = Color(0xFF388E3C)

@Composable
fun DaftraTheme(
    darkTheme: Boolean = isSystemInDarkTheme(),
    primaryHex: String = "#1A237E",
    secondaryHex: String = "#FFD700",
    bgHex: String = "#FFFFFF",
    content: @Composable () -> Unit
) {
    // Attempt to parse dynamic preferences colors defined by the administrator
    val primaryColor = try {
        Color(android.graphics.Color.parseColor(primaryHex))
    } catch (e: Exception) {
        PrimaryBlue
    }

    val secondaryColor = try {
        Color(android.graphics.Color.parseColor(secondaryHex))
    } catch (e: Exception) {
        SecondaryGold
    }

    val backgroundColor = try {
        Color(android.graphics.Color.parseColor(bgHex))
    } catch (e: Exception) {
        if (darkTheme) Color(0xFF121212) else Color(0xFFF9F9F9)
    }

    val colorScheme = if (darkTheme) {
        darkColorScheme(
            primary = primaryColor,
            secondary = secondaryColor,
            background = Color(0xFF121212),
            surface = Color(0xFF1E1E1E),
            onPrimary = Color.White,
            onSecondary = Color.Black,
            onBackground = Color(0xFFE2E2E2),
            onSurface = Color(0xFFE2E2E2),
            error = DebtRed
        )
    } else {
        lightColorScheme(
            primary = primaryColor,
            secondary = secondaryColor,
            background = backgroundColor,
            surface = Color.White,
            onPrimary = Color.White,
            onSecondary = Color.Black,
            onBackground = Color(0xFF1F1F1F),
            onSurface = Color(0xFF1F1F1F),
            error = DebtRed
        )
    }

    MaterialTheme(
        colorScheme = colorScheme,
        typography = Typography,
        content = content
    )
}
