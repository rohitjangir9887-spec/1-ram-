package com.ramagro.ai.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.ramagro.ai.data.seed.AgriData
import com.ramagro.ai.ui.MainViewModel
import com.ramagro.ai.ui.components.*
import com.ramagro.ai.ui.theme.AgroTheme
import com.ramagro.ai.util.GeoMath
import com.ramagro.ai.util.IntentHelper
import java.util.Locale
import kotlin.math.roundToInt

@Composable
fun GrainCalcScreen(
    vm: MainViewModel,
    lang: String,
    onBack: () -> Unit
) {
    val c = AgroTheme.colors
    val en = lang == "en"
    val context = LocalContext.current
    val weather by vm.weather.collectAsState()
    val soil by vm.soil.collectAsState()
    val nasaRain by vm.nasaRain.collectAsState()
    val loadingEnv by vm.loadingEnv.collectAsState()

    var tab by remember { mutableIntStateOf(0) } // 0 = Seeds, 1 = Soil & Water, 2 = Area Converter
    var seedCrop by remember { mutableStateOf("गेहूँ") }
    var seedBigha by remember { mutableStateOf("2") }
    var waterCrop by remember { mutableStateOf("गेहूँ") }
    var waterBigha by remember { mutableStateOf("2") }
    var bighaInput by remember { mutableStateOf("1") }

    val seedSpec = AgriData.SEED_SPECS[seedCrop] ?: AgriData.SEED_SPECS["गेहूँ"]!!
    val bighaNum = (seedBigha.toDoubleOrNull() ?: 1.0).coerceAtLeast(0.1)
    val acres = bighaNum * 0.625
    val seedKg = ((seedSpec.seedRatePerAcreKg * acres) * 10.0).roundToInt() / 10.0
    val totalSeeds = (seedKg * 1000.0 * seedSpec.seedsPerGram).roundToInt()
    val expectedPlants = (totalSeeds * (seedSpec.germPct / 100.0)).roundToInt()

    val waterArea = (waterBigha.toDoubleOrNull() ?: 1.0).coerceAtLeast(0.1)
    val waterWeatherReady = weather.temp != null
    val waterBudget = remember(waterCrop, waterArea, weather) {
        weather.temp?.let { t ->
            GeoMath.estimateWaterBudget(
                crop = waterCrop,
                areaBigha = waterArea,
                temp = t,
                rainMm = weather.rainMm ?: 0.0,
                soilMoisture = weather.soilMoisture,
                et0Override = weather.et0Mm
            )
        }
    }

    val convBigha = (bighaInput.toDoubleOrNull() ?: 1.0).coerceAtLeast(0.0)

    LaunchedEffect(tab) {
        if (tab == 1 && soil == null && !loadingEnv) {
            vm.loadSoilAndNasa()
        }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(c.bg)
    ) {
        Box(modifier = Modifier.padding(horizontal = 16.dp, vertical = 4.dp)) {
            AppHeader(
                title = if (en) "Seeds, Soil & Area" else "बीज, मिट्टी व बीघा माप",
                onBack = onBack
            )
        }

        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(start = 16.dp, end = 16.dp, bottom = 24.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            item {
                SegmentedToggle(
                    options = listOf(
                        if (en) "Seeds" else "बीज हिसाब",
                        if (en) "Soil/Water" else "मिट्टी/पानी",
                        if (en) "Area Conv" else "बीघा बदलें"
                    ),
                    selectedIndex = tab,
                    onSelect = { tab = it }
                )
            }

            when (tab) {
                0 -> {
                    item {
                        RaCard {
                            Text(
                                text = if (en) "Seed & Plant Count Calculator" else "बीज मात्रा व दाना संख्या",
                                style = MaterialTheme.typography.titleMedium,
                                color = c.text
                            )
                            Spacer(Modifier.height(10.dp))
                            WrapChipRow(AgriData.SEED_SPECS.keys.toList(), seedCrop) { seedCrop = it }
                            Spacer(Modifier.height(10.dp))
                            OutlinedTextField(
                                value = seedBigha,
                                onValueChange = { seedBigha = it },
                                label = { Text(if (en) "Area (Pucca Bigha)" else "क्षेत्रफल (पक्का बीघा)") },
                                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                                singleLine = true,
                                modifier = Modifier.fillMaxWidth().testTag("seed_bigha_input")
                            )
                        }
                    }
                    item {
                        RaCard(containerColor = c.greenTint, borderColor = c.primary.copy(alpha = 0.2f)) {
                            MetricRow(if (en) "Required Seed" else "आवश्यक बीज मात्रा", "$seedKg kg")
                            MetricRow(if (en) "Est. Total Seeds" else "कुल अनुमानित दाने", GeoMath.formatInr(totalSeeds))
                            MetricRow(if (en) "Expected Plants (${seedSpec.germPct}% germ)" else "अनुमानित पौधे (${seedSpec.germPct}% अंकुरण)", GeoMath.formatInr(expectedPlants))
                            MetricRow(if (en) "Row Spacing" else "दूरी अनुशंसा", seedSpec.spacingNote)
                            Spacer(Modifier.height(10.dp))
                            PrimaryButton(
                                text = if (en) "Save Seed Log Offline" else "बीज हिसाब सेव करें",
                                icon = Icons.Default.Save,
                                compact = true,
                                onClick = { vm.saveGrainLog(seedCrop, bighaNum, seedKg, totalSeeds) }
                            )
                        }
                    }
                }
                1 -> {
                    item {
                        RaCard {
                            Text(
                                text = if (en) "Daily Irrigation Water Budget" else "दैनिक सिंचाई जल अनुमान",
                                style = MaterialTheme.typography.titleMedium,
                                color = c.text
                            )
                            Spacer(Modifier.height(8.dp))
                            WrapChipRow(listOf("गेहूँ", "सरसों", "धान", "टमाटर", "प्याज़", "बाजरा", "चना", "कपास"), waterCrop) { waterCrop = it }
                            Spacer(Modifier.height(8.dp))
                            OutlinedTextField(
                                value = waterBigha,
                                onValueChange = { waterBigha = it },
                                label = { Text(if (en) "Area (Bigha)" else "क्षेत्रफल (बीघा)") },
                                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                                singleLine = true,
                                modifier = Modifier.fillMaxWidth()
                            )
                            Spacer(Modifier.height(10.dp))
                            if (waterBudget != null && waterWeatherReady) {
                                Box(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .clip(RoundedCornerShape(10.dp))
                                        .background(if (waterBudget.irrigateNow) c.warningBg else c.successBg)
                                        .padding(12.dp)
                                ) {
                                    Text(
                                        text = waterBudget.note,
                                        fontSize = 13.sp,
                                        color = if (waterBudget.irrigateNow) c.warning else c.success,
                                        fontWeight = FontWeight.Medium
                                    )
                                }
                                Spacer(Modifier.height(8.dp))
                                MetricRow("Kc / ET0", "${waterBudget.kc} / ${waterBudget.et0} mm")
                                MetricRow(if (en) "Daily Water Need" else "दैनिक पानी आवश्यकता", "${GeoMath.formatInr(waterBudget.litersPerDay)} L")
                            } else {
                                Box(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .clip(RoundedCornerShape(10.dp))
                                        .background(c.surface2)
                                        .padding(12.dp)
                                ) {
                                    Text(
                                        text = if (en) "Live weather data is not available yet — refresh Weather to compute a model-based irrigation estimate."
                                        else "ताज़ा मौसम डेटा अभी उपलब्ध नहीं है — जल अनुमान के लिए मौसम स्क्रीन से डेटा रिफ्रेश करें।",
                                        fontSize = 12.5.sp,
                                        color = c.text2
                                    )
                                }
                            }
                        }
                    }
                    item {
                        RaCard {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = if (en) "Satellite Soil & Rain Data" else "SoilGrids व NASA वर्षा डेटा",
                                    style = MaterialTheme.typography.titleMedium,
                                    color = c.text
                                )
                                IconButton(onClick = { vm.loadSoilAndNasa() }) {
                                    Icon(Icons.Default.Refresh, contentDescription = "Refresh", tint = c.primary)
                                }
                            }
                            if (loadingEnv) {
                                LinearProgressIndicator(modifier = Modifier.fillMaxWidth().padding(vertical = 8.dp))
                            } else {
                                soil?.let {
                                    MetricRow("Soil pH", it.ph?.toString() ?: "—")
                                    MetricRow("Organic Carbon (g/kg)", it.soc?.toString() ?: "—")
                                    MetricRow("Clay / Sand (%)", "${it.clay ?: "—"} / ${it.sand ?: "—"}")
                                    Text(it.source, fontSize = 11.sp, color = c.textMuted)
                                } ?: Text(
                                    text = if (en) "SoilGrids estimate unavailable offline." else "SoilGrids अनुमान ऑफ़लाइन उपलब्ध नहीं है।",
                                    fontSize = 12.5.sp,
                                    color = c.text2
                                )
                                Spacer(Modifier.height(8.dp))
                                nasaRain?.let {
                                    MetricRow(
                                        if (en) "NASA POWER (${it.days}d rain)" else "NASA POWER (${it.days} दिन वर्षा)",
                                        "${it.totalRainMm} mm (avg ${it.avgRainMm})"
                                    )
                                }
                            }
                            Spacer(Modifier.height(10.dp))
                            PrimaryButton(
                                text = if (en) "Open Soil Health Card Portal" else "मृदा स्वास्थ्य कार्ड पोर्टल खोलें",
                                icon = Icons.Default.OpenInNew,
                                variant = ButtonVariant.SOFT,
                                compact = true,
                                onClick = { IntentHelper.openUrl(context, "https://soilhealth.dac.gov.in") }
                            )
                        }
                    }
                }
                2 -> {
                    item {
                        RaCard {
                            Text(
                                text = if (en) "Rajasthan Bigha Converter" else "बीघा · एकड़ · हेक्टेयर कन्वर्टर",
                                style = MaterialTheme.typography.titleMedium,
                                color = c.text
                            )
                            Spacer(Modifier.height(10.dp))
                            OutlinedTextField(
                                value = bighaInput,
                                onValueChange = { bighaInput = it },
                                label = { Text(if (en) "Pucca Bigha (2529.29 m²)" else "पक्का बीघा (राज. 2529.29 m²)") },
                                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                                singleLine = true,
                                modifier = Modifier.fillMaxWidth().testTag("converter_bigha_input")
                            )
                            Spacer(Modifier.height(12.dp))
                            val sqm = convBigha * 2529.285
                            MetricRow(if (en) "Acre" else "एकड़", "%.3f".format(Locale.US, sqm / 4046.8564))
                            MetricRow(if (en) "Hectare" else "हेक्टेयर", "%.3f".format(Locale.US, sqm / 10000.0))
                            MetricRow(if (en) "Kachha Bigha" else "कच्चा बीघा", "%.3f".format(Locale.US, sqm / 1618.74))
                            MetricRow(if (en) "Guntha" else "गुंटा", "%.2f".format(Locale.US, sqm / 101.17))
                            MetricRow(if (en) "Square Meters (m²)" else "वर्ग मीटर (m²)", GeoMath.formatInr(sqm.roundToInt()))
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun MetricRow(label: String, value: String) {
    val c = AgroTheme.colors
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 5.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(label, fontSize = 13.sp, color = c.text2)
        Text(value, fontSize = 13.5.sp, fontWeight = FontWeight.Bold, color = c.text)
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun WrapChipRow(items: List<String>, selected: String, onSelect: (String) -> Unit) {
    FlowRow(
        horizontalArrangement = Arrangement.spacedBy(6.dp),
        verticalArrangement = Arrangement.spacedBy(6.dp)
    ) {
        items.forEach { item ->
            FilterChipPill(
                text = item,
                selected = item == selected,
                onClick = { onSelect(item) }
            )
        }
    }
}
