package com.aborsato.swimtrack.ui.theme

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color

private val LightColors = lightColorScheme(primary = Color(0xFF0A304A), secondary = Color(0xFF16A5B8), tertiary = Color(0xFFB49A69), background = Color(0xFFF4F7F8), surface = Color.White, error = Color(0xFFBF4545))
private val DarkColors = darkColorScheme(primary = Color(0xFF78D6E0), secondary = Color(0xFFDDCFB1), background = Color(0xFF061F31), surface = Color(0xFF0A304A))
@Composable fun SwimTrackTheme(content: @Composable () -> Unit) { MaterialTheme(colorScheme = if (isSystemInDarkTheme()) DarkColors else LightColors, content = content) }
