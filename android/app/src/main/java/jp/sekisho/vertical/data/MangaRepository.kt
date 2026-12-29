package jp.sekisho.vertical.data

import android.content.Context
import org.json.JSONArray
import org.json.JSONObject
import java.util.UUID

/** 漫画1作品：作品名と、どこまで読んだか（「112巻」「2027年3号」など自由に書く） */
data class Manga(val id: String, val title: String, val progress: String, val updated: Long)

/** 漫画リスト（端末内に保存）。最近更新した作品が上に来る */
class MangaRepository(context: Context) {
    private val sp = context.applicationContext.getSharedPreferences("manga", Context.MODE_PRIVATE)

    fun list(): List<Manga> = runCatching {
        val arr = JSONArray(sp.getString(KEY, "[]"))
        (0 until arr.length()).map { i ->
            val o = arr.getJSONObject(i)
            Manga(o.getString("id"), o.optString("title"), o.optString("progress"), o.optLong("updated"))
        }
    }.getOrDefault(emptyList()).sortedByDescending { it.updated }

    fun get(id: String): Manga? = list().firstOrNull { it.id == id }

    fun add(title: String, progress: String): Manga {
        val m = Manga(UUID.randomUUID().toString(), title.trim(), progress.trim(), System.currentTimeMillis())
        save(list() + m)
        return m
    }

    fun update(id: String, title: String, progress: String) {
        save(list().map { if (it.id == id) it.copy(title = title.trim(), progress = progress.trim(), updated = System.currentTimeMillis()) else it })
    }

    fun delete(id: String) = save(list().filterNot { it.id == id })

    private fun save(items: List<Manga>) {
        val arr = JSONArray()
        items.forEach { arr.put(JSONObject().put("id", it.id).put("title", it.title).put("progress", it.progress).put("updated", it.updated)) }
        sp.edit().putString(KEY, arr.toString()).commit()
    }

    private companion object { const val KEY = "items" }
}
