package com.sejusa.hacknplanfeedback.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.unit.dp
import com.sejusa.hacknplanfeedback.R
import com.sejusa.hacknplanfeedback.data.Tag

/** Etiqueta de HacknPlan con su color. Con [onClick] null está fijada y no se puede quitar. */
@Composable
fun TagChip(tag: Tag, selected: Boolean, onClick: (() -> Unit)?) {
    val color = tagColor(tag) ?: MaterialTheme.colorScheme.secondary
    val onColor = contentColorOn(color)
    FilterChip(
        selected = selected,
        onClick = { onClick?.invoke() },
        label = { Text(tag.name) },
        enabled = onClick != null,
        leadingIcon = {
            if (selected) Icon(painterResource(R.drawable.ic_check), null, Modifier.size(FilterChipDefaults.IconSize))
            else Box(Modifier.size(12.dp).background(color, CircleShape))
        },
        colors = FilterChipDefaults.filterChipColors(
            selectedContainerColor = color,
            selectedLabelColor = onColor,
            selectedLeadingIconColor = onColor,
            disabledSelectedContainerColor = color,
            disabledLabelColor = onColor,
            disabledLeadingIconColor = onColor,
        ),
    )
}

/** Null si la etiqueta no tiene color o viene en un formato desconocido. */
private fun tagColor(tag: Tag): Color? = try {
    tag.color?.let { Color(android.graphics.Color.parseColor("#" + it.removePrefix("#"))) }
} catch (_: IllegalArgumentException) {
    null
}

/** Negro o blanco, el que más contraste con el fondo según WCAG. */
private fun contentColorOn(background: Color) = if (background.luminance() > 0.179f) Color.Black else Color.White
