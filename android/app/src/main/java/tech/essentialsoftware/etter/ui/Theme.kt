package tech.essentialsoftware.etter.ui

import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp

private val MuseColors = darkColorScheme(
    primary = Color(0xFFCBB8FF),
    onPrimary = Color(0xFF2A1755),
    primaryContainer = Color(0xFF3D2A75),
    onPrimaryContainer = Color(0xFFE9E0FF),
    secondary = Color(0xFF9FF3D6),
    onSecondary = Color(0xFF0C3B2E),
    secondaryContainer = Color(0xFF14453A),
    onSecondaryContainer = Color(0xFFC9F5E7),
    background = Color(0xFF0B0612),
    onBackground = Color(0xFFECE6F5),
    surface = Color(0xFF0F0A1C),
    onSurface = Color(0xFFECE6F5),
    surfaceVariant = Color(0xFF272040),
    onSurfaceVariant = Color(0xFFB7AECB),
    surfaceContainer = Color(0xFF1B1430),
    surfaceContainerHigh = Color(0xFF251C40),
    surfaceContainerHighest = Color(0xFF302650),
    outline = Color(0xFF6F6390),
    error = Color(0xFFF2B8B5),
    onError = Color(0xFF601410),
)

private val ExpressiveShapes = Shapes(
    extraSmall = RoundedCornerShape(8.dp),
    small = RoundedCornerShape(16.dp),
    medium = RoundedCornerShape(24.dp),
    large = RoundedCornerShape(28.dp),
    extraLarge = RoundedCornerShape(36.dp),
)

@Composable
fun EtterTheme(
    content: @Composable () -> Unit,
) {
    MaterialTheme(
        colorScheme = MuseColors,
        shapes = ExpressiveShapes,
        content = content,
    )
}
