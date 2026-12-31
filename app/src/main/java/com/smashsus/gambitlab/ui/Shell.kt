package com.smashsus.gambitlab.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ArrowBack
import androidx.compose.material.icons.filled.BarChart
import androidx.compose.material.icons.filled.ChevronLeft
import androidx.compose.material.icons.filled.ChevronRight
import androidx.compose.material.icons.filled.Dashboard
import androidx.compose.material.icons.filled.Extension
import androidx.compose.material.icons.filled.FlipCameraAndroid
import androidx.compose.material.icons.filled.Folder
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.Menu
import androidx.compose.material.icons.filled.MenuBook
import androidx.compose.material.icons.filled.MoreVert
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.SportsEsports
import androidx.compose.material.icons.filled.Widgets
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.smashsus.gambitlab.data.AppState
import java.util.Random

/** Warm wood-plank backdrop with subtle grain, original and fully procedural. */
fun Modifier.woodBackground(light: Boolean = false): Modifier = drawBehind {
    val w = size.width
    val h = size.height
    if (w <= 0f || h <= 0f) return@drawBehind
    if (light) {
        drawRect(Brush.verticalGradient(listOf(Color(0xFFF7EFE2), Color(0xFFEFE3D0), Color(0xFFE6D6BF))))
    } else {
        drawRect(Brush.verticalGradient(listOf(WoodMid, Color(0xFF1B140E), WoodDeep)))
    }
    val plankH = 128.dp.toPx()
    val rnd = Random(41)
    val seam = if (light) Color(0x223A2A18) else Color(0x77000000)
    val seamHi = if (light) Color(0x66FFFFFF) else Color(0x1AFFFFFF)
    var y = 0f
    while (y < h) {
        drawLine(seam, Offset(0f, y), Offset(w, y), strokeWidth = 2f)
        drawLine(seamHi, Offset(0f, y + 2.5f), Offset(w, y + 2.5f), strokeWidth = 1f)
        y += plankH
    }
    val grain = if (light) Color(0xFF7A5C3A) else Color(0xFFD9B48A)
    for (i in 0 until 360) {
        val sy = rnd.nextFloat() * h
        val sx = rnd.nextFloat() * w
        val len = (0.08f + rnd.nextFloat() * 0.34f) * w
        val alpha = if (light) 0.04f + rnd.nextFloat() * 0.05f else 0.025f + rnd.nextFloat() * 0.05f
        val bend = 7.dp.toPx() * kotlin.math.sin(sy / plankH * 8f)
        val path = androidx.compose.ui.graphics.Path().apply {
            moveTo(sx - len, sy)
            cubicTo(sx - len / 2, sy + bend, sx, sy - bend, sx + len, sy)
        }
        drawPath(path, grain.copy(alpha = alpha * 0.65f),
            style = androidx.compose.ui.graphics.drawscope.Stroke(1f + rnd.nextFloat() * 2f))
    }
    drawRect(
        Brush.radialGradient(
            colors = listOf(Color.Transparent, if (light) Color(0x22000000) else Color(0x66000000)),
            center = Offset(w / 2f, h * 0.42f),
            radius = maxOf(w, h) * 0.78f
        )
    )
}

/** Compact top bar used on every non-board screen. */
@Composable
fun ChessisTopBar(
    title: String,
    subtitle: String? = null,
    onBack: (() -> Unit)? = null,
    actions: @Composable RowScope.() -> Unit = {}
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .heightIn(min = 54.dp)
            .padding(start = 4.dp, end = 8.dp, top = 4.dp, bottom = 2.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        if (onBack != null) {
            androidx.compose.material3.IconButton(onClick = onBack) {
                Icon(
                    Icons.Default.ArrowBack,
                    contentDescription = "Back",
                    tint = MaterialTheme.colorScheme.onBackground
                )
            }
        } else {
            Spacer(Modifier.width(12.dp))
        }
        Column(Modifier.weight(1f)) {
            Text(
                title,
                style = MaterialTheme.typography.titleLarge,
                color = MaterialTheme.colorScheme.onBackground,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            if (subtitle != null) {
                Text(
                    subtitle,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }
        actions()
    }
}

/** Primary blue pill button. */
@Composable
fun PillButton(
    text: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    icon: ImageVector? = null
) {
    Button(
        onClick = onClick,
        enabled = enabled,
        modifier = modifier.heightIn(min = 40.dp),
        shape = RoundedCornerShape(50),
        contentPadding = androidx.compose.foundation.layout.PaddingValues(horizontal = 18.dp, vertical = 8.dp),
        colors = ButtonDefaults.buttonColors(
            containerColor = MaterialTheme.colorScheme.primary,
            contentColor = MaterialTheme.colorScheme.onPrimary,
            disabledContainerColor = MaterialTheme.colorScheme.surfaceContainerHigh,
            disabledContentColor = MaterialTheme.colorScheme.onSurfaceVariant
        )
    ) {
        if (icon != null) {
            Icon(icon, contentDescription = null, modifier = Modifier.size(17.dp))
            Spacer(Modifier.width(6.dp))
        }
        Text(text, style = MaterialTheme.typography.labelLarge, maxLines = 1)
    }
}

/** Dark tonal pill button with a hairline border. */
@Composable
fun TonalPill(
    text: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    icon: ImageVector? = null,
    tint: Color = MaterialTheme.colorScheme.onSurface
) {
    val bg = MaterialTheme.colorScheme.surfaceContainerHigh
    Row(
        modifier = modifier
            .heightIn(min = 38.dp)
            .clip(RoundedCornerShape(50))
            .background(if (enabled) bg else bg.copy(alpha = 0.5f))
            .border(1.dp, Hairline, RoundedCornerShape(50))
            .clickable(enabled = enabled, onClick = onClick)
            .padding(horizontal = 14.dp, vertical = 8.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.Center
    ) {
        if (icon != null) {
            Icon(icon, contentDescription = null, tint = if (enabled) tint else tint.copy(alpha = 0.4f), modifier = Modifier.size(16.dp))
            Spacer(Modifier.width(6.dp))
        }
        Text(
            text,
            style = MaterialTheme.typography.labelLarge,
            color = if (enabled) tint else tint.copy(alpha = 0.4f),
            maxLines = 1
        )
    }
}

@Composable
private fun RowScope.BoardBarButton(
    icon: ImageVector,
    label: String,
    onClick: () -> Unit,
    enabled: Boolean = true,
    tint: Color
) {
    Box(
        modifier = (if (icon == Icons.Default.Menu || icon == Icons.Default.MoreVert) Modifier.width(48.dp) else Modifier.weight(1f))
            .height(56.dp)
            .clickable(enabled = enabled, onClick = onClick),
        contentAlignment = Alignment.Center
    ) {
        Icon(
            icon,
            contentDescription = label,
            tint = if (enabled) tint else tint.copy(alpha = 0.28f),
            modifier = Modifier.size(26.dp)
        )
    }
}

/** Translucent action bar pinned to the bottom of the analysis board. */
@Composable
fun BoardBottomBar(
    onMenu: () -> Unit,
    onFlip: () -> Unit,
    onPrev: () -> Unit,
    onNext: () -> Unit,
    onMore: () -> Unit,
    prevEnabled: Boolean,
    nextEnabled: Boolean,
    light: Boolean
) {
    val fg = if (light) Color(0xFF2A2621) else Color(0xFFF4F1EC)
    val top = if (light) Color(0xE6F3EBDC) else Color(0x30000000)
    val bottom = if (light) Color(0xFFEADDC8) else Color(0x59000000)
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .background(Brush.verticalGradient(listOf(top, bottom)))
            .drawBehind {
                drawLine(if (light) Color(0x1A000000) else Color(0x26FFFFFF), Offset(0f, 0f), Offset(size.width, 0f), strokeWidth = 1.dp.toPx())
            }
            .navigationBarsPadding()
            .padding(horizontal = 10.dp)
            .height(56.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        BoardBarButton(Icons.Default.Menu, "Open menu", onMenu, tint = fg)
        BoardBarButton(Icons.Default.FlipCameraAndroid, "Flip board", onFlip, tint = fg)
        Spacer(Modifier.width(4.dp))
        BoardBarButton(Icons.Default.ChevronLeft, "Previous move", onPrev, enabled = prevEnabled, tint = fg)
        BoardBarButton(Icons.Default.ChevronRight, "Next move", onNext, enabled = nextEnabled, tint = fg)
        Spacer(Modifier.width(4.dp))
        BoardBarButton(Icons.Default.MoreVert, "More options", onMore, tint = fg)
    }
}

data class DrawerEntry(val key: String, val title: String, val subtitle: String, val icon: ImageVector)

val DRAWER_TOOLS = listOf(
    DrawerEntry("board", "Analysis Board", "Play moves and analyze positions", Icons.Default.Dashboard),
    DrawerEntry("play", "Play Chess", "8 free bots · 500 to 2300", Icons.Default.SportsEsports),
    DrawerEntry("analyze", "Analyze Game", "Import and deep-analyze games", Icons.Default.Search),
    DrawerEntry("library", "Games Archive", "Your games, reports and bulk analysis", Icons.Default.Folder),
    DrawerEntry("openings", "Openings", "90 lines and classic traps", Icons.Default.MenuBook),
    DrawerEntry("puzzles", "Puzzles", "Tactics training with streaks", Icons.Default.Extension),
    DrawerEntry("stats", "Statistics", "Results, accuracy and openings", Icons.Default.BarChart),
    DrawerEntry("fourplayer", "4-Player Quadra", "14×14 free-for-all variant", Icons.Default.Widgets)
)

val DRAWER_APP = listOf(
    DrawerEntry("settings", "Settings", "Profile, engine, board and data", Icons.Default.Settings),
    DrawerEntry("about", "About", "Version, license and credits", Icons.Default.Info)
)

@Composable
private fun DrawerGroupLabel(text: String) {
    Text(
        text.uppercase(),
        style = MaterialTheme.typography.labelSmall,
        color = CreamDim.copy(alpha = 0.7f),
        modifier = Modifier.padding(start = 12.dp, top = 10.dp, bottom = 4.dp)
    )
}

@Composable
private fun DrawerRow(entry: DrawerEntry, selected: Boolean, onClick: () -> Unit) {
    val tint = if (selected) BlueBright else Cream
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 2.dp)
            .clip(RoundedCornerShape(12.dp))
            .background(if (selected) Color(0x99182C49) else Color.Transparent)
            .clickable(onClick = onClick)
            .padding(horizontal = 12.dp, vertical = 9.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Icon(entry.icon, contentDescription = null, tint = tint, modifier = Modifier.size(22.dp))
        Spacer(Modifier.width(14.dp))
        Column(Modifier.weight(1f)) {
            Text(entry.title, style = MaterialTheme.typography.titleSmall, color = tint, maxLines = 1)
            Text(
                entry.subtitle,
                style = MaterialTheme.typography.bodySmall,
                color = CreamDim.copy(alpha = 0.8f),
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
        if (selected) Box(Modifier.size(6.dp).clip(CircleShape).background(Blue))
    }
}

/** Slide-out navigation drawer with the wood header and tool list. */
@Composable
fun GambitDrawer(
    current: String,
    state: AppState,
    onSelect: (String) -> Unit
) {
    val p = state.progress
    Column(
        modifier = Modifier
            .fillMaxSize()
            .woodBackground()
            .statusBarsPadding()
            .navigationBarsPadding()
    ) {
        Column(Modifier.fillMaxWidth().heightIn(min = 120.dp).background(Color(0x33000000)).padding(16.dp),
            horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.Center) {
            androidx.compose.foundation.Canvas(Modifier.size(44.dp)) {
                drawCircle(Blue)
                drawPiece(2, true, size.width * 0.08f, size.height * 0.08f, size.width * 0.84f)
            }
            Spacer(Modifier.height(8.dp))
            Text("GambitLab", style = MaterialTheme.typography.titleMedium, color = Cream)
            if (p.running) Row(verticalAlignment = Alignment.CenterVertically) {
                Box(
                    Modifier
                        .size(7.dp)
                        .clip(CircleShape)
                        .background(Blue)
                )
                Spacer(Modifier.width(7.dp))
                Text(
                    "Analyzing in background · ${p.done}/${p.total} done",
                    style = MaterialTheme.typography.labelSmall,
                    color = Blue
                )
            }
        }
        HorizontalDivider(color = Hairline)
        Column(
            modifier = Modifier
                .weight(1f)
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 10.dp, vertical = 4.dp)
        ) {
            DRAWER_TOOLS.forEach { entry ->
                DrawerRow(entry, selected = current == entry.key, onClick = { onSelect(entry.key) })
            }
            DrawerGroupLabel("App")
            DRAWER_APP.forEach { entry ->
                DrawerRow(entry, selected = current == entry.key, onClick = { onSelect(entry.key) })
            }
        }
    }
}
