package com.example.ui

import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import com.example.SleepTimer
import java.util.Locale

private val sleepTimerChoices: List<Pair<String, SleepTimer?>> =
    listOf<Pair<String, SleepTimer?>>("Turn off" to null) +
        listOf(5, 15, 30, 45, 60, 90).map { "$it minutes" to SleepTimer.Countdown(it * 60L) } +
        listOf("End of track" to SleepTimer.EndOfTrack, "End of queue" to SleepTimer.EndOfQueue)

/** The same choices wherever the sleep timer can be set. */
@Composable
fun SleepTimerMenu(
    expanded: Boolean,
    onDismiss: () -> Unit,
    onSelect: (SleepTimer?) -> Unit,
    modifier: Modifier = Modifier
) {
    DropdownMenu(expanded = expanded, onDismissRequest = onDismiss, modifier = modifier) {
        sleepTimerChoices.forEach { (label, timer) ->
            DropdownMenuItem(
                text = { Text(label) },
                onClick = {
                    onSelect(timer)
                    onDismiss()
                }
            )
        }
    }
}

fun SleepTimer.label(): String = when (this) {
    is SleepTimer.Countdown -> String.format(Locale.getDefault(), "%d:%02d", secondsLeft / 60, secondsLeft % 60)
    SleepTimer.EndOfTrack -> "End of track"
    SleepTimer.EndOfQueue -> "End of queue"
}

/** Fits under the timer icon in the full player. */
fun SleepTimer.shortLabel(): String = when (this) {
    is SleepTimer.Countdown -> label()
    SleepTimer.EndOfTrack -> "Track"
    SleepTimer.EndOfQueue -> "Queue"
}
