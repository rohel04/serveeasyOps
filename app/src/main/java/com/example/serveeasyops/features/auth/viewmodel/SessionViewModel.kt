package com.example.serveeasyops.features.auth.viewmodel

import androidx.lifecycle.ViewModel
import com.example.serveeasyops.data.local.SessionStore
import com.example.serveeasyops.data.model.Session
import com.example.serveeasyops.domain.repository.AuthRepository
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.StateFlow
import javax.inject.Inject

@HiltViewModel
class SessionViewModel @Inject constructor(
    store: SessionStore,
    private val auth: AuthRepository
) : ViewModel() {

    val session: StateFlow<Session?> = store.session

    fun logout() = auth.logout()
}
