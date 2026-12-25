package com.ramagro.ai.util

import android.app.job.JobInfo
import android.app.job.JobParameters
import android.app.job.JobScheduler
import android.app.job.JobService
import android.content.ComponentName
import android.content.Context
import com.ramagro.ai.data.local.RamAgroDatabase
import com.ramagro.ai.data.local.UserPrefsStore
import com.ramagro.ai.data.model.WeatherLoadStatus
import com.ramagro.ai.data.remote.ZeroCostApiService
import com.ramagro.ai.data.repository.AgriRepository
import kotlinx.coroutines.*
import kotlinx.coroutines.flow.first

/** Checks the saved location about every 6 hours; Android may delay it. */
class WeatherAlertJob : JobService() {
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
    private var work: Job? = null

    override fun onStartJob(params: JobParameters): Boolean {
        work = scope.launch {
            var retry = false
            try {
                check(applicationContext)
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                retry = true
            }
            jobFinished(params, retry)
        }
        return true
    }

    override fun onStopJob(params: JobParameters): Boolean {
        work?.cancel()
        return true
    }

    private suspend fun check(context: Context) {
        val store = UserPrefsStore(context)
        val prefs = store.prefsFlow.first()
        if (!prefs.weatherAlert) return
        val place = store.lastLocation() ?: return
        val db = RamAgroDatabase.getInstance(context)
        val api = ZeroCostApiService(db.weatherCacheDao())
        val result = api.fetchWeather(place.first, place.second, prefs.lang)
        if (result.status != WeatherLoadStatus.READY || result.isStale) return
        val repo = AgriRepository(db, store, api)
        val today = GeoMath.todayIstDate()
        result.warnings.filter { it.severity == "high" }.forEach { w ->
            val key = "wx_${w.id}_$today"
            val title = "${w.title} - ${place.third}"
            if (repo.insertDedupedNotification("weather", title, w.detail, key)) {
                AlertNotifier.showLocalAlert(context, key.hashCode(), title, w.detail)
            }
        }
    }

    companion object {
        private const val JOB_ID = 4101

        fun schedule(context: Context) {
            val scheduler = context.getSystemService(Context.JOB_SCHEDULER_SERVICE) as JobScheduler
            if (scheduler.allPendingJobs.any { it.id == JOB_ID }) return
            val job = JobInfo.Builder(JOB_ID, ComponentName(context, WeatherAlertJob::class.java))
                .setRequiredNetworkType(JobInfo.NETWORK_TYPE_ANY)
                .setPeriodic(6 * 60 * 60 * 1000L)
                .setPersisted(true)
                .build()
            scheduler.schedule(job)
        }
    }
}
