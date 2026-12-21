package io.github.jeysi2405.metery.data

enum class UtilityType(val unit: String) {
    ELECTRIC("kWh"),
    WATER("m³");

    companion object {
        fun fromString(raw: String?): UtilityType =
            if (raw.equals("water", ignoreCase = true)) WATER else ELECTRIC
    }
}

enum class BracketChargeMode {
    PER_UNIT,
    FLAT_MINIMUM,
    TIER_RATE_ALL;

    companion object {
        fun fromString(raw: String?): BracketChargeMode = when (raw?.lowercase()) {
            "flat_minimum" -> FLAT_MINIMUM
            "tier_rate_all" -> TIER_RATE_ALL
            else -> PER_UNIT
        }
    }
}

enum class ComponentCalcMethod {
    PER_UNIT,
    FIXED_MONTHLY,
    PCT_OF_BASIC;

    companion object {
        fun fromString(raw: String?): ComponentCalcMethod = when (raw?.lowercase()) {
            "fixed_monthly" -> FIXED_MONTHLY
            "pct_of_basic" -> PCT_OF_BASIC
            else -> PER_UNIT
        }
    }
}

data class RateBracket(
    val id: String,
    val bracketGroup: String, // "basic" or "distribution"
    val minUsage: Double,
    val maxUsage: Double?, // null = unlimited
    val chargeMode: BracketChargeMode,
    val rate: Double
)

data class RateComponent(
    val id: String,
    val code: String,
    val label: String,
    val calcMethod: ComponentCalcMethod,
    val rateValue: Double,
    val isVatable: Boolean,
    val conditionFlag: String? = null // "has_sewer_connection", "non_lifeline"
)

data class RateSchedule(
    val id: String,
    val providerSlug: String, // "meralco", "maynilad", "manila_water"
    val providerName: String,
    val utilityType: UtilityType,
    val effectiveLabel: String,
    val vatPercent: Double = 12.0,
    val headlineRate: Double? = null,
    val isOverride: Boolean = false,
    val brackets: List<RateBracket>,
    val components: List<RateComponent>
)

data class Meter(
    val id: String,
    val label: String,
    val providerSlug: String,
    val utilityType: UtilityType,
    val billingCutoffDay: Int,
    val hasSewerConnection: Boolean = false,
    val isLifelineEligible: Boolean = false,
    val isSubmeter: Boolean = false,
    val customRateOverride: Double? = null
)

data class MeterReading(
    val id: String,
    val meterId: String,
    val readingValue: Double,
    val readingDateMillis: Long,
    val photoFileName: String? = null,
    val notes: String = ""
)

data class Appliance(
    val id: String,
    val name: String,
    val wattage: Int,
    val avgHoursPerDay: Double,
    val quantity: Int = 1
)

data class BillLineItem(
    val code: String,
    val label: String,
    val amount: Double,
    val detail: String = ""
)

data class BillBreakdown(
    val usage: Double,
    val unit: String,
    val subtotalVatable: Double,
    val subtotalNonVatable: Double,
    val vatAmount: Double,
    val discountAmount: Double,
    val total: Double,
    val effectiveRatePerUnit: Double,
    val lineItems: List<BillLineItem>,
    val isCustomOverride: Boolean = false
)

data class WeeklyBucket(
    val label: String,
    val dateLabel: String,
    val delta: Double,
    val dailyAvg: Double,
    val isLatest: Boolean
)

data class CycleMetrics(
    val meterId: String,
    val daysRemaining: Int,
    val startReading: Double,
    val latestReading: Double,
    val usageSoFar: Double,
    val dailyAvg: Double,
    val projectedUsage: Double,
    val currentBill: BillBreakdown,
    val projectedBill: BillBreakdown,
    val weeklyDeltaPct: Double?,
    val isSpike: Boolean,
    val weeklyBuckets: List<WeeklyBucket>,
    val readingCount: Int
)

data class MeteryState(
    val meters: List<Meter> = emptyList(),
    val readings: List<MeterReading> = emptyList(),
    val appliances: List<Appliance> = emptyList(),
    val rateSchedules: List<RateSchedule> = emptyList()
)
