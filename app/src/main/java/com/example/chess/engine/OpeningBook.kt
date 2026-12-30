package com.example.chess.engine

data class OpeningEntry(
    val uciSequence: List<String>,
    val nameEn: String,
    val nameHi: String
)

object OpeningBook {
    private val ENTRIES = listOf(
        OpeningEntry(listOf("e2e4", "e7e5", "g1f3", "b8c6", "f1b5"), "Ruy Lopez (Spanish Opening)", "रुय लोपेज़ (स्पेनिश ओपनिंग)"),
        OpeningEntry(listOf("e2e4", "e7e5", "g1f3", "b8c6", "f1c4"), "Italian Game", "इटालियन गेम"),
        OpeningEntry(listOf("e2e4", "e7e5", "g1f3", "b8c6", "d2d4"), "Scotch Game", "स्कॉच गेम"),
        OpeningEntry(listOf("e2e4", "e7e5", "f1c4"), "Bishop's Opening", "बिशप ओपनिंग"),
        OpeningEntry(listOf("e2e4", "e7e5", "g1f3", "g8f6"), "Petrov's Defense", "पेट्रोव डिफेंस"),
        OpeningEntry(listOf("e2e4", "c7c5", "g1f3", "d7d6"), "Sicilian Defense", "सिसिलियन डिफेंस"),
        OpeningEntry(listOf("e2e4", "c7c5"), "Sicilian Defense", "सिसिलियन डिफेंस"),
        OpeningEntry(listOf("e2e4", "e7e6", "d2d4", "d7d5"), "French Defense", "फ्रेंच डिफेंस"),
        OpeningEntry(listOf("e2e4", "c7c6", "d2d4", "d7d5"), "Caro-Kann Defense", "कैरो-कान डिफेंस"),
        OpeningEntry(listOf("e2e4", "d7d5"), "Scandinavian Defense", "स्कैंडिनेवियन डिफेंस"),
        OpeningEntry(listOf("e2e4", "e7e5"), "Open Game (King's Pawn)", "किंग्स पॉन ओपनिंग"),
        OpeningEntry(listOf("d2d4", "d7d5", "c2c4"), "Queen's Gambit", "क्वीन्स गैम्बिट"),
        OpeningEntry(listOf("d2d4", "d7d5", "c1f4"), "London System", "लंदन सिस्टम"),
        OpeningEntry(listOf("d2d4", "g8f6", "c2c4", "g7g6"), "King's Indian Defense", "किंग्स इंडियन डिफेंस"),
        OpeningEntry(listOf("d2d4", "g8f6", "c2c4", "e7e6"), "Nimzo / Queen's Indian Setup", "निमज़ो-इंडियन सेटअप"),
        OpeningEntry(listOf("d2d4", "d7d5"), "Closed Game (Queen's Pawn)", "क्वीन्स पॉन ओपनिंग"),
        OpeningEntry(listOf("c2c4"), "English Opening", "इंग्लिश ओपनिंग"),
        OpeningEntry(listOf("g1f3"), "Réti Opening", "रेटी ओपनिंग"),
        OpeningEntry(listOf("e2e4"), "King's Pawn Opening", "किंग्स पॉन ओपनिंग"),
        OpeningEntry(listOf("d2d4"), "Queen's Pawn Opening", "क्वीन्स पॉन ओपनिंग")
    )

    fun suggestBookMove(playedUcis: List<String>, state: BoardState): ChessMove? {
        val candidates = ENTRIES.mapNotNull { entry ->
            if (entry.uciSequence.size > playedUcis.size &&
                entry.uciSequence.take(playedUcis.size) == playedUcis
            ) {
                ChessRulesEngine.findMoveByUci(state, entry.uciSequence[playedUcis.size])
            } else null
        }
        return if (candidates.isNotEmpty()) candidates.random() else null
    }

    fun identifyOpening(playedUcis: List<String>, isHindi: Boolean): String {
        val match = ENTRIES
            .filter { playedUcis.size >= it.uciSequence.size && playedUcis.take(it.uciSequence.size) == it.uciSequence }
            .maxByOrNull { it.uciSequence.size }
        return if (match != null) {
            if (isHindi) match.nameHi else match.nameEn
        } else {
            if (isHindi) "कस्टम / मिडिलगेम स्थिति" else "Custom / Unclassified Position"
        }
    }
}
