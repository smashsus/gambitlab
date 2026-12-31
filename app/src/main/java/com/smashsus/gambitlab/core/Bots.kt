package com.smashsus.gambitlab.core

import kotlin.random.Random

data class BotProfile(
    val id: String,
    val name: String,
    val title: String,
    val rating: Int,
    val style: String,
    val blurb: String,
    val depth: Int,
    val timeMs: Long,
    val randomChance: Double,  // plays a completely random legal move
    val blunderChance: Double, // picks a non-best legal move
    val accent: Long            // ARGB color hint for the UI
)

/** Free built-in sparring partners. No paid tiers, no locked bots. */
object BotRoster {
    val bots: List<BotProfile> = listOf(
        BotProfile("pip", "Pip", "Beginner", 500, "Playful", "Moves almost at random. Great for learning how pieces move.", 1, 60, 0.80, 0.30, 0xFF7BD88F),
        BotProfile("nils", "Nils", "Beginner", 800, "Solid", "Knows basic captures but still misses forks.", 1, 100, 0.40, 0.25, 0xFF6FC3DF),
        BotProfile("luna", "Luna", "Club", 1100, "Tactical", "Looks one move ahead and punishes hanging pieces.", 2, 150, 0.15, 0.18, 0xFFB48CE8),
        BotProfile("theo", "Theo", "Club", 1400, "Positional", "Develops pieces, avoids obvious blunders, grinds small edges.", 3, 250, 0.05, 0.10, 0xFFF2B263),
        BotProfile("mara", "Mara", "Intermediate", 1650, "Aggressive", "Hunts attacking chances and sacrifices when the king is weak.", 4, 350, 0.03, 0.06, 0xFFEF7C7C),
        BotProfile("idris", "Idris", "Intermediate", 1900, "Balanced", "A steady all-rounder with a reliable tactical eye.", 5, 450, 0.01, 0.03, 0xFF8FB4FF),
        BotProfile("nadia", "Nadia", "Advanced", 2100, "Tactical", "Calculates deeper lines and punishes inaccuracies.", 6, 700, 0.0, 0.015, 0xFFF58FD0),
        BotProfile("sensei", "Sensei", "Master", 2300, "Deep", "The deepest search in the app. Bring your best game.", 8, 1100, 0.0, 0.0, 0xFFE8D06B)
    )

    fun byId(id: String): BotProfile = bots.firstOrNull { it.id == id } ?: bots.first()

    data class BotMove(val move: Move, val result: Engine.Result?, val elapsedMs: Long)

    fun pickMove(
        state: ChessState,
        bot: BotProfile,
        engine: Engine,
        rng: Random = Random.Default
    ): BotMove {
        val start = System.currentTimeMillis()
        val legal = state.legalMoves()
        if (legal.isEmpty()) return BotMove(legal.firstOrNull() ?: Move(0, 0), null, 0)
        if (bot.randomChance > 0 && rng.nextDouble() < bot.randomChance) {
            return BotMove(legal[rng.nextInt(legal.size)], null, System.currentTimeMillis() - start)
        }
        val res = engine.search(state, Engine.Limits(maxDepth = bot.depth, timeMs = bot.timeMs))
        var chosen = res.bestMove ?: legal[0]
        if (bot.blunderChance > 0 && rng.nextDouble() < bot.blunderChance) {
            val alts = legal.filter { it != chosen }
            if (alts.isNotEmpty()) chosen = alts[rng.nextInt(alts.size)]
        }
        return BotMove(chosen, res, System.currentTimeMillis() - start)
    }
}
