package com.hush.focus.domain

import kotlin.math.roundToInt

/** Computes the focus score for a session. */
object ScoreCalculator {

    /**
     * Score from 0 to 100 based on the ratio of face-down time to total tracked
     * time, minus ten points per strike. Returns 0 when there is no tracked time.
     */
    fun score(faceDownSec: Long, awaySec: Long, strikes: Int): Int {
        val down = faceDownSec.coerceAtLeast(0L)
        val away = awaySec.coerceAtLeast(0L)
        val total = down.toDouble() + away.toDouble()
        if (total <= 0.0) return 0

        val ratio = down.toDouble() / total
        val raw = 100.0 * ratio - 10.0 * strikes
        return raw.roundToInt().coerceIn(0, 100)
    }
}
