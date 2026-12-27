package org.lerchenflo.schneaggchatv3mp.games.presentation.live.vehicles

import androidx.compose.ui.graphics.Color
import org.lerchenflo.schneaggchatv3mp.games.presentation.live.stage.Finish
import org.lerchenflo.schneaggchatv3mp.games.presentation.live.vehicles.cage.Skin

/** What the parts of a car are made of. White lacquer gets the color of the car. */
internal object CarSkins {
    val Lacquer = Skin(Finish.PAINT, Color.White)
    val Trim = Skin(Finish.GLASS, Color(0xFF060708))
    val Plastic = Skin(Finish.DULL, Color(0xFF15171A))
    val Fabric = Skin(Finish.DULL, Color(0xFF1A1A1C))
    val Dark = Skin(Finish.DULL, Color(0xFF050506))
    val Chrome = Skin(Finish.CHROME, Color(0xFFDDE1E6))
    val WindowFrame = Skin(Finish.DULL, Color(0xFF08090A))
    val Pane = Skin(Finish.GLASS, Color(0xFF0B0F14))
    val Mirror = Skin(Finish.CHROME, Color(0xFF9AA6B2))
    val NumberPlate = Skin(Finish.DULL, Color(0xFFF3EDDD))

    val Lining = Skin(Finish.DULL, Color(0xFF4A4D52))
    val Seat = Skin(Finish.DULL, Color(0xFF33363B))
    val SeatEdge = Skin(Finish.DULL, Color(0xFF9A2A22))
    val Dashboard = Skin(Finish.DULL, Color(0xFF1E2024))
    val Screen = Skin(Finish.GLASS, Color(0xFF1C5C8C))
    val Overall = Skin(Finish.DULL, Color(0xFF2F4F7E))
    val Airbag = Skin(Finish.DULL, Color(0xFFE6E3DC))
    val Helmet = Skin(Finish.GLASS, Color(0xFFE9ECEF))

    val LampHousing = Skin(Finish.DULL, Color(0xFF0B0C0E))

    /** Instead of the [LampHousing] in old lamps. */
    val LampMirror = Skin(Finish.CHROME, Color(0xFFC9CED4))

    /** Instead of the [LampHousing] around round lights. */
    val LampBowl = Skin(Finish.CHROME, Color(0xFF43494E))

    /** Around the bulb of a lamp. */
    val LitMirror = Skin(Finish.HEADLIGHT, Color(0xFFB9BEC2))
    val CoatedLens = Skin(Finish.HEADLIGHT, Color(0xFF59646D))

    /** Around the [LampHousing]. */
    val LampWall = Skin(Finish.DULL, Color(0xFF0B0C0E))
    val LampCover = Skin(Finish.HEADLIGHT, Color(0xFF0B0F14))
    val LampRing = Skin(Finish.HEADLIGHT, Color(0xFFFFFFFF))
    val Lens = Skin(Finish.HEADLIGHT, Color(0xFFFFF6E3))
    val RearLampDark = Skin(Finish.REAR_LIGHT, Color(0xFF3A0508))

    /** Between round rear lamps. */
    val RearLampPanel = Skin(Finish.GLASS, Color(0xFF3C4044))
    val ReversingLamp = Skin(Finish.GLASS, Color(0xFFB4BABF))
    val RearLampBright = Skin(Finish.REAR_LIGHT, Color(0xFFF0141C))
    val RightIndicator = Skin(Finish.RIGHT_INDICATOR, Color(0xFFFF8A00))
    val LeftIndicator = Skin(Finish.LEFT_INDICATOR, Color(0xFFFF8A00))
}
