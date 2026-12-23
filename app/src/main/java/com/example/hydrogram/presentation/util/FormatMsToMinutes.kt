package com.example.hydrogram.presentation.util

fun Long.toMinutesRounded(roundUp: Boolean = true): Int {
    val millisPerMinute = 60_000L
    return if (roundUp) {
        ((this + millisPerMinute - 1) / millisPerMinute).toInt()
    } else {
        (this / millisPerMinute).toInt()
    }
}