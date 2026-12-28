package com.virtualap.app.util

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.content.Intent
import android.net.Uri
import android.widget.Toast
import com.virtualap.app.R

/** No browser at all on a locked-down profile: the tap does nothing rather than crash. */
fun Context.openUrl(url: String) {
    runCatching { startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(url))) }
}

fun Context.copyText(label: String, text: String) =
    getSystemService(ClipboardManager::class.java).setPrimaryClip(ClipData.newPlainText(label, text))

fun Context.copyLog(lines: List<String>) {
    copyText(getString(R.string.terminal_logs), lines.joinToString("\n"))
    Toast.makeText(this, R.string.logs_copied, Toast.LENGTH_SHORT).show()
}
