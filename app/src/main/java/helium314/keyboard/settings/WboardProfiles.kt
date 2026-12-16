// SPDX-License-Identifier: GPL-3.0-only
// Wboard: spremanje postavki pod više naziva i ponovno učitavanje (lokalno, na mobitelu).
package helium314.keyboard.settings

import android.content.Context
import android.content.SharedPreferences
import helium314.keyboard.latin.WboardPersonal
import org.json.JSONArray
import org.json.JSONObject
import java.io.File

object WboardProfiles {
    /** Moj rječnik i osobni podaci se ne diraju pri učitavanju. */
    private val EXCLUDED = setOf(
        WboardPersonal.PREF_WORDS, WboardPersonal.PREF_EMAIL, WboardPersonal.PREF_EMAIL2,
        WboardPersonal.PREF_PHONE, WboardPersonal.PREF_ADDRESS, WboardPersonal.PREF_NAME,
        helium314.keyboard.latin.WboardGif.PREF_KEY, "wb_klipy_customer",
    )

    private fun dir(ctx: Context) = File(ctx.filesDir, "wboard_profiles").apply { mkdirs() }
    private fun safe(name: String) = name.trim().replace(Regex("[^\\p{L}\\p{N} _-]"), "_").take(40)

    fun list(ctx: Context): List<String> =
        dir(ctx).listFiles { f -> f.name.endsWith(".json") }?.map { it.name.removeSuffix(".json") }?.sorted() ?: emptyList()

    fun save(ctx: Context, prefs: SharedPreferences, name: String): Boolean {
        val n = safe(name)
        if (n.isEmpty()) return false
        val o = JSONObject()
        prefs.all.forEach { (k, v) ->
            if (k in EXCLUDED || v == null) return@forEach
            val e = JSONObject()
            when (v) {
                is Boolean -> e.put("t", "b").put("v", v)
                is Int -> e.put("t", "i").put("v", v)
                is Long -> e.put("t", "l").put("v", v)
                is Float -> e.put("t", "f").put("v", v.toDouble())
                is String -> e.put("t", "s").put("v", v)
                is Set<*> -> e.put("t", "set").put("v", JSONArray(v.map { it.toString() }))
                else -> return@forEach
            }
            o.put(k, e)
        }
        File(dir(ctx), "$n.json").writeText(o.toString())
        return true
    }

    fun load(ctx: Context, prefs: SharedPreferences, name: String): Boolean {
        val f = File(dir(ctx), "${safe(name)}.json")
        if (!f.exists()) return false
        val o = JSONObject(f.readText())
        val e = prefs.edit()
        prefs.all.keys.filter { it !in EXCLUDED && !o.has(it) }.forEach { e.remove(it) }
        o.keys().forEach { k ->
            if (k in EXCLUDED) return@forEach
            val item = o.getJSONObject(k)
            when (item.getString("t")) {
                "b" -> e.putBoolean(k, item.getBoolean("v"))
                "i" -> e.putInt(k, item.getInt("v"))
                "l" -> e.putLong(k, item.getLong("v"))
                "f" -> e.putFloat(k, item.getDouble("v").toFloat())
                "s" -> e.putString(k, item.getString("v"))
                "set" -> {
                    val a = item.getJSONArray("v")
                    e.putStringSet(k, (0 until a.length()).map { a.getString(it) }.toSet())
                }
            }
        }
        e.apply()
        return true
    }

    fun delete(ctx: Context, name: String) { File(dir(ctx), "${safe(name)}.json").delete() }
}
