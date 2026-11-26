package id.ac.ub.sikap.ui.theme

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp

// Palet sama dengan SIKAP web: merah bata + krem.
val Brand = Color(0xFFC23B2E)
val BrandDark = Color(0xFF9C2E23)
val Cream = Color(0xFFF5EEE0)
val CreamCard = Color(0xFFFBF6EC)
val CreamDim = Color(0xFFE7DCC8)
val Ink = Color(0xFF2B211B)
val Muted = Color(0xFF8A7F6E)
val Success = Color(0xFF3E8E41)
val Warning = Color(0xFFC97A2B)

private val SikapColors = lightColorScheme(
    primary = Brand,
    onPrimary = Color.White,
    primaryContainer = Color(0xFFF6D9D3),
    onPrimaryContainer = BrandDark,
    secondary = Warning,
    onSecondary = Color.White,
    secondaryContainer = CreamDim,
    onSecondaryContainer = Ink,
    background = Cream,
    onBackground = Ink,
    surface = CreamCard,
    onSurface = Ink,
    surfaceVariant = CreamDim,
    onSurfaceVariant = Muted,
    surfaceContainer = CreamCard,
    surfaceContainerLow = CreamCard,
    surfaceContainerHigh = Color.White,
    surfaceContainerHighest = Color.White,
    outline = CreamDim,
    outlineVariant = CreamDim,
    error = Color(0xFFB3261E),
)

private val SikapShapes = Shapes(
    small = RoundedCornerShape(10.dp),
    medium = RoundedCornerShape(16.dp),
    large = RoundedCornerShape(24.dp),
)

@Composable
fun SikapTheme(content: @Composable () -> Unit) {
    MaterialTheme(colorScheme = SikapColors, shapes = SikapShapes, content = content)
}
