// SPDX-License-Identifier: GPL-3.0-only
// Wboard: isti izgled prekidača u svim postavkama (bijeli krug, narančasto kad je uključeno).
package helium314.keyboard.settings

import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color

@Composable
fun WbSwitch(
    checked: Boolean,
    onCheckedChange: ((Boolean) -> Unit)?,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
) {
    Switch(
        checked = checked, onCheckedChange = onCheckedChange, modifier = modifier, enabled = enabled,
        colors = SwitchDefaults.colors(
            checkedTrackColor = Color(helium314.keyboard.latin.WbAccentState.value), checkedThumbColor = Color.White, checkedBorderColor = Color.Transparent,
            uncheckedTrackColor = Color(0xFF3A3B40), uncheckedThumbColor = Color(0xFFBDBEC2), uncheckedBorderColor = Color.Transparent,
        )
    )
}
