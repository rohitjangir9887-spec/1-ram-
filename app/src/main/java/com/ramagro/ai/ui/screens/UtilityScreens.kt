package com.ramagro.ai.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.ramagro.ai.data.seed.NaturalFarmingData
import com.ramagro.ai.ui.MainViewModel
import com.ramagro.ai.ui.components.*
import com.ramagro.ai.ui.theme.AgroTheme

@Composable
fun NotificationsScreen(vm: MainViewModel, lang: String, onBack: () -> Unit) {
    val c = AgroTheme.colors
    val en = lang == "en"
    val notifications by vm.notifications.collectAsState()

    Column(modifier = Modifier.fillMaxSize().background(c.bg)) {
        Box(modifier = Modifier.padding(horizontal = 16.dp, vertical = 4.dp)) {
            AppHeader(
                title = if (en) "Notifications" else "सूचनाएँ व अलर्ट",
                onBack = onBack,
                right = {
                    if (notifications.any { !it.isRead }) {
                        TextButton(onClick = { vm.markAllNotificationsRead() }) {
                            Text(if (en) "Mark Read" else "पढ़ा मानें", color = c.primary, fontSize = 12.5.sp)
                        }
                    }
                }
            )
        }
        LazyColumn(
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            if (notifications.isEmpty()) {
                item {
                    EmptyState(
                        title = if (en) "No notifications" else "कोई सूचना नहीं",
                        icon = Icons.Default.NotificationsNone
                    )
                }
            } else {
                items(notifications, key = { it.id }) { n ->
                    RaCard(
                        containerColor = if (n.isRead) c.surface else c.greenTint,
                        borderColor = if (n.isRead) c.border else c.primary.copy(alpha = 0.25f)
                    ) {
                        Row(horizontalArrangement = Arrangement.spacedBy(10.dp), verticalAlignment = Alignment.Top) {
                            Icon(
                                imageVector = when (n.type) {
                                    "weather" -> Icons.Default.WbSunny
                                    "alert" -> Icons.Default.Warning
                                    else -> Icons.Default.Notifications
                                },
                                contentDescription = null,
                                tint = c.primary,
                                modifier = Modifier.size(20.dp)
                            )
                            Column(modifier = Modifier.weight(1f)) {
                                Text(n.title, fontWeight = FontWeight.Bold, fontSize = 14.sp, color = c.text)
                                Spacer(Modifier.height(2.dp))
                                Text(n.body, fontSize = 12.5.sp, color = c.text2)
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun GlobalSearchScreen(
    vm: MainViewModel,
    lang: String,
    onBack: () -> Unit,
    onNavigate: (String) -> Unit
) {
    val c = AgroTheme.colors
    val en = lang == "en"
    var q by remember { mutableStateOf("") }

    data class SearchHit(val title: String, val subtitle: String, val route: String, val icon: ImageVector)

    val hits = remember(q) {
        if (q.isBlank()) emptyList() else buildList {
            vm.mandiItems.filter { it.commodity.contains(q, true) || it.market.contains(q, true) }.forEach {
                add(SearchHit("${it.commodity} — ₹${it.price}", it.market, "bazaar", Icons.Default.TrendingUp))
            }
            vm.products.filter { it.name.contains(q, true) || it.brand.contains(q, true) }.forEach {
                add(SearchHit(it.name, "${it.brand} · ₹${it.price}", "bazaar", Icons.Default.Storefront))
            }
            vm.schemes.filter { it.name.contains(q, true) || it.desc.contains(q, true) }.forEach {
                add(SearchHit(it.name, it.benefit, "schemes", Icons.Default.AccountBalance))
            }
            vm.articles.filter { it.title.contains(q, true) || it.summary.contains(q, true) }.forEach {
                add(SearchHit(it.title, it.tag, "articles", Icons.Default.MenuBook))
            }
            NaturalFarmingData.PRODUCTS.filter { it.name.contains(q, true) || it.nameEn.contains(q, true) }.forEach {
                add(SearchHit(it.name, it.purpose, "natural", Icons.Default.Eco))
            }
        }
    }

    Column(modifier = Modifier.fillMaxSize().background(c.bg)) {
        Box(modifier = Modifier.padding(horizontal = 16.dp, vertical = 4.dp)) {
            AppHeader(title = if (en) "Global Search" else "खोजें", onBack = onBack)
        }
        Column(modifier = Modifier.padding(horizontal = 16.dp)) {
            SearchBar(
                value = q,
                onValueChange = { q = it },
                placeholder = if (en) "Search crops, schemes, recipes, mandi..." else "फ़सल, योजना, जैविक नुस्खे, मंडी..."
            )
        }
        Spacer(Modifier.height(10.dp))
        LazyColumn(
            contentPadding = PaddingValues(horizontal = 16.dp, vertical = 4.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            if (q.isBlank()) {
                item {
                    EmptyState(
                        title = if (en) "Search across Ram Agro AI" else "पूरे ऐप में खोजें",
                        desc = if (en) "Mandi rates, natural recipes, government schemes, articles." else "मंडी भाव, जैविक नुस्खे, योजनाएँ और लेख।",
                        icon = Icons.Default.Search
                    )
                }
            } else if (hits.isEmpty()) {
                item {
                    EmptyState(
                        title = if (en) "No matching results" else "कोई परिणाम नहीं मिला",
                        icon = Icons.Default.SearchOff
                    )
                }
            } else {
                items(hits) { hit ->
                    RaCard(onClick = { onNavigate(hit.route) }) {
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                            Box(
                                modifier = Modifier.size(38.dp).clip(RoundedCornerShape(10.dp)).background(c.greenTint),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(hit.icon, contentDescription = null, tint = c.primary, modifier = Modifier.size(18.dp))
                            }
                            Column(modifier = Modifier.weight(1f)) {
                                Text(hit.title, fontWeight = FontWeight.Bold, fontSize = 14.sp, color = c.text)
                                Text(hit.subtitle, fontSize = 12.sp, color = c.text2)
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun AllServicesScreen(
    lang: String,
    onBack: () -> Unit,
    onNavigate: (String) -> Unit
) {
    val c = AgroTheme.colors
    val en = lang == "en"
    val services = listOf(
        Triple("scanner", if (en) "Crop Scanner" else "फ़सल स्कैनर", Icons.Default.QrCodeScanner),
        Triple("radar", if (en) "Pest Radar" else "आसपास के कीट/रोग", Icons.Default.Radar),
        Triple("calculator", if (en) "Fertilizer Calc" else "खाद कैलकुलेटर", Icons.Default.Calculate),
        Triple("graincalc", if (en) "Seeds & Soil" else "बीज व मिट्टी", Icons.Default.Spa),
        Triple("token", if (en) "QR Token" else "खाद QR टोकन", Icons.Default.QrCode2),
        Triple("farms", if (en) "My Farms" else "मेरे खेत व डायरी", Icons.Default.Agriculture),
        Triple("map", if (en) "Live Farm Map" else "लाइव खेत नक्शा", Icons.Default.Map),
        Triple("weather", if (en) "Weather" else "मौसम पूर्वानुमान", Icons.Default.WbSunny),
        Triple("natural", if (en) "Natural Hub" else "प्राकृतिक खेती (18)", Icons.Default.Eco),
        Triple("bazaar", if (en) "Mandi & Bazaar" else "मंडी व बाज़ार", Icons.Default.Storefront),
        Triple("dealers", if (en) "Dealers / PACS" else "खाद-बीज केंद्र", Icons.Default.LocationOn),
        Triple("community", if (en) "Community" else "किसान चर्चा", Icons.Default.Forum),
        Triple("agrigpt", "AgriGPT Guide", Icons.Default.SupportAgent),
        Triple("schemes", if (en) "Govt. Schemes" else "सरकारी योजनाएँ", Icons.Default.AccountBalance),
        Triple("articles", if (en) "Guides & News" else "ताज़ा सलाह व लेख", Icons.Default.MenuBook),
        Triple("reports", if (en) "Scan Reports" else "जाँच रिपोर्ट्स", Icons.Default.Description),
        Triple("notifications", if (en) "Alerts" else "सूचनाएँ", Icons.Default.Notifications)
    )

    Column(modifier = Modifier.fillMaxSize().background(c.bg)) {
        Box(modifier = Modifier.padding(horizontal = 16.dp, vertical = 4.dp)) {
            AppHeader(title = if (en) "All Services" else "सभी कृषि सेवाएँ", onBack = onBack)
        }
        LazyColumn(
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            items(services.chunked(2)) { pair ->
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    pair.forEach { (route, label, icon) ->
                        RaCard(
                            onClick = { onNavigate(route) },
                            modifier = Modifier.weight(1f)
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                Box(
                                    modifier = Modifier.size(40.dp).clip(RoundedCornerShape(10.dp)).background(c.greenTint),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Icon(icon, contentDescription = label, tint = c.primary, modifier = Modifier.size(20.dp))
                                }
                                Text(label, fontWeight = FontWeight.SemiBold, fontSize = 13.5.sp, color = c.text)
                            }
                        }
                    }
                }
            }
        }
    }
}
