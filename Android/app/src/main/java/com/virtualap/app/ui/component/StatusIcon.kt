package com.virtualap.app.ui.component

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.requiredSize
import androidx.compose.foundation.layout.size
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ColorProducer
import androidx.compose.ui.graphics.painter.Painter
import androidx.compose.ui.unit.dp

/** What the access point is doing, as [StatusIcon] draws it. The word for it always stands beside the icon. */
enum class ApState { Running, Stopped, Changing, Failed }

/**
 * The access point's icon, which is also its status: a rounded square while it runs, a circle while
 * it does not, a ring around it while it changes. There are no status dots in this app.
 */
@Composable
fun StatusIcon(icon: Painter, state: ApState, modifier: Modifier = Modifier) {
    val colors = MaterialTheme.colorScheme
    val (container, content) = when (state) {
        ApState.Running -> colors.primary to colors.onPrimary
        ApState.Stopped -> colors.surfaceContainerHighest to colors.onSurfaceVariant
        ApState.Changing -> colors.secondaryContainer to colors.onSecondaryContainer
        ApState.Failed -> colors.errorContainer to colors.onErrorContainer
    }
    val motion = MaterialTheme.motionScheme
    // Read while drawing only, so a change never recomposes the card around it
    val fill = animateColorAsState(container, motion.defaultEffectsSpec(), label = "status_fill")
    val glyph = animateColorAsState(content, motion.defaultEffectsSpec(), label = "status_glyph")
    val corner = animateDpAsState(
        if (state == ApState.Running) 12.dp else 20.dp, motion.defaultSpatialSpec(), label = "status_corner"
    )
    Box(
        modifier = modifier
            .size(40.dp)
            .drawBehind { drawRoundRect(fill.value, cornerRadius = CornerRadius(corner.value.toPx())) },
        contentAlignment = Alignment.Center
    ) {
        Icon(icon, tint = ColorProducer { glyph.value }, contentDescription = null, modifier = Modifier.size(24.dp))
        AnimatedVisibility(
            visible = state == ApState.Changing,
            enter = fadeIn(motion.defaultEffectsSpec()),
            exit = fadeOut(motion.defaultEffectsSpec()),
            // Drawn 4dp outside the icon and taking no space, so nothing moves when it appears
            modifier = Modifier.requiredSize(54.dp)
        ) {
            CircularProgressIndicator(
                modifier = Modifier.requiredSize(54.dp),
                strokeWidth = 3.dp,
                trackColor = Color.Transparent
            )
        }
    }
}
