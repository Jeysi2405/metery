package io.github.jeysi2405.metery.ui.screens

import android.graphics.BitmapFactory
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.CameraAlt
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.ElectricBolt
import androidx.compose.material.icons.rounded.ExpandLess
import androidx.compose.material.icons.rounded.ExpandMore
import androidx.compose.material.icons.rounded.TrendingDown
import androidx.compose.material.icons.rounded.TrendingUp
import androidx.compose.material.icons.rounded.WarningAmber
import androidx.compose.material.icons.rounded.WaterDrop
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import io.github.jeysi2405.metery.data.CycleMetrics
import io.github.jeysi2405.metery.data.Meter
import io.github.jeysi2405.metery.data.MeterReading
import io.github.jeysi2405.metery.data.RateSchedule
import io.github.jeysi2405.metery.data.UtilityType
import io.github.jeysi2405.metery.domain.BillingEngine
import io.github.jeysi2405.metery.ui.theme.BgDark
import io.github.jeysi2405.metery.ui.theme.BorderDark
import io.github.jeysi2405.metery.ui.theme.BorderSubtle
import io.github.jeysi2405.metery.ui.theme.CardDark
import io.github.jeysi2405.metery.ui.theme.ElectricAmber
import io.github.jeysi2405.metery.ui.theme.OkEmerald
import io.github.jeysi2405.metery.ui.theme.SpikeRose
import io.github.jeysi2405.metery.ui.theme.SurfaceDark
import io.github.jeysi2405.metery.ui.theme.TextMuted
import io.github.jeysi2405.metery.ui.theme.TextPrimary
import io.github.jeysi2405.metery.ui.theme.TextSecondary
import io.github.jeysi2405.metery.ui.theme.WaterCyan
import java.io.File
import kotlin.math.max

@Composable
fun OverviewScreen(
    meters: List<Meter>,
    readings: List<MeterReading>,
    metricsByMeter: Map<String, CycleMetrics>,
    rateSchedules: List<RateSchedule>,
    resolvePhotoFile: (String?) -> File?,
    onOpenLog: (String?) -> Unit,
    onDeleteReading: (MeterReading) -> Unit,
    onGoToSettings: () -> Unit
) {
    if (meters.isEmpty()) {
        Box(
            modifier = Modifier.fillMaxSize().padding(24.dp),
            contentAlignment = Alignment.Center
        ) {
            Card(
                colors = CardDefaults.cardColors(containerColor = CardDark),
                border = BorderStroke(1.dp, BorderDark),
                shape = RoundedCornerShape(20.dp)
            ) {
                Column(
                    modifier = Modifier.padding(28.dp),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Icon(Icons.Rounded.ElectricBolt, contentDescription = null, tint = TextMuted, modifier = Modifier.size(36.dp))
                    Spacer(Modifier.height(12.dp))
                    Text("No meters yet", color = TextPrimary, fontWeight = FontWeight.SemiBold, fontSize = 16.sp)
                    Spacer(Modifier.height(4.dp))
                    Text("Add your Meralco, Maynilad, or Manila Water meter in Settings.", color = TextMuted, fontSize = 13.sp)
                    Spacer(Modifier.height(16.dp))
                    Button(
                        onClick = onGoToSettings,
                        colors = ButtonDefaults.buttonColors(containerColor = TextPrimary, contentColor = BgDark),
                        shape = RoundedCornerShape(10.dp)
                    ) {
                        Icon(Icons.Rounded.Add, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(6.dp))
                        Text("Add meter", fontWeight = FontWeight.SemiBold, fontSize = 13.sp)
                    }
                }
            }
        }
        return
    }

    val totalProjected = meters.sumOf { metricsByMeter[it.id]?.projectedBill?.total ?: 0.0 }
    val totalAccrued = meters.sumOf { metricsByMeter[it.id]?.currentBill?.total ?: 0.0 }
    val elecProjected = meters.filter { it.utilityType == UtilityType.ELECTRIC }.sumOf { metricsByMeter[it.id]?.projectedBill?.total ?: 0.0 }
    val waterProjected = meters.filter { it.utilityType == UtilityType.WATER }.sumOf { metricsByMeter[it.id]?.projectedBill?.total ?: 0.0 }
    val spikes = meters.mapNotNull { m ->
        val met = metricsByMeter[m.id]
        if (met != null && met.isSpike && met.weeklyDeltaPct != null) m to met.weeklyDeltaPct else null
    }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        // Hero card
        item {
            Card(
                colors = CardDefaults.cardColors(containerColor = CardDark),
                border = BorderStroke(1.dp, BorderDark),
                shape = RoundedCornerShape(20.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.padding(18.dp)) {
                    Text(
                        "PROJECTED MONTHLY TOTAL",
                        color = TextMuted,
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Medium,
                        letterSpacing = 0.8.sp
                    )
                    Spacer(Modifier.height(6.dp))
                    Text(
                        BillingEngine.formatPhp(totalProjected),
                        color = TextPrimary,
                        fontSize = 36.sp,
                        fontWeight = FontWeight.Bold,
                        fontFamily = FontFamily.Monospace
                    )
                    Spacer(Modifier.height(4.dp))
                    Text(
                        "Accrued so far: ${BillingEngine.formatPhp(totalAccrued)}",
                        color = TextSecondary,
                        fontSize = 12.sp
                    )
                    Spacer(Modifier.height(14.dp))
                    Row(horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxWidth()) {
                        SummaryPill(
                            label = "ELECTRIC",
                            value = BillingEngine.formatPhp(elecProjected),
                            accent = ElectricAmber,
                            isWater = false,
                            modifier = Modifier.weight(1f)
                        )
                        SummaryPill(
                            label = "WATER",
                            value = BillingEngine.formatPhp(waterProjected),
                            accent = WaterCyan,
                            isWater = true,
                            modifier = Modifier.weight(1f)
                        )
                    }
                }
            }
        }

        // Spike alerts
        items(spikes, key = { "spike-${it.first.id}" }) { (meter, pct) ->
            Card(
                colors = CardDefaults.cardColors(containerColor = SpikeRose.copy(alpha = 0.12f)),
                border = BorderStroke(1.dp, SpikeRose.copy(alpha = 0.30f)),
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 14.dp, vertical = 12.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(Icons.Rounded.WarningAmber, contentDescription = null, tint = SpikeRose, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(10.dp))
                    Text(
                        "${meter.label} daily usage jumped +${pct.toInt()}% vs. last interval." +
                            if (meter.utilityType == UtilityType.WATER) " Check for minor leaks." else "",
                        color = Color(0xFFFECDD3),
                        fontSize = 12.sp,
                        lineHeight = 16.sp
                    )
                }
            }
        }

        // Meter cards
        items(meters, key = { it.id }) { meter ->
            val metrics = metricsByMeter[meter.id]
            val schedule = rateSchedules.find { it.providerSlug == meter.providerSlug }
            val meterReadings = remember(readings, meter.id) {
                readings.filter { it.meterId == meter.id }.sortedByDescending { it.readingDateMillis }
            }
            MeterCard(
                meter = meter,
                metrics = metrics,
                providerName = if (meter.customRateOverride != null) "Custom ₱${"%.2f".format(meter.customRateOverride)}/${meter.utilityType.unit}"
                else schedule?.providerName ?: "Custom",
                readings = meterReadings,
                resolvePhotoFile = resolvePhotoFile,
                onLog = { onOpenLog(meter.id) },
                onDeleteReading = onDeleteReading
            )
        }
        item { Spacer(Modifier.height(12.dp)) }
    }
}

@Composable
private fun SummaryPill(
    label: String,
    value: String,
    accent: Color,
    isWater: Boolean,
    modifier: Modifier = Modifier
) {
    Row(
        modifier = modifier
            .clip(RoundedCornerShape(12.dp))
            .background(BgDark)
            .padding(horizontal = 12.dp, vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Icon(
            if (isWater) Icons.Rounded.WaterDrop else Icons.Rounded.ElectricBolt,
            contentDescription = null,
            tint = accent,
            modifier = Modifier.size(16.dp)
        )
        Spacer(Modifier.width(8.dp))
        Column {
            Text(label, color = TextMuted, fontSize = 10.sp, letterSpacing = 0.6.sp)
            Text(
                value,
                color = TextPrimary,
                fontSize = 13.sp,
                fontWeight = FontWeight.SemiBold,
                fontFamily = FontFamily.Monospace,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

@Composable
private fun MeterCard(
    meter: Meter,
    metrics: CycleMetrics?,
    providerName: String,
    readings: List<MeterReading>,
    resolvePhotoFile: (String?) -> File?,
    onLog: () -> Unit,
    onDeleteReading: (MeterReading) -> Unit
) {
    val isElectric = meter.utilityType == UtilityType.ELECTRIC
    val accent = if (isElectric) ElectricAmber else WaterCyan
    var expanded by remember { mutableStateOf(false) }
    var previewPhoto by remember { mutableStateOf<File?>(null) }

    Card(
        colors = CardDefaults.cardColors(containerColor = CardDark),
        border = BorderStroke(1.dp, BorderDark),
        shape = RoundedCornerShape(18.dp),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column {
            Row(
                modifier = Modifier.fillMaxWidth().padding(16.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.weight(1f)) {
                    Box(
                        modifier = Modifier
                            .size(38.dp)
                            .clip(RoundedCornerShape(11.dp))
                            .background(accent.copy(alpha = 0.12f)),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            if (isElectric) Icons.Rounded.ElectricBolt else Icons.Rounded.WaterDrop,
                            contentDescription = null,
                            tint = accent,
                            modifier = Modifier.size(19.dp)
                        )
                    }
                    Spacer(Modifier.width(12.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            meter.label,
                            color = TextPrimary,
                            fontSize = 14.sp,
                            fontWeight = FontWeight.SemiBold,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Text(
                            "$providerName · Cutoff ${meter.billingCutoffDay}" +
                                (if (metrics != null) " · ${metrics.daysRemaining}d left" else ""),
                            color = TextMuted,
                            fontSize = 11.sp,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
                Spacer(Modifier.width(8.dp))
                OutlinedButton(
                    onClick = onLog,
                    shape = RoundedCornerShape(10.dp),
                    border = BorderStroke(1.dp, BorderSubtle),
                    contentPadding = PaddingValues(horizontal = 10.dp, vertical = 6.dp),
                    modifier = Modifier.height(34.dp)
                ) {
                    Icon(Icons.Rounded.CameraAlt, contentDescription = null, tint = TextPrimary, modifier = Modifier.size(14.dp))
                    Spacer(Modifier.width(4.dp))
                    Text("Log", color = TextPrimary, fontSize = 12.sp, fontWeight = FontWeight.Medium)
                }
            }

            if (metrics != null && metrics.readingCount > 0) {
                Column(modifier = Modifier.padding(horizontal = 16.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.Bottom
                    ) {
                        Column {
                            Text("PROJECTED BILL", color = TextMuted, fontSize = 10.sp, letterSpacing = 0.6.sp)
                            Text(
                                BillingEngine.formatPhp(metrics.projectedBill.total),
                                color = TextPrimary,
                                fontSize = 24.sp,
                                fontWeight = FontWeight.Bold,
                                fontFamily = FontFamily.Monospace
                            )
                        }
                        Column(horizontalAlignment = Alignment.End) {
                            Text("EFFECTIVE RATE", color = TextMuted, fontSize = 10.sp, letterSpacing = 0.6.sp)
                            Text(
                                "₱${"%.2f".format(metrics.projectedBill.effectiveRatePerUnit)}/${meter.utilityType.unit}",
                                color = TextSecondary,
                                fontSize = 13.sp,
                                fontFamily = FontFamily.Monospace
                            )
                        }
                    }

                    Spacer(Modifier.height(12.dp))
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(12.dp))
                            .background(BgDark)
                            .padding(12.dp),
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        MiniStat("Used so far", "${BillingEngine.formatNumber(metrics.usageSoFar, if (isElectric) 1 else 1)} ${meter.utilityType.unit}")
                        MiniStat("Daily avg", "${BillingEngine.formatNumber(metrics.dailyAvg, if (isElectric) 1 else 2)} ${meter.utilityType.unit}")
                        Column {
                            Text("Trend", color = TextMuted, fontSize = 10.sp)
                            if (metrics.weeklyDeltaPct == null) {
                                Text("—", color = TextMuted, fontSize = 12.sp, fontFamily = FontFamily.Monospace)
                            } else {
                                val tColor = when {
                                    metrics.isSpike -> SpikeRose
                                    metrics.weeklyDeltaPct > 0 -> ElectricAmber
                                    else -> OkEmerald
                                }
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    Icon(
                                        if (metrics.weeklyDeltaPct > 0) Icons.Rounded.TrendingUp else Icons.Rounded.TrendingDown,
                                        contentDescription = null,
                                        tint = tColor,
                                        modifier = Modifier.size(14.dp)
                                    )
                                    Spacer(Modifier.width(2.dp))
                                    Text(
                                        "${if (metrics.weeklyDeltaPct > 0) "+" else ""}${metrics.weeklyDeltaPct.toInt()}%",
                                        color = tColor,
                                        fontSize = 12.sp,
                                        fontWeight = FontWeight.SemiBold,
                                        fontFamily = FontFamily.Monospace
                                    )
                                }
                            }
                        }
                    }

                    if (metrics.weeklyBuckets.isNotEmpty()) {
                        Spacer(Modifier.height(14.dp))
                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                            Text("Weekly usage (${meter.utilityType.unit})", color = TextMuted, fontSize = 11.sp)
                            Text("Latest: ${BillingEngine.formatNumber(metrics.latestReading, 1)}", color = TextSecondary, fontSize = 11.sp, fontFamily = FontFamily.Monospace)
                        }
                        Spacer(Modifier.height(8.dp))
                        val maxDelta = max(1.0, metrics.weeklyBuckets.maxOf { it.delta })
                        Row(
                            modifier = Modifier.fillMaxWidth().height(74.dp),
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalAlignment = Alignment.Bottom
                        ) {
                            metrics.weeklyBuckets.forEach { b ->
                                val frac = (b.delta / maxDelta).toFloat().coerceIn(0.14f, 1f)
                                val barColor = if (b.isLatest) {
                                    if (metrics.isSpike) SpikeRose else accent
                                } else {
                                    BorderSubtle
                                }
                                Column(
                                    modifier = Modifier.weight(1f),
                                    horizontalAlignment = Alignment.CenterHorizontally,
                                    verticalArrangement = Arrangement.Bottom
                                ) {
                                    Box(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .height((50f * frac).dp)
                                            .clip(RoundedCornerShape(topStart = 6.dp, topEnd = 6.dp))
                                            .background(barColor)
                                    )
                                    Spacer(Modifier.height(4.dp))
                                    Text(
                                        if (isElectric) "${b.delta.toInt()}" else "%.1f".format(b.delta),
                                        color = TextMuted,
                                        fontSize = 10.sp,
                                        fontFamily = FontFamily.Monospace
                                    )
                                }
                            }
                        }
                    }
                    Spacer(Modifier.height(10.dp))
                }
            } else {
                Text(
                    "No readings yet. Tap Log to record your first reading.",
                    color = TextMuted,
                    fontSize = 12.sp,
                    modifier = Modifier.padding(start = 16.dp, end = 16.dp, bottom = 14.dp)
                )
            }

            HorizontalDivider(color = BorderDark)
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clickable { expanded = !expanded }
                    .padding(horizontal = 16.dp, vertical = 10.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text("History (${readings.size})", color = TextSecondary, fontSize = 12.sp, fontWeight = FontWeight.Medium)
                Icon(
                    if (expanded) Icons.Rounded.ExpandLess else Icons.Rounded.ExpandMore,
                    contentDescription = null,
                    tint = TextMuted,
                    modifier = Modifier.size(18.dp)
                )
            }

            AnimatedVisibility(visible = expanded) {
                Column(modifier = Modifier.padding(horizontal = 16.dp).padding(bottom = 10.dp)) {
                    readings.forEachIndexed { idx, r ->
                        val prev = readings.getOrNull(idx + 1)
                        val delta = if (prev != null) r.readingValue - prev.readingValue else null
                        val photo = resolvePhotoFile(r.photoFileName)
                        HorizontalDivider(color = BorderDark.copy(alpha = 0.6f))
                        Row(
                            modifier = Modifier.fillMaxWidth().padding(vertical = 8.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.weight(1f)) {
                                if (photo != null) {
                                    val bmp = remember(photo.absolutePath) {
                                        BitmapFactory.decodeFile(photo.absolutePath)?.asImageBitmap()
                                    }
                                    if (bmp != null) {
                                        Image(
                                            bitmap = bmp,
                                            contentDescription = "Meter photo",
                                            contentScale = ContentScale.Crop,
                                            modifier = Modifier
                                                .size(34.dp)
                                                .clip(RoundedCornerShape(8.dp))
                                                .clickable { previewPhoto = photo }
                                        )
                                        Spacer(Modifier.width(10.dp))
                                    }
                                }
                                Column {
                                    Text(
                                        "${BillingEngine.formatNumber(r.readingValue, 1)} ${meter.utilityType.unit}" +
                                            (if (delta != null && delta >= 0) "  +${BillingEngine.formatNumber(delta, if (isElectric) 1 else 2)}" else ""),
                                        color = TextPrimary,
                                        fontSize = 12.sp,
                                        fontFamily = FontFamily.Monospace
                                    )
                                    Text(
                                        BillingEngine.formatFullDate(r.readingDateMillis) +
                                            (if (r.notes.isNotBlank()) " · ${r.notes}" else ""),
                                        color = TextMuted,
                                        fontSize = 11.sp,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                            }
                            IconButton(onClick = { onDeleteReading(r) }, modifier = Modifier.size(32.dp)) {
                                Icon(Icons.Rounded.DeleteOutline, contentDescription = "Delete", tint = TextMuted, modifier = Modifier.size(16.dp))
                            }
                        }
                    }
                }
            }
        }
    }

    if (previewPhoto != null) {
        val bmp = remember(previewPhoto!!.absolutePath) {
            BitmapFactory.decodeFile(previewPhoto!!.absolutePath)?.asImageBitmap()
        }
        Dialog(onDismissRequest = { previewPhoto = null }) {
            if (bmp != null) {
                Box(
                    modifier = Modifier
                        .clip(RoundedCornerShape(16.dp))
                        .background(SurfaceDark)
                        .padding(8.dp)
                        .clickable { previewPhoto = null }
                ) {
                    Image(bitmap = bmp, contentDescription = "Meter reading photo", modifier = Modifier.fillMaxWidth())
                }
            }
        }
    }
}

@Composable
private fun MiniStat(label: String, value: String) {
    Column {
        Text(label, color = TextMuted, fontSize = 10.sp)
        Text(value, color = TextPrimary, fontSize = 12.sp, fontWeight = FontWeight.Medium, fontFamily = FontFamily.Monospace)
    }
}
