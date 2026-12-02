/*
 * Zalith Memory+
 * Copyright (C) 2026 Zalith Memory+ contributors
 *
 * This program is free software: you can redistribute it and/or modify
 * it under the terms of the GNU General Public License as published by
 * the Free Software Foundation, either version 3 of the License, or
 * (at your option) any later version.
 */

package com.movtery.zalithlauncher.utils.platform

import android.app.ActivityManager
import android.content.Context
import androidx.annotation.WorkerThread
import java.io.File

/**
 * Separates physical RAM reported by Android from Linux swap.
 *
 * Swap may be backed by compressed RAM (zRAM), storage, or a vendor feature.
 * It must never be treated as additional physical RAM or automatically added
 * to the JVM heap limit.
 */
data class MemoryDiagnostics(
    val physicalTotalBytes: Long,
    val physicalAvailableBytes: Long,
    val swapTotalBytes: Long,
    val swapFreeBytes: Long,
    val isLowMemory: Boolean,
    val lowMemoryThresholdBytes: Long
) {
    val swapUsedBytes: Long
        get() = (swapTotalBytes - swapFreeBytes).coerceAtLeast(0L)

    val hasSwap: Boolean
        get() = swapTotalBytes > 0L
}

/**
 * Reads Android's physical-memory view and Linux swap counters.
 * Call from a worker thread; /proc/meminfo may not be readable on every device.
 */
@WorkerThread
fun getMemoryDiagnostics(context: Context): MemoryDiagnostics {
    val activityManager = context.getSystemService(Context.ACTIVITY_SERVICE) as ActivityManager
    val memoryInfo = ActivityManager.MemoryInfo().also(activityManager::getMemoryInfo)
    val procMemory = readProcMemInfo()

    return MemoryDiagnostics(
        physicalTotalBytes = memoryInfo.totalMem,
        physicalAvailableBytes = memoryInfo.availMem,
        swapTotalBytes = procMemory["SwapTotal"] ?: 0L,
        swapFreeBytes = procMemory["SwapFree"] ?: 0L,
        isLowMemory = memoryInfo.lowMemory,
        lowMemoryThresholdBytes = memoryInfo.threshold
    )
}

/**
 * Parses kB values from /proc/meminfo. Missing or restricted entries are omitted.
 */
@WorkerThread
private fun readProcMemInfo(): Map<String, Long> {
    return try {
        File("/proc/meminfo").useLines { lines ->
            lines.mapNotNull { line ->
                val match = Regex("^(SwapTotal|SwapFree):\\s+(\\d+)\\s+kB$").find(line)
                    ?: return@mapNotNull null
                val key = match.groupValues[1]
                val kilobytes = match.groupValues[2].toLongOrNull() ?: return@mapNotNull null
                key to (kilobytes * 1024L)
            }.toMap()
        }
    } catch (_: Exception) {
        emptyMap()
    }
}
