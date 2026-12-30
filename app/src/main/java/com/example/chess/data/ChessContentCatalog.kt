package com.example.chess.data

data class ChessLesson(
    val id: String,
    val number: Int,
    val titleEn: String,
    val titleHi: String,
    val categoryEn: String,
    val fen: String,
    val explanationEn: String,
    val explanationHi: String,
    val taskPromptEn: String,
    val taskPromptHi: String,
    val highlightFrom: String?,
    val validSolutionUcis: List<String>,
    val rewardStars: Int = 2,
    val rewardXp: Int = 50
) {
    fun title(isHindi: Boolean): String = if (isHindi) titleHi else titleEn
    fun explanation(isHindi: Boolean): String = if (isHindi) explanationHi else explanationEn
    fun taskPrompt(isHindi: Boolean): String = if (isHindi) taskPromptHi else taskPromptEn
}

enum class PuzzleCategory(val titleEn: String, val titleHi: String) {
    MATE_IN_1("Mate in 1", "1 चाल में मात"),
    MATE_IN_2("Mate in 2", "2 चाल में मात"),
    WIN_MATERIAL("Win Material", "मोहरा जीतें"),
    SAVE_THE_KING("Save the King", "राजा बचाएँ"),
    TACTICS("Tactics", "रणनीति"),
    BEGINNER("Beginner", "शुरुआती"),
    INTERMEDIATE("Intermediate", "मध्यम"),
    ADVANCED("Advanced", "उन्नत")
}

data class ChessPuzzle(
    val id: String,
    val titleEn: String,
    val titleHi: String,
    val category: PuzzleCategory,
    val difficulty: Int, // 1..3
    val fen: String,
    val solutionUcis: List<String>, // Expected first move (or any checkmate if allowAnyMate)
    val allowAnyMate: Boolean = false,
    val promptEn: String,
    val promptHi: String,
    val explanationEn: String,
    val explanationHi: String,
    val rewardStars: Int = 2,
    val rewardXp: Int = 60
) {
    fun title(isHindi: Boolean): String = if (isHindi) titleHi else titleEn
    fun prompt(isHindi: Boolean): String = if (isHindi) promptHi else promptEn
    fun explanation(isHindi: Boolean): String = if (isHindi) explanationHi else explanationEn
}

data class AchievementBadge(
    val id: String,
    val titleEn: String,
    val titleHi: String,
    val descriptionEn: String,
    val descriptionHi: String
) {
    fun title(isHindi: Boolean): String = if (isHindi) titleHi else titleEn
    fun description(isHindi: Boolean): String = if (isHindi) descriptionHi else descriptionEn
}

data class ClassicReplayGame(
    val id: String,
    val title: String,
    val white: String,
    val black: String,
    val year: String,
    val result: String,
    val pgn: String
)

object ChessContentCatalog {
    val LESSONS: List<ChessLesson> = listOf(
        ChessLesson(
            "les_intro", 1, "Introduction to Chess", "शतरंज का परिचय", "Basics",
            "rnbqkbnr/pppppppp/8/8/8/8/PPPPPPPP/RNBQKBNR w KQkq - 0 1",
            "Two royal armies battle on an 8×8 grid. Protect your King and checkmate the opponent's King to win!",
            "दो शाही सेनाएँ 8×8 बोर्ड पर खेलती हैं। अपने राजा की रक्षा करें और विरोधी राजा को चेकमेट करें!",
            "Make a classic center opening move with the e-pawn (e2→e4).",
            "ई-प्यादे को केंद्र में ले जाएँ (e2→e4)।",
            "e2", listOf("e2e4", "d2d4"), 2, 40
        ),
        ChessLesson(
            "les_board", 2, "Board Recognition", "बोर्ड की पहचान", "Basics",
            "8/8/8/8/4P3/8/8/4K2k w - - 0 1",
            "Columns are files (A–H) and rows are ranks (1–8). Control the golden center squares D4, E4, D5, and E5.",
            "खड़ी पंक्तियाँ फाइल (A–H) और आड़ी पंक्तियाँ रैंक (1–8) हैं। मध्य के वर्ग D4, E4, D5, E5 सबसे महत्वपूर्ण हैं।",
            "Advance the pawn one square to e5.",
            "प्यादे को e5 पर आगे बढ़ाएँ।",
            "e4", listOf("e4e5"), 1, 35
        ),
        ChessLesson(
            "les_king", 3, "King Movement", "राजा की चाल", "Pieces",
            "7k/8/8/8/4K3/8/8/8 w - - 0 1",
            "The King moves 1 square in any direction. Never move your King into danger or attack!",
            "राजा किसी भी दिशा में 1 वर्ग चलता है। राजा को कभी खतरे में न रखें!",
            "Move the White King one square up toward the center (e4→e5).",
            "सफेद राजा को एक कदम ऊपर ले जाएँ (e4→e5)।",
            "e4", listOf("e4e5", "e4d5", "e4f5"), 1, 35
        ),
        ChessLesson(
            "les_queen", 4, "Queen Movement", "रानी की चाल", "Pieces",
            "7k/8/8/8/3Q4/8/8/4K3 w - - 0 1",
            "The Queen is the strongest warrior! She glides any number of squares straight or diagonally.",
            "रानी सबसे शक्तिशाली योद्धा है! वह सीधी और तिरछी दोनों दिशाओं में चलती है।",
            "Move the Queen to attack across the board (d4→h8 or d4→d8).",
            "रानी को दूर किसी वर्ग तक ले जाएँ (d4→d8 या d4→h8)।",
            "d4", listOf("d4d8", "d4h8", "d4g7", "d4h4"), 2, 45
        ),
        ChessLesson(
            "les_knight", 5, "Knight Movement", "घोड़े की चाल", "Pieces",
            "7k/8/8/4p3/4N3/8/8/4K3 w - - 0 1",
            "The Knight jumps in an L-shape: 2 squares in one direction, then 1 square sideways. It leaps over pieces!",
            "घोड़ा L आकार में कूदता है: 2 वर्ग एक दिशा में, फिर 1 वर्ग बगल में। यह गोटियों के ऊपर से कूद सकता है!",
            "Jump the Knight from e4 to f6 (or d6).",
            "घोड़े को e4 से f6 या d6 पर कुदाएँ।",
            "e4", listOf("e4f6", "e4d6", "e4c5", "e4g5"), 2, 45
        ),
        ChessLesson(
            "les_rook", 6, "Rook Movement", "हाथी / किले की चाल", "Pieces",
            "7k/8/8/8/3R4/8/8/4K3 w - - 0 1",
            "The Rook marches straight horizontally or vertically across open files and ranks.",
            "हाथी (किला) सीधी खड़ी या आड़ी रेखा में कितनी भी दूर चल सकता है।",
            "Slide the Rook up the d-file to d8.",
            "हाथी को d-फाइल पर ऊपर d8 तक ले जाएँ।",
            "d4", listOf("d4d8"), 2, 45
        ),
        ChessLesson(
            "les_bishop", 7, "Bishop Movement", "ऊँट / सलाहकार की चाल", "Pieces",
            "7k/8/8/8/3B4/8/8/4K3 w - - 0 1",
            "Each Bishop glides diagonally and always stays on its own square color throughout the battle.",
            "ऊँट तिरछी रेखा में चलता है और हमेशा अपने ही रंग के वर्गों पर रहता है।",
            "Move the Bishop diagonally to g7 or h8.",
            "ऊँट को तिरछे g7 या f6 पर ले जाएँ।",
            "d4", listOf("d4g7", "d4f6", "d4h8", "d4e5"), 2, 45
        ),
        ChessLesson(
            "les_pawn", 8, "Pawn Movement", "प्यादे की चाल", "Pieces",
            "7k/8/8/8/8/8/4P3/4K3 w - - 0 1",
            "Pawns step forward 1 square (or 2 squares on their very first move) and capture diagonally forward.",
            "प्यादा आगे 1 वर्ग चलता है (पहली चाल में 2 वर्ग) और तिरछे हमला करके मारता है।",
            "Use the pawn's double first move (e2→e4).",
            "प्यादे की पहली दो-कदम चाल चलें (e2→e4)।",
            "e2", listOf("e2e4"), 1, 40
        ),
        ChessLesson(
            "les_capture", 9, "Capturing Pieces", "गोटी मारना", "Rules",
            "7k/8/8/3p4/4P3/8/8/4K3 w - - 0 1",
            "Land on an enemy piece's square to capture and remove it from the battlefield!",
            "दुश्मन के मोहरों के वर्ग पर आकर उन्हें बोर्ड से बाहर करें!",
            "Capture the Black pawn diagonally (e4×d5).",
            "काले प्यादे को तिरछे मारें (e4×d5)।",
            "e4", listOf("e4d5"), 2, 45
        ),
        ChessLesson(
            "les_check", 10, "Giving Check", "चेक देना", "Rules",
            "4k3/8/8/8/8/8/4R3/4K3 w - - 0 1",
            "When a piece threatens the enemy King directly, it is CHECK! The enemy must escape, block, or capture.",
            "जब कोई मोहरा सीधे राजा पर हमला करे तो वह चेक कहलाता है। राजा को तुरंत बचाना पड़ता है।",
            "Give Check with the Rook (e2→e7).",
            "हाथी से चेक दें (e2→e7)।",
            "e2", listOf("e2e7", "e2e6", "e2e5", "e2e4", "e2e3"), 2, 50
        ),
        ChessLesson(
            "les_checkmate", 11, "Checkmate Victory", "चेकमेट से जीत", "Rules",
            "6k1/5ppp/8/8/8/8/5PPP/3R2K1 w - - 0 1",
            "Checkmate means the King is in check with NO legal move to escape! You win the battle instantly.",
            "चेकमेट में राजा के पास बचने की कोई भी चाल नहीं बचती और खेल जीत लिया जाता है।",
            "Deliver a back-rank checkmate with the Rook (d1→d8#).",
            "हाथी से d8 पर जाकर चेकमेट करें!",
            "d1", listOf("d1d8"), 3, 70
        ),
        ChessLesson(
            "les_castle", 12, "Castling (O-O)", "कैसलिंग (किलेबंदी)", "Special Rules",
            "r3k2r/pppppppp/8/8/8/8/PPPPPPPP/R3K2R w KQkq - 0 1",
            "Castling moves King 2 squares toward an unmoved Rook, tucking the King safely away while activating the Rook!",
            "कैसलिंग में राजा 2 कदम हाथी की तरफ चलता है और हाथी उसके बगल से निकलकर सुरक्षित घेरा बनाता है।",
            "Castle kingside by moving the King e1→g1.",
            "किंगसाइड कैसलिंग करें (e1→g1)।",
            "e1", listOf("e1g1"), 3, 65
        ),
        ChessLesson(
            "les_enpassant", 13, "En Passant", "एन पासां", "Special Rules",
            "7k/8/8/3pP3/8/8/8/4K3 w - d6 0 1",
            "When an enemy pawn double-steps past your pawn on the 5th rank, you may capture it diagonally right away!",
            "जब दुश्मन का प्यादा दो कदम चलकर आपके प्यादे के बगल से गुज़रे, तो आप उसे तिरछे एन पासां से मार सकते हैं।",
            "Capture en passant from e5 to d6!",
            "e5 से d6 पर एन पासां कैप्चर करें!",
            "e5", listOf("e5d6"), 3, 70
        ),
        ChessLesson(
            "les_promotion", 14, "Pawn Promotion", "प्यादा प्रोमोशन", "Special Rules",
            "7k/4P3/8/8/8/8/8/4K3 w - - 0 1",
            "Reach the opposite back rank with a pawn and promote it into a mighty Queen, Rook, Bishop, or Knight!",
            "जब प्यादा आखिरी पंक्ति पर पहुँच जाए, तो वह रानी, हाथी, ऊँट या घोड़े में बदल सकता है!",
            "Advance the pawn to e8 and promote to a Queen.",
            "प्यादे को e8 पर ले जाकर रानी बनाएँ।",
            "e7", listOf("e7e8q", "e7e8r", "e7e8b", "e7e8n"), 3, 70
        ),
        ChessLesson(
            "les_opening", 15, "Opening Principles", "ओपनिंग रणनीति", "Strategy",
            "r1bqkbnr/pppp1ppp/2n5/4p3/4P3/5N2/PPPP1PPP/RNBQKB1R w KQkq - 2 3",
            "1) Control the center. 2) Develop Knights & Bishops early. 3) Castle early to protect your King.",
            "1) केंद्र पर कब्ज़ा करें। 2) घोड़े और ऊँट जल्दी निकालें। 3) राजा की सुरक्षा के लिए कैसलिंग करें।",
            "Develop your light-squared Bishop to c4 (Italian Game).",
            "ऊँट को c4 पर निकालें (इटालियन गेम)।",
            "f1", listOf("f1c4", "f1b5"), 2, 60
        ),
        ChessLesson(
            "les_middlegame", 16, "Middlegame Tactics", "मिडिलगेम रणनीति", "Strategy",
            "r3k2r/ppp2ppp/8/3N4/8/8/PPP2PPP/4K2R w KQkq - 0 1",
            "Look for forks, pins, and skewers! A single Knight fork can threaten both the King and a Rook at once.",
            "फोर्क, पिन और स्क्यूअर खोजें! एक घोड़ा एक साथ राजा और हाथी पर हमला कर सकता है।",
            "Fork the King and Rook with Nxc7+!",
            "Nxc7+ से राजा और हाथी पर एक साथ हमला करें!",
            "d5", listOf("d5c7"), 3, 80
        ),
        ChessLesson(
            "les_endgame", 17, "Endgame Technique", "एंडगेम तकनीक", "Strategy",
            "4k3/8/8/8/8/8/4P3/4K3 w - - 0 1",
            "In endgames the King becomes an active fighting piece! Lead your pawn forward with your King.",
            "एंडगेम में राजा सक्रिय योद्धा बन जाता है! राजा को प्यादे के आगे रखकर उसे रानी तक ले जाएँ।",
            "Centralize your King (e1→d2 or e1→f2) to support the pawn.",
            "राजा को सक्रिय करें (e1→d2 या e1→f2)।",
            "e1", listOf("e1d2", "e1f2"), 2, 70
        )
    )

    val PUZZLES: List<ChessPuzzle> = listOf(
        ChessPuzzle(
            "puz_01", "Back Rank Strike", "बैक रैंक वार", PuzzleCategory.MATE_IN_1, 1,
            "6k1/5ppp/8/8/8/8/5PPP/3R2K1 w - - 0 1", listOf("d1d8"), true,
            "White to move: deliver checkmate in 1 move!", "सफेद की बारी: 1 चाल में चेकमेट करें!",
            "Rd8# traps Black's King behind its own pawns on f7, g7, and h7.",
            "Rd8# काले राजा को उसके अपने प्यादों के पीछे फँसा देता है।", 2, 50
        ),
        ChessPuzzle(
            "puz_02", "Scholar's Finale", "स्कॉलर्स मेट", PuzzleCategory.MATE_IN_1, 1,
            "r1bqkb1r/pppp1ppp/2n2n2/4p2Q/2B1P3/8/PPPP1PPP/RNB1K1NR w KQkq - 4 4", listOf("h5f7"), true,
            "Attack the weak f7 square for checkmate!", "कमज़ोर f7 वर्ग पर हमला कर चेकमेट करें!",
            "Qxf7# is defended by the Bishop on c4 — classic Scholar's Mate!",
            "Qxf7# को c4 ऊँट का सहारा है — प्रसिद्ध स्कॉलर्स मेट!", 2, 50
        ),
        ChessPuzzle(
            "puz_03", "Smothered Hero", "घोड़े की चाल में मात", PuzzleCategory.MATE_IN_1, 2,
            "6rk/6pp/8/6N1/8/8/8/6K1 w - - 0 1", listOf("g5f7"), true,
            "The King is surrounded by friends. Checkmate with the Knight!",
            "राजा अपने ही मोहरों से घिरा है। घोड़े से चेकमेट करें!",
            "Nf7# delivers a stunning smothered mate!",
            "Nf7# शानदार स्मदर्ड चेकमेट है!", 3, 70
        ),
        ChessPuzzle(
            "puz_04", "Arabian Fortress", "अरबियन मेट", PuzzleCategory.MATE_IN_1, 2,
            "7k/6R1/5N2/8/8/8/8/6K1 w - - 0 1", listOf("g7h7"), true,
            "Knight + Rook teamwork wins in 1 move!", "घोड़े और हाथी की जोड़ी से 1 चाल में जीतें!",
            "Rh7# is protected by the Knight on f6, which also blocks g8!",
            "Rh7# को f6 घोड़ा बचाता है और g8 भागने का रास्ता भी रोकता है।", 3, 70
        ),
        ChessPuzzle(
            "puz_05", "Royal Guard", "शाही रक्षा", PuzzleCategory.MATE_IN_1, 1,
            "5k2/5P2/5K2/8/8/8/8/4Q3 w - - 0 1", listOf("e1e8"), true,
            "White to move: find mate in 1!", "सफेद की बारी: 1 चाल में मात खोजें!",
            "Qe8# is protected by the pawn on f7 while the White King controls escape squares.",
            "Qe8# को f7 प्यादे का सहारा मिलता है।", 2, 50
        ),
        ChessPuzzle(
            "puz_06", "Twin Rook Ladder", "दो हाथियों की सीढ़ी", PuzzleCategory.BEGINNER, 1,
            "3k4/R7/1R6/8/8/8/8/4K3 w - - 0 1", listOf("b6b8"), true,
            "Complete the ladder mate in 1 move!", "सीढ़ी चेकमेट पूरा करें!",
            "Rb8# checks along the 8th rank while Ra7 cuts off the 7th rank.",
            "Rb8# आठवीं पंक्ति पर चेक देता है जबकि Ra7 सातवीं रोकता है।", 2, 45
        ),
        ChessPuzzle(
            "puz_07", "Queen & Bishop Laser", "रानी और ऊँट का वार", PuzzleCategory.MATE_IN_1, 1,
            "7k/6pp/5Q2/8/8/2B5/8/6K1 w - - 0 1", listOf("f6g7"), true,
            "Use the diagonal battery for instant mate!", "तिरछी जोड़ी से तुरंत चेकमेट करें!",
            "Qxg7# is backed up by the Bishop on c3!",
            "Qxg7# को c3 ऊँट का पूरा सहारा प्राप्त है।", 2, 55
        ),
        ChessPuzzle(
            "puz_08", "Royal Knight Fork", "शाही फोर्क हमला", PuzzleCategory.TACTICS, 2,
            "4k3/8/8/3q4/4N3/8/8/4K3 w - - 0 1", listOf("e4f6"), false,
            "Check the King AND attack the Queen at once!", "राजा को चेक दें और रानी पर हमला करें!",
            "Nf6+ forks the Black King on e8 and Queen on d5!",
            "Nf6+ राजा और रानी दोनों पर एक साथ हमला करता है!", 3, 75
        ),
        ChessPuzzle(
            "puz_09", "Tower Capture Fork", "किले का फोर्क", PuzzleCategory.WIN_MATERIAL, 2,
            "r3k2r/ppp2ppp/8/3N4/8/8/PPP2PPP/4K2R w KQkq - 0 1", listOf("d5c7"), false,
            "Win the Black Rook with a clever jump!", "चालाक छलांग से काला हाथी जीतें!",
            "Nxc7+ checks the King and forks the Rook on a8!",
            "Nxc7+ से राजा पर चेक और a8 हाथी पर हमला होता है!", 3, 75
        ),
        ChessPuzzle(
            "puz_10", "Save the King!", "राजा बचाइए!", PuzzleCategory.SAVE_THE_KING, 1,
            "r1bqkbnr/ppp2ppp/2n5/4p3/2B1P3/5Q2/PPPP1PPP/RNB1K1NR b KQkq - 0 1", listOf("g8f6", "d8f6", "d8e7"), false,
            "Black to move: White threatens Qxf7#! Defend f7 now!",
            "काली चाल: सफेद Qxf7# की धमकी दे रहा है! तुरंत बचाएँ!",
            "Nf6 blocks the Queen's path and develops a warrior safely.",
            "Nf6 रानी का रास्ता रोकता है और घोड़ा भी विकसित करता है।", 2, 55
        ),
        ChessPuzzle(
            "puz_11", "Free Queen!", "रानी पर कब्ज़ा", PuzzleCategory.WIN_MATERIAL, 1,
            "6k1/8/8/8/3q4/8/5B2/6K1 w - - 0 1", listOf("f2d4"), false,
            "Black blundered their Queen! Spot the capture.",
            "दुश्मन ने रानी छोड़ दी! उसे तुरंत पकड़ें।",
            "Bxd4 captures the undefended Queen cleanly!",
            "Bxd4 बिना सुरक्षा वाली रानी को तुरंत जीत लेता है!", 2, 45
        ),
        ChessPuzzle(
            "puz_12", "Two-Move Royal Net", "दो चालों का जाल", PuzzleCategory.MATE_IN_2, 2,
            "k7/8/2Q5/8/8/8/8/1R4K1 w - - 0 1", listOf("c6c8"), false,
            "Force checkmate in 2 moves! Start with a check on the back rank.",
            "2 चाल में चेकमेट की शुरुआत चेक से करें!",
            "1. Qc8+ Ka7 2. Qb7# finishes the mate smoothly.",
            "1. Qc8+ Ka7 2. Qb7# से शानदार चेकमेट होता है!", 3, 85
        ),
        ChessPuzzle(
            "puz_13", "Counter Back Rank", "जवाबी वार", PuzzleCategory.INTERMEDIATE, 2,
            "3r2k1/5ppp/8/8/8/8/5PPP/3R2K1 w - - 0 1", listOf("d1d8"), true,
            "Don't miss the winning capture on d8!", "d8 पर जीत वाली चाल न चूकें!",
            "Rxd8# wins the Rook AND checkmates immediately!",
            "Rxd8# हाथी मारकर तुरंत चेकमेट करता है!", 2, 60
        ),
        ChessPuzzle(
            "puz_14", "Knight Finale", "घोड़े का जादू", PuzzleCategory.ADVANCED, 3,
            "6k1/6pp/6N1/8/8/5Q2/8/6K1 w - - 0 1", listOf("f3f8"), true,
            "White Queen + Knight strike for checkmate!", "रानी और घोड़े से चेकमेट करें!",
            "Qf8# is defended by the Knight on g6!",
            "Qf8# को g6 घोड़े की सुरक्षा प्राप्त है।", 3, 80
        ),
        ChessPuzzle(
            "puz_15", "Diagonal Execution", "तिरछा प्रहार", PuzzleCategory.INTERMEDIATE, 2,
            "7k/5ppp/8/8/8/8/1B3PPP/6K1 w - - 0 1", listOf("b2g7"), false,
            "Find the sharpest tactical shot!", "सबसे तेज़ रणनीतिक चाल खोजें!",
            "Bxg7+ breaks Black's pawn fortress apart (wait for support in full games).",
            "Bxg7+ काले राजा की किलेबंदी तोड़ता है।", 2, 65
        ),
        ChessPuzzle(
            "puz_16", "Corner Queen Mate", "कोने में मात", PuzzleCategory.BEGINNER, 1,
            "k7/1Q6/1K6/8/8/8/8/8 w - - 0 1", listOf("b7a7", "b7c8", "b7a8"), true,
            "Finish the endgame in 1 move!", "1 चाल में जीत हासिल करें!",
            "Qa7# or Qa8# corners the lone King!",
            "Qa7# से अकेले राजा को तुरंत चेकमेट किया जाता है।", 1, 40
        ),
        ChessPuzzle(
            "puz_17", "Rook Promotion Dash", "प्रोमोशन की दौड़", PuzzleCategory.ADVANCED, 2,
            "6k1/4P3/5K2/8/8/8/8/8 w - - 0 1", listOf("e7e8q", "e7e8r"), false,
            "Promote the pawn safely to win!", "प्यादे को सुरक्षित प्रमोट करें!",
            "e8=Q creates a Queen defended by the King on f6!",
            "e8=Q से f6 राजा के सहारे शक्तिशाली रानी बनती है।", 2, 65
        ),
        ChessPuzzle(
            "puz_18", "Defend with Bishop", "ऊँट से बचाव", PuzzleCategory.SAVE_THE_KING, 2,
            "4k3/8/8/8/4r3/8/2B5/4K3 w - - 0 1", listOf("c2e4"), false,
            "Your King is in check! Capture the attacker.",
            "राजा चेक में है! हमलावर को मार गिराएँ!",
            "Bxe4 removes the Rook and wins the endgame immediately!",
            "Bxe4 हाथी को बाहर कर तुरंत जीत दिलाता है।", 2, 55
        )
    )

    val ACHIEVEMENTS: List<AchievementBadge> = listOf(
        AchievementBadge("first_steps", "First Steps", "पहला कदम", "Start your Chess World journey", "शतरंज यात्रा शुरू करें"),
        AchievementBadge("first_win", "First Victory", "पहली जीत", "Win your first chess match", "अपना पहला मैच जीतें"),
        AchievementBadge("streak_3", "Hot Streak", "लगातार 3 जीत", "Win 3 matches in a row", "लगातार 3 मैच जीतें"),
        AchievementBadge("scholar", "Academy Scholar", "अकादमी विद्वान", "Complete 5 learning lessons", "5 पाठ पूरे करें"),
        AchievementBadge("grand_pupil", "Grand Scholar", "महा-विद्वान", "Complete 12 learning lessons", "12 पाठ पूरे करें"),
        AchievementBadge("puzzle_starter", "Puzzle Solver", "पज़ल विजेता", "Solve 5 chess puzzles", "5 पज़ल हल करें"),
        AchievementBadge("tactician", "Tactical Master", "रणनीति मास्टर", "Solve 12 chess puzzles", "12 पज़ल हल करें"),
        AchievementBadge("star_collector", "Star Collector", "सितारा संग्राहक", "Earn 15 total stars", "कुल 15 सितारे जमा करें"),
        AchievementBadge("theme_explorer", "World Explorer", "दुनिया खोजी", "Unlock a new board realm", "एक नया बोर्ड थीम अनलॉक करें")
    )

    val CLASSIC_REPLAYS: List<ClassicReplayGame> = listOf(
        ClassicReplayGame(
            id = "rep_opera",
            title = "The Opera Game (Morphy)",
            white = "Paul Morphy",
            black = "Duke Karl & Count Isouard",
            year = "1858",
            result = "1-0",
            pgn = "1. e4 e5 2. Nf3 d6 3. d4 Bg4 4. dxe5 Bxf3 5. Qxf3 dxe5 6. Bc4 Nf6 7. Qb3 Qe7 8. Nc3 c6 9. Bg5 b5 10. Nxb5 cxb5 11. Bxb5+ Nbd7 12. O-O-O Rd8 13. Rxd7 Rxd7 14. Rd1 Qe6 15. Bxd7+ Nxd7 16. Qb8+ Nxb8 17. Rd8# 1-0"
        ),
        ClassicReplayGame(
            id = "rep_scholar",
            title = "Scholar's Mate Demo",
            white = "Royal Student",
            black = "Defender",
            year = "Classic",
            result = "1-0",
            pgn = "1. e4 e5 2. Bc4 Nc6 3. Qh5 Nf6 4. Qxf7# 1-0"
        ),
        ClassicReplayGame(
            id = "rep_legals",
            title = "Légal's Mate Trap",
            white = "Sire de Légal",
            black = "Saint Brie",
            year = "1750",
            result = "1-0",
            pgn = "1. e4 e5 2. Nf3 d6 3. Bc4 Bg4 4. Nc3 g6 5. Nxe5 Bxd1 6. Bxf7+ Ke7 7. Nd5# 1-0"
        )
    )
}
