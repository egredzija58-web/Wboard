// SPDX-License-Identifier: GPL-3.0-only
// Wboard: GIF ploča unutar same tipkovnice – izdiže se iznad tipkovnice i spušta,
// bez ponovnog učitavanja tipkovnice. Tipkanje dok je otvorena ide u polje za pretragu.
package helium314.keyboard.latin

import android.animation.ValueAnimator
import android.content.Context
import android.graphics.ImageDecoder
import android.graphics.Outline
import android.graphics.Typeface
import android.graphics.drawable.AnimatedImageDrawable
import android.graphics.drawable.BitmapDrawable
import android.graphics.drawable.Drawable
import android.graphics.drawable.GradientDrawable
import android.os.Build
import android.os.Handler
import android.os.Looper
import android.text.SpannableStringBuilder
import android.text.Spanned
import android.text.style.ForegroundColorSpan
import android.util.LruCache
import android.util.TypedValue
import android.view.Gravity
import android.view.View
import android.view.ViewGroup
import android.view.ViewOutlineProvider
import android.view.animation.DecelerateInterpolator
import android.widget.FrameLayout
import android.widget.HorizontalScrollView
import android.widget.ImageView
import android.widget.LinearLayout
import android.widget.ProgressBar
import android.widget.TextView
import android.widget.Toast
import androidx.core.graphics.ColorUtils
import helium314.keyboard.keyboard.KeyboardSwitcher
import helium314.keyboard.keyboard.internal.keyboard_parser.floris.KeyCode
import helium314.keyboard.latin.common.Constants
import helium314.keyboard.latin.utils.prefs
import java.nio.ByteBuffer
import java.util.concurrent.Executors

object WboardGifPanel {
    private val main = Handler(Looper.getMainLooper())
    private val io = Executors.newFixedThreadPool(3)
    private val thumbs = LruCache<String, Drawable>(60)

    private var panel: LinearLayout? = null
    private var results: LinearLayout? = null
    private var status: TextView? = null
    private var progress: ProgressBar? = null
    private var searchView: TextView? = null
    private var animator: ValueAnimator? = null
    private var ime: LatinIME? = null
    private var query = StringBuilder()
    private var searchSeq = 0
    private var busy = false

    @JvmStatic
    var isOpen = false
        private set

    /** Ukupna visina ploče kad je otvorena (za izračun dijela zaslona koji pripada tipkovnici). */
    @JvmStatic
    fun visibleHeight(): Int = panel?.takeIf { it.isShown }?.height ?: 0

    private fun dp(ctx: Context, v: Float) = (v * ctx.resources.displayMetrics.density).toInt()

    fun toggle(ime: LatinIME) {
        if (isOpen) close(true) else open(ime)
    }

    private fun open(ime: LatinIME) {
        if (WboardGif.apiKey(ime.prefs()).isEmpty()) {
            Toast.makeText(ime, "Za GIF-ove upiši KLIPY ključ u postavkama Wboarda (Ostalo)", Toast.LENGTH_LONG).show()
            return
        }
        val frame = KeyboardSwitcher.getInstance().wrapperView?.parent as? LinearLayout ?: return
        this.ime = ime
        val p = ensurePanel(ime, frame)
        isOpen = true
        query.clear()
        updateSearchText()
        results?.removeAllViews()
        search()
        val target = dp(ime, 236f)
        animator?.cancel()
        p.visibility = View.VISIBLE
        animator = ValueAnimator.ofInt(p.layoutParams.height.coerceAtLeast(0), target).apply {
            duration = 200
            interpolator = DecelerateInterpolator()
            addUpdateListener { p.layoutParams.height = it.animatedValue as Int; p.requestLayout() }
            start()
        }
    }

    @JvmStatic
    fun close(animate: Boolean) {
        val p = panel ?: return
        if (!isOpen && p.visibility == View.GONE) return
        isOpen = false
        searchSeq++
        animator?.cancel()
        if (!animate) {
            p.layoutParams.height = 0; p.visibility = View.GONE; p.requestLayout(); return
        }
        animator = ValueAnimator.ofInt(p.height, 0).apply {
            duration = 180
            interpolator = DecelerateInterpolator()
            addUpdateListener { p.layoutParams.height = it.animatedValue as Int; p.requestLayout() }
            addListener(object : android.animation.AnimatorListenerAdapter() {
                override fun onAnimationEnd(animation: android.animation.Animator) { if (!isOpen) p.visibility = View.GONE }
            })
            start()
        }
    }

    /** Tipke dok je ploča otvorena idu u pretragu. Vraća true ako je tipka obrađena. */
    @JvmStatic
    fun handleCode(code: Int): Boolean {
        if (!isOpen) return false
        when {
            code == KeyCode.DELETE -> { if (query.isNotEmpty()) query.setLength(query.length - Character.charCount(query.codePointBefore(query.length))); changed() }
            code == Constants.CODE_ENTER -> search()
            code > 0 -> { query.appendCodePoint(code); changed() }
            else -> return false // shift, simboli i sl. rade normalno
        }
        return true
    }

    @JvmStatic
    fun handleText(text: String?): Boolean {
        if (!isOpen || text == null) return false
        query.append(text); changed()
        return true
    }

    private fun changed() {
        updateSearchText()
        main.removeCallbacks(searchRunnable)
        main.postDelayed(searchRunnable, 450)
    }

    private val searchRunnable = Runnable { search() }

    private fun search() {
        val ime = ime ?: return
        val seq = ++searchSeq
        val q = query.toString()
        status?.visibility = View.GONE
        progress?.visibility = View.VISIBLE
        io.execute {
            val res = try { Result.success(WboardGif.search(ime.prefs(), q)) } catch (e: Exception) { Result.failure(e) }
            main.post {
                if (seq != searchSeq || !isOpen) return@post
                progress?.visibility = View.GONE
                val list = res.getOrNull()
                if (list == null || list.isEmpty()) {
                    results?.removeAllViews()
                    status?.text = if (list == null) "Ne mogu dohvatiti GIF-ove: ${res.exceptionOrNull()?.message ?: "nema veze"}" else "Nema rezultata"
                    status?.visibility = View.VISIBLE
                } else showResults(ime, list)
            }
        }
    }

    private fun showResults(ctx: Context, list: List<WboardGif.Gif>) {
        val row = results ?: return
        row.removeAllViews()
        val h = dp(ctx, 140f)
        val keyColor = WboardLook.keyboardTheme(ctx.prefs()).key
        for (g in list) {
            val w = (h.toFloat() * g.width / g.height).toInt().coerceIn(dp(ctx, 80f), dp(ctx, 280f))
            val iv = ImageView(ctx).apply {
                scaleType = ImageView.ScaleType.CENTER_CROP
                setBackgroundColor(keyColor)
                clipToOutline = true
                outlineProvider = object : ViewOutlineProvider() {
                    override fun getOutline(view: View, outline: Outline) { outline.setRoundRect(0, 0, view.width, view.height, dp(ctx, 8f).toFloat()) }
                }
                setOnClickListener { pick(g) }
            }
            val lp = LinearLayout.LayoutParams(w, h).apply { marginEnd = dp(ctx, 6f) }
            row.addView(iv, lp)
            loadThumb(g.previewUrl, iv)
        }
        (row.parent as? HorizontalScrollView)?.scrollTo(0, 0)
    }

    private fun loadThumb(url: String, iv: ImageView) {
        thumbs.get(url)?.let { setDrawable(iv, it); return }
        iv.tag = url
        io.execute {
            val d: Drawable? = try {
                val bytes = WboardGif.download(url)
                if (Build.VERSION.SDK_INT >= 28) ImageDecoder.decodeDrawable(ImageDecoder.createSource(ByteBuffer.wrap(bytes)))
                else BitmapDrawable(iv.resources, android.graphics.BitmapFactory.decodeByteArray(bytes, 0, bytes.size))
            } catch (e: Exception) { null }
            if (d != null) main.post {
                thumbs.put(url, d)
                if (iv.tag == url) setDrawable(iv, d)
            }
        }
    }

    private fun setDrawable(iv: ImageView, d: Drawable) {
        iv.setImageDrawable(d)
        if (Build.VERSION.SDK_INT >= 28 && d is AnimatedImageDrawable) d.start()
    }

    private fun pick(g: WboardGif.Gif) {
        val ime = ime ?: return
        if (busy) return
        busy = true
        progress?.visibility = View.VISIBLE
        io.execute {
            val f = try { WboardGif.prepare(ime, g) } catch (e: Exception) { null }
            main.post {
                busy = false
                progress?.visibility = View.GONE
                if (f == null) { Toast.makeText(ime, "Preuzimanje GIF-a nije uspjelo", Toast.LENGTH_SHORT).show(); return@post }
                WboardGif.consumePending()
                WboardGif.insertNow(ime, f, g.fullUrl)
                close(true)
            }
        }
    }

    private fun updateSearchText() {
        val tv = searchView ?: return
        val ctx = tv.context
        val t = WboardLook.keyboardTheme(ctx.prefs())
        val sb = SpannableStringBuilder()
        if (query.isEmpty()) {
            sb.append("Traži GIF-ove…")
            sb.setSpan(ForegroundColorSpan(ColorUtils.setAlphaComponent(t.text, 140)), 0, sb.length, Spanned.SPAN_EXCLUSIVE_EXCLUSIVE)
        } else sb.append(query)
        val s = sb.length
        sb.append("│")
        sb.setSpan(ForegroundColorSpan(WboardLook.accent(ctx.prefs())), s, s + 1, Spanned.SPAN_EXCLUSIVE_EXCLUSIVE)
        tv.text = sb
    }

    private fun ensurePanel(ctx: Context, frame: LinearLayout): LinearLayout {
        panel?.let { if (it.parent === frame) { applyColors(ctx); return it } else (it.parent as? ViewGroup)?.removeView(it) }
        val t = WboardLook.keyboardTheme(ctx.prefs())
        val p = LinearLayout(ctx).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(dp(ctx, 6f), dp(ctx, 4f), dp(ctx, 6f), dp(ctx, 6f))
            visibility = View.GONE
            isClickable = true
        }
        // zaglavlje
        val header = LinearLayout(ctx).apply { orientation = LinearLayout.HORIZONTAL; gravity = Gravity.CENTER_VERTICAL }
        val closeBtn = ImageView(ctx).apply {
            setImageResource(R.drawable.ic_arrow_back)
            rotation = -90f
            setColorFilter(t.text)
            contentDescription = "Zatvori"
            val pad = dp(ctx, 8f); setPadding(pad, pad, pad, pad)
            setOnClickListener { close(true) }
        }
        header.addView(closeBtn, LinearLayout.LayoutParams(dp(ctx, 40f), dp(ctx, 40f)))
        header.addView(TextView(ctx).apply { text = "GIF"; setTextColor(t.text); setTextSize(TypedValue.COMPLEX_UNIT_SP, 16f); setTypeface(typeface, Typeface.BOLD) },
            LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f))
        header.addView(TextView(ctx).apply { text = "Powered by KLIPY"; setTextColor(ColorUtils.setAlphaComponent(t.text, 150)); setTextSize(TypedValue.COMPLEX_UNIT_SP, 11f) },
            LinearLayout.LayoutParams(ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT).apply { marginEnd = dp(ctx, 8f) })
        p.addView(header, LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, dp(ctx, 40f)))
        // rezultati
        val box = FrameLayout(ctx)
        val scroll = HorizontalScrollView(ctx).apply { isHorizontalScrollBarEnabled = false }
        val row = LinearLayout(ctx).apply { orientation = LinearLayout.HORIZONTAL }
        scroll.addView(row, ViewGroup.LayoutParams(ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.MATCH_PARENT))
        box.addView(scroll, FrameLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT))
        val st = TextView(ctx).apply { setTextColor(t.text); gravity = Gravity.CENTER; visibility = View.GONE }
        box.addView(st, FrameLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT))
        val pb = ProgressBar(ctx).apply { isIndeterminate = true; visibility = View.GONE }
        box.addView(pb, FrameLayout.LayoutParams(dp(ctx, 36f), dp(ctx, 36f), Gravity.CENTER))
        p.addView(box, LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, dp(ctx, 140f)))
        // polje za pretragu (tipkovnica ispod upisuje u njega)
        val sv = TextView(ctx).apply {
            setTextSize(TypedValue.COMPLEX_UNIT_SP, 15f)
            setTextColor(t.text)
            gravity = Gravity.CENTER_VERTICAL
            maxLines = 1
            setPadding(dp(ctx, 16f), 0, dp(ctx, 16f), 0)
        }
        p.addView(sv, LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, dp(ctx, 40f)).apply { topMargin = dp(ctx, 6f) })
        frame.addView(p, 0, LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, 0))
        panel = p; results = row; status = st; progress = pb; searchView = sv
        applyColors(ctx)
        return p
    }

    private fun applyColors(ctx: Context) {
        val t = WboardLook.keyboardTheme(ctx.prefs())
        panel?.setBackgroundColor(t.bg)
        searchView?.background = GradientDrawable().apply { cornerRadius = dp(ctx, 20f).toFloat(); setColor(t.key) }
        searchView?.setTextColor(t.text)
        status?.setTextColor(t.text)
    }
}
