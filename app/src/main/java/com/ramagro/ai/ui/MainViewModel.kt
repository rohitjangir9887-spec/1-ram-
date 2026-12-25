package com.ramagro.ai.ui

import android.app.Application
import android.content.Context
import android.net.ConnectivityManager
import android.net.Network
import android.net.NetworkCapabilities
import android.net.NetworkRequest
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.ramagro.ai.RamAgroApp
import com.ramagro.ai.data.local.*
import com.ramagro.ai.data.model.*
import com.ramagro.ai.data.remote.TileJsonInfo
import com.ramagro.ai.data.repository.AgriRepository
import com.ramagro.ai.data.seed.AgriData
import com.ramagro.ai.util.AlertNotifier
import com.ramagro.ai.util.GeoMath
import com.ramagro.ai.util.TtsHelper
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.*
import kotlinx.coroutines.launch
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json
import kotlin.math.max
import kotlin.math.roundToInt

class MainViewModel(application: Application) : AndroidViewModel(application) {
    val repo: AgriRepository = (application as RamAgroApp).repository
    val tts = TtsHelper(application)
    private val json = Json { ignoreUnknownKeys = true }

    val prefs: StateFlow<UserPrefs> = repo.prefs.prefsFlow
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), UserPrefs())

    val farms: StateFlow<List<FarmEntity>> = repo.farmsFlow
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val diary: StateFlow<List<DiaryEntity>> = repo.diaryFlow
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val reports: StateFlow<List<ScanReport>> = repo.reportsFlow
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val userPestReports: StateFlow<List<PestRadarReport>> = repo.pestReportsFlow
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val plots: StateFlow<List<PlotEntity>> = repo.plotsFlow
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val tokens: StateFlow<List<TokenEntity>> = repo.tokensFlow
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val calculations: StateFlow<List<CalculationEntity>> = repo.calculationsFlow
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val notifications: StateFlow<List<NotificationEntity>> = repo.notificationsFlow
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val unreadCount: StateFlow<Int> = repo.unreadCountFlow
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), 0)

    val chats: StateFlow<List<ChatEntity>> = repo.chatsFlow
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    private val _coords = MutableStateFlow(GeoPoint(26.9124, 75.7873))
    val coords: StateFlow<GeoPoint> = _coords.asStateFlow()

    private val _gpsAccuracyM = MutableStateFlow<Float?>(null)
    val gpsAccuracyM: StateFlow<Float?> = _gpsAccuracyM.asStateFlow()

    private val _locationName = MutableStateFlow("स्थान चुनें")
    val locationName: StateFlow<String> = _locationName.asStateFlow()

    private val _weather = MutableStateFlow(WeatherData(status = WeatherLoadStatus.LOADING))
    val weather: StateFlow<WeatherData> = _weather.asStateFlow()

    private val _isOnline = MutableStateFlow(checkOnline(application))
    val isOnline: StateFlow<Boolean> = _isOnline.asStateFlow()

    private val _gbifReports = MutableStateFlow<List<PestRadarReport>>(emptyList())
    val gbifReports: StateFlow<List<PestRadarReport>> = _gbifReports.asStateFlow()

    // Combined honest radar feed: Category A (none unless official API approved) + B (local user/opt-in GBIF) + C (weather-risk model)
    val radarReports: StateFlow<List<PestRadarReport>> = combine(
        userPestReports, _gbifReports, _weather, _locationName
    ) { local, gbif, wx, loc ->
        val wxRisks = GeoMath.computeWeatherPestRisks(wx, loc, GeoMath.todayIstDate())
        local + gbif + wxRisks
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val savedLocations: StateFlow<List<SavedLocation>> = prefs.map { p ->
        runCatching {
            if (p.savedLocationsJson.isBlank()) emptyList()
            else json.decodeFromString<List<SavedLocation>>(p.savedLocationsJson)
        }.getOrDefault(emptyList())
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    private val _posts = MutableStateFlow(AgriData.INITIAL_POSTS)
    val posts: StateFlow<List<CommunityPost>> = _posts.asStateFlow()

    private val _cart = MutableStateFlow<Map<String, Int>>(emptyMap())
    val cart: StateFlow<Map<String, Int>> = _cart.asStateFlow()

    private val _activeReport = MutableStateFlow<ScanReport?>(null)
    val activeReport: StateFlow<ScanReport?> = _activeReport.asStateFlow()

    private val _backendConnected = MutableStateFlow(false)
    val backendConnected: StateFlow<Boolean> = _backendConnected.asStateFlow()

    private val _toast = MutableStateFlow("")
    val toast: StateFlow<String> = _toast.asStateFlow()

    private val _soil = MutableStateFlow<SoilGridsResult?>(null)
    val soil: StateFlow<SoilGridsResult?> = _soil.asStateFlow()

    private val _nasaRain = MutableStateFlow<NasaRainResult?>(null)
    val nasaRain: StateFlow<NasaRainResult?> = _nasaRain.asStateFlow()

    private val _loadingEnv = MutableStateFlow(false)
    val loadingEnv: StateFlow<Boolean> = _loadingEnv.asStateFlow()

    private val _satelliteInfo = MutableStateFlow<TileJsonInfo?>(null)
    val satelliteInfo: StateFlow<TileJsonInfo?> = _satelliteInfo.asStateFlow()

    private val _terrainInfo = MutableStateFlow<TileJsonInfo?>(null)
    val terrainInfo: StateFlow<TileJsonInfo?> = _terrainInfo.asStateFlow()

    private val _speakingId = MutableStateFlow<String?>(null)
    val speakingId: StateFlow<String?> = _speakingId.asStateFlow()

    val mandiItems: List<MandiItem> = AgriData.OFFLINE_MANDI
    val products: List<AgriProduct> = AgriData.OFFLINE_PRODUCTS
    val dealers: List<DealerInfo> = AgriData.OFFLINE_DEALERS
    val schemes: List<GovtScheme> = AgriData.OFFLINE_SCHEMES
    val articles: List<AgriArticle> = AgriData.OFFLINE_ARTICLES

    // Screen parameter holders
    var scanMode: String = "disease"
    var scanInitialImage: String = ""
    var mapStartMeasure: Boolean = false
    var calcInitialArea: Double = 1.0
    var tokenPrefill: TokenPrefill? = null
    var bazaarInitialTab: Int = 0
    var initialGptQuestion: String = ""
    var initialArticleId: String? = null
    var radarPrefillCrop: String = ""
    var radarPrefillSymptoms: String = ""
    var radarPrefillPhoto: String = ""
    var radarOpenSubmitForm: Boolean = false

    private val cm = application.getSystemService(Context.CONNECTIVITY_SERVICE) as? ConnectivityManager
    private val networkCallback = object : ConnectivityManager.NetworkCallback() {
        override fun onAvailable(network: Network) { _isOnline.value = true }
        override fun onLost(network: Network) { _isOnline.value = checkOnline(application) }
    }

    private var hasLocation = false

    init {
        viewModelScope.launch { repo.ensureSeeded() }
        viewModelScope.launch {
            val saved = repo.prefs.lastLocation()
            if (saved != null && !hasLocation) {
                _coords.value = GeoPoint(saved.first, saved.second)
                _locationName.value = saved.third
                hasLocation = true
            }
            refreshWeather(showFeedback = false, force = false)
        }
        viewModelScope.launch {
            _satelliteInfo.value = repo.api.fetchMapterhornTileJson(terrain = false)
            _terrainInfo.value = repo.api.fetchMapterhornTileJson(terrain = true)
        }
        runCatching {
            val req = NetworkRequest.Builder()
                .addCapability(NetworkCapabilities.NET_CAPABILITY_INTERNET)
                .build()
            cm?.registerNetworkCallback(req, networkCallback)
        }
        viewModelScope.launch {
            prefs.map { it.backendUrl }.distinctUntilChanged().collect { url ->
                _backendConnected.value = repo.api.checkBackendHealth(url)
            }
        }
        viewModelScope.launch {
            prefs.map { it.gbifEnabled }.distinctUntilChanged().collect { enabled ->
                if (enabled) refreshGbif() else _gbifReports.value = emptyList()
            }
        }
    }

    private fun checkOnline(ctx: Context): Boolean {
        val mgr = ctx.getSystemService(Context.CONNECTIVITY_SERVICE) as? ConnectivityManager ?: return true
        val net = mgr.activeNetwork ?: return false
        val caps = mgr.getNetworkCapabilities(net) ?: return false
        return caps.hasCapability(NetworkCapabilities.NET_CAPABILITY_INTERNET)
    }

    fun showToast(msg: String) {
        viewModelScope.launch {
            _toast.value = msg
            delay(2600)
            if (_toast.value == msg) _toast.value = ""
        }
    }

    fun setLang(lang: String) {
        viewModelScope.launch {
            repo.prefs.setLang(lang)
            refreshWeather(showFeedback = false, force = true)
        }
    }

    fun toggleLang() = setLang(if (prefs.value.lang == "en") "hi" else "en")
    fun setThemeMode(mode: ThemeMode) = viewModelScope.launch { repo.prefs.setThemeMode(mode) }
    fun saveFarmerName(name: String) = viewModelScope.launch { repo.prefs.setFarmerName(name.trim()) }
    fun completeOnboarding() = viewModelScope.launch { repo.prefs.setOnboarded(true) }

    fun setBighaConfig(type: String, customSqm: Double = prefs.value.customBighaSqm) {
        viewModelScope.launch { repo.prefs.setBighaConfig(type, customSqm) }
    }

    fun toggleWeatherAlert() = viewModelScope.launch {
        val next = !prefs.value.weatherAlert
        repo.prefs.setWeatherAlert(next)
        showToast(if (prefs.value.lang == "en") {
            if (next) "Weather alert preference enabled" else "Weather alert disabled"
        } else {
            if (next) "मौसम चेतावनी सूचना चालू की गई" else "मौसम चेतावनी सूचना बंद"
        })
    }

    fun toggleDiseaseAlert() = viewModelScope.launch {
        val next = !prefs.value.diseaseAlert
        repo.prefs.setDiseaseAlert(next)
        showToast(if (prefs.value.lang == "en") {
            if (next) "Disease radar alert preference enabled" else "Disease radar alert disabled"
        } else {
            if (next) "कीट/रोग सूचना चालू की गई (केवल सत्यापित रिपोर्ट हेतु)" else "कीट/रोग सूचना बंद"
        })
    }

    fun toggleGbifAdapter() = viewModelScope.launch {
        val next = !prefs.value.gbifEnabled
        repo.prefs.setGbifEnabled(next)
        if (next) {
            showToast(if (prefs.value.lang == "en") "GBIF species occurrences enabled (not outbreaks)" else "GBIF प्रजाति अवलोकन चालू (पुष्ट प्रकोप नहीं)")
        } else {
            _gbifReports.value = emptyList()
        }
    }

    fun refreshGbif() {
        viewModelScope.launch {
            val pt = _coords.value
            _gbifReports.value = repo.api.fetchGbifOccurrences(pt.lat, pt.lng)
        }
    }

    fun saveCurrentLocationAsFavorite() {
        viewModelScope.launch {
            val list = savedLocations.value.toMutableList()
            val cur = _coords.value
            val nm = _locationName.value
            if (list.any { it.name.equals(nm, true) }) {
                showToast(if (prefs.value.lang == "en") "Location already saved" else "यह स्थान पहले से सेव है")
                return@launch
            }
            list.add(SavedLocation("loc_${System.currentTimeMillis()}", nm, cur.lat, cur.lng))
            repo.prefs.setSavedLocationsJson(json.encodeToString(list.takeLast(8)))
            showToast(if (prefs.value.lang == "en") "Saved $nm" else "$nm पसंदीदा स्थानों में जुड़ा")
        }
    }

    fun selectSavedLocation(loc: SavedLocation) {
        _locationName.value = loc.name
        hasLocation = true
        _coords.value = GeoPoint(loc.lat, loc.lng)
        _gpsAccuracyM.value = null
        refreshWeather(showFeedback = true, force = false)
        if (prefs.value.gbifEnabled) refreshGbif()
    }

    fun removeSavedLocation(id: String) {
        viewModelScope.launch {
            val next = savedLocations.value.filterNot { it.id == id }
            repo.prefs.setSavedLocationsJson(json.encodeToString(next))
        }
    }

    fun selectRegionPreset(preset: RegionPreset) {
        _locationName.value = "${preset.village}, ${preset.district}"
        hasLocation = true
        _coords.value = GeoPoint(preset.lat, preset.lng)
        _gpsAccuracyM.value = null
        refreshWeather(showFeedback = true, force = true)
        if (prefs.value.gbifEnabled) refreshGbif()
    }

    fun toggleFavorite(key: String) = viewModelScope.launch { repo.prefs.toggleFavorite(key) }
    fun toggleSavedScheme(id: String) = viewModelScope.launch {
        val added = repo.prefs.toggleSavedScheme(id)
        val en = prefs.value.lang == "en"
        showToast(if (added) (if (en) "Scheme saved" else "योजना सेव हुई") else (if (en) "Removed" else "सेव से हटाई गई"))
    }
    fun togglePostLike(id: String) = viewModelScope.launch { repo.prefs.togglePostLike(id) }

    fun saveAdminSettings(farmerName: String, backendUrl: String, nimKey: String, nimModel: String) {
        viewModelScope.launch {
            repo.prefs.setFarmerName(farmerName.trim().ifBlank { "रोहित" })
            repo.prefs.saveAdminConfig(backendUrl, nimKey, nimModel)
            _backendConnected.value = repo.api.checkBackendHealth(backendUrl)
            showToast(if (prefs.value.lang == "en") "Profile & API settings saved" else "सेटिंग्स सेव हो गईं")
        }
    }

    fun clearNimKey() = viewModelScope.launch {
        repo.prefs.clearNimKey()
        showToast(if (prefs.value.lang == "en") "NVIDIA NIM key cleared" else "NVIDIA NIM API Key हटाई गई")
    }

    fun refreshWeather(showFeedback: Boolean, force: Boolean = true) {
        viewModelScope.launch {
            val pt = _coords.value
            val lang = prefs.value.lang
            if (!hasLocation) {
                _weather.value = WeatherData(
                    status = WeatherLoadStatus.ERROR,
                    errorMessage = if (lang == "en") "Use GPS or choose your village to see weather"
                        else "मौसम देखने के लिए GPS चालू करें या अपना गाँव चुनें"
                )
                return@launch
            }
            if (_locationName.value == "स्थान चुनें") _locationName.value = "GPS स्थान"
            repo.prefs.setLastLocation(pt.lat, pt.lng, _locationName.value)
            if (_weather.value.status != WeatherLoadStatus.READY) {
                _weather.value = WeatherData(status = WeatherLoadStatus.LOADING)
            }
            val result = repo.api.fetchWeather(pt.lat, pt.lng, lang, forceRefresh = force)
            _weather.value = result
            if (showFeedback) {
                when {
                    result.status == WeatherLoadStatus.ERROR -> showToast(result.errorMessage)
                    result.isStale -> showToast(if (lang == "en") "Offline — showing stale cached forecast" else "ऑफ़लाइन — पुराना कैश मौसम दिख रहा है")
                    result.fallbackUsed -> showToast(if (lang == "en") "Updated via MET Norway fallback" else "MET Norway बैकअप से मौसम अपडेट हुआ")
                    else -> showToast(if (lang == "en") "Weather updated (${result.source})" else "मौसम अपडेट हो गया (${result.source})")
                }
            }
            // Emit deduped local notification for severe model weather warnings if user opted in
            if (prefs.value.weatherAlert && result.status == WeatherLoadStatus.READY && !result.isStale) {
                val today = GeoMath.todayIstDate()
                result.warnings.filter { it.severity == "high" }.forEach { w ->
                    val key = "wx_${w.id}_$today"
                    if (repo.insertDedupedNotification("weather", w.title, w.detail, key)) {
                        AlertNotifier.showLocalAlert(getApplication(), key.hashCode(), w.title, w.detail)
                    }
                }
            }
        }
    }

    fun updateCoords(lat: Double, lng: Double, accuracyM: Float? = null, notify: Boolean = true) {
        if (!GeoMath.isValidCoordinate(lat, lng)) {
            showToast(if (prefs.value.lang == "en") "Invalid GPS coordinates ignored" else "अमान्य GPS निर्देशांक अनदेखा किए गए")
            return
        }
        hasLocation = true
        _coords.value = GeoPoint(lat, lng)
        _gpsAccuracyM.value = accuracyM
        viewModelScope.launch {
            repo.api.reverseGeocode(lat, lng, prefs.value.lang)?.let { _locationName.value = it }
            refreshWeather(showFeedback = notify, force = true)
            if (prefs.value.gbifEnabled) refreshGbif()
        }
    }

    fun searchLocation(query: String) {
        if (query.isBlank()) return
        viewModelScope.launch {
            val found = repo.api.searchLocation(query)
            if (found != null) {
                _locationName.value = found.first
                hasLocation = true
                _coords.value = GeoPoint(found.second.first, found.second.second)
                _gpsAccuracyM.value = null
                refreshWeather(showFeedback = true, force = true)
                if (prefs.value.gbifEnabled) refreshGbif()
            } else {
                showToast(if (prefs.value.lang == "en") "Place not found — try manual State/District picker" else "स्थान नहीं मिला — मैनुअल ज़िला चुनें")
            }
        }
    }

    fun loadSoilAndNasa() {
        viewModelScope.launch {
            _loadingEnv.value = true
            val pt = _coords.value
            _soil.value = repo.api.fetchSoilGridsEstimate(pt.lat, pt.lng)
            _nasaRain.value = repo.api.fetchNasaPowerHistory(pt.lat, pt.lng)
            _loadingEnv.value = false
        }
    }

    // Pest & Disease Radar submissions (privacy-first, duplicate check, local-only until official backend exists)
    fun submitFarmerPestReport(
        crop: String,
        pestOrDisease: String,
        symptoms: String,
        cropStage: String,
        severity: String,
        observationDate: String,
        photoPath: String,
        includeGpsConsent: Boolean,
        locationLabel: String
    ): Boolean {
        val date = observationDate.trim().ifBlank { GeoMath.todayIstDate() }
        val validDate = Regex("\\d{4}-\\d{2}-\\d{2}").matches(date) && date <= GeoMath.todayIstDate() &&
            runCatching {
                java.text.SimpleDateFormat("yyyy-MM-dd", java.util.Locale.US)
                    .apply { isLenient = false }.parse(date)
            }.getOrNull() != null
        if (!validDate || (pestOrDisease.isBlank() && symptoms.isBlank())) {
            showToast(
                if (prefs.value.lang == "en") "Enter a name or symptoms, and a valid past date (YYYY-MM-DD)"
                else "नाम या लक्षण, और सही बीती तारीख (YYYY-MM-DD) भरें"
            )
            return false
        }
        viewModelScope.launch {
            val cur = _coords.value
            val (fLat, fLng) = if (includeGpsConsent && GeoMath.isValidCoordinate(cur.lat, cur.lng)) {
                GeoMath.fuzzCoordinateForPrivacy(cur.lat, cur.lng)
            } else null to null
            val rep = PestRadarReport(
                id = "usr_${System.currentTimeMillis()}",
                category = PestReportCategory.UNVERIFIED_FARMER,
                crop = crop.trim().ifBlank { "अन्य फ़सल" },
                pestOrDisease = pestOrDisease.trim().ifBlank { "असत्यापित लक्षण" },
                symptoms = symptoms.trim(),
                cropStage = cropStage.trim().ifBlank { "अज्ञात" },
                severity = severity,
                observationDate = date,
                lastUpdatedDate = GeoMath.todayIstDate(),
                locationLabel = locationLabel.ifBlank { _locationName.value },
                approxLat = fLat,
                approxLng = fLng,
                isDistrictLevelOnly = (fLat == null || fLng == null),
                source = "किसान अवलोकन (इस डिवाइस पर स्थानीय)",
                verificationNote = "असत्यापित किसान रिपोर्ट — विशेषज्ञ पुष्टि लंबित",
                photoPath = photoPath,
                guidance = "कृपया नज़दीकी KVK या किसान कॉल सेंटर (1800-180-1551) से पुष्टि करवाएँ।",
                naturalAlternative = "निगरानी जारी रखें; बिना पुष्टि के रासायनिक छिड़काव से बचें।",
                isUserOwned = true,
                consentGiven = includeGpsConsent
            )
            val added = repo.addPestReport(rep)
            if (added) {
                showToast(if (prefs.value.lang == "en") "Observation saved locally (privacy applied)" else "रिपोर्ट स्थानीय रूप से सेव हुई (निजता सुरक्षित)")
            } else {
                showToast(if (prefs.value.lang == "en") "Duplicate report detected for same crop/date" else "इसी फ़सल व तारीख की डुप्लीकेट रिपोर्ट पहले से मौजूद है")
            }
        }
        return true
    }

    fun updateFarmerPestReport(id: String, symptoms: String, severity: String, note: String) {
        viewModelScope.launch {
            repo.updatePestReport(id, symptoms.trim(), severity, note.trim())
            showToast(if (prefs.value.lang == "en") "Report updated" else "रिपोर्ट अपडेट हो गई")
        }
    }

    fun deleteFarmerPestReport(id: String) {
        viewModelScope.launch {
            repo.deletePestReport(id)
            showToast(if (prefs.value.lang == "en") "Report deleted & consent withdrawn" else "रिपोर्ट हटाई गई व सहमति वापस ली गई")
        }
    }

    // Speaking helper
    fun toggleSpeak(id: String, text: String) {
        if (_speakingId.value == id) {
            tts.stop()
            _speakingId.value = null
            return
        }
        _speakingId.value = id
        tts.speak(text, prefs.value.lang) {
            _speakingId.value = null
        }
    }

    fun stopSpeaking() {
        tts.stop()
        _speakingId.value = null
    }

    // Cart
    fun addToCart(product: AgriProduct) {
        val current = _cart.value.toMutableMap()
        current[product.id] = (current[product.id] ?: 0) + 1
        _cart.value = current
        showToast(if (prefs.value.lang == "en") "Added ${product.brand}" else "${product.brand} सूची में जुड़ा")
    }

    fun decCart(id: String) {
        val current = _cart.value.toMutableMap()
        val next = (current[id] ?: 0) - 1
        if (next <= 0) current.remove(id) else current[id] = next
        _cart.value = current
    }

    // Reports & Scanner
    fun openReport(report: ScanReport) { _activeReport.value = report }

    fun analyzeAndSaveScan(mode: String, crop: String, part: String, imagePath: String): ScanReport {
        val cleanCrop = if (crop == "अन्य / पक्का नहीं") "" else crop
        val report = repo.analyzePlantOffline(mode, cleanCrop, part, imagePath, _locationName.value)
        _activeReport.value = report
        viewModelScope.launch { repo.saveReport(report) }
        return report
    }

    fun saveReport(report: ScanReport) = viewModelScope.launch {
        repo.saveReport(report)
        showToast(if (prefs.value.lang == "en") "Report saved offline" else "रिपोर्ट सेव हो गई")
    }

    fun deleteReport(id: String) = viewModelScope.launch {
        repo.deleteReport(id)
        showToast(if (prefs.value.lang == "en") "Report deleted" else "रिपोर्ट हटाई गई")
    }

    // Farms & Diary
    fun addFarm(name: String, crop: String, bigha: Double, sowingDate: String, notes: String = "", source: String = "manual", plotCode: String = "") {
        viewModelScope.launch {
            val safeBigha = bigha.coerceAtLeast(0.1)
            repo.saveFarm(
                FarmEntity(
                    name = name.ifBlank { "मेरा खेत ${farms.value.size + 1}" },
                    crop = crop,
                    areaBigha = safeBigha,
                    areaAcre = ((safeBigha * 0.625) * 100).roundToInt() / 100.0,
                    areaHectare = ((safeBigha * 0.253) * 100).roundToInt() / 100.0,
                    areaSqm = (safeBigha * 2529.285).roundToInt(),
                    plotCode = plotCode,
                    sowingDate = sowingDate,
                    notes = notes.trim(),
                    source = source,
                    createdAt = repo.nowIso()
                )
            )
            showToast(if (prefs.value.lang == "en") "Farm saved offline" else "खेत सेव हो गया")
        }
    }

    fun deleteFarm(id: Long) = viewModelScope.launch {
        repo.deleteFarm(id)
        showToast(if (prefs.value.lang == "en") "Farm deleted" else "खेत हटाया गया")
    }

    fun addDiaryEntry(activity: String, note: String) = viewModelScope.launch {
        val f = farms.value.firstOrNull()
        repo.saveDiary(
            DiaryEntity(
                farmId = f?.id ?: 0,
                crop = f?.crop ?: "गेहूँ",
                activity = activity,
                note = note.trim().ifBlank { activity },
                date = GeoMath.todayIstDate(),
                createdAt = repo.nowIso()
            )
        )
        showToast(if (prefs.value.lang == "en") "Diary entry saved" else "डायरी में दर्ज हो गया")
    }

    fun deleteDiaryEntry(id: Long) = viewModelScope.launch { repo.deleteDiary(id) }

    // Map Plot Save (preserves polygon JSON & perimeter)
    fun savePlotAndFarm(name: String, crop: String, sowingDate: String, notes: String, points: List<GeoPoint>, area: FieldAreaResult): String {
        val code = "PLOT-${(10000..89999).random()}"
        val finalName = name.ifBlank { "खेत $code" }
        val polyJson = if (points.size >= 3) GeoMath.exportGeoJson(finalName, crop, points) else ""
        viewModelScope.launch {
            repo.savePlot(
                PlotEntity(
                    plotCode = code, name = finalName, crop = crop,
                    areaBigha = area.bigha, areaAcre = area.acre, createdAt = repo.nowIso()
                )
            )
            repo.saveFarm(
                FarmEntity(
                    name = finalName, crop = crop,
                    areaBigha = area.bigha.coerceAtLeast(0.1),
                    areaAcre = area.acre, areaHectare = area.hectare, areaSqm = area.sqm,
                    plotCode = code, sowingDate = sowingDate.trim(), notes = notes.trim(),
                    polygonJson = polyJson, perimeterM = area.perimeterM,
                    source = "gps", createdAt = repo.nowIso()
                )
            )
            showToast(if (prefs.value.lang == "en") "Farm & Plot QR saved offline" else "खेत व Plot QR ऑफ़लाइन सेव हुआ")
        }
        return code
    }

    // Calculators
    fun saveFertilizerCalc(res: FertilizerResult, cropHi: String) = viewModelScope.launch {
        repo.saveCalculation(
            CalculationEntity(
                type = "npk", crop = cropHi, area = res.area, unitLabel = res.unitLabel,
                ureaKg = res.ureaKg, dapKg = res.dapKg, mopKg = res.mopKg, createdAt = repo.nowIso()
            )
        )
        showToast(if (prefs.value.lang == "en") "Calculation saved offline" else "खाद गणना सेव हो गई")
    }

    fun saveGrainLog(crop: String, bigha: Double, seedKg: Double, totalSeeds: Int) = viewModelScope.launch {
        repo.saveGrainLog(
            GrainLogEntity(crop = crop, areaBigha = bigha, seedKg = seedKg, totalSeeds = totalSeeds, createdAt = repo.nowIso())
        )
        showToast(if (prefs.value.lang == "en") "Seed calculation saved offline" else "दाना हिसाब ऑफ़लाइन सेव हुआ")
    }

    // Token
    fun createLocalToken(
        crop: String, landArea: Double, unit: String, fertilizerName: String, bags: Int, dealer: DealerInfo
    ): TokenEntity {
        val entry = TokenEntity(
            tokenCode = "LOCAL-${(100000..999999).random()}",
            farmerName = prefs.value.farmerName.ifBlank { if (prefs.value.lang == "en") "Farmer" else "किसान" },
            crop = crop, landArea = landArea, unit = unit, fertilizerName = fertilizerName,
            bags = max(1, bags), dealerName = dealer.name, dealerAddress = dealer.address,
            status = "स्थानीय टोकन", createdAt = repo.nowIso()
        )
        viewModelScope.launch {
            repo.saveToken(entry)
            showToast(if (prefs.value.lang == "en") "Local QR token generated" else "स्थानीय QR टोकन तैयार हुआ")
        }
        return entry
    }

    // Community
    fun addCommunityPost(crop: String, title: String, body: String, photoPath: String) {
        if (title.isBlank()) return
        val newPost = CommunityPost(
            id = "c_${System.currentTimeMillis()}",
            author = prefs.value.farmerName.ifBlank { if (prefs.value.lang == "en") "Farmer" else "किसान" },
            village = _locationName.value, crop = crop,
            title = title.trim(), body = body.trim(), photoPath = photoPath,
            createdAt = repo.nowIso()
        )
        _posts.value = listOf(newPost) + _posts.value
        showToast(if (prefs.value.lang == "en") "Question posted" else "आपका प्रश्न सेव हो गया")
    }

    fun addCommunityReply(postId: String, text: String) {
        val clean = text.trim()
        if (clean.isBlank()) return
        val author = prefs.value.farmerName.ifBlank { if (prefs.value.lang == "en") "Farmer" else "किसान" }
        _posts.value = _posts.value.map { p ->
            if (p.id == postId) p.copy(replies = p.replies + CommunityReply("r_${System.currentTimeMillis()}", author, clean))
            else p
        }
    }

    // AgriGPT Offline FAQ
    fun askAgriFaq(question: String) {
        val q = question.trim()
        if (q.isBlank()) return
        viewModelScope.launch {
            repo.addChatMessage("user", q)
            val matches = repo.searchOfflineFaq(q)
            val en = prefs.value.lang == "en"
            val replyText = if (matches.isNotEmpty()) {
                matches.joinToString("\n\n") { "${it.crop} — ${it.topic}\n${it.answer}" }
            } else {
                if (en) {
                    "No certified offline FAQ matched this query.\n• Call Kisan Call Centre (toll-free 1800-180-1551).\n• Or use Crop Scanner to inspect leaf symptoms."
                } else {
                    "इस प्रश्न का प्रमाणित ऑफ़लाइन उत्तर ज्ञानकोश में नहीं मिला।\n• Kisan Call Centre टोल-फ़्री 1800-180-1551 पर कॉल करें।\n• या फ़सल स्कैनर से पत्ती की जाँच करें।"
                }
            }
            val src = if (matches.isNotEmpty()) "ICAR / KCC ऑफ़लाइन ज्ञानकोश" else "KCC मार्गदर्शन"
            repo.addChatMessage("assistant", replyText, src)
        }
    }

    fun clearChats() = viewModelScope.launch {
        repo.clearChats()
        showToast(if (prefs.value.lang == "en") "Started new chat" else "नई चैट शुरू हुई")
    }

    fun markAllNotificationsRead() = viewModelScope.launch { repo.markAllNotificationsRead() }

    override fun onCleared() {
        super.onCleared()
        runCatching { cm?.unregisterNetworkCallback(networkCallback) }
        tts.shutdown()
    }
}
