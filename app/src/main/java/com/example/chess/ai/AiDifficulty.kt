package com.example.chess.ai

enum class AiDifficulty(
    val levelNumber: Int,
    val titleEn: String,
    val titleHi: String,
    val approxElo: String,
    val searchDepth: Int,
    val randomnessCentipawns: Int,
    val useOpeningBook: Boolean,
    val useQuiescence: Boolean,
    val timeBudgetMs: Long,
    val descriptionEn: String,
    val descriptionHi: String
) {
    BEGINNER(
        1, "Beginner", "शुरुआती", "~400", 1, 220, false, false, 350L,
        "Friendly opponent for first-time players & kids", "नए खिलाड़ियों और बच्चों के लिए आसान प्रतिद्वंद्वी"
    ),
    EASY(
        2, "Easy", "आसान", "~700", 1, 100, false, false, 450L,
        "Makes occasional tactical slips", "कभी-कभी छोटी गलतियाँ करता है"
    ),
    NORMAL(
        3, "Normal", "सामान्य", "~1000", 2, 45, true, false, 600L,
        "Solid basic play with opening moves", "संतुलित और साफ़ खेल"
    ),
    MEDIUM(
        4, "Medium", "मध्यम", "~1250", 2, 20, true, true, 900L,
        "Spots captures and simple forks", "अच्छी पकड़ और चालों की समझ"
    ),
    HARD(
        5, "Hard", "कठिन", "~1500", 3, 8, true, true, 1400L,
        "Deep tactical lookahead with center control", "गहरी रणनीति और केंद्र नियंत्रण"
    ),
    EXPERT(
        6, "Expert", "विशेषज्ञ", "~1700", 3, 0, true, true, 2200L,
        "Sharp alpha-beta search with quiescence", "तेज़ और सटीक अल्फा-बीटा सर्च"
    ),
    MASTER(
        7, "Master", "मास्टर", "~1900", 4, 0, true, true, 3200L,
        "Strong positional & endgame evaluation", "मजबूत एंडगेम और पोज़िशन गणना"
    ),
    GRANDMASTER(
        8, "Grandmaster", "ग्रैंडमास्टर", "~2100*", 4, 0, true, true, 4800L,
        "Maximum local engine strength (iterative deepening)", "अधिकतम स्थानीय इंजन शक्ति (इटररेटिव डीपनिंग)"
    );

    fun title(isHindi: Boolean): String = if (isHindi) titleHi else titleEn
    fun description(isHindi: Boolean): String = if (isHindi) descriptionHi else descriptionEn
}
