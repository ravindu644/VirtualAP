package com.virtualap.app.ui.screen

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.Crossfade
import androidx.compose.animation.ExitTransition
import androidx.compose.animation.fadeIn
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.consumeWindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.ime
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Settings
import androidx.compose.material.icons.outlined.WifiTetheringOff
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LocalContentColor
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.res.vectorResource
import androidx.compose.ui.unit.dp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.repeatOnLifecycle
import com.virtualap.app.R
import com.virtualap.app.ui.component.ButtonLabel
import com.virtualap.app.ui.component.DsTopBar
import com.virtualap.app.ui.component.PrimaryActionBottomBar
import com.virtualap.app.ui.component.PullToRefreshWrapper
import com.virtualap.app.ui.component.rememberOperationNotificationGate
import com.virtualap.app.ui.util.FullScreenLoading
import com.virtualap.app.ui.util.LoadingIndicator
import com.virtualap.app.ui.util.LoadingSize
import com.virtualap.app.ui.util.rememberClearFocus
import com.virtualap.app.ui.viewmodel.APViewModel
import com.virtualap.app.util.Hotspot
import kotlinx.coroutines.delay

@Composable
fun MainScreen(vm: APViewModel, onNavigateToSettings: () -> Unit, onRefresh: () -> Unit) {
    // The 3 s status poll lives with the screen: it stops when the app leaves
    // the foreground, so nothing runs a root shell in the background.
    val lifecycle = LocalLifecycleOwner.current.lifecycle
    LaunchedEffect(lifecycle) {
        lifecycle.repeatOnLifecycle(Lifecycle.State.STARTED) {
            while (true) {
                delay(3000)
                Hotspot.refresh()
            }
        }
    }

    val fade = MaterialTheme.motionScheme.defaultEffectsSpec<Float>()
    Scaffold(
        topBar = {
            DsTopBar(stringResource(R.string.app_name)) {
                IconButton(onClick = onNavigateToSettings) {
                    Icon(Icons.Outlined.Settings, contentDescription = stringResource(R.string.settings_title))
                }
            }
        },
        bottomBar = {
            AnimatedVisibility(vm.isReady, enter = fadeIn(fade), exit = ExitTransition.None) { StartStopBar(vm) }
        },
        contentWindowInsets = WindowInsets(0)
    ) { inner ->
        // The whole screen waits for the first load, so nothing flashes stale state
        // or pops in late (status, interfaces and containers all arrive together).
        Crossfade(
            vm.isReady,
            // The bar at the foot comes with the page, and must not push the indicator up as it does
            Modifier.fillMaxSize().padding(top = inner.calculateTopPadding()),
            fade,
            label = "first_load"
        ) { ready ->
            if (!ready) FullScreenLoading()
            // Status, interfaces, containers and root in one gesture
            else PullToRefreshWrapper(
                onRefresh = {
                    vm.refreshAllNow()
                    onRefresh()
                },
                // The bar stays behind the keyboard, so the page only pads for what the keyboard
                // takes beyond it, and a focused field scrolls into view above that
                modifier = Modifier
                    .padding(bottom = inner.calculateBottomPadding())
                    .consumeWindowInsets(inner)
                    .windowInsetsPadding(WindowInsets.ime)
            ) {
                Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(top = 8.dp)) {
                    StatusGroup(vm)
                    ConfigForm(vm)
                }
            }
        }
    }
}

/** The screen's one action. Stop is quiet, because stopping breaks nothing. */
@Composable
private fun StartStopBar(vm: APViewModel) {
    val colors = MaterialTheme.colorScheme
    val clearFocus = rememberClearFocus()
    val operationGate = rememberOperationNotificationGate()
    val busy = vm.phase != Hotspot.Phase.IDLE
    // By the phase first: the 3 s poll can see the access point come or go before the action is over
    val stops = when (vm.phase) {
        Hotspot.Phase.IDLE -> vm.status.running
        Hotspot.Phase.STARTING -> false
        Hotspot.Phase.STOPPING -> true
    }
    val possible = busy || stops || vm.config.isValid()
    PrimaryActionBottomBar(
        onClick = {
            clearFocus()
            if (stops) vm.stop() else operationGate { vm.start() }
        },
        // Busy keeps its colours: greyed out for a second or two, it would only flicker
        containerColor = when {
            stops -> colors.surfaceContainerHighest
            possible -> colors.primary
            else -> colors.onSurface.copy(alpha = 0.12f)
        },
        contentColor = when {
            stops -> colors.onSurface
            possible -> colors.onPrimary
            else -> colors.onSurface.copy(alpha = 0.38f)
        },
        enabled = possible && !busy
    ) {
        if (busy) {
            LoadingIndicator(LoadingSize.Small, color = LocalContentColor.current)
            Spacer(Modifier.width(8.dp))
            ButtonLabel(stringResource(if (stops) R.string.stopping else R.string.starting))
        } else {
            ButtonLabel(
                stringResource(if (stops) R.string.stop_ap else R.string.start_ap),
                if (stops) Icons.Outlined.WifiTetheringOff else ImageVector.vectorResource(R.drawable.ic_wifi_tethering)
            )
        }
    }
}
