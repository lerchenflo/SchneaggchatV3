package org.lerchenflo.schneaggchatv3mp.games.presentation.recap.pages

import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.height
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import org.jetbrains.compose.resources.stringResource
import org.lerchenflo.schneaggchatv3mp.games.presentation.recap.GlobalRecapUi
import org.lerchenflo.schneaggchatv3mp.games.presentation.recap.RecapUi
import org.lerchenflo.schneaggchatv3mp.games.presentation.recap.RecapPageThemes
import org.lerchenflo.schneaggchatv3mp.utilities.format.toFixed
import schneaggchatv3mp.composeapp.generated.resources.Res
import schneaggchatv3mp.composeapp.generated.resources.decimal_separator
import schneaggchatv3mp.composeapp.generated.resources.recap_global_growth_factor
import schneaggchatv3mp.composeapp.generated.resources.recap_global_growth_percent
import schneaggchatv3mp.composeapp.generated.resources.recap_global_new_users_label
import schneaggchatv3mp.composeapp.generated.resources.recap_global_title

/** Above this growth a factor reads better than a percentage ("25×" instead of "+2400 %"). */
private const val MAX_GROWTH_AS_PERCENT = 200

/** From this factor on the decimal says nothing anymore. */
private const val MIN_WHOLE_FACTOR = 10

/** Numbers of the whole app: how many users joined this year and how that compares to last year. */
@Composable
fun RecapGlobalStatsPage(recap: RecapUi, visible: Boolean) {
    val theme = RecapPageThemes.GlobalStats
    val global = recap.global

    RecapPage(theme = theme, visible = visible) {
        RevealItem(visible, 0) {
            RecapHeadline(text = stringResource(Res.string.recap_global_title), color = theme.accent)
        }
        Spacer(Modifier.height(24.dp))
        RecapBigNumber(target = global.newUsersThisYear, running = visible, color = theme.onBackground)
        RevealItem(visible, 1) {
            RecapBody(
                text = stringResource(Res.string.recap_global_new_users_label),
                color = theme.onBackground.copy(alpha = 0.8f),
                fontSize = 20.sp
            )
        }
        growthText(global)?.let { growth ->
            Spacer(Modifier.height(28.dp))
            RevealItem(visible, 2) {
                RecapBody(text = growth, color = theme.secondary, fontSize = 22.sp, fontWeight = FontWeight.Bold)
            }
        }
    }
}

/** Null when there is no last year to compare with. */
@Composable
private fun growthText(global: GlobalRecapUi): String? {
    val percent = global.growthPercent ?: return null
    if (global.newUsersLastYear <= 0) return null
    val lastYear = formatCount(global.newUsersLastYear)

    if (percent <= MAX_GROWTH_AS_PERCENT) {
        val sign = if (percent > 0) "+" else ""
        return stringResource(Res.string.recap_global_growth_percent, "$sign$percent %", lastYear)
    }
    val factor = global.newUsersThisYear.toDouble() / global.newUsersLastYear
    return stringResource(Res.string.recap_global_growth_factor, formatFactor(factor, stringResource(Res.string.decimal_separator)), lastYear)
}

/** "3,5" for small factors, whole numbers without a decimal. */
private fun formatFactor(factor: Double, decimalSeparator: String): String =
    if (factor >= MIN_WHOLE_FACTOR) factor.toFixed(0)
    else factor.toFixed(1).removeSuffix(".0").replace(".", decimalSeparator)
