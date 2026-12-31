# Sound Asset Mapping — Ultimate Funny 3D Chess World

All **14 user-supplied audio files** have been copied directly into `app/src/main/assets/audio/` and wired inside `com.example.chess.audio.SoundManager` without substituting any generated or copyrighted audio.

## Included User-Supplied SFX Assets (`app/src/main/assets/audio/`)

| Bundled Filename | Original Uploaded File | Mapped Game Event(s) |
|---|---|---|
| `sfx_eoe_popup.mp3` | `SFX_-_Eoe_Popup_e739326d.mp3` | `UI_BUTTON_CLICK`, `PIECE_SELECT`, `COUNTDOWN_TICK` |
| `sfx_conveyor_move.mp3` | `SFX_-_Conveyor_Belt_Move_836eb7a9.mp3` | `PIECE_MOVE`, `PAWN_MOVE`, `ROOK_MOVE`, `QUEEN_MOVE`, `KING_MOVE`, `BISHOP_MOVE`, `CASTLE_MOVE` |
| `sfx_crack.mp3` | `SFX_-_Crack_008ba3bf.mp3` | `PIECE_CAPTURE` |
| `sfx_heavy_crush.mp3` | `soumages-heavy-metal-crush-351840_4df429d1.mp3` | `HEAVY_CAPTURE` (Rook/Queen), `CHECKMATE` |
| `sfx_colour_bomb.mp3` | `SFX_-_Colour_Bomb1_0d71faa0.mp3` | `CHECK_ALERT`, `PAWN_PROMOTION`, `TIMER_WARNING` |
| `sfx_celebration.mp3` | `SFX_-_Celebration_526c967e.mp3` | `GAME_WIN`, `LEVEL_COMPLETE` |
| `sfx_arch_win.mp3` | `SFX_-_Arch_Win_Screen_526c967e.mp3` | `WIN_SCREEN`, `ACHIEVEMENT_UNLOCK` |
| `sfx_egg_open.mp3` | `SFX_-_Candypet_Egg_Open_a917a1b3.mp3` | `GAME_START`, `REWARD_UNLOCK`, `HINT_SOUND` |
| `sfx_dragon_happy.mp3` | `SFX_-_Candypet_Cute_Dragon_Happy_Alt2_be96ea30.mp3` | `KNIGHT_MOVE`, `STAR_REWARD` |
| `sfx_sheep_bleating.mp3` | `SFX_-_Candypet_Sheep_Bleating_dc59bc10.mp3` | `PUZZLE_WRONG`, `ILLEGAL_MOVE`, `GAME_DRAW` |
| `sfx_children_joy.mp3` | `freesound_community-children-joy-100078_eaeb643c.mp3` | `PUZZLE_SUCCESS` |
| `sfx_children_eww.mp3` | `dobcommunications-children-shouting-quotewwwwwquot-284810_8cda48ab.mp3` | `GREAT_MOVE_CHEER` |
| `sfx_lose_retro.mp3` | `freesound_community-080047_lose_funny_retro_video-game-80925_13fcfc4d.mp3` | `GAME_LOSE` |
| `sfx_game_over_kid.mp3` | `universfield-game-over-kid-voice-clip-352738_8b84e803.mp3` | `GAME_OVER_VOICE` |

## Optional Unprovided Slots (Skipped Gracefully — Never Crashes)

If you would like to add background music or custom voice clips later, simply drop MP3/OGG/WAV files with these exact names into the directories below (no Kotlin code changes required!):

| Required Filename | Import Location | Event |
|---|---|---|
| `menu_background_music.mp3` | `app/src/main/assets/audio/menu_background_music.mp3` | Looping music on Home/Academy/Menu screens |
| `gameplay_background_music.mp3` | `app/src/main/assets/audio/gameplay_background_music.mp3` | Looping music during active matches |
| Optional voice clips | `app/src/main/assets/audio/voice/<name>.mp3` | Overrides TTS fallback when passed to `VoiceGuidanceManager.speak()` |
