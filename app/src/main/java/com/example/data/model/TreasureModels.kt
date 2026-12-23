package com.example.data.model

import androidx.annotation.Keep
import com.google.firebase.Timestamp
import com.google.firebase.firestore.DocumentId
import com.google.firebase.firestore.IgnoreExtraProperties
import com.google.firebase.firestore.ServerTimestamp

enum class FindCategory(val label: String) {
    FURNITURE("Furniture"),
    ELECTRONICS("Electronics"),
    LIGHTING("Lighting"),
    TOOLS("Tools"),
    DECOR("Decor"),
    AUDIO_MEDIA("Audio & Media"),
    SPORTS("Sports"),
    BOOKS("Books"),
    FASHION("Fashion"),
    OTHER("Other");

    companion object {
        fun fromRaw(raw: String?): FindCategory =
            entries.firstOrNull { it.name.equals(raw, ignoreCase = true) } ?: OTHER
    }
}

enum class FindRarity(val label: String) {
    COMMON("Common"),
    UNCOMMON("Uncommon"),
    RARE("Rare"),
    GRAIL("Grail");

    companion object {
        fun fromRaw(raw: String?): FindRarity =
            entries.firstOrNull { it.name.equals(raw, ignoreCase = true) } ?: COMMON
    }
}

enum class FindCondition(val label: String) {
    ROUGH("Rough"),
    FAIR("Fair"),
    GOOD("Good"),
    EXCELLENT("Excellent");

    companion object {
        fun fromRaw(raw: String?): FindCondition =
            entries.firstOrNull { it.name.equals(raw, ignoreCase = true) } ?: FAIR
    }
}

enum class FindStatus(val label: String) {
    SPOTTED("Spotted"),
    GRABBED("Grabbed"),
    LISTED("Listed"),
    SOLD("Sold");

    companion object {
        fun fromRaw(raw: String?): FindStatus =
            entries.firstOrNull { it.name.equals(raw, ignoreCase = true) } ?: SPOTTED
    }
}

enum class PileVerdict(val label: String) {
    STOP_NOW("Stop Now"),
    WORTH_CHECKING("Worth Checking"),
    SKIP_IT("Skip It");

    companion object {
        fun fromRaw(raw: String?): PileVerdict =
            entries.firstOrNull { it.name.equals(raw, ignoreCase = true) } ?: WORTH_CHECKING
    }
}

@Keep
@IgnoreExtraProperties
data class StashFind(
    @DocumentId val id: String = "",
    val userId: String = "",
    val name: String = "",
    val category: String = FindCategory.OTHER.name,
    val estimatedMinUsd: Long = 0L,
    val estimatedMaxUsd: Long = 0L,
    val soldPriceUsd: Long? = null,
    val rarity: String = FindRarity.COMMON.name,
    val condition: String = FindCondition.FAIR.name,
    val status: String = FindStatus.SPOTTED.name,
    val flipTip: String = "",
    val brandClue: String = "",
    val safetyNote: String = "",
    val notes: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
) {
    val categoryEnum: FindCategory get() = FindCategory.fromRaw(category)
    val rarityEnum: FindRarity get() = FindRarity.fromRaw(rarity)
    val conditionEnum: FindCondition get() = FindCondition.fromRaw(condition)
    val statusEnum: FindStatus get() = FindStatus.fromRaw(status)
    val midpointEstimate: Long get() = (estimatedMinUsd + estimatedMaxUsd) / 2L
}

@Keep
@IgnoreExtraProperties
data class ScanSummary(
    @DocumentId val id: String = "",
    val userId: String = "",
    val pileHeadline: String = "",
    val summary: String = "",
    val treasureCount: Long = 0L,
    val totalMinUsd: Long = 0L,
    val totalMaxUsd: Long = 0L,
    val verdict: String = PileVerdict.WORTH_CHECKING.name,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
) {
    val verdictEnum: PileVerdict get() = PileVerdict.fromRaw(verdict)
}

data class NormalizedBox(
    val top: Int,
    val left: Int,
    val bottom: Int,
    val right: Int
) {
    val centerXFraction: Float get() = ((left + right) / 2f / 1000f).coerceIn(0.05f, 0.95f)
    val centerYFraction: Float get() = ((top + bottom) / 2f / 1000f).coerceIn(0.05f, 0.95f)
    val leftFraction: Float get() = (left / 1000f).coerceIn(0f, 1f)
    val topFraction: Float get() = (top / 1000f).coerceIn(0f, 1f)
    val rightFraction: Float get() = (right / 1000f).coerceIn(0f, 1f)
    val bottomFraction: Float get() = (bottom / 1000f).coerceIn(0f, 1f)
}

data class DetectedTreasure(
    val id: String,
    val name: String,
    val category: FindCategory,
    val estimatedMinUsd: Long,
    val estimatedMaxUsd: Long,
    val rarity: FindRarity,
    val condition: FindCondition,
    val confidencePercent: Int,
    val whyValuable: String,
    val flipTip: String,
    val brandClue: String,
    val safetyNote: String,
    val box: NormalizedBox
)

data class PileScanResult(
    val pileHeadline: String,
    val summary: String,
    val verdict: PileVerdict,
    val safetyWarnings: List<String>,
    val skipItemsNote: String,
    val treasures: List<DetectedTreasure>,
    val totalMinUsd: Long,
    val totalMaxUsd: Long
)

enum class DropType(val label: String) {
    RETURN_LATER("Return Later"),
    FREE_PICKUP("Free Pickup");

    companion object {
        fun fromRaw(raw: String?): DropType =
            entries.firstOrNull { it.name.equals(raw, ignoreCase = true) } ?: RETURN_LATER
    }
}

enum class PinVisibility(val label: String) {
    PRIVATE("Private"),
    PUBLIC("Public");

    companion object {
        fun fromRaw(raw: String?): PinVisibility =
            entries.firstOrNull { it.name.equals(raw, ignoreCase = true) } ?: PRIVATE
    }
}

enum class PinStatus(val label: String) {
    AVAILABLE("Available"),
    CLAIMED("Claimed"),
    PICKED_UP("Picked Up");

    companion object {
        fun fromRaw(raw: String?): PinStatus =
            entries.firstOrNull { it.name.equals(raw, ignoreCase = true) } ?: AVAILABLE
    }
}

enum class MapSticker(
    val label: String,
    val emoji: String,
    val badgeColorHex: Long,
    val defaultCategory: FindCategory = FindCategory.OTHER
) {
    GEM("Hidden Gem", "💎", 0xFFD49B00, FindCategory.DECOR),
    FURNITURE("Furniture", "🛋️", 0xFFE82C7C, FindCategory.FURNITURE),
    LAMP("Lighting", "💡", 0xFFE69A00, FindCategory.LIGHTING),
    TECH("Tech / Game", "🎮", 0xFF6B4EFF, FindCategory.ELECTRONICS),
    TOOLS("Tools", "🧰", 0xFF0A5C26, FindCategory.TOOLS),
    HOT_BIN("Hot Bin", "🗑️", 0xFF02511B, FindCategory.OTHER),
    CURB_PILE("Curb Pile", "📦", 0xFFC9641B, FindCategory.OTHER),
    FASHION("Fashion", "👜", 0xFFFF4D97, FindCategory.FASHION),
    BOOKS("Books/Vinyl", "📚", 0xFF1F78D1, FindCategory.BOOKS),
    BIKE("Bike / Gear", "🚲", 0xFF5A9A12, FindCategory.SPORTS),
    NEEDS_TRUCK("Needs Truck", "🚚", 0xFFC92A56, FindCategory.FURNITURE),
    QUICK_FLIP("Quick Flip", "✨", 0xFFB81D78, FindCategory.OTHER);

    companion object {
        fun fromRaw(raw: String?): MapSticker =
            entries.firstOrNull { it.name.equals(raw, ignoreCase = true) } ?: GEM

        fun forCategory(category: FindCategory): MapSticker = when (category) {
            FindCategory.FURNITURE -> FURNITURE
            FindCategory.ELECTRONICS -> TECH
            FindCategory.LIGHTING -> LAMP
            FindCategory.TOOLS -> TOOLS
            FindCategory.DECOR -> GEM
            FindCategory.AUDIO_MEDIA -> BOOKS
            FindCategory.SPORTS -> BIKE
            FindCategory.BOOKS -> BOOKS
            FindCategory.FASHION -> FASHION
            FindCategory.OTHER -> CURB_PILE
        }
    }
}

@Keep
@IgnoreExtraProperties
data class PinDrop(
    @DocumentId val id: String = "",
    val userId: String = "",
    val title: String = "",
    val category: String = FindCategory.OTHER.name,
    val sticker: String = MapSticker.GEM.name,
    val dropType: String = DropType.RETURN_LATER.name,
    val visibility: String = PinVisibility.PRIVATE.name,
    val status: String = PinStatus.AVAILABLE.name,
    val latitude: Double = 0.0,
    val longitude: Double = 0.0,
    val locationHint: String = "",
    val notes: String = "",
    val estimatedMinUsd: Long = 0L,
    val estimatedMaxUsd: Long = 0L,
    val posterLabel: String = "Garbie Hunter",
    val claimedByUid: String? = null,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
) {
    val categoryEnum: FindCategory get() = FindCategory.fromRaw(category)
    val stickerEnum: MapSticker get() = MapSticker.fromRaw(sticker)
    val dropTypeEnum: DropType get() = DropType.fromRaw(dropType)
    val visibilityEnum: PinVisibility get() = PinVisibility.fromRaw(visibility)
    val statusEnum: PinStatus get() = PinStatus.fromRaw(status)
    val isPublic: Boolean get() = visibilityEnum == PinVisibility.PUBLIC
}

data class PinDraft(
    val title: String,
    val category: FindCategory,
    val estimatedMinUsd: Long,
    val estimatedMaxUsd: Long,
    val notes: String = "",
    val suggestedType: DropType = DropType.RETURN_LATER,
    val sticker: MapSticker = MapSticker.forCategory(category)
)

enum class PickupZoneType(
    val label: String,
    val shortLabel: String,
    val emoji: String,
    val colorHex: Long
) {
    TRASH("Regular Trash", "Trash", "🗑️", 0xFF0A5C26),
    BULK("Bulk / Heavy Pickup", "Bulk", "🛋️", 0xFFE82C7C),
    RECYCLING("Recycling", "Recycle", "♻️", 0xFF77BC1F),
    YARD_WASTE("Yard / Organic", "Yard", "🌿", 0xFF1F78D1);

    companion object {
        fun fromRaw(raw: String?): PickupZoneType =
            entries.firstOrNull { it.name.equals(raw, ignoreCase = true) } ?: TRASH
    }
}

enum class PickupFrequency(val label: String, val shortLabel: String) {
    WEEKLY("Every Week", "Weekly"),
    BIWEEKLY("Every 2 Weeks", "Biweekly"),
    MONTHLY_FIRST("1st of Month", "1st"),
    MONTHLY_SECOND("2nd of Month", "2nd"),
    MONTHLY_THIRD("3rd of Month", "3rd"),
    MONTHLY_FOURTH("4th of Month", "4th"),
    MONTHLY_LAST("Last of Month", "Last");

    companion object {
        fun fromRaw(raw: String?): PickupFrequency =
            entries.firstOrNull { it.name.equals(raw, ignoreCase = true) } ?: WEEKLY
    }
}

@Keep
@IgnoreExtraProperties
data class PickupZone(
    @DocumentId val id: String = "",
    val userId: String = "",
    val name: String = "",
    val zoneType: String = PickupZoneType.TRASH.name,
    val frequency: String = PickupFrequency.WEEKLY.name,
    val dayOfWeek: Int = 2, // java.util.Calendar constants: 1=Sun, 2=Mon, ..., 7=Sat
    val timeWindow: String = "",
    val notes: String = "",
    val latitude: Double = 0.0,
    val longitude: Double = 0.0,
    val radiusMeters: Long = 200L,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
) {
    val zoneTypeEnum: PickupZoneType get() = PickupZoneType.fromRaw(zoneType)
    val frequencyEnum: PickupFrequency get() = PickupFrequency.fromRaw(frequency)
}
