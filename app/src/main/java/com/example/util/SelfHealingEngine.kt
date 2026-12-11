package com.example.util

import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineExceptionHandler
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.retryWhen
import kotlin.math.min

/**
 * Self-healing engine that automatically recovers from transient network drops,
 * stream errors, or invalid input payloads without crashing or exposing internal data.
 */
object SelfHealingEngine {
    val safeExceptionHandler = CoroutineExceptionHandler { _, throwable ->
        if (throwable is CancellationException) throw throwable
        // Intentionally silent in logs to avoid leaking operational details
    }

    fun <T> Flow<T>.autoRecoverStream(
        onTransientFailure: (Throwable) -> Unit = {}
    ): Flow<T> = retryWhen { cause, attempt ->
        if (cause is CancellationException) {
            false
        } else {
            onTransientFailure(cause)
            val delayMs = min(30_000L, 1_500L shl attempt.toInt().coerceAtMost(4))
            delay(delayMs)
            true
        }
    }

    fun sanitizePhone(raw: String): String =
        raw.filter { it.isDigit() || it == '+' }.take(20)

    fun sanitizePinCode(raw: String): String =
        raw.filter { it.isDigit() }.take(12)

    fun sanitizeIsoDate(raw: String, fallback: String): String {
        val trimmed = raw.trim().take(20)
        return if (Regex("^\\d{4}-\\d{2}-\\d{2}$").matches(trimmed)) trimmed else fallback
    }
}
