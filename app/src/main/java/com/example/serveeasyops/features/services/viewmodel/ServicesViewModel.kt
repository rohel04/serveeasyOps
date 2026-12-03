package com.example.serveeasyops.features.services.viewmodel

import android.content.Context
import androidx.lifecycle.ViewModel
import com.example.serveeasyops.core.flutter.CatalogueBridge
import dagger.hilt.android.lifecycle.HiltViewModel
import javax.inject.Inject

@HiltViewModel
class ServicesViewModel @Inject constructor(
    private val bridge: CatalogueBridge
) : ViewModel() {

    fun openCatalogue(context: Context) = bridge.open(context)
}
