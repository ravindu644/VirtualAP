package com.virtualap.app

import android.content.Context
import android.net.TetheringManager
import android.os.Looper

/**
 * Runs in app_process under su. TetheringManager.stopTethering(int) is hidden
 * from the SDK in Android 17 and needs TETHER_PRIVILEGED, which a normal app
 * cannot be granted; a root process has it. The class stays in the APK so the
 * root shell can find it without another binary.
 */
object NativeTether {
    @JvmStatic
    fun main(args: Array<String>) {
        // The stop path can block on a Binder reply; this exits even then, so
        // the app's root shell never waits on app_process forever.
        Thread {
            Thread.sleep(1200)
            Runtime.getRuntime().halt(0)
        }.start()
        try {
            Looper.prepareMainLooper()
            val activityThread = Class.forName("android.app.ActivityThread")
            val thread = activityThread.getMethod("systemMain").invoke(null)
            val context = activityThread.getMethod("getSystemContext").invoke(thread) as Context
            val manager = context.getSystemService("tethering") as TetheringManager
            manager.javaClass.getMethod("stopTethering", Int::class.javaPrimitiveType).invoke(manager, 1)
            // stopTethering talks to the service through getConnector, which
            // posts back to this looper; run it until the watchdog exits.
            Looper.loop()
        } catch (t: Throwable) {
            t.printStackTrace()
            Runtime.getRuntime().halt(1)
        }
    }
}
