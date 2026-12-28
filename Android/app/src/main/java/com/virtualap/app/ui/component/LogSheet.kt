package com.virtualap.app.ui.component

import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.runtime.Composable
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import com.virtualap.app.R
import com.virtualap.app.util.copyLog

/** The log of the last start or stop. It can be closed while that runs, which goes on without it. */
@Composable
fun LogSheet(
    logs: List<Pair<Int, String>>,
    subtitle: String,
    busy: Boolean,
    onDismiss: () -> Unit,
    onClear: () -> Unit,
) {
    val context = LocalContext.current
    // Derived, or every new line would draw the whole sheet again and not only the log in it
    val isEmpty by remember(logs) { derivedStateOf { logs.isEmpty() } }
    DsBottomSheet(
        onDismiss = onDismiss,
        title = stringResource(R.string.logs_title),
        subtitle = subtitle,
        titleAction = { DialogCloseButton(onClick = { close(onDismiss) }) },
        // At 320 tall two thirds are the title and the buttons, with no log between them
        fillFraction = if (isShortHeight()) 1f else 0.66f,
        footer = {
            DialogFooterRow(
                dismissLabel = stringResource(R.string.clear_logs),
                confirmLabel = stringResource(R.string.copy_logs),
                onDismiss = onClear,
                onConfirm = { context.copyLog(logs.map { it.second }) },
                dismissEnabled = !isEmpty && !busy,
                confirmEnabled = !isEmpty && !busy
            )
        }
    ) {
        TerminalConsole(
            if (isEmpty) listOf(0 to stringResource(R.string.no_logs_msg)) else logs,
            Modifier.fillMaxWidth().weight(1f)
        )
    }
}
