package com.adi.employeeapp.ui.theme

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable

private val DarkColorScheme = darkColorScheme(
    primary = Primary80,
    secondary = Secondary80,
    tertiary = Pink80,
    error = ErrorDark,
    background = SurfaceDark,
    surface = SurfaceDark
)

private val LightColorScheme = lightColorScheme(
    primary = Primary40,
    secondary = Secondary40,
    tertiary = Pink40,
    error = ErrorLight,
    background = SurfaceLight,
    surface = SurfaceLight
)

/**
 * Theme utama aplikasi EmployeeApp
 * Mendukung light mode dan dark mode
 */
@Composable
fun EmployeeAppTheme(
    darkTheme: Boolean = isSystemInDarkTheme(), // Ikuti setting sistem
    content: @Composable () -> Unit
) {
    // Warna berdasarkan mode theme
    val colorScheme = if (darkTheme) {
        DarkColorScheme
    } else {
        LightColorScheme
    }

    // Aplikasikan MaterialTheme dengan colorScheme yang sudah ditentukan
    MaterialTheme(
        colorScheme = colorScheme,
        typography = Typography,
        content = content
    )
}
