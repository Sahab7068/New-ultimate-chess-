# Ultimate Funny 3D Chess World

A full-featured native Android Kotlin & Jetpack Compose chess game featuring a **3D courtyard chessboard** (stone plaza, sunken turquoise moat, carved A–H/1–8 borders, garden hedges), **articulated 3D holographic humanoid warriors** with living walking/leaping animations, **all 14 user-supplied MP3 sound effects**, complete legal chess engine, 8-tier local AI, Chess Academy (17 lessons), 18 verified puzzles, bilingual Hindi/English UI & voice guidance, game analysis, 10 unlockable environments, Room offline storage, and Kids-safe Google Mobile Ads integration.

## Build APK / AAB via GitHub Actions

1. Push this project to a GitHub repository.
2. Open the **Actions** tab → **Build Android APK & AAB** workflow (`.github/workflows/android-build.yml`).
3. Download the generated **APK** (`Ultimate3DChessWorld-debug-apk`) or **AAB** (`Ultimate3DChessWorld-aab`) directly from the workflow run artifacts.

For local builds:
```bash
./gradlew :app:testDebugUnitTest
./gradlew :app:assembleDebug
```

## Architecture

- `com.example.chess.engine` — Complete chess rules engine (`ChessRulesEngine`), `OpeningBook`, FEN, SAN, PGN import/export, castling, en passant, promotion, threefold repetition, 50/75-move rules, insufficient material.
- `com.example.chess.ai` — 8-tier local negamax alpha-beta engine (`ChessAiEngine`, `AiDifficulty`) with quiescence search, PSTs, opening book, hints, and full game accuracy/blunder analysis.
- `com.example.ui.board` — Interactive 3D perspective camera (`ChessCamera3D`), depth-sorted articulated holographic humanoid warrior renderer (`PieceRenderer3D`), and full courtyard chessboard (`ChessBoard3D`).
- `com.example.chess.audio` — `SoundManager` using all 14 supplied MP3 assets (`app/src/main/assets/audio/`) + optional `VoiceGuidanceManager` (Hindi/English TTS + custom clip support). See `SOUND_ASSET_MAPPING.md`.
- `com.example.chess.data` — Room database (`AppDatabase`, `ChessDao`, `ChessRepository`), DataStore settings (`SettingsStore`), 10 board themes (`BoardThemes`), and 17 lessons + 18 puzzles + replays (`ChessContentCatalog`).
- `com.example.chess.ads` — Google Mobile Ads SDK (`AdMobManager`, `AdConfig`) with Kids Mode protections (`tagForChildDirectedTreatment=TRUE`, non-personalized ads, App Open & Interstitial disabled in Kids Mode).
- `com.example.chess.multiplayer` — Connectivity detection, private room code generation, Android Share invite intents, and PGN/FEN challenge sharing. **Live server-validated multiplayer requires connecting your own Firebase Firestore project** (no fake human bots are used).

## AdMob Pre-Release Checklist

Development builds use official Google test IDs inside `AndroidManifest.xml` and `AdConfig.kt`. Before Play Store release, verify your publisher IDs in the AdMob console:
- **App ID**: `ca-app-pub-4223271609836011~2816817012`
- **Rewarded Interstitial**: `ca-app-pub-4223271609836011/2625245327`
- **App Open**: `ca-app-pub-4223271609836011/1499865911`
- **Interstitial**: `ca-app-pub-4223271609836011/9106893196`

Set `USE_TEST_IDS = false` in `AdConfig.kt` and update `APPLICATION_ID` in `AndroidManifest.xml` only after verifying in AdMob.

## Enabling Live Cloud Multiplayer (Optional)

Uncomment `libs.firebase.firestore` / `libs.firebase.auth` in `app/build.gradle.kts`, add your `google-services.json`, and plug a Firestore-backed repository into `MultiplayerManager` with server-side Cloud Function move validation.
