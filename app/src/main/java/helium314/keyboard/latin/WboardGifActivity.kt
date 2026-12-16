// SPDX-License-Identifier: GPL-3.0-only
// Wboard: prozor za pretragu GIF-ova. Tipkovnica tipka u polje za pretragu,
// a odabrani GIF umeće se u aplikaciju kad se ovaj prozor zatvori.
package helium314.keyboard.latin

import android.graphics.ImageDecoder
import android.graphics.drawable.AnimatedImageDrawable
import android.graphics.drawable.BitmapDrawable
import android.graphics.drawable.Drawable
import android.os.Build
import android.os.Bundle
import android.widget.ImageView
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.viewinterop.AndroidView
import helium314.keyboard.latin.utils.prefs
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.nio.ByteBuffer

class WboardGifActivity : ComponentActivity() {

    /** Zatvori prozor uz klizanje prema dolje. */
    fun close() {
        finish()
        @Suppress("DEPRECATION") overridePendingTransition(0, helium314.keyboard.latin.R.anim.wb_slide_down)
    }

    override fun onDestroy() {
        if (current === this) current = null
        super.onDestroy()
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        current = this
        enableEdgeToEdge()
        val prefs = prefs()
        val theme = WboardLook.currentTheme(prefs)
        val bg = Color(theme.bg)
        val keyC = Color(theme.key)
        val textC = Color(theme.text)
        val acc = Color(WboardLook.accent(prefs))
        setContent {
            var query by remember { mutableStateOf(lastQuery) }
            var results by remember { mutableStateOf<List<WboardGif.Gif>>(emptyList()) }
            var status by remember { mutableStateOf<String?>("Učitavam…") }
            var busy by remember { mutableStateOf(false) }
            val scope = rememberCoroutineScope()
            LaunchedEffect(query) {
                delay(if (query.isEmpty()) 0 else 450)
                status = "Učitavam…"
                try {
                    val r = withContext(Dispatchers.IO) { WboardGif.search(prefs, query) }
                    results = r
                    status = if (r.isEmpty()) "Nema rezultata" else null
                } catch (e: Exception) {
                    results = emptyList()
                    status = "Ne mogu dohvatiti GIF-ove: ${e.message ?: "nema veze"}"
                }
            }
            Box(Modifier.fillMaxSize().background(Color(0x80000000)).clickable { close() }) {
                Column(
                    Modifier.align(Alignment.BottomCenter).fillMaxWidth()
                        .windowInsetsPadding(WindowInsets.safeDrawing)
                        .background(bg).clickable(enabled = false) {}.padding(bottom = 6.dp)
                ) {
                    Row(Modifier.fillMaxWidth().height(40.dp).padding(horizontal = 12.dp), verticalAlignment = Alignment.CenterVertically) {
                        Box(Modifier.size(40.dp).clip(RoundedCornerShape(20.dp)).clickable { close() }, contentAlignment = Alignment.Center) {
                            androidx.compose.material3.Icon(androidx.compose.ui.res.painterResource(helium314.keyboard.latin.R.drawable.ic_arrow_back),
                                contentDescription = "Zatvori", tint = textC, modifier = Modifier.size(24.dp).rotate(-90f))
                        }
                        Spacer(Modifier.width(6.dp))
                        Text("GIF", color = textC, fontSize = 17.sp, fontWeight = FontWeight.Bold)
                        Spacer(Modifier.weight(1f))
                        Text("Powered by KLIPY", color = textC.copy(alpha = 0.6f), fontSize = 11.sp)
                    }
                    Box(Modifier.fillMaxWidth().height(150.dp), contentAlignment = Alignment.Center) {
                        if (status != null || busy) {
                            if (busy || status == "Učitavam…") CircularProgressIndicator(color = acc)
                            else Text(status ?: "", color = textC, fontSize = 14.sp, modifier = Modifier.padding(16.dp))
                        }
                        if (!busy && results.isNotEmpty()) {
                            LazyRow(Modifier.fillMaxSize(), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                items(results, key = { it.id }) { g ->
                                    val w = (150f * g.width / g.height).coerceIn(80f, 280f)
                                    GifThumb(g, Modifier.width(w.dp).fillMaxHeight().clip(RoundedCornerShape(8.dp)).background(keyC)
                                        .clickable {
                                            busy = true
                                            scope.launch {
                                                try {
                                                    withContext(Dispatchers.IO) { WboardGif.prepare(this@WboardGifActivity, g) }
                                                    lastQuery = query
                                                    close()
                                                } catch (e: Exception) {
                                                    busy = false
                                                    status = "Preuzimanje nije uspjelo: ${e.message ?: ""}"
                                                }
                                            }
                                        })
                                }
                            }
                        }
                    }
                    val focus = remember { FocusRequester() }
                    Box(Modifier.fillMaxWidth().padding(horizontal = 10.dp, vertical = 6.dp).clip(RoundedCornerShape(20.dp)).background(keyC)
                        .padding(horizontal = 16.dp, vertical = 10.dp)) {
                        if (query.isEmpty()) Text("Traži GIF-ove…", color = textC.copy(alpha = 0.55f), fontSize = 16.sp)
                        BasicTextField(
                            value = query, onValueChange = { query = it }, singleLine = true,
                            textStyle = TextStyle(color = textC, fontSize = 16.sp), cursorBrush = SolidColor(acc),
                            keyboardOptions = KeyboardOptions(imeAction = ImeAction.Search),
                            keyboardActions = KeyboardActions(onSearch = { }),
                            modifier = Modifier.fillMaxWidth().focusRequester(focus)
                        )
                    }
                    LaunchedEffect(Unit) { focus.requestFocus() }
                }
            }
        }
    }

    companion object {
        private var lastQuery = ""
        @Volatile var current: WboardGifActivity? = null
    }
}

@Composable
private fun GifThumb(g: WboardGif.Gif, modifier: Modifier) {
    var drawable by remember(g.previewUrl) { mutableStateOf(thumbCache[g.previewUrl]) }
    LaunchedEffect(g.previewUrl) {
        if (drawable == null) {
            drawable = withContext(Dispatchers.IO) {
                try {
                    val bytes = WboardGif.download(g.previewUrl)
                    if (Build.VERSION.SDK_INT >= 28) ImageDecoder.decodeDrawable(ImageDecoder.createSource(ByteBuffer.wrap(bytes)))
                    else BitmapDrawable(null, android.graphics.BitmapFactory.decodeByteArray(bytes, 0, bytes.size))
                } catch (e: Exception) { null }
            }?.also { thumbCache[g.previewUrl] = it }
        }
    }
    Box(modifier) {
        val d = drawable
        if (d != null) AndroidView(
            factory = { ImageView(it).apply { scaleType = ImageView.ScaleType.CENTER_CROP } },
            update = { iv ->
                iv.setImageDrawable(d)
                if (Build.VERSION.SDK_INT >= 28 && d is AnimatedImageDrawable) d.start()
            },
            modifier = Modifier.fillMaxSize()
        )
    }
}

private val thumbCache = object : LinkedHashMap<String, Drawable>(64, 0.75f, true) {
    override fun removeEldestEntry(eldest: MutableMap.MutableEntry<String, Drawable>?) = size > 60
}
