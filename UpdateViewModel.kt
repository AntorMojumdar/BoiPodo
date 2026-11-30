package com.antor.boipodo.ui

import android.app.Application
import android.content.Context
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.antor.boipodo.update.CheckResult
import com.antor.boipodo.update.DownloadResult
import com.antor.boipodo.update.ReleaseInfo
import com.antor.boipodo.update.UpdateChecker
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.launch
import java.io.File

sealed interface UpdateUi {
    data object Idle : UpdateUi
    data object Checking : UpdateUi
    data class UpToDate(val version: String) : UpdateUi
    data class Available(val info: ReleaseInfo) : UpdateUi
    data class Downloading(val info: ReleaseInfo, val progress: Float) : UpdateUi
    data class Ready(val info: ReleaseInfo, val file: File) : UpdateUi
    data class Failed(val message: String) : UpdateUi
}

class UpdateViewModel(app: Application) : AndroidViewModel(app) {
    private val appCtx: Context = app.applicationContext
    private val prefs = app.getSharedPreferences("settings", Context.MODE_PRIVATE)

    val state = MutableStateFlow<UpdateUi>(UpdateUi.Idle)

    /** অ্যাপ চালু হলে নিজে থেকে দেখানো "আপডেট আছে" ডায়ালগ */
    val prompt = MutableStateFlow<ReleaseInfo?>(null)

    fun currentVersion(): String = UpdateChecker.currentVersion(appCtx)

    fun check(manual: Boolean) {
        if (state.value is UpdateUi.Checking || state.value is UpdateUi.Downloading) return
        state.value = UpdateUi.Checking
        viewModelScope.launch {
            val result = UpdateChecker.check(appCtx)
            prefs.edit().putLong("update_last_check", System.currentTimeMillis()).apply()
            when (result) {
                is CheckResult.Available -> {
                    state.value = UpdateUi.Available(result.info)
                    if (!manual && prefs.getString("update_dismissed_tag", null) != result.info.tag) {
                        prompt.value = result.info
                    }
                }
                is CheckResult.UpToDate -> state.value = UpdateUi.UpToDate(result.latest)
                is CheckResult.Failed ->
                    // স্বয়ংক্রিয় যাচাই ব্যর্থ হলে চুপচাপ থাকে; অ্যাপ ব্যবহারে কোনো বাধা নেই
                    state.value = if (manual) UpdateUi.Failed(result.message) else UpdateUi.Idle
            }
        }
    }

    /** দিনে সর্বোচ্চ ২ বার স্বয়ংক্রিয় যাচাই */
    fun autoCheck(enabled: Boolean) {
        if (!enabled) return
        val last = prefs.getLong("update_last_check", 0L)
        if (System.currentTimeMillis() - last < 12L * 60 * 60 * 1000) return
        check(manual = false)
    }

    fun dismissPrompt() {
        prompt.value?.let { prefs.edit().putString("update_dismissed_tag", it.tag).apply() }
        prompt.value = null
    }

    fun download(info: ReleaseInfo) {
        if (state.value is UpdateUi.Downloading) return
        prompt.value = null
        state.value = UpdateUi.Downloading(info, 0f)
        viewModelScope.launch {
            when (val r = UpdateChecker.download(appCtx, info) { p ->
                state.value = UpdateUi.Downloading(info, p)
            }) {
                is DownloadResult.Ok -> state.value = UpdateUi.Ready(info, r.file)
                is DownloadResult.Fail -> state.value = UpdateUi.Failed(r.message)
            }
        }
    }
}
