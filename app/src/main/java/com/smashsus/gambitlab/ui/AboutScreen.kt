package com.smashsus.gambitlab.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp

@Composable
fun AboutScreen() {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 16.dp)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(top = 8.dp, bottom = 14.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(
                modifier = Modifier
                    .size(56.dp)
                    .clip(RoundedCornerShape(16.dp))
                    .background(Brush.linearGradient(listOf(Blue, BlueDeep))),
                contentAlignment = Alignment.Center
            ) {
                Text("G", style = MaterialTheme.typography.headlineMedium, color = Color.White, fontWeight = FontWeight.ExtraBold)
            }
            Spacer(Modifier.size(14.dp))
            Column {
                Text("GambitLab", style = MaterialTheme.typography.headlineMedium, color = MaterialTheme.colorScheme.onBackground)
                Text("Version 1.3.0 · GNU GPL-3.0", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
        }

        InfoCard {
            Text("Free forever", style = MaterialTheme.typography.titleMedium)
            Spacer(Modifier.height(6.dp))
            Text(
                "Every feature is unlocked for everyone. There is no pro tier, no subscription, no ads and no tracking. The whole app is open source under GPL-3.0.",
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
        Spacer(Modifier.height(12.dp))

        InfoCard {
            Text("What's inside", style = MaterialTheme.typography.titleSmall)
            Spacer(Modifier.height(8.dp))
            val items = listOf(
                "Analysis board with a live engine line, score bar, move strip and blindfold toggle",
                "Background analysis queue that keeps working while you use your phone",
                "Deep game reports: accuracy, ACPL, move verdicts, eval graph, phase scores, key moments",
                "Chess.com and Lichess account import plus multi-game PGN paste, with bulk analysis",
                "8 sparring bots (500–2300), 10 tactics puzzles, 90 opening lines and opening traps",
                "4-Player Quadra — a 14×14 corner-cut free-for-all with pass-and-play or CPUs",
                "Explicit statistics: by color, time class, opening, accuracy trends and recent form"
            )
            items.forEach { line ->
                Row(Modifier.padding(vertical = 3.dp)) {
                    Text("•", color = Blue, style = MaterialTheme.typography.bodyMedium)
                    Spacer(Modifier.size(8.dp))
                    Text(line, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
            }
        }
        Spacer(Modifier.height(12.dp))

        InfoCard {
            Text("Engine & credits", style = MaterialTheme.typography.titleSmall)
            Spacer(Modifier.height(6.dp))
            Text(
                "The engine is a pure-Kotlin alpha-beta search (iterative deepening, quiescence, transposition table, killer/history ordering) written for GambitLab. No native libraries and no paid components. Chess.com and Lichess games are fetched through their public APIs. Icons come from Material Symbols.",
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
        Spacer(Modifier.height(12.dp))

        InfoCard {
            Text("Privacy", style = MaterialTheme.typography.titleSmall)
            Spacer(Modifier.height(6.dp))
            Text(
                "Games, reports, settings and puzzle progress are stored only in GambitLab's private app storage. Nothing is uploaded. Network access is used solely for public game imports you request.",
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
        Spacer(Modifier.height(12.dp))

        InfoCard {
            Text("Source", style = MaterialTheme.typography.titleSmall)
            Spacer(Modifier.height(6.dp))
            Text(
                "github.com/smashsus/gambitlab",
                style = MaterialTheme.typography.bodyMedium,
                color = Blue,
                fontWeight = FontWeight.SemiBold
            )
            Spacer(Modifier.height(4.dp))
            Text(
                "Clean-room implementation. Not affiliated with or derived from any proprietary chess app.",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
        Spacer(Modifier.height(32.dp))
    }
}
