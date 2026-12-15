// SPDX-License-Identifier: GPL-3.0-only
// Wboard: ekran "Moj rječnik".
package helium314.keyboard.settings.screens

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.WindowInsetsSides
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.only
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.core.content.edit
import helium314.keyboard.latin.WboardPersonal
import helium314.keyboard.latin.utils.prefs
import helium314.keyboard.settings.SearchSettingsScreen

@Composable
fun MyDictionaryScreen(onClickBack: () -> Unit) {
    val prefs = LocalContext.current.prefs()
    SearchSettingsScreen(onClickBack = onClickBack, title = "Moj rječnik", settings = emptyList()) {
        Scaffold(contentWindowInsets = WindowInsets.safeDrawing.only(WindowInsetsSides.Bottom)) { innerPadding ->
            Column(
                Modifier.verticalScroll(rememberScrollState()).padding(innerPadding).padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Text(
                    "Što ovdje upišeš, tipkovnica nudi prvo, u sredini trake s prijedlozima, čim utipkaš prva dva slova. " +
                        "Podaci ispod nude se i odmah u praznom polju za e-mail, adresu, ime ili telefon. Sve ostaje samo na mobitelu.",
                    style = MaterialTheme.typography.bodyMedium
                )
                PrefField(prefs, WboardPersonal.PREF_WORDS, "Moje riječi i fraze (jedna po retku)", singleLine = false)
                Text("Moji podaci", style = MaterialTheme.typography.titleMedium, color = MaterialTheme.colorScheme.primary)
                PrefField(prefs, WboardPersonal.PREF_EMAIL, "E-mail", KeyboardType.Email)
                PrefField(prefs, WboardPersonal.PREF_EMAIL2, "Drugi e-mail", KeyboardType.Email)
                PrefField(prefs, WboardPersonal.PREF_PHONE, "Telefon", KeyboardType.Phone)
                PrefField(prefs, WboardPersonal.PREF_ADDRESS, "Adresa", KeyboardType.Text)
                PrefField(prefs, WboardPersonal.PREF_NAME, "Ime i prezime", KeyboardType.Text)
            }
        }
    }
}

@Composable
private fun PrefField(
    prefs: android.content.SharedPreferences,
    key: String,
    label: String,
    type: KeyboardType = KeyboardType.Text,
    singleLine: Boolean = true,
) {
    var value by remember { mutableStateOf(prefs.getString(key, "") ?: "") }
    OutlinedTextField(
        value = value,
        onValueChange = {
            value = it
            prefs.edit { putString(key, it) }
        },
        label = { Text(label) },
        singleLine = singleLine,
        keyboardOptions = KeyboardOptions(keyboardType = type),
        modifier = Modifier.fillMaxWidth().then(if (singleLine) Modifier else Modifier.heightIn(min = 160.dp))
    )
}
