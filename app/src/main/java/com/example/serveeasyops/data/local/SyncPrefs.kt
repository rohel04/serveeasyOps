package com.example.serveeasyops.data.local

import android.content.Context
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.longPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import javax.inject.Inject
import javax.inject.Singleton

interface SyncPrefs {
    val lastSynced: Flow<Long?>
    suspend fun markSynced()
}

private val Context.dataStore by preferencesDataStore(name = "sync_prefs")

@Singleton
class DataStoreSyncPrefs @Inject constructor(
    @ApplicationContext private val context: Context
) : SyncPrefs {
    private val lastSyncedKey = longPreferencesKey("last_synced")

    override val lastSynced: Flow<Long?> = context.dataStore.data.map { it[lastSyncedKey] }

    override suspend fun markSynced() {
        context.dataStore.edit { it[lastSyncedKey] = System.currentTimeMillis() }
    }
}
