package com.example.ui.theme

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import com.example.model.VerticalType

@Composable
fun DurvaKavachTheme(
    vertical: VerticalType = VerticalType.AGRI_CENTER,
    darkTheme: Boolean = isSystemInDarkTheme(),
    content: @Composable () -> Unit
) {
    val colorScheme = if (darkTheme) {
        darkColorScheme(
            primary = vertical.accentColor,
            onPrimary = Color(0xFF07131D),
            primaryContainer = vertical.primaryColor,
            onPrimaryContainer = Color.White,
            secondary = vertical.secondaryColor,
            onSecondary = Color.White,
            background = DurvaSurfaceDark,
            onBackground = Color(0xFFE6EDF3),
            surface = DurvaCardDark,
            onSurface = Color(0xFFE6EDF3),
            surfaceVariant = Color(0xFF212E3B),
            onSurfaceVariant = Color(0xFFA9B7C6),
            error = DurvaError
        )
    } else {
        lightColorScheme(
            primary = vertical.primaryColor,
            onPrimary = Color.White,
            primaryContainer = vertical.containerColor,
            onPrimaryContainer = vertical.primaryColor,
            secondary = vertical.secondaryColor,
            onSecondary = Color.White,
            background = DurvaSurfaceLight,
            onBackground = Color(0xFF0F172A),
            surface = Color.White,
            onSurface = Color(0xFF0F172A),
            surfaceVariant = Color(0xFFE8EEF5),
            onSurfaceVariant = Color(0xFF475569),
            error = DurvaError
        )
    }

    MaterialTheme(
        colorScheme = colorScheme,
        typography = Typography,
        content = content
    )
}
