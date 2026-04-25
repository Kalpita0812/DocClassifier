package com.example.hybridfl.utils

import android.app.ActivityManager
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.os.BatteryManager

object ResourceMonitor {

    data class ResourceState(
        val batteryPercentage: Float,
        val availableProcessors: Int,
        val isLowMemory: Boolean,
        val availableMemoryMB: Long,
        val canParticipate: Boolean
    )

    fun getResourceState(context: Context): ResourceState {
        // Battery
        val batteryStatus: Intent? = IntentFilter(Intent.ACTION_BATTERY_CHANGED).let { ifilter ->
            context.registerReceiver(null, ifilter)
        }
        
        val batteryPct: Float? = batteryStatus?.let { intent ->
            val level: Int = intent.getIntExtra(BatteryManager.EXTRA_LEVEL, -1)
            val scale: Int = intent.getIntExtra(BatteryManager.EXTRA_SCALE, -1)
            level * 100 / scale.toFloat()
        }
        val currentBattery = batteryPct ?: 0f

        // Compute - Processors
        val processors = Runtime.getRuntime().availableProcessors()

        // Compute - Memory
        val activityManager = context.getSystemService(Context.ACTIVITY_SERVICE) as ActivityManager
        val memoryInfo = ActivityManager.MemoryInfo()
        activityManager.getMemoryInfo(memoryInfo)
        val availableMemoryMB = memoryInfo.availMem / (1024 * 1024)
        val isLowMemory = memoryInfo.lowMemory

        // Decision Logic
        // Skip if battery < 30% or device is in low memory state
        val canParticipate = currentBattery >= 30f && !isLowMemory

        return ResourceState(
            batteryPercentage = currentBattery,
            availableProcessors = processors,
            isLowMemory = isLowMemory,
            availableMemoryMB = availableMemoryMB,
            canParticipate = canParticipate
        )
    }
}
