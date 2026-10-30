package com.x431pro3s.core.common

import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.Dispatchers
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class AppDispatchers @Inject constructor() {
    val io: CoroutineDispatcher = Dispatchers.IO
    val default: CoroutineDispatcher = Dispatchers.Default
    val main: CoroutineDispatcher = Dispatchers.Main
}

object AppLogger {
    private const val TAG = "X431Pro3S"

    fun d(tag: String = TAG, message: String) {
        android.util.Log.d(tag, message)
    }

    fun i(tag: String = TAG, message: String) {
        android.util.Log.i(tag, message)
    }

    fun w(tag: String = TAG, message: String, throwable: Throwable? = null) {
        android.util.Log.w(tag, message, throwable)
    }

    fun e(tag: String = TAG, message: String, throwable: Throwable? = null) {
        android.util.Log.e(tag, message, throwable)
    }
}
