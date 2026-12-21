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
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Delete
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Checkbox
import androidx.compose.material3.CheckboxDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import io.github.jeysi2405.metery.BuildConfig
import io.github.jeysi2405.metery.data.Meter
import io.github.jeysi2405.metery.data.Seeds
import io.github.jeysi2405.metery.data.UtilityType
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
import io.github.jeysi2405.metery.update.AppUpdater
import io.github.jeysi2405.metery.update.InstallMode
import io.github.jeysi2405.metery.update.SilentInstaller
import io.github.jeysi2405.metery.update.UpdateStatus
import kotlinx.coroutines.launch
import rikka.shizuku.Shizuku

@Composable
fun SettingsScreen(
    meters: List<Meter>,
    onAddMeter: (Meter) -> Unit,
    onDeleteMeter: (String) -> Unit,
    onExportJson: () -> Unit,
    onImportJson: () -> Unit,
    onResetDemo: () -> Unit,
    onClearAll: () -> Unit
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    var updateStatus by remember { mutableStateOf<UpdateStatus>(UpdateStatus.Idle) }
    var availableCache by remember { mutableStateOf<UpdateStatus.Available?>(null) }
    var installMode by remember { mutableStateOf(SilentInstaller.detectMode(context)) }

    DisposableEffect(Unit) {
        val listener = Shizuku.OnRequestPermissionResultListener { _, _ ->
            installMode = SilentInstaller.detectMode(context)
        }
        try {
            Shizuku.addRequestPermissionResultListener(listener)
        } catch (_: Throwable) {
            // Shizuku not installed / unavailable
        }
        onDispose {
            try {
                Shizuku.removeRequestPermissionResultListener(listener)
            } catch (_: Throwable) {
                // Ignore
            }
        }
    }

    var showAddMeter by remember { mutableStateOf(false) }
    var mLabel by remember { mutableStateOf("") }
    var mProvider by remember { mutableStateOf("meralco") }
    var mCutoff by remember { mutableStateOf("25") }
    var mOverride by remember { mutableStateOf("") }
    var mSubmeter by remember { mutableStateOf(false) }
    var mSewer by remember { mutableStateOf(false) }
    var mLifeline by remember { mutableStateOf(false) }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        // In-App Updater Card
        item {
            Card(
                colors = CardDefaults.cardColors(containerColor = CardDark),
                border = BorderStroke(1.dp, BorderDark),
                shape = RoundedCornerShape(18.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                        Column {
                            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                Text("App Updates", color = TextPrimary, fontSize = 14.sp, fontWeight = FontWeight.SemiBold)
                                Text(
                                    "v${BuildConfig.VERSION_NAME}",
                                    color = WaterCyan,
                                    fontSize = 10.sp,
                                    fontFamily = FontFamily.Monospace,
                                    modifier = Modifier
                                        .clip(RoundedCornerShape(6.dp))
                                        .background(BgDark)
                                        .padding(horizontal = 6.dp, vertical = 2.dp)
                                )
                            }
                            Text("Native Android · ${installMode.label}", color = TextMuted, fontSize = 11.sp)
                        }
                        OutlinedButton(
                            enabled = updateStatus !is UpdateStatus.Checking && updateStatus !is UpdateStatus.Downloading && updateStatus !is UpdateStatus.Installing,
                            onClick = {
                                scope.launch {
                                    installMode = SilentInstaller.detectMode(context)
                                    updateStatus = UpdateStatus.Checking
                                    val res = AppUpdater.checkLatestRelease(BuildConfig.VERSION_NAME)
                                    if (res is UpdateStatus.Available) availableCache = res
                                    updateStatus = res
                                }
                            },
                            shape = RoundedCornerShape(10.dp),
                            border = BorderStroke(1.dp, BorderSubtle),
                            contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp),
                            modifier = Modifier.height(34.dp)
                        ) {
                            if (updateStatus is UpdateStatus.Checking) {
                                CircularProgressIndicator(modifier = Modifier.size(14.dp), strokeWidth = 2.dp, color = TextPrimary)
                            } else {
                                Icon(Icons.Rounded.Refresh, contentDescription = null, modifier = Modifier.size(14.dp), tint = TextPrimary)
                            }
                            Spacer(Modifier.width(5.dp))
                            Text("Check", color = TextPrimary, fontSize = 12.sp)
                        }
                    }

                    when (val st = updateStatus) {
                        is UpdateStatus.UpToDate -> {
                            Row(
                                modifier = Modifier.fillMaxWidth().clip(RoundedCornerShape(12.dp)).background(OkEmerald.copy(alpha = 0.12f)).padding(12.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Icon(Icons.Rounded.CheckCircle, contentDescription = null, tint = OkEmerald, modifier = Modifier.size(16.dp))
                                Spacer(Modifier.width(8.dp))
                                Text("You're on the latest version (v${st.currentVersion}).", color = Color(0xFFA7F3D0), fontSize = 12.sp)
                            }
                        }
                        is UpdateStatus.Available -> {
                            Column(
                                modifier = Modifier.fillMaxWidth().clip(RoundedCornerShape(12.dp)).background(WaterCyan.copy(alpha = 0.12f)).padding(12.dp),
                                verticalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                                    Column {
                                        Text("Update available: v${st.latestVersion}", color = TextPrimary, fontSize = 13.sp, fontWeight = FontWeight.SemiBold)
                                        Text(
                                            "v${st.currentVersion} → v${st.latestVersion}" +
                                                if (st.apkSizeBytes > 0) " · ${AppUpdater.formatBytes(st.apkSizeBytes)}" else "",
                                            color = TextSecondary,
                                            fontSize = 11.sp
                                        )
                                    }
                                    Button(
                                        onClick = {
                                            installMode = SilentInstaller.detectMode(context)
                                            val canSilent = installMode == InstallMode.DEVICE_OWNER || installMode == InstallMode.SHIZUKU
                                            if (!canSilent && !AppUpdater.canInstallPackages(context)) {
                                                updateStatus = UpdateStatus.NeedsPermission
                                            } else {
                                                scope.launch {
                                                    updateStatus = UpdateStatus.Downloading(0, 0, st.apkSizeBytes)
                                                    val r = AppUpdater.downloadAndInstall(
                                                        context = context,
                                                        apkUrl = st.apkUrl,
                                                        fileName = st.apkName,
                                                        onProgress = { pct, dl, tot ->
                                                            updateStatus = UpdateStatus.Downloading(pct, dl, tot)
                                                        },
                                                        onInstalling = { modeLabel ->
                                                            updateStatus = UpdateStatus.Installing(modeLabel)
                                                        }
                                                    )
                                                    updateStatus = if (r.isSuccess) UpdateStatus.Idle else UpdateStatus.Error(r.exceptionOrNull()?.message ?: "Install failed.")
                                                }
                                            }
                                        },
                                        colors = ButtonDefaults.buttonColors(containerColor = TextPrimary, contentColor = BgDark),
                                        shape = RoundedCornerShape(8.dp),
                                        contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp),
                                        modifier = Modifier.height(34.dp)
                                    ) {
                                        Icon(MeteryIcons.Download, contentDescription = null, modifier = Modifier.size(14.dp))
                                        Spacer(Modifier.width(4.dp))
                                        Text("Update", fontSize = 12.sp, fontWeight = FontWeight.SemiBold)
                                    }
                                }
                                if (st.notes.isNotBlank()) {
                                    Text(st.notes, color = TextSecondary, fontSize = 11.sp, maxLines = 4)
                                }
                            }
                        }
                        is UpdateStatus.Downloading -> {
                            Column(
                                modifier = Modifier.fillMaxWidth().clip(RoundedCornerShape(12.dp)).background(BgDark).padding(12.dp),
                                verticalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                                    Text("Downloading APK…", color = TextSecondary, fontSize = 12.sp)
                                    Text("${st.progress}%", color = WaterCyan, fontSize = 12.sp, fontFamily = FontFamily.Monospace)
                                }
                                LinearProgressIndicator(
                                    progress = { st.progress / 100f },
                                    color = WaterCyan,
                                    trackColor = SurfaceDark,
                                    modifier = Modifier.fillMaxWidth().height(6.dp).clip(RoundedCornerShape(99.dp))
                                )
                            }
                        }
                        is UpdateStatus.Installing -> {
                            Row(
                                modifier = Modifier.fillMaxWidth().clip(RoundedCornerShape(12.dp)).background(WaterCyan.copy(alpha = 0.12f)).padding(12.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                CircularProgressIndicator(modifier = Modifier.size(16.dp), strokeWidth = 2.dp, color = WaterCyan)
                                Spacer(Modifier.width(10.dp))
                                Text("Installing silently (${st.modeLabel})…", color = TextPrimary, fontSize = 12.sp)
                            }
                        }
                        is UpdateStatus.NeedsPermission -> {
                            Row(
                                modifier = Modifier.fillMaxWidth().clip(RoundedCornerShape(12.dp)).background(ElectricAmber.copy(alpha = 0.12f)).padding(12.dp),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text("Allow unknown apps once for Metery.", color = ElectricAmber, fontSize = 11.sp, modifier = Modifier.weight(1f))
                                Spacer(Modifier.width(8.dp))
                                Button(
                                    onClick = {
                                        AppUpdater.openInstallPermissionSettings(context)
                                        availableCache?.let { updateStatus = it }
                                    },
                                    colors = ButtonDefaults.buttonColors(containerColor = ElectricAmber, contentColor = BgDark),
                                    shape = RoundedCornerShape(8.dp),
                                    contentPadding = PaddingValues(horizontal = 10.dp, vertical = 4.dp),
                                    modifier = Modifier.height(32.dp)
                                ) {
                                    Text("Allow", fontSize = 11.sp, fontWeight = FontWeight.SemiBold)
                                }
                            }
                        }
                        is UpdateStatus.Error -> {
                            Row(
                                modifier = Modifier.fillMaxWidth().clip(RoundedCornerShape(12.dp)).background(SpikeRose.copy(alpha = 0.12f)).padding(12.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Icon(MeteryIcons.ErrorOutline, contentDescription = null, tint = SpikeRose, modifier = Modifier.size(16.dp))
                                Spacer(Modifier.width(8.dp))
                                Text(st.message, color = Color(0xFFFECDD3), fontSize = 12.sp)
                            }
                        }
                        UpdateStatus.Idle, UpdateStatus.Checking -> Unit
                    }

                    if (installMode == InstallMode.SHIZUKU_NEEDS_PERMISSION) {
                        Row(
                            modifier = Modifier.fillMaxWidth().clip(RoundedCornerShape(12.dp)).background(WaterCyan.copy(alpha = 0.10f)).padding(12.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text("Grant Shizuku for silent updates (no install prompt).", color = TextSecondary, fontSize = 11.sp, modifier = Modifier.weight(1f))
                            Spacer(Modifier.width(8.dp))
                            Button(
                                onClick = { SilentInstaller.requestShizukuPermission() },
                                colors = ButtonDefaults.buttonColors(containerColor = WaterCyan, contentColor = BgDark),
                                shape = RoundedCornerShape(8.dp),
                                contentPadding = PaddingValues(horizontal = 10.dp, vertical = 4.dp),
                                modifier = Modifier.height(32.dp)
                            ) {
                                Text("Grant", fontSize = 11.sp, fontWeight = FontWeight.SemiBold)
                            }
                        }
                    }
                }
            }
        }

        // Meters Card
        item {
            Card(
                colors = CardDefaults.cardColors(containerColor = CardDark),
                border = BorderStroke(1.dp, BorderDark),
                shape = RoundedCornerShape(18.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                        Text("Meters", color = TextPrimary, fontSize = 14.sp, fontWeight = FontWeight.SemiBold)
                        OutlinedButton(
                            onClick = { showAddMeter = !showAddMeter },
                            shape = RoundedCornerShape(8.dp),
                            border = BorderStroke(1.dp, BorderSubtle),
                            contentPadding = PaddingValues(horizontal = 10.dp, vertical = 4.dp),
                            modifier = Modifier.height(32.dp)
                        ) {
                            Icon(if (showAddMeter) Icons.Rounded.Close else Icons.Rounded.Add, contentDescription = null, modifier = Modifier.size(14.dp), tint = TextPrimary)
                            Spacer(Modifier.width(4.dp))
                            Text(if (showAddMeter) "Close" else "Add", color = TextPrimary, fontSize = 12.sp)
                        }
                    }

                    if (meters.isEmpty()) {
                        Text("No meters configured.", color = TextMuted, fontSize = 12.sp, modifier = Modifier.padding(vertical = 8.dp))
                    } else {
                        meters.forEachIndexed { idx, m ->
                            if (idx > 0) HorizontalDivider(color = BorderDark.copy(alpha = 0.6f))
                            val isWater = m.utilityType == UtilityType.WATER
                            Row(
                                modifier = Modifier.fillMaxWidth().padding(vertical = 6.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.weight(1f)) {
                                    Box(
                                        modifier = Modifier.size(34.dp).clip(RoundedCornerShape(9.dp)).background((if (isWater) WaterCyan else ElectricAmber).copy(alpha = 0.12f)),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        Icon(if (isWater) MeteryIcons.WaterDrop else MeteryIcons.ElectricBolt, contentDescription = null, tint = if (isWater) WaterCyan else ElectricAmber, modifier = Modifier.size(17.dp))
                                    }
                                    Spacer(Modifier.width(10.dp))
                                    Column {
                                        Text(m.label, color = TextPrimary, fontSize = 13.sp, fontWeight = FontWeight.Medium)
                                        Text(
                                            "${m.providerSlug.replace('_', ' ')} · Cutoff ${m.billingCutoffDay}" +
                                                (if (m.isSubmeter) " · Submeter" else ""),
                                            color = TextMuted,
                                            fontSize = 11.sp
                                        )
                                    }
                                }
                                IconButton(onClick = { onDeleteMeter(m.id) }, modifier = Modifier.size(32.dp)) {
                                    Icon(Icons.Rounded.Delete, contentDescription = "Delete", tint = TextMuted, modifier = Modifier.size(16.dp))
                                }
                            }
                        }
                    }

                    AnimatedVisibility(visible = showAddMeter) {
                        Column(modifier = Modifier.padding(top = 8.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                            HorizontalDivider(color = BorderDark)
                            val fieldColors = OutlinedTextFieldDefaults.colors(
                                focusedBorderColor = BorderSubtle,
                                unfocusedBorderColor = BorderDark,
                                focusedContainerColor = BgDark,
                                unfocusedContainerColor = BgDark,
                                focusedTextColor = TextPrimary,
                                unfocusedTextColor = TextPrimary
                            )
                            OutlinedTextField(
                                value = mLabel,
                                onValueChange = { mLabel = it },
                                placeholder = { Text("Label (e.g., 2nd Floor Submeter)", color = TextMuted, fontSize = 12.sp) },
                                singleLine = true,
                                shape = RoundedCornerShape(10.dp),
                                colors = fieldColors,
                                modifier = Modifier.fillMaxWidth()
                            )
                            Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                listOf("meralco" to "Meralco", "maynilad" to "Maynilad", "manila_water" to "Manila W.").forEach { (slug, lbl) ->
                                    val sel = mProvider == slug
                                    Box(
                                        modifier = Modifier
                                            .weight(1f)
                                            .clip(RoundedCornerShape(8.dp))
                                            .background(if (sel) SurfaceDark else BgDark)
                                            .clickable { mProvider = slug }
                                            .padding(vertical = 8.dp),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        Text(lbl, color = if (sel) TextPrimary else TextMuted, fontSize = 11.sp, fontWeight = if (sel) FontWeight.SemiBold else FontWeight.Normal)
                                    }
                                }
                            }
                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                OutlinedTextField(
                                    value = mCutoff,
                                    onValueChange = { mCutoff = it },
                                    placeholder = { Text("Cutoff day", color = TextMuted, fontSize = 12.sp) },
                                    singleLine = true,
                                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                                    shape = RoundedCornerShape(10.dp),
                                    colors = fieldColors,
                                    modifier = Modifier.weight(1f)
                                )
                                OutlinedTextField(
                                    value = mOverride,
                                    onValueChange = { mOverride = it },
                                    placeholder = { Text("Override ₱ (opt)", color = TextMuted, fontSize = 12.sp) },
                                    singleLine = true,
                                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                                    shape = RoundedCornerShape(10.dp),
                                    colors = fieldColors,
                                    modifier = Modifier.weight(1f)
                                )
                            }
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Checkbox(checked = mSubmeter, onCheckedChange = { mSubmeter = it }, colors = CheckboxDefaults.colors(checkedColor = OkEmerald, checkmarkColor = BgDark))
                                Text("Sub-meter", color = TextSecondary, fontSize = 12.sp)
                                Spacer(Modifier.width(12.dp))
                                if (mProvider == "meralco") {
                                    Checkbox(checked = mLifeline, onCheckedChange = { mLifeline = it }, colors = CheckboxDefaults.colors(checkedColor = ElectricAmber, checkmarkColor = BgDark))
                                    Text("Lifeline", color = TextSecondary, fontSize = 12.sp)
                                } else {
                                    Checkbox(checked = mSewer, onCheckedChange = { mSewer = it }, colors = CheckboxDefaults.colors(checkedColor = WaterCyan, checkmarkColor = BgDark))
                                    Text("Sewer line", color = TextSecondary, fontSize = 12.sp)
                                }
                            }
                            Button(
                                onClick = {
                                    if (mLabel.isNotBlank()) {
                                        val isWater = mProvider != "meralco"
                                        onAddMeter(
                                            Meter(
                                                id = Seeds.newId("meter"),
                                                label = mLabel.trim(),
                                                providerSlug = mProvider,
                                                utilityType = if (isWater) UtilityType.WATER else UtilityType.ELECTRIC,
                                                billingCutoffDay = (mCutoff.toIntOrNull() ?: 15).coerceIn(1, 28),
                                                hasSewerConnection = mSewer,
                                                isLifelineEligible = mLifeline,
                                                isSubmeter = mSubmeter,
                                                customRateOverride = mOverride.toDoubleOrNull()?.takeIf { it > 0 }
                                            )
                                        )
                                        mLabel = ""; mOverride = ""; mSubmeter = false; mSewer = false; mLifeline = false; showAddMeter = false
                                    }
                                },
                                colors = ButtonDefaults.buttonColors(containerColor = TextPrimary, contentColor = BgDark),
                                shape = RoundedCornerShape(10.dp),
                                modifier = Modifier.fillMaxWidth().height(44.dp)
                            ) {
                                Text("Save meter", fontWeight = FontWeight.SemiBold, fontSize = 13.sp)
                            }
                        }
                    }
                }
            }
        }

        // Data & Backup Card
        item {
            Card(
                colors = CardDefaults.cardColors(containerColor = CardDark),
                border = BorderStroke(1.dp, BorderDark),
                shape = RoundedCornerShape(18.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text("Data & Backup", color = TextPrimary, fontSize = 14.sp, fontWeight = FontWeight.SemiBold)
                    Text("All readings and meter photos stay privately on this device.", color = TextMuted, fontSize = 11.sp)
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                        OutlinedButton(onClick = onExportJson, shape = RoundedCornerShape(10.dp), border = BorderStroke(1.dp, BorderSubtle), modifier = Modifier.weight(1f)) {
                            Icon(MeteryIcons.Download, contentDescription = null, modifier = Modifier.size(15.dp), tint = TextPrimary)
                            Spacer(Modifier.width(5.dp))
                            Text("Export", color = TextPrimary, fontSize = 12.sp)
                        }
                        OutlinedButton(onClick = onImportJson, shape = RoundedCornerShape(10.dp), border = BorderStroke(1.dp, BorderSubtle), modifier = Modifier.weight(1f)) {
                            Icon(MeteryIcons.Upload, contentDescription = null, modifier = Modifier.size(15.dp), tint = TextPrimary)
                            Spacer(Modifier.width(5.dp))
                            Text("Import", color = TextPrimary, fontSize = 12.sp)
                        }
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                        OutlinedButton(onClick = onResetDemo, shape = RoundedCornerShape(10.dp), border = BorderStroke(1.dp, BorderDark), modifier = Modifier.weight(1f)) {
                            Icon(MeteryIcons.RestartAlt, contentDescription = null, modifier = Modifier.size(15.dp), tint = TextSecondary)
                            Spacer(Modifier.width(5.dp))
                            Text("Sample data", color = TextSecondary, fontSize = 12.sp)
                        }
                        OutlinedButton(onClick = onClearAll, shape = RoundedCornerShape(10.dp), border = BorderStroke(1.dp, SpikeRose.copy(alpha = 0.3f)), modifier = Modifier.weight(1f)) {
                            Icon(Icons.Rounded.Delete, contentDescription = null, modifier = Modifier.size(15.dp), tint = SpikeRose)
                            Spacer(Modifier.width(5.dp))
                            Text("Clear all", color = SpikeRose, fontSize = 12.sp)
                        }
                    }
                }
            }
        }
        item { Spacer(Modifier.height(12.dp)) }
    }
}
