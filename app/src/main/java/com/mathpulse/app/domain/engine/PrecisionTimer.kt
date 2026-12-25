package com.mathpulse.app.domain.engine

import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch

/**
 * Drift-free monotonic countdown timer designed for 60fps UI timer bars (~16ms tick cadence)
 * and deterministic coroutine unit testing via injected [scope] and [nowMsProvider].
 */
class PrecisionTimer(
    private val scope: CoroutineScope,
    private val nowMsProvider: () -> Long = { System.nanoTime() / 1_000_000L }
) {
    private var tickerJob: Job? = null
    private var generation: Long = 0L

    private var endTimeMs: Long = 0L
    private var pausedRemainingMs: Long = 0L
    private var isRunning: Boolean = false
    private var isPaused: Boolean = false
    private var nextCountdownSecond: Int = 0
    private var lastEmittedRemainingMs: Long = -1L

    private var onTickCallback: ((Long) -> Unit)? = null
    private var onCountdownSecondCallback: ((Int) -> Unit)? = null
    private var onFinishedCallback: (() -> Unit)? = null

    /**
     * Starts a fresh countdown of [durationMs]. Cancels any active countdown.
     * Invokes [onCountdownSecond] once each time remaining time crosses 3, 2, and 1 seconds.
     */
    fun start(
        durationMs: Long,
        onTick: (remainingMs: Long) -> Unit,
        onCountdownSecond: (secondsLeft: Int) -> Unit,
        onFinished: () -> Unit
    ) {
        stop()

        if (durationMs <= 0L) {
            onTick(0L)
            onFinished()
            return
        }

        val currentGeneration = ++generation
        onTickCallback = onTick
        onCountdownSecondCallback = onCountdownSecond
        onFinishedCallback = onFinished

        pausedRemainingMs = durationMs
        endTimeMs = nowMsProvider() + durationMs
        isRunning = true
        isPaused = false
        nextCountdownSecond = minOf(MAX_COUNTDOWN_SECOND, (durationMs / 1_000L).toInt())
        lastEmittedRemainingMs = durationMs

        onTick(durationMs)
        launchTicker(currentGeneration)
    }

    /**
     * Pauses the active countdown and returns the exact remaining milliseconds.
     */
    fun pause(): Long {
        if (!isRunning) return 0L
        if (isPaused) return pausedRemainingMs

        val remaining = (endTimeMs - nowMsProvider()).coerceAtLeast(0L)
        pausedRemainingMs = remaining
        isPaused = true
        generation++
        tickerJob?.cancel()
        tickerJob = null

        if (remaining != lastEmittedRemainingMs) {
            lastEmittedRemainingMs = remaining
            onTickCallback?.invoke(remaining)
        }
        return remaining
    }

    /**
     * Resumes a paused countdown without any time drift.
     */
    fun resume() {
        if (!isRunning || !isPaused) return

        if (pausedRemainingMs <= 0L) {
            completeAndNotify()
            return
        }

        val currentGeneration = ++generation
        isPaused = false
        endTimeMs = nowMsProvider() + pausedRemainingMs
        launchTicker(currentGeneration)
    }

    /**
     * Stops the countdown and releases all callbacks.
     */
    fun stop() {
        generation++
        tickerJob?.cancel()
        tickerJob = null
        isRunning = false
        isPaused = false
        pausedRemainingMs = 0L
        nextCountdownSecond = 0
        lastEmittedRemainingMs = -1L
        onTickCallback = null
        onCountdownSecondCallback = null
        onFinishedCallback = null
    }

    private fun launchTicker(expectedGeneration: Long) {
        tickerJob?.cancel()
        tickerJob = scope.launch {
            while (isActive && generation == expectedGeneration && isRunning && !isPaused) {
                delay(TICK_INTERVAL_MS)
                if (!isActive || generation != expectedGeneration || !isRunning || isPaused) {
                    break
                }

                val remaining = (endTimeMs - nowMsProvider()).coerceAtLeast(0L)
                if (remaining <= 0L) {
                    completeAndNotify()
                    break
                }

                while (nextCountdownSecond > 0 && remaining <= nextCountdownSecond * 1_000L) {
                    val threshold = nextCountdownSecond
                    nextCountdownSecond--
                    onCountdownSecondCallback?.invoke(threshold)
                    if (generation != expectedGeneration || !isRunning || isPaused) {
                        return@launch
                    }
                }

                if (remaining != lastEmittedRemainingMs) {
                    lastEmittedRemainingMs = remaining
                    onTickCallback?.invoke(remaining)
                }
            }
        }
    }

    private fun completeAndNotify() {
        val tickCb = onTickCallback
        val finishedCb = onFinishedCallback

        // Reset internal state before invoking callbacks so re-entrant start() calls work safely.
        generation++
        tickerJob = null
        isRunning = false
        isPaused = false
        pausedRemainingMs = 0L
        nextCountdownSecond = 0
        lastEmittedRemainingMs = 0L
        onTickCallback = null
        onCountdownSecondCallback = null
        onFinishedCallback = null

        tickCb?.invoke(0L)
        finishedCb?.invoke()
    }

    companion object {
        private const val TICK_INTERVAL_MS = 16L
        private const val MAX_COUNTDOWN_SECOND = 3
    }
}
