package io.github.jeysi2405.metery.data

import java.util.Calendar
import java.util.UUID

object Seeds {
    fun defaultRateSchedules(): List<RateSchedule> = listOf(
        RateSchedule(
            id = "meralco",
            providerSlug = "meralco",
            providerName = "Meralco",
            utilityType = UtilityType.ELECTRIC,
            effectiveLabel = "Dec 2026 Reference",
            vatPercent = 12.0,
            headlineRate = 15.551,
            brackets = listOf(
                RateBracket("m-d-1", "distribution", 0.0, 200.0, BracketChargeMode.TIER_RATE_ALL, 1.0404),
                RateBracket("m-d-2", "distribution", 200.001, 300.0, BracketChargeMode.TIER_RATE_ALL, 1.3806),
                RateBracket("m-d-3", "distribution", 300.001, 400.0, BracketChargeMode.TIER_RATE_ALL, 1.7209),
                RateBracket("m-d-4", "distribution", 400.001, null, BracketChargeMode.TIER_RATE_ALL, 2.1627),
            ),
            components = listOf(
                RateComponent("m-c-gen", "generation", "Generation Charge", ComponentCalcMethod.PER_UNIT, 9.254, true),
                RateComponent("m-c-trans", "transmission", "Transmission Charge", ComponentCalcMethod.PER_UNIT, 1.312, true),
                RateComponent("m-c-loss", "system_loss", "System Loss Charge", ComponentCalcMethod.PER_UNIT, 0.785, true),
                RateComponent("m-c-supply", "supply", "Supply Charge", ComponentCalcMethod.PER_UNIT, 0.4979, true),
                RateComponent("m-c-meter", "metering", "Metering Charge", ComponentCalcMethod.PER_UNIT, 0.3401, true),
                RateComponent("m-c-fixed", "retail_fixed", "Fixed Supply & Metering", ComponentCalcMethod.FIXED_MONTHLY, 21.38, true),
                RateComponent("m-c-univ", "universal", "Universal Charges & FiT-All", ComponentCalcMethod.PER_UNIT, 0.562, false),
                RateComponent("m-c-life", "lifeline_subsidy", "Lifeline & Senior Subsidy", ComponentCalcMethod.PER_UNIT, 0.015, false, "non_lifeline"),
            )
        ),
        RateSchedule(
            id = "maynilad",
            providerSlug = "maynilad",
            providerName = "Maynilad",
            utilityType = UtilityType.WATER,
            effectiveLabel = "Q4 2026 Reference",
            vatPercent = 12.0,
            brackets = listOf(
                RateBracket("myn-1", "basic", 0.0, 10.0, BracketChargeMode.FLAT_MINIMUM, 141.0),
                RateBracket("myn-2", "basic", 11.0, 20.0, BracketChargeMode.PER_UNIT, 39.3),
                RateBracket("myn-3", "basic", 21.0, 40.0, BracketChargeMode.PER_UNIT, 56.2),
                RateBracket("myn-4", "basic", 41.0, 60.0, BracketChargeMode.PER_UNIT, 74.1),
                RateBracket("myn-5", "basic", 61.0, 80.0, BracketChargeMode.PER_UNIT, 86.5),
                RateBracket("myn-6", "basic", 81.0, 100.0, BracketChargeMode.PER_UNIT, 91.2),
                RateBracket("myn-7", "basic", 101.0, null, BracketChargeMode.PER_UNIT, 96.4),
            ),
            components = listOf(
                RateComponent("myn-c-env", "env_charge", "Environmental Charge", ComponentCalcMethod.PCT_OF_BASIC, 25.0, true),
                RateComponent("myn-c-sew", "sewerage", "Sewerage Charge", ComponentCalcMethod.PCT_OF_BASIC, 20.0, true, "has_sewer_connection"),
                RateComponent("myn-c-fcda", "fcda", "FCDA Adjustment", ComponentCalcMethod.PER_UNIT, 0.08, true),
                RateComponent("myn-c-msc", "msc", "Maintenance Service Charge (1/2\")", ComponentCalcMethod.FIXED_MONTHLY, 1.5, true),
            )
        ),
        RateSchedule(
            id = "manila_water",
            providerSlug = "manila_water",
            providerName = "Manila Water",
            utilityType = UtilityType.WATER,
            effectiveLabel = "Q4 2026 Reference",
            vatPercent = 12.0,
            brackets = listOf(
                RateBracket("mw-1", "basic", 0.0, 10.0, BracketChargeMode.FLAT_MINIMUM, 207.5),
                RateBracket("mw-2", "basic", 11.0, 20.0, BracketChargeMode.PER_UNIT, 24.9),
                RateBracket("mw-3", "basic", 21.0, 40.0, BracketChargeMode.PER_UNIT, 47.8),
                RateBracket("mw-4", "basic", 41.0, 60.0, BracketChargeMode.PER_UNIT, 63.4),
                RateBracket("mw-5", "basic", 61.0, 80.0, BracketChargeMode.PER_UNIT, 74.2),
                RateBracket("mw-6", "basic", 81.0, 100.0, BracketChargeMode.PER_UNIT, 78.6),
                RateBracket("mw-7", "basic", 101.0, null, BracketChargeMode.PER_UNIT, 82.9),
            ),
            components = listOf(
                RateComponent("mw-c-env", "env_charge", "Environmental Charge", ComponentCalcMethod.PCT_OF_BASIC, 30.0, true),
                RateComponent("mw-c-sew", "sewerage", "Sewerage Charge", ComponentCalcMethod.PCT_OF_BASIC, 33.0, true, "has_sewer_connection"),
                RateComponent("mw-c-fcda", "fcda", "FCDA Adjustment", ComponentCalcMethod.PER_UNIT, 0.46, true),
                RateComponent("mw-c-msc", "msc", "Maintenance Service Charge (1/2\")", ComponentCalcMethod.FIXED_MONTHLY, 1.5, true),
            )
        )
    )

    private fun daysAgoMillis(days: Int): Long {
        val cal = Calendar.getInstance()
        cal.set(Calendar.HOUR_OF_DAY, 9)
        cal.set(Calendar.MINUTE, 0)
        cal.set(Calendar.SECOND, 0)
        cal.set(Calendar.MILLISECOND, 0)
        cal.add(Calendar.DAY_OF_YEAR, -days)
        return cal.timeInMillis
    }

    fun demoState(): MeteryState {
        val elecId = "meter-elec-main"
        val waterId = "meter-water-main"
        return MeteryState(
            meters = listOf(
                Meter(
                    id = elecId,
                    label = "Main Electric",
                    providerSlug = "meralco",
                    utilityType = UtilityType.ELECTRIC,
                    billingCutoffDay = 25
                ),
                Meter(
                    id = waterId,
                    label = "Main Water",
                    providerSlug = "maynilad",
                    utilityType = UtilityType.WATER,
                    billingCutoffDay = 15
                )
            ),
            readings = listOf(
                MeterReading("r-e-1", elecId, 4820.0, daysAgoMillis(21), notes = "Previous bill ending"),
                MeterReading("r-e-2", elecId, 4882.5, daysAgoMillis(14)),
                MeterReading("r-e-3", elecId, 4948.0, daysAgoMillis(7)),
                MeterReading("r-e-4", elecId, 5018.4, daysAgoMillis(0), notes = "Morning check"),
                MeterReading("r-w-1", waterId, 1210.0, daysAgoMillis(21), notes = "Previous bill ending"),
                MeterReading("r-w-2", waterId, 1214.2, daysAgoMillis(14)),
                MeterReading("r-w-3", waterId, 1218.5, daysAgoMillis(7)),
                MeterReading("r-w-4", waterId, 1225.4, daysAgoMillis(0), notes = "Check toilet flapper"),
            ),
            appliances = listOf(
                Appliance("app-ac", "Inverter Split AC (1.5 HP)", 1100, 6.0, 1),
                Appliance("app-ref", "Inverter Refrigerator", 120, 24.0, 1),
                Appliance("app-fan", "Electric Stand Fan", 60, 10.0, 2),
                Appliance("app-rice", "Rice Cooker", 700, 1.0, 1),
            ),
            rateSchedules = defaultRateSchedules()
        )
    }

    fun newId(prefix: String): String = "$prefix-${UUID.randomUUID()}"
}
