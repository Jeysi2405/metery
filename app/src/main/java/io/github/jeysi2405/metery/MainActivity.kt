package io.github.jeysi2405.metery

import android.graphics.Color as AndroidColor
import android.os.Bundle
import android.widget.Toast
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.ElectricBolt
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material.icons.rounded.Speed
import androidx.compose.material.icons.rounded.Tune
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationBarItemDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import io.github.jeysi2405.metery.data.MeteryStore
import io.github.jeysi2405.metery.data.Seeds
import io.github.jeysi2405.metery.data.UtilityType
import io.github.jeysi2405.metery.domain.BillingEngine
import io.github.jeysi2405.metery.ui.components.LogReadingSheet
import io.github.jeysi2405.metery.ui.components.MeteryLogoCanvas
import io.github.jeysi2405.metery.ui.screens.AppliancesScreen
import io.github.jeysi2405.metery.ui.screens.OverviewScreen
import io.github.jeysi2405.metery.ui.screens.RatesScreen
import io.github.jeysi2405.metery.ui.screens.SettingsScreen
import io.github.jeysi2405.metery.ui.theme.BgDark
import io.github.jeysi2405.metery.ui.theme.BorderDark
import io.github.jeysi2405.metery.ui.theme.MeteryTheme
import io.github.jeysi2405.metery.ui.theme.TextMuted
import io.github.jeysi2405.metery.ui.theme.TextPrimary
import io.github.jeysi2405.metery.ui.theme.WaterCyan

enum class NavTab(val label: String, val icon: ImageVector) {
    OVERVIEW("Overview", Icons.Rounded.Speed),
    RATES("Rates", Icons.Rounded.Tune),
    APPLIANCES("Appliances", Icons.Rounded.ElectricBolt),
    SETTINGS("Settings", Icons.Rounded.Settings)
}

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge(
            statusBarStyle = SystemBarStyle.dark(AndroidColor.BLACK),
            navigationBarStyle = SystemBarStyle.dark(AndroidColor.BLACK)
        )
        val store = MeteryStore(applicationContext)
        setContent {
            MeteryTheme {
                MeteryApp(store = store)
            }
        }
    }
}

@Composable
private fun MeteryApp(store: MeteryStore) {
    val context = LocalContext.current
    var state by remember { mutableStateOf(store.load()) }
    var activeTab by remember { mutableStateOf(NavTab.OVERVIEW) }
    var logOpen by remember { mutableStateOf(false) }
    var logDefaultMeterId by remember { mutableStateOf<String?>(null) }

    fun updateState(newState: io.github.jeysi2405.metery.data.MeteryState) {
        state = newState
        store.save(newState)
    }

    val exportLauncher = rememberLauncherForActivityResult(ActivityResultContracts.CreateDocument("application/json")) { uri ->
        if (uri != null) {
            try {
                context.contentResolver.openOutputStream(uri)?.use { it.write(store.exportJson(state).toByteArray()) }
                Toast.makeText(context, "Backup exported.", Toast.LENGTH_SHORT).show()
            } catch (_: Exception) {
                Toast.makeText(context, "Export failed.", Toast.LENGTH_SHORT).show()
            }
        }
    }

    val importLauncher = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
        if (uri != null) {
            try {
                val raw = context.contentResolver.openInputStream(uri)?.bufferedReader()?.use { it.readText() }
                if (raw != null) {
                    state = store.importJson(raw)
                    Toast.makeText(context, "Backup restored.", Toast.LENGTH_SHORT).show()
                }
            } catch (_: Exception) {
                Toast.makeText(context, "Invalid backup file.", Toast.LENGTH_SHORT).show()
            }
        }
    }

    val metricsByMeter = remember(state.meters, state.readings, state.rateSchedules) {
        state.meters.associate { meter ->
            val sched = state.rateSchedules.find { it.providerSlug == meter.providerSlug } ?: state.rateSchedules.first()
            meter.id to BillingEngine.computeCycleMetrics(meter, state.readings, sched)
        }
    }

    val primaryElec = state.meters.firstOrNull { it.utilityType == UtilityType.ELECTRIC && !it.isSubmeter }
        ?: state.meters.firstOrNull { it.utilityType == UtilityType.ELECTRIC }
    val primaryElecMetrics = primaryElec?.let { metricsByMeter[it.id] }
    val effectiveElecRate = primaryElecMetrics?.projectedBill?.effectiveRatePerUnit?.takeIf { it > 0 }
        ?: state.rateSchedules.firstOrNull { it.utilityType == UtilityType.ELECTRIC }?.headlineRate
        ?: 15.55

    Scaffold(
        containerColor = BgDark,
        topBar = {
            Surface(color = BgDark) {
                Box(modifier = Modifier.fillMaxWidth()) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .statusBarsPadding()
                            .height(58.dp)
                            .padding(horizontal = 16.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                            MeteryLogoCanvas(size = 28.dp)
                            Text("Metery", color = TextPrimary, fontSize = 16.sp, fontWeight = FontWeight.SemiBold)
                        }
                        Button(
                            enabled = state.meters.isNotEmpty(),
                            onClick = {
                                logDefaultMeterId = null
                                logOpen = true
                            },
                            colors = ButtonDefaults.buttonColors(containerColor = TextPrimary, contentColor = BgDark),
                            shape = RoundedCornerShape(10.dp),
                            contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp),
                            modifier = Modifier.height(34.dp)
                        ) {
                            Icon(Icons.Rounded.Add, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(Modifier.width(4.dp))
                            Text("Log reading", fontSize = 12.sp, fontWeight = FontWeight.SemiBold)
                        }
                    }
                    HorizontalDivider(color = BorderDark, modifier = Modifier.align(Alignment.BottomCenter))
                }
            }
        },
        bottomBar = {
            Surface(color = BgDark) {
                Box {
                    HorizontalDivider(color = BorderDark)
                    NavigationBar(containerColor = BgDark, tonalElevation = 0.dp) {
                        NavTab.entries.forEach { tab ->
                            val selected = activeTab == tab
                            NavigationBarItem(
                                selected = selected,
                                onClick = { activeTab = tab },
                                icon = { Icon(tab.icon, contentDescription = tab.label, modifier = Modifier.size(22.dp)) },
                                label = { Text(tab.label, fontSize = 10.sp, fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Normal) },
                                colors = NavigationBarItemDefaults.colors(
                                    selectedIconColor = WaterCyan,
                                    selectedTextColor = TextPrimary,
                                    unselectedIconColor = TextMuted,
                                    unselectedTextColor = TextMuted,
                                    indicatorColor = Color.Transparent
                                )
                            )
                        }
                    }
                }
            }
        }
    ) { innerPadding ->
        Box(modifier = Modifier.fillMaxSize().padding(innerPadding)) {
            when (activeTab) {
                NavTab.OVERVIEW -> OverviewScreen(
                    meters = state.meters,
                    readings = state.readings,
                    metricsByMeter = metricsByMeter,
                    rateSchedules = state.rateSchedules,
                    resolvePhotoFile = { store.photoFile(it) },
                    onOpenLog = { meterId ->
                        logDefaultMeterId = meterId
                        logOpen = true
                    },
                    onDeleteReading = { r ->
                        store.deletePhoto(r.photoFileName)
                        updateState(state.copy(readings = state.readings.filterNot { it.id == r.id }))
                    },
                    onGoToSettings = { activeTab = NavTab.SETTINGS }
                )
                NavTab.RATES -> RatesScreen(
                    rateSchedules = state.rateSchedules,
                    onUpdateSchedule = { updated ->
                        updateState(state.copy(rateSchedules = state.rateSchedules.map { if (it.id == updated.id) updated else it }))
                    }
                )
                NavTab.APPLIANCES -> AppliancesScreen(
                    appliances = state.appliances,
                    effectiveElectricRate = effectiveElecRate,
                    projectedElectricTotal = primaryElecMetrics?.projectedBill?.total,
                    onAddAppliance = { a -> updateState(state.copy(appliances = state.appliances + a)) },
                    onDeleteAppliance = { id -> updateState(state.copy(appliances = state.appliances.filterNot { it.id == id })) }
                )
                NavTab.SETTINGS -> SettingsScreen(
                    meters = state.meters,
                    onAddMeter = { m -> updateState(state.copy(meters = state.meters + m)) },
                    onDeleteMeter = { id ->
                        state.readings.filter { it.meterId == id }.forEach { store.deletePhoto(it.photoFileName) }
                        updateState(state.copy(
                            meters = state.meters.filterNot { it.id == id },
                            readings = state.readings.filterNot { it.meterId == id }
                        ))
                    },
                    onExportJson = { exportLauncher.launch("metery-backup.json") },
                    onImportJson = { importLauncher.launch(arrayOf("application/json", "*/*")) },
                    onResetDemo = {
                        store.clearAllPhotos()
                        updateState(Seeds.demoState())
                    },
                    onClearAll = {
                        store.clearAllPhotos()
                        updateState(state.copy(meters = emptyList(), readings = emptyList(), appliances = emptyList()))
                    }
                )
            }
        }
    }

    if (logOpen) {
        LogReadingSheet(
            meters = state.meters,
            readings = state.readings,
            rateSchedules = state.rateSchedules,
            defaultMeterId = logDefaultMeterId,
            onDismiss = { logOpen = false },
            onSave = { reading, bmp, uri ->
                val photoName = when {
                    bmp != null -> store.savePhotoFromBitmap(bmp)
                    uri != null -> store.savePhotoFromUri(uri)
                    else -> null
                }
                val finalReading = if (photoName != null) reading.copy(photoFileName = photoName) else reading
                updateState(state.copy(readings = state.readings + finalReading))
                logOpen = false
            }
        )
    }
}
