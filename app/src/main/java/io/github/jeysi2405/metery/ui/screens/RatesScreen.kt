package io.github.jeysi2405.metery.ui.screens

import io.github.jeysi2405.metery.ui.components.MeteryIcons

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.BorderStroke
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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.KeyboardArrowUp
import androidx.compose.material.icons.rounded.KeyboardArrowDown
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Checkbox
import androidx.compose.material3.CheckboxDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import io.github.jeysi2405.metery.data.RateSchedule
import io.github.jeysi2405.metery.data.Seeds
import io.github.jeysi2405.metery.data.UtilityType
import io.github.jeysi2405.metery.domain.BillingEngine
import io.github.jeysi2405.metery.ui.theme.BgDark
import io.github.jeysi2405.metery.ui.theme.BorderDark
import io.github.jeysi2405.metery.ui.theme.BorderSubtle
import io.github.jeysi2405.metery.ui.theme.CardDark
import io.github.jeysi2405.metery.ui.theme.ElectricAmber
import io.github.jeysi2405.metery.ui.theme.OkEmerald
import io.github.jeysi2405.metery.ui.theme.SurfaceDark
import io.github.jeysi2405.metery.ui.theme.TextMuted
import io.github.jeysi2405.metery.ui.theme.TextPrimary
import io.github.jeysi2405.metery.ui.theme.TextSecondary
import io.github.jeysi2405.metery.ui.theme.WaterCyan

@Composable
fun RatesScreen(
    rateSchedules: List<RateSchedule>,
    onUpdateSchedule: (RateSchedule) -> Unit
) {
    var activeId by remember { mutableStateOf(rateSchedules.firstOrNull()?.id ?: "meralco") }
    val schedule = rateSchedules.find { it.id == activeId } ?: rateSchedules.firstOrNull() ?: return
    val isElectric = schedule.utilityType == UtilityType.ELECTRIC
    val accent = if (isElectric) ElectricAmber else WaterCyan

    var simUsage by remember(schedule.id) { mutableFloatStateOf(if (isElectric) 200f else 20f) }
    var simSewer by remember { mutableStateOf(false) }
    var simLifeline by remember { mutableStateOf(false) }
    var showEditor by remember { mutableStateOf(false) }

    val breakdown = remember(schedule, simUsage, simSewer, simLifeline) {
        if (isElectric) BillingEngine.computeElectricBill(simUsage.toDouble(), schedule, simLifeline)
        else BillingEngine.computeWaterBill(simUsage.toDouble(), schedule, simSewer)
    }

    val presets = if (isElectric) listOf(100, 200, 300, 500) else listOf(10, 20, 30, 50)

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        // Provider switcher
        item {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(14.dp))
                    .background(CardDark)
                    .padding(4.dp),
                horizontalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                rateSchedules.forEach { rs ->
                    val selected = rs.id == schedule.id
                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .clip(RoundedCornerShape(10.dp))
                            .background(if (selected) SurfaceDark else Color.Transparent)
                            .clickable { activeId = rs.id }
                            .padding(vertical = 9.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            rs.providerName,
                            color = if (selected) TextPrimary else TextMuted,
                            fontSize = 12.sp,
                            fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Medium,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
            }
        }

        // Badge + Reset
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    if (schedule.isOverride) "Custom Override" else schedule.effectiveLabel,
                    color = if (schedule.isOverride) ElectricAmber else TextMuted,
                    fontSize = 11.sp,
                    fontWeight = FontWeight.Medium
                )
                if (schedule.isOverride) {
                    OutlinedButton(
                        onClick = {
                            Seeds.defaultRateSchedules().find { it.id == schedule.id }?.let(onUpdateSchedule)
                        },
                        shape = RoundedCornerShape(8.dp),
                        border = BorderStroke(1.dp, BorderDark),
                        contentPadding = PaddingValues(horizontal = 10.dp, vertical = 4.dp),
                        modifier = Modifier.height(30.dp)
                    ) {
                        Icon(MeteryIcons.RestartAlt, contentDescription = null, modifier = Modifier.size(14.dp), tint = TextSecondary)
                        Spacer(Modifier.width(4.dp))
                        Text("Reset", fontSize = 11.sp, color = TextSecondary)
                    }
                }
            }
        }

        // Simulator card
        item {
            Card(
                colors = CardDefaults.cardColors(containerColor = CardDark),
                border = BorderStroke(1.dp, BorderDark),
                shape = RoundedCornerShape(18.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.Bottom) {
                        Column {
                            Text("SIMULATOR USAGE", color = TextMuted, fontSize = 10.sp, letterSpacing = 0.6.sp)
                            Text(
                                "${simUsage.toInt()} ${schedule.utilityType.unit}",
                                color = TextPrimary,
                                fontSize = 26.sp,
                                fontWeight = FontWeight.Bold,
                                fontFamily = FontFamily.Monospace
                            )
                        }
                        Column(horizontalAlignment = Alignment.End) {
                            Text("₱${"%.2f".format(breakdown.effectiveRatePerUnit)}/${schedule.utilityType.unit}", color = TextMuted, fontSize = 11.sp, fontFamily = FontFamily.Monospace)
                            Text(
                                BillingEngine.formatPhp(breakdown.total),
                                color = accent,
                                fontSize = 20.sp,
                                fontWeight = FontWeight.Bold,
                                fontFamily = FontFamily.Monospace
                            )
                        }
                    }

                    Slider(
                        value = simUsage,
                        onValueChange = { simUsage = it },
                        valueRange = if (isElectric) 0f..1000f else 0f..80f,
                        colors = SliderDefaults.colors(
                            thumbColor = TextPrimary,
                            activeTrackColor = accent,
                            inactiveTrackColor = BorderDark
                        )
                    )

                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        presets.forEach { p ->
                            FilterChip(
                                selected = simUsage.toInt() == p,
                                onClick = { simUsage = p.toFloat() },
                                label = { Text("$p", fontFamily = FontFamily.Monospace, fontSize = 11.sp) },
                                colors = FilterChipDefaults.filterChipColors(
                                    selectedContainerColor = SurfaceDark,
                                    selectedLabelColor = TextPrimary,
                                    containerColor = BgDark,
                                    labelColor = TextMuted
                                ),
                                border = FilterChipDefaults.filterChipBorder(
                                    enabled = true,
                                    selected = simUsage.toInt() == p,
                                    borderColor = BorderDark,
                                    selectedBorderColor = BorderSubtle
                                )
                            )
                        }
                    }

                    Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.clickable {
                        if (isElectric) simLifeline = !simLifeline else simSewer = !simSewer
                    }) {
                        Checkbox(
                            checked = if (isElectric) simLifeline else simSewer,
                            onCheckedChange = { if (isElectric) simLifeline = it else simSewer = it },
                            colors = CheckboxDefaults.colors(checkedColor = accent, checkmarkColor = BgDark)
                        )
                        Text(
                            if (isElectric) "Lifeline eligible (≤ 100 kWh)" else "Public sewer connection",
                            color = TextSecondary,
                            fontSize = 12.sp
                        )
                    }

                    // Receipt breakdown
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(12.dp))
                            .background(BgDark)
                            .padding(14.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        breakdown.lineItems.forEach { item ->
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.Top
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(item.label, color = TextSecondary, fontSize = 12.sp)
                                    if (item.detail.isNotBlank()) {
                                        Text(item.detail, color = TextMuted, fontSize = 10.sp)
                                    }
                                }
                                Spacer(Modifier.width(8.dp))
                                Text(
                                    BillingEngine.formatPhp(item.amount),
                                    color = if (item.amount < 0) OkEmerald else TextPrimary,
                                    fontSize = 12.sp,
                                    fontFamily = FontFamily.Monospace
                                )
                            }
                        }
                        HorizontalDivider(color = BorderDark)
                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                            Text("Estimated Total", color = TextSecondary, fontSize = 12.sp, fontWeight = FontWeight.Medium)
                            Text(BillingEngine.formatPhp(breakdown.total), color = TextPrimary, fontSize = 15.sp, fontWeight = FontWeight.Bold, fontFamily = FontFamily.Monospace)
                        }
                    }
                }
            }
        }

        // Collapsible Rate Editor
        item {
            Card(
                colors = CardDefaults.cardColors(containerColor = CardDark),
                border = BorderStroke(1.dp, BorderDark),
                shape = RoundedCornerShape(18.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable { showEditor = !showEditor }
                            .padding(16.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column {
                            Text("Edit tariff rates & charges", color = TextPrimary, fontSize = 13.sp, fontWeight = FontWeight.SemiBold)
                            Text("Match exact values from your printed bill", color = TextMuted, fontSize = 11.sp)
                        }
                        Icon(if (showEditor) Icons.Rounded.KeyboardArrowUp else Icons.Rounded.KeyboardArrowDown, contentDescription = null, tint = TextMuted)
                    }

                    AnimatedVisibility(visible = showEditor) {
                        Column(modifier = Modifier.padding(horizontal = 16.dp).padding(bottom = 16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                            HorizontalDivider(color = BorderDark)
                            Text(if (isElectric) "DISTRIBUTION TIERS (₱/kWh)" else "BASIC BLOCKS (₱)", color = TextMuted, fontSize = 10.sp, letterSpacing = 0.6.sp)
                            schedule.brackets.forEach { b ->
                                RateEditRow(
                                    label = "${b.minUsage.toInt()}–${b.maxUsage?.toInt()?.toString() ?: "∞"} ${schedule.utilityType.unit}",
                                    value = b.rate,
                                    onChange = { newVal ->
                                        onUpdateSchedule(schedule.copy(
                                            isOverride = true,
                                            brackets = schedule.brackets.map { if (it.id == b.id) it.copy(rate = newVal) else it }
                                        ))
                                    }
                                )
                            }
                            HorizontalDivider(color = BorderDark)
                            Text("LINE-ITEM CHARGES", color = TextMuted, fontSize = 10.sp, letterSpacing = 0.6.sp)
                            schedule.components.forEach { c ->
                                RateEditRow(
                                    label = c.label,
                                    value = c.rateValue,
                                    onChange = { newVal ->
                                        onUpdateSchedule(schedule.copy(
                                            isOverride = true,
                                            components = schedule.components.map { if (it.id == c.id) it.copy(rateValue = newVal) else it }
                                        ))
                                    }
                                )
                            }
                        }
                    }
                }
            }
        }
        item { Spacer(Modifier.height(12.dp)) }
    }
}

@Composable
private fun RateEditRow(label: String, value: Double, onChange: (Double) -> Unit) {
    var text by remember(value) { mutableStateOf(value.toString()) }
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(label, color = TextSecondary, fontSize = 12.sp, modifier = Modifier.weight(1f), maxLines = 1, overflow = TextOverflow.Ellipsis)
        Spacer(Modifier.width(8.dp))
        OutlinedTextField(
            value = text,
            onValueChange = {
                text = it
                it.toDoubleOrNull()?.let(onChange)
            },
            singleLine = true,
            textStyle = TextStyle(color = TextPrimary, fontSize = 12.sp, fontFamily = FontFamily.Monospace),
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
            shape = RoundedCornerShape(8.dp),
            colors = OutlinedTextFieldDefaults.colors(
                focusedBorderColor = BorderSubtle,
                unfocusedBorderColor = BorderDark,
                focusedContainerColor = BgDark,
                unfocusedContainerColor = BgDark
            ),
            modifier = Modifier.width(104.dp).height(46.dp)
        )
    }
}
