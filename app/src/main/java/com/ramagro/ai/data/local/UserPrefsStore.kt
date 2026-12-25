package com.ramagro.ai.data.local

import kotlinx.coroutines.flow.first
import android.content.Context
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.doublePreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.core.stringSetPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.ramagro.ai.data.model.ThemeMode
import com.ramagro.ai.data.model.UserPrefs
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

private val Context.dataStore by preferencesDataStore(name = "ram_agro_prefs")

class UserPrefsStore(private val context: Context) {
    private object Keys {
        val ONBOARDED = booleanPreferencesKey("onboarded")
        val LANG = stringPreferencesKey("lang")
        val FARMER_NAME = stringPreferencesKey("farmer_name")
        val THEME_MODE = stringPreferencesKey("theme_mode")
        val WEATHER_ALERT = booleanPreferencesKey("weather_alert")
        val DISEASE_ALERT = booleanPreferencesKey("disease_alert")
        val GBIF_ENABLED = booleanPreferencesKey("gbif_enabled")
        val BIGHA_TYPE = stringPreferencesKey("bigha_type")
        val CUSTOM_BIGHA_SQM = doublePreferencesKey("custom_bigha_sqm")
        val FAVORITES = stringSetPreferencesKey("favorites")
        val SAVED_SCHEMES = stringSetPreferencesKey("saved_schemes")
        val POST_LIKES = stringSetPreferencesKey("post_likes")
        val SAVED_LOCATIONS_JSON = stringPreferencesKey("saved_locations_json")
        val BACKEND_URL = stringPreferencesKey("backend_url")
        val NIM_API_KEY = stringPreferencesKey("nim_api_key")
        val LAST_LOCATION = stringPreferencesKey("last_location")
        val NIM_MODEL = stringPreferencesKey("nim_model")
    }

    val prefsFlow: Flow<UserPrefs> = context.dataStore.data.map { p ->
        val themeStr = p[Keys.THEME_MODE] ?: ThemeMode.LIGHT.name
        val theme = runCatching { ThemeMode.valueOf(themeStr) }.getOrDefault(ThemeMode.LIGHT)
        UserPrefs(
            onboarded = p[Keys.ONBOARDED] ?: false,
            lang = p[Keys.LANG] ?: "hi",
            farmerName = p[Keys.FARMER_NAME] ?: "",
            themeMode = theme,
            weatherAlert = p[Keys.WEATHER_ALERT] ?: false,
            diseaseAlert = p[Keys.DISEASE_ALERT] ?: false,
            gbifEnabled = p[Keys.GBIF_ENABLED] ?: false,
            bighaType = p[Keys.BIGHA_TYPE] ?: "pucca",
            customBighaSqm = p[Keys.CUSTOM_BIGHA_SQM] ?: 2529.285,
            favorites = p[Keys.FAVORITES] ?: emptySet(),
            savedSchemes = p[Keys.SAVED_SCHEMES] ?: emptySet(),
            postLikes = p[Keys.POST_LIKES] ?: emptySet(),
            savedLocationsJson = p[Keys.SAVED_LOCATIONS_JSON] ?: "",
            backendUrl = p[Keys.BACKEND_URL] ?: "",
            nimApiKey = p[Keys.NIM_API_KEY] ?: "",
            nimModel = p[Keys.NIM_MODEL] ?: "nvidia/nemotron-nano-12b-v2-vl"
        )
    }

    suspend fun setOnboarded(value: Boolean) {
        context.dataStore.edit { it[Keys.ONBOARDED] = value }
    }

    suspend fun setLang(value: String) {
        context.dataStore.edit { it[Keys.LANG] = value }
    }

    suspend fun setFarmerName(value: String) {
        context.dataStore.edit { it[Keys.FARMER_NAME] = value }
    }

    suspend fun setThemeMode(mode: ThemeMode) {
        context.dataStore.edit { it[Keys.THEME_MODE] = mode.name }
    }

    suspend fun setWeatherAlert(enabled: Boolean) {
        context.dataStore.edit { it[Keys.WEATHER_ALERT] = enabled }
    }

    suspend fun setDiseaseAlert(enabled: Boolean) {
        context.dataStore.edit { it[Keys.DISEASE_ALERT] = enabled }
    }

    suspend fun setGbifEnabled(enabled: Boolean) {
        context.dataStore.edit { it[Keys.GBIF_ENABLED] = enabled }
    }

    suspend fun setBighaConfig(type: String, customSqm: Double) {
        context.dataStore.edit {
            it[Keys.BIGHA_TYPE] = type
            it[Keys.CUSTOM_BIGHA_SQM] = customSqm.coerceIn(500.0, 10000.0)
        }
    }

    suspend fun setSavedLocationsJson(jsonStr: String) {
        context.dataStore.edit { it[Keys.SAVED_LOCATIONS_JSON] = jsonStr }
    }

    suspend fun toggleFavorite(key: String) {
        context.dataStore.edit { p ->
            val current = (p[Keys.FAVORITES] ?: emptySet()).toMutableSet()
            if (!current.add(key)) current.remove(key)
            p[Keys.FAVORITES] = current
        }
    }

    suspend fun toggleSavedScheme(id: String): Boolean {
        var added = false
        context.dataStore.edit { p ->
            val current = (p[Keys.SAVED_SCHEMES] ?: emptySet()).toMutableSet()
            if (current.contains(id)) {
                current.remove(id)
                added = false
            } else {
                current.add(id)
                added = true
            }
            p[Keys.SAVED_SCHEMES] = current
        }
        return added
    }

    suspend fun togglePostLike(id: String) {
        context.dataStore.edit { p ->
            val current = (p[Keys.POST_LIKES] ?: emptySet()).toMutableSet()
            if (!current.add(id)) current.remove(id)
            p[Keys.POST_LIKES] = current
        }
    }

    suspend fun lastLocation(): Triple<Double, Double, String>? {
        val parts = context.dataStore.data.first()[Keys.LAST_LOCATION]?.split("|", limit = 3) ?: return null
        val lat = parts.getOrNull(0)?.toDoubleOrNull() ?: return null
        val lng = parts.getOrNull(1)?.toDoubleOrNull() ?: return null
        return Triple(lat, lng, parts.getOrNull(2).orEmpty())
    }

    suspend fun setLastLocation(lat: Double, lng: Double, name: String) {
        context.dataStore.edit { it[Keys.LAST_LOCATION] = "$lat|$lng|$name" }
    }

    suspend fun saveAdminConfig(backendUrl: String, nimApiKey: String, nimModel: String) {
        context.dataStore.edit { p ->
            p[Keys.BACKEND_URL] = backendUrl.trim().trimEnd('/')
            p[Keys.NIM_API_KEY] = nimApiKey.trim()
            p[Keys.NIM_MODEL] = nimModel.trim().ifBlank { "nvidia/nemotron-nano-12b-v2-vl" }
        }
    }

    suspend fun clearNimKey() {
        context.dataStore.edit { p -> p[Keys.NIM_API_KEY] = "" }
    }
}
