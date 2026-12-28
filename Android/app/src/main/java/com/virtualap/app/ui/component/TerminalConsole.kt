package com.virtualap.app.ui.component

import android.util.Log
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.scrollBy
import androidx.compose.foundation.interaction.collectIsDraggedAsState
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.wrapContentWidth
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.AbsoluteAlignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.input.nestedscroll.NestedScrollConnection
import androidx.compose.ui.input.nestedscroll.NestedScrollSource
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.unit.dp
import com.virtualap.app.ui.theme.MonoSmall
import com.virtualap.app.ui.theme.warning

/**
 * A log, on a row's surface. Lines wrap. It stays on the last line as new ones come, until the
 * reader scrolls up, and again once they are back at the end.
 * It scrolls by itself, so [modifier] has to bound its height.
 */
@Composable
fun TerminalConsole(logs: List<Pair<Int, String>>, modifier: Modifier = Modifier) {
    // A log that is there already opens at its end, without a frame at its start
    val state = rememberLazyListState(initialFirstVisibleItemIndex = logs.lastIndex.coerceAtLeast(0))
    var follow by remember { mutableStateOf(true) }
    // Only the reader's own scroll up ends it. A new line also leaves the end below the edge
    val scrolledUp = remember {
        object : NestedScrollConnection {
            override fun onPostScroll(consumed: Offset, available: Offset, source: NestedScrollSource): Offset {
                if (consumed.y > 0) follow = false
                return Offset.Zero
            }
        }
    }
    // Compose refuses to scroll under a finger, so the lines that came meanwhile wait until it lifts
    val dragged by state.interactionSource.collectIsDraggedAsState()
    // A new line moves the end below the edge, and so does a phone turned to landscape
    LaunchedEffect(logs.size, state.canScrollForward, dragged) {
        if (!state.canScrollForward) {
            // Back at the end, or cleared for the next start or stop
            follow = true
        } else if (follow && !dragged) {
            state.scrollToItem(logs.lastIndex)
            // That puts the line's top at the top, and on a small screen a wrapped one can be taller than the log
            state.layoutInfo.visibleItemsInfo.lastOrNull()?.let { state.scrollBy(it.size.toFloat()) }
        }
    }

    LazyColumn(
        state = state,
        modifier = modifier
            .nestedScroll(scrolledUp)
            .clip(MaterialTheme.shapes.largeIncreased)
            .background(MaterialTheme.colorScheme.surfaceContainer),
        contentPadding = PaddingValues(16.dp)
    ) {
        items(logs) { (level, message) ->
            Text(
                message,
                // On the left in Arabic too, where a short line would stand at the other side of the long ones
                modifier = Modifier.fillMaxWidth().wrapContentWidth(AbsoluteAlignment.Left),
                style = MonoSmall,
                color = when (level) {
                    Log.ERROR -> MaterialTheme.colorScheme.error
                    Log.WARN -> MaterialTheme.colorScheme.warning
                    else -> MaterialTheme.colorScheme.onSurface
                }
            )
        }
    }
}
