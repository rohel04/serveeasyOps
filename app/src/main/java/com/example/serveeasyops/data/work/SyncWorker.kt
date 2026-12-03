package com.example.serveeasyops.data.work

import android.content.Context
import androidx.hilt.work.HiltWorker
import androidx.work.CoroutineWorker
import androidx.work.WorkerParameters
import com.example.serveeasyops.domain.repository.BookingRepository
import dagger.assisted.Assisted
import dagger.assisted.AssistedInject

@HiltWorker
class SyncWorker @AssistedInject constructor(
    @Assisted context: Context,
    @Assisted params: WorkerParameters,
    private val repository: BookingRepository
) : CoroutineWorker(context, params) {

    override suspend fun doWork(): Result =
        if (repository.syncPending()) Result.success() else Result.retry()
}
