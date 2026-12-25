package com.ramagro.ai.ui.screens

import android.graphics.Bitmap
import android.graphics.BitmapFactory
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.gestures.detectTransformGestures
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.OpenInNew
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.graphics.ColorMatrix
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.ramagro.ai.data.model.*
import com.ramagro.ai.data.seed.AgriData
import com.ramagro.ai.ui.MainViewModel
import com.ramagro.ai.ui.components.*
import com.ramagro.ai.ui.theme.AgroTheme
import com.ramagro.ai.util.GeoMath
import com.ramagro.ai.util.IntentHelper
import com.ramagro.ai.util.QrCodeUtil
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.OkHttpClient
import okhttp3.Request
import java.util.concurrent.TimeUnit
import kotlin.math.*

enum class MapStyleMode(val labelHi: String, val labelEn: String) {
    NORMAL("सामान्य", "Normal"),
    LIGHT("हल्का", "Light"),
    DARK("डार्क", "Dark"),
    SATELLITE("उपग्रह", "Satellite"),
    HYBRID("हाइब्रिड", "Hybrid"),
    TERRAIN("3D भू-आकृति", "Terrain")
}

private object OsmTileLoader {
    private val client = OkHttpClient.Builder()
        .connectTimeout(6, TimeUnit.SECONDS)
        .readTimeout(8, TimeUnit.SECONDS)
        .build()

    private val cache = object : LinkedHashMap<String, Bitmap>(72, 0.75f, true) {
        override fun removeEldestEntry(eldest: MutableMap.MutableEntry<String, Bitmap>?): Boolean = size > 96
    }

    suspend fun fetchTile(url: String): Bitmap? = withContext(Dispatchers.IO) {
        synchronized(cache) { cache[url]?.let { return@withContext it } }
        runCatching {
            val req = Request.Builder()
                .url(url)
                .header("User-Agent", "RamAgroAI/3.1 Android (zero-cost offline-first GIS)")
                .build()
            client.newCall(req).execute().use { resp ->
                if (!resp.isSuccessful) return@use null
                val bytes = resp.body?.bytes() ?: return@use null
                val bmp = BitmapFactory.decodeByteArray(bytes, 0, bytes.size) ?: return@use null
                synchronized(cache) { cache[url] = bmp }
                bmp
            }
        }.getOrNull()
    }
}

private fun latLngToWorld(lat: Double, lng: Double, zoom: Int): Pair<Double, Double> {
    val n = (1 shl zoom).toDouble()
    val x = (lng + 180.0) / 360.0 * n * 256.0
    val latRad = Math.toRadians(lat.coerceIn(-85.0511, 85.0511))
    val y = (1.0 - ln(tan(latRad) + 1.0 / cos(latRad)) / PI) / 2.0 * n * 256.0
    return x to y
}

private fun worldToLatLng(wx: Double, wy: Double, zoom: Int): GeoPoint {
    val n = (1 shl zoom).toDouble()
    val lng = wx / (n * 256.0) * 360.0 - 180.0
    val latRad = atan(sinh(PI * (1.0 - 2.0 * wy / (n * 256.0))))
    return GeoPoint(Math.toDegrees(latRad), lng)
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun LiveMapScreen(
    vm: MainViewModel,
    lang: String,
    startMeasure: Boolean,
    onBack: () -> Unit,
    onRequestGps: () -> Unit,
    onUseAreaInCalc: (Double) -> Unit
) {
    val c = AgroTheme.colors
    val en = lang == "en"
    val context = LocalContext.current
    val clipboard = LocalClipboardManager.current

    val coords by vm.coords.collectAsState()
    val accuracyM by vm.gpsAccuracyM.collectAsState()
    val locationName by vm.locationName.collectAsState()
    val isOnline by vm.isOnline.collectAsState()
    val prefs by vm.prefs.collectAsState()
    val radarReports by vm.radarReports.collectAsState()
    val satInfo by vm.satelliteInfo.collectAsState()
    val terrainInfo by vm.terrainInfo.collectAsState()
    val soil by vm.soil.collectAsState()

    var center by remember { mutableStateOf(coords) }
    var zoom by remember { mutableIntStateOf(if (startMeasure) 16 else 11) }
    var panOffset by remember { mutableStateOf(Offset.Zero) }
    var mapSize by remember { mutableStateOf(IntSize(1, 1)) }

    var mapStyle by remember { mutableStateOf(MapStyleMode.NORMAL) }
    var showLayersSheet by remember { mutableStateOf(false) }
    var showRegionSheet by remember { mutableStateOf(false) }
    var showGeoJsonDialog by remember { mutableStateOf(false) }
    var geoJsonInput by remember { mutableStateOf("") }

    var measureMode by remember { mutableStateOf(startMeasure) }
    var walkRecordMode by remember { mutableStateOf(false) }
    var showRadar by remember { mutableStateOf(false) }
    var radarTemplate by remember { mutableStateOf<String?>(null) }
    var showPestMarkers by remember { mutableStateOf(true) }
    var showDealers by remember { mutableStateOf(true) }
    var showCropHealthNote by remember { mutableStateOf(false) }

    var polygonPoints by remember { mutableStateOf<List<GeoPoint>>(emptyList()) }
    var searchQuery by remember { mutableStateOf("") }
    var customBighaText by remember(prefs.customBighaSqm) { mutableStateOf(prefs.customBighaSqm.toInt().toString()) }

    var savePlotName by remember { mutableStateOf("") }
    var savePlotCrop by remember { mutableStateOf("गेहूँ") }
    var savePlotSowing by remember { mutableStateOf("") }
    var savePlotNotes by remember { mutableStateOf("") }
    var showSaveDialog by remember { mutableStateOf(false) }
    var qrPlotCode by remember { mutableStateOf<String?>(null) }
    var qrAreaSnapshot by remember { mutableStateOf<FieldAreaResult?>(null) }

    val validation = remember(polygonPoints, lang) { GeoMath.validatePolygon(polygonPoints, lang) }
    val areaResult = remember(polygonPoints, prefs.bighaType, prefs.customBighaSqm) {
        GeoMath.computeFieldArea(polygonPoints, prefs.bighaType, prefs.customBighaSqm)
    }

    val isOverzoomed = when (mapStyle) {
        MapStyleMode.SATELLITE, MapStyleMode.HYBRID -> satInfo?.let { zoom > it.maxZoom } ?: false
        MapStyleMode.TERRAIN -> terrainInfo?.let { zoom > it.maxZoom } ?: false
        else -> false
    }

    // Walk-with-GPS recording when coords change
    LaunchedEffect(coords) {
        if (walkRecordMode && measureMode && GeoMath.isValidCoordinate(coords.lat, coords.lng)) {
            val last = polygonPoints.lastOrNull()
            if (last == null || GeoMath.distanceMeters(last, coords) >= 3.0) {
                polygonPoints = polygonPoints + coords
            }
        } else if (!measureMode) {
            center = coords
        }
    }

    LaunchedEffect(showRadar) {
        if (showRadar && radarTemplate == null) {
            radarTemplate = vm.repo.api.fetchRainViewerTileTemplate()
        }
    }

    val centerWorld = remember(center, zoom) { latLngToWorld(center.lat, center.lng, zoom) }
    val originWx = centerWorld.first - mapSize.width / 2.0 - panOffset.x
    val originWy = centerWorld.second - mapSize.height / 2.0 - panOffset.y
    val maxTile = (1 shl zoom) - 1
    val startTx = floor(originWx / 256.0).toInt().coerceIn(0, maxTile)
    val endTx = floor((originWx + mapSize.width) / 256.0).toInt().coerceIn(0, maxTile)
    val startTy = floor(originWy / 256.0).toInt().coerceIn(0, maxTile)
    val endTy = floor((originWy + mapSize.height) / 256.0).toInt().coerceIn(0, maxTile)

    val tiles = remember { mutableStateMapOf<String, Bitmap>() }
    val satTiles = remember { mutableStateMapOf<String, Bitmap>() }
    val radarTiles = remember { mutableStateMapOf<String, Bitmap>() }

    LaunchedEffect(startTx, endTx, startTy, endTy, zoom, isOnline, mapStyle, showRadar, radarTemplate, satInfo) {
        if (!isOnline) return@LaunchedEffect
        for (tx in startTx..endTx) {
            for (ty in startTy..endTy) {
                val key = "$zoom/$tx/$ty"
                val wantsSat = (mapStyle == MapStyleMode.SATELLITE || mapStyle == MapStyleMode.HYBRID) && satInfo != null
                if (wantsSat) {
                    val info = satInfo!!
                    val sz = zoom.coerceAtMost(info.maxZoom)
                    val sKey = "$sz/${tx shr (zoom - sz)}/${ty shr (zoom - sz)}"
                    if (!satTiles.containsKey(sKey)) {
                        val sUrl = info.tileUrlTemplate
                            .replace("{z}", "$sz")
                            .replace("{x}", "${tx shr (zoom - sz)}")
                            .replace("{y}", "${ty shr (zoom - sz)}")
                        OsmTileLoader.fetchTile(sUrl)?.let { satTiles[sKey] = it }
                    }
                }
                if (mapStyle != MapStyleMode.SATELLITE && !tiles.containsKey(key)) {
                    OsmTileLoader.fetchTile("https://tile.openstreetmap.org/$key.png")?.let { tiles[key] = it }
                }
                val rTpl = radarTemplate
                if (showRadar && rTpl != null && !radarTiles.containsKey(key)) {
                    val rUrl = rTpl.replace("{z}", "$zoom").replace("{x}", "$tx").replace("{y}", "$ty")
                    OsmTileLoader.fetchTile(rUrl)?.let { radarTiles[key] = it }
                }
            }
        }
    }

    val darkFilter = remember {
        ColorFilter.colorMatrix(
            ColorMatrix(
                floatArrayOf(
                    -0.85f, 0f, 0f, 0f, 215f,
                    0f, -0.85f, 0f, 0f, 220f,
                    0f, 0f, -0.85f, 0f, 210f,
                    0f, 0f, 0f, 1f, 0f
                )
            )
        )
    }
    val lightFilter = remember {
        ColorFilter.colorMatrix(
            ColorMatrix(
                floatArrayOf(
                    0.92f, 0f, 0f, 0f, 25f,
                    0f, 0.92f, 0f, 0f, 25f,
                    0f, 0f, 0.92f, 0f, 25f,
                    0f, 0f, 0f, 1f, 0f
                )
            )
        )
    }

    Column(modifier = Modifier.fillMaxSize().background(c.bg)) {
        Box(modifier = Modifier.padding(horizontal = 16.dp, vertical = 4.dp)) {
            AppHeader(
                title = if (en) "Advanced Farm Map" else "एडवांस खेत नक्शा",
                onBack = onBack,
                right = {
                    IconButton(onClick = { showRegionSheet = true }) {
                        Icon(Icons.Default.LocationCity, contentDescription = "District Picker", tint = c.primary)
                    }
                    IconButton(onClick = {
                        onRequestGps()
                        center = coords
                        panOffset = Offset.Zero
                    }) {
                        Icon(Icons.Default.MyLocation, contentDescription = "GPS", tint = c.primary)
                    }
                }
            )
        }

        Column(
            modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            SearchBar(
                value = searchQuery,
                onValueChange = { searchQuery = it },
                placeholder = if (en) "Search village, district or mandi..." else "गाँव, ज़िला या मंडी खोजें...",
                onSubmit = { vm.searchLocation(searchQuery) }
            )
            LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                item {
                    FilterChipPill(
                        text = if (en) "Layers (${if (en) mapStyle.labelEn else mapStyle.labelHi})" else "लेयर्स (${mapStyle.labelHi})",
                        selected = true,
                        icon = Icons.Default.Layers,
                        onClick = { showLayersSheet = true },
                        modifier = Modifier.testTag("map_layers_button")
                    )
                }
                item {
                    FilterChipPill(
                        text = if (en) "Measure Plot" else "खेत नापें",
                        selected = measureMode,
                        icon = Icons.Default.Straighten,
                        onClick = { measureMode = !measureMode }
                    )
                }
                item {
                    FilterChipPill(
                        text = if (en) "Rain Radar" else "बारिश रडार",
                        selected = showRadar,
                        icon = Icons.Default.WaterDrop,
                        onClick = { showRadar = !showRadar }
                    )
                }
                item {
                    FilterChipPill(
                        text = "GeoJSON",
                        selected = false,
                        icon = Icons.Default.Code,
                        onClick = {
                            if (polygonPoints.size >= 3) {
                                geoJsonInput = GeoMath.exportGeoJson(savePlotName.ifBlank { "MyFarm" }, savePlotCrop, polygonPoints)
                            }
                            showGeoJsonDialog = true
                        }
                    )
                }
            }
        }

        Spacer(Modifier.height(6.dp))

        // Map Canvas
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .weight(1f)
                .padding(horizontal = 16.dp)
                .clip(RoundedCornerShape(16.dp))
                .border(1.dp, c.border, RoundedCornerShape(16.dp))
                .background(if (mapStyle == MapStyleMode.DARK || c.isDark) Color(0xFF0E1B16) else Color(0xFFE5EFE9))
                .onSizeChanged { mapSize = it }
                .pointerInput(measureMode, zoom, center) {
                    detectTransformGestures { _, pan, gestureZoom, _ ->
                        panOffset += pan
                        if (gestureZoom > 1.35f && zoom < 18) {
                            zoom += 1; panOffset = Offset.Zero
                        } else if (gestureZoom < 0.7f && zoom > 5) {
                            zoom -= 1; panOffset = Offset.Zero
                        }
                    }
                }
                .pointerInput(measureMode, zoom, center, panOffset, mapSize) {
                    detectTapGestures { tap ->
                        if (measureMode) {
                            val cw = latLngToWorld(center.lat, center.lng, zoom)
                            val wx = cw.first - mapSize.width / 2.0 - panOffset.x + tap.x
                            val wy = cw.second - mapSize.height / 2.0 - panOffset.y + tap.y
                            polygonPoints = polygonPoints + worldToLatLng(wx, wy, zoom)
                        }
                    }
                }
        ) {
            Canvas(modifier = Modifier.fillMaxSize()) {
                val gridStep = 48.dp.toPx()
                val gridColor = if (mapStyle == MapStyleMode.DARK || c.isDark) Color(0xFF1D3A30) else Color(0xFFD2E1D8)
                var gx = (panOffset.x % gridStep)
                while (gx < size.width) { drawLine(gridColor, Offset(gx, 0f), Offset(gx, size.height), strokeWidth = 1f); gx += gridStep }
                var gy = (panOffset.y % gridStep)
                while (gy < size.height) { drawLine(gridColor, Offset(0f, gy), Offset(size.width, gy), strokeWidth = 1f); gy += gridStep }

                val cw = latLngToWorld(center.lat, center.lng, zoom)
                val ox = cw.first - size.width / 2.0 - panOffset.x
                val oy = cw.second - size.height / 2.0 - panOffset.y

                for (tx in startTx..endTx) {
                    for (ty in startTy..endTy) {
                        val key = "$zoom/$tx/$ty"
                        val dstX = (tx * 256.0 - ox).roundToInt()
                        val dstY = (ty * 256.0 - oy).roundToInt()
                        val wantsSat = (mapStyle == MapStyleMode.SATELLITE || mapStyle == MapStyleMode.HYBRID) && satInfo != null
                        if (wantsSat) {
                            val info = satInfo!!
                            val sz = zoom.coerceAtMost(info.maxZoom)
                            val sKey = "$sz/${tx shr (zoom - sz)}/${ty shr (zoom - sz)}"
                            satTiles[sKey]?.let { bmp ->
                                drawImage(bmp.asImageBitmap(), dstOffset = IntOffset(dstX, dstY), dstSize = IntSize(257, 257))
                            }
                        }
                        if (mapStyle != MapStyleMode.SATELLITE) {
                            tiles[key]?.let { bmp ->
                                drawImage(
                                    image = bmp.asImageBitmap(),
                                    dstOffset = IntOffset(dstX, dstY),
                                    dstSize = IntSize(257, 257),
                                    alpha = if (mapStyle == MapStyleMode.HYBRID) 0.35f else 1f,
                                    colorFilter = when (mapStyle) {
                                        MapStyleMode.DARK -> darkFilter
                                        MapStyleMode.LIGHT -> lightFilter
                                        else -> null
                                    }
                                )
                            }
                        }
                        if (showRadar) {
                            radarTiles[key]?.let { bmp ->
                                drawImage(bmp.asImageBitmap(), dstOffset = IntOffset(dstX, dstY), dstSize = IntSize(257, 257), alpha = 0.55f)
                            }
                        }
                    }
                }

                fun toScreen(pt: GeoPoint): Offset {
                    val w = latLngToWorld(pt.lat, pt.lng, zoom)
                    return Offset((w.first - ox).toFloat(), (w.second - oy).toFloat())
                }

                // 3-category pest radar markers (strictly fuzzed coordinates only — never private exact farms!)
                if (showPestMarkers) {
                    radarReports.filter { it.approxLat != null && it.approxLng != null }.forEach { rep ->
                        val p = toScreen(GeoPoint(rep.approxLat!!, rep.approxLng!!))
                        val col = when (rep.category) {
                            PestReportCategory.VERIFIED_OFFICIAL -> Color(0xFF00875A)
                            PestReportCategory.UNVERIFIED_FARMER -> Color(0xFFD97706)
                            PestReportCategory.WEATHER_RISK -> Color(0xFF0284C7)
                        }
                        drawCircle(col.copy(alpha = 0.25f), radius = 26f, center = p)
                        drawCircle(col, radius = 9f, center = p)
                        drawCircle(Color.White, radius = 3.5f, center = p)
                    }
                }

                if (showDealers) {
                    AgriData.OFFLINE_DEALERS.forEach { d ->
                        val p = toScreen(GeoPoint(d.lat, d.lng))
                        drawCircle(Color(0xFF0369A1), radius = 10f, center = p)
                        drawCircle(Color.White, radius = 4f, center = p)
                    }
                }

                // Current GPS pin + accuracy halo
                val myPos = toScreen(coords)
                val haloR = accuracyM?.coerceIn(14f, 64f) ?: 22f
                drawCircle(Color(0x3300875A), radius = haloR, center = myPos)
                drawCircle(Color(0xFF00875A), radius = 8.5f, center = myPos)
                drawCircle(Color.White, radius = 3.5f, center = myPos)

                // Measurement polygon
                if (polygonPoints.isNotEmpty()) {
                    val screenPts = polygonPoints.map(::toScreen)
                    val polyColor = if (validation.isSelfIntersecting) Color(0xFFDC2626) else Color(0xFF00875A)
                    val path = Path().apply {
                        moveTo(screenPts.first().x, screenPts.first().y)
                        for (i in 1 until screenPts.size) lineTo(screenPts[i].x, screenPts[i].y)
                        if (screenPts.size >= 3) close()
                    }
                    if (screenPts.size >= 3) drawPath(path, color = polyColor.copy(alpha = 0.25f))
                    drawPath(path, color = polyColor, style = Stroke(width = 4f))
                    screenPts.forEach { pt ->
                        drawCircle(Color.White, radius = 10f, center = pt)
                        drawCircle(polyColor, radius = 6.5f, center = pt)
                    }
                }
            }

            // Top status badge
            Column(modifier = Modifier.align(Alignment.TopStart).padding(10.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Box(
                    modifier = Modifier
                        .clip(RoundedCornerShape(999.dp))
                        .background(c.surface.copy(alpha = 0.93f))
                        .border(1.dp, c.border, RoundedCornerShape(999.dp))
                        .padding(horizontal = 10.dp, vertical = 4.dp)
                ) {
                    Text(
                        text = buildString {
                            append(if (measureMode) "${polygonPoints.size} pts" else locationName)
                            append(" · z$zoom")
                            accuracyM?.let { append(" · ±${it.roundToInt()}m") }
                        },
                        fontSize = 11.sp, fontWeight = FontWeight.SemiBold, color = c.text
                    )
                }
                if (isOverzoomed) {
                    StatusBadge(if (en) "OVERZOOM — native limit reached" else "OVERZOOM — अधिकतम रेज़ोल्यूशन पार", BadgeTone.WARNING)
                }
            }

            // Zoom, compass, GPS-corner controls
            Column(modifier = Modifier.align(Alignment.TopEnd).padding(10.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                MapCtrlBtn(Icons.Default.Explore, "North / Reset") { panOffset = Offset.Zero }
                MapCtrlBtn(Icons.Default.Add, "Zoom in") { if (zoom < 18) { zoom++; panOffset = Offset.Zero } }
                MapCtrlBtn(Icons.Default.Remove, "Zoom out") { if (zoom > 5) { zoom--; panOffset = Offset.Zero } }
                if (measureMode) {
                    MapCtrlBtn(Icons.Default.AddLocationAlt, "Add GPS corner") { polygonPoints = polygonPoints + coords }
                }
            }

            // Attribution strip (OpenStreetMap / Mapterhorn / RainViewer)
            Box(
                modifier = Modifier
                    .align(Alignment.BottomStart)
                    .padding(8.dp)
                    .clip(RoundedCornerShape(6.dp))
                    .background(Color.Black.copy(alpha = 0.58f))
                    .padding(horizontal = 7.dp, vertical = 3.dp)
            ) {
                Text(
                    text = buildString {
                        append("© OpenStreetMap")
                        if (mapStyle == MapStyleMode.SATELLITE || mapStyle == MapStyleMode.HYBRID) append(" · Mapterhorn")
                        if (showRadar) append(" · RainViewer")
                        if (!isOnline) append(" · Offline")
                    },
                    color = Color.White, fontSize = 9.5.sp
                )
            }
        }

        // Bottom control card
        Column(modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 10.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            if (showCropHealthNote) {
                RaCard(containerColor = c.skyCard, padding = 10.dp) {
                    Text(
                        text = if (en) {
                            "Sentinel-2 (10m) NDVI=(B08-B04)/(B08+B04) & NDWI=(B03-B08)/(B03+B08) require Copernicus Data Space credentials (quota-limited). Spectral indices are NOT definitive pest diagnoses or direct soil moisture."
                        } else {
                            "Sentinel-2 (10m) NDVI=(B08-B04)/(B08+B04) व NDWI=(B03-B08)/(B03+B08) हेतु Copernicus खाते की आवश्यकता है। यह सूचकांक कीट रोग की अंतिम पुष्टि नहीं हैं।"
                        },
                        fontSize = 11.sp, color = c.info
                    )
                }
            }

            if (measureMode) {
                RaCard(padding = 12.dp) {
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text("${areaResult.bigha} ${if (en) "Bigha" else "बीघा"} · ${areaResult.acre} ${if (en) "Acre" else "एकड़"}", fontSize = 16.sp, fontWeight = FontWeight.Bold, color = c.primary)
                            Text("${areaResult.hectare} ha · ${areaResult.sqm} m² · ${if (en) "Perimeter" else "परिमाप"}: ${areaResult.perimeterM} m", fontSize = 11.sp, color = c.textMuted)
                            if (polygonPoints.isNotEmpty() && (!validation.isValid || validation.hasDuplicates)) {
                                Text(validation.message, fontSize = 11.sp, color = if (validation.isSelfIntersecting) c.error else c.warning, fontWeight = FontWeight.SemiBold)
                            }
                        }
                        Row {
                            IconButton(onClick = { walkRecordMode = !walkRecordMode }) {
                                Icon(
                                    Icons.Default.DirectionsWalk,
                                    contentDescription = "Walk GPS",
                                    tint = if (walkRecordMode) c.primary else c.textMuted
                                )
                            }
                            IconButton(onClick = { if (polygonPoints.isNotEmpty()) polygonPoints = polygonPoints.dropLast(1) }, enabled = polygonPoints.isNotEmpty()) {
                                Icon(Icons.Default.Undo, contentDescription = "Undo", tint = c.text2)
                            }
                            IconButton(onClick = { polygonPoints = emptyList(); walkRecordMode = false }, enabled = polygonPoints.isNotEmpty()) {
                                Icon(Icons.Default.Clear, contentDescription = "Clear", tint = c.error)
                            }
                        }
                    }
                    Spacer(Modifier.height(6.dp))
                    LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        items(AgriData.BIGHA_PRESETS) { preset ->
                            FilterChipPill(preset.label, prefs.bighaType == preset.id, { vm.setBighaConfig(preset.id, prefs.customBighaSqm) })
                        }
                    }
                    Spacer(Modifier.height(8.dp))
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        PrimaryButton(
                            text = if (en) "Save & Plot QR" else "सेव व Plot QR",
                            icon = Icons.Default.QrCode,
                            compact = true,
                            enabled = validation.isValid,
                            onClick = { showSaveDialog = true },
                            modifier = Modifier.weight(1f).testTag("save_plot_qr_button")
                        )
                        PrimaryButton(
                            text = if (en) "NPK Calc" else "खाद गणना",
                            icon = Icons.Default.Calculate,
                            variant = ButtonVariant.SOFT,
                            compact = true,
                            enabled = areaResult.bigha > 0,
                            onClick = { onUseAreaInCalc(areaResult.bigha) },
                            modifier = Modifier.weight(1f)
                        )
                    }
                }
            } else {
                RaCard(padding = 10.dp) {
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                        Row(horizontalArrangement = Arrangement.spacedBy(10.dp), verticalAlignment = Alignment.CenterVertically) {
                            MapLegendDot(Color(0xFF00875A), if (en) "Verified" else "सत्यापित")
                            MapLegendDot(Color(0xFFD97706), if (en) "Farmer" else "असत्यापित")
                            MapLegendDot(Color(0xFF0284C7), if (en) "Risk" else "जोखिम")
                        }
                        PrimaryButton(
                            text = if (en) "Measure" else "नापें",
                            icon = Icons.Default.Straighten,
                            compact = true,
                            onClick = { measureMode = true; zoom = max(zoom, 16) },
                            modifier = Modifier.width(114.dp)
                        )
                    }
                }
            }
        }
    }

    // Visual Layers Sheet
    if (showLayersSheet) {
        ModalBottomSheet(onDismissRequest = { showLayersSheet = false }, containerColor = c.surface) {
            LazyColumn(
                modifier = Modifier.fillMaxWidth().heightIn(max = 540.dp),
                contentPadding = PaddingValues(18.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                item { Text(if (en) "Map Layers & Data Sources" else "मैप लेयर्स व स्रोत", style = MaterialTheme.typography.titleMedium, color = c.text) }
                item {
                    val rows = MapStyleMode.entries.chunked(3)
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        rows.forEach { rowModes ->
                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                                rowModes.forEach { m ->
                                    val selected = mapStyle == m
                                    Surface(
                                        onClick = { mapStyle = m },
                                        shape = RoundedCornerShape(10.dp),
                                        color = if (selected) c.greenTint else c.surface2,
                                        border = androidx.compose.foundation.BorderStroke(if (selected) 2.dp else 1.dp, if (selected) c.primary else c.border),
                                        modifier = Modifier.weight(1f)
                                    ) {
                                        Column(modifier = Modifier.padding(10.dp), horizontalAlignment = Alignment.CenterHorizontally) {
                                            Icon(
                                                when (m) {
                                                    MapStyleMode.SATELLITE, MapStyleMode.HYBRID -> Icons.Default.SatelliteAlt
                                                    MapStyleMode.TERRAIN -> Icons.Default.Terrain
                                                    MapStyleMode.DARK -> Icons.Default.DarkMode
                                                    else -> Icons.Default.Map
                                                },
                                                contentDescription = null, tint = if (selected) c.primary else c.text2
                                            )
                                            Text(if (en) m.labelEn else m.labelHi, fontSize = 11.5.sp, fontWeight = FontWeight.SemiBold, color = c.text)
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
                item {
                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        FilterChipPill(if (en) "Pest Overlay" else "कीट/रोग मार्कर", showPestMarkers, { showPestMarkers = !showPestMarkers })
                        FilterChipPill(if (en) "Dealers" else "खाद केंद्र", showDealers, { showDealers = !showDealers })
                        FilterChipPill("NDVI/NDWI", showCropHealthNote, { showCropHealthNote = !showCropHealthNote })
                    }
                }
                if (mapStyle == MapStyleMode.TERRAIN) {
                    item {
                        Text(
                            terrainInfo?.let { "Mapterhorn DEM (max zoom z${it.maxZoom}) · ${it.attribution}" }
                                ?: "Mapterhorn Terrain TileJSON unreachable offline — using flat OSM base.",
                            fontSize = 11.5.sp, color = c.textMuted
                        )
                    }
                }
                item {
                    Text(if (en) "Custom Regional Bigha (m²)" else "कस्टम बीघा मान (m²)", fontWeight = FontWeight.Bold, fontSize = 13.sp, color = c.text)
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                        OutlinedTextField(
                            value = customBighaText,
                            onValueChange = { customBighaText = it },
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                            singleLine = true,
                            modifier = Modifier.weight(1f)
                        )
                        Button(onClick = {
                            val sqm = customBighaText.toDoubleOrNull() ?: 2529.285
                            vm.setBighaConfig("custom", sqm)
                            vm.showToast(if (en) "Custom bigha saved" else "कस्टम बीघा सेव हुआ")
                        }) { Text(if (en) "Apply" else "लागू करें") }
                    }
                }
                item {
                    soil?.let {
                        RaCard(containerColor = c.sageCard, padding = 10.dp) {
                            Text("SoilGrids (${it.depthLabel}): pH ${it.ph ?: "—"} · SOC ${it.soc ?: "—"} · Clay ${it.clay ?: "—"}% · Sand ${it.sand ?: "—"}%", fontSize = 11.5.sp, color = c.text)
                            Text(it.source, fontSize = 10.5.sp, color = c.textMuted)
                        }
                    }
                }
                item { Text(if (en) "Official Government & Satellite Portals" else "आधिकारिक सरकारी व उपग्रह पोर्टल", fontWeight = FontWeight.Bold, fontSize = 13.sp, color = c.text) }
                items(AgriData.MAP_GOV_LINKS) { (title, sub, url) ->
                    RaCard(onClick = { IntentHelper.openUrl(context, url) }, padding = 10.dp) {
                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(title, fontWeight = FontWeight.Bold, fontSize = 13.sp, color = c.text)
                                Text(sub, fontSize = 11.sp, color = c.text2)
                            }
                            Icon(Icons.AutoMirrored.Filled.OpenInNew, contentDescription = "Open", tint = c.primary, modifier = Modifier.size(18.dp))
                        }
                    }
                }
            }
        }
    }

    if (showRegionSheet) {
        ModalBottomSheet(onDismissRequest = { showRegionSheet = false }, containerColor = c.surface) {
            LazyColumn(modifier = Modifier.fillMaxWidth().heightIn(max = 420.dp), contentPadding = PaddingValues(16.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                item { Text(if (en) "Manual District / Village" else "मैनुअल ज़िला / गाँव चुनें", style = MaterialTheme.typography.titleMedium, color = c.text) }
                items(AgriData.REGION_PRESETS) { preset ->
                    RaCard(onClick = {
                        vm.selectRegionPreset(preset)
                        center = GeoPoint(preset.lat, preset.lng)
                        panOffset = Offset.Zero
                        showRegionSheet = false
                    }, padding = 12.dp) {
                        Text("${preset.village}, ${preset.district} (${preset.state})", fontWeight = FontWeight.SemiBold, fontSize = 13.5.sp, color = c.text)
                    }
                }
            }
        }
    }

    if (showGeoJsonDialog) {
        AlertDialog(
            onDismissRequest = { showGeoJsonDialog = false },
            containerColor = c.surface,
            title = { Text("GeoJSON Export / Import") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(
                        if (en) "Paste valid Polygon GeoJSON to import, or copy your current boundary."
                        else "सीमा आयात करने के लिए मान्य Polygon GeoJSON पेस्ट करें या कॉपी करें।",
                        fontSize = 12.sp, color = c.text2
                    )
                    OutlinedTextField(
                        value = geoJsonInput,
                        onValueChange = { geoJsonInput = it },
                        minLines = 5, maxLines = 8,
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            },
            confirmButton = {
                Button(onClick = {
                    val parsed = GeoMath.importGeoJsonPolygon(geoJsonInput)
                    if (parsed != null) {
                        savePlotName = parsed.first
                        if (parsed.second.isNotBlank()) savePlotCrop = parsed.second
                        polygonPoints = parsed.third
                        center = parsed.third.first()
                        measureMode = true
                        panOffset = Offset.Zero
                        vm.showToast(if (en) "GeoJSON boundary imported" else "GeoJSON सीमा आयात हुई")
                        showGeoJsonDialog = false
                    } else {
                        vm.showToast(if (en) "Invalid Polygon GeoJSON" else "अमान्य Polygon GeoJSON")
                    }
                }) { Text(if (en) "Import" else "आयात करें") }
            },
            dismissButton = {
                TextButton(onClick = {
                    if (geoJsonInput.isNotBlank()) {
                        clipboard.setText(AnnotatedString(geoJsonInput))
                        vm.showToast(if (en) "GeoJSON copied" else "GeoJSON कॉपी हुआ")
                    }
                    showGeoJsonDialog = false
                }) { Text(if (en) "Copy & Close" else "कॉपी करें") }
            }
        )
    }

    if (showSaveDialog) {
        AlertDialog(
            onDismissRequest = { showSaveDialog = false },
            containerColor = c.surface,
            title = { Text(if (en) "Save Farm Plot" else "खेत का नाम व विवरण") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(value = savePlotName, onValueChange = { savePlotName = it }, label = { Text(if (en) "Plot Name" else "खेत का नाम") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                    OutlinedTextField(value = savePlotCrop, onValueChange = { savePlotCrop = it }, label = { Text(if (en) "Crop" else "फ़सल") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                    OutlinedTextField(value = savePlotSowing, onValueChange = { savePlotSowing = it }, label = { Text(if (en) "Sowing Date (YYYY-MM-DD)" else "बुवाई तिथि (वैकल्पिक)") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                    OutlinedTextField(value = savePlotNotes, onValueChange = { savePlotNotes = it }, label = { Text(if (en) "Notes" else "नोट्स (वैकल्पिक)") }, modifier = Modifier.fillMaxWidth())
                    Text("${areaResult.bigha} बीघा · ${areaResult.acre} एकड़ · ${areaResult.perimeterM} m", fontSize = 12.sp, color = c.primary, fontWeight = FontWeight.SemiBold)
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        val code = vm.savePlotAndFarm(savePlotName.trim(), savePlotCrop.trim().ifBlank { "गेहूँ" }, savePlotSowing, savePlotNotes, polygonPoints, areaResult)
                        qrPlotCode = code
                        qrAreaSnapshot = areaResult
                        showSaveDialog = false
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = c.primary)
                ) { Text(if (en) "Save & Show QR" else "सेव करें") }
            },
            dismissButton = { TextButton(onClick = { showSaveDialog = false }) { Text(if (en) "Cancel" else "रद्द करें") } }
        )
    }

    qrPlotCode?.let { code ->
        val snap = qrAreaSnapshot ?: areaResult
        val qrBitmap = remember(code) { QrCodeUtil.generateQrBitmap("RAMAGRO|$code|$savePlotCrop|${snap.bigha}bigha|${snap.acre}acre", 420) }
        AlertDialog(
            onDismissRequest = { qrPlotCode = null },
            containerColor = c.surface,
            title = { Text(if (en) "Plot QR Saved" else "Plot QR तैयार है") },
            text = {
                Column(modifier = Modifier.fillMaxWidth(), horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    if (qrBitmap != null) {
                        Image(qrBitmap.asImageBitmap(), contentDescription = "Plot QR Code", modifier = Modifier.size(180.dp).clip(RoundedCornerShape(10.dp)))
                    }
                    Text(code, fontWeight = FontWeight.Bold, fontSize = 16.sp, color = c.primary)
                    Text("${snap.bigha} बीघा · ${snap.acre} एकड़ · परिमाप ${snap.perimeterM} m", fontSize = 12.5.sp, color = c.text2)
                }
            },
            confirmButton = { Button(onClick = { qrPlotCode = null }) { Text(if (en) "Done" else "ठीक है") } }
        )
    }
}

@Composable
private fun MapCtrlBtn(icon: androidx.compose.ui.graphics.vector.ImageVector, desc: String, onClick: () -> Unit) {
    val c = AgroTheme.colors
    Surface(onClick = onClick, shape = CircleShape, color = c.surface.copy(alpha = 0.94f), shadowElevation = 2.dp, modifier = Modifier.size(48.dp)) {
        Box(contentAlignment = Alignment.Center) { Icon(icon, contentDescription = desc, tint = c.text, modifier = Modifier.size(20.dp)) }
    }
}

@Composable
private fun MapLegendDot(color: Color, label: String) {
    val c = AgroTheme.colors
    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(4.dp)) {
        Box(modifier = Modifier.size(9.dp).clip(CircleShape).background(color))
        Text(label, fontSize = 11.sp, color = c.text2, fontWeight = FontWeight.Medium)
    }
}
