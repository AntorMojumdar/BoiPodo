package com.antor.boipodo.ui

import android.content.Context
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue

enum class ThemeMode(val label: String) {
    SYSTEM("সিস্টেম"),
    LIGHT("লাইট"),
    SEPIA("সেপিয়া"),
    DARK("ডার্ক"),
    AMOLED("এমোলেড"),
}

enum class AnimMode(val label: String, val ms: Int) {
    REALISTIC("বাস্তবসম্মত", 520),
    SMOOTH("মসৃণ", 720),
    FAST("দ্রুত", 240),
    OFF("বন্ধ (সরাসরি পৃষ্ঠা বদল)", 0),
}

/** ব্যবহারকারীর পছন্দ — সব Local SharedPreferences-এ সংরক্ষিত, কোথাও পাঠানো হয় না। */
class AppSettings(context: Context) {
    private val prefs = context.applicationContext.getSharedPreferences("settings", Context.MODE_PRIVATE)

    private inline fun <reified T : Enum<T>> readEnum(key: String, default: T): T =
        runCatching { enumValueOf<T>(prefs.getString(key, null) ?: "") }.getOrDefault(default)

    var theme: ThemeMode by mutableStateOf(readEnum("theme", ThemeMode.DARK))
        private set
    var animMode: AnimMode by mutableStateOf(readEnum("anim", AnimMode.REALISTIC))
        private set
    var doublePage: Boolean by mutableStateOf(prefs.getBoolean("double_page", false))
        private set
    var fullscreenDefault: Boolean by mutableStateOf(prefs.getBoolean("fullscreen_default", true))
        private set
    var autoUpdateCheck: Boolean by mutableStateOf(prefs.getBoolean("auto_update_check", true))
        private set

    var wifiOnly: Boolean by mutableStateOf(prefs.getBoolean("wifi_only", false))
        private set

    /** অ্যাপের ভাষা; ডিফল্ট: ফোনের ভাষা (বাংলা/English/हिन्दी/اردو/العربية, নইলে English) */
    var language: AppLang by mutableStateOf(readEnum("lang", AppLang.SYSTEM))
        private set

    init { L.lang = language.resolved() }

    fun updateLanguage(v: AppLang) {
        language = v
        L.lang = v.resolved()
        prefs.edit().putString("lang", v.name).apply()
    }

    fun updateWifiOnly(v: Boolean) { wifiOnly = v; prefs.edit().putBoolean("wifi_only", v).apply() }
    fun updateTheme(v: ThemeMode) { theme = v; prefs.edit().putString("theme", v.name).apply() }
    fun updateAnim(v: AnimMode) { animMode = v; prefs.edit().putString("anim", v.name).apply() }
    fun updateDoublePage(v: Boolean) { doublePage = v; prefs.edit().putBoolean("double_page", v).apply() }
    fun updateFullscreenDefault(v: Boolean) { fullscreenDefault = v; prefs.edit().putBoolean("fullscreen_default", v).apply() }
    fun updateAutoUpdateCheck(v: Boolean) { autoUpdateCheck = v; prefs.edit().putBoolean("auto_update_check", v).apply() }
}
