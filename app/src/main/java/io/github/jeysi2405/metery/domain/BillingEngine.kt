package io.github.jeysi2405.metery.domain

import io.github.jeysi2405.metery.data.Appliance
import io.github.jeysi2405.metery.data.BillBreakdown
import io.github.jeysi2405.metery.data.BillLineItem
import io.github.jeysi2405.metery.data.BracketChargeMode
import io.github.jeysi2405.metery.data.ComponentCalcMethod
import io.github.jeysi2405.metery.data.CycleMetrics
import io.github.jeysi2405.metery.data.Meter
import io.github.jeysi2405.metery.data.MeterReading
import io.github.jeysi2405.metery.data.RateSchedule
import io.github.jeysi2405.metery.data.UtilityType
import io.github.jeysi2405.metery.data.WeeklyBucket
import java.text.NumberFormat
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale
import kotlin.math.abs
import kotlin.math.max
import kotlin.math.min
import kotlin.math.roundToLong

object BillingEngine {
    private const val MS_PER_DAY = 86_400_000L

    private fun round2(v: Double): Double = (v * 100.0).roundToLong() / 100.0

    fun formatPhp(amount: Double): String {
        val nf = NumberFormat.getNumberInstance(Locale("en", "PH")).apply {
            minimumFractionDigits = 2
            maximumFractionDigits = 2
        }
        return if (amount < 0) "-₱${nf.format(abs(amount))}" else "₱${nf.format(amount)}"
    }

    fun formatNumber(value: Double, decimals: Int = 1): String {
        val nf = NumberFormat.getNumberInstance(Locale("en", "PH")).apply {
            minimumFractionDigits = decimals
            maximumFractionDigits = decimals
        }
        return nf.format(value)
    }

    fun formatShortDate(millis: Long): String {
        val sdf = SimpleDateFormat("MMM d", Locale.US)
        return sdf.format(Date(millis))
    }

    fun formatFullDate(millis: Long): String {
        val sdf = SimpleDateFormat("MMM d, yyyy", Locale.US)
        return sdf.format(Date(millis))
    }

    private fun computeCustom(usage: Double, unit: String, ratePerUnit: Double): BillBreakdown {
        val safeUsage = max(0.0, usage)
        val total = round2(safeUsage * ratePerUnit)
        return BillBreakdown(
            usage = safeUsage,
            unit = unit,
            subtotalVatable = total,
            subtotalNonVatable = 0.0,
            vatAmount = 0.0,
            discountAmount = 0.0,
            total = total,
            effectiveRatePerUnit = if (safeUsage > 0) total / safeUsage else ratePerUnit,
            lineItems = listOf(
                BillLineItem(
                    code = "custom_flat",
                    label = "Custom Rate Override",
                    amount = total,
                    detail = "${"%.1f".format(safeUsage)} $unit × ₱${"%.4f".format(ratePerUnit)}"
                )
            ),
            isCustomOverride = true
        )
    }

    fun computeElectricBill(
        usageKwh: Double,
        schedule: RateSchedule,
        isLifelineEligible: Boolean = false,
        customRateOverride: Double? = null
    ): BillBreakdown {
        val usage = max(0.0, usageKwh)
        if (customRateOverride != null && customRateOverride > 0) {
            return computeCustom(usage, "kWh", customRateOverride)
        }

        val items = mutableListOf<BillLineItem>()
        var vatable = 0.0
        var nonVatable = 0.0

        val distBrackets = schedule.brackets
            .filter { it.bracketGroup == "distribution" }
            .sortedBy { it.minUsage }

        var matched = distBrackets.firstOrNull()
        for (b in distBrackets) {
            val withinMin = usage >= b.minUsage
            val withinMax = b.maxUsage == null || usage <= b.maxUsage
            if (withinMin && withinMax) {
                matched = b
                break
            }
            if (b.maxUsage == null || usage > b.maxUsage) {
                matched = b
            }
        }

        if (matched != null) {
            val amount = round2(usage * matched.rate)
            val tierLabel = if (matched.maxUsage == null) {
                "> ${matched.minUsage.toInt()} kWh tier"
            } else {
                "${matched.minUsage.toInt()}–${matched.maxUsage.toInt()} kWh tier"
            }
            items += BillLineItem(
                code = "distribution",
                label = "Distribution Charge",
                amount = amount,
                detail = "${"%.1f".format(usage)} kWh × ₱${"%.4f".format(matched.rate)} ($tierLabel)"
            )
            vatable += amount
        }

        for (comp in schedule.components) {
            if (comp.conditionFlag == "non_lifeline" && isLifelineEligible && usage <= 100.0) continue
            val (amount, detail) = when (comp.calcMethod) {
                ComponentCalcMethod.PER_UNIT ->
                    round2(usage * comp.rateValue) to "${"%.1f".format(usage)} kWh × ₱${"%.4f".format(comp.rateValue)}"
                ComponentCalcMethod.FIXED_MONTHLY ->
                    (if (usage > 0) round2(comp.rateValue) else 0.0) to "Fixed monthly"
                ComponentCalcMethod.PCT_OF_BASIC -> 0.0 to ""
            }
            if (amount == 0.0) continue
            items += BillLineItem(comp.code, comp.label, amount, detail)
            if (comp.isVatable) vatable += amount else nonVatable += amount
        }

        var discount = 0.0
        if (isLifelineEligible && usage > 0 && usage <= 100.0) {
            val pct = when {
                usage <= 50.0 -> 1.0
                usage <= 70.0 -> 0.35
                else -> 0.20
            }
            discount = round2(vatable * pct)
            items += BillLineItem(
                code = "lifeline_discount",
                label = "Lifeline Discount (${(pct * 100).toInt()}%)",
                amount = -discount,
                detail = "Qualified ≤ 100 kWh"
            )
        }

        val vatableAfter = max(0.0, vatable - discount)
        val vat = round2(vatableAfter * (schedule.vatPercent / 100.0))
        if (vat > 0) {
            items += BillLineItem("vat", "VAT (${schedule.vatPercent.toInt()}%)", vat, "${schedule.vatPercent.toInt()}% of ₱${"%.2f".format(vatableAfter)}")
        }

        val total = round2(max(0.0, vatableAfter + nonVatable + vat))
        return BillBreakdown(
            usage = usage,
            unit = "kWh",
            subtotalVatable = round2(vatableAfter),
            subtotalNonVatable = round2(nonVatable),
            vatAmount = vat,
            discountAmount = discount,
            total = total,
            effectiveRatePerUnit = if (usage > 0) total / usage else (schedule.headlineRate ?: 15.55),
            lineItems = items
        )
    }

    fun computeWaterBill(
        usageM3: Double,
        schedule: RateSchedule,
        hasSewerConnection: Boolean = false,
        customRateOverride: Double? = null
    ): BillBreakdown {
        val usage = max(0.0, usageM3)
        if (customRateOverride != null && customRateOverride > 0) {
            return computeCustom(usage, "m³", customRateOverride)
        }

        val items = mutableListOf<BillLineItem>()
        val basicBrackets = schedule.brackets
            .filter { it.bracketGroup == "basic" }
            .sortedBy { it.minUsage }

        var basicCharge = 0.0
        for (b in basicBrackets) {
            when (b.chargeMode) {
                BracketChargeMode.FLAT_MINIMUM -> {
                    if (usage > 0 || b.minUsage == 0.0) basicCharge += b.rate
                }
                BracketChargeMode.PER_UNIT -> {
                    val lower = b.minUsage - 1.0
                    if (usage > lower) {
                        val upper = if (b.maxUsage == null) usage else min(usage, b.maxUsage)
                        basicCharge += max(0.0, upper - lower) * b.rate
                    }
                }
                BracketChargeMode.TIER_RATE_ALL -> Unit
            }
        }
        basicCharge = round2(basicCharge)
        items += BillLineItem("basic_charge", "Basic Charge (Progressive)", basicCharge, "Tiered across ${"%.1f".format(usage)} m³")

        var vatable = basicCharge
        var nonVatable = 0.0

        for (comp in schedule.components) {
            if (comp.conditionFlag == "has_sewer_connection" && !hasSewerConnection) continue
            val (amount, detail) = when (comp.calcMethod) {
                ComponentCalcMethod.PCT_OF_BASIC ->
                    round2(basicCharge * (comp.rateValue / 100.0)) to "${comp.rateValue.toInt()}% of Basic Charge"
                ComponentCalcMethod.PER_UNIT ->
                    round2(usage * comp.rateValue) to "${"%.1f".format(usage)} m³ × ₱${"%.2f".format(comp.rateValue)}"
                ComponentCalcMethod.FIXED_MONTHLY ->
                    (if (usage > 0) round2(comp.rateValue) else 0.0) to "Fixed monthly"
            }
            if (amount == 0.0) continue
            items += BillLineItem(comp.code, comp.label, amount, detail)
            if (comp.isVatable) vatable += amount else nonVatable += amount
        }

        val vat = round2(vatable * (schedule.vatPercent / 100.0))
        items += BillLineItem("vat", "VAT (${schedule.vatPercent.toInt()}%)", vat, "${schedule.vatPercent.toInt()}% of ₱${"%.2f".format(vatable)}")
        val total = round2(max(0.0, vatable + nonVatable + vat))

        return BillBreakdown(
            usage = usage,
            unit = "m³",
            subtotalVatable = round2(vatable),
            subtotalNonVatable = round2(nonVatable),
            vatAmount = vat,
            discountAmount = 0.0,
            total = total,
            effectiveRatePerUnit = if (usage > 0) total / usage else 0.0,
            lineItems = items
        )
    }

    fun computeBill(usage: Double, meter: Meter, schedule: RateSchedule): BillBreakdown =
        if (meter.utilityType == UtilityType.ELECTRIC) {
            computeElectricBill(usage, schedule, meter.isLifelineEligible, meter.customRateOverride)
        } else {
            computeWaterBill(usage, schedule, meter.hasSewerConnection, meter.customRateOverride)
        }

    fun computeCycleMetrics(
        meter: Meter,
        allReadings: List<MeterReading>,
        schedule: RateSchedule,
        nowMillis: Long = System.currentTimeMillis()
    ): CycleMetrics {
        val sorted = allReadings.filter { it.meterId == meter.id }.sortedBy { it.readingDateMillis }

        val calNow = Calendar.getInstance().apply { timeInMillis = nowMillis }
        val cutoff = meter.billingCutoffDay.coerceIn(1, 28)
        val calStart = Calendar.getInstance().apply {
            timeInMillis = nowMillis
            set(Calendar.HOUR_OF_DAY, 0); set(Calendar.MINUTE, 0); set(Calendar.SECOND, 0); set(Calendar.MILLISECOND, 0)
            if (calNow.get(Calendar.DAY_OF_MONTH) >= cutoff) {
                set(Calendar.DAY_OF_MONTH, cutoff)
            } else {
                add(Calendar.MONTH, -1)
                set(Calendar.DAY_OF_MONTH, cutoff)
            }
        }
        val calEnd = (calStart.clone() as Calendar).apply { add(Calendar.MONTH, 1) }
        val daysTotal = max(28, ((calEnd.timeInMillis - calStart.timeInMillis) / MS_PER_DAY).toInt())
        val daysRemaining = max(0, ((calEnd.timeInMillis - nowMillis) / MS_PER_DAY).toInt())

        if (sorted.isEmpty()) {
            val empty = computeBill(0.0, meter, schedule)
            return CycleMetrics(
                meterId = meter.id,
                daysRemaining = daysRemaining,
                startReading = 0.0,
                latestReading = 0.0,
                usageSoFar = 0.0,
                dailyAvg = 0.0,
                projectedUsage = 0.0,
                currentBill = empty,
                projectedBill = empty,
                weeklyDeltaPct = null,
                isSpike = false,
                weeklyBuckets = emptyList(),
                readingCount = 0
            )
        }

        val buckets = mutableListOf<WeeklyBucket>()
        for (i in 1 until sorted.size) {
            val prev = sorted[i - 1]
            val curr = sorted[i]
            val delta = max(0.0, round2(curr.readingValue - prev.readingValue))
            val days = max(1, ((curr.readingDateMillis - prev.readingDateMillis) / MS_PER_DAY).toInt())
            buckets += WeeklyBucket(
                label = "W$i",
                dateLabel = formatShortDate(curr.readingDateMillis),
                delta = delta,
                dailyAvg = delta / days,
                isLatest = i == sorted.lastIndex
            )
        }

        val first = sorted.first()
        val last = sorted.last()
        val spanDays = max(1, ((last.readingDateMillis - first.readingDateMillis) / MS_PER_DAY).toInt())
        val usageSoFar = max(0.0, round2(last.readingValue - first.readingValue))
        val dailyAvg = if (sorted.size > 1) usageSoFar / spanDays else 0.0
        val projectedUsage = round2(dailyAvg * daysTotal)

        val currentBill = computeBill(usageSoFar, meter, schedule)
        val projectedBill = computeBill(projectedUsage, meter, schedule)

        var deltaPct: Double? = null
        if (buckets.size >= 2) {
            val latestB = buckets[buckets.lastIndex]
            val prevB = buckets[buckets.lastIndex - 1]
            if (prevB.dailyAvg > 0) {
                deltaPct = round2(((latestB.dailyAvg - prevB.dailyAvg) / prevB.dailyAvg) * 100.0)
            }
        }

        return CycleMetrics(
            meterId = meter.id,
            daysRemaining = daysRemaining,
            startReading = first.readingValue,
            latestReading = last.readingValue,
            usageSoFar = usageSoFar,
            dailyAvg = dailyAvg,
            projectedUsage = projectedUsage,
            currentBill = currentBill,
            projectedBill = projectedBill,
            weeklyDeltaPct = deltaPct,
            isSpike = deltaPct != null && deltaPct >= 30.0,
            weeklyBuckets = buckets.takeLast(6),
            readingCount = sorted.size
        )
    }

    fun computeApplianceMonthlyCost(appliance: Appliance, effectiveRate: Double): Pair<Double, Double> {
        val kwh = (max(0, appliance.wattage) / 1000.0) *
            max(0.0, appliance.avgHoursPerDay) *
            max(1, appliance.quantity) * 30.0
        val roundedKwh = round2(kwh)
        return roundedKwh to round2(roundedKwh * effectiveRate)
    }
}
