package com.virtualap.app.ui.component

import android.app.Activity
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import android.provider.Settings
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.core.content.ContextCompat
import com.virtualap.app.R

/**
 * Asks for [permission] and, when the user says no, explains why. Allow asks again while Android
 * still shows the prompt. After "don't ask again" the prompt returns denied without appearing, so
 * Allow opens [settingsIntent] instead. Call the returned function with a callback that gets the
 * outcome: true once granted, false when the user walks away or is sent to Settings.
 */
@Composable
fun rememberPermissionRequest(
    permission: String,
    title: String,
    rationale: String,
    settingsIntent: Intent,
): ((Boolean) -> Unit) -> Unit {
    val context = LocalContext.current
    val activity = context as? Activity
    var showRationale by remember { mutableStateOf(false) }
    var onResult by remember { mutableStateOf<(Boolean) -> Unit>({}) }
    // Android answers a second request with "no" at once while its prompt for the first is on the
    // way, so a double tap would put the reason over a page that the first answer already opened
    var asking by remember { mutableStateOf(false) }
    val launcher = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { granted ->
        asking = false
        if (granted) onResult(true) else showRationale = true
    }

    if (showRationale) {
        val dismiss = {
            showRationale = false
            onResult(false)
        }
        DsDialog(
            onDismiss = dismiss,
            footer = {
                DialogFooterRow(
                    dismissLabel = stringResource(R.string.cancel),
                    confirmLabel = stringResource(R.string.allow),
                    onDismiss = dismiss,
                    onConfirm = {
                        showRationale = false
                        if (activity?.shouldShowRequestPermissionRationale(permission) == true) {
                            asking = true
                            launcher.launch(permission)
                        } else {
                            context.startActivity(settingsIntent)
                            onResult(false)
                        }
                    }
                )
            }
        ) {
            Text(text = title, style = MaterialTheme.typography.titleLarge)
            Text(
                text = rationale,
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }

    return request@{ callback ->
        if (asking) return@request
        onResult = callback
        when {
            ContextCompat.checkSelfPermission(context, permission) == PackageManager.PERMISSION_GRANTED -> callback(true)
            activity?.shouldShowRequestPermissionRationale(permission) == true -> showRationale = true
            else -> {
                asking = true
                launcher.launch(permission)
            }
        }
    }
}

/**
 * Asks for the running hotspot's notification before the hotspot is started, now or at boot. It
 * runs on with the app closed, and without the notification nothing on the phone would say so. So
 * there is no going on without it: call the returned function with what comes next, and that runs
 * only once the permission is there. Cancel leaves everything as it was, and so does the way
 * through Settings, after which the user taps again.
 */
@Composable
fun rememberOperationNotificationGate(): (() -> Unit) -> Unit {
    if (Build.VERSION.SDK_INT < Build.VERSION_CODES.TIRAMISU) return { it() }
    val context = LocalContext.current
    val request = rememberPermissionRequest(
        permission = android.Manifest.permission.POST_NOTIFICATIONS,
        title = stringResource(R.string.notification_permission_title),
        rationale = stringResource(R.string.notification_permission_rationale),
        settingsIntent = Intent(Settings.ACTION_APP_NOTIFICATION_SETTINGS)
            .putExtra(Settings.EXTRA_APP_PACKAGE, context.packageName)
    )
    return { next -> request { granted -> if (granted) next() } }
}
