package com.antor.boipodo.ui

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import java.util.Locale

/**
 * অ্যাপের ভাষা। SYSTEM = ফোনের ভাষা অনুসরণ (সমর্থিত না হলে English)।
 * নতুন ভাষা যোগ করতে: এখানে একটি এন্ট্রি দিন, [translate]-এর index মানচিত্র বাড়ান,
 * এবং StringsDict.kt-এর প্রতিটি সারিতে নতুন কলাম যোগ করুন।
 */
enum class AppLang(val code: String, val nativeName: String, val rtl: Boolean) {
    SYSTEM("system", "", false),
    BN("bn", "বাংলা", false),
    EN("en", "English", false),
    HI("hi", "हिन्दी", false),
    UR("ur", "اردو", true),
    AR("ar", "العربية", true);

    fun resolved(): AppLang {
        if (this != SYSTEM) return this
        return when (Locale.getDefault().language) {
            "bn" -> BN
            "hi" -> HI
            "ur" -> UR
            "ar" -> AR
            else -> EN
        }
    }
}

/**
 * বর্তমান ভাষা — Compose State, তাই বদলালে পর্দা নিজে থেকে নতুন ভাষায় আঁকা হয়।
 * UI-তে এবং ViewModel/ইভেন্ট ল্যাম্বডায় একই [tr] ব্যবহার করা যায়।
 */
object L {
    var lang: AppLang by mutableStateOf(AppLang.BN)
}

/**
 * [key] হলো মূল বাংলা লেখা (বাংলাই ডিফল্ট ও fallback)। `{0}`, `{1}` জায়গায় [args] বসে।
 * অনুবাদ না থাকলে বাংলা লেখাটিই ফেরত আসে — অ্যাপ কখনো ভাঙে না।
 */
fun tr(key: String, vararg args: Any): String = translate(L.lang, key, *args)

fun translate(lang: AppLang, key: String, vararg args: Any): String {
    val l = lang.resolved()
    var s = when (l) {
        AppLang.EN -> DICT[key]?.getOrNull(0)
        AppLang.HI -> DICT[key]?.getOrNull(1)
        AppLang.UR -> DICT[key]?.getOrNull(2)
        AppLang.AR -> DICT[key]?.getOrNull(3)
        else -> null
    }?.takeIf { it.isNotEmpty() } ?: key
    for (i in args.indices) s = s.replace("{$i}", args[i].toString())
    return s
}
