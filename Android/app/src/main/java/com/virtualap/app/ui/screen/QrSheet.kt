package com.virtualap.app.ui.screen

import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.virtualap.app.R
import com.virtualap.app.ui.component.DsBottomSheet
import com.virtualap.app.ui.theme.MonoMedium
import com.virtualap.app.ui.viewmodel.APViewModel
import com.virtualap.app.util.QrCodeGenerator

@Composable
internal fun QrSheet(vm: APViewModel, onDismiss: () -> Unit) {
    val config = vm.config
    val ssid = vm.status.ssid ?: config.ssid
    // The password is embedded in the QR so scanning joins automatically, and
    // shown in plain text under the SSID for people typing it by hand.
    val payload = remember(ssid, config.password, config.security, config.hidden) {
        QrCodeGenerator.wifiPayload(ssid, config.password, config.security, config.hidden)
    }
    val qr = remember(payload) { QrCodeGenerator.encode(payload, 600) }

    DsBottomSheet(
        onDismiss = onDismiss,
        title = stringResource(R.string.qr_title),
        subtitle = stringResource(R.string.qr_scan_hint),
        footer = null
    ) {
        Image(
            bitmap = qr,
            contentDescription = null,
            // The plate stays white under every palette: a scanner needs the contrast the QR
            // spec assumes, and a themed plate reads as a broken code.
            modifier = Modifier
                .align(Alignment.CenterHorizontally)
                .widthIn(max = 240.dp)
                .fillMaxWidth()
                .aspectRatio(1f)
                .background(Color.White, MaterialTheme.shapes.large)
                .padding(12.dp)
        )
        Column(Modifier.fillMaxWidth(), horizontalAlignment = Alignment.CenterHorizontally) {
            Text(ssid, style = MaterialTheme.typography.titleLarge, textAlign = TextAlign.Center)
            if (config.security != "open") {
                Text(config.password, style = MonoMedium, color = MaterialTheme.colorScheme.onSurfaceVariant, textAlign = TextAlign.Center)
            }
        }
    }
}
