package com.example.data.model.irrigation

import com.google.firebase.Timestamp
import com.google.firebase.firestore.Exclude
import com.google.firebase.firestore.IgnoreExtraProperties
import com.google.firebase.firestore.PropertyName
import com.google.firebase.firestore.ServerTimestamp

enum class IrrigationMethod(val code: String, val labelEn: String, val labelMr: String) {
    SPRINKLER("SPRINKLER", "Sprinkler", "तुषार सिंचन"),
    DRIP("DRIP", "Drip Irrigation", "ठिबक सिंचन"),
    FLOOD("FLOOD", "Flood / Channel", "पाट पाणी (पाटाने)"),
    OTHER("OTHER", "Other / Manual", "इतर");

    companion object {
        fun fromString(value: String): IrrigationMethod =
            values().firstOrNull { it.name.equals(value, ignoreCase = true) || it.code.equals(value, ignoreCase = true) }
                ?: DRIP
    }
}

enum class WaterSource(val code: String, val labelEn: String, val labelMr: String) {
    WELL("WELL", "Open Well", "विहीर"),
    BOREWELL("BOREWELL", "Borewell", "बोअरवेल"),
    CANAL("CANAL", "Canal Water", "कालवा"),
    RIVER("RIVER", "River / Stream", "नदी / ओढा"),
    POND("POND", "Farm Pond / Shettale", "शेततळे"),
    OTHER("OTHER", "Other Source", "इतर मूळ स्रोत");

    companion object {
        fun fromString(value: String): WaterSource =
            values().firstOrNull { it.name.equals(value, ignoreCase = true) || it.code.equals(value, ignoreCase = true) }
                ?: WELL
    }
}

enum class IrrigationDurationUnit(val code: String, val labelEn: String, val labelMr: String) {
    HOURS("HOURS", "Hours", "तास"),
    MINUTES("MINUTES", "Minutes", "मिनिटे"),
    DAYS("DAYS", "Days", "दिवस");

    companion object {
        fun fromString(value: String): IrrigationDurationUnit =
            values().firstOrNull { it.name.equals(value, ignoreCase = true) || it.code.equals(value, ignoreCase = true) }
                ?: HOURS
    }
}

enum class WaterQuantityUnit(val code: String, val labelEn: String, val labelMr: String) {
    LITERS("LITERS", "Liters", "लिटर"),
    GALLONS("GALLONS", "Gallons", "गॅलन"),
    ACRE_INCHES("ACRE_INCHES", "Acre Inches", "एकर इंच");

    companion object {
        fun fromString(value: String): WaterQuantityUnit =
            values().firstOrNull { it.name.equals(value, ignoreCase = true) || it.code.equals(value, ignoreCase = true) }
                ?: LITERS
    }
}

@IgnoreExtraProperties
data class IrrigationRecord(
    val id: String = "",
    val ownerUid: String = "",
    val farmId: String = "",
    val farmName: String = "",
    val plotId: String? = null,
    val plotName: String? = null,
    val farmSessionId: String? = null,
    val sessionName: String? = null,
    val cropId: String? = null,
    val cropName: String? = null,
    val irrigationDateMillis: Long = System.currentTimeMillis(),
    val method: String = IrrigationMethod.DRIP.name,
    val waterSource: String = WaterSource.WELL.name,
    val duration: Double = 2.0,
    val durationUnit: String = IrrigationDurationUnit.HOURS.name,
    val waterQuantity: Double? = null,
    val quantityUnit: String? = null,
    @get:PropertyName("isQuantityMeasured") @field:PropertyName("isQuantityMeasured") val isQuantityMeasured: Boolean = false,
    val pumpEquipment: String = "",
    val costAmountPaise: Long = 0L,
    val costPayer: String = "OWNER", // "OWNER" or "PARTNER"
    val linkedExpenseId: String? = null,
    val notes: String = "",
    val status: String = "ACTIVE", // "ACTIVE", "VOIDED"
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
) {
    @get:Exclude val methodEnum: IrrigationMethod get() = IrrigationMethod.fromString(method)
    @get:Exclude val waterSourceEnum: WaterSource get() = WaterSource.fromString(waterSource)
    @get:Exclude val durationUnitEnum: IrrigationDurationUnit get() = IrrigationDurationUnit.fromString(durationUnit)
    @get:Exclude val quantityUnitEnum: WaterQuantityUnit? get() = quantityUnit?.let { WaterQuantityUnit.fromString(it) }
    @get:Exclude val costAmountRupees: Double get() = costAmountPaise / 100.0
    @get:Exclude val isActive: Boolean get() = status == "ACTIVE"
}
