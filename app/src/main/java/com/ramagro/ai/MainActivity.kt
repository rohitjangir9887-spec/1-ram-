package com.ramagro.ai

import android.Manifest
import android.annotation.SuppressLint
import android.content.Context
import android.content.pm.PackageManager
import android.location.LocationManager
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.activity.viewModels
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ShoppingCart
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.content.ContextCompat
import com.ramagro.ai.ui.MainViewModel
import com.ramagro.ai.ui.components.BottomNavigationBar
import com.ramagro.ai.ui.components.OfflineBanner
import com.ramagro.ai.ui.screens.*
import com.ramagro.ai.ui.theme.AgroTheme
import com.ramagro.ai.ui.theme.RamAgroTheme
import com.ramagro.ai.util.GeoMath
import com.ramagro.ai.util.IntentHelper

class MainActivity : ComponentActivity() {
    private val viewModel: MainViewModel by viewModels()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        com.ramagro.ai.util.WeatherAlertJob.schedule(applicationContext)
        enableEdgeToEdge()
        setContent {
            val prefs by viewModel.prefs.collectAsState()
            RamAgroTheme(themeMode = prefs.themeMode) {
                RamAgroAppRoot(vm = viewModel)
            }
        }
    }
}

@Composable
private fun RamAgroAppRoot(vm: MainViewModel) {
    val context = LocalContext.current
    val c = AgroTheme.colors
    val prefs by vm.prefs.collectAsState()
    val lang = prefs.lang
    val en = lang == "en"

    val farms by vm.farms.collectAsState()
    val reports by vm.reports.collectAsState()
    val plots by vm.plots.collectAsState()
    val tokens by vm.tokens.collectAsState()
    val calcs by vm.calculations.collectAsState()
    val locationName by vm.locationName.collectAsState()
    val weather by vm.weather.collectAsState()
    val radarReports by vm.radarReports.collectAsState()
    val unreadCount by vm.unreadCount.collectAsState()
    val speakingId by vm.speakingId.collectAsState()
    val activeReport by vm.activeReport.collectAsState()
    val isOnline by vm.isOnline.collectAsState()
    val cart by vm.cart.collectAsState()
    val toast by vm.toast.collectAsState()

    val backStack = remember { mutableStateListOf("home") }
    val currentRoute = backStack.lastOrNull() ?: "home"

    fun navigate(route: String) {
        if (route == "home") {
            backStack.clear()
            backStack.add("home")
        } else if (currentRoute != route) {
            backStack.add(route)
        }
    }

    fun goBack() {
        if (backStack.size > 1) {
            backStack.removeAt(backStack.lastIndex)
        } else {
            backStack[0] = "home"
        }
    }

    @SuppressLint("MissingPermission")
    fun fetchGpsLocation() {
        val hasFine = ContextCompat.checkSelfPermission(context, Manifest.permission.ACCESS_FINE_LOCATION) == PackageManager.PERMISSION_GRANTED
        val hasCoarse = ContextCompat.checkSelfPermission(context, Manifest.permission.ACCESS_COARSE_LOCATION) == PackageManager.PERMISSION_GRANTED
        if (!hasFine && !hasCoarse) return
        val lm = context.getSystemService(Context.LOCATION_SERVICE) as? LocationManager ?: return
        val loc = runCatching {
            lm.getLastKnownLocation(LocationManager.GPS_PROVIDER)
                ?: lm.getLastKnownLocation(LocationManager.NETWORK_PROVIDER)
        }.getOrNull()
        if (loc != null) {
            vm.updateCoords(
                lat = loc.latitude,
                lng = loc.longitude,
                accuracyM = if (loc.hasAccuracy()) loc.accuracy else null,
                notify = true
            )
        } else {
            vm.showToast(if (en) "GPS signal pending — choose district manually" else "GPS सिग्नल नहीं मिला — जिला मैन्युअली चुनें")
        }
    }

    val gpsPermLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestMultiplePermissions()
    ) { perms ->
        if (perms.values.any { it }) {
            fetchGpsLocation()
        } else {
            vm.showToast(if (en) "Location permission denied" else "लोकेशन अनुमति नहीं मिली")
        }
    }

    fun requestGps() {
        val hasFine = ContextCompat.checkSelfPermission(context, Manifest.permission.ACCESS_FINE_LOCATION) == PackageManager.PERMISSION_GRANTED
        val hasCoarse = ContextCompat.checkSelfPermission(context, Manifest.permission.ACCESS_COARSE_LOCATION) == PackageManager.PERMISSION_GRANTED
        if (hasFine || hasCoarse) fetchGpsLocation()
        else gpsPermLauncher.launch(arrayOf(Manifest.permission.ACCESS_FINE_LOCATION, Manifest.permission.ACCESS_COARSE_LOCATION))
    }

    val homePhotoPicker = rememberLauncherForActivityResult(ActivityResultContracts.PickVisualMedia()) { uri ->
        if (uri != null) {
            vm.scanMode = "disease"
            vm.scanInitialImage = uri.toString()
            navigate("scanner")
        }
    }

    if (!prefs.onboarded) {
        Surface(modifier = Modifier.fillMaxSize(), color = c.bg) {
            Box(modifier = Modifier.windowInsetsPadding(WindowInsets.systemBars)) {
                OnboardingScreen(
                    lang = lang,
                    initialName = prefs.farmerName,
                    onSetLang = { vm.setLang(it) },
                    onSaveName = { vm.saveFarmerName(it) },
                    onRequestLocation = { requestGps() },
                    onComplete = { vm.completeOnboarding() }
                )
            }
        }
        return
    }

    // Handle Android back button for sub-screens
    BackHandler(enabled = currentRoute != "home") {
        goBack()
    }

    val showBottomBar = currentRoute != "scanner"

    Scaffold(
        modifier = Modifier.fillMaxSize(),
        containerColor = c.bg,
        contentWindowInsets = WindowInsets.statusBars,
        bottomBar = {
            if (showBottomBar) {
                BottomNavigationBar(
                    currentRoute = currentRoute,
                    lang = lang,
                    onNavigate = { navigate(it) },
                    onScan = {
                        vm.scanMode = "disease"
                        vm.scanInitialImage = ""
                        navigate("scanner")
                    }
                )
            }
        }
    ) { innerPadding ->
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
        ) {
            Column(modifier = Modifier.fillMaxSize()) {
                if (!isOnline && currentRoute != "scanner") {
                    OfflineBanner(lang = lang)
                }

                Box(modifier = Modifier.weight(1f).fillMaxWidth()) {
                    when (currentRoute) {
                        "home" -> HomeScreen(
                            lang = lang,
                            farmerName = prefs.farmerName,
                            locationName = locationName,
                            weather = weather,
                            savedFarms = farms,
                            radarReports = radarReports,
                            mandiItems = vm.mandiItems,
                            articles = vm.articles,
                            unreadCount = unreadCount,
                            nimKeySet = prefs.nimApiKey.isNotBlank(),
                            speakingId = speakingId,
                            onToggleLang = { vm.toggleLang() },
                            onRefreshWeather = { vm.refreshWeather(true, force = true) },
                            onToggleSpeak = { id, text -> vm.toggleSpeak(id, text) },
                            onNavigate = { navigate(it) },
                            onOpenScanner = { mode ->
                                vm.scanMode = mode
                                vm.scanInitialImage = ""
                                navigate("scanner")
                            },
                            onUploadPhoto = {
                                homePhotoPicker.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly))
                            },
                            onOpenMapMeasure = {
                                vm.mapStartMeasure = true
                                navigate("map")
                            },
                            onOpenMandi = {
                                vm.bazaarInitialTab = 0
                                navigate("bazaar")
                            },
                            onOpenGpt = { q ->
                                vm.initialGptQuestion = q
                                navigate("agrigpt")
                            },
                            onOpenArticle = { id ->
                                vm.initialArticleId = id
                                navigate("articles")
                            }
                        )

                        "weather" -> WeatherScreen(
                            vm = vm,
                            lang = lang,
                            locationName = locationName,
                            weather = weather,
                            dailyAlert = prefs.weatherAlert,
                            speakingId = speakingId,
                            onBack = { goBack() },
                            onSearchLocation = { vm.searchLocation(it) },
                            onToggleAlert = { vm.toggleWeatherAlert() },
                            onToggleSpeak = { id, text -> vm.toggleSpeak(id, text) }
                        )

                        "scanner" -> ScannerScreen(
                            lang = lang,
                            initialMode = vm.scanMode,
                            initialImagePath = vm.scanInitialImage,
                            nimKeySet = prefs.nimApiKey.isNotBlank(),
                            onClose = { goBack() },
                            onAnalyze = { mode, crop, part, imgPath ->
                                vm.analyzeAndSaveScan(mode, crop, part, imgPath)
                                backStack.removeLastOrNull()
                                navigate("report")
                            },
                            onShowToast = { vm.showToast(it) }
                        )

                        "report" -> ReportScreen(
                            lang = lang,
                            report = activeReport ?: reports.firstOrNull(),
                            speakingId = speakingId,
                            onBack = { goBack() },
                            onSave = { vm.saveReport(it) },
                            onAskGpt = { q ->
                                vm.initialGptQuestion = q
                                navigate("agrigpt")
                            },
                            onScanAgain = { mode ->
                                vm.scanMode = mode
                                vm.scanInitialImage = ""
                                navigate("scanner")
                            },
                            onToggleSpeak = { id, text -> vm.toggleSpeak(id, text) },
                            onReportToRadar = { rep ->
                                vm.radarPrefillCrop = rep.crop
                                vm.radarPrefillSymptoms = rep.diseaseName
                                vm.radarPrefillPhoto = rep.imagePath
                                vm.radarOpenSubmitForm = true
                                navigate("radar")
                            }
                        )

                        "reports" -> ReportsScreen(
                            lang = lang,
                            reports = reports,
                            plots = plots,
                            calcs = calcs,
                            tokens = tokens,
                            onOpenReport = { rep ->
                                vm.openReport(rep)
                                navigate("report")
                            },
                            onDeleteReport = { vm.deleteReport(it) }
                        )

                        "farms" -> MyFarmsScreen(
                            vm = vm,
                            lang = lang,
                            onBack = { goBack() },
                            onOpenMapMeasure = {
                                vm.mapStartMeasure = true
                                navigate("map")
                            },
                            onOpenCalculatorWithArea = { area ->
                                vm.calcInitialArea = area
                                navigate("calculator")
                            }
                        )

                        "map" -> LiveMapScreen(
                            vm = vm,
                            lang = lang,
                            startMeasure = vm.mapStartMeasure,
                            onBack = {
                                vm.mapStartMeasure = false
                                goBack()
                            },
                            onRequestGps = { requestGps() },
                            onUseAreaInCalc = { area ->
                                vm.calcInitialArea = area
                                vm.mapStartMeasure = false
                                navigate("calculator")
                            }
                        )

                        "radar" -> PestRadarScreen(
                            vm = vm,
                            lang = lang,
                            prefillCrop = vm.radarPrefillCrop,
                            prefillSymptoms = vm.radarPrefillSymptoms,
                            prefillPhoto = vm.radarPrefillPhoto,
                            openSubmitInitially = vm.radarOpenSubmitForm,
                            onBack = {
                                vm.radarOpenSubmitForm = false
                                goBack()
                            },
                            onOpenMap = { navigate("map") }
                        )

                        "calculator" -> CalculatorScreen(
                            vm = vm,
                            lang = lang,
                            initialArea = vm.calcInitialArea,
                            onBack = { goBack() },
                            onGenerateToken = { prefill ->
                                vm.tokenPrefill = prefill
                                navigate("token")
                            }
                        )

                        "graincalc" -> GrainCalcScreen(
                            vm = vm,
                            lang = lang,
                            onBack = { goBack() }
                        )

                        "token" -> TokenScreen(
                            vm = vm,
                            lang = lang,
                            prefill = vm.tokenPrefill,
                            onBack = { goBack() }
                        )

                        "bazaar" -> MarketStoreScreen(
                            vm = vm,
                            lang = lang,
                            initialTab = vm.bazaarInitialTab,
                            onBack = { goBack() }
                        )

                        "natural" -> NaturalFarmingScreen(
                            vm = vm,
                            lang = lang,
                            onBack = { goBack() }
                        )

                        "community" -> CommunityScreen(
                            vm = vm,
                            lang = lang,
                            onBack = { goBack() }
                        )

                        "agrigpt" -> AgriGptScreen(
                            vm = vm,
                            lang = lang,
                            initialQuestion = vm.initialGptQuestion,
                            onBack = { goBack() }
                        )

                        "dealers" -> DealersScreen(vm = vm, lang = lang, onBack = { goBack() })
                        "schemes" -> SchemesScreen(vm = vm, lang = lang, onBack = { goBack() })
                        "articles" -> ArticlesScreen(
                            vm = vm,
                            lang = lang,
                            initialArticleId = vm.initialArticleId,
                            onBack = { goBack() }
                        )
                        "profile" -> ProfileScreen(vm = vm, lang = lang, onNavigate = { navigate(it) })
                        "notifications" -> NotificationsScreen(vm = vm, lang = lang, onBack = { goBack() })
                        "search" -> GlobalSearchScreen(
                            vm = vm,
                            lang = lang,
                            onBack = { goBack() },
                            onNavigate = { navigate(it) }
                        )
                        "services" -> AllServicesScreen(
                            lang = lang,
                            onBack = { goBack() },
                            onNavigate = { navigate(it) }
                        )
                    }
                }
            }

            // Floating Bazaar cart inquiry bar
            val totalItems = cart.values.sum()
            val totalPrice = cart.entries.sumOf { (id, qty) ->
                (vm.products.firstOrNull { it.id == id }?.price ?: 0) * qty
            }
            if (currentRoute == "bazaar" && totalItems > 0) {
                Surface(
                    onClick = {
                        val lines = cart.entries.mapNotNull { (id, qty) ->
                            vm.products.firstOrNull { it.id == id }?.let { "• ${it.name} × $qty (₹${it.price * qty})" }
                        }
                        IntentHelper.shareWhatsApp(
                            context,
                            "Ram Agro AI — उत्पाद पूछताछ सूची\n${lines.joinToString("\n")}\nकुल अनुमानित राशि: ₹${GeoMath.formatInr(totalPrice)}"
                        )
                    },
                    shape = RoundedCornerShape(14.dp),
                    color = c.primary,
                    contentColor = Color.White,
                    shadowElevation = 6.dp,
                    modifier = Modifier
                        .align(Alignment.BottomCenter)
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 12.dp)
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 16.dp, vertical = 12.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                            Icon(Icons.Default.ShoppingCart, contentDescription = null, modifier = Modifier.size(19.dp))
                            Text(
                                text = "$totalItems ${if (en) "items" else "उत्पाद"} · ₹${GeoMath.formatInr(totalPrice)}",
                                fontWeight = FontWeight.Bold,
                                fontSize = 14.sp
                            )
                        }
                        Text(
                            text = if (en) "Send on WhatsApp →" else "WhatsApp पर भेजें →",
                            fontWeight = FontWeight.SemiBold,
                            fontSize = 13.sp
                        )
                    }
                }
            }

            // Toast overlay
            AnimatedVisibility(
                visible = toast.isNotBlank(),
                enter = fadeIn(),
                exit = fadeOut(),
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .padding(bottom = if (currentRoute == "bazaar" && totalItems > 0) 76.dp else 18.dp, start = 20.dp, end = 20.dp)
            ) {
                Box(
                    modifier = Modifier
                        .clip(RoundedCornerShape(999.dp))
                        .background(Color(0xE6111827))
                        .padding(horizontal = 16.dp, vertical = 9.dp)
                ) {
                    Text(toast, color = Color.White, fontSize = 13.sp, fontWeight = FontWeight.Medium)
                }
            }
        }
    }
}
