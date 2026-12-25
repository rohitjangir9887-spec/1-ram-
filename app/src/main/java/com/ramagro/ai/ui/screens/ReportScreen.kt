package com.ramagro.ai.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalInspectionMode
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil3.compose.AsyncImage
import com.ramagro.ai.R
import com.ramagro.ai.data.model.ScanReport
import com.ramagro.ai.ui.components.*
import com.ramagro.ai.ui.theme.AgroTheme
import com.ramagro.ai.util.IntentHelper

@Composable
fun ReportScreen(
    lang: String,
    report: ScanReport?,
    speakingId: String?,
    onBack: () -> Unit,
    onSave: (ScanReport) -> Unit,
    onAskGpt: (String) -> Unit,
    onScanAgain: (String) -> Unit,
    onToggleSpeak: (String, String) -> Unit,
    onReportToRadar: (ScanReport) -> Unit = {}
) {
    if (report == null) return
    val c = AgroTheme.colors
    val ctx = LocalContext.current
    fun t(hi: String, en: String) = if (lang == "en") en else hi

    var tabIdx by remember { mutableIntStateOf(0) }
    val rx = if (tabIdx == 1) report.chemical else report.organic
    val (sevLabel, sevTone) = when (report.severity) {
        "low" -> t("हल्का स्तर", "Low") to BadgeTone.INFO
        "high" -> t("गंभीर सावधानी", "High") to BadgeTone.ERROR
        "unknown" -> t("गंभीरता अज्ञात", "Unknown") to BadgeTone.INFO
        "treated" -> t("उपचार हो चुका", "Treated") to BadgeTone.SUCCESS
        else -> t("मध्यम सावधानी", "Moderate") to BadgeTone.WARNING
    }

    val speechText = "${report.crop} — ${report.diseaseName}। ${rx.name} ${rx.amount} ${rx.perUnit}। " +
        t("पुष्टि के लिए कृषि विशेषज्ञ या लेबल देखें।", "Verify with product label or agri expert.")

    val previewPainter = if (LocalInspectionMode.current) painterResource(R.drawable.img_leaf_scanner) else null

    LazyColumn(
        modifier = Modifier.fillMaxSize().background(c.bg),
        contentPadding = PaddingValues(horizontal = 14.dp, vertical = 10.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            AppHeader(
                title = t("जाँच रिपोर्ट", "Scan Report"),
                onBack = onBack,
                right = {
                    IconButton(
                        onClick = {
                            val txt = "Ram Agro AI\n${t("फ़सल", "Crop")}: ${report.crop}\n${t("विषय", "Issue")}: ${report.diseaseName}\n${t("स्रोत", "Source")}: ${report.subtitle}\n${rx.name}: ${rx.amount} / ${rx.perUnit}"
                            IntentHelper.shareWhatsApp(ctx, txt)
                        }
                    ) {
                        Icon(Icons.Default.Share, contentDescription = "Share", tint = c.text, modifier = Modifier.size(20.dp))
                    }
                    IconButton(onClick = { onSave(report) }) {
                        Icon(Icons.Default.Bookmark, contentDescription = "Save", tint = c.primary, modifier = Modifier.size(20.dp))
                    }
                }
            )
        }

        item {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(184.dp)
                    .clip(RoundedCornerShape(16.dp))
                    .background(c.sageCard)
                    .border(1.dp, c.border, RoundedCornerShape(16.dp))
            ) {
                AsyncImage(
                    model = report.imagePath.ifBlank { R.drawable.img_leaf_scanner },
                    contentDescription = report.diseaseName,
                    placeholder = previewPainter,
                    error = previewPainter,
                    contentScale = ContentScale.Crop,
                    modifier = Modifier.fillMaxSize()
                )
                Box(modifier = Modifier.padding(10.dp)) {
                    StatusBadge(sevLabel, sevTone)
                }
            }
        }

        item {
            RaCard {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.Top
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            "${report.crop}${if (report.affectedPart.isNotBlank()) " · ${report.affectedPart}" else ""}",
                            fontSize = 12.sp, color = c.textMuted
                        )
                        Spacer(Modifier.height(2.dp))
                        Text(report.diseaseName, fontSize = 18.sp, fontWeight = FontWeight.Bold, color = c.text)
                        Text(report.subtitle, fontSize = 12.5.sp, color = c.text2)
                    }
                    AudioControls(
                        speaking = speakingId == "report_${report.id}",
                        onToggle = { onToggleSpeak("report_${report.id}", speechText) },
                        labelListen = t("सुनें", "Listen"),
                        labelStop = t("रोकें", "Stop")
                    )
                }
                Spacer(Modifier.height(10.dp))
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(12.dp))
                        .background(c.yellowPale)
                        .padding(10.dp),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.Top
                ) {
                    Icon(Icons.Default.Warning, contentDescription = null, tint = c.warning, modifier = Modifier.size(16.dp))
                    Text(
                        t(
                            "यह संदर्भ मार्गदर्शन है, पक्का निदान नहीं। दवा डालने से पहले लेबल या नज़दीकी KVK विशेषज्ञ से पुष्टि करें।",
                            "Reference guidance only, not a confirmed lab diagnosis. Verify with product label or KVK expert."
                        ),
                        fontSize = 12.sp,
                        color = c.warning,
                        lineHeight = 17.sp
                    )
                }
            }
        }

        item {
            SegmentedToggle(
                options = listOf(t("जैविक / रोकथाम", "Organic"), t("रासायनिक संदर्भ", "Chemical Ref.")),
                selectedIndex = tabIdx,
                onSelect = { tabIdx = it }
            )
        }

        item {
            RaCard(containerColor = if (tabIdx == 0) c.mintCard else c.surface) {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    Box(
                        modifier = Modifier
                            .size(40.dp)
                            .clip(CircleShape)
                            .background(if (tabIdx == 0) c.surface else c.skyCard),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            if (tabIdx == 0) Icons.Default.Eco else Icons.Default.Science,
                            contentDescription = null,
                            tint = if (tabIdx == 0) c.primary else c.info,
                            modifier = Modifier.size(20.dp)
                        )
                    }
                    Column {
                        Text(rx.type, fontSize = 11.5.sp, color = c.textMuted)
                        Text(rx.name, fontSize = 15.5.sp, fontWeight = FontWeight.Bold, color = c.text)
                    }
                }
                Spacer(Modifier.height(12.dp))
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    DoseCell(Icons.Default.WaterDrop, rx.amount, rx.perUnit, c.greenTint, c.primary, Modifier.weight(1f))
                    DoseCell(Icons.Default.Schedule, rx.timing, t("समय", "Timing"), c.skyCard, c.info, Modifier.weight(1f))
                    DoseCell(Icons.Default.CalendarToday, rx.repeat, t("अंतराल", "Interval"), c.yellowCard, c.warning, Modifier.weight(1f))
                }
            }
        }

        if (report.tips.isNotEmpty()) {
            item {
                RaCard {
                    Text(t("बचाव व देखभाल", "Prevention & Care"), style = MaterialTheme.typography.titleMedium, color = c.text)
                    Spacer(Modifier.height(6.dp))
                    report.tips.forEach { tip ->
                        Row(
                            modifier = Modifier.padding(vertical = 3.dp),
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalAlignment = Alignment.Top
                        ) {
                            Icon(Icons.Default.CheckCircle, contentDescription = null, tint = c.primary, modifier = Modifier.size(16.dp).padding(top = 2.dp))
                            Text(tip, fontSize = 13.5.sp, color = c.text2)
                        }
                    }
                }
            }
        }

        item {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    PrimaryButton(t("FAQ में पूछें", "Ask FAQ"), { onAskGpt(report.diseaseName) }, Modifier.weight(1f), ButtonVariant.SOFT, Icons.Default.Chat)
                    PrimaryButton(t("सेव करें", "Save Report"), { onSave(report) }, Modifier.weight(1f), ButtonVariant.PRIMARY, Icons.Default.Bookmark)
                }
                PrimaryButton(
                    t("आसपास के कीट एवं रोग में रिपोर्ट करें (असत्यापित)", "Report to Pest Radar (Unverified)"),
                    { onReportToRadar(report) },
                    Modifier.fillMaxWidth(),
                    ButtonVariant.OUTLINE,
                    Icons.Default.Radar,
                    compact = true
                )
            }
        }

        item {
            PrimaryButton(t("दोबारा स्कैन करें", "Scan Again"), { onScanAgain(report.category) }, variant = ButtonVariant.OUTLINE, icon = Icons.Default.PhotoCamera)
        }
        item { Spacer(Modifier.height(8.dp)) }
    }
}

@Composable
private fun DoseCell(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    value: String,
    label: String,
    bg: Color,
    fg: Color,
    modifier: Modifier
) {
    val c = AgroTheme.colors
    RaCard(modifier = modifier, padding = 10.dp) {
        Column(horizontalAlignment = Alignment.CenterHorizontally, modifier = Modifier.fillMaxWidth()) {
            Box(modifier = Modifier.size(28.dp).clip(CircleShape).background(bg), contentAlignment = Alignment.Center) {
                Icon(icon, contentDescription = null, tint = fg, modifier = Modifier.size(15.dp))
            }
            Spacer(Modifier.height(5.dp))
            Text(value, fontWeight = FontWeight.Bold, fontSize = 12.5.sp, color = c.text, textAlign = TextAlign.Center, maxLines = 1)
            Text(label, fontSize = 11.sp, color = c.textMuted, textAlign = TextAlign.Center, maxLines = 1)
        }
    }
}
