package com.smashsus.gambitlab.ui

import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.withTransform
import androidx.compose.ui.graphics.vector.PathParser

// Original 48-unit silhouettes. Detail strokes reverse on dark pieces.
private class Figure(outline: String, detail: String) {
    val body = PathParser().parsePathString(outline).toPath()
    val lines = PathParser().parsePathString(detail).toPath()
}

private val figures = listOf(
    Figure("M10 42 Q10 36 15 34 Q15 28 20 23 C12 18 16 9 24 9 C32 9 36 18 28 23 Q33 28 33 34 Q38 36 38 42 Z",
        "M15 35 Q24 33 33 35"),
    Figure("M6 42 L8 37 C9 30 23 27 23 18 L17 25 L12 27 L9 31 Q4 31 4 25 L13 11 L12 5 L18 8 L23 4 L23 8 C37 9 42 21 41 37 L43 42 Z",
        "M9 37 H40 M26 12 Q36 16 36 32 M15 16 L17 15 M8 26 L9 25"),
    Figure("M6 42 Q9 37 16 35 L15 31 L18 29 C7 22 19 14 23 10 C18 6 22 3 24 3 C27 3 30 6 25 10 C29 14 41 22 30 29 L33 31 L32 35 Q39 37 42 42 Z",
        "M18 29 H30 M16 34 H32 M24 17 V25 M20 21 H28"),
    Figure("M7 42 V37 L11 35 V32 L14 30 V19 L9 15 V6 H16 V11 H21 V6 H27 V11 H32 V6 H39 V15 L34 19 V30 L37 32 V35 L41 37 V42 Z",
        "M10 15 H38 M14 19 H34 M14 30 H34 M11 35 H37"),
    Figure("M8 42 L10 37 L11 33 L9 30 L4 14 Q0 11 4 9 Q8 8 7 13 L15 23 L13 10 Q9 7 13 5 Q18 4 16 10 L21 22 L23 8 Q19 3 24 2 Q29 3 25 8 L27 22 L32 10 Q30 4 35 5 Q39 7 35 10 L33 23 L41 13 Q40 8 44 9 Q48 11 44 14 L39 30 L37 33 L38 37 L40 42 Z",
        "M10 29 Q24 24 38 29 M11 33 Q24 29 37 33 M10 37 Q24 34 38 37"),
    Figure("M9 42 L11 36 L10 32 C-4 14 14 9 20 19 L18 14 L23 11 V8 H19 V5 H23 V2 H25 V5 H29 V8 H25 V11 L30 14 L28 19 C34 9 52 14 38 32 L37 36 L39 42 Q24 45 9 42 Z",
        "M20 19 L24 28 L28 19 M10 32 Q24 26 38 32 M11 36 Q24 31 37 36 M10 40 Q24 35 38 40")
)

internal fun DrawScope.drawPiece(type: Int, white: Boolean, x: Float, y: Float, cell: Float, team: Color? = null) {
    val figure = figures[type - 1]
    val ink = Color(0xFF171517)
    val ivory = Color(0xFFFFFCF4)
    withTransform({
        translate(x, y)
        scale(cell / 48f, cell / 48f, Offset.Zero)
    }) {
        drawPath(figure.body, team ?: if (white) ivory else ink)
        drawPath(figure.body, ink, style = Stroke(if (team == null) 1.8f else 2.4f, join = StrokeJoin.Round))
        drawPath(figure.lines, if (white) ink else ivory, style = Stroke(1.55f, cap = StrokeCap.Round))
    }
}
