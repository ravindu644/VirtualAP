package com.virtualap.app.ui.viewmodel

import android.app.Application
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.virtualap.app.ui.util.withMinLoading
import com.virtualap.app.util.APManager
import com.virtualap.app.util.PreferencesManager
import com.virtualap.app.util.RootChecker
import com.virtualap.app.util.RootStatus
import com.virtualap.app.util.VirtualAPInstaller
import kotlinx.coroutines.launch

class AppViewModel(application: Application) : AndroidViewModel(application) {
    private val prefs = PreferencesManager
    private val returning = prefs.hasSeenRootCheck && prefs.rootAvailable

    var rootStatus by mutableStateOf(if (returning) RootStatus.Granted else RootStatus.Unknown)
        private set

    var welcomeDone by mutableStateOf(prefs.hasSeenWelcome)
        private set

    // Seeded from what the last run recorded, so a returning user lands on the
    // main screen at once; checkRoot() corrects it when the binaries are gone. It
    // counts only once root is granted.
    var installed by mutableStateOf(returning && !VirtualAPInstaller.payloadUpdateAvailable(application))
        private set

    init {
        // A returning user is rechecked quietly, so a revoked root routes to the
        // gate without a prompt. Nothing runs su under the welcome pager: a first
        // launch waits for the gate's button, an upgrade for finishWelcome().
        if (returning && welcomeDone) checkRoot()
    }

    fun finishWelcome() {
        prefs.hasSeenWelcome = true
        welcomeDone = true
        if (returning) checkRoot()
    }

    /**
     * Root first, then the payload. [loud] shows the Checking state and asks the
     * SU manager again (the first launch, the gate's button); the quiet form (pull
     * to refresh, the returning-user recheck) only moves the screen when an answer
     * changed. Both answers are in before the screen moves, so the gate hands over
     * to the installer with its loader still up.
     */
    fun checkRoot(loud: Boolean = false) {
        viewModelScope.launch {
            suspend fun look() = RootChecker.checkRootAccess(reprompt = loud).also {
                if (it == RootStatus.Granted) installed = isInstalled()
            }
            if (loud) rootStatus = RootStatus.Checking
            val status = if (loud) withMinLoading { look() } else look()
            prefs.rootAvailable = status == RootStatus.Granted
            prefs.hasSeenRootCheck = true
            rootStatus = status
        }
    }

    /** An outdated payload (APK update shipped new binaries) counts as not
     *  installed so the setup flow re-deploys them. */
    private suspend fun isInstalled() =
        APManager.isInstalled() && !VirtualAPInstaller.payloadUpdateAvailable(getApplication())

    /** The installer recorded the deployed payload version; nothing else to flip. */
    fun markInstalled() {
        installed = true
    }
}
