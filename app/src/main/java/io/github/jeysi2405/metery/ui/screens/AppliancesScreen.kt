package io.github.jeysi2405.metery.ui.screens

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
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
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import io.github.jeysi2405.metery.data.Appliance
import io.github.jeysi2405.metery.data.Seeds
import io.github.jeysi2405.metery.domain.BillingEngine
import io.github.jeysi2405.metery.ui.theme.BgDark
import io.github.jeysi2405.metery.ui.theme.BorderDark
import io.github.jeysi2405.metery.ui.theme.BorderSubtle
import io.github.jeysi2405.metery.ui.theme.CardDark
import io.github.jeysi2405.metery.ui.theme.ElectricAmber
import io.github.jeysi2405.metery.ui.theme.SurfaceDark
import io.github.jeysi2405.metery.ui.theme.TextMuted
import io.github.jeysi2405.metery.ui.theme.TextPrimary
import io.github.jeysi2405.metery.ui.theme.TextSecondary

@Composable
fun AppliancesScreen(
    appliances: List<Appliance>,
    effectiveElectricRate: Double,
    projectedElectricTotal: Double?,
    onAddAppliance: (Appliance) -> Unit,
    onDeleteAppliance: (String) -> Unit
) {
    var showAdd by remember { mutableStateOf(false) }
    var name by remember { mutableStateOf("") }
    var watts by remember { mutableStateOf("") }
    var hours by remember { mutableStateOf("") }
    var qty by remember { mutableStateOf("1") }

    val rows = remember(appliances, effectiveElectricRate) {
        appliances.map { a ->
            val (kwh, cost) = BillingEngine.computeApplianceMonthlyCost(a, effectiveElectricRate)
            Triple(a, kwh, cost)
        }.sortedByDescending { it.third }
    }
    val totalKwh = rows.sumOf { it.second }
    val totalCost = rows.sumOf { it.third }
    val ratio = if (projectedElectricTotal != null && projectedElectricTotal > 0) {
        ((totalCost / projectedElectricTotal) * 100).toInt().coerceIn(0, 100)
    } else null

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        item {
            Card(
                colors = CardDefaults.cardColors(containerColor = CardDark),
                border = BorderStroke(1.dp, BorderDark),
                shape = RoundedCornerShape(18.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.padding(18.dp)) {
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.Top) {
                        Column {
                            Text("APPLIANCES ESTIMATE / MO", color = TextMuted, fontSize = 10.sp, letterSpacing = 0.6.sp)
                            Spacer(Modifier.height(4.dp))
                            Text(BillingEngine.formatPhp(totalCost), color = TextPrimary, fontSize = 30.sp, fontWeight = FontWeight.Bold, fontFamily = FontFamily.Monospace)
                            Text("${BillingEngine.formatNumber(totalKwh)} kWh at ₱${"%.2f".format(effectiveElectricRate)}/kWh", color = TextSecondary, fontSize = 12.sp)
                        }
                        OutlinedButton(
                            onClick = { showAdd = !showAdd },
                            shape = RoundedCornerShape(10.dp),
                            border = BorderStroke(1.dp, BorderSubtle),
                            contentPadding = PaddingValues(horizontal = 10.dp, vertical = 6.dp),
                            modifier = Modifier.height(34.dp)
                        ) {
                            Icon(if (showAdd) Icons.Rounded.Close else Icons.Rounded.Add, contentDescription = null, modifier = Modifier.size(15.dp), tint = TextPrimary)
                            Spacer(Modifier.width(4.dp))
                            Text(if (showAdd) "Close" else "Add", color = TextPrimary, fontSize = 12.sp)
                        }
                    }

                    if (ratio != null && projectedElectricTotal != null) {
                        Spacer(Modifier.height(14.dp))
                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                            Text("vs. metered (${BillingEngine.formatPhp(projectedElectricTotal)})", color = TextMuted, fontSize = 11.sp)
                            Text("$ratio%", color = TextPrimary, fontSize = 11.sp, fontFamily = FontFamily.Monospace)
                        }
                        Spacer(Modifier.height(6.dp))
                        Box(modifier = Modifier.fillMaxWidth().height(6.dp).clip(RoundedCornerShape(99.dp)).background(SurfaceDark)) {
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth(ratio / 100f)
                                    .height(6.dp)
                                    .clip(RoundedCornerShape(99.dp))
                                    .background(ElectricAmber)
                            )
                        }
                    }
                }
            }
        }

        item {
            AnimatedVisibility(visible = showAdd) {
                Card(
                    colors = CardDefaults.cardColors(containerColor = CardDark),
                    border = BorderStroke(1.dp, BorderDark),
                    shape = RoundedCornerShape(16.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        val fieldColors = OutlinedTextFieldDefaults.colors(
                            focusedBorderColor = BorderSubtle,
                            unfocusedBorderColor = BorderDark,
                            focusedContainerColor = BgDark,
                            unfocusedContainerColor = BgDark,
                            focusedTextColor = TextPrimary,
                            unfocusedTextColor = TextPrimary
                        )
                        OutlinedTextField(
                            value = name,
                            onValueChange = { name = it },
                            placeholder = { Text("Appliance name (e.g., Gaming PC)", color = TextMuted, fontSize = 13.sp) },
                            singleLine = true,
                            shape = RoundedCornerShape(10.dp),
                            colors = fieldColors,
                            modifier = Modifier.fillMaxWidth()
                        )
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            OutlinedTextField(
                                value = watts,
                                onValueChange = { watts = it },
                                placeholder = { Text("Watts", color = TextMuted, fontSize = 12.sp) },
                                singleLine = true,
                                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                                shape = RoundedCornerShape(10.dp),
                                colors = fieldColors,
                                modifier = Modifier.weight(1f)
                            )
                            OutlinedTextField(
                                value = hours,
                                onValueChange = { hours = it },
                                placeholder = { Text("Hrs/day", color = TextMuted, fontSize = 12.sp) },
                                singleLine = true,
                                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                                shape = RoundedCornerShape(10.dp),
                                colors = fieldColors,
                                modifier = Modifier.weight(1f)
                            )
                            OutlinedTextField(
                                value = qty,
                                onValueChange = { qty = it },
                                placeholder = { Text("Qty", color = TextMuted, fontSize = 12.sp) },
                                singleLine = true,
                                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                                shape = RoundedCornerShape(10.dp),
                                colors = fieldColors,
                                modifier = Modifier.weight(0.75f)
                            )
                        }
                        Button(
                            onClick = {
                                val w = watts.toIntOrNull()
                                val h = hours.toDoubleOrNull()
                                val q = (qty.toIntOrNull() ?: 1).coerceAtLeast(1)
                                if (name.isNotBlank() && w != null && w > 0 && h != null && h > 0) {
                                    onAddAppliance(Appliance(Seeds.newId("app"), name.trim(), w, h.coerceAtMost(24.0), q))
                                    name = ""; watts = ""; hours = ""; qty = "1"; showAdd = false
                                }
                            },
                            colors = ButtonDefaults.buttonColors(containerColor = TextPrimary, contentColor = BgDark),
                            shape = RoundedCornerShape(10.dp),
                            modifier = Modifier.fillMaxWidth().height(44.dp)
                        ) {
                            Text("Save appliance", fontWeight = FontWeight.SemiBold, fontSize = 13.sp)
                        }
                    }
                }
            }
        }

        items(rows, key = { it.first.id }) { (appliance, kwh, cost) ->
            val share = if (totalCost > 0) (cost / totalCost).toFloat().coerceIn(0.03f, 1f) else 0.03f
            Card(
                colors = CardDefaults.cardColors(containerColor = CardDark),
                border = BorderStroke(1.dp, BorderDark),
                shape = RoundedCornerShape(16.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.padding(horizontal = 16.dp, vertical = 12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                appliance.name + if (appliance.quantity > 1) "  ×${appliance.quantity}" else "",
                                color = TextPrimary,
                                fontSize = 14.sp,
                                fontWeight = FontWeight.Medium
                            )
                            Text(
                                "${appliance.wattage}W · ${appliance.avgHoursPerDay}h/day · ${BillingEngine.formatNumber(kwh)} kWh",
                                color = TextMuted,
                                fontSize = 11.sp,
                                fontFamily = FontFamily.Monospace
                            )
                        }
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Text(BillingEngine.formatPhp(cost), color = TextPrimary, fontSize = 14.sp, fontWeight = FontWeight.SemiBold, fontFamily = FontFamily.Monospace)
                            IconButton(onClick = { onDeleteAppliance(appliance.id) }, modifier = Modifier.size(32.dp)) {
                                Icon(Icons.Rounded.DeleteOutline, contentDescription = "Remove", tint = TextMuted, modifier = Modifier.size(16.dp))
                            }
                        }
                    }
                    Box(modifier = Modifier.fillMaxWidth().height(4.dp).clip(RoundedCornerShape(99.dp)).background(SurfaceDark)) {
                        Box(modifier = Modifier.fillMaxWidth(share).height(4.dp).clip(RoundedCornerShape(99.dp)).background(ElectricAmber.copy(alpha = 0.75f)))
                    }
                }
            }
        }
        item { Spacer(Modifier.height(12.dp)) }
    }
}
