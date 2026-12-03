package com.example.serveeasyops.core.analytics

import android.content.Context
import android.os.Bundle
import com.google.firebase.FirebaseApp
import com.google.firebase.analytics.FirebaseAnalytics
import com.google.firebase.crashlytics.FirebaseCrashlytics
import dagger.hilt.android.qualifiers.ApplicationContext
import javax.inject.Inject
import javax.inject.Singleton

interface Analytics {
    fun log(event: String, params: Map<String, String> = emptyMap())
    fun recordError(error: Throwable)
}

@Singleton
class FirebaseReporter @Inject constructor(
    @ApplicationContext private val context: Context
) : Analytics {

    private val ready: Boolean
        get() = FirebaseApp.getApps(context).isNotEmpty()

    override fun log(event: String, params: Map<String, String>) {
        if (!ready) return
        val bundle = Bundle()
        params.forEach { (key, value) -> bundle.putString(key, value) }
        FirebaseAnalytics.getInstance(context).logEvent(event, bundle)
    }

    override fun recordError(error: Throwable) {
        if (!ready) return
        FirebaseCrashlytics.getInstance().recordException(error)
    }
}
