package com.example.serveeasyops.core.flutter

import android.content.Context
import com.example.serveeasyops.BuildConfig
import com.example.serveeasyops.core.analytics.Analytics
import com.example.serveeasyops.core.network.ConnectivityObserver
import com.example.serveeasyops.data.local.SessionStore
import com.example.serveeasyops.domain.repository.BookingRepository
import dagger.hilt.android.qualifiers.ApplicationContext
import io.flutter.embedding.android.FlutterActivity
import io.flutter.embedding.engine.FlutterEngine
import io.flutter.embedding.engine.FlutterEngineCache
import io.flutter.embedding.engine.dart.DartExecutor
import io.flutter.plugin.common.EventChannel
import io.flutter.plugin.common.MethodChannel
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.launch
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class CatalogueBridge @Inject constructor(
    @ApplicationContext private val context: Context,
    private val store: SessionStore,
    private val repository: BookingRepository,
    private val connectivity: ConnectivityObserver,
    private val analytics: Analytics
) {
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Main)
    private var statusJob: Job? = null

    private val _serviceSaved = MutableSharedFlow<Unit>(extraBufferCapacity = 1)
    val serviceSaved: SharedFlow<Unit> = _serviceSaved.asSharedFlow()

    fun warmUp() {
        if (FlutterEngineCache.getInstance().contains(ENGINE_ID)) return
        val engine = FlutterEngine(context)
        val messenger = engine.dartExecutor.binaryMessenger

        MethodChannel(messenger, METHOD_CHANNEL).setMethodCallHandler { call, result ->
            when (call.method) {
                "getToken" -> result.success(store.token.orEmpty())
                "getBaseUrl" -> result.success(BuildConfig.BASE_URL)
                "serviceSaved" -> {
                    analytics.log("service_saved")
                    _serviceSaved.tryEmit(Unit)
                    result.success(null)
                }

                else -> result.notImplemented()
            }
        }

        EventChannel(messenger, EVENT_CHANNEL).setStreamHandler(object : EventChannel.StreamHandler {
            override fun onListen(arguments: Any?, events: EventChannel.EventSink) {
                statusJob = scope.launch {
                    combine(connectivity.online, repository.observePendingCount()) { online, pending ->
                        mapOf("online" to online, "pendingBookings" to pending)
                    }.collect { events.success(it) }
                }
            }

            override fun onCancel(arguments: Any?) {
                statusJob?.cancel()
            }
        })

        engine.dartExecutor.executeDartEntrypoint(DartExecutor.DartEntrypoint.createDefault())
        FlutterEngineCache.getInstance().put(ENGINE_ID, engine)
    }

    fun open(context: Context) {
        warmUp()
        context.startActivity(FlutterActivity.withCachedEngine(ENGINE_ID).build(context))
    }

    private companion object {
        const val ENGINE_ID = "catalogue_engine"
        const val METHOD_CHANNEL = "serveeasy/native"
        const val EVENT_CHANNEL = "serveeasy/status"
    }
}
