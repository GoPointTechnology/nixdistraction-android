package com.gopointtech.nixhello.ui

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.ReadOnlyComposable
import androidx.compose.ui.graphics.Color

/**
 * iOS NixHello palette (system grouped colors + NixCyan accent).
 * Light/dark follow [isSystemInDarkTheme].
 */
object NixPalette {
    val NixCyan = Color(0xFF02B7D5)
    val SplashBackground = Color(0xFF101114)
    val SplashNixText = Color(0xFFC8C9CC)
    val SplashOrange = Color(0xFFF04E23)
    val SplashOrangeMid = Color(0xFFF15D2E)
    val SplashOrangeDeep = Color(0xFF9A2A0A)
    val DeviceUuidPurple = Color(0xFFAF52DE)

    data class Colors(
        val accent: Color = NixCyan,
        val backgroundTop: Color,
        val backgroundBottom: Color,
        val card: Color,
        val tile: Color,
        val primaryText: Color,
        val secondaryText: Color,
        val separator: Color,
        val grayDot: Color,
        val offSiteDot: Color,
        val green: Color,
        val orange: Color,
        val red: Color,
        val blue: Color,
        val yellow: Color,
        val gray: Color,
        val cardShadow: Color,
    )

    val Light = Colors(
        backgroundTop = Color(0xFFFFFFFF),
        backgroundBottom = Color(0xFFF2F2F7),
        card = Color(0xFFF2F2F7),
        tile = Color(0xFFFFFFFF),
        primaryText = Color(0xFF000000),
        secondaryText = Color(0x993C3C43),
        separator = Color(0x4A3C3C43),
        grayDot = Color(0xFFC7C7CC),
        offSiteDot = Color(0xFFD1D1D6),
        green = Color(0xFF34C759),
        orange = Color(0xFFFF9500),
        red = Color(0xFFFF3B30),
        blue = Color(0xFF007AFF),
        yellow = Color(0xFFFFCC00),
        gray = Color(0xFF8E8E93),
        cardShadow = Color(0x14000000),
    )

    val Dark = Colors(
        backgroundTop = Color(0xFF000000),
        backgroundBottom = Color(0xFF1C1C1E),
        card = Color(0xFF1C1C1E),
        tile = Color(0xFF2C2C2E),
        primaryText = Color(0xFFFFFFFF),
        secondaryText = Color(0x99EBEBF5),
        separator = Color(0x99545458),
        grayDot = Color(0xFF48484A),
        offSiteDot = Color(0xFF3A3A3C),
        green = Color(0xFF30D158),
        orange = Color(0xFFFF9F0A),
        red = Color(0xFFFF453A),
        blue = Color(0xFF0A84FF),
        yellow = Color(0xFFFFD60A),
        gray = Color(0xFF8E8E93),
        cardShadow = Color(0x4D000000),
    )
}

@Composable
@ReadOnlyComposable
fun nixColors(): NixPalette.Colors =
    if (isSystemInDarkTheme()) NixPalette.Dark else NixPalette.Light

private val LightColors = lightColorScheme(
    primary = NixPalette.NixCyan,
    onPrimary = Color.White,
    secondary = NixPalette.NixCyan,
    background = NixPalette.Light.backgroundTop,
    surface = NixPalette.Light.card,
    onBackground = NixPalette.Light.primaryText,
    onSurface = NixPalette.Light.primaryText,
)

private val DarkColors = darkColorScheme(
    primary = NixPalette.NixCyan,
    onPrimary = Color.White,
    secondary = NixPalette.NixCyan,
    background = NixPalette.Dark.backgroundTop,
    surface = NixPalette.Dark.card,
    onBackground = NixPalette.Dark.primaryText,
    onSurface = NixPalette.Dark.primaryText,
)

@Composable
fun NixHelloTheme(content: @Composable () -> Unit) {
    MaterialTheme(
        colorScheme = if (isSystemInDarkTheme()) DarkColors else LightColors,
        content = content,
    )
}
