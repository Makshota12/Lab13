package com.example.lab13.data.util

import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow

object ConnectionManager {
    private val listeners = mutableListOf<ConnectionCallback>()
    private var isConnected = true

    fun registerCallback(callback: ConnectionCallback) {
        listeners.add(callback)
        if (isConnected) callback.onConnected() else callback.onDisconnected()
    }

    fun unregisterCallback(callback: ConnectionCallback) {
        listeners.remove(callback)
    }

    // Simulation method
    fun setConnection(connected: Boolean) {
        isConnected = connected
        listeners.forEach {
            if (connected) it.onConnected() else it.onDisconnected()
        }
    }
}

interface ConnectionCallback {
    fun onConnected()
    fun onDisconnected()
    fun onError(error: String)
}
