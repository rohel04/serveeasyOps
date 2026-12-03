package com.example.serveeasyops.data.remote

import com.example.serveeasyops.data.local.SessionStore
import okhttp3.Interceptor
import okhttp3.Response
import javax.inject.Inject

class AuthInterceptor @Inject constructor(private val store: SessionStore) : Interceptor {
    override fun intercept(chain: Interceptor.Chain): Response {
        val builder = chain.request().newBuilder().header("Accept", "application/json")
        store.token?.let { builder.header("Authorization", "Bearer $it") }
        val response = chain.proceed(builder.build())
        val isLogin = chain.request().url.encodedPath.endsWith("auth/login")
        if (response.code == 401 && !isLogin) store.clear()
        return response
    }
}
