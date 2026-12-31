# GambitLab

**Free, open-source chess improvement lab for Android.** Every feature is unlocked for everyone — no ads, no accounts, no paywalls, no tracking.

GambitLab is a clean-room Kotlin + Jetpack Compose app with a pure-Kotlin chess engine. The home screen is a full analysis board in the style of Chessis: wood backdrop, opening name, move strip, live engine line and a bottom action bar (menu · flip · prev · next · more); a slide-out drawer switches between the tools. It imports your public Chess.com/Lichess games (or pasted PGN), analyzes them in the background with WorkManager, and turns them into deep reports and an explicit statistics dashboard. It also ships sparring bots, blindfold mode, tactics puzzles, an opening explorer with traps, and a 4-player chess variant — all free, with no pro tier.

## Install

Download the latest APK from the [releases page](https://github.com/smassus/gambitlab/releases). Requires Android 8.0+ (API 26). Builds are produced by GitHub Actions — nothing is compiled on your device.

## Features

- **Analysis Board (home)** — play moves freely on the board with a live engine line, score bar with win probability, opening detection, move strip you can step through, blindfold toggle, and the bottom bar (drawer menu, flip, previous/next move, more). The "more" sheet collects imports, openings, puzzles, statistics, Quadra, reset and settings.
- **Drawer navigation** — Analysis Board, Play Chess, Analyze Game, Games Archive, Openings, Puzzles, Statistics, 4-Player Quadra, Settings, About. Same tool set as Chessis, with the Pro entry replaced by "Free forever".
- **Background analysis queue** — queue one or many games; a `WorkManager` `CoroutineWorker` analyzes them in the background with a time budget and resumes where it left off. A notification fires when reports are ready.
- **Deep game report** — per-move accuracy, centipawn loss, best/excellent/good/inaccuracy/mistake/blunder counts, phase accuracy (opening/middlegame/endgame), evaluation graph, key moments, and a move list you can step through on the board.
- **Multi-game analysis** — select many games in the library and analyze them in one go; reports are stored per game.
- **Chess.com import** — enter a username, pick how many months back, and import standard games via the public Chess.com API. Variants/Chess960 are skipped gracefully.
- **Lichess import** — enter a username and max games (20/50/100) to pull public standard games from the Lichess export API.
- **PGN import** — paste one or more PGN games; duplicates are skipped by id.
- **Play** — 8 bots rated 500–2300 with distinct styles, undo, promotion picker, blindfold mode (toggle anytime), and optional "blindfold by default".
- **4-Player Quadra** — 14×14 corner-cut board (160 playable squares), Red → Blue → Yellow → Green clockwise, standard 16-piece armies, clockwise pawns with double-step and automatic queen promotion, elimination on checkmate/stalemate, last player standing wins. Pass-and-play or vs three greedy CPUs (you are Red).
- **Train** — 10 validated tactics puzzles with retry/reveal and streak tracking; opening explorer with 90 lines (step through any line on the board); classic opening traps.
- **Statistics** — explicit dashboard: score, W/D/L and percentages, by color, by time class, by opening, accuracy and ACPL averages, blunder/mistake/inaccuracy counts per game, best and toughest game, rating history chart, recent form.
- **Settings** — username (for stats attribution), engine strength per position (Fast 120 ms → Maximum 1200 ms), dark/light theme, four board palettes, blindfold default, auto-analyze on import, clear data.

## 4-Player Quadra rules

- Board is 14×14 with the four 3×3 corners removed → 160 playable squares.
- Armies clockwise: Red (top), Blue (right), Yellow (bottom), Green (left); turn order follows the same rotation.
- Each army has the standard 16 pieces. No castling, no en passant.
- Pawns advance clockwise: Red moves down, Blue moves left, Yellow moves up, Green moves right. They capture diagonally forward, may move two squares from their starting line, and auto-promote to a queen on their 8th rank.
- A player with no legal move when their turn arrives (checkmate or stalemate) is eliminated and all their pieces leave the board. Eliminated players are skipped.
- Last player standing wins. Kings may be captured — protect yours.

## How it works

- **Engine** (`core/Engine.kt`): pure-Kotlin alpha-beta negamax with iterative deepening, quiescence search, transposition table, killer/history move ordering, piece-square evaluation and mate scores. No native libraries.
- **Rules** (`core/Chess.kt`): full standard chess — castling, en passant, promotion, FEN, SAN, repetition/insufficient-material detection, verified with perft (start position to depth 4 and Kiwipete to depth 3 in unit tests).
- **Analysis** (`core/Analysis.kt`): runs the engine over every position, converts scores to win-percent accuracy, classifies each move by centipawn loss, builds the eval graph and phase accuracy, and detects key moments.
- **Storage** (`data/GameStore.kt`): JSON files in the app's private storage (`games.json`, `reports.json`, `settings.json`, `queue.json`, `puzzles.json`); exposed as a `StateFlow`. Nothing leaves the device except read-only Chess.com API requests.
- **Background work** (`work/AnalysisWorker.kt`): unique `OneTimeWorkRequest` under WorkManager, 8-minute budget per run with linear backoff retry.
- **UI** (`ui/`): Compose Material 3 with a warm procedural wood backdrop, charcoal panels, blue `#58A6FF` accent and cream text (plus a light parchment theme). `Shell.kt` holds the wood background, top bar, pill buttons, drawer and board bottom bar; `BoardScreen.kt` is the analysis-board home; `Components.kt` holds the Canvas board (Unicode glyphs, selection and legal-move hints, last-move/check highlights, blindfold), chess.com-style classification colours, eval graph, accuracy gauges and W/D/L bars.

## Build from source

Push to GitHub and let Actions build it (`.github/workflows/build-apk.yml`), or locally with JDK 21 + Android SDK 36:

```bash
./gradlew :app:testDebugUnitTest
./gradlew :app:assembleDebug
./gradlew :app:assembleRelease
```

Tagging `v*` triggers a release with signed APKs and `SHA256SUMS.txt`. Signing uses the committed `debug.keystore` unless `KEYSTORE_PATH`, `STORE_PASSWORD` and `KEY_PASSWORD` are provided.

## Layout

```text
app/src/main/java/com/smashsus/gambitlab/
├── MainActivity.kt / GambitLabApp.kt
├── core/        # pure Kotlin: chess rules, engine, analysis, PGN, openings, puzzles, bots, stats, 4-player
├── data/        # JSON codec, GameStore (StateFlow + files), Chess.com client
├── work/        # WorkManager background analysis worker + scheduler
└── ui/          # Theme, Shell (wood bg, top bar, drawer, bottom bar), Components (board, cards, charts),
                 # BoardScreen (home analysis board), Library, GameReport, Play, FourPlayer, Train, Stats, Settings, About, AppRoot
app/src/test/java/com/smashsus/gambitlab/CoreTest.kt
```

## License

GNU GPL-3.0. Clean-room implementation; not affiliated with or derived from any proprietary chess app.
