package com.example.serveeasyops

import android.app.Application
import android.os.Handler
import android.os.Looper
import android.os.StrictMode
import androidx.hilt.work.HiltWorkerFactory
import androidx.work.Configuration
import com.example.serveeasyops.core.flutter.CatalogueBridge
import com.example.serveeasyops.core.notification.Notifier
import com.example.serveeasyops.data.repository.LiveSync
import dagger.hilt.android.HiltAndroidApp
import javax.inject.Inject

@HiltAndroidApp
class ServeEasyOpsApp : Application(), Configuration.Provider {

    @Inject lateinit var workerFactory: HiltWorkerFactory
    @Inject lateinit var notifier: Notifier
    @Inject lateinit var liveSync: LiveSync
    @Inject lateinit var catalogueBridge: CatalogueBridge

    override val workManagerConfiguration: Configuration
        get() = Configuration.Builder().setWorkerFactory(workerFactory).build()

    override fun onCreate() {
        super.onCreate()
        if (BuildConfig.DEBUG) enableStrictMode()
        notifier.createChannels()
        liveSync.start()
        Handler(Looper.getMainLooper()).post { catalogueBridge.warmUp() }
    }

    private fun enableStrictMode() {
        StrictMode.setThreadPolicy(
            StrictMode.ThreadPolicy.Builder().detectAll().penaltyLog().build()
        )
        StrictMode.setVmPolicy(StrictMode.VmPolicy.Builder().detectAll().penaltyLog().build())
    }
}
