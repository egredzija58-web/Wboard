// SPDX-License-Identifier: GPL-3.0-only
// Wboard: "Moj rječnik" – vlastite riječi i podaci koji se nude prvi.
package helium314.keyboard.latin

import android.content.SharedPreferences
import android.text.InputType
import helium314.keyboard.latin.dictionary.Dictionary
import helium314.keyboard.latin.suggestions.SuggestedWordInfo
import helium314.keyboard.latin.suggestions.SuggestedWords

object WboardPersonal {
    const val PREF_WORDS = "wboard_my_words"
    const val PREF_EMAIL = "wboard_email"
    const val PREF_EMAIL2 = "wboard_email2"
    const val PREF_PHONE = "wboard_phone"
    const val PREF_ADDRESS = "wboard_address"
    const val PREF_NAME = "wboard_name"

    /** Koliko slova treba utipkati prije nego što se ponudi vlastita riječ. */
    private const val MIN_TYPED = 2
    private const val MAX_SHOWN = 3

    @Volatile private var words: List<String> = emptyList()
    @Volatile private var emails: List<String> = emptyList()
    @Volatile private var phone: String? = null
    @Volatile private var address: String? = null
    @Volatile private var name: String? = null

    fun load(prefs: SharedPreferences) {
        words = (prefs.getString(PREF_WORDS, "") ?: "").lines().map { it.trim() }.filter { it.isNotEmpty() }
        emails = listOf(PREF_EMAIL, PREF_EMAIL2).mapNotNull { prefs.getString(it, null)?.trim()?.takeIf { s -> s.isNotEmpty() } }
        phone = prefs.getString(PREF_PHONE, null)?.trim()?.takeIf { it.isNotEmpty() }
        address = prefs.getString(PREF_ADDRESS, null)?.trim()?.takeIf { it.isNotEmpty() }
        name = prefs.getString(PREF_NAME, null)?.trim()?.takeIf { it.isNotEmpty() }
    }

    private fun all(): List<String> = (words + emails + listOfNotNull(name, address, phone)).distinct()

    /** Vlastite riječi koje počinju utipkanim slovima (od 2 slova nadalje), najviše 3. */
    @JvmStatic
    fun matches(typed: String): List<String> {
        if (typed.length < MIN_TYPED) return emptyList()
        val t = typed.lowercase()
        return all().filter { it.length > typed.length && it.lowercase().startsWith(t) }.take(MAX_SHOWN)
    }

    /** Podaci koje polje traži (e-mail, adresa, ime, telefon), za prazno polje. */
    @JvmStatic
    fun forField(inputType: Int): List<String> {
        val cls = inputType and InputType.TYPE_MASK_CLASS
        if (cls == InputType.TYPE_CLASS_PHONE) return listOfNotNull(phone)
        if (cls != InputType.TYPE_CLASS_TEXT) return emptyList()
        return when (inputType and InputType.TYPE_MASK_VARIATION) {
            InputType.TYPE_TEXT_VARIATION_EMAIL_ADDRESS, InputType.TYPE_TEXT_VARIATION_WEB_EMAIL_ADDRESS -> emails
            InputType.TYPE_TEXT_VARIATION_POSTAL_ADDRESS -> listOfNotNull(address)
            InputType.TYPE_TEXT_VARIATION_PERSON_NAME -> listOfNotNull(name)
            else -> emptyList()
        }
    }

    /** Zadnji niz znakova prije kursora (bez razmaka), npr. utipkani brojevi. */
    @JvmStatic
    fun trailingToken(before: CharSequence?): String {
        if (before == null) return ""
        var i = before.length
        while (i > 0 && !Character.isWhitespace(before[i - 1])) i--
        return before.subSequence(i, before.length).toString()
    }

    @Volatile private var tokenText: String? = null
    @Volatile private var tokenWords: List<String> = emptyList()

    @JvmStatic
    fun setToken(token: String, words: List<String>) { tokenText = token; tokenWords = words }
    @JvmStatic
    fun clearToken() { tokenText = null; tokenWords = emptyList() }
    /** Koliko znakova prije kursora treba obrisati kad se odabere ova riječ (0 = ništa). */
    @JvmStatic
    fun replaceLengthFor(word: String): Int = if (tokenText != null && word in tokenWords) tokenText!!.length else 0

    fun info(word: String): SuggestedWordInfo = SuggestedWordInfo(word, "", SuggestedWordInfo.MAX_SCORE,
        SuggestedWordInfo.KIND_COMPLETION, Dictionary.DICTIONARY_USER_TYPED,
        SuggestedWordInfo.NOT_AN_INDEX, SuggestedWordInfo.NOT_A_CONFIDENCE)

    /** Prijedlozi za prazno polje: prvi podatak ide u sredinu trake. */
    @JvmStatic
    fun toSuggestedWords(list: List<String>): SuggestedWords =
        SuggestedWords(ArrayList(list.take(MAX_SHOWN).map { info(it) }), null, null, false, false, false,
            InputStyle.PREDICTION, SuggestedWords.NOT_A_SEQUENCE_NUMBER)
}
