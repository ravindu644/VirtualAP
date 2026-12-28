package com.virtualap.app.ui.component

import androidx.compose.animation.animateColorAsState
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp

/**
 * The one button that moves a page on, at its foot: filled, full width, on the screen's own colour.
 * Disabled keeps the colours it is given, and they fade when a state changes them.
 */
@Composable
fun PrimaryActionBottomBar(
    onClick: () -> Unit,
    containerColor: Color,
    contentColor: Color,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    content: @Composable RowScope.() -> Unit,
) {
    val motion = MaterialTheme.motionScheme
    val container by animateColorAsState(containerColor, motion.defaultEffectsSpec(), label = "action_container")
    val onContainer by animateColorAsState(contentColor, motion.defaultEffectsSpec(), label = "action_content")
    Box(
        modifier = modifier
            .fillMaxWidth()
            .background(MaterialTheme.colorScheme.background)
            // As wide as the rows above it. A short window keeps the button but not all of the padding over and under it
            .padding(horizontal = screenGutter(), vertical = if (isShortHeight()) 8.dp else 16.dp)
            .navigationBarsPadding()
    ) {
        Button(
            onClick = onClick,
            enabled = enabled,
            modifier = Modifier.fillMaxWidth().heightIn(min = 56.dp),
            colors = ButtonDefaults.buttonColors(container, onContainer, container, onContainer),
            content = content
        )
    }
}
