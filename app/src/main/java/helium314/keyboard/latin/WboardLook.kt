// SPDX-License-Identifier: GPL-3.0-only
// Wboard: izgled tipkovnice (tema, svoja boja, veličina, oblik) i tipke s dvije funkcije.
package helium314.keyboard.latin

import android.content.SharedPreferences
import android.content.res.Resources
import android.graphics.Color
import android.graphics.drawable.Drawable
import android.graphics.drawable.GradientDrawable
import android.graphics.drawable.InsetDrawable
import androidx.core.graphics.ColorUtils
import androidx.compose.runtime.getValue
import androidx.compose.runtime.setValue

object WboardLook {
    const val PREF_THEME = "wb_theme"
    const val PREF_CUSTOM_BG = "wb_custom_bg"
    const val PREF_CUSTOM_KEY = "wb_custom_key"
    const val PREF_CUSTOM_TEXT = "wb_custom_text"
    const val PREF_SIZE = "wb_size"
    const val PREF_SHAPE = "wb_shape"
    const val PREF_COMBOS = "wb_combos"
    const val PREF_ENTER = "wb_enter" // narancasta / tema / svoja
    const val PREF_ENTER_COLOR = "wb_enter_color"

    fun enterId(prefs: SharedPreferences) = prefs.getString(PREF_ENTER, "narancasta") ?: "narancasta"
    /** Boja tipke Enter (i ostalih istaknutih detalja). */
    fun enterColor(prefs: SharedPreferences): Int = when (enterId(prefs)) {
        "tema" -> currentTheme(prefs).spec
        "svoja" -> prefs.getInt(PREF_ENTER_COLOR, accent(prefs))
        else -> accent(prefs)
    }

    // ---- boja naglaska (accent) ----
    const val PREF_ACCENT = "wb_accent"
    const val DEFAULT_ACCENT = 0xFFFF6A2B.toInt()
    val ACCENT_PRESETS = listOf(
        "Narančasta" to 0xFFFF6A2B.toInt(), "Jantarna" to 0xFFFFB020.toInt(), "Crvena" to 0xFFEF4444.toInt(),
        "Ružičasta" to 0xFFEC4899.toInt(), "Ljubičasta" to 0xFF8B7CF6.toInt(), "Plava" to 0xFF3B82F6.toInt(),
        "Tirkizna" to 0xFF2EC4B6.toInt(), "Zelena" to 0xFF22C55E.toInt(),
    )
    fun accent(prefs: SharedPreferences) = prefs.getInt(PREF_ACCENT, DEFAULT_ACCENT)
    /** Trenutna boja naglaska (za tipkovnicu). */
    @Volatile @JvmField var accentCached: Int = DEFAULT_ACCENT
    val ACCENT: Int get() = accentCached

    class Theme(val id: String, val name: String, val bg: Int, val key: Int, val spec: Int, val text: Int)

    val THEMES = listOf(
        Theme("tamna", "Tamna", 0xFF202124.toInt(), 0xFF3C3D41.toInt(), 0xFF2B2C30.toInt(), 0xFFF1F1F1.toInt()),
        Theme("svijetla", "Svijetla", 0xFFE3E5E8.toInt(), 0xFFFFFFFF.toInt(), 0xFFC6C9CE.toInt(), 0xFF1F1F1F.toInt()),
        Theme("topla", "Topla", 0xFF2A1E16.toInt(), 0xFF4A3222.toInt(), 0xFF382619.toInt(), 0xFFFFE9D6.toInt()),
        Theme("plava", "Plava", 0xFF0F1E33.toInt(), 0xFF1F3B60.toInt(), 0xFF16304F.toInt(), 0xFFE6F0FF.toInt()),
        Theme("zelena", "Zelena", 0xFF13261C.toInt(), 0xFF244B36.toInt(), 0xFF1B3A2A.toInt(), 0xFFE3F5EA.toInt()),
    )
    const val DEFAULT_CUSTOM_BG = 0xFF1C2430.toInt()
    const val DEFAULT_CUSTOM_KEY = 0xFFFF6A2B.toInt()
    const val DEFAULT_CUSTOM_TEXT = 0xFF17181B.toInt()

    fun themeId(prefs: SharedPreferences) = prefs.getString(PREF_THEME, "tamna") ?: "tamna"

    fun currentTheme(prefs: SharedPreferences): Theme {
        val id = themeId(prefs)
        if (id == "svoja") {
            val bg = prefs.getInt(PREF_CUSTOM_BG, DEFAULT_CUSTOM_BG)
            val key = prefs.getInt(PREF_CUSTOM_KEY, DEFAULT_CUSTOM_KEY)
            return Theme("svoja", "Svoja", bg, key, ColorUtils.blendARGB(bg, key, 0.55f), prefs.getInt(PREF_CUSTOM_TEXT, DEFAULT_CUSTOM_TEXT))
        }
        return THEMES.firstOrNull { it.id == id } ?: THEMES[0]
    }

    // veličina: mala / srednja / velika
    fun sizeId(prefs: SharedPreferences) = prefs.getString(PREF_SIZE, "srednja") ?: "srednja"
    const val PREF_HEIGHT = "wb_height" // visina tipkovnice u postocima, 70–140
    fun heightPercent(prefs: SharedPreferences): Int =
        if (prefs.contains(PREF_HEIGHT)) prefs.getInt(PREF_HEIGHT, 100)
        else when (sizeId(prefs)) { "mala" -> 90; "velika" -> 115; else -> 100 }
    fun heightFactor(prefs: SharedPreferences) = heightPercent(prefs) / 100f

    // oblik: zaobljene / ravne / okrugle / samo (samo slova, bez okvira)
    fun shapeId(prefs: SharedPreferences) = prefs.getString(PREF_SHAPE, "zaobljene") ?: "zaobljene"
    fun hasBorders(prefs: SharedPreferences) = shapeId(prefs) != "samo"
    fun radiusDp(shape: String) = when (shape) { "ravne" -> 2f; "okrugle" -> 40f; "samo" -> -1f; else -> 8f }

    @Volatile var currentRadiusDp: Float = 8f

    /** Pozadina tipke u odabranom obliku (boju dodaje Colors kroz filter). */
    fun keyDrawable(): Drawable? {
        val r = currentRadiusDp
        if (r < 0) return null
        val d = Resources.getSystem().displayMetrics.density
        val shape = GradientDrawable().apply {
            cornerRadius = r * d
            setColor(Color.WHITE)
        }
        val h = (2.5f * d).toInt()
        val v = (4f * d).toInt()
        return InsetDrawable(shape, h, v, h, v)
    }

    // ---- tipke s dvije funkcije ----
    /** tipka -> što daje zadržavanje. "emoji" = emotikoni, inače znakovi odvojeni razmakom. */
    fun combos(prefs: SharedPreferences): List<Pair<String, String>> {
        val raw = prefs.getString(PREF_COMBOS, null) ?: ",\temoji\n.\t! ? … ;"
        return raw.lines().mapNotNull { l ->
            val p = l.split('\t')
            if (p.size == 2 && p[0].isNotEmpty() && p[1].isNotBlank()) p[0] to p[1].trim() else null
        }
    }

    fun saveCombos(prefs: SharedPreferences, list: List<Pair<String, String>>) {
        prefs.edit().putString(PREF_COMBOS, list.joinToString("\n") { "${it.first}\t${it.second}" }).apply()
    }

    const val PREF_URL_KEYS = "wb_url_keys" // true: kosa crta u adresama, @ u e-mail poljima
    const val PREF_ZOOM = "wb_zoom" // isklj / mala / srednja / velika
    /** Boja aplikacije očitana sa zaslona (samo kad je uključeno praćenje boje aplikacije). */
    @Volatile @JvmField var dynamicBg: Int? = null

    /** Tema za samu tipkovnicu: boja aplikacije ako je uključeno praćenje, inače odabrana tema. */
    fun keyboardTheme(prefs: SharedPreferences): Theme {
        val dyn = dynamicBg
        if (dyn != null && prefs.getBoolean(WboardColorService.PREF_FOLLOW, false)) return WboardColorService.themeFor(dyn)
        return currentTheme(prefs)
    }

    @Volatile @JvmField var urlKeys: Boolean = false
    @Volatile @JvmField var zoom: String = "srednja"
    @Volatile @JvmField var zoomBg: Int = 0xFF2B2C30.toInt()
    @Volatile @JvmField var zoomText: Int = 0xFFF1F1F1.toInt()

    @Volatile private var comboMap: Map<String, String> = mapOf("," to "emoji", "." to "! ? … ;")

    fun load(prefs: SharedPreferences) {
        comboMap = combos(prefs).toMap()
        currentRadiusDp = radiusDp(shapeId(prefs))
        urlKeys = prefs.getBoolean(PREF_URL_KEYS, false)
        accentCached = accent(prefs)
        zoom = prefs.getString(PREF_ZOOM, "srednja") ?: "srednja"
        val t = currentTheme(prefs)
        zoomBg = t.key
        zoomText = t.text
    }

    /** Što daje zadržavanje tipke s ovom oznakom (za crtanje male oznake), ili null. */
    @JvmStatic
    fun comboForLabel(label: String?): String? {
        if (label == null || label.length != 1) return null
        return comboMap[label.lowercase()]
    }

    fun holdLabel(hold: String) = if (hold == "emoji") "emotikoni" else hold

    /** Popup tipke za zadržavanje, ili null ako tipka nema kombinaciju. */
    @JvmStatic
    fun popupFor(keyId: String): List<String>? {
        val hold = comboMap[keyId] ?: return null
        if (hold == "emoji") return listOf("!noPanelAutoPopupKey!", "!icon/emoji_normal_key|!code/key_emoji")
        fun esc(t: String): String {
            var r = t.replace("\\", "\\\\").replace("|", "\\|").replace(",", "\\,").replace("%", "\\%")
            if (r.length > 1 && r.startsWith("!")) r = "\\" + r
            return r
        }
        val parts = hold.split(' ').filter { it.isNotEmpty() }.map { esc(it) }
        if (parts.isEmpty()) return null
        return if (parts.size == 1) listOf("!noPanelAutoPopupKey!", parts[0]) else parts
    }
}

/** Boja naglaska za postavke (Compose): promjena odmah osvježi sve ekrane. */
object WbAccentState {
    var value by androidx.compose.runtime.mutableIntStateOf(WboardLook.DEFAULT_ACCENT)
    private var loaded = false
    fun ensure(prefs: SharedPreferences) {
        if (loaded) return
        loaded = true
        value = WboardLook.accent(prefs)
    }
}
