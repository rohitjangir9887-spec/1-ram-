package com.ramagro.ai.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalInspectionMode
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil3.compose.AsyncImage
import com.ramagro.ai.R
import com.ramagro.ai.data.local.CalculationEntity
import com.ramagro.ai.data.local.PlotEntity
import com.ramagro.ai.data.local.TokenEntity
import com.ramagro.ai.data.model.ScanReport
import com.ramagro.ai.ui.components.*
import com.ramagro.ai.ui.theme.AgroTheme
import com.ramagro.ai.util.IntentHelper

@Composable
fun ReportsScreen(
    lang: String,
    reports: List<ScanReport>,
    plots: List<PlotEntity>,
    calcs: List<CalculationEntity>,
    tokens: List<TokenEntity>,
    onOpenReport: (ScanReport) -> Unit,
    onDeleteReport: (String) -> Unit
) {
    val c = AgroTheme.colors
    val ctx = LocalContext.current
    fun t(hi: String, en: String) = if (lang == "en") en else hi

    var tabIdx by remember { mutableIntStateOf(0) }
    var query by remember { mutableStateOf("") }
    var sevFilter by remember { mutableStateOf("all") }
    var deleteId by remember { mutableStateOf<String?>(null) }

    val filteredReports = remember(reports, query, sevFilter) {
        reports.filter { r ->
            val okSev = sevFilter == "all" || r.severity == sevFilter
            val okQ = query.isBlank() || "${r.diseaseName} ${r.crop} ${r.location}".contains(query, ignoreCase = true)
            okSev && okQ
        }
    }

    val previewPainter = if (LocalInspectionMode.current) painterResource(R.drawable.img_leaf_scanner) else null

    LazyColumn(
        modifier = Modifier.fillMaxSize().background(c.bg),
        contentPadding = PaddingValues(horizontal = 14.dp, vertical = 10.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        item {
            AppHeader(
                title = t("सेव रिपोर्ट व इतिहास", "Reports & History"),
                right = { StatusBadge(t("ऑफ़लाइन", "Offline"), BadgeTone.SUCCESS) }
            )
        }

        item {
            SegmentedToggle(
                options = listOf(t("रिपोर्ट", "Scans"), "Plot QR", t("गणना", "Calcs"), t("टोकन", "Tokens")),
                selectedIndex = tabIdx,
                onSelect = { tabIdx = it }
            )
        }

        when (tabIdx) {
            0 -> {
                item { SearchBar(query, { query = it }, t("फ़सल या समस्या खोजें...", "Search crop or issue...")) }
                item {
                    Row(
                        modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        listOf(
                            "all" to t("सभी", "All"),
                            "low" to t("हल्का", "Low"),
                            "moderate" to t("मध्यम", "Mod"),
                            "high" to t("गंभीर", "High"),
                            "treated" to t("ठीक", "Treated")
                        ).forEach { (k, lbl) ->
                            FilterChipPill(lbl, sevFilter == k, { sevFilter = k })
                        }
                    }
                }
                if (filteredReports.isEmpty()) {
                    item { EmptyState(t("कोई रिपोर्ट नहीं मिली", "No reports found"), icon = Icons.Default.Description) }
                } else {
                    items(filteredReports, key = { it.id }) { r ->
                        val (sevLbl, sevTone) = when (r.severity) {
                            "low" -> t("हल्का", "Low") to BadgeTone.INFO
                            "high" -> t("गंभीर", "High") to BadgeTone.ERROR
                            "unknown" -> t("अज्ञात", "Unknown") to BadgeTone.INFO
                            "treated" -> t("ठीक", "Treated") to BadgeTone.SUCCESS
                            else -> t("मध्यम", "Mod") to BadgeTone.WARNING
                        }
                        RaCard(padding = 12.dp, cornerRadius = 16.dp) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                Row(
                                    modifier = Modifier.weight(1f).clickable { onOpenReport(r) },
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                                ) {
                                    AsyncImage(
                                        model = r.imagePath.ifBlank { R.drawable.img_leaf_scanner },
                                        contentDescription = r.diseaseName,
                                        placeholder = previewPainter,
                                        error = previewPainter,
                                        contentScale = ContentScale.Crop,
                                        modifier = Modifier
                                            .size(52.dp)
                                            .clip(RoundedCornerShape(12.dp))
                                            .background(c.greenTint)
                                            .border(1.dp, c.divider, RoundedCornerShape(12.dp))
                                    )
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(r.diseaseName, fontSize = 14.sp, fontWeight = FontWeight.Bold, color = c.text, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                        Text("${r.crop} · ${r.location}", fontSize = 12.sp, color = c.textMuted, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                        Spacer(Modifier.height(4.dp))
                                        StatusBadge(sevLbl, sevTone)
                                    }
                                }
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    IconButton(onClick = { IntentHelper.shareWhatsApp(ctx, "${r.crop}: ${r.diseaseName}") }) {
                                        Box(modifier = Modifier.size(34.dp).clip(CircleShape).background(c.surface2), contentAlignment = Alignment.Center) {
                                            Icon(Icons.Default.Share, contentDescription = "Share", tint = c.primary, modifier = Modifier.size(16.dp))
                                        }
                                    }
                                    IconButton(onClick = { deleteId = r.id }) {
                                        Box(modifier = Modifier.size(34.dp).clip(CircleShape).background(c.errorBg), contentAlignment = Alignment.Center) {
                                            Icon(Icons.Default.Delete, contentDescription = "Delete", tint = c.error, modifier = Modifier.size(16.dp))
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }

            1 -> {
                if (plots.isEmpty()) {
                    item {
                        EmptyState(
                            title = t("कोई Plot QR नहीं सहेजा गया", "No Plot QR saved yet"),
                            desc = t("लाइव मैप में खेत मापकर Plot QR सेव करें।", "Measure a farm on Live Map to save Plot QR."),
                            icon = Icons.Default.LocationOn
                        )
                    }
                } else {
                    items(plots, key = { it.id }) { p ->
                        RaCard {
                            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                                Row(horizontalArrangement = Arrangement.spacedBy(10.dp), verticalAlignment = Alignment.CenterVertically) {
                                    Box(modifier = Modifier.size(42.dp).clip(CircleShape).background(c.greenTint), contentAlignment = Alignment.Center) {
                                        Icon(Icons.Default.LocationOn, contentDescription = null, tint = c.primary)
                                    }
                                    Column {
                                        Text(p.plotCode, fontWeight = FontWeight.Bold, color = c.text)
                                        Text("${p.areaBigha} बीघा · ${p.areaAcre} एकड़", fontSize = 12.sp, color = c.textMuted)
                                    }
                                }
                                StatusBadge("Offline QR", BadgeTone.SUCCESS)
                            }
                        }
                    }
                }
            }

            2 -> {
                if (calcs.isEmpty()) {
                    item { EmptyState(t("कोई सहेजी गई गणना नहीं", "No saved calculations"), icon = Icons.Default.Calculate) }
                } else {
                    items(calcs, key = { it.id }) { calc ->
                        RaCard {
                            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                                Row(horizontalArrangement = Arrangement.spacedBy(10.dp), verticalAlignment = Alignment.CenterVertically) {
                                    Box(modifier = Modifier.size(42.dp).clip(CircleShape).background(c.skyCard), contentAlignment = Alignment.Center) {
                                        Icon(Icons.Default.Grass, contentDescription = null, tint = c.info)
                                    }
                                    Column {
                                        Text("${calc.crop} (${calc.area} ${calc.unitLabel})", fontWeight = FontWeight.Bold, color = c.text)
                                        Text("Urea ${calc.ureaKg}kg · DAP ${calc.dapKg}kg · MOP ${calc.mopKg}kg", fontSize = 12.sp, color = c.textMuted)
                                    }
                                }
                                StatusBadge("NPK", BadgeTone.INFO)
                            }
                        }
                    }
                }
            }

            3 -> {
                if (tokens.isEmpty()) {
                    item { EmptyState(t("कोई स्थानीय टोकन नहीं", "No local tokens yet"), icon = Icons.Default.QrCode2) }
                } else {
                    items(tokens, key = { it.id }) { tk ->
                        RaCard {
                            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                                Row(horizontalArrangement = Arrangement.spacedBy(10.dp), verticalAlignment = Alignment.CenterVertically) {
                                    Box(modifier = Modifier.size(42.dp).clip(CircleShape).background(c.yellowCard), contentAlignment = Alignment.Center) {
                                        Icon(Icons.Default.QrCode2, contentDescription = null, tint = c.warning)
                                    }
                                    Column {
                                        Text(tk.tokenCode, fontWeight = FontWeight.Bold, color = c.text)
                                        Text("${tk.fertilizerName} × ${tk.bags}", fontSize = 12.sp, color = c.textMuted)
                                    }
                                }
                                StatusBadge(t("स्थानीय", "Local"), BadgeTone.WARNING)
                            }
                        }
                    }
                }
            }
        }
        item { Spacer(Modifier.height(8.dp)) }
    }

    if (deleteId != null) {
        ConfirmDialog(
            title = t("रिपोर्ट हटाएँ?", "Delete report?"),
            message = t("यह रिपोर्ट आपके फ़ोन से हट जाएगी।", "This report will be removed from local storage."),
            confirmLabel = t("हटाएँ", "Delete"),
            cancelLabel = t("रद्द करें", "Cancel"),
            onConfirm = {
                deleteId?.let(onDeleteReport)
                deleteId = null
            },
            onDismiss = { deleteId = null }
        )
    }
}
