package com.ams.attendance.core.common

/**
 * Standard asynchronous UI state wrapper for every screen.
 */
sealed interface UiState<out T> {
    data object Loading : UiState<Nothing>
    data class Success<out T>(val data: T) : UiState<T>
    data class Empty(val message: String) : UiState<Nothing>
    data class Error(val message: String, val cause: Throwable? = null) : UiState<Nothing>
}

/**
 * Lightweight user-facing error mapper so screens never show raw stack traces or technical jargon.
 */
fun Throwable.toFriendlyMessage(fallback: String = "Something went wrong. Please try again."): String {
    val msg = message?.trim().orEmpty()
    return if (msg.isNotEmpty() && !msg.contains("Exception") && msg.length < 180) {
        msg
    } else {
        fallback
    }
}
