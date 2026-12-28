package com.virtualap.app.ui.screen

import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Close
import androidx.compose.material.icons.outlined.RestartAlt
import androidx.compose.material.icons.outlined.Security
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import com.virtualap.app.R
import com.virtualap.app.ui.component.SetupActionBar
import com.virtualap.app.ui.component.SetupFrame
import com.virtualap.app.ui.component.SetupHero
import com.virtualap.app.ui.component.SetupPage
import com.virtualap.app.util.RootChecker
import com.virtualap.app.util.RootStatus

/**
 * The root gate. Unknown asks, with the button that brings up the SU manager;
 * Checking shows the loader; Denied says so, and its button restarts the app,
 * which comes back here to ask again. Granted looks like Checking: the activity
 * moves on as soon as it lands, and only the words change on the way.
 */
@Composable
fun RootCheckScreen(rootStatus: RootStatus, onCheck: () -> Unit) {
    // While the page fades out it is told that root is granted, and the loader goes along to the next one
    val checking = rootStatus == RootStatus.Checking || rootStatus == RootStatus.Granted
    val denied = rootStatus == RootStatus.Denied
    val context = LocalContext.current
    val scheme = MaterialTheme.colorScheme

    Scaffold(
        containerColor = Color.Transparent,
        bottomBar = {
            SetupActionBar(
                label = stringResource(if (denied) R.string.restart_app else R.string.grant_root),
                icon = if (denied) Icons.Outlined.RestartAlt else Icons.Outlined.Security,
                onClick = { if (denied) RootChecker.restartApp(context) else onCheck() },
                visible = !checking
            )
        }
    ) { innerPadding ->
        SetupPage(innerPadding = innerPadding) {
            SetupFrame(
                title = stringResource(
                    when {
                        checking -> R.string.checking_root
                        denied -> R.string.root_denied
                        else -> R.string.root_access_title
                    }
                ),
                body = stringResource(if (denied) R.string.root_denied_body else R.string.root_access_body)
            ) {
                SetupHero(
                    loading = checking,
                    glyph = if (denied) Icons.Outlined.Close else Icons.Outlined.Security,
                    container = if (denied) scheme.errorContainer else scheme.primaryContainer,
                    onContainer = if (denied) scheme.onErrorContainer else scheme.onPrimaryContainer
                )
            }
        }
    }
}
