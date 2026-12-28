package com.virtualap.app.ui.component

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.Dp

/**
 * What is only there sometimes, opening and closing under what stands above it. It brings the [gap]
 * over each of its children along, so nothing jumps by a gap when it starts or ends. That is why it
 * shares a plain Column with the row above it, instead of being a child of the group.
 */
@Composable
fun Eased(visible: Boolean, gap: Dp = GroupGap, content: @Composable ColumnScope.() -> Unit) {
    val motion = MaterialTheme.motionScheme
    AnimatedVisibility(
        visible = visible,
        enter = expandVertically(motion.defaultSpatialSpec()) + fadeIn(motion.defaultEffectsSpec()),
        exit = shrinkVertically(motion.defaultSpatialSpec()) + fadeOut(motion.defaultEffectsSpec())
    ) {
        Column(Modifier.padding(top = gap), verticalArrangement = Arrangement.spacedBy(gap), content = content)
    }
}
