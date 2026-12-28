package com.virtualap.app.util

import android.content.ComponentName
import android.content.Context
import android.content.Intent
import com.topjohnwu.superuser.Shell
import com.topjohnwu.superuser.ShellUtils
import com.virtualap.app.MainActivity
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

/** Unknown is a first launch before the gate's button was pressed. */
enum class RootStatus { Unknown, Checking, Granted, Denied }

object RootChecker {
    /**
     * Granted only if the app holds root and a live `id` runs; Denied when no shell
     * can be had at all. After a denial libsu keeps a non-root shell, so only a
     * [reprompt] (the gate's button) opens a fresh one, which is what brings the SU
     * manager's prompt up: the Quick Settings tile can have been refused before it in the
     * same process. The quiet checks reuse the cached one.
     */
    suspend fun checkRootAccess(reprompt: Boolean = false): RootStatus = withContext(Dispatchers.IO) {
        val granted = runCatching {
            if (Shell.isAppGrantedRoot() != true) {
                if (reprompt) Shell.getCachedShell()?.close()
                Shell.cmd("id").exec()
            }
            Shell.isAppGrantedRoot() == true && ShellUtils.fastCmdResult("id")
        }.getOrDefault(false)
        if (granted) RootStatus.Granted else RootStatus.Denied
    }

    /**
     * After a no. A root manager can hide su from an app as its process starts, so only a new
     * process is sure to see a later grant. It opens on the gate again. A running hotspot is not
     * a child of the app and stays up.
     */
    fun restartApp(context: Context) {
        context.startActivity(Intent.makeRestartActivityTask(ComponentName(context, MainActivity::class.java)))
        Runtime.getRuntime().exit(0)
    }
}
