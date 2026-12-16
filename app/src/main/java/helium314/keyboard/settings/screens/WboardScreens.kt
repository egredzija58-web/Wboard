// SPDX-License-Identifier: GPL-3.0-only
// Wboard: jednostavne postavke – pregled tipkovnice gore, postavke dolje.
package helium314.keyboard.settings.screens

import android.content.Intent
import android.content.SharedPreferences
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.requiredWidth
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.content.edit
import androidx.core.net.toUri
import kotlin.math.roundToInt
import helium314.keyboard.keyboard.KeyboardSwitcher
import helium314.keyboard.latin.BuildConfig
import helium314.keyboard.latin.R
import helium314.keyboard.latin.WboardLook
import helium314.keyboard.latin.WboardPersonal
import helium314.keyboard.latin.settings.Defaults
import helium314.keyboard.latin.settings.Settings
import helium314.keyboard.latin.utils.prefs
import helium314.keyboard.latin.utils.locale
import helium314.keyboard.settings.dialogs.ColorPickerDialog
import helium314.keyboard.settings.dialogs.ConfirmationDialog
import helium314.keyboard.settings.WboardUpdater
import helium314.keyboard.settings.SettingsWithoutKey
import kotlinx.coroutines.launch

private val WB_BG = Color(0xFF17181B)
private val WB_PANEL = Color(0xFF232428)
private val WB_PANEL2 = Color(0xFF2A2B2F)
private val WB_TEXT = Color(0xFFEDEDED)
private val WB_MUTED = Color(0xFFA9AAAF)
private val WB_LINE = Color(0xFF2C2D31)
private val WB_ACC: Color get() = Color(helium314.keyboard.latin.WbAccentState.value)
private val WB_PREVIEW_BG = Color(0xFF0E0F11)

object WbRoutes {
    const val Home = "wb_home"
    const val Look = "wb_look"
    const val Combos = "wb_combos"
    const val Lang = "wb_lang"
    const val Correct = "wb_correct"
    const val Touch = "wb_touch"
    const val Other = "wb_other"
    const val MyDict = "my_dictionary"
}

const val WB_UPDATE_URL = "https://github.com/egredzija58-web/Wboard/releases/latest/download/Wboard.apk"

// ---------- stanje postavki ----------

private class WbPrefs(val prefs: SharedPreferences, val tick: Int)

@Composable
private fun rememberWbPrefs(): WbPrefs {
    val ctx = LocalContext.current
    val prefs = remember { ctx.prefs() }
    var tick by remember { mutableIntStateOf(0) }
    DisposableEffect(prefs) {
        val l = SharedPreferences.OnSharedPreferenceChangeListener { _, _ -> tick++ }
        prefs.registerOnSharedPreferenceChangeListener(l)
        onDispose { prefs.unregisterOnSharedPreferenceChangeListener(l) }
    }
    return WbPrefs(prefs, tick)
}

private fun SharedPreferences.wb(block: SharedPreferences.Editor.() -> Unit) {
    edit { block() }
    try { KeyboardSwitcher.getInstance().setThemeNeedsReload() } catch (e: Throwable) { }
}

// ---------- okvir ekrana ----------

@Composable
private fun WbFrame(
    title: String?,
    onBack: (() -> Unit)?,
    sel: String = "",
    words: List<String> = listOf("Bok", "Kako si", "Hvala"),
    field: String = "Pregled: ovako izgleda tvoja tipkovnica",
    content: @Composable ColumnScope.() -> Unit,
) {
    val p = rememberWbPrefs()
    Column(Modifier.fillMaxSize().background(WB_BG).windowInsetsPadding(WindowInsets.safeDrawing)) {
        Row(Modifier.fillMaxWidth().height(56.dp).padding(horizontal = 8.dp), verticalAlignment = Alignment.CenterVertically) {
            if (onBack != null) {
                IconButton(onClick = onBack) {
                    Icon(painterResource(R.drawable.ic_arrow_back), contentDescription = "Natrag", tint = WB_TEXT)
                }
                Text(title ?: "", color = WB_TEXT, fontSize = 18.sp, fontWeight = FontWeight.SemiBold)
            } else {
                Spacer(Modifier.width(12.dp))
                Box(Modifier.size(28.dp).clip(RoundedCornerShape(7.dp)).background(Color(0xFF2E2F33)), contentAlignment = Alignment.Center) {
                    Box(Modifier.size(18.dp, 12.dp).border(2.dp, WB_ACC, RoundedCornerShape(3.dp)))
                }
                Spacer(Modifier.width(10.dp))
                Text("Wboard", color = WB_TEXT, fontSize = 19.sp, fontWeight = FontWeight.Bold)
                Spacer(Modifier.weight(1f))
                Text("Postavke", color = WB_MUTED, fontSize = 14.sp)
                Spacer(Modifier.width(12.dp))
            }
        }
        WbKeyboardPreview(p, sel, words, field)
        Column(
            Modifier.weight(1f).fillMaxWidth().verticalScroll(rememberScrollState()).padding(horizontal = 20.dp, vertical = 8.dp),
            content = content
        )
    }
}

// ---------- pregled tipkovnice ----------

@Composable
private fun WbKeyboardPreview(p: WbPrefs, sel: String, words: List<String>, field: String) {
    @Suppress("UNUSED_VARIABLE") val t0 = p.tick
    val prefs = p.prefs
    val theme = WboardLook.currentTheme(prefs)
    val shapeId = WboardLook.shapeId(prefs)
    val bare = shapeId == "samo"
    // iste mjere kao prava tipkovnica (visina, razmaci, rubovi, donji red, font)
    val hScale = try { Settings.readHeightScale(prefs, false, false) } catch (e: Throwable) { WboardLook.heightFactor(prefs) }
    val gapScale = try { Settings.readKeyGapScale(prefs, false, false) } catch (e: Throwable) { 1f }
    val bottomRowScale = try { Settings.readBottomRowScale(prefs, false, false) } catch (e: Throwable) { 1f }
    val sidePad = try { Settings.readSidePaddingScale(prefs, false, false, false) } catch (e: Throwable) { 0f }
    val bottomPad = try { Settings.readBottomPaddingScale(prefs, false, false) } catch (e: Throwable) { 1f }
    val fontScale = prefs.getFloat(Settings.PREF_FONT_SCALE, Defaults.PREF_FONT_SCALE)
    val hintScale = prefs.getFloat(Settings.PREF_HINT_FONT_SCALE, Defaults.PREF_HINT_FONT_SCALE)
    val keyH: Dp = (33f * hScale).dp
    val gapH: Dp = (4f * gapScale).dp
    val gapV: Dp = (5f * gapScale).dp
    val radius: Dp = when (shapeId) { "ravne" -> 1.5.dp; "okrugle" -> 30.dp; else -> 5.dp }
    val combos = WboardLook.combos(prefs).toMap()
    val showHints = prefs.getBoolean(Settings.PREF_SHOW_HINTS, Defaults.PREF_SHOW_HINTS)
    val showDots = prefs.getBoolean(Settings.PREF_SHOW_POPUP_HINTS, Defaults.PREF_SHOW_POPUP_HINTS)
    val numberRow = prefs.getBoolean(Settings.PREF_SHOW_NUMBER_ROW, Defaults.PREF_SHOW_NUMBER_ROW)
    val emojiKey = prefs.getBoolean(Settings.PREF_SHOW_EMOJI_KEY, Defaults.PREF_SHOW_EMOJI_KEY)
    val langKey = prefs.getBoolean(Settings.PREF_SHOW_LANGUAGE_SWITCH_KEY, Defaults.PREF_SHOW_LANGUAGE_SWITCH_KEY)
    val accentShift = prefs.getBoolean(Settings.PREF_ACCENT_SHIFTED_ICON, Defaults.PREF_ACCENT_SHIFTED_ICON)
    val toolbar = prefs.getString(Settings.PREF_TOOLBAR_MODE, Defaults.PREF_TOOLBAR_MODE) ?: Defaults.PREF_TOOLBAR_MODE
    val follow = prefs.getBoolean(helium314.keyboard.latin.WboardColorService.PREF_FOLLOW, false)
    val spaceLabel = (prefs.getString(Settings.PREF_SPACE_BAR_TEXT, "") ?: "").ifBlank { wbSpaceLanguage(prefs) }
    val hintMap = mapOf("q" to "%", "w" to "\\", "e" to "|", "r" to "=", "t" to "[", "z" to "]", "u" to "<", "i" to ">", "o" to "{", "p" to "}",
        "a" to "@", "s" to "#", "d" to "$", "f" to "_", "g" to "&", "h" to "-", "j" to "+", "k" to "(", "l" to ")",
        "x" to "*", "c" to "\"", "v" to "'", "b" to ":", "n" to ";", "m" to "!")
    val bg = Color(theme.bg)
    val keyC = Color(theme.key)
    val specC = Color(theme.spec)
    val textC = Color(theme.text)
    val acc = Color(WboardLook.accent(prefs))
    val enterC = Color(WboardLook.enterColor(prefs))
    val enterText = if (androidx.core.graphics.ColorUtils.calculateLuminance(WboardLook.enterColor(prefs)) > 0.5) Color(0xFF17181B) else Color.White
    val fs = (14f * fontScale * minOf(1.15f, maxOf(0.9f, hScale))).sp
    val hintFs = (7f * hintScale).sp

    @Composable
    fun RowScope.K(label: String, w: Float = 1f, spec: Boolean = false, enter: Boolean = false, space: Boolean = false,
                   small: Boolean = false, id: String = label, h: Dp = keyH, color: Color? = null) {
        val shape: Shape = if (enter && bare) CircleShape else RoundedCornerShape(radius)
        val fill = when {
            enter -> enterC
            bare && space -> keyC
            bare -> Color.Transparent
            spec -> specC
            else -> keyC
        }
        val col = color ?: if (enter) enterText else textC
        val hold = combos[id] ?: if (showHints) hintMap[id] else null
        var m = Modifier.weight(w).height(h)
        m = if (enter && bare) m.padding(horizontal = 4.dp) else m
        m = m.clip(shape).background(fill)
        if (sel.isNotEmpty() && sel == id) m = m.border(2.dp, acc, shape)
        Box(m, contentAlignment = Alignment.Center) {
            Text(label, color = col, fontSize = if (small) (10f * fontScale).sp else fs, maxLines = 1, overflow = TextOverflow.Clip)
            if (hold != null) {
                Text(if (hold == "emoji") "☺" else hold.split(' ').first(), color = col.copy(alpha = 0.7f), fontSize = hintFs,
                    modifier = Modifier.align(Alignment.TopEnd).padding(top = 1.dp, end = 3.dp))
            } else if (showDots && (id == "." || id == ",")) {
                Text("…", color = col.copy(alpha = 0.6f), fontSize = 8.sp, modifier = Modifier.align(Alignment.BottomEnd).padding(end = 3.dp))
            }
        }
    }

    Column(Modifier.fillMaxWidth().background(WB_PREVIEW_BG).padding(top = 10.dp, bottom = 12.dp), horizontalAlignment = Alignment.CenterHorizontally) {
        Box(
            Modifier.fillMaxWidth(0.75f).height(30.dp).clip(RoundedCornerShape(15.dp)).background(Color(0xFF26272B)).padding(horizontal = 12.dp),
            contentAlignment = Alignment.CenterStart
        ) { Text(if (follow) "U aplikacijama boja prati aplikaciju" else field, color = WB_MUTED, fontSize = 12.sp, maxLines = 1, overflow = TextOverflow.Ellipsis) }
        Spacer(Modifier.height(8.dp))
        Column(
            Modifier.fillMaxWidth(0.75f).clip(RoundedCornerShape(12.dp)).background(bg)
                .padding(start = (3f + 6f * sidePad).dp, end = (3f + 6f * sidePad).dp, bottom = (7f * bottomPad).dp),
            verticalArrangement = Arrangement.spacedBy(gapV)
        ) {
            if (toolbar != "HIDDEN") {
                Row(Modifier.fillMaxWidth().height(26.dp), verticalAlignment = Alignment.CenterVertically) {
                    if (toolbar == "EXPANDABLE")
                        Text("›", color = textC, fontSize = 16.sp, modifier = Modifier.padding(start = 6.dp, end = 4.dp))
                    if (toolbar == "TOOLBAR_KEYS") {
                        listOf("⚙", "🎤", "📋", "↶", "↷", "⧉", "GIF").forEach {
                            Box(Modifier.weight(1f), contentAlignment = Alignment.Center) { Text(it, color = textC, fontSize = 12.sp) }
                        }
                    } else words.forEachIndexed { i, w ->
                        val mid = i == words.size / 2
                        Box(Modifier.weight(1f), contentAlignment = Alignment.Center) {
                            if (mid && words.size == 3 && w.startsWith("["))
                                Text(w, color = enterText, fontSize = 11.sp, fontWeight = FontWeight.SemiBold, maxLines = 1,
                                    modifier = Modifier.clip(RoundedCornerShape(10.dp)).background(acc).padding(horizontal = 8.dp, vertical = 2.dp))
                            else
                                Text(w, color = textC, fontSize = 12.sp, fontWeight = if (mid) FontWeight.SemiBold else FontWeight.Normal, maxLines = 1)
                        }
                    }
                }
            } else Spacer(Modifier.height(2.dp))
            if (numberRow)
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(gapH)) { "1234567890".forEach { K(it.toString(), h = keyH * 0.85f) } }
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(gapH)) { "qwertzuiop".forEach { K(it.toString()) } }
            Row(Modifier.fillMaxWidth().padding(horizontal = 13.dp), horizontalArrangement = Arrangement.spacedBy(gapH)) { "asdfghjkl".forEach { K(it.toString()) } }
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(gapH)) {
                K("⇧", 1.5f, spec = true, color = if (accentShift) acc else null); "yxcvbnm".forEach { K(it.toString()) }; K("⌫", 1.5f, spec = true)
            }
            val bh = keyH * bottomRowScale
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(gapH)) {
                K("?123", 1.5f, spec = true, small = true, h = bh); K(",", h = bh)
                if (langKey) K("🌐", spec = true, small = true, h = bh, id = "lang")
                if (emojiKey) K("☺", spec = true, h = bh, id = "emojikey")
                K(spaceLabel, 5f - (if (langKey) 1f else 0f) - (if (emojiKey) 1f else 0f), space = true, small = true, id = " ", h = bh)
                K(".", h = bh); K("↵", 1.5f, enter = true, h = bh)
            }
        }
    }
}

private fun wbSpaceLanguage(prefs: SharedPreferences): String = try {
    val loc = helium314.keyboard.latin.utils.SubtypeSettings.getSelectedSubtype(prefs).locale()
    loc.getDisplayLanguage(loc).replaceFirstChar { it.uppercase() }
} catch (e: Throwable) { "Hrvatski" }

// ---------- gradivni elementi ----------

@Composable
private fun WbHead(text: String) {
    Text(text, color = WB_ACC, fontSize = 13.sp, fontWeight = FontWeight.SemiBold, modifier = Modifier.padding(top = 18.dp, bottom = 6.dp))
}

@Composable
private fun WbNote(text: String) {
    Text(text, color = WB_MUTED, fontSize = 13.sp, lineHeight = 19.sp, modifier = Modifier.padding(vertical = 8.dp))
}

@Composable
private fun WbToggle(p: WbPrefs, key: String, default: Boolean, label: String, sub: String? = null) {
    @Suppress("UNUSED_VARIABLE") val t0 = p.tick
    val on = p.prefs.getBoolean(key, default)
    Row(
        Modifier.fillMaxWidth().heightIn(min = 60.dp).clickable { p.prefs.wb { putBoolean(key, !on) } }.padding(vertical = 6.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Column(Modifier.weight(1f)) {
            Text(label, color = WB_TEXT, fontSize = 15.sp)
            if (sub != null) Text(sub, color = WB_MUTED, fontSize = 12.5.sp, lineHeight = 17.sp)
        }
        Spacer(Modifier.width(12.dp))
        Switch(
            checked = on, onCheckedChange = { p.prefs.wb { putBoolean(key, it) } },
            colors = SwitchDefaults.colors(checkedTrackColor = WB_ACC, checkedThumbColor = Color.White, uncheckedTrackColor = Color(0xFF3A3B40), uncheckedThumbColor = Color(0xFFBDBEC2), uncheckedBorderColor = Color.Transparent)
        )
    }
    Box(Modifier.fillMaxWidth().height(1.dp).background(WB_LINE))
}

@Composable
private fun WbPills(options: List<Pair<String, String>>, selected: String, onPick: (String) -> Unit, icon: (@Composable (String) -> Unit)? = null) {
    if (options.size > 3) {
        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
            options.chunked(2).forEach { WbPills(it, selected, onPick, icon) }
        }
        return
    }
    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        options.forEach { (id, label) ->
            val on = id == selected
            Row(
                Modifier.weight(1f).height(46.dp).clip(RoundedCornerShape(12.dp)).background(if (on) WB_ACC else WB_PANEL).clickable { onPick(id) },
                horizontalArrangement = Arrangement.Center, verticalAlignment = Alignment.CenterVertically
            ) {
                if (icon != null) { icon(id); Spacer(Modifier.width(6.dp)) }
                Text(label, color = if (on) Color(0xFF17181B) else Color(0xFFDDDEE2), fontSize = 13.5.sp, fontWeight = FontWeight.SemiBold, maxLines = 1)
            }
        }
    }
}

@Composable
private fun WbChoice(label: String, sub: String?, options: List<Pair<String, String>>, selected: String, onPick: (String) -> Unit) {
    Column(Modifier.fillMaxWidth().padding(vertical = 10.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Text(label, color = WB_TEXT, fontSize = 15.sp)
        if (sub != null) Text(sub, color = WB_MUTED, fontSize = 12.5.sp)
        WbPills(options, selected, onPick)
    }
    Box(Modifier.fillMaxWidth().height(1.dp).background(WB_LINE))
}

@Composable
private fun WbLink(title: String, sub: String?, iconRes: Int? = null, onClick: () -> Unit) {
    Row(
        Modifier.fillMaxWidth().heightIn(min = 62.dp).clip(RoundedCornerShape(14.dp)).clickable(onClick = onClick).padding(horizontal = 6.dp, vertical = 6.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        if (iconRes != null) {
            Box(Modifier.size(42.dp).clip(RoundedCornerShape(12.dp)).background(WB_PANEL2), contentAlignment = Alignment.Center) {
                Icon(painterResource(iconRes), contentDescription = null, tint = WB_ACC, modifier = Modifier.size(22.dp))
            }
            Spacer(Modifier.width(14.dp))
        }
        Column(Modifier.weight(1f)) {
            Text(title, color = WB_TEXT, fontSize = 15.sp, fontWeight = FontWeight.SemiBold)
            if (sub != null) Text(sub, color = WB_MUTED, fontSize = 12.5.sp)
        }
        Text("›", color = Color(0xFF7D7E84), fontSize = 24.sp)
    }
}

@Composable
private fun WbButton(text: String, modifier: Modifier = Modifier, dashed: Boolean = false, onClick: () -> Unit) {
    val m = modifier.height(50.dp).clip(RoundedCornerShape(14.dp))
    Box(
        (if (dashed) m.border(2.dp, Color(0xFF3A3B40), RoundedCornerShape(14.dp)) else m.background(WB_PANEL2)).clickable(onClick = onClick),
        contentAlignment = Alignment.Center
    ) { Text(text, color = if (dashed) WB_ACC else WB_TEXT, fontSize = 15.sp, fontWeight = FontWeight.SemiBold) }
}

@Composable
private fun wbFieldColors() = OutlinedTextFieldDefaults.colors(
    focusedTextColor = WB_TEXT, unfocusedTextColor = WB_TEXT, focusedBorderColor = WB_ACC, unfocusedBorderColor = Color(0xFF3A3B40),
    focusedLabelColor = WB_ACC, unfocusedLabelColor = WB_MUTED, cursorColor = WB_ACC
)

// ---------- 1. početni ekran ----------

@Composable
fun WboardHomeScreen(onNavigate: (String) -> Unit, onBack: () -> Unit) {
    var showUpdate by remember { mutableStateOf(false) }
    if (showUpdate) WbUpdateDialog { showUpdate = false }
    WbFrame(title = null, onBack = null) {
        WbLink("Izgled", "Boja, veličina i oblik tipki", R.drawable.ic_settings_appearance) { onNavigate(WbRoutes.Look) }
        WbLink("Tipke s dvije funkcije", "Dodir za jedno, zadrži za drugo", R.drawable.ic_settings_layout) { onNavigate(WbRoutes.Combos) }
        WbLink("Jezici i rječnici", "Hrvatski i engleski su ugrađeni", R.drawable.ic_settings_languages) { onNavigate(WbRoutes.Lang) }
        WbLink("Ispravljanje teksta", "Prijedlozi, ispravci, pravopis", R.drawable.ic_settings_correction) { onNavigate(WbRoutes.Correct) }
        WbLink("Moj rječnik", "Moje riječi i podaci, nude se prvi", R.drawable.ic_dictionary) { onNavigate(WbRoutes.MyDict) }
        WbLink("Dodir i zvuk", "Vibracija, zvuk, prikaz slova", R.drawable.ic_settings_preferences) { onNavigate(WbRoutes.Touch) }
        WbLink("Ažuriraj Wboard", "Instalirana verzija ${BuildConfig.VERSION_NAME}. Provjeri i instaliraj novu.", R.drawable.ic_settings_about) {
            showUpdate = true
        }
        WbLink("Ostalo", "Brojevi, međuspremnik, sigurnosna kopija", R.drawable.ic_settings_advanced) { onNavigate(WbRoutes.Other) }
        Spacer(Modifier.height(16.dp))
    }
}

// ---------- 2. izgled ----------

@Composable
fun WboardLookScreen(onBack: () -> Unit) {
    val p = rememberWbPrefs()
    @Suppress("UNUSED_VARIABLE") val t0 = p.tick
    val prefs = p.prefs
    var picking by remember { mutableStateOf<String?>(null) }
    WbFrame("Izgled", onBack) {
        WbHead("Boja")
        val themeId = WboardLook.themeId(prefs)
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            val all: List<Triple<String, String, WboardLook.Theme?>> = WboardLook.THEMES.map { Triple<String, String, WboardLook.Theme?>(it.id, it.name, it) } + Triple<String, String, WboardLook.Theme?>("svoja", "Svoja", null)
            all.forEach { (id, name, th) ->
                Column(Modifier.weight(1f), horizontalAlignment = Alignment.CenterHorizontally) {
                    Box(
                        Modifier.size(48.dp).clip(RoundedCornerShape(14.dp))
                            .background(if (th != null) Color(th.bg) else Color(prefs.getInt(WboardLook.PREF_CUSTOM_BG, WboardLook.DEFAULT_CUSTOM_BG)))
                            .border(2.dp, if (themeId == id) WB_ACC else Color(0xFF3A3B40), RoundedCornerShape(14.dp))
                            .clickable { prefs.wb { putString(WboardLook.PREF_THEME, id) } },
                        contentAlignment = Alignment.Center
                    ) {
                        if (th != null) Box(Modifier.size(24.dp, 20.dp).clip(RoundedCornerShape(5.dp)).background(Color(th.key)))
                        else Box(Modifier.size(24.dp).clip(CircleShape).background(androidx.compose.ui.graphics.Brush.sweepGradient(
                            listOf(Color(0xFFFF4D4D), Color(0xFFFFB84D), Color(0xFFF5F54D), Color(0xFF4DFF88), Color(0xFF4DC3FF), Color(0xFF9A4DFF), Color(0xFFFF4DC3), Color(0xFFFF4D4D)))))
                    }
                    Spacer(Modifier.height(4.dp))
                    Text(name, color = Color(0xFFC9CACE), fontSize = 11.5.sp, maxLines = 1)
                }
            }
        }
        WbFollowApp(p)
        if (themeId == "svoja") {
            Spacer(Modifier.height(12.dp))
            Column(Modifier.fillMaxWidth().clip(RoundedCornerShape(14.dp)).background(Color(0xFF1F2023)).padding(12.dp)) {
                Text("Svoja boja: dodirni boju i odaberi točnu nijansu ili upiši kod", color = WB_MUTED, fontSize = 13.sp)
                Spacer(Modifier.height(10.dp))
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    listOf(
                        Triple(WboardLook.PREF_CUSTOM_BG, "Pozadina", WboardLook.DEFAULT_CUSTOM_BG),
                        Triple(WboardLook.PREF_CUSTOM_KEY, "Tipke", WboardLook.DEFAULT_CUSTOM_KEY),
                        Triple(WboardLook.PREF_CUSTOM_TEXT, "Slova", WboardLook.DEFAULT_CUSTOM_TEXT),
                    ).forEach { (key, label, def) ->
                        val c = prefs.getInt(key, def)
                        Column(Modifier.weight(1f)) {
                            Text(label, color = Color(0xFFC9CACE), fontSize = 12.sp)
                            Spacer(Modifier.height(6.dp))
                            Box(Modifier.fillMaxWidth().height(44.dp).clip(RoundedCornerShape(10.dp)).background(Color(c))
                                .border(2.dp, Color(0xFF3A3B40), RoundedCornerShape(10.dp)).clickable { picking = key })
                            Spacer(Modifier.height(4.dp))
                            Text("#%06X".format(c and 0xFFFFFF), color = WB_TEXT, fontSize = 12.sp, textAlign = TextAlign.Center, modifier = Modifier.fillMaxWidth())
                        }
                    }
                }
            }
        }
        WbHead("Boja naglaska")
        WbNote("Boja tipke Enter, prekidača, oznaka i ostalih istaknutih detalja.")
        run {
            val cur = WboardLook.accent(prefs)
            val presets = WboardLook.ACCENT_PRESETS
            val cells: List<Pair<String, Int?>> = presets.map { it.first to (it.second as Int?) } + ("Svoja" to null)
            cells.chunked(5).forEach { row ->
                Row(Modifier.fillMaxWidth().padding(vertical = 4.dp), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    row.forEach { (name, c) ->
                        val selected = if (c != null) cur == c else presets.none { it.second == cur }
                        Column(Modifier.weight(1f), horizontalAlignment = Alignment.CenterHorizontally) {
                            Box(
                                Modifier.size(42.dp).clip(CircleShape)
                                    .background(if (c != null) Color(c) else Color(cur))
                                    .border(if (selected) 3.dp else 1.dp, if (selected) Color.White else Color(0xFF3A3B40), CircleShape)
                                    .clickable {
                                        if (c != null) {
                                            prefs.wb { putInt(WboardLook.PREF_ACCENT, c) }
                                            helium314.keyboard.latin.WbAccentState.value = c
                                        } else picking = WboardLook.PREF_ACCENT
                                    },
                                contentAlignment = Alignment.Center
                            ) { if (c == null) Text("+", color = Color.White, fontSize = 20.sp, fontWeight = FontWeight.Bold) }
                            Spacer(Modifier.height(3.dp))
                            Text(name, color = Color(0xFFC9CACE), fontSize = 10.5.sp, maxLines = 1)
                        }
                    }
                    repeat(5 - row.size) { Spacer(Modifier.weight(1f)) }
                }
            }
        }
        WbHead("Visina tipkovnice")
        var hp by remember { mutableStateOf(WboardLook.heightPercent(prefs).toFloat()) }
        Row(verticalAlignment = Alignment.CenterVertically) {
            Slider(
                value = hp, onValueChange = { hp = it }, valueRange = 70f..140f, steps = 13,
                onValueChangeFinished = { prefs.wb { putInt(WboardLook.PREF_HEIGHT, hp.roundToInt()) } },
                colors = SliderDefaults.colors(thumbColor = WB_ACC, activeTrackColor = WB_ACC, inactiveTrackColor = Color(0xFF3A3B40)),
                modifier = Modifier.weight(1f)
            )
            Spacer(Modifier.width(12.dp))
            Text("${hp.roundToInt()} %", color = WB_TEXT, fontSize = 15.sp, modifier = Modifier.width(52.dp), textAlign = TextAlign.End)
        }
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
            Text("Niža", color = WB_MUTED, fontSize = 12.sp); Text("Viša", color = WB_MUTED, fontSize = 12.sp)
        }
        WbHead("Oblik tipki")
        val shapes = listOf("zaobljene" to "Zaobljene", "ravne" to "Ravne", "okrugle" to "Okrugle", "samo" to "Samo slova")
        val shapeIcon: @Composable (String) -> Unit = { id ->
            val r = when (id) { "ravne" -> 1.dp; "okrugle" -> 7.dp; else -> 4.dp }
            Box(Modifier.size(18.dp, 14.dp).border(2.dp, if (id == "samo") WB_MUTED else Color(0xFF8C8D92), RoundedCornerShape(r)))
        }
        val cur = WboardLook.shapeId(prefs)
        WbPills(shapes, cur, { id -> prefs.wb { putString(WboardLook.PREF_SHAPE, id) } }, shapeIcon)
        WbNote("„Samo slova” prikazuje znakove bez okvira i pozadine tipki.")
        WbHead("Tipka Enter")
        val ent = WboardLook.enterId(prefs)
        WbPills(listOf("narancasta" to "Naglasak", "tema" to "Prati temu", "svoja" to "Svoja"), ent, { id -> prefs.wb { putString(WboardLook.PREF_ENTER, id) } })
        if (ent == "svoja") {
            Spacer(Modifier.height(8.dp))
            val ec = prefs.getInt(WboardLook.PREF_ENTER_COLOR, WboardLook.accent(prefs))
            Row(
                Modifier.fillMaxWidth().clip(RoundedCornerShape(12.dp)).background(Color(0xFF1F2023)).clickable { picking = WboardLook.PREF_ENTER_COLOR }.padding(10.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Box(Modifier.size(40.dp).clip(CircleShape).background(Color(ec)).border(2.dp, Color(0xFF3A3B40), CircleShape))
                Spacer(Modifier.width(12.dp))
                Text("Boja tipke Enter  #%06X".format(ec and 0xFFFFFF), color = WB_TEXT, fontSize = 14.sp, modifier = Modifier.weight(1f))
                Text("Promijeni", color = WB_ACC, fontSize = 14.sp, fontWeight = FontWeight.SemiBold)
            }
        }
        WbHead("Redovi i tipke")
        WbToggle(p, Settings.PREF_SHOW_NUMBER_ROW, Defaults.PREF_SHOW_NUMBER_ROW, "Red s brojevima", "Brojevi 1–0 stalno iznad slova")
        WbToggle(p, Settings.PREF_SHOW_EMOJI_KEY, Defaults.PREF_SHOW_EMOJI_KEY, "Tipka za emotikone", "Posebna tipka pokraj razmaka")
        WbToggle(p, Settings.PREF_SHOW_LANGUAGE_SWITCH_KEY, Defaults.PREF_SHOW_LANGUAGE_SWITCH_KEY, "Tipka za promjenu jezika")
        WbToggle(p, WboardLook.PREF_URL_KEYS, false, "Kosa crta u adresama, @ u e-mail poljima",
            "Isključeno: tipka pokraj ?123 je uvijek zarez. Uključeno: u web adresi postaje /, a u e-mail polju @")
        val tb = p.prefs.getString(Settings.PREF_TOOLBAR_MODE, Defaults.PREF_TOOLBAR_MODE) ?: Defaults.PREF_TOOLBAR_MODE
        WbChoice("Traka iznad tipkovnice", null,
            listOf("EXPANDABLE" to "Prijedlozi i alati", "SUGGESTION_STRIP" to "Samo prijedlozi", "TOOLBAR_KEYS" to "Samo alati", "HIDDEN" to "Skrivena"), tb
        ) { v -> p.prefs.wb { putString(Settings.PREF_TOOLBAR_MODE, v) } }
        WbHead("Znakovi na tipkama")
        WbToggle(p, Settings.PREF_SHOW_HINTS, Defaults.PREF_SHOW_HINTS, "Sitni znakovi kraj slova", "Mali znakovi (npr. @ # %) koje dobiješ zadržavanjem tipke")
        WbToggle(p, Settings.PREF_SHOW_POPUP_HINTS, Defaults.PREF_SHOW_POPUP_HINTS, "Točkice ispod tipki", "Tri točkice (…) na tipkama koje imaju više dodatnih znakova")
        WbExtraOptions(WbExtra.look)
        Spacer(Modifier.height(16.dp))
    }
    val key = picking
    if (key != null) {
        val def = when (key) { WboardLook.PREF_CUSTOM_BG -> WboardLook.DEFAULT_CUSTOM_BG; WboardLook.PREF_CUSTOM_KEY -> WboardLook.DEFAULT_CUSTOM_KEY; WboardLook.PREF_ENTER_COLOR -> WboardLook.accent(prefs); WboardLook.PREF_ACCENT -> WboardLook.DEFAULT_ACCENT; else -> WboardLook.DEFAULT_CUSTOM_TEXT }
        ColorPickerDialog(
            onDismissRequest = { picking = null },
            initialColor = prefs.getInt(key, def),
            title = when (key) { WboardLook.PREF_CUSTOM_BG -> "Pozadina"; WboardLook.PREF_CUSTOM_KEY -> "Tipke"; WboardLook.PREF_ENTER_COLOR -> "Tipka Enter"; WboardLook.PREF_ACCENT -> "Boja naglaska"; else -> "Slova" },
            showDefault = true,
            onDefault = {
                prefs.wb { remove(key) }
                if (key == WboardLook.PREF_ACCENT) helium314.keyboard.latin.WbAccentState.value = WboardLook.DEFAULT_ACCENT
                picking = null
            },
            onConfirmed = { c ->
                prefs.wb { putInt(key, c or 0xFF000000.toInt()) }
                if (key == WboardLook.PREF_ACCENT) helium314.keyboard.latin.WbAccentState.value = c or 0xFF000000.toInt()
                picking = null
            },
        )
    }
}

// ---------- 3. tipke s dvije funkcije ----------

@Composable
fun WboardCombosScreen(onBack: () -> Unit) {
    val p = rememberWbPrefs()
    @Suppress("UNUSED_VARIABLE") val t0 = p.tick
    val prefs = p.prefs
    val combos = WboardLook.combos(prefs)
    var sel by remember { mutableStateOf(",") }
    var editing by remember { mutableStateOf<Int?>(null) } // -1 = nova
    WbFrame("Tipke s dvije funkcije", onBack, sel = sel, field = "Pregled: zadrži tipku za drugu funkciju") {
        WbNote("Jedan dodir upiše prvi znak, a zadržavanje drugi. Dodirni kombinaciju da je vidiš u pregledu ili promijeniš.")
        combos.forEachIndexed { i, (k, hold) ->
            Row(
                Modifier.fillMaxWidth().padding(top = 10.dp).heightIn(min = 64.dp).clip(RoundedCornerShape(14.dp)).background(WB_PANEL)
                    .border(2.dp, if (sel == k) WB_ACC else Color.Transparent, RoundedCornerShape(14.dp))
                    .clickable { if (sel == k) editing = i else sel = k }.padding(horizontal = 12.dp, vertical = 8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Box(Modifier.size(44.dp).clip(RoundedCornerShape(10.dp)).background(Color(0xFF3C3D41)), contentAlignment = Alignment.Center) {
                    Text(k, color = Color(0xFFF1F1F1), fontSize = 22.sp, fontWeight = FontWeight.SemiBold)
                }
                Spacer(Modifier.width(12.dp))
                Column(Modifier.weight(1f)) {
                    Text("Dodir: ${keyName(k)}", color = WB_TEXT, fontSize = 15.sp)
                    Text("Zadrži: ${WboardLook.holdLabel(hold)}", color = WB_MUTED, fontSize = 13.sp)
                }
                Text(if (sel == k) "Uredi" else "›", color = if (sel == k) WB_ACC else Color(0xFF7D7E84), fontSize = if (sel == k) 14.sp else 24.sp)
            }
        }
        Spacer(Modifier.height(10.dp))
        WbButton("+ Nova kombinacija", Modifier.fillMaxWidth(), dashed = true) { editing = -1 }
        WbHead("Kako radi zadržavanje")
        val lp = prefs.getInt(Settings.PREF_KEY_LONGPRESS_TIMEOUT, Defaults.PREF_KEY_LONGPRESS_TIMEOUT)
        WbChoice("Trajanje zadržavanja", "Koliko dugo držiš tipku da dobiješ drugu funkciju",
            listOf("200" to "Kratko", "300" to "Srednje", "450" to "Dugo"),
            when { lp <= 230 -> "200"; lp >= 400 -> "450"; else -> "300" }) { v -> prefs.wb { putInt(Settings.PREF_KEY_LONGPRESS_TIMEOUT, v.toInt()) } }
        WbNote("Tipka s dvije funkcije uvijek ima mali znak ili ikonu druge funkcije u kutu, pa se vidi da ima dvije funkcije.")
        WbExtraOptions(WbExtra.combos)
        Spacer(Modifier.height(16.dp))
    }
    val idx = editing
    if (idx != null) {
        val orig = if (idx >= 0) combos.getOrNull(idx) else null
        var keyText by remember(idx) { mutableStateOf(orig?.first ?: "") }
        var isEmoji by remember(idx) { mutableStateOf(orig?.second == "emoji") }
        var holdText by remember(idx) { mutableStateOf(if (orig == null || orig.second == "emoji") "" else orig.second) }
        ConfirmationDialog(
            onDismissRequest = { editing = null },
            onConfirmed = {
                val k = keyText.trim().take(1).lowercase()
                val h = if (isEmoji) "emoji" else holdText.trim()
                if (k.isNotEmpty() && h.isNotEmpty()) {
                    val list = combos.toMutableList()
                    if (orig != null) list.removeAt(idx)
                    list.removeAll { it.first == k }
                    list.add(if (orig != null) idx.coerceAtMost(list.size) else list.size, k to h)
                    WboardLook.saveCombos(prefs, list)
                    try { KeyboardSwitcher.getInstance().setThemeNeedsReload() } catch (e: Throwable) { }
                    sel = k
                }
                editing = null
            },
            title = { Text(if (orig == null) "Nova kombinacija" else "Uredi kombinaciju") },
            neutralButtonText = if (orig != null) "Obriši" else null,
            onNeutral = {
                val list = combos.toMutableList(); list.removeAt(idx); WboardLook.saveCombos(prefs, list)
                try { KeyboardSwitcher.getInstance().setThemeNeedsReload() } catch (e: Throwable) { }
                editing = null
            },
            confirmButtonText = "Spremi",
            cancelButtonText = "Odustani",
            content = {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    OutlinedTextField(keyText, { keyText = it.take(1) }, label = { Text("Tipka (npr. , . ili slovo)") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                    Text("Zadržavanje daje:")
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        WbSmallPill("Emotikoni", isEmoji) { isEmoji = true }
                        WbSmallPill("Znakove", !isEmoji) { isEmoji = false }
                    }
                    if (!isEmoji)
                        OutlinedTextField(holdText, { holdText = it }, label = { Text("Znakovi, odvojeni razmakom") },
                            supportingText = { Text("Jedan znak = upiše se odmah. Više znakova = biraš iz izbornika.") },
                            singleLine = true, modifier = Modifier.fillMaxWidth())
                }
            }
        )
    }
}

@Composable
private fun WbSmallPill(text: String, on: Boolean, onClick: () -> Unit) {
    Box(
        Modifier.height(40.dp).clip(RoundedCornerShape(10.dp)).background(if (on) WB_ACC else Color(0xFF3A3B40)).clickable(onClick = onClick).padding(horizontal = 16.dp),
        contentAlignment = Alignment.Center
    ) { Text(text, color = if (on) Color(0xFF17181B) else Color.White, fontWeight = FontWeight.SemiBold) }
}

private fun keyName(k: String) = when (k) { "," -> "zarez"; "." -> "točka"; else -> k }

// ---------- 4. jezici ----------

@Composable
fun WboardLangScreen(onBack: () -> Unit, onLanguages: () -> Unit, onDictionaries: () -> Unit) {
    val p = rememberWbPrefs()
    @Suppress("UNUSED_VARIABLE") val t0 = p.tick
    WbFrame("Jezici i rječnici", onBack, words = listOf("Bok", "Kako si", "Hello"), field = "Pregled: oba jezika odjednom") {
        WbNote("Hrvatski i engleski rječnik ugrađeni su u aplikaciju. Za tipkanje na oba jezika bez prebacivanja, otvori hrvatski u popisu jezika i dodaj engleski kao dodatni jezik.")
        WbLink("Jezici i rasporedi", "Dodaj jezik, QWERTZ ili QWERTY, višejezično tipkanje", R.drawable.ic_settings_languages, onLanguages)
        WbLink("Rječnici", "Ugrađeni i dodatni rječnici", R.drawable.ic_dictionary, onDictionaries)
        WbHead("Tipkanje")
        val swipe = p.prefs.getString(Settings.PREF_SPACE_HORIZONTAL_SWIPE, Defaults.PREF_SPACE_HORIZONTAL_SWIPE) ?: Defaults.PREF_SPACE_HORIZONTAL_SWIPE
        WbChoice("Povlačenje po razmaku", null,
            listOf("MOVE_CURSOR" to "Kursor", "SWITCH_LANGUAGE" to "Jezik", "NONE" to "Ništa"), swipe
        ) { v -> p.prefs.wb { putString(Settings.PREF_SPACE_HORIZONTAL_SWIPE, v) } }
        WbChoice("Povećalo pri pomicanju kursora", "Dok kliziš po razmaku, iznad tipkovnice se prikazuje uvećan tekst oko kursora",
            listOf("isklj" to "Isključeno", "mala" to "Malo", "srednja" to "Srednje", "velika" to "Veliko"),
            p.prefs.getString(WboardLook.PREF_ZOOM, "srednja") ?: "srednja"
        ) { v -> p.prefs.wb { putString(WboardLook.PREF_ZOOM, v) } }
        WbExtraOptions(WbExtra.lang)
        Spacer(Modifier.height(16.dp))
    }
}

// ---------- 5. ispravljanje ----------

@Composable
fun WboardCorrectScreen(onBack: () -> Unit, onMore: () -> Unit) {
    val p = rememberWbPrefs()
    WbFrame("Ispravljanje teksta", onBack, words = listOf("their", "there", "they"), field = "Pregled: tipkam „thier”") {
        WbHead("Prijedlozi")
        WbToggle(p, Settings.PREF_SHOW_SUGGESTIONS, Defaults.PREF_SHOW_SUGGESTIONS, "Prijedlozi ispravaka", "Traka iznad tipkovnice nudi ispravne riječi")
        WbToggle(p, Settings.PREF_BIGRAM_PREDICTIONS, Defaults.PREF_BIGRAM_PREDICTIONS, "Predlaži sljedeću riječ")
        WbToggle(p, Settings.PREF_ALWAYS_SHOW_SUGGESTIONS, Defaults.PREF_ALWAYS_SHOW_SUGGESTIONS, "Uvijek prikaži prijedloge", "I u poljima koja ih inače isključe")
        WbHead("Ispravljanje")
        WbToggle(p, Settings.PREF_AUTO_CORRECTION, Defaults.PREF_AUTO_CORRECTION, "Automatsko ispravljanje", "Ispravi riječ kad stisneš razmak")
        WbToggle(p, Settings.PREF_AUTO_CAP, Defaults.PREF_AUTO_CAP, "Veliko slovo na početku rečenice")
        WbToggle(p, Settings.PREF_KEY_USE_DOUBLE_SPACE_PERIOD, Defaults.PREF_KEY_USE_DOUBLE_SPACE_PERIOD, "Dvostruki razmak upiše točku")
        WbToggle(p, Settings.PREF_KEY_USE_PERSONALIZED_DICTS, Defaults.PREF_KEY_USE_PERSONALIZED_DICTS, "Pamti moje nove riječi")
        WbExtraOptions(WbExtra.correct)
        Spacer(Modifier.height(16.dp))
    }
}

// ---------- 6. moj rječnik ----------

@Composable
fun WboardMyDictScreen(onBack: () -> Unit) {
    val p = rememberWbPrefs()
    val prefs = p.prefs
    val keys = listOf(WboardPersonal.PREF_WORDS, WboardPersonal.PREF_EMAIL, WboardPersonal.PREF_EMAIL2,
        WboardPersonal.PREF_PHONE, WboardPersonal.PREF_ADDRESS, WboardPersonal.PREF_NAME)
    val values = remember { androidx.compose.runtime.mutableStateMapOf<String, String>().apply { keys.forEach { put(it, prefs.getString(it, "") ?: "") } } }
    var saved by remember { mutableStateOf(true) }
    var msg by remember { mutableStateOf<String?>(null) }
    fun save() {
        prefs.edit { keys.forEach { k -> putString(k, values[k] ?: "") } }
        saved = true
        msg = "Spremljeno ✓"
    }
    // ako se izađe bez spremanja, promjene se ipak spreme
    DisposableEffect(Unit) { onDispose { if (!saved) prefs.edit { keys.forEach { k -> putString(k, values[k] ?: "") } } } }
    @Composable
    fun field(key: String, label: String, type: KeyboardType, single: Boolean = true) {
        OutlinedTextField(
            value = values[key] ?: "",
            onValueChange = { values[key] = it; saved = false; msg = null },
            label = { Text(label) }, singleLine = single,
            keyboardOptions = KeyboardOptions(keyboardType = type),
            colors = wbFieldColors(),
            modifier = Modifier.fillMaxWidth().padding(vertical = 4.dp).then(if (single) Modifier else Modifier.heightIn(min = 150.dp))
        )
    }
    WbFrame("Moj rječnik", onBack, words = listOf("Ma", "[iz mog rječnika]", "Mama"), field = "Pregled: utipkao sam „ma”") {
        WbNote("Što ovdje upišeš nudi se prvo, u sredini trake s prijedlozima, čim utipkaš prva dva znaka – slova ili brojke. Podaci ispod nude se i odmah u praznom polju za e-mail, adresu, ime ili telefon. Sve ostaje samo na mobitelu.")
        WbButton(if (saved) (msg ?: "Spremljeno") else "Spremi", Modifier.fillMaxWidth()) { save() }
        WbHead("Moje riječi, fraze i brojevi")
        field(WboardPersonal.PREF_WORDS, "Jedna stavka po retku", KeyboardType.Text, single = false)
        WbHead("Moji podaci")
        field(WboardPersonal.PREF_EMAIL, "E-mail", KeyboardType.Email)
        field(WboardPersonal.PREF_EMAIL2, "Drugi e-mail", KeyboardType.Email)
        field(WboardPersonal.PREF_PHONE, "Telefon", KeyboardType.Phone)
        field(WboardPersonal.PREF_ADDRESS, "Adresa", KeyboardType.Text)
        field(WboardPersonal.PREF_NAME, "Ime i prezime", KeyboardType.Text)
        Spacer(Modifier.height(12.dp))
        WbButton(if (saved) (msg ?: "Spremljeno") else "Spremi", Modifier.fillMaxWidth()) { save() }
        Spacer(Modifier.height(24.dp))
    }
}

@Composable
private fun WbPrefField(prefs: SharedPreferences, key: String, label: String, type: KeyboardType, singleLine: Boolean = true) {
    var value by remember { mutableStateOf(prefs.getString(key, "") ?: "") }
    OutlinedTextField(
        value = value,
        onValueChange = { value = it; prefs.edit { putString(key, it) } },
        label = { Text(label) },
        singleLine = singleLine,
        keyboardOptions = KeyboardOptions(keyboardType = type),
        colors = wbFieldColors(),
        modifier = Modifier.fillMaxWidth().padding(vertical = 4.dp).then(if (singleLine) Modifier else Modifier.heightIn(min = 150.dp))
    )
}

// ---------- 7. dodir i zvuk ----------

@Composable
fun WboardTouchScreen(onBack: () -> Unit) {
    val p = rememberWbPrefs()
    val view = androidx.compose.ui.platform.LocalView.current
    fun preview(ms: Int) {
        if (ms < 0) {
            view.performHapticFeedback(android.view.HapticFeedbackConstants.KEYBOARD_TAP, android.view.HapticFeedbackConstants.FLAG_IGNORE_GLOBAL_SETTING)
            return
        }
        val v = view.context.getSystemService(android.os.Vibrator::class.java) ?: return
        if (android.os.Build.VERSION.SDK_INT >= 26) v.vibrate(android.os.VibrationEffect.createOneShot(ms.toLong(), android.os.VibrationEffect.DEFAULT_AMPLITUDE))
        else { @Suppress("DEPRECATION") v.vibrate(ms.toLong()) }
    }
    @Suppress("UNUSED_VARIABLE") val t0 = p.tick
    val prefs = p.prefs
    WbFrame("Dodir i zvuk", onBack) {
        WbHead("Vibracija")
        WbToggle(p, Settings.PREF_VIBRATE_ON, Defaults.PREF_VIBRATE_ON, "Vibracija na dodir")
        val vib = prefs.getInt(Settings.PREF_VIBRATION_DURATION_SETTINGS, Defaults.PREF_VIBRATION_DURATION_SETTINGS)
        WbChoice("Vrsta vibracije", "Sustavna je kratki, oštri haptički „klik” mobitela",
            listOf("-1" to "Sustavna", "10" to "Slaba", "25" to "Srednja", "50" to "Jaka"),
            when { vib < 0 -> "-1"; vib <= 15 -> "10"; vib >= 40 -> "50"; else -> "25" }) { v -> prefs.wb { putInt(Settings.PREF_VIBRATION_DURATION_SETTINGS, v.toInt()); putBoolean(Settings.PREF_VIBRATE_ON, true) }; preview(v.toInt()) }
        WbHead("Zvuk")
        WbToggle(p, Settings.PREF_SOUND_ON, Defaults.PREF_SOUND_ON, "Zvuk tipki")
        val vol = prefs.getFloat(Settings.PREF_KEYPRESS_SOUND_VOLUME, Defaults.PREF_KEYPRESS_SOUND_VOLUME)
        WbChoice("Glasnoća", null, listOf("0.2" to "Tiho", "0.5" to "Srednje", "1.0" to "Glasno"),
            when { vol < 0f -> ""; vol <= 0.3f -> "0.2"; vol >= 0.8f -> "1.0"; else -> "0.5" }) { v -> prefs.wb { putFloat(Settings.PREF_KEYPRESS_SOUND_VOLUME, v.toFloat()) } }
        WbHead("Prikaz")
        WbToggle(p, Settings.PREF_POPUP_ON, Defaults.PREF_POPUP_ON, "Prikaži slovo iznad prsta", "Povećano slovo iskoči dok držiš tipku")
        WbExtraOptions(WbExtra.touch)
        Spacer(Modifier.height(16.dp))
    }
}

// ---------- 8. ostalo ----------

@Composable
fun WboardOtherScreen(onBack: () -> Unit, onAdvanced: () -> Unit, onAllSettings: () -> Unit) {
    val p = rememberWbPrefs()
    WbFrame("Ostalo", onBack) {
        WbHead("GIF-ovi")
        WbNote("Tipka GIF na traci s alatima traži GIF-ove preko servisa KLIPY. Besplatan ključ dobiješ na partner.klipy.com i upišeš ga ovdje. Ono što tražiš šalje se KLIPY-ju, ništa drugo što tipkaš.")
        WbPrefField(p.prefs, helium314.keyboard.latin.WboardGif.PREF_KEY, "KLIPY ključ", KeyboardType.Ascii)
        WbHead("Spremljene postavke")
        WbProfiles(p)
        WbHead("Međuspremnik")
        WbToggle(p, Settings.PREF_ENABLE_CLIPBOARD_HISTORY, Defaults.PREF_ENABLE_CLIPBOARD_HISTORY, "Povijest međuspremnika", "Pamti zadnje kopirane tekstove")
        WbHead("Više")
        WbLink("Rasporedi tipkovnice", "Vlastiti rasporedi slova, simbola i brojeva", R.drawable.ic_settings_layout, onAdvanced)
        WbLink("O aplikaciji", "Verzija, licenca i zasluge", R.drawable.ic_settings_about, onAllSettings)
        WbExtraOptions(WbExtra.other)
        Spacer(Modifier.height(16.dp))
    }
}

// ---------- ažuriranje ----------

@Composable
private fun WbUpdateDialog(onClose: () -> Unit) {
    val ctx = LocalContext.current
    val scope = rememberCoroutineScope()
    var status by remember { mutableStateOf("Provjeravam ima li nova verzija…") }
    var tag by remember { mutableStateOf<String?>(null) }
    var progress by remember { mutableStateOf<Float?>(null) }
    var busy by remember { mutableStateOf(true) }
    var apk by remember { mutableStateOf<java.io.File?>(null) }
    LaunchedEffect(Unit) {
        try {
            val t = WboardUpdater.latestTag()
            val have = WboardUpdater.installedNumber()
            if (t == null) status = "Ne mogu provjeriti. Provjeri vezu s internetom."
            else if (WboardUpdater.number(t) <= have) status = "Imaš najnoviju verziju (${BuildConfig.VERSION_NAME})."
            else { tag = t; status = "Dostupna je nova verzija ${t.removePrefix("v")}. Instalirana je ${BuildConfig.VERSION_NAME}." }
        } catch (e: Exception) { status = "Ne mogu provjeriti: ${e.message ?: "nema veze"}" }
        busy = false
    }
    fun installNow(file: java.io.File) {
        if (!WboardUpdater.canInstall(ctx)) {
            status = "Dopusti Wboardu instaliranje aplikacija (otvaram postavke), pa se vrati i dodirni Instaliraj."
            WboardUpdater.openInstallPermission(ctx)
            return
        }
        if (!WboardUpdater.sameSignature(ctx, file)) {
            status = "Nova verzija je potpisana drugim ključem pa se ne može instalirati preko ove. Deinstaliraj staru i instaliraj novu, ili spremi stalni ključ na GitHub."
            return
        }
        WboardUpdater.install(ctx, file)
    }
    androidx.compose.material3.AlertDialog(
        onDismissRequest = { if (!busy) onClose() },
        title = { Text("Ažuriraj Wboard") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                Text(status)
                val pr = progress
                if (pr != null) androidx.compose.material3.LinearProgressIndicator(progress = { pr }, modifier = Modifier.fillMaxWidth(), color = WB_ACC)
            }
        },
        confirmButton = {
            val t = tag
            val file = apk
            if (file != null) {
                androidx.compose.material3.TextButton(onClick = { installNow(file) }) { Text("Instaliraj") }
            } else if (t != null && !busy) {
                androidx.compose.material3.TextButton(onClick = {
                    busy = true; progress = 0f; status = "Preuzimam…"
                    scope.launch {
                        try {
                            val f = WboardUpdater.download(ctx, t) { v -> progress = v }
                            apk = f; busy = false; status = "Preuzeto. Pokrećem instalaciju…"
                            installNow(f)
                        } catch (e: Exception) { busy = false; progress = null; status = "Preuzimanje nije uspjelo: ${e.message ?: ""}" }
                    }
                }) { Text("Preuzmi i instaliraj") }
            }
        },
        dismissButton = { if (!busy) androidx.compose.material3.TextButton(onClick = onClose) { Text("Zatvori") } }
    )
}

// ---------- spremljene postavke ----------

@Composable
private fun WbProfiles(p: WbPrefs) {
    val ctx = LocalContext.current
    var names by remember { mutableStateOf(helium314.keyboard.settings.WboardProfiles.list(ctx)) }
    var newName by remember { mutableStateOf("") }
    var msg by remember { mutableStateOf<String?>(null) }
    var confirmLoad by remember { mutableStateOf<String?>(null) }
    WbNote("Spremi trenutni izgled i postavke pod nazivom, pa ih kasnije jednim dodirom vrati. Moj rječnik se pri tome ne mijenja.")
    Row(verticalAlignment = Alignment.CenterVertically) {
        OutlinedTextField(newName, { newName = it.take(40) }, label = { Text("Naziv, npr. Tamna velika") }, singleLine = true,
            colors = wbFieldColors(), modifier = Modifier.weight(1f))
        Spacer(Modifier.width(8.dp))
        WbButton("Spremi", Modifier.width(96.dp)) {
            if (helium314.keyboard.settings.WboardProfiles.save(ctx, p.prefs, newName)) {
                msg = "Spremljeno: ${newName.trim()}"; newName = ""; names = helium314.keyboard.settings.WboardProfiles.list(ctx)
            } else msg = "Upiši naziv"
        }
    }
    msg?.let { Text(it, color = WB_ACC, fontSize = 13.sp, modifier = Modifier.padding(top = 6.dp)) }
    names.forEach { n ->
        Row(Modifier.fillMaxWidth().padding(top = 8.dp).clip(RoundedCornerShape(12.dp)).background(WB_PANEL).padding(start = 14.dp, end = 6.dp, top = 4.dp, bottom = 4.dp),
            verticalAlignment = Alignment.CenterVertically) {
            Text(n, color = WB_TEXT, fontSize = 15.sp, modifier = Modifier.weight(1f), maxLines = 1, overflow = TextOverflow.Ellipsis)
            androidx.compose.material3.TextButton(onClick = { confirmLoad = n }) { Text("Učitaj", color = WB_ACC) }
            androidx.compose.material3.TextButton(onClick = {
                helium314.keyboard.settings.WboardProfiles.delete(ctx, n); names = helium314.keyboard.settings.WboardProfiles.list(ctx); msg = "Obrisano: $n"
            }) { Text("Obriši", color = WB_MUTED) }
        }
    }
    val cl = confirmLoad
    if (cl != null) {
        ConfirmationDialog(
            onDismissRequest = { confirmLoad = null },
            onConfirmed = {
                if (helium314.keyboard.settings.WboardProfiles.load(ctx, p.prefs, cl)) {
                    try { KeyboardSwitcher.getInstance().setThemeNeedsReload() } catch (e: Throwable) { }
                    msg = "Učitano: $cl"
                }
                confirmLoad = null
            },
            title = { Text("Učitati „$cl”?") },
            content = { Text("Trenutne postavke zamijenit će se spremljenima. Ako ih želiš zadržati, prvo ih spremi pod novim nazivom.") },
            confirmButtonText = "Učitaj",
            cancelButtonText = "Odustani",
        )
    }
}

// ---------- dodatne opcije (bivše HeliBoard postavke) ----------

private object WbExtra {
    val look = listOf<Any?>(
        "Tipke i znakovi",
        Settings.PREF_ICON_STYLE, Settings.PREF_ACCENT_SHIFTED_ICON, Settings.PREF_CUSTOM_ICON_NAMES,
        Settings.PREF_SPACE_BAR_TEXT, Settings.PREF_LANGUAGE_SWITCH_KEY, Settings.PREF_SHOW_DPAD_KEY,
        Settings.PREF_LOCALIZED_NUMBER_ROW, Settings.PREF_SHOW_NUMBER_ROW_HINTS, Settings.PREF_SHOW_NUMBER_ROW_IN_SYMBOLS,
        "Razmaci i veličine",
        Settings.PREF_KEY_GAP_SCALE_PREFIX, Settings.PREF_BOTTOM_ROW_SCALE_PREFIX,
        Settings.PREF_BOTTOM_PADDING_SCALE_PREFIX, Settings.PREF_SIDE_PADDING_SCALE_PREFIX,
        Settings.PREF_ENABLE_SPLIT_KEYBOARD, Settings.PREF_SPLIT_SPACER_SCALE_PREFIX,
        "Pozadina i fontovi",
        Settings.PREF_NAVBAR_COLOR, SettingsWithoutKey.BACKGROUND_IMAGE, SettingsWithoutKey.BACKGROUND_IMAGE_LANDSCAPE,
        SettingsWithoutKey.CUSTOM_FONT, Settings.PREF_FONT_SCALE, Settings.PREF_HINT_FONT_SCALE,
        SettingsWithoutKey.CUSTOM_EMOJI_FONT, Settings.PREF_EMOJI_FONT_SCALE, Settings.PREF_EMOJI_KEY_FIT, Settings.PREF_EMOJI_SKIN_TONE,
        "Traka s alatima",
        Settings.PREF_TOOLBAR_KEYS, Settings.PREF_PINNED_TOOLBAR_KEYS, Settings.PREF_CLIPBOARD_TOOLBAR_KEYS,
        Settings.PREF_TOOLBAR_CUSTOM_KEY_CODES, Settings.PREF_QUICK_PIN_TOOLBAR_KEYS, Settings.PREF_AUTO_SHOW_TOOLBAR,
        Settings.PREF_AUTO_HIDE_TOOLBAR, Settings.PREF_TOOLBAR_SWIPE_DOWN_TO_HIDE, Settings.PREF_TOOLBAR_HIDING_GLOBAL,
        Settings.PREF_SHOW_ONLY_TOOLBAR_WITH_HARDWARE_KEYBOARD, Settings.PREF_VARIABLE_TOOLBAR_DIRECTION,
    )
    val combos = listOf<Any?>(
        Settings.PREF_POPUP_KEYS_ORDER, Settings.PREF_POPUP_KEYS_HINT_ORDER, Settings.PREF_MORE_POPUP_KEYS,
        Settings.PREF_SHOW_TLD_POPUP_KEYS, Settings.PREF_REMOVE_REDUNDANT_POPUPS, Settings.PREF_CUSTOM_CURRENCY_KEY,
        Settings.PREFS_LONG_PRESS_SYMBOLS_FOR_NUMPAD,
    )
    val lang = listOf<Any?>(
        "Jezici",
        Settings.PREF_SAVE_SUBTYPE_PER_APP, Settings.PREF_SPACE_TO_CHANGE_LANG, Settings.PREF_LANGUAGE_SWIPE_DISTANCE,
        "Klizanje",
        Settings.PREF_SPACE_VERTICAL_SWIPE, Settings.PREF_DELETE_SWIPE, Settings.PREF_TOUCHPAD_SENSITIVITY, Settings.PREF_TOUCHPAD_EDGE_SCROLL,
        "Tipkanje klizanjem (gesture)",
        Settings.PREF_GESTURE_INPUT, Settings.PREF_GESTURE_PREVIEW_TRAIL, Settings.PREF_GESTURE_FLOATING_PREVIEW_TEXT,
        Settings.PREF_GESTURE_FLOATING_PREVIEW_DYNAMIC, Settings.PREF_GESTURE_SPACE_AWARE, Settings.PREF_GESTURE_FAST_TYPING_COOLDOWN,
        Settings.PREF_GESTURE_TRAIL_FADEOUT_DURATION, SettingsWithoutKey.LOAD_GESTURE_LIB,
    )
    val correct = listOf<Any?>(
        "Ispravljanje",
        SettingsWithoutKey.EDIT_PERSONAL_DICTIONARY, Settings.PREF_BLOCK_POTENTIALLY_OFFENSIVE, Settings.PREF_MORE_AUTO_CORRECTION,
        Settings.PREF_AUTOCORRECT_SHORTCUTS, Settings.PREF_AUTOCORRECT_CAPITALIZED_SUGGESTION, Settings.PREF_AUTO_CORRECT_CONFIDENCE,
        Settings.PREF_BACKSPACE_REVERTS_AUTOCORRECT,
        "Razmak",
        Settings.PREF_AUTOSPACE_AFTER_PUNCTUATION, Settings.PREF_AUTOSPACE_AFTER_SUGGESTION, Settings.PREF_AUTOSPACE_BEFORE_GESTURE_TYPING,
        Settings.PREF_AUTOSPACE_AFTER_GESTURE_TYPING, Settings.PREF_SHIFT_REMOVES_AUTOSPACE,
        "Prijedlozi",
        Settings.PREF_ALWAYS_SHOW_SUGGESTIONS_EXCEPT_WEB_TEXT, Settings.PREF_CENTER_SUGGESTION_TEXT_TO_ENTER,
        Settings.PREF_SUGGEST_EMOJIS, Settings.PREF_INLINE_EMOJI_SEARCH, Settings.PREF_SUGGEST_PUNCTUATION, Settings.PREF_PUNCTUATION_SUGGESTIONS,
        Settings.PREF_SUGGEST_CLIPBOARD_CONTENT, Settings.PREF_USE_CONTACTS, Settings.PREF_USE_APPS,
        Settings.PREF_ADD_TO_PERSONAL_DICTIONARY, Settings.PREF_SPELLCHECK_SUGGEST, Settings.PREF_URL_DETECTION,
    )
    val touch = listOf<Any?>(
        Settings.PREF_VIBRATE_IN_DND_MODE, Settings.PREF_SHOW_EMOJI_DESCRIPTIONS,
    )
    val other = listOf<Any?>(
        "Međuspremnik",
        Settings.PREF_CLIPBOARD_HISTORY_RETENTION_TIME, Settings.PREF_CLIPBOARD_HISTORY_PINNED_FIRST,
        Settings.PREF_CLIPBOARD_USE_FILES, Settings.PREF_CLIPBOARD_FILES_SIZE_LIMIT,
        "Nakon simbola, emotikona i brojeva",
        Settings.PREF_ABC_AFTER_SYMBOL_SPACE, Settings.PREF_ABC_AFTER_NUMPAD_SPACE, Settings.PREF_ABC_AFTER_EMOJI, Settings.PREF_ABC_AFTER_CLIP,
        "Ostalo",
        Settings.PREF_ALWAYS_INCOGNITO_MODE, Settings.PREF_TIMESTAMP_FORMAT, Settings.PREF_ENABLE_EMOJI_ALT_PHYSICAL_KEY,
        Settings.PREF_ENABLE_HARDWARE_KEYBOARD, Settings.PREF_SHOW_SETUP_WIZARD_ICON, Settings.PREF_EMOJI_MAX_SDK,
        SettingsWithoutKey.BACKUP_RESTORE,
    )
}

@Composable
private fun WbExtraOptions(items: List<Any?>) {
    var open by remember { mutableStateOf(false) }
    Spacer(Modifier.height(12.dp))
    Row(
        Modifier.fillMaxWidth().height(50.dp).clip(RoundedCornerShape(14.dp)).background(WB_PANEL2).clickable { open = !open }.padding(horizontal = 16.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text("Dodatne opcije", color = WB_TEXT, fontSize = 15.sp, fontWeight = FontWeight.SemiBold, modifier = Modifier.weight(1f))
        Text(if (open) "▴" else "▾", color = WB_ACC, fontSize = 18.sp)
    }
    if (open) {
        val container = try { helium314.keyboard.settings.SettingsActivity.settingsContainer } catch (e: Throwable) { null }
        // HeliBoard opcije imaju svoj rub od 16dp – poravnaj ih s Wboardovim opcijama
        androidx.compose.foundation.layout.BoxWithConstraints(Modifier.fillMaxWidth()) {
        Column(Modifier.requiredWidth(maxWidth + 32.dp).padding(top = 4.dp)) {
            items.forEach { item ->
                if (item is String && container?.get(item) == null) Box(Modifier.padding(horizontal = 16.dp)) { WbHead(item) }
                else if (item != null) container?.get(item)?.Preference()
            }
        }
        }
    }
}

// ---------- praćenje boje aplikacije ----------

@Composable
private fun WbFollowApp(p: WbPrefs) {
    val ctx = LocalContext.current
    @Suppress("UNUSED_VARIABLE") val t0 = p.tick
    val on = p.prefs.getBoolean(helium314.keyboard.latin.WboardColorService.PREF_FOLLOW, false)
    val supported = helium314.keyboard.latin.WboardColorService.supported()
    // provjeri dozvolu kad se korisnik vrati iz postavki sustava
    var running by remember { mutableStateOf(helium314.keyboard.latin.WboardColorService.isRunning()) }
    val lifecycle = androidx.lifecycle.compose.LocalLifecycleOwner.current.lifecycle
    DisposableEffect(lifecycle) {
        val obs = androidx.lifecycle.LifecycleEventObserver { _, e ->
            if (e == androidx.lifecycle.Lifecycle.Event.ON_RESUME) running = helium314.keyboard.latin.WboardColorService.isRunning()
        }
        lifecycle.addObserver(obs)
        onDispose { lifecycle.removeObserver(obs) }
    }
    Spacer(Modifier.height(10.dp))
    WbToggle(p, helium314.keyboard.latin.WboardColorService.PREF_FOLLOW, false, "Prati boju aplikacije",
        when {
            !supported -> "Potreban je Android 11 ili noviji"
            on && !running -> "Uključi dozvolu: dodirni ovdje ispod"
            else -> "Pozadina tipkovnice preuzima boju aplikacije u kojoj pišeš. Odabrana tema vrijedi kad je ovo isključeno."
        })
    if (on && supported && !running) {
        WbNote("Za ovo Wboard treba dozvolu pristupačnosti. Koristi je samo da očita boju zaslona iznad tipkovnice – ne čita tekst i ništa ne šalje. U popisu pronađi „Wboard – boja aplikacije” i uključi ga. Ako je zasivljeno, u Postavke → Aplikacije → Wboard u izborniku ⋮ odaberi „Dopusti ograničene postavke”.")
        WbButton("Otvori dozvolu pristupačnosti", Modifier.fillMaxWidth()) {
            try { ctx.startActivity(Intent(android.provider.Settings.ACTION_ACCESSIBILITY_SETTINGS).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)) } catch (e: Exception) { }
        }
    }
}
