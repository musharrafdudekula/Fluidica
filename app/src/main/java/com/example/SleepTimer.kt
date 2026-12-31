package com.example

/** When the music should stop by itself. */
sealed interface SleepTimer {
    data class Countdown(val secondsLeft: Long) : SleepTimer
    data object EndOfTrack : SleepTimer
    data object EndOfQueue : SleepTimer
}
