package com.antor.boipodo.discover

import android.content.Context
import org.json.JSONArray
import org.json.JSONObject

/** খোঁজার ইতিহাস ও গণনা — শুধু ফোনের Local SharedPreferences-এ */
class SearchHistoryStore(ctx: Context) {
    private val prefs = ctx.applicationContext.getSharedPreferences("discover", Context.MODE_PRIVATE)

    companion object {
        /** প্রথমবার ব্যবহারে দেখানো পরামর্শ (পাবলিক ডোমেইন লেখক/বই) */
        val CURATED = listOf(
            "রবীন্দ্রনাথ ঠাকুর", "বঙ্কিমচন্দ্র", "শরৎচন্দ্র", "Sherlock Holmes",
            "Pride and Prejudice", "Frankenstein", "Mahabharata", "Plato",
        )
    }

    fun recent(): List<String> = runCatching {
        val a = JSONArray(prefs.getString("history", "[]"))
        (0 until a.length()).map { a.getString(it) }
    }.getOrDefault(emptyList())

    private fun counts(): JSONObject = runCatching { JSONObject(prefs.getString("counts", "{}")) }.getOrDefault(JSONObject())

    fun add(q: String) {
        val t = q.trim()
        if (t.isEmpty()) return
        val list = recent().filterNot { it.equals(t, true) }.toMutableList()
        list.add(0, t)
        val c = counts()
        c.put(t.lowercase(), c.optInt(t.lowercase(), 0) + 1)
        prefs.edit().putString("history", JSONArray(list.take(12)).toString())
            .putString("counts", c.toString()).apply()
    }

    fun remove(q: String) {
        val list = recent().filterNot { it == q }
        prefs.edit().putString("history", JSONArray(list).toString()).apply()
    }

    fun clear() { prefs.edit().remove("history").remove("counts").apply() }

    /** আপনার নিজের বেশি-খোঁজা শব্দ, তারপর পরামর্শ-তালিকা */
    fun popular(): List<String> {
        val c = counts()
        val own = c.keys().asSequence().map { it to c.optInt(it, 0) }
            .filter { it.second >= 2 }.sortedByDescending { it.second }.map { it.first }.take(4).toList()
        return (own + CURATED).distinct().take(8)
    }
}
