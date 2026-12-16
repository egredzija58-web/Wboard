// SPDX-License-Identifier: GPL-3.0-only
// Wboard: usluga pristupačnosti koja samo očita boju zaslona iznad tipkovnice,
// da pozadina tipkovnice prati boju aplikacije. Ne čita tekst ni sadržaj prozora.
package helium314.keyboard.latin

import android.accessibilityservice.AccessibilityService
import android.graphics.Bitmap
import android.graphics.Color
import android.os.Build
import android.os.Handler
import android.os.Looper
import android.view.Display
import android.view.accessibility.AccessibilityEvent
import androidx.core.graphics.ColorUtils
import helium314.keyboard.keyboard.KeyboardSwitcher
import helium314.keyboard.latin.utils.prefs

class WboardColorService : AccessibilityService() {
    override fun onServiceConnected() { instance = this }
    override fun onAccessibilityEvent(event: AccessibilityEvent?) {}
    override fun onInterrupt() {}
    override fun onDestroy() { if (instance === this) instance = null; super.onDestroy() }

    companion object {
        @Volatile var instance: WboardColorService? = null
        const val PREF_FOLLOW = "wb_follow_app"
        private val handler = Handler(Looper.getMainLooper())
        private var lastPackage: String? = null

        fun isRunning() = instance != null
        fun supported() = Build.VERSION.SDK_INT >= 30

        /** Poziva LatinIME kad tipkovnica krene u novom polju. */
        @JvmStatic
        fun onStartInput(ime: LatinIME, packageName: String?) {
            val follow = ime.prefs().getBoolean(PREF_FOLLOW, false)
            if (!follow || !supported()) {
                if (WboardLook.dynamicBg != null) { WboardLook.dynamicBg = null; ime.wbReloadTheme() }
                return
            }
            if (packageName == null || packageName == ime.packageName) return
            val svc = instance ?: return
            lastPackage = packageName
            handler.removeCallbacksAndMessages(null)
            handler.postDelayed({ sample(svc, ime, packageName) }, 350)
        }

        private fun sample(svc: WboardColorService, ime: LatinIME, pkg: String) {
            if (Build.VERSION.SDK_INT < 30 || pkg != lastPackage) return
            val res = ime.resources
            val d = res.displayMetrics.density
            val loc = IntArray(2)
            val wrapper = KeyboardSwitcher.getInstance().wrapperView
            wrapper?.getLocationOnScreen(loc)
            val strip = (44 * d).toInt()
            try {
                svc.takeScreenshot(Display.DEFAULT_DISPLAY, svc.mainExecutor, object : TakeScreenshotCallback {
                    override fun onSuccess(result: ScreenshotResult) {
                        val hw = result.hardwareBuffer
                        val bmp = Bitmap.wrapHardwareBuffer(hw, result.colorSpace)?.copy(Bitmap.Config.ARGB_8888, false)
                        hw.close()
                        if (bmp == null) return
                        val top = if (loc[1] > 0) loc[1] - strip else (bmp.height * 0.55f).toInt()
                        val y1 = (top - (10 * d).toInt()).coerceIn(0, bmp.height - 1)
                        val y2 = (top - (24 * d).toInt()).coerceIn(0, bmp.height - 1)
                        val counts = HashMap<Int, Int>()
                        for (y in intArrayOf(y1, y2)) for (i in 1..9) {
                            val c = bmp.getPixel((bmp.width * i / 10).coerceIn(0, bmp.width - 1), y)
                            val q = Color.rgb(Color.red(c) and 0xF8, Color.green(c) and 0xF8, Color.blue(c) and 0xF8)
                            counts[q] = (counts[q] ?: 0) + 1
                        }
                        bmp.recycle()
                        val best = counts.maxByOrNull { it.value }?.key ?: return
                        val old = WboardLook.dynamicBg
                        if (old != null && colorDistance(old, best) < 12) return
                        WboardLook.dynamicBg = best
                        ime.wbReloadTheme()
                    }
                    override fun onFailure(errorCode: Int) {}
                })
            } catch (e: Throwable) { }
        }

        private fun colorDistance(a: Int, b: Int) =
            Math.abs(Color.red(a) - Color.red(b)) + Math.abs(Color.green(a) - Color.green(b)) + Math.abs(Color.blue(a) - Color.blue(b))

        /** Boje tipkovnice izvedene iz boje aplikacije. */
        fun themeFor(bg: Int): WboardLook.Theme {
            val dark = ColorUtils.calculateLuminance(bg) < 0.5
            return if (dark) WboardLook.Theme("app", "Aplikacija", bg, ColorUtils.blendARGB(bg, Color.WHITE, 0.14f),
                ColorUtils.blendARGB(bg, Color.WHITE, 0.07f), 0xFFF1F1F1.toInt())
            else WboardLook.Theme("app", "Aplikacija", bg, ColorUtils.blendARGB(bg, Color.WHITE, 0.7f),
                ColorUtils.blendARGB(bg, Color.BLACK, 0.12f), 0xFF1F1F1F.toInt())
        }
    }
}
