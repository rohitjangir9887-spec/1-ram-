package com.ramagro.ai.data.remote

import com.ramagro.ai.data.local.WeatherCacheDao
import com.ramagro.ai.data.local.WeatherCacheEntity
import com.ramagro.ai.data.model.*
import com.ramagro.ai.util.GeoMath
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.*
import okhttp3.OkHttpClient
import okhttp3.Request
import java.net.URLEncoder
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale
import java.util.TimeZone
import java.util.concurrent.TimeUnit
import kotlin.math.max
import kotlin.math.min
import kotlin.math.roundToInt

data class TileJsonInfo(
    val tileUrlTemplate: String,
    val minZoom: Int,
    val maxZoom: Int,
    val attribution: String
)

class ZeroCostApiService(private val weatherCacheDao: WeatherCacheDao) {

    val httpClient: OkHttpClient = OkHttpClient.Builder()
        .connectTimeout(10, TimeUnit.SECONDS)
        .readTimeout(12, TimeUnit.SECONDS)
        .build()

    private val json = Json { ignoreUnknownKeys = true }
    private val istZone = TimeZone.getTimeZone("Asia/Kolkata")
    private val hiDays = listOf("रवि", "सोम", "मंगल", "बुध", "गुरु", "शुक्र", "शनि")
    private val enDays = listOf("Sun", "Mon", "Tue", "Wed", "Thu", "Fri", "Sat")

    // Simple per-provider backoff timestamps (epoch ms)
    @Volatile private var openMeteoBackoffUntil: Long = 0L
    @Volatile private var metBackoffUntil: Long = 0L

    private fun mapMetSymbol(sym: String): Triple<String, String, String> = when {
        sym.contains("thunder") -> Triple("आँधी-तूफ़ान", "Thunderstorm", "storm")
        sym.contains("rain") || sym.contains("shower") -> Triple("बारिश", "Rain", "rain")
        sym.contains("fog") -> Triple("कोहरा / धुंध", "Foggy", "fog")
        sym.contains("partly") || sym.contains("fair") -> Triple("आंशिक बादल", "Partly Cloudy", "partly")
        sym.contains("cloudy") -> Triple("बादल छाए", "Cloudy", "cloud")
        sym.contains("clear") -> Triple("साफ़ आसमान", "Clear Sky", "sun")
        else -> Triple("जानकारी नहीं", "Unknown", "unknown")
    }

    private fun mapWmoCode(code: Int): Triple<String, String, String> = when {
        code >= 95 -> Triple("आँधी-तूफ़ान", "Thunderstorm", "storm")
        code in 80..94 -> Triple("बौछारें / तेज़ बारिश", "Rain Showers", "rain")
        code in 61..79 -> Triple("बारिश", "Rain", "rain")
        code in 51..60 -> Triple("हल्की बूंदाबांदी", "Drizzle", "rain")
        code in 45..48 -> Triple("कोहरा / धुंध", "Foggy", "fog")
        code == 3 -> Triple("घने बादल", "Overcast", "cloud")
        code in 1..2 -> Triple("आंशिक बादल", "Partly Cloudy", "partly")
        code == 0 -> Triple("साफ़ आसमान", "Clear Sky", "sun")
        else -> Triple("जानकारी नहीं", "Unknown", "unknown")
    }

    private fun dayLabelIst(isoDate: String, lang: String): String = runCatching {
        val sdf = SimpleDateFormat("yyyy-MM-dd", Locale.US).apply { timeZone = istZone }
        val d = sdf.parse(isoDate) ?: return ""
        val cal = Calendar.getInstance(istZone).apply { time = d }
        val idx = cal.get(Calendar.DAY_OF_WEEK) - 1
        if (lang == "en") enDays[idx] else hiDays[idx]
    }.getOrDefault("")

    private fun hourLabelIst(isoLocal: String): String = runCatching {
        // isoLocal format: "yyyy-MM-dd'T'HH:mm" in Asia/Kolkata
        val hh = isoLocal.substringAfter("T").take(2).toInt()
        val suffix = if (hh >= 12) "PM" else "AM"
        val h12 = when {
            hh == 0 -> 12
            hh > 12 -> hh - 12
            else -> hh
        }
        "$h12 $suffix"
    }.getOrDefault(isoLocal.substringAfter("T").take(5))

    private fun parseHttpDateMillis(header: String?): Long {
        if (header.isNullOrBlank()) return 0L
        return runCatching {
            val fmt = SimpleDateFormat("EEE, dd MMM yyyy HH:mm:ss z", Locale.US)
            fmt.parse(header)?.time ?: 0L
        }.getOrDefault(0L)
    }

    private fun nowIsoUtc(): String = SimpleDateFormat("yyyy-MM-dd'T'HH:mm:ss'Z'", Locale.US)
        .apply { timeZone = TimeZone.getTimeZone("UTC") }.format(Date())

    private fun currentIstHourPrefix(): String = SimpleDateFormat("yyyy-MM-dd'T'HH", Locale.US)
        .apply { timeZone = istZone }.format(Date())

    private fun buildModelWarnings(
        daily: List<WeatherDay>,
        temp: Int?,
        windGust: Int?,
        lang: String
    ): List<WeatherWarning> {
        val en = lang == "en"
        val list = mutableListOf<WeatherWarning>()
        val today = daily.firstOrNull()
        val maxT = today?.max ?: temp
        val minT = today?.min ?: temp
        if (maxT != null && maxT >= 40) {
            list.add(
                WeatherWarning(
                    "heatwave", if (en) "Heatwave Risk (Model)" else "लू / अत्यधिक गर्मी जोखिम (मॉडल)",
                    if (en) "Forecast max ${maxT}°C. Avoid midday field work and check crop moisture."
                    else "अनुमानित अधिकतम तापमान ${maxT}°C। दोपहर में खेत कार्य टालें व नमी जाँचें।",
                    "high", false, "Forecast Model"
                )
            )
        }
        if (minT != null && minT <= 3) {
            list.add(
                WeatherWarning(
                    "frost", if (en) "Frost / Cold Stress Risk (Model)" else "पाला / ठंड जोखिम (मॉडल)",
                    if (en) "Forecast min ${minT}°C. Protect tender crops and vegetables."
                    else "अनुमानित न्यूनतम तापमान ${minT}°C। संवेदनशील फ़सलों का पाले से बचाव करें।",
                    "high", false, "Forecast Model"
                )
            )
        }
        if (windGust != null && windGust >= 35) {
            list.add(
                WeatherWarning(
                    "wind", if (en) "Strong Wind Gusts (Model)" else "तेज़ हवा के झोंके (मॉडल)",
                    if (en) "Gusts up to ${windGust} km/h. Avoid spraying and secure light structures."
                    else "झोंके ${windGust} km/h तक। छिड़काव न करें।",
                    "moderate", false, "Forecast Model"
                )
            )
        }
        if (today?.rainMm != null && today.rainMm >= 25.0) {
            list.add(
                WeatherWarning(
                    "rain", if (en) "Heavy Rain Risk (Model)" else "भारी बारिश जोखिम (मॉडल)",
                    if (en) "Estimated ${today.rainMm} mm rainfall today. Ensure field drainage."
                    else "आज अनुमानित ${today.rainMm} mm बारिश। खेत में जल निकासी रखें।",
                    "high", false, "Forecast Model"
                )
            )
        }
        if (today?.icon == "storm") {
            list.add(
                WeatherWarning(
                    "storm", if (en) "Thunderstorm Risk (Model)" else "आँधी-तूफ़ान जोखिम (मॉडल)",
                    if (en) "Model signals thunderstorm activity. Verify official IMD alerts."
                    else "मॉडल में तूफ़ान संकेत। कृपया आधिकारिक IMD चेतावनी अवश्य जाँचें।",
                    "high", false, "Forecast Model"
                )
            )
        }
        return list
    }

    suspend fun fetchWeather(lat: Double, lng: Double, lang: String, forceRefresh: Boolean = false): WeatherData = withContext(Dispatchers.IO) {
        if (!GeoMath.isValidCoordinate(lat, lng)) {
            return@withContext WeatherData(
                status = WeatherLoadStatus.ERROR,
                errorMessage = if (lang == "en") "Invalid coordinates" else "अमान्य निर्देशांक"
            )
        }
        val now = System.currentTimeMillis()
        val cacheKeyOm = "om_%.2f,%.2f,%s".format(Locale.US, lat, lng, lang)
        val cacheKeyMet = "met_%.2f,%.2f,%s".format(Locale.US, lat, lng, lang)
        val cachedOm = runCatching { weatherCacheDao.getCache(cacheKeyOm) }.getOrNull()
        val cachedMet = runCatching { weatherCacheDao.getCache(cacheKeyMet) }.getOrNull()

        // Honour valid cache expiry unless explicitly force-refreshed
        if (!forceRefresh) {
            listOfNotNull(cachedOm, cachedMet)
                .filter { it.expiresAt > now }
                .maxByOrNull { it.updatedAt }
                ?.let { validCache ->
                    runCatching { json.decodeFromString<WeatherData>(validCache.dataJson) }.getOrNull()?.let {
                        val hourNow = currentIstHourPrefix()
                        return@withContext it.copy(
                            isStale = false, live = true,
                            hourly = it.hourly.filter { h -> h.timeIso.take(13) >= hourNow }
                        )
                    }
                }
        }

        // PRIMARY: Open-Meteo (free no-key for eligible non-commercial use; ~10k req/day equivalent)
        if (now >= openMeteoBackoffUntil) {
            runCatching { fetchOpenMeteo(lat, lng, lang, cacheKeyOm) }.onSuccess { return@withContext it }
        }

        // FALLBACK: MET Norway (respects User-Agent, If-Modified-Since, Expires header)
        if (now >= metBackoffUntil) {
            runCatching { fetchMetNorway(lat, lng, lang, cacheKeyMet, cachedMet) }.onSuccess { return@withContext it }
        }

        // Offline / error: return stale cached data with explicit STALE badge — NEVER fabricated numbers!
        val staleCache = listOfNotNull(cachedOm, cachedMet).maxByOrNull { it.updatedAt }
        if (staleCache != null) {
            runCatching { json.decodeFromString<WeatherData>(staleCache.dataJson) }.getOrNull()?.let {
                val nowHour = currentIstHourPrefix()
                return@withContext it.copy(
                    isStale = true, live = false, status = WeatherLoadStatus.READY,
                    sprayOk = null,
                    hourly = it.hourly.filter { h -> h.timeIso.take(13) >= nowHour }.map { h ->
                        h.copy(
                            sprayStatus = "unknown",
                            sprayReason = if (lang == "en") "Old data" else "पुराना डेटा"
                        )
                    }
                )
            }
        }

        WeatherData(
            status = WeatherLoadStatus.ERROR,
            errorMessage = if (lang == "en") {
                "Weather providers unreachable (offline or quota limit). No fabricated data shown."
            } else {
                "मौसम सेवा उपलब्ध नहीं है (ऑफ़लाइन या कोटा सीमा)। कोई नकली डेटा नहीं दिखाया गया।"
            }
        )
    }

    private fun fetchOpenMeteo(lat: Double, lng: Double, lang: String, cacheKey: String): WeatherData {
        val url = "https://api.open-meteo.com/v1/forecast?latitude=%.4f&longitude=%.4f".format(Locale.US, lat, lng) +
            "&current=temperature_2m,relative_humidity_2m,apparent_temperature,precipitation,weather_code,cloud_cover,pressure_msl,wind_speed_10m,wind_direction_10m,wind_gusts_10m" +
            "&hourly=temperature_2m,relative_humidity_2m,precipitation_probability,precipitation,weather_code,cloud_cover,visibility,wind_speed_10m,wind_direction_10m,wind_gusts_10m,uv_index,soil_moisture_0_to_1cm,soil_moisture_3_to_9cm,soil_temperature_0cm" +
            "&daily=weather_code,temperature_2m_max,temperature_2m_min,precipitation_probability_max,precipitation_sum,et0_fao_evapotranspiration,wind_speed_10m_max,uv_index_max,sunrise,sunset" +
            "&timezone=Asia%2FKolkata&forecast_days=7"
        val req = Request.Builder()
            .url(url)
            .header("User-Agent", "RamAgroAI/3.1 (Android; open-meteo non-commercial dev)")
            .build()
        httpClient.newCall(req).execute().use { resp ->
            if (resp.code == 429) {
                openMeteoBackoffUntil = System.currentTimeMillis() + 10 * 60 * 1000L
                error("Open-Meteo rate limited (429)")
            }
            if (!resp.isSuccessful) error("Open-Meteo HTTP ${resp.code}")
            val body = resp.body?.string().orEmpty()
            val root = json.parseToJsonElement(body).jsonObject
            val cur = root["current"]?.jsonObject ?: error("Missing current weather")
            val curTimeIso = cur["time"]?.jsonPrimitive?.contentOrNull.orEmpty()
            val wCode = cur["weather_code"]?.jsonPrimitive?.intOrNull ?: -1
            val (condHi, condEn, _) = mapWmoCode(wCode)

            val hourlyObj = root["hourly"]?.jsonObject
            val hTimes = hourlyObj?.get("time")?.jsonArray.orEmpty().map { it.jsonPrimitive.contentOrNull.orEmpty() }
            val hTemp = hourlyObj?.get("temperature_2m")?.jsonArray.orEmpty()
            val hHum = hourlyObj?.get("relative_humidity_2m")?.jsonArray.orEmpty()
            val hProb = hourlyObj?.get("precipitation_probability")?.jsonArray.orEmpty()
            val hRain = hourlyObj?.get("precipitation")?.jsonArray.orEmpty()
            val hCode = hourlyObj?.get("weather_code")?.jsonArray.orEmpty()
            val hCloud = hourlyObj?.get("cloud_cover")?.jsonArray.orEmpty()
            val hVis = hourlyObj?.get("visibility")?.jsonArray.orEmpty()
            val hWind = hourlyObj?.get("wind_speed_10m")?.jsonArray.orEmpty()
            val hDir = hourlyObj?.get("wind_direction_10m")?.jsonArray.orEmpty()
            val hGust = hourlyObj?.get("wind_gusts_10m")?.jsonArray.orEmpty()
            val hUv = hourlyObj?.get("uv_index")?.jsonArray.orEmpty()
            val hSoil0 = hourlyObj?.get("soil_moisture_0_to_1cm")?.jsonArray.orEmpty()
            val hSoilDeep = hourlyObj?.get("soil_moisture_3_to_9cm")?.jsonArray.orEmpty()
            val hSoilTemp = hourlyObj?.get("soil_temperature_0cm")?.jsonArray.orEmpty()

            // Find index matching CURRENT Asia/Kolkata hour (never midnight index 0!)
            val prefix = currentIstHourPrefix()
            val curHourIdx = hTimes.indexOfFirst { it.startsWith(prefix) }
                .takeIf { it >= 0 }
                ?: hTimes.indexOfFirst { it.startsWith(curTimeIso.take(13)) }.takeIf { it >= 0 }
                ?: error("No forecast for current hour")

            val hourlyList = mutableListOf<WeatherHour>()
            val endIdx = min(hTimes.size, curHourIdx + 48)
            for (i in curHourIdx until endIdx) {
                val tC = (hTemp.getOrNull(i)?.jsonPrimitive?.doubleOrNull ?: continue).roundToInt()
                val hum = hHum.getOrNull(i)?.jsonPrimitive?.doubleOrNull?.roundToInt()
                val prob = hProb.getOrNull(i)?.jsonPrimitive?.doubleOrNull?.roundToInt()
                val rMm = hRain.getOrNull(i)?.jsonPrimitive?.doubleOrNull?.let { ((it * 10).roundToInt() / 10.0) }
                val wSp = hWind.getOrNull(i)?.jsonPrimitive?.doubleOrNull?.roundToInt()
                val wGs = hGust.getOrNull(i)?.jsonPrimitive?.doubleOrNull?.roundToInt()
                val wDr = hDir.getOrNull(i)?.jsonPrimitive?.doubleOrNull?.roundToInt()
                val cld = hCloud.getOrNull(i)?.jsonPrimitive?.doubleOrNull?.roundToInt()
                val uv = hUv.getOrNull(i)?.jsonPrimitive?.doubleOrNull?.let { ((it * 10).roundToInt() / 10.0) }
                val (_, _, hIcon) = mapWmoCode(hCode.getOrNull(i)?.jsonPrimitive?.intOrNull ?: -1)
                val (spStatus, spReason) = GeoMath.evaluateSprayHour(tC, wSp, wGs, prob, rMm, lang)
                hourlyList.add(
                    WeatherHour(
                        timeIso = hTimes[i],
                        hourLabel = hourLabelIst(hTimes[i]),
                        temp = tC,
                        humidity = hum,
                        windKmh = wSp,
                        windGustKmh = wGs,
                        windDirDeg = wDr,
                        rainMm = rMm,
                        rainProb = prob,
                        cloudCover = cld,
                        uvIndex = uv,
                        icon = hIcon,
                        sprayStatus = spStatus,
                        sprayReason = spReason
                    )
                )
            }

            val curProb = hProb.getOrNull(curHourIdx)?.jsonPrimitive?.doubleOrNull?.roundToInt()
            val curVisKm = hVis.getOrNull(curHourIdx)?.jsonPrimitive?.doubleOrNull?.let { ((it / 100.0).roundToInt() / 10.0) }
            val curUv = hUv.getOrNull(curHourIdx)?.jsonPrimitive?.doubleOrNull?.let { ((it * 10).roundToInt() / 10.0) }
            val curSoil0 = hSoil0.getOrNull(curHourIdx)?.jsonPrimitive?.doubleOrNull?.let { (it * 100).roundToInt().coerceIn(0, 100) }
            val curSoilDeep = hSoilDeep.getOrNull(curHourIdx)?.jsonPrimitive?.doubleOrNull?.let { (it * 100).roundToInt().coerceIn(0, 100) }
            val curSoilTemp = hSoilTemp.getOrNull(curHourIdx)?.jsonPrimitive?.doubleOrNull?.let { ((it * 10).roundToInt() / 10.0) }

            val daily = root["daily"]?.jsonObject
            val dTimes = daily?.get("time")?.jsonArray.orEmpty()
            val dCodes = daily?.get("weather_code")?.jsonArray.orEmpty()
            val dMax = daily?.get("temperature_2m_max")?.jsonArray.orEmpty()
            val dMin = daily?.get("temperature_2m_min")?.jsonArray.orEmpty()
            val dProb = daily?.get("precipitation_probability_max")?.jsonArray.orEmpty()
            val dRain = daily?.get("precipitation_sum")?.jsonArray.orEmpty()
            val dEt0 = daily?.get("et0_fao_evapotranspiration")?.jsonArray.orEmpty()
            val dWindMax = daily?.get("wind_speed_10m_max")?.jsonArray.orEmpty()
            val dUvMax = daily?.get("uv_index_max")?.jsonArray.orEmpty()
            val sunriseRaw = daily?.get("sunrise")?.jsonArray?.firstOrNull()?.jsonPrimitive?.contentOrNull.orEmpty()
            val sunsetRaw = daily?.get("sunset")?.jsonArray?.firstOrNull()?.jsonPrimitive?.contentOrNull.orEmpty()

            val forecast = dTimes.take(7).mapIndexed { i, el ->
                val iso = el.jsonPrimitive.contentOrNull.orEmpty()
                val (_, _, dIcon) = mapWmoCode(dCodes.getOrNull(i)?.jsonPrimitive?.intOrNull ?: -1)
                WeatherDay(
                    dateIso = iso,
                    day = dayLabelIst(iso, lang),
                    max = dMax.getOrNull(i)?.jsonPrimitive?.doubleOrNull?.roundToInt(),
                    min = dMin.getOrNull(i)?.jsonPrimitive?.doubleOrNull?.roundToInt(),
                    rainProb = dProb.getOrNull(i)?.jsonPrimitive?.doubleOrNull?.roundToInt(),
                    rainMm = dRain.getOrNull(i)?.jsonPrimitive?.doubleOrNull?.let { ((it * 10).roundToInt() / 10.0) },
                    et0Mm = dEt0.getOrNull(i)?.jsonPrimitive?.doubleOrNull?.let { ((it * 10).roundToInt() / 10.0) },
                    windMaxKmh = dWindMax.getOrNull(i)?.jsonPrimitive?.doubleOrNull?.roundToInt(),
                    uvMax = dUvMax.getOrNull(i)?.jsonPrimitive?.doubleOrNull?.let { ((it * 10).roundToInt() / 10.0) },
                    icon = dIcon
                )
            }

            val curTemp = cur["temperature_2m"]?.jsonPrimitive?.doubleOrNull?.roundToInt()
            val curWind = cur["wind_speed_10m"]?.jsonPrimitive?.doubleOrNull?.roundToInt()
            val curGust = cur["wind_gusts_10m"]?.jsonPrimitive?.doubleOrNull?.roundToInt()
            val curRainMm = cur["precipitation"]?.jsonPrimitive?.doubleOrNull?.let { ((it * 10).roundToInt() / 10.0) }
            val sprayEval = if (curTemp != null) {
                GeoMath.evaluateSprayHour(curTemp, curWind, curGust, curProb, curRainMm, lang).first
            } else "unknown"
            val nowMs = System.currentTimeMillis()
            val expiresMs = nowMs + 30 * 60 * 1000L

            val result = WeatherData(
                status = WeatherLoadStatus.READY,
                temp = curTemp,
                feelsLike = cur["apparent_temperature"]?.jsonPrimitive?.doubleOrNull?.roundToInt(),
                humidity = cur["relative_humidity_2m"]?.jsonPrimitive?.doubleOrNull?.roundToInt(),
                wind = curWind,
                windGust = curGust,
                windDirDeg = cur["wind_direction_10m"]?.jsonPrimitive?.doubleOrNull?.roundToInt(),
                rainMm = curRainMm,
                rainProb = curProb,
                cloudCover = cur["cloud_cover"]?.jsonPrimitive?.doubleOrNull?.roundToInt(),
                visibilityKm = curVisKm,
                uvIndex = curUv,
                pressureHpa = cur["pressure_msl"]?.jsonPrimitive?.doubleOrNull?.roundToInt(),
                et0Mm = forecast.firstOrNull()?.et0Mm,
                soilMoisture = curSoil0,
                soilMoistureDeep = curSoilDeep,
                soilTempC = curSoilTemp,
                condition = if (lang == "en") condEn else condHi,
                maxTemp = forecast.firstOrNull()?.max,
                minTemp = forecast.firstOrNull()?.min,
                sunrise = if ("T" in sunriseRaw) sunriseRaw.substringAfter("T").take(5) else "—",
                sunset = if ("T" in sunsetRaw) sunsetRaw.substringAfter("T").take(5) else "—",
                sprayOk = when (sprayEval) {
                    "suitable" -> true
                    "unknown" -> null
                    else -> false
                },
                hourly = hourlyList,
                forecast = forecast,
                warnings = buildModelWarnings(forecast, curTemp, curGust, lang),
                source = "Open-Meteo",
                attribution = "Weather data by Open-Meteo.com (CC BY 4.0, non-commercial free tier ~10k req/day)",
                fallbackUsed = false,
                updatedAt = nowIsoUtc(),
                updatedAtIst = GeoMath.formatIstTimestamp(nowMs),
                cacheExpiresAtMillis = expiresMs,
                validUntilIst = GeoMath.formatIstTimestamp(expiresMs),
                isStale = false,
                live = true
            )
            // Persist cache asynchronously on IO thread
            runCatching {
                kotlinx.coroutines.runBlocking {
                    weatherCacheDao.putCache(
                        WeatherCacheEntity(cacheKey, json.encodeToString(result), nowMs, expiresMs)
                    )
                }
            }
            return result
        }
    }

    private fun fetchMetNorway(
        lat: Double,
        lng: Double,
        lang: String,
        cacheKey: String,
        prevCache: WeatherCacheEntity?
    ): WeatherData {
        val url = "https://api.met.no/weatherapi/locationforecast/2.0/compact?lat=%.4f&lon=%.4f"
            .format(Locale.US, lat, lng)
        val reqBuilder = Request.Builder()
            .url(url)
            .header("User-Agent", "RamAgroAI/3.1 (Android; contact: rohitjangir9887@gmail.com)")
        if (prevCache != null && prevCache.lastModifiedHeader.isNotBlank()) {
            reqBuilder.header("If-Modified-Since", prevCache.lastModifiedHeader)
        }
        httpClient.newCall(reqBuilder.build()).execute().use { resp ->
            if (resp.code == 304 && prevCache != null) {
                val expiresMs = parseHttpDateMillis(resp.header("Expires")).takeIf { it > System.currentTimeMillis() }
                    ?: (System.currentTimeMillis() + 30 * 60 * 1000L)
                val cachedData = json.decodeFromString<WeatherData>(prevCache.dataJson)
                return cachedData.copy(
                    cacheExpiresAtMillis = expiresMs,
                    validUntilIst = GeoMath.formatIstTimestamp(expiresMs),
                    isStale = false,
                    live = true
                )
            }
            if (resp.code == 429) {
                metBackoffUntil = System.currentTimeMillis() + 15 * 60 * 1000L
                error("MET Norway rate limited")
            }
            if (!resp.isSuccessful) error("MET Norway HTTP ${resp.code}")
            val body = resp.body?.string().orEmpty()
            val root = json.parseToJsonElement(body).jsonObject
            val series = root["properties"]?.jsonObject?.get("timeseries")?.jsonArray ?: error("Empty MET timeseries")
            if (series.isEmpty()) error("Empty MET timeseries")

            // Match closest entry >= now (UTC) rather than blind index 0
            val nowUtcStr = nowIsoUtc()
            val startIdx = series.indexOfFirst {
                (it.jsonObject["time"]?.jsonPrimitive?.contentOrNull ?: "") >= nowUtcStr.take(13)
            }.takeIf { it >= 0 } ?: error("MET data has no current or future entry")

            val curObj = series[startIdx].jsonObject
            val dataObj = curObj["data"]?.jsonObject
            val details = dataObj?.get("instant")?.jsonObject?.get("details")?.jsonObject
            val sym = dataObj?.get("next_1_hours")?.jsonObject?.get("summary")?.jsonObject?.get("symbol_code")?.jsonPrimitive?.contentOrNull
                ?: dataObj?.get("next_6_hours")?.jsonObject?.get("summary")?.jsonObject?.get("symbol_code")?.jsonPrimitive?.contentOrNull
                ?: ""
            val (condHi, condEn, _) = mapMetSymbol(sym)
            val temp = details?.get("air_temperature")?.jsonPrimitive?.doubleOrNull?.roundToInt()
            val hum = details?.get("relative_humidity")?.jsonPrimitive?.doubleOrNull?.roundToInt()
            val windMs = details?.get("wind_speed")?.jsonPrimitive?.doubleOrNull
            val windKmh = windMs?.let { (it * 3.6).roundToInt() }
            val windDir = details?.get("wind_from_direction")?.jsonPrimitive?.doubleOrNull?.roundToInt()
            val pressure = details?.get("air_pressure_at_sea_level")?.jsonPrimitive?.doubleOrNull?.roundToInt()
            val cloud = details?.get("cloud_area_fraction")?.jsonPrimitive?.doubleOrNull?.roundToInt()
            val rainMm = dataObj?.get("next_1_hours")?.jsonObject?.get("details")?.jsonObject
                ?.get("precipitation_amount")?.jsonPrimitive?.doubleOrNull?.let { ((it * 10).roundToInt() / 10.0) }
            // NOTE: MET compact API does NOT return precipitation probability — keep NULL (never fabricate!)
            val rainProb: Int? = null

            val utcFmt = SimpleDateFormat("yyyy-MM-dd'T'HH:mm:ss'Z'", Locale.US).apply { timeZone = TimeZone.getTimeZone("UTC") }
            val istDateFmt = SimpleDateFormat("yyyy-MM-dd", Locale.US).apply { timeZone = istZone }
            val istHourFmt = SimpleDateFormat("yyyy-MM-dd'T'HH:mm", Locale.US).apply { timeZone = istZone }

            val hourlyList = mutableListOf<WeatherHour>()
            val dayMap = linkedMapOf<String, MutableList<JsonObject>>()
            for (i in startIdx until series.size) {
                val item = series[i].jsonObject
                val tRaw = item["time"]?.jsonPrimitive?.contentOrNull ?: continue
                val dObj = runCatching { utcFmt.parse(tRaw) }.getOrNull() ?: continue
                val istDate = istDateFmt.format(dObj)
                dayMap.getOrPut(istDate) { mutableListOf() }.add(item)
                if (hourlyList.size < 36) {
                    val dData = item["data"]?.jsonObject
                    val det = dData?.get("instant")?.jsonObject?.get("details")?.jsonObject
                    val ht = det?.get("air_temperature")?.jsonPrimitive?.doubleOrNull?.roundToInt() ?: continue
                    val hh = det.get("relative_humidity")?.jsonPrimitive?.doubleOrNull?.roundToInt()
                    val hw = det.get("wind_speed")?.jsonPrimitive?.doubleOrNull?.let { (it * 3.6).roundToInt() }
                    val hd = det.get("wind_from_direction")?.jsonPrimitive?.doubleOrNull?.roundToInt()
                    val hc = det.get("cloud_area_fraction")?.jsonPrimitive?.doubleOrNull?.roundToInt()
                    val hRain = dData?.get("next_1_hours")?.jsonObject?.get("details")?.jsonObject
                        ?.get("precipitation_amount")?.jsonPrimitive?.doubleOrNull?.let { ((it * 10).roundToInt() / 10.0) }
                    val hSym = dData?.get("next_1_hours")?.jsonObject?.get("summary")?.jsonObject
                        ?.get("symbol_code")?.jsonPrimitive?.contentOrNull ?: ""
                    val (_, _, hIcon) = mapMetSymbol(hSym)
                    val istIso = istHourFmt.format(dObj)
                    val (spStatus, spReason) = GeoMath.evaluateSprayHour(ht, hw, null, null, hRain, lang)
                    hourlyList.add(
                        WeatherHour(
                            timeIso = istIso,
                            hourLabel = hourLabelIst(istIso),
                            temp = ht, humidity = hh, windKmh = hw, windGustKmh = null,
                            windDirDeg = hd, rainMm = hRain, rainProb = null, cloudCover = hc,
                            uvIndex = null, icon = hIcon, sprayStatus = spStatus, sprayReason = spReason
                        )
                    )
                }
            }

            val forecast = dayMap.entries.take(7).map { (iso, items) ->
                val temps = items.mapNotNull {
                    it["data"]?.jsonObject?.get("instant")?.jsonObject?.get("details")?.jsonObject
                        ?.get("air_temperature")?.jsonPrimitive?.doubleOrNull
                }
                val winds = items.mapNotNull {
                    it["data"]?.jsonObject?.get("instant")?.jsonObject?.get("details")?.jsonObject
                        ?.get("wind_speed")?.jsonPrimitive?.doubleOrNull?.times(3.6)
                }
                // next_1_hours only (no double counting); any gap means the daily total is unknown
                val rainParts = items.map {
                    it["data"]?.jsonObject?.get("next_1_hours")?.jsonObject?.get("details")?.jsonObject
                        ?.get("precipitation_amount")?.jsonPrimitive?.doubleOrNull
                }
                val rainSum = if (rainParts.any { it == null }) null else rainParts.filterNotNull().sum()
                val mid = items[items.size / 2]["data"]?.jsonObject
                val dSym = mid?.get("next_6_hours")?.jsonObject?.get("summary")?.jsonObject
                    ?.get("symbol_code")?.jsonPrimitive?.contentOrNull ?: ""
                val (_, _, dIcon) = mapMetSymbol(dSym)
                WeatherDay(
                    dateIso = iso,
                    day = dayLabelIst(iso, lang),
                    max = temps.maxOrNull()?.roundToInt(),
                    min = temps.minOrNull()?.roundToInt(),
                    rainProb = null, // Honest: not provided by MET compact
                    rainMm = rainSum?.let { (it * 10).roundToInt() / 10.0 },
                    et0Mm = null,
                    windMaxKmh = winds.maxOrNull()?.roundToInt(),
                    uvMax = null,
                    icon = dIcon
                )
            }

            val nowMs = System.currentTimeMillis()
            val expiresMs = parseHttpDateMillis(resp.header("Expires")).takeIf { it > nowMs }
                ?: (nowMs + 45 * 60 * 1000L)
            val lastMod = resp.header("Last-Modified").orEmpty()
            val sprayEval = if (temp != null) {
                GeoMath.evaluateSprayHour(temp, windKmh, null, null, rainMm, lang).first
            } else "unknown"

            val result = WeatherData(
                status = WeatherLoadStatus.READY,
                temp = temp,
                feelsLike = null,
                humidity = hum,
                wind = windKmh,
                windGust = null,
                windDirDeg = windDir,
                rainMm = rainMm,
                rainProb = rainProb,
                cloudCover = cloud,
                visibilityKm = null,
                uvIndex = null,
                pressureHpa = pressure,
                et0Mm = null,
                soilMoisture = null,
                soilMoistureDeep = null,
                soilTempC = null,
                condition = if (lang == "en") condEn else condHi,
                maxTemp = forecast.firstOrNull()?.max,
                minTemp = forecast.firstOrNull()?.min,
                sunrise = "—",
                sunset = "—",
                sprayOk = when (sprayEval) {
                    "suitable" -> true
                    "unknown" -> null
                    else -> false
                },
                hourly = hourlyList,
                forecast = forecast,
                warnings = buildModelWarnings(forecast, temp, null, lang),
                source = "MET Norway (Fallback)",
                attribution = "Data from MET Norway (api.met.no, NLOD 2.0 / CC BY 4.0). Rain probability unavailable in compact endpoint.",
                fallbackUsed = true,
                updatedAt = nowIsoUtc(),
                updatedAtIst = GeoMath.formatIstTimestamp(nowMs),
                cacheExpiresAtMillis = expiresMs,
                validUntilIst = GeoMath.formatIstTimestamp(expiresMs),
                isStale = false,
                live = true
            )
            runCatching {
                kotlinx.coroutines.runBlocking {
                    weatherCacheDao.putCache(
                        WeatherCacheEntity(cacheKey, json.encodeToString(result), nowMs, expiresMs, lastMod)
                    )
                }
            }
            return result
        }
    }

    suspend fun fetchMapterhornTileJson(terrain: Boolean = false): TileJsonInfo? = withContext(Dispatchers.IO) {
        val url = if (terrain) "https://tiles.mapterhorn.com/tilejson.json"
                  else "https://tiles.mapterhorn.com/imagery/tilejson.json"
        runCatching {
            val req = Request.Builder()
                .url(url)
                .header("User-Agent", "RamAgroAI/3.1 (Android)")
                .build()
            httpClient.newCall(req).execute().use { resp ->
                if (!resp.isSuccessful) return@use null
                val root = json.parseToJsonElement(resp.body?.string().orEmpty()).jsonObject
                val tilesArr = root["tiles"]?.jsonArray ?: return@use null
                val template = tilesArr.firstOrNull()?.jsonPrimitive?.contentOrNull ?: return@use null
                val minZ = root["minzoom"]?.jsonPrimitive?.intOrNull ?: 0
                val maxZ = root["maxzoom"]?.jsonPrimitive?.intOrNull ?: 15
                val attr = root["attribution"]?.jsonPrimitive?.contentOrNull ?: "Mapterhorn"
                TileJsonInfo(template, minZ, maxZ, attr)
            }
        }.getOrNull()
    }

    suspend fun reverseGeocode(lat: Double, lng: Double, lang: String): String? = withContext(Dispatchers.IO) {
        runCatching {
            val accept = if (lang == "en") "en" else "hi"
            val url = "https://nominatim.openstreetmap.org/reverse?format=json&lat=$lat&lon=$lng&accept-language=$accept"
            val req = Request.Builder()
                .url(url)
                .header("User-Agent", "RamAgroAI/3.1 (Android; contact: rohitjangir9887@gmail.com)")
                .build()
            httpClient.newCall(req).execute().use { resp ->
                if (!resp.isSuccessful) return@withContext null
                val a = json.parseToJsonElement(resp.body?.string().orEmpty()).jsonObject["address"]?.jsonObject ?: return@withContext null
                val village = a["village"]?.jsonPrimitive?.contentOrNull
                    ?: a["suburb"]?.jsonPrimitive?.contentOrNull
                    ?: a["town"]?.jsonPrimitive?.contentOrNull
                    ?: a["city_district"]?.jsonPrimitive?.contentOrNull
                    ?: a["city"]?.jsonPrimitive?.contentOrNull
                val district = a["county"]?.jsonPrimitive?.contentOrNull
                    ?: a["state_district"]?.jsonPrimitive?.contentOrNull
                    ?: a["state"]?.jsonPrimitive?.contentOrNull
                when {
                    village != null && district != null -> "$village, $district"
                    else -> village ?: district
                }
            }
        }.getOrNull()
    }

    suspend fun searchLocation(query: String): Pair<String, Pair<Double, Double>>? = withContext(Dispatchers.IO) {
        runCatching {
            val encoded = URLEncoder.encode(query.trim(), "UTF-8")
            val url = "https://nominatim.openstreetmap.org/search?format=json&limit=1&q=$encoded"
            val req = Request.Builder()
                .url(url)
                .header("User-Agent", "RamAgroAI/3.1 (Android; contact: rohitjangir9887@gmail.com)")
                .build()
            httpClient.newCall(req).execute().use { resp ->
                if (!resp.isSuccessful) return@withContext null
                val arr = json.parseToJsonElement(resp.body?.string().orEmpty()).jsonArray
                val item = arr.firstOrNull()?.jsonObject ?: return@withContext null
                val lat = item["lat"]?.jsonPrimitive?.contentOrNull?.toDoubleOrNull() ?: return@withContext null
                val lng = item["lon"]?.jsonPrimitive?.contentOrNull?.toDoubleOrNull() ?: return@withContext null
                val disp = item["display_name"]?.jsonPrimitive?.contentOrNull
                    ?.split(",")?.take(2)?.joinToString(",")?.trim()
                    ?: query
                disp to (lat to lng)
            }
        }.getOrNull()
    }

    suspend fun fetchRainViewerTileTemplate(): String? = withContext(Dispatchers.IO) {
        runCatching {
            val req = Request.Builder().url("https://api.rainviewer.com/public/weather-maps.json").build()
            httpClient.newCall(req).execute().use { resp ->
                if (!resp.isSuccessful) return@withContext null
                val root = json.parseToJsonElement(resp.body?.string().orEmpty()).jsonObject
                val host = root["host"]?.jsonPrimitive?.contentOrNull ?: return@withContext null
                val past = root["radar"]?.jsonObject?.get("past")?.jsonArray ?: return@withContext null
                val path = past.lastOrNull()?.jsonObject?.get("path")?.jsonPrimitive?.contentOrNull ?: return@withContext null
                "$host$path/256/{z}/{x}/{y}/2/1_1.png"
            }
        }.getOrNull()
    }

    suspend fun fetchNasaPowerHistory(lat: Double, lng: Double): NasaRainResult? = withContext(Dispatchers.IO) {
        runCatching {
            val endCal = Calendar.getInstance().apply { add(Calendar.DAY_OF_YEAR, -4) }
            val startCal = Calendar.getInstance().apply { time = endCal.time; add(Calendar.DAY_OF_YEAR, -14) }
            val fmt = SimpleDateFormat("yyyyMMdd", Locale.US)
            val startStr = fmt.format(startCal.time)
            val endStr = fmt.format(endCal.time)
            val url = "https://power.larc.nasa.gov/api/temporal/daily/point?parameters=PRECTOTCORR,T2M_MAX,T2M_MIN,ALLSKY_SFC_SW_DWN&community=AG" +
                "&longitude=%.3f&latitude=%.3f&start=%s&end=%s&format=JSON".format(Locale.US, lng, lat, startStr, endStr)
            val req = Request.Builder().url(url).build()
            httpClient.newCall(req).execute().use { resp ->
                if (!resp.isSuccessful) return@withContext null
                val params = json.parseToJsonElement(resp.body?.string().orEmpty()).jsonObject["properties"]
                    ?.jsonObject?.get("parameter")?.jsonObject ?: return@withContext null
                fun validVals(key: String) = params[key]?.jsonObject?.values
                    ?.mapNotNull { it.jsonPrimitive.doubleOrNull }
                    ?.filter { it > -90 } ?: emptyList()
                val rainVals = validVals("PRECTOTCORR")
                val solarVals = validVals("ALLSKY_SFC_SW_DWN")
                val tMaxVals = validVals("T2M_MAX")
                val tMinVals = validVals("T2M_MIN")
                val totalRain = rainVals.sumOf { max(0.0, it) }
                NasaRainResult(
                    days = rainVals.size,
                    startDate = startStr,
                    endDate = endStr,
                    totalRainMm = ((totalRain * 10).roundToInt() / 10.0),
                    avgRainMm = if (rainVals.isNotEmpty()) ((totalRain / rainVals.size * 100).roundToInt() / 100.0) else 0.0,
                    avgSolarMj = if (solarVals.isNotEmpty()) ((solarVals.average() * 10).roundToInt() / 10.0) else null,
                    avgTempMax = if (tMaxVals.isNotEmpty()) ((tMaxVals.average() * 10).roundToInt() / 10.0) else null,
                    avgTempMin = if (tMinVals.isNotEmpty()) ((tMinVals.average() * 10).roundToInt() / 10.0) else null,
                    source = "NASA POWER Historical AG (not live forecast)"
                )
            }
        }.getOrNull()
    }

    /** Attempts ISRIC SoilGrids REST query honestly; returns null when suspended/unreachable (use WMS viewer link). */
    suspend fun fetchSoilGridsEstimate(lat: Double, lng: Double): SoilGridsResult? = withContext(Dispatchers.IO) {
        runCatching {
            val url = "https://rest.isric.org/soilgrids/v2.0/properties/query?lon=%.4f&lat=%.4f&property=phh2o&property=soc&property=clay&property=silt&property=sand&depth=0-5cm&value=mean"
                .format(Locale.US, lng, lat)
            val req = Request.Builder().url(url).build()
            httpClient.newCall(req).execute().use { resp ->
                if (!resp.isSuccessful) return@withContext null
                val layers = json.parseToJsonElement(resp.body?.string().orEmpty()).jsonObject["properties"]
                    ?.jsonObject?.get("layers")?.jsonArray ?: return@withContext null
                fun pick(name: String): Double? {
                    val l = layers.firstOrNull { it.jsonObject["name"]?.jsonPrimitive?.contentOrNull == name }?.jsonObject
                        ?: return null
                    val mean = l["depths"]?.jsonArray?.firstOrNull()?.jsonObject?.get("values")?.jsonObject
                        ?.get("mean")?.jsonPrimitive?.doubleOrNull ?: return null
                    val factor = l["unit_measure"]?.jsonObject?.get("d_factor")?.jsonPrimitive?.doubleOrNull ?: 1.0
                    return ((mean / factor) * 10).roundToInt() / 10.0
                }
                SoilGridsResult(
                    ph = pick("phh2o"),
                    soc = pick("soc"),
                    clay = pick("clay"),
                    silt = pick("silt"),
                    sand = pick("sand"),
                    depthLabel = "0–5 cm",
                    source = "ISRIC SoilGrids 250m coarse model estimate (NOT a lab soil test)"
                )
            }
        }.getOrNull()
    }

    /** Optional GBIF species occurrence search (disabled by default — NEVER labeled confirmed agricultural outbreak). */
    suspend fun fetchGbifOccurrences(lat: Double, lng: Double): List<PestRadarReport> = withContext(Dispatchers.IO) {
        runCatching {
            val url = "https://api.gbif.org/v1/occurrence/search?decimalLatitude=%.2f,%.2f&decimalLongitude=%.2f,%.2f&limit=5&hasCoordinate=true"
                .format(Locale.US, lat - 0.5, lat + 0.5, lng - 0.5, lng + 0.5)
            val req = Request.Builder().url(url).header("User-Agent", "RamAgroAI/3.1 (Android)").build()
            httpClient.newCall(req).execute().use { resp ->
                if (!resp.isSuccessful) return@withContext emptyList()
                val results = json.parseToJsonElement(resp.body?.string().orEmpty()).jsonObject["results"]?.jsonArray ?: return@withContext emptyList()
                results.mapNotNull { el ->
                    val o = el.jsonObject
                    val key = o["key"]?.jsonPrimitive?.contentOrNull ?: return@mapNotNull null
                    val species = o["species"]?.jsonPrimitive?.contentOrNull ?: o["scientificName"]?.jsonPrimitive?.contentOrNull ?: return@mapNotNull null
                    val oLat = o["decimalLatitude"]?.jsonPrimitive?.doubleOrNull ?: return@mapNotNull null
                    val oLng = o["decimalLongitude"]?.jsonPrimitive?.doubleOrNull ?: return@mapNotNull null
                    val (fLat, fLng) = GeoMath.fuzzCoordinateForPrivacy(oLat, oLng)
                    val evDate = o["eventDate"]?.jsonPrimitive?.contentOrNull?.take(10) ?: "अज्ञात"
                    val state = o["stateProvince"]?.jsonPrimitive?.contentOrNull ?: "India"
                    PestRadarReport(
                        id = "gbif_$key",
                        category = PestReportCategory.UNVERIFIED_FARMER,
                        crop = "प्रजाति अवलोकन (Species)",
                        pestOrDisease = species,
                        symptoms = "GBIF जैव-विविधता प्रजाति रिकॉर्ड — यह पुष्ट कृषि प्रकोप नहीं है।",
                        cropStage = "—",
                        severity = "low",
                        observationDate = evDate,
                        lastUpdatedDate = evDate,
                        locationLabel = state,
                        approxLat = fLat,
                        approxLng = fLng,
                        source = "GBIF Occurrence API (CC license)",
                        sourceUrl = "https://www.gbif.org/occurrence/$key",
                        verificationNote = "Species occurrence only — NOT confirmed agricultural outbreak"
                    )
                }
            }
        }.getOrDefault(emptyList())
    }

    suspend fun checkBackendHealth(baseUrl: String): Boolean = withContext(Dispatchers.IO) {
        val clean = baseUrl.trim().trimEnd('/')
        if (clean.isBlank()) return@withContext false
        runCatching {
            val req = Request.Builder().url("$clean/api/health").build()
            httpClient.newCall(req).execute().use { it.isSuccessful }
        }.getOrDefault(false)
    }
}
