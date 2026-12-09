package com.example.model

enum class ArcadeGameType(
    val id: String,
    val titleEn: String,
    val titleMr: String,
    val subtitleEn: String,
    val subtitleMr: String,
    val accentHex: Long,
    val badge: String,
    val actionLabelEn: String,
    val actionLabelMr: String
) {
    CAR_RACE(
        id = "car",
        titleEn = "Turbo Car Race",
        titleMr = "टर्बो कार रेस",
        subtitleEn = "Highway drift, coins & nitro boost",
        subtitleMr = "हायवे रेस, कॉईन्स आणि नायट्रो बूस्ट",
        accentHex = 0xFFEF4444L,
        badge = "CAR",
        actionLabelEn = "NITRO",
        actionLabelMr = "नायट्रो"
    ),
    BUS_SIM(
        id = "bus",
        titleEn = "City Bus Driver",
        titleMr = "सिटी बस ड्रायव्हर",
        subtitleEn = "Pick up passengers at stops & manage fuel",
        subtitleMr = "स्टॉपवरून प्रवासी घ्या आणि इंधन सांभाळा",
        accentHex = 0xFFF59E0BL,
        badge = "BUS",
        actionLabelEn = "TURBO",
        actionLabelMr = "वेग"
    ),
    BIKE_STUNT(
        id = "bike",
        titleEn = "Super Bike Rider",
        titleMr = "सुपर बाईक रायडर",
        subtitleEn = "Lane weave, stunt jumps & near-miss combos",
        subtitleMr = "फास्ट बाईक, स्टंट जंप आणि कॉम्बो पॉइंट्स",
        accentHex = 0xFF06B6D4L,
        badge = "BIKE",
        actionLabelEn = "JUMP",
        actionLabelMr = "जंप"
    );

    companion object {
        fun fromId(id: String?): ArcadeGameType? =
            entries.firstOrNull { it.id.equals(id, ignoreCase = true) }
    }
}

enum class ObstacleStyle {
    SEDAN_BLUE,
    SEDAN_WHITE,
    TRUCK_ORANGE,
    AUTO_YELLOW,
    ROAD_BARRIER
}

enum class PickupStyle {
    COIN,
    NITRO,
    FUEL,
    STAR
}

data class RoadObstacle(
    val id: Long,
    val lane: Int, // 0, 1, 2
    val yNorm: Float, // -0.2f (top) to 1.2f (bottom)
    val speedFactor: Float,
    val style: ObstacleStyle,
    val nearMissAwarded: Boolean = false
)

data class RoadPickup(
    val id: Long,
    val lane: Int,
    val yNorm: Float,
    val style: PickupStyle
)

data class BusStopZone(
    val id: Long,
    val yNorm: Float,
    val passengerCount: Int,
    val served: Boolean = false
)

data class FloatingScorePopup(
    val id: Long,
    val text: String,
    val lane: Int,
    val yNorm: Float,
    val life: Float, // 1.0f down to 0f
    val colorHex: Long
)

data class ArcadeHighScores(
    val carBest: Int = 0,
    val busBest: Int = 0,
    val bikeBest: Int = 0,
    val totalPassengersPicked: Int = 0
) {
    fun bestFor(game: ArcadeGameType): Int = when (game) {
        ArcadeGameType.CAR_RACE -> carBest
        ArcadeGameType.BUS_SIM -> busBest
        ArcadeGameType.BIKE_STUNT -> bikeBest
    }
}
