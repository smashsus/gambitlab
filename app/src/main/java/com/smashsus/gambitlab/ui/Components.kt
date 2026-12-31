package com.smashsus.gambitlab.ui

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ColorScheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shadow
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.smashsus.gambitlab.core.BLACK
import com.smashsus.gambitlab.core.ChessState
import com.smashsus.gambitlab.core.FP_SIZE
import com.smashsus.gambitlab.core.FourPlayerState
import com.smashsus.gambitlab.core.Move
import com.smashsus.gambitlab.core.WHITE
import com.smashsus.gambitlab.core.colorOf
import com.smashsus.gambitlab.core.fpColorOf
import com.smashsus.gambitlab.core.fpCol
import com.smashsus.gambitlab.core.fpPlayable
import com.smashsus.gambitlab.core.fpRow
import com.smashsus.gambitlab.core.fpSq
import com.smashsus.gambitlab.core.fpTypeOf
import com.smashsus.gambitlab.core.typeOf
import kotlin.math.abs
import kotlin.math.max

data class BoardPalette(val name: String, val light: Color, val dark: Color, val highlight: Color)

val BoardPalettes = listOf(
    BoardPalette("Wood", Color(0xFFF0DAB6), Color(0xFFB68963), Color(0xFFF6E27A)),
    BoardPalette("Tournament", Color(0xFFEBECD0), Color(0xFF739552), Color(0xFFF6E27A)),
    BoardPalette("Ocean", Color(0xFFDCE8F2), Color(0xFF4E7EA3), Color(0xFFF6E27A)),
    BoardPalette("Slate", Color(0xFFC9D1DD), Color(0xFF5A6785), Color(0xFFF6E27A))
)

fun paletteFor(index: Int): BoardPalette = BoardPalettes[index.coerceIn(0, BoardPalettes.lastIndex)]

private val WHITE_GLYPHS = arrayOf("", "\u2659", "\u2658", "\u2657", "\u2656", "\u2655", "\u2654")
private val BLACK_GLYPHS = arrayOf("", "\u265F", "\u265E", "\u265D", "\u265C", "\u265B", "\u265A")
private val FP_GLYPHS = arrayOf("", "\u265F", "\u265E", "\u265D", "\u265C", "\u265B", "\u265A")
val FP_UI = listOf(
    Color(0xFFE8604C), Color(0xFF4C8DE8), Color(0xFFE8B93F), Color(0xFF4DB86B)
)

private fun DrawScope.drawStdSquare(cs: Float, sq: Int, flipped: Boolean, color: Color, inset: Float = 0f) {
    val r = sq / 8
    val c = sq % 8
    val vrow = if (!flipped) 7 - r else r
    val vcol = if (!flipped) c else 7 - c
    drawRect(
        color = color,
        topLeft = Offset(vcol * cs + inset, vrow * cs + inset),
        size = Size(cs - 2 * inset, cs - 2 * inset)
    )
}

private fun DrawScope.drawFpSquare(cs: Float, sq: Int, color: Color, inset: Float = 0f, stroke: Boolean = false) {
    val r = fpRow(sq)
    val c = fpCol(sq)
    val topLeft = Offset(c * cs + inset, r * cs + inset)
    val size = Size(cs - 2 * inset, cs - 2 * inset)
    if (stroke) drawRect(color = color, topLeft = topLeft, size = size, style = Stroke(width = cs * 0.09f))
    else drawRect(color = color, topLeft = topLeft, size = size)
}

/**
 * Interactive 8x8 board. Pieces are drawn as Unicode glyphs positioned over a Canvas board,
 * so squares stay crisp and the UI stays dependency-free.
 */
@Composable
fun StandardBoard(
    state: ChessState,
    modifier: Modifier = Modifier,
    selected: Int? = null,
    legalTargets: Set<Int> = emptySet(),
    lastMove: Move? = null,
    checkSquare: Int? = null,
    flipped: Boolean = false,
    blindfold: Boolean = false,
    palette: BoardPalette = BoardPalettes[0],
    onSquareTap: (Int) -> Unit = {}
) {
    val currentOnTap by rememberUpdatedState(onSquareTap)
    BoxWithConstraints(
        modifier = modifier
            .aspectRatio(1f)
            .clip(RoundedCornerShape(8.dp))
            .background(palette.dark)
            .pointerInput(flipped) {
                detectTapGestures { offset ->
                    val cell = size.width / 8f
                    if (cell <= 0f) return@detectTapGestures
                    val col = (offset.x / cell).toInt().coerceIn(0, 7)
                    val row = (offset.y / cell).toInt().coerceIn(0, 7)
                    val sq = if (!flipped) (7 - row) * 8 + col else row * 8 + (7 - col)
                    currentOnTap(sq)
                }
            }
    ) {
        val cell = maxWidth / 8
        val pieces = state.board
        val kingSq = if (checkSquare != null) checkSquare else -1
        Canvas(Modifier.matchParentSize()) {
            val cs = size.width / 8f
            for (r in 0..7) for (c in 0..7) {
                val isLight = (r + c) % 2 == 0
                drawRect(
                    color = if (isLight) palette.light else palette.dark,
                    topLeft = Offset(c * cs, r * cs),
                    size = Size(cs, cs)
                )
            }
            lastMove?.let { m ->
                drawStdSquare(cs, m.from, flipped, palette.highlight.copy(alpha = 0.42f))
                drawStdSquare(cs, m.to, flipped, palette.highlight.copy(alpha = 0.55f))
            }
            if (kingSq >= 0) drawStdSquare(cs, kingSq, flipped, Rose.copy(alpha = 0.7f))
            selected?.let { sq -> drawStdSquare(cs, sq, flipped, palette.highlight.copy(alpha = 0.8f)) }
            for (t in legalTargets) {
                val occupied = pieces.getOrNull(t)?.let { it != 0 } ?: false
                if (occupied) {
                    drawStdSquareStroke(cs, t, flipped, Color(0xFF10141A).copy(alpha = 0.65f), inset = cs * 0.06f)
                } else {
                    val r = t / 8
                    val c = t % 8
                    val vrow = if (!flipped) 7 - r else r
                    val vcol = if (!flipped) c else 7 - c
                    drawCircle(
                        color = Color(0xFF10141A).copy(alpha = 0.42f),
                        radius = cs * 0.15f,
                        center = Offset((vcol + 0.5f) * cs, (vrow + 0.5f) * cs)
                    )
                }
            }
        }
        if (!blindfold) {
            val density = LocalDensity.current
            val fontSize = with(density) { (cell * 0.80f).toSp() }
            for (sq in 0..63) {
                val p = pieces[sq]
                if (p == 0) continue
                val white = colorOf(p) == WHITE
                val glyph = if (white) WHITE_GLYPHS[typeOf(p)] else BLACK_GLYPHS[typeOf(p)]
                val color = if (white) Color(0xFFFCFBF7) else Color(0xFF1A1A1C)
                val shadowColor = if (white) Color(0xCC000000) else Color(0x66000000)
                val r = sq / 8
                val c = sq % 8
                val vrow = if (!flipped) 7 - r else r
                val vcol = if (!flipped) c else 7 - c
                Box(
                    modifier = Modifier
                        .offset(x = cell * vcol, y = cell * vrow)
                        .size(cell),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = glyph,
                        style = TextStyle(
                            fontSize = fontSize,
                            color = color,
                            fontWeight = FontWeight.Normal,
                            lineHeight = fontSize,
                            shadow = Shadow(color = shadowColor, offset = Offset(0f, 1.5f), blurRadius = 3f)
                        ),
                        maxLines = 1,
                        softWrap = false
                    )
                }
            }
        }
    }
}

private fun DrawScope.drawStdSquareStroke(cs: Float, sq: Int, flipped: Boolean, color: Color, inset: Float) {
    val r = sq / 8
    val c = sq % 8
    val vrow = if (!flipped) 7 - r else r
    val vcol = if (!flipped) c else 7 - c
    val tl = Offset(vcol * cs + inset, vrow * cs + inset)
    val sz = Size(cs - 2 * inset, cs - 2 * inset)
    drawRect(color = color, topLeft = tl, size = sz, style = Stroke(width = cs * 0.08f))
}

/** 14x14 four-player board with 3x3 cut corners. */
@Composable
fun FourPlayerBoard(
    state: FourPlayerState,
    modifier: Modifier = Modifier,
    selected: Int? = null,
    legalTargets: Set<Int> = emptySet(),
    onSquareTap: (Int) -> Unit = {}
) {
    val currentOnTap by rememberUpdatedState(onSquareTap)
    BoxWithConstraints(
        modifier = modifier
            .aspectRatio(1f)
            .clip(RoundedCornerShape(8.dp))
            .background(Color(0xFF120E0A))
            .pointerInput(Unit) {
                detectTapGestures { offset ->
                    val cell = size.width / FP_SIZE.toFloat()
                    if (cell <= 0f) return@detectTapGestures
                    val c = (offset.x / cell).toInt().coerceIn(0, FP_SIZE - 1)
                    val r = (offset.y / cell).toInt().coerceIn(0, FP_SIZE - 1)
                    if (fpPlayable(r, c)) currentOnTap(fpSq(r, c))
                }
            }
    ) {
        val cell = maxWidth / FP_SIZE
        val board = state.board
        Canvas(Modifier.matchParentSize()) {
            val cs = size.width / FP_SIZE.toFloat()
            val light = BoardPalettes[0].light
            val dark = BoardPalettes[0].dark
            for (r in 0 until FP_SIZE) for (c in 0 until FP_SIZE) {
                if (!fpPlayable(r, c)) continue
                val isLight = (r + c) % 2 == 0
                drawRect(
                    color = if (isLight) light else dark,
                    topLeft = Offset(c * cs, r * cs),
                    size = Size(cs, cs)
                )
            }
            state.lastMove?.let { m ->
                drawFpSquare(cs, m.from, Color(0xFFF6E27A).copy(alpha = 0.42f))
                drawFpSquare(cs, m.to, Color(0xFFF6E27A).copy(alpha = 0.55f))
            }
            for (color in 0..3) {
                if (!state.isActive(color)) continue
                if (state.isInCheck(color)) {
                    val k = state.kingSquare(color)
                    if (k >= 0) drawFpSquare(cs, k, Rose.copy(alpha = 0.7f))
                }
            }
            selected?.let { sq -> drawFpSquare(cs, sq, Color(0xFFF6E27A).copy(alpha = 0.8f)) }
            for (t in legalTargets) {
                val occupied = board.getOrNull(t)?.let { it != 0 } ?: false
                if (occupied) drawFpSquare(cs, t, Color(0xFF10141A).copy(alpha = 0.65f), inset = cs * 0.05f, stroke = true)
                else {
                    val r = fpRow(t)
                    val c = fpCol(t)
                    drawCircle(
                        color = Color(0xFF10141A).copy(alpha = 0.42f),
                        radius = cs * 0.17f,
                        center = Offset((c + 0.5f) * cs, (r + 0.5f) * cs)
                    )
                }
            }
        }
        val density = LocalDensity.current
        val fontSize = with(density) { (cell * 0.82f).toSp() }
        for (sq in 0 until FP_SIZE * FP_SIZE) {
            val p = board[sq]
            if (p == 0) continue
            val r = fpRow(sq)
            val c = fpCol(sq)
            val color = FP_UI[fpColorOf(p).coerceIn(0, 3)]
            Box(
                modifier = Modifier
                    .offset(x = cell * c, y = cell * r)
                    .size(cell),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = FP_GLYPHS[fpTypeOf(p)],
                    style = TextStyle(
                        fontSize = fontSize,
                        color = color,
                        fontWeight = FontWeight.Normal,
                        lineHeight = fontSize,
                        shadow = Shadow(color = Color(0xEE000000), offset = Offset(0f, 1.5f), blurRadius = 3f)
                    ),
                    maxLines = 1,
                    softWrap = false
                )
            }
        }
    }
}

// ---------- Shared UI pieces ----------

@Composable
fun SectionTitle(text: String, modifier: Modifier = Modifier, trailing: (@Composable () -> Unit)? = null) {
    Row(
        modifier = modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Text(
            text = text.uppercase(),
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
        if (trailing != null) trailing()
    }
}

@Composable
fun Pill(text: String, color: Color, modifier: Modifier = Modifier) {
    Box(
        modifier = modifier
            .clip(RoundedCornerShape(6.dp))
            .background(color.copy(alpha = 0.18f))
            .padding(horizontal = 7.dp, vertical = 3.dp)
    ) {
        Text(
            text = text,
            style = MaterialTheme.typography.labelSmall,
            color = color,
            maxLines = 1
        )
    }
}

@Composable
fun ChoiceChip(
    text: String,
    selected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    accent: Color = MaterialTheme.colorScheme.primary
) {
    val bg = if (selected) accent else MaterialTheme.colorScheme.surfaceContainerHigh
    val fg = when {
        selected && accent.luminance() > 0.42f -> Color(0xFF10141A)
        selected -> Color.White
        else -> MaterialTheme.colorScheme.onSurfaceVariant
    }
    Box(
        modifier = modifier
            .clip(RoundedCornerShape(50))
            .background(bg)
            .border(1.dp, if (selected) Color.Transparent else MaterialTheme.colorScheme.outlineVariant, RoundedCornerShape(50))
            .clickable(onClick = onClick)
            .padding(horizontal = 14.dp, vertical = 7.dp)
    ) {
        Text(text = text, style = MaterialTheme.typography.labelMedium, color = fg, maxLines = 1)
    }
}

@Composable
fun StatTile(
    label: String,
    value: String,
    modifier: Modifier = Modifier,
    accent: Color = MaterialTheme.colorScheme.primary,
    caption: String? = null
) {
    Card(
        modifier = modifier,
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerHigh),
        shape = RoundedCornerShape(16.dp),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
    ) {
        Column(Modifier.padding(horizontal = 12.dp, vertical = 10.dp)) {
            Text(
                text = label.uppercase(),
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 1
            )
            Spacer(Modifier.height(4.dp))
            Text(
                text = value,
                style = MaterialTheme.typography.headlineSmall,
                color = accent,
                maxLines = 1
            )
            if (caption != null) {
                Spacer(Modifier.height(2.dp))
                Text(
                    text = caption,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1
                )
            }
        }
    }
}

fun classificationColor(cls: String, @Suppress("UNUSED_PARAMETER") scheme: ColorScheme): Color = when (cls) {
    "best" -> BestGreen
    "excellent" -> ExcellentGreen
    "good" -> GoodGrey
    "inaccuracy" -> InaccuracyYellow
    "mistake" -> MistakeOrange
    "blunder" -> BlunderRed
    "book" -> BookBrown
    else -> GoodGrey
}

fun classificationLabel(cls: String): String = when (cls) {
    "best" -> "Best"
    "excellent" -> "Excellent"
    "good" -> "Good"
    "inaccuracy" -> "Inaccuracy"
    "mistake" -> "Mistake"
    "blunder" -> "Blunder"
    else -> cls
}

/** Evaluation graph from the white point of view. Positive = white better. */
@Composable
fun EvalGraph(values: List<Int>, modifier: Modifier = Modifier) {
    val lineColor = BlueBright
    val positive = Blue
    val negative = Rose
    val grid = MaterialTheme.colorScheme.onSurfaceVariant
    Canvas(modifier = modifier) {
        val w = size.width
        val h = size.height
        if (w <= 0f || h <= 0f) return@Canvas
        val mid = h / 2f
        drawLine(grid.copy(alpha = 0.35f), Offset(0f, mid), Offset(w, mid), strokeWidth = 1.5f)
        if (values.size < 2) {
            drawLine(grid.copy(alpha = 0.5f), Offset(0f, mid), Offset(w, mid), strokeWidth = 2f, cap = StrokeCap.Round)
            return@Canvas
        }
        val n = values.size - 1
        val barW = w / n
        for (i in 0..n) {
            val v = values[i].coerceIn(-800, 800) / 800f
            val x = i * barW
            val bh = abs(v) * (h / 2f - 4f)
            if (v >= 0) {
                drawRect(positive.copy(alpha = 0.42f), Offset(x, mid - bh), Size(max(1.2f, barW), bh))
            } else {
                drawRect(negative.copy(alpha = 0.38f), Offset(x, mid), Size(max(1.2f, barW), bh))
            }
        }
        var prev = Offset(0f, mid)
        for (i in 0..n) {
            val v = values[i].coerceIn(-800, 800) / 800f
            val cur = Offset(i * barW, mid - v * (h / 2f - 4f))
            if (i > 0) drawLine(lineColor, prev, cur, strokeWidth = 2.2f, cap = StrokeCap.Round)
            prev = cur
        }
    }
}

/** Circular accuracy gauge. */
@Composable
fun AccuracyGauge(
    value: Double,
    label: String,
    color: Color,
    modifier: Modifier = Modifier
) {
    val track = MaterialTheme.colorScheme.outlineVariant
    Box(modifier = modifier, contentAlignment = Alignment.Center) {
        Canvas(Modifier.fillMaxSize()) {
            val stroke = size.minDimension * 0.09f
            val inset = stroke / 2f
            val arcSize = Size(size.width - stroke, size.height - stroke)
            drawArc(track, 0f, 360f, false, Offset(inset, inset), arcSize, style = Stroke(stroke, cap = StrokeCap.Round))
            val sweep = (value.coerceIn(0.0, 100.0) / 100.0 * 360.0).toFloat()
            drawArc(color, -90f, sweep, false, Offset(inset, inset), arcSize, style = Stroke(stroke, cap = StrokeCap.Round))
        }
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            Text(
                text = "${value.toInt()}%",
                style = MaterialTheme.typography.titleLarge,
                color = MaterialTheme.colorScheme.onSurface
            )
            Text(
                text = label,
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
}

@Composable
fun LabeledBar(
    label: String,
    fraction: Double,
    color: Color,
    modifier: Modifier = Modifier,
    trailing: String = ""
) {
    Column(modifier = modifier.fillMaxWidth()) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Text(
                text = label,
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurface,
                maxLines = 1,
                modifier = Modifier.weight(1f)
            )
            if (trailing.isNotBlank()) {
                Text(
                    text = trailing,
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }
        Spacer(Modifier.height(4.dp))
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(7.dp)
                .clip(RoundedCornerShape(50))
                .background(MaterialTheme.colorScheme.outlineVariant)
        ) {
            Box(
                modifier = Modifier
                    .fillMaxWidth((fraction.coerceIn(0.0, 1.0).toFloat()))
                    .height(7.dp)
                    .clip(RoundedCornerShape(50))
                    .background(color)
            )
        }
    }
}

@Composable
fun WdlBar(wins: Int, draws: Int, losses: Int, modifier: Modifier = Modifier) {
    val total = max(1, wins + draws + losses)
    Row(
        modifier = modifier
            .fillMaxWidth()
            .height(8.dp)
            .clip(RoundedCornerShape(50))
    ) {
        if (wins > 0) Box(Modifier.weight(wins.toFloat() / total).fillMaxSize().background(Mint))
        if (draws > 0) Box(Modifier.weight(draws.toFloat() / total).fillMaxSize().background(Sky))
        if (losses > 0) Box(Modifier.weight(losses.toFloat() / total).fillMaxSize().background(Rose))
    }
}

/** Dark rounded panel with a hairline border — the standard card of the app. */
@Composable
fun InfoCard(modifier: Modifier = Modifier, content: @Composable () -> Unit) {
    Card(
        modifier = modifier.fillMaxWidth(),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerHigh),
        shape = RoundedCornerShape(18.dp),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
    ) {
        Column(Modifier.padding(14.dp)) { content() }
    }
}

@Composable
fun AccentCard(
    modifier: Modifier = Modifier,
    accent: Color = MaterialTheme.colorScheme.primary,
    content: @Composable () -> Unit
) {
    Card(
        modifier = modifier.fillMaxWidth(),
        colors = CardDefaults.cardColors(containerColor = accent.copy(alpha = 0.12f)),
        shape = RoundedCornerShape(18.dp),
        border = BorderStroke(1.dp, accent.copy(alpha = 0.38f))
    ) {
        Column(Modifier.padding(14.dp)) { content() }
    }
}
