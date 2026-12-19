package top.niunaijun.blackboxa.spaces

import android.content.Context
import org.json.JSONArray
import org.json.JSONObject

data class Space(val id: Int, var name: String, val apps: MutableList<String> = mutableListOf())

object SpacesStore {
    private const val PREF = "spaces_store"
    private const val KEY = "spaces"
    private const val NEXT = "next_id"
    private const val FIRST_ID = 10

    fun load(ctx: Context): MutableList<Space> {
        val raw = ctx.getSharedPreferences(PREF, Context.MODE_PRIVATE).getString(KEY, "[]") ?: "[]"
        val arr = JSONArray(raw)
        val out = mutableListOf<Space>()
        for (i in 0 until arr.length()) {
            val o = arr.getJSONObject(i)
            val apps = mutableListOf<String>()
            val a = o.getJSONArray("apps")
            for (j in 0 until a.length()) apps.add(a.getString(j))
            out.add(Space(o.getInt("id"), o.getString("name"), apps))
        }
        return out
    }

    fun save(ctx: Context, list: List<Space>) {
        val arr = JSONArray()
        for (s in list) {
            val o = JSONObject()
            o.put("id", s.id)
            o.put("name", s.name)
            val a = JSONArray()
            for (p in s.apps) a.put(p)
            o.put("apps", a)
            arr.put(o)
        }
        ctx.getSharedPreferences(PREF, Context.MODE_PRIVATE).edit().putString(KEY, arr.toString()).apply()
    }

    fun create(ctx: Context, name: String): Space {
        val prefs = ctx.getSharedPreferences(PREF, Context.MODE_PRIVATE)
        val id = prefs.getInt(NEXT, FIRST_ID)
        prefs.edit().putInt(NEXT, id + 1).apply()
        val list = load(ctx)
        val s = Space(id, name)
        list.add(s)
        save(ctx, list)
        return s
    }

    fun update(ctx: Context, space: Space) {
        val list = load(ctx)
        val i = list.indexOfFirst { it.id == space.id }
        if (i >= 0) list[i] = space else list.add(space)
        save(ctx, list)
    }

    fun delete(ctx: Context, id: Int) {
        save(ctx, load(ctx).filter { it.id != id })
    }
}
