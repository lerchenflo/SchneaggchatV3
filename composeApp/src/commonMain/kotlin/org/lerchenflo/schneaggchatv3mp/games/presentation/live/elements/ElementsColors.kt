package org.lerchenflo.schneaggchatv3mp.games.presentation.live.elements

import androidx.compose.ui.graphics.Color
import org.lerchenflo.schneaggchatv3mp.games.domain.live.elements.ElementsElement
import org.lerchenflo.schneaggchatv3mp.games.domain.live.elements.ElementsPool

/** The temple is a world of its own and looks the same in every theme; everything around it has the theme's colors. */
internal object ElementsColors {
    val caveTop = Color(0xFF1C2733)
    val caveBottom = Color(0xFF0E141C)
    val caveBrick = Color(0xFF263443)
    val caveMortar = Color(0xFF131B25)

    val stone = Color(0xFF7C7364)
    val darkStone = Color(0xFF5C5548)
    val stoneEdge = Color(0xFFB9AD94)
    val mortar = Color(0xFF39342C)
    val moss = Color(0xFF6E9A46)
    val lightMoss = Color(0xFF9CC45E)

    val wood = Color(0xFFA9713B)
    val darkWood = Color(0xFF6E4522)
    val iron = Color(0xFF4A505A)
    val lightIron = Color(0xFF8E97A4)

    val torch = Color(0xFFFFB648)
    val torchCore = Color(0xFFFFF0B8)
    val whiteGem = Color(0xFFF4F7FF)
    val eye = Color(0xFFFFFFFF)
    val pupil = Color(0xFF1B1B24)
    val shadow = Color(0xFF05070A)
    val glass = Color(0xFFFFFFFF)

    /** Machines and the switches they belong to. */
    val machines = listOf(Color(0xFFE94F8A), Color(0xFF35C9A5), Color(0xFFF2B632), Color(0xFF7F7BF0), Color(0xFFEF7B3A), Color(0xFF63B7F2))
}

/** [main] is what it is known by, [deep] its shaded side, [light] where it glows. */
internal class ElementColors(val main: Color, val deep: Color, val light: Color)

private val FireColors = ElementColors(main = Color(0xFFFF6A21), deep = Color(0xFFB3260E), light = Color(0xFFFFD75A))
private val WaterColors = ElementColors(main = Color(0xFF2FA4F5), deep = Color(0xFF1257B0), light = Color(0xFFA6E8FF))
private val EarthColors = ElementColors(main = Color(0xFF58B044), deep = Color(0xFF2C6A2B), light = Color(0xFFC6EE7A))
private val LightningColors = ElementColors(main = Color(0xFFB07CFF), deep = Color(0xFF5B2FB5), light = Color(0xFFF8F06A))
private val SlimeColors = ElementColors(main = Color(0xFF8FC41E), deep = Color(0xFF3F5E0C), light = Color(0xFFDDF56B))

internal val ElementsElement.colors: ElementColors
    get() = when (this) {
        ElementsElement.FIRE -> FireColors
        ElementsElement.WATER -> WaterColors
        ElementsElement.EARTH -> EarthColors
        ElementsElement.LIGHTNING -> LightningColors
    }

internal val ElementsPool.colors: ElementColors get() = harmlessFor?.colors ?: SlimeColors
