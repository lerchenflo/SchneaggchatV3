package org.lerchenflo.schneaggchatv3mp.games.presentation.drawing

import org.lerchenflo.schneaggchatv3mp.games.domain.drawing.Drawing
import org.lerchenflo.schneaggchatv3mp.games.domain.drawing.DrawingElement
import org.lerchenflo.schneaggchatv3mp.games.domain.drawing.DrawingKind

/** A house in the sun. */
internal val previewDrawing = Drawing(
    paper = 8,
    elements = listOf(
        DrawingElement(id = 1, kind = DrawingKind.RECT, color = 7, width = 6, isFilled = true, points = listOf(0, 560, 1000, 750)),
        DrawingElement(id = 2, kind = DrawingKind.OVAL, color = 6, width = 6, isFilled = true, points = listOf(780, 60, 930, 210)),
        DrawingElement(id = 3, kind = DrawingKind.RECT, color = 5, width = 6, isFilled = true, points = listOf(300, 340, 620, 620)),
        DrawingElement(id = 4, kind = DrawingKind.PEN, color = 4, width = 24, points = listOf(280, 340, 460, 180, 640, 340)),
        DrawingElement(id = 5, kind = DrawingKind.RECT, color = 3, width = 12, points = listOf(420, 470, 500, 620)),
        DrawingElement(id = 6, kind = DrawingKind.PEN, color = 1, width = 24, points = listOf(120, 160, 160, 120, 210, 150, 260, 120, 300, 170)),
        DrawingElement(id = 7, kind = DrawingKind.LINE, color = 0, width = 12, points = listOf(720, 640, 720, 480)),
    ),
)
