package com.example.data.model.farm

import com.google.firebase.Timestamp
import com.google.firebase.firestore.Exclude
import com.google.firebase.firestore.IgnoreExtraProperties
import com.google.firebase.firestore.PropertyName
import com.google.firebase.firestore.ServerTimestamp

enum class AreaUnit(val code: String, val labelEn: String, val labelMr: String) {
    ACRES("ACRES", "Acres", "एकर"),
    HECTARES("HECTARES", "Hectares", "हेक्टर"),
    GUNTHA("GUNTHA", "Guntha", "गुंठा");

    fun toAcres(value: Double): Double = when (this) {
        ACRES -> value
        HECTARES -> value * 2.47105
        GUNTHA -> value / 40.0
    }

    fun fromAcres(acres: Double): Double = when (this) {
        ACRES -> acres
        HECTARES -> acres / 2.47105
        GUNTHA -> acres * 40.0
    }

    companion object {
        fun fromString(value: String): AreaUnit =
            values().firstOrNull { it.name.equals(value, ignoreCase = true) } ?: ACRES
    }
}

enum class FarmManagementType(val code: String, val labelEn: String, val labelMr: String) {
    OWNER_MANAGED("OWNER_MANAGED", "Owner Managed", "स्वतः व्यवस्थापित"),
    PARTNER_MANAGED("PARTNER_MANAGED", "Partner Managed (Batai)", "बटाई / भागीदारी व्यवस्थापित");

    companion object {
        fun fromString(value: String): FarmManagementType =
            values().firstOrNull { it.name.equals(value, ignoreCase = true) } ?: OWNER_MANAGED
    }
}

@IgnoreExtraProperties
data class Farm(
    val id: String = "",
    val ownerId: String = "",
    val farmName: String = "",
    val totalArea: Double = 0.0,
    val areaUnit: String = AreaUnit.ACRES.name,
    val plotCount: Int = 0,
    val location: String = "",
    val notes: String = "",
    val managementType: String = FarmManagementType.OWNER_MANAGED.name,
    @get:PropertyName("isArchived") @field:PropertyName("isArchived") val isArchived: Boolean = false,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
) {
    @get:Exclude val unitEnum: AreaUnit get() = AreaUnit.fromString(areaUnit)
    @get:Exclude val totalAreaInAcres: Double get() = unitEnum.toAcres(totalArea)
}

@IgnoreExtraProperties
data class Plot(
    val id: String = "",
    val farmId: String = "",
    val ownerId: String = "",
    val name: String = "",
    val area: Double = 0.0,
    val unit: String = AreaUnit.ACRES.name,
    val notes: String = "",
    @get:PropertyName("isArchived") @field:PropertyName("isArchived") val isArchived: Boolean = false,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
) {
    @get:Exclude val unitEnum: AreaUnit get() = AreaUnit.fromString(unit)
    @get:Exclude val areaInAcres: Double get() = unitEnum.toAcres(area)
}

enum class SessionSeason(val code: String, val labelEn: String, val labelMr: String) {
    KHARIF("KHARIF", "Kharif (Monsoon)", "खरीप (पावसाळी)"),
    RABI("RABI", "Rabi (Winter)", "रब्बी (हिवाळी)"),
    SUMMER("SUMMER", "Summer (Zaid)", "उन्हाळी (झैद)");

    companion object {
        fun fromString(value: String): SessionSeason =
            values().firstOrNull { it.name.equals(value, ignoreCase = true) } ?: KHARIF
    }
}

enum class CropMode(val code: String, val labelEn: String, val labelMr: String) {
    SINGLE("SINGLE", "Single Crop", "एकल पीक"),
    INTERCROP("INTERCROP", "Intercrop", "आंतरपीक");

    companion object {
        fun fromString(value: String): CropMode =
            values().firstOrNull { it.name.equals(value, ignoreCase = true) } ?: SINGLE
    }
}

enum class SessionStatus(val code: String, val labelEn: String, val labelMr: String) {
    PLANNING("PLANNING", "Planning", "नियोजन"),
    ACTIVE("ACTIVE", "Active / Sown", "चालू पीक"),
    COMPLETED("COMPLETED", "Completed / Harvested", "कापणी पूर्ण"),
    ARCHIVED("ARCHIVED", "Archived", "अभिलेखात जमा");

    companion object {
        fun fromString(value: String): SessionStatus =
            values().firstOrNull { it.name.equals(value, ignoreCase = true) } ?: PLANNING
    }
}

enum class CropStatus(val code: String, val labelEn: String, val labelMr: String) {
    PLANNED("PLANNED", "Planned", "नियोजित"),
    SOWN("SOWN", "Sown", "पेरणी झाली"),
    GROWING("GROWING", "Growing / Vegetative", "वाढ अवस्था"),
    HARVESTED("HARVESTED", "Harvested", "काढणी झाली"),
    COMPLETED("COMPLETED", "Completed", "पूर्ण झाले"),
    FAILED("FAILED", "Failed", "नुकसान झाले");

    companion object {
        fun fromString(value: String): CropStatus =
            values().firstOrNull { it.name.equals(value, ignoreCase = true) } ?: PLANNED
    }
}

@IgnoreExtraProperties
data class FarmSession(
    val id: String = "",
    val ownerId: String = "",
    val farmId: String = "",
    val plotId: String? = null,
    val sessionName: String = "",
    val season: String = SessionSeason.KHARIF.name,
    val sowingDateMillis: Long = System.currentTimeMillis(),
    val cropMode: String = CropMode.SINGLE.name,
    val status: String = SessionStatus.PLANNING.name,
    val intercropRatio: String? = null, // e.g. "6:1"
    val notes: String = "",
    @get:PropertyName("isArchived") @field:PropertyName("isArchived") val isArchived: Boolean = false,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@IgnoreExtraProperties
data class SessionCrop(
    val id: String = "",
    val ownerId: String = "",
    val sessionId: String = "",
    val farmId: String = "",
    val plotId: String? = null,
    val cropId: String = "", // Stable crop identifier (e.g. "soybean", "tur_pigeonpea")
    val cropName: String = "",
    val variety: String = "",
    val allocatedArea: Double = 0.0,
    val unit: String = AreaUnit.ACRES.name,
    val sowingDateMillis: Long = System.currentTimeMillis(),
    val expectedDurationDays: Int = 100,
    val expectedHarvestDateMillis: Long = System.currentTimeMillis() + (100L * 24 * 60 * 60 * 1000),
    val actualHarvestDateMillis: Long? = null,
    val status: String = CropStatus.PLANNED.name,
    val notes: String = "",
    @get:PropertyName("isLocked") @field:PropertyName("isLocked") val isLocked: Boolean = false,
    @get:PropertyName("isArchived") @field:PropertyName("isArchived") val isArchived: Boolean = false,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
) {
    @get:Exclude val unitEnum: AreaUnit get() = AreaUnit.fromString(unit)
    @get:Exclude val isCompletedOrLocked: Boolean
        get() = isLocked || status.equals(CropStatus.COMPLETED.name, ignoreCase = true)
}

data class StandardCrop(
    val id: String,
    val nameEn: String,
    val nameMr: String,
    val defaultVariety: String,
    val typicalDurationDays: Int
)

object StandardCropCatalog {
    val crops = listOf(
        StandardCrop("soybean", "Soybean", "सोयाबीन", "JS 335 / KDS 726", 100),
        StandardCrop("tur_pigeonpea", "Tur (Pigeonpea)", "तूर", "BDN 711 / Maruti", 160),
        StandardCrop("cotton", "Cotton", "कापूस", "Bt Cotton / Ajeet 155", 165),
        StandardCrop("sugarcane", "Sugarcane", "ऊस", "Co 86032 / Phule 265", 365),
        StandardCrop("onion", "Onion", "कांदा", "Bhima Super / Gavran", 115),
        StandardCrop("wheat", "Wheat", "गहू", "Lokwan / GW 496", 110),
        StandardCrop("gram_chana", "Gram (Chana)", "हरभरा (चना)", "Vijay / Digvijay", 105),
        StandardCrop("maize", "Maize (Corn)", "मका", "Pioneer / Rajarshi", 100),
        StandardCrop("groundnut", "Groundnut", "भुईमूग", "TAG 24 / Phule Unnati", 110),
        StandardCrop("bajra", "Bajra (Pearl Millet)", "बाजरी", "Shraddha / Shanti", 85)
    )

    fun findById(id: String): StandardCrop? = crops.firstOrNull { it.id == id }
}
