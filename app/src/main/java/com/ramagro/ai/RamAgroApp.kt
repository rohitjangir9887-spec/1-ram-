package com.ramagro.ai

import android.app.Application
import com.ramagro.ai.data.local.RamAgroDatabase
import com.ramagro.ai.data.local.UserPrefsStore
import com.ramagro.ai.data.remote.ZeroCostApiService
import com.ramagro.ai.data.repository.AgriRepository

class RamAgroApp : Application() {
    lateinit var repository: AgriRepository
        private set

    override fun onCreate() {
        super.onCreate()
        val db = RamAgroDatabase.getInstance(this)
        val prefs = UserPrefsStore(this)
        val api = ZeroCostApiService(db.weatherCacheDao())
        repository = AgriRepository(db, prefs, api)
    }
}
