package com.example.serveeasyops.data.repository

import com.example.serveeasyops.core.analytics.Analytics
import kotlinx.coroutines.CancellationException
import retrofit2.HttpException
import java.io.IOException

class RoleNotAllowedException : Exception("Only admin or staff can sign in")

fun Throwable.toUserMessage(): String = when (this) {
    is RoleNotAllowedException -> message ?: "Not allowed"
    is HttpException -> when (code()) {
        400 -> "Invalid request"
        401 -> "Invalid credentials or session expired"
        403 -> "You are not allowed to do this"
        404 -> "Not found"
        409 -> "Conflict with the server state"
        else -> "Server error ${code()}"
    }

    is IOException -> "No internet connection"
    else -> "Unknown error"
}

suspend fun <T> safeCall(analytics: Analytics, block: suspend () -> T): Result<T> = try {
    Result.success(block())
} catch (e: CancellationException) {
    throw e
} catch (e: Exception) {
    analytics.recordError(e)
    Result.failure(Exception(e.toUserMessage()))
}
