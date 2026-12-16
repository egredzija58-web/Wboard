// SPDX-License-Identifier: GPL-3.0-only
// Wboard: GIF-ovi preko KLIPY servisa – pretraga, preuzimanje i umetanje u aplikaciju.
package helium314.keyboard.latin

import android.content.ClipDescription
import android.content.Context
import android.content.SharedPreferences
import android.net.Uri
import android.os.Handler
import android.os.Looper
import android.view.inputmethod.EditorInfo
import android.widget.Toast
import androidx.core.content.FileProvider
import androidx.core.view.inputmethod.EditorInfoCompat
import androidx.core.view.inputmethod.InputContentInfoCompat
import org.json.JSONObject
import java.io.File
import java.net.HttpURLConnection
import java.net.URL
import java.net.URLEncoder
import java.util.UUID

object WboardGif {
    const val PREF_KEY = "wb_klipy_key"
    private const val PREF_CUSTOMER = "wb_klipy_customer"

    class Gif(val id: String, val previewUrl: String, val fullUrl: String, val width: Int, val height: Int)

    fun apiKey(prefs: SharedPreferences) = prefs.getString(PREF_KEY, "")?.trim() ?: ""

    private fun customer(prefs: SharedPreferences): String {
        prefs.getString(PREF_CUSTOMER, null)?.let { return it }
        val id = UUID.randomUUID().toString()
        prefs.edit().putString(PREF_CUSTOMER, id).apply()
        return id
    }

    private fun get(url: String): String {
        val c = URL(url).openConnection() as HttpURLConnection
        try {
            c.connectTimeout = 15000
            c.readTimeout = 20000
            val code = c.responseCode
            if (code != 200) throw Exception(if (code == 401 || code == 403) "ključ nije ispravan ($code)" else "greška $code")
            return c.inputStream.bufferedReader().use { it.readText() }
        } finally { c.disconnect() }
    }

    /** Prazan upit = popularni GIF-ovi. Poziva se izvan glavne niti. */
    fun search(prefs: SharedPreferences, query: String): List<Gif> {
        val key = apiKey(prefs)
        if (key.isEmpty()) throw Exception("nema KLIPY ključa")
        val base = "https://api.klipy.com/api/v1/${URLEncoder.encode(key, "UTF-8")}/gifs/"
        val common = "per_page=30&customer_id=${customer(prefs)}&content_filter=medium&locale=hr"
        val url = if (query.isBlank()) "${base}trending?$common"
            else "${base}search?q=${URLEncoder.encode(query.trim(), "UTF-8")}&$common"
        val root = JSONObject(get(url))
        val arr = root.optJSONObject("data")?.optJSONArray("data") ?: return emptyList()
        val out = ArrayList<Gif>()
        for (i in 0 until arr.length()) {
            val o = arr.optJSONObject(i) ?: continue
            if (o.optString("type", "gif") != "gif") continue // preskoči reklame
            val file = o.optJSONObject("file") ?: continue
            fun pick(size: String, fmt: String) = file.optJSONObject(size)?.optJSONObject(fmt)
            val prev = pick("sm", "webp") ?: pick("sm", "gif") ?: pick("xs", "gif") ?: continue
            val full = pick("md", "gif") ?: pick("sm", "gif") ?: pick("hd", "gif") ?: continue
            val pu = prev.optString("url"); val fu = full.optString("url")
            if (pu.isEmpty() || fu.isEmpty()) continue
            out.add(Gif(o.optString("id", i.toString()), pu, fu, prev.optInt("width", 1).coerceAtLeast(1), prev.optInt("height", 1).coerceAtLeast(1)))
        }
        return out
    }

    fun download(url: String): ByteArray {
        val c = URL(url).openConnection() as HttpURLConnection
        try {
            c.connectTimeout = 15000
            c.readTimeout = 30000
            if (c.responseCode != 200) throw Exception("greška ${c.responseCode}")
            return c.inputStream.use { it.readBytes() }
        } finally { c.disconnect() }
    }

    /** Spremi odabrani GIF i zapamti ga za umetanje kad se tipkovnica vrati u aplikaciju. */
    fun prepare(ctx: Context, gif: Gif): File {
        val dir = File(ctx.cacheDir, "gifs").apply { mkdirs() }
        dir.listFiles()?.filter { System.currentTimeMillis() - it.lastModified() > 3600_000L }?.forEach { it.delete() }
        val f = File(dir, "wboard_${gif.id.filter { it.isLetterOrDigit() }.take(40)}.gif")
        f.writeBytes(download(gif.fullUrl))
        pendingFile = f
        pendingUrl = gif.fullUrl
        pendingTime = System.currentTimeMillis()
        return f
    }

    @Volatile private var pendingFile: File? = null
    @Volatile private var pendingUrl: String? = null
    @Volatile private var pendingTime = 0L

    /** Poziva LatinIME kad tipkovnica krene u novom polju – ako čeka GIF, umetni ga. */
    @JvmStatic
    fun onStartInput(ime: LatinIME, editorInfo: EditorInfo?) {
        val f = pendingFile ?: return
        if (editorInfo == null || editorInfo.packageName == ime.packageName) return
        if (System.currentTimeMillis() - pendingTime > 60_000L) { pendingFile = null; return }
        val url = pendingUrl
        pendingFile = null
        Handler(Looper.getMainLooper()).postDelayed({ insert(ime, f, url) }, 250)
    }

    /** Zaboravi GIF koji čeka umetanje (ploča ga umeće odmah). */
    fun consumePending() { pendingFile = null }

    fun insertNow(ime: LatinIME, f: File, url: String?) = insert(ime, f, url)

    private fun insert(ime: LatinIME, f: File, url: String?) {
        val ei = ime.currentInputEditorInfo ?: return
        val types = EditorInfoCompat.getContentMimeTypes(ei)
        val uri: Uri = FileProvider.getUriForFile(ime, ime.packageName + ".updates", f)
        val content = InputContentInfoCompat(uri, ClipDescription("GIF", arrayOf("image/gif")), null)
        val accepts = types.any { ClipDescription.compareMimeTypes("image/gif", it) }
        when {
            accepts || types.isEmpty() -> ime.mKeyboardActionListener.onContent(content)
            url != null -> {
                ime.onTextInput(url)
                Toast.makeText(ime, "Ova aplikacija ne prima GIF-ove, umetnut je link", Toast.LENGTH_SHORT).show()
            }
        }
    }
}
