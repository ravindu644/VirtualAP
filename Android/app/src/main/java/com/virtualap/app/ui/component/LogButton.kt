package com.virtualap.app.ui.component

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.Article
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.graphics.ColorProducer
import androidx.compose.ui.graphics.vector.rememberVectorPainter
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.virtualap.app.R

/** Blinks while there is something to watch, and stays lit in the error colours until a failure has been read. */
@Composable
fun LogButton(busy: Boolean, unread: Boolean, onClick: () -> Unit) {
    val colors = MaterialTheme.colorScheme
    val effects = MaterialTheme.motionScheme
    val glyph = animateColorAsState(
        when {
            busy -> colors.onSecondaryContainer
            unread -> colors.onErrorContainer
            else -> colors.onSurfaceVariant
        },
        effects.defaultEffectsSpec(), label = "log_glyph"
    )
    IconButton(onClick) {
        // Both fade, so the blink never stops halfway
        AnimatedVisibility(busy, enter = fadeIn(effects.defaultEffectsSpec()), exit = fadeOut(effects.defaultEffectsSpec())) { Blink() }
        AnimatedVisibility(unread, enter = fadeIn(effects.defaultEffectsSpec()), exit = fadeOut(effects.defaultEffectsSpec())) {
            Box(Modifier.size(40.dp).background(colors.errorContainer, CircleShape))
        }
        Icon(
            rememberVectorPainter(Icons.AutoMirrored.Outlined.Article),
            tint = ColorProducer { glyph.value },
            contentDescription = stringResource(R.string.view_logs)
        )
    }
}

@Composable
private fun Blink() {
    val color = MaterialTheme.colorScheme.secondaryContainer
    // From 0 to 1 on purpose: with animations off, Compose jumps to the target, so it stays lit.
    // Material's motion scheme has nothing that repeats, so this is the app's one timing of its own
    val alpha = rememberInfiniteTransition(label = "log")
        .animateFloat(initialValue = 0f, targetValue = 1f, animationSpec = infiniteRepeatable(tween(700), RepeatMode.Reverse), label = "blink")
    Box(Modifier.size(40.dp).drawBehind { drawCircle(color, alpha = alpha.value) })
}
