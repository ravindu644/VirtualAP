package com.virtualap.app.ui.component

import android.os.Build
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.WindowInsetsSides
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.only
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.SheetState
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.DialogWindowProvider
import com.virtualap.app.ui.util.rememberClearFocus
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.launch

/**
 * A bottom sheet: a title, a line under it, a body and a footer, over the page it belongs to.
 *
 * Laid out like [DsDialog] and for the same reason: [footer] comes after the
 * weighted body, so it is measured first at its natural height and the body
 * scrolls in whatever is left. The column takes the keyboard's height as
 * padding, which on a 320px-tall screen leaves the body a sliver, but the
 * footer and the focused field (verticalScroll brings it into view) stay
 * reachable. The sheet draws under the system bars, so the column pads for the
 * navigation bar itself. Without a [footer] the body scrolls down to the sheet's edge
 * instead, and ends above that bar.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun DsBottomSheet(
    onDismiss: () -> Unit,
    title: String,
    footer: (@Composable SheetCloser.() -> Unit)?,
    subtitle: String? = null,
    titleAction: (@Composable SheetCloser.() -> Unit)? = null,
    // The part of the screen a sheet fills whatever is in it, for one whose body scrolls by itself
    fillFraction: Float? = null,
    content: @Composable ColumnScope.() -> Unit,
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    val scope = rememberCoroutineScope()
    val closer = remember(sheetState) { SheetCloser(scope, sheetState) }
    val side = if (isCompactWidth()) 16.dp else 24.dp
    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        // A sheet tall enough to reach the top would draw its title under the
        // status bar, so the space it may grow into stops below it. In landscape the
        // navigation bar can stand at a side, and would lie over the rows' buttons.
        modifier = Modifier.windowInsetsPadding(WindowInsets.safeDrawing.only(WindowInsetsSides.Top + WindowInsetsSides.Horizontal)),
        containerColor = MaterialTheme.colorScheme.surfaceContainerHigh,
        contentWindowInsets = { WindowInsets(0) }
    ) {
        // Taken here, inside the sheet: the sheet is its own window, and a focus
        // manager taken outside it clears focus in the screen behind instead.
        val clearFocus = rememberClearFocus()
        // Three-button navigation: Android would draw a pale band over the sheet's foot, as Theme.kt says
        val window = (LocalView.current.parent as? DialogWindowProvider)?.window
        SideEffect { if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) window?.isNavigationBarContrastEnforced = false }
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .then(if (fillFraction != null) Modifier.fillMaxHeight(fillFraction) else Modifier)
                .pointerInput(Unit) { detectTapGestures { clearFocus() } }
                .imePadding()
                .then(if (footer != null) Modifier.navigationBarsPadding().padding(bottom = 16.dp) else Modifier)
                .padding(horizontal = side),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Column(Modifier.weight(1f)) {
                    Text(title, style = MaterialTheme.typography.titleLarge)
                    if (subtitle != null) {
                        Text(subtitle, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                }
                titleAction?.invoke(closer)
            }
            Column(
                modifier = if (fillFraction != null) Modifier.weight(1f)
                else Modifier.weight(1f, fill = false).verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(16.dp)
            ) {
                content()
                if (footer == null) Spacer(Modifier.navigationBarsPadding().height(8.dp))
            }
            footer?.invoke(closer)
        }
    }
}

/**
 * Handed to a sheet's footer. A sheet its caller simply stops showing is torn
 * down mid-frame and vanishes, so the footer's buttons [close] it: the sheet
 * slides away first and [close]'s action runs once it is gone. A swipe or a tap
 * on the scrim already animates out before onDismiss.
 *
 * Only the first [close] counts. A second tap during the slide-out would cancel
 * the first hide, and a cancelled hide completes too, so the action ran at once
 * and then again when the second hide finished: one tap, two actions.
 */
@OptIn(ExperimentalMaterial3Api::class)
class SheetCloser internal constructor(private val scope: CoroutineScope, private val state: SheetState) {
    private var closing = false

    fun close(then: () -> Unit) {
        if (closing) return
        closing = true
        scope.launch { state.hide() }.invokeOnCompletion { then() }
    }
}
