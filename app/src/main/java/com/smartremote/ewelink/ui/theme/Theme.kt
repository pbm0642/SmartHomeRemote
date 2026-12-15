package com.smartremote.ewelink.ui.theme

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color

val EwelinkBlue = Color(0xFF3B82F6)
val EwelinkBlueDark = Color(0xFF2563EB)
val EwelinkBgTop = Color(0xFFEAF2FC)
val EwelinkBg = Color(0xFFF7F9FC)
val EwelinkCard = Color(0xFFFFFFFF)
val EwelinkTextPrimary = Color(0xFF1F2937)
val EwelinkTextSecondary = Color(0xFF6B7280)
val RemoteSurface = Color(0xFFF3F5F8)
val RemoteKeyWhite = Color(0xFFFFFFFF)
val RemoteGreen = Color(0xFF16A34A)
val RemotePowerRed = Color(0xFFEF4444)

private val AppColorScheme = lightColorScheme(
    primary = EwelinkBlue,
    onPrimary = Color.White,
    background = EwelinkBg,
    onBackground = EwelinkTextPrimary,
    surface = EwelinkCard,
    onSurface = EwelinkTextPrimary,
    surfaceVariant = Color(0xFFEEF2F7),
    onSurfaceVariant = EwelinkTextSecondary
)

@Composable
fun SmartHomeRemoteTheme(content: @Composable () -> Unit) {
    MaterialTheme(
        colorScheme = AppColorScheme,
        content = content
    )
}
