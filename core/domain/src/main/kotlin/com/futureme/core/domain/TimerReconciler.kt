package com.futureme.core.domain

import com.futureme.core.model.ReconciledTimerState
import com.futureme.core.model.TimerSession
import com.futureme.core.model.TimerState
import kotlin.math.max

/**
 * Pure timestamp-based timer calculation. Survives process death and device reboot
 * because elapsed time is always derived from persisted UTC timestamps.
 */
class TimerReconciler(
    private val anomalyThresholdSeconds: Long = 4L * 3600L
) {
    fun reconcile(session: TimerSession, nowUtc: Long): ReconciledTimerState {
        val pausedDurationMs = when (session.state) {
            TimerState.PAUSED -> {
                val pausedAt = session.lastPausedAtUtc ?: nowUtc
                session.accumulatedPausedMs + max(0L, nowUtc - pausedAt)
            }
            TimerState.RUNNING,
            TimerState.IDLE -> session.accumulatedPausedMs
        }

        val elapsedMs = max(0L, (nowUtc - session.startedAtUtc) - pausedDurationMs)
        val elapsedSec = elapsedMs / 1000L

        val isAnomalous = elapsedSec > anomalyThresholdSeconds
        val reason = if (isAnomalous) {
            "This session has been open for ${elapsedSec / 3600}h ${(elapsedSec % 3600) / 60}m. Confirm or adjust duration before saving."
        } else {
            null
        }

        return ReconciledTimerState(
            session = session,
            elapsedSeconds = elapsedSec,
            requiresAnomalyConfirmation = isAnomalous,
            anomalyReason = reason
        )
    }

    fun pause(session: TimerSession, nowUtc: Long): TimerSession {
        if (session.state != TimerState.RUNNING) return session
        return session.copy(
            state = TimerState.PAUSED,
            lastPausedAtUtc = nowUtc
        )
    }

    fun resume(session: TimerSession, nowUtc: Long): TimerSession {
        if (session.state != TimerState.PAUSED) return session
        val pausedAt = session.lastPausedAtUtc ?: nowUtc
        val addedPauseMs = max(0L, nowUtc - pausedAt)
        return session.copy(
            state = TimerState.RUNNING,
            accumulatedPausedMs = session.accumulatedPausedMs + addedPauseMs,
            lastPausedAtUtc = null
        )
    }
}
