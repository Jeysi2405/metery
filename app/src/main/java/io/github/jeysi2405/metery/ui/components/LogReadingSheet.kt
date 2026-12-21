package io.github.jeysi2405.metery.ui.components

import android.graphics.Bitmap
import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.CameraAlt
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.ElectricBolt
import androidx.compose.material.icons.rounded.PhotoLibrary
import androidx.compose.material.icons.rounded.WaterDrop
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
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
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import io.github.jeysi2405.metery.data.Meter
import io.github.jeysi2405.metery.data.MeterReading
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
import io.github.jeysi2405.metery.ui.theme.SpikeRose
import io.github.jeysi2405.metery.ui.theme.SurfaceDark
import io.github.jeysi2405.metery.ui.theme.TextMuted
import io.github.jeysi2405.metery.ui.theme.TextPrimary
import io.github.jeysi2405.metery.ui.theme.TextSecondary
import io.github.jeysi2405.metery.ui.theme.WaterCyan

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun LogReadingSheet(
    meters: List<Meter>,
    readings: List<MeterReading>,
    rateSchedules: List<RateSchedule>,
    defaultMeterId: String?,
    onDismiss: () -> Unit,
    onSave: (reading: MeterReading, photoBitmap: Bitmap?, photoUri: Uri?) -> Unit
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    val initialMeterId = remember(defaultMeterId, meters) {
        if (defaultMeterId != null && meters.any { it.id == defaultMeterId }) defaultMeterId
        else meters.firstOrNull()?.id.orEmpty()
    }
    var selectedMeterId by remember { mutableStateOf(initialMeterId) }
    var valueText by remember { mutableStateOf("") }
    var notesText by remember { mutableStateOf("") }
    var errorMsg by remember { mutableStateOf<String?>(null) }
    var capturedBitmap by remember { mutableStateOf<Bitmap?>(null) }
    var pickedUri by remember { mutableStateOf<Uri?>(null) }

    val cameraLauncher = rememberLauncherForActivityResult(ActivityResultContracts.TakePicturePreview()) { bmp ->
        if (bmp != null) {
            capturedBitmap = bmp
            pickedUri = null
        }
    }
    val galleryLauncher = rememberLauncherForActivityResult(ActivityResultContracts.PickVisualMedia()) { uri ->
        if (uri != null) {
            pickedUri = uri
            capturedBitmap = null
        }
    }

    val activeMeter = meters.find { it.id == selectedMeterId } ?: meters.firstOrNull()
    val lastReading = remember(activeMeter, readings) {
        if (activeMeter == null) null
        else readings.filter { it.meterId == activeMeter.id }.maxByOrNull { it.readingDateMillis }
    }
    val schedule = remember(activeMeter, rateSchedules) {
        rateSchedules.find { it.providerSlug == activeMeter?.providerSlug } ?: rateSchedules.firstOrNull()
    }

    val parsedValue = valueText.replace(",", ".").toDoubleOrNull()
    val delta = if (parsedValue != null && lastReading != null) parsedValue - lastReading.readingValue else null
    val intervalCost = remember(activeMeter, schedule, delta) {
        if (activeMeter != null && schedule != null && delta != null && delta > 0) {
            BillingEngine.computeBill(delta, activeMeter, schedule).total
        } else null
    }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = CardDark,
        contentColor = TextPrimary,
        shape = RoundedCornerShape(topStart = 24.dp, topEnd = 24.dp)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .navigationBarsPadding()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp)
                .padding(bottom = 24.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            Text("Log Weekly Reading", fontSize = 17.sp, fontWeight = FontWeight.SemiBold, color = TextPrimary)

            if (activeMeter == null) {
                Text("No meters yet. Add a meter in Settings first.", color = TextMuted, fontSize = 13.sp)
                Button(onClick = onDismiss, modifier = Modifier.fillMaxWidth()) { Text("Close") }
                return@ModalBottomSheet
            }

            // Meter selector chips
            Row(
                modifier = Modifier.horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                meters.forEach { m ->
                    val isWater = m.utilityType == UtilityType.WATER
                    val selected = m.id == activeMeter.id
                    FilterChip(
                        selected = selected,
                        onClick = {
                            selectedMeterId = m.id
                            errorMsg = null
                        },
                        label = { Text(m.label, fontSize = 12.sp) },
                        leadingIcon = {
                            Icon(
                                if (isWater) Icons.Rounded.WaterDrop else Icons.Rounded.ElectricBolt,
                                contentDescription = null,
                                tint = if (isWater) WaterCyan else ElectricAmber,
                                modifier = Modifier.size(16.dp)
                            )
                        },
                        colors = FilterChipDefaults.filterChipColors(
                            selectedContainerColor = SurfaceDark,
                            selectedLabelColor = TextPrimary,
                            containerColor = BgDark,
                            labelColor = TextSecondary
                        ),
                        border = FilterChipDefaults.filterChipBorder(
                            enabled = true,
                            selected = selected,
                            borderColor = BorderDark,
                            selectedBorderColor = BorderSubtle
                        )
                    )
                }
            }

            // Reading input
            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                    Text("Current reading (${activeMeter.utilityType.unit})", color = TextSecondary, fontSize = 12.sp)
                    if (lastReading != null) {
                        Text(
                            "Last: ${BillingEngine.formatNumber(lastReading.readingValue, 1)}",
                            color = TextMuted,
                            fontSize = 12.sp,
                            fontFamily = FontFamily.Monospace
                        )
                    }
                }
                OutlinedTextField(
                    value = valueText,
                    onValueChange = {
                        valueText = it
                        errorMsg = null
                    },
                    placeholder = {
                        Text(
                            if (lastReading != null) "e.g. ${"%.1f".format(lastReading.readingValue + if (activeMeter.utilityType == UtilityType.ELECTRIC) 65 else 5)}"
                            else "0.0",
                            color = TextMuted,
                            fontFamily = FontFamily.Monospace
                        )
                    },
                    singleLine = true,
                    textStyle = TextStyle(
                        color = TextPrimary,
                        fontSize = 24.sp,
                        fontWeight = FontWeight.Bold,
                        fontFamily = FontFamily.Monospace
                    ),
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                    shape = RoundedCornerShape(14.dp),
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedBorderColor = TextSecondary,
                        unfocusedBorderColor = BorderDark,
                        focusedContainerColor = BgDark,
                        unfocusedContainerColor = BgDark
                    ),
                    modifier = Modifier.fillMaxWidth()
                )
            }

            // Live delta preview
            if (delta != null && delta >= 0) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(12.dp))
                        .background(BgDark)
                        .padding(horizontal = 14.dp, vertical = 10.dp),
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text(
                        "Added: +${BillingEngine.formatNumber(delta, if (activeMeter.utilityType == UtilityType.ELECTRIC) 1 else 2)} ${activeMeter.utilityType.unit}",
                        color = OkEmerald,
                        fontSize = 12.sp,
                        fontWeight = FontWeight.SemiBold,
                        fontFamily = FontFamily.Monospace
                    )
                    if (intervalCost != null) {
                        Text(
                            "Est. ${BillingEngine.formatPhp(intervalCost)}",
                            color = TextPrimary,
                            fontSize = 12.sp,
                            fontWeight = FontWeight.SemiBold,
                            fontFamily = FontFamily.Monospace
                        )
                    }
                }
            }

            // Camera / Gallery buttons
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxWidth()) {
                OutlinedButton(
                    onClick = { cameraLauncher.launch(null) },
                    shape = RoundedCornerShape(12.dp),
                    border = BorderStroke(1.dp, BorderSubtle),
                    modifier = Modifier.weight(1f)
                ) {
                    Icon(Icons.Rounded.CameraAlt, contentDescription = null, modifier = Modifier.size(16.dp), tint = TextPrimary)
                    Spacer(Modifier.width(6.dp))
                    Text("Camera", color = TextPrimary, fontSize = 12.sp)
                }
                OutlinedButton(
                    onClick = { galleryLauncher.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)) },
                    shape = RoundedCornerShape(12.dp),
                    border = BorderStroke(1.dp, BorderSubtle),
                    modifier = Modifier.weight(1f)
                ) {
                    Icon(Icons.Rounded.PhotoLibrary, contentDescription = null, modifier = Modifier.size(16.dp), tint = TextPrimary)
                    Spacer(Modifier.width(6.dp))
                    Text("Gallery", color = TextPrimary, fontSize = 12.sp)
                }
            }

            if (capturedBitmap != null || pickedUri != null) {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    Icon(Icons.Rounded.CheckCircle, contentDescription = null, tint = OkEmerald, modifier = Modifier.size(16.dp))
                    Text("Photo attached (saved privately on device)", color = OkEmerald, fontSize = 12.sp)
                }
            }

            // Optional note
            OutlinedTextField(
                value = notesText,
                onValueChange = { notesText = it },
                placeholder = { Text("Optional note (e.g., guests over, hot week)", color = TextMuted, fontSize = 13.sp) },
                singleLine = true,
                shape = RoundedCornerShape(12.dp),
                colors = OutlinedTextFieldDefaults.colors(
                    focusedBorderColor = BorderSubtle,
                    unfocusedBorderColor = BorderDark,
                    focusedContainerColor = BgDark,
                    unfocusedContainerColor = BgDark,
                    focusedTextColor = TextPrimary,
                    unfocusedTextColor = TextPrimary
                ),
                modifier = Modifier.fillMaxWidth()
            )

            if (errorMsg != null) {
                Text(errorMsg!!, color = SpikeRose, fontSize = 12.sp)
            }

            Row(horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxWidth()) {
                OutlinedButton(
                    onClick = onDismiss,
                    shape = RoundedCornerShape(12.dp),
                    border = BorderStroke(1.dp, BorderDark),
                    modifier = Modifier.weight(1f).height(48.dp)
                ) {
                    Text("Cancel", color = TextSecondary, fontSize = 13.sp)
                }
                Button(
                    onClick = {
                        when {
                            parsedValue == null || parsedValue < 0 -> errorMsg = "Enter a valid reading number."
                            lastReading != null && parsedValue < lastReading.readingValue ->
                                errorMsg = "Reading cannot be lower than ${BillingEngine.formatNumber(lastReading.readingValue, 1)}."
                            else -> {
                                val reading = MeterReading(
                                    id = Seeds.newId("r"),
                                    meterId = activeMeter.id,
                                    readingValue = parsedValue,
                                    readingDateMillis = System.currentTimeMillis(),
                                    notes = notesText.trim()
                                )
                                onSave(reading, capturedBitmap, pickedUri)
                            }
                        }
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = TextPrimary, contentColor = BgDark),
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier.weight(1f).height(48.dp)
                ) {
                    Text("Save reading", fontWeight = FontWeight.SemiBold, fontSize = 13.sp)
                }
            }
        }
    }
}
