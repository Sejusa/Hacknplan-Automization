package com.sejusa.hacknplanfeedback.ui

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.LocalTextStyle
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.sejusa.hacknplanfeedback.data.Style

/** Lo que tarda la hoja en cruzar la palabra. Es el `slashTime` de los menús del juego. */
private const val SLASH_MILLIS = 170

/** Letra de lo que se elige o se pulsa: en el juego es la gótica. */
val choiceTextStyle: TextStyle
    @Composable get() =
        if (LocalStyle.current == Style.Roninraver) MaterialTheme.typography.titleMedium else LocalTextStyle.current

/** Los botones de Material son siempre redondos: el tema no puede quitarles las esquinas. */
val buttonShape: Shape
    @Composable get() =
        if (LocalStyle.current == Style.Roninraver) MaterialTheme.shapes.medium else ButtonDefaults.shape

/** Una opción entre varias. En el estilo del juego, la elegida se marca con un tajo de acero con filo menta. */
@Composable
fun ChoiceText(text: String, selected: Boolean, modifier: Modifier = Modifier) {
    if (LocalStyle.current != Style.Roninraver) {
        Text(text, modifier)
        return
    }
    val slash by animateFloatAsState(if (selected) 1f else 0f, tween(SLASH_MILLIS))
    val steel = MaterialTheme.colorScheme.onSurface
    val edge = MaterialTheme.colorScheme.primary
    val blade = Modifier.drawBehind {
        if (slash > 0f) {
            drawPath(blade(slash, thickness = 5.dp), edge)
            drawPath(blade(slash, thickness = 2.dp), steel)
        }
    }
    Text(text, modifier.then(blade), style = choiceTextStyle)
}

/** Hoja bajo la palabra, algo inclinada y acabada en punta por los dos lados. [length] va de 0 a 1. */
private fun DrawScope.blade(length: Float, thickness: Dp): Path {
    val overhang = 8.dp.toPx()
    val start = Offset(-overhang, size.height + 3.dp.toPx())
    val tip = Offset(
        x = start.x + (size.width + 2 * overhang) * length,
        y = start.y - 4.dp.toPx() * length,
    )
    val belly = start + (tip - start) * 0.3f
    val half = thickness.toPx() / 2
    return Path().apply {
        moveTo(start.x, start.y)
        lineTo(belly.x, belly.y - half)
        lineTo(tip.x, tip.y)
        lineTo(belly.x, belly.y + half)
        close()
    }
}
