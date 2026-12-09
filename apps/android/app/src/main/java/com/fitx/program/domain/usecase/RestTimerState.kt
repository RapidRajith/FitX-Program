package com.fitx.program.domain.usecase

import kotlin.math.ceil

/**
 * Timestamp-based rest timer that remains accurate across screen locks or app backgrounding.
 */
data class RestTimerState(
    val targetEndTimeMillis: Long? = null
) {
    val isActive: Boolean
        get() = targetEndTimeMillis != null

    fun remainingSeconds(nowMillis: Long = System.currentTimeMillis()): Int {
        val end = targetEndTimeMillis ?: return 0
        val diffMillis = (end - nowMillis).coerceAtLeast(0L)
        return ceil(diffMillis / 1000.0).toInt()
    }

    fun isFinished(nowMillis: Long = System.currentTimeMillis()): Boolean {
        val end = targetEndTimeMillis ?: return false
        return nowMillis >= end
    }

    companion object {
        fun start(durationSeconds: Int, nowMillis: Long = System.currentTimeMillis()): RestTimerState {
            val safeDuration = durationSeconds.coerceAtLeast(0)
            return RestTimerState(targetEndTimeMillis = nowMillis + safeDuration * 1000L)
        }
    }

    fun adjust(deltaSeconds: Int, nowMillis: Long = System.currentTimeMillis()): RestTimerState {
        val currentEnd = targetEndTimeMillis ?: nowMillis
        val updatedEnd = (currentEnd + deltaSeconds * 1000L).coerceAtLeast(nowMillis)
        return RestTimerState(targetEndTimeMillis = updatedEnd)
    }

    fun cancel(): RestTimerState = RestTimerState(targetEndTimeMillis = null)
}
