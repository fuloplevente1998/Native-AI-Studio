package com.example.ui.components

import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.compositionLocalOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import com.repforge.app.ui.home.NativeHomeRepository
import kotlinx.coroutines.flow.drop
import java.time.LocalDate

/**
 * The app-wide "today". The root (TrainPilotAppRoot) provides one tracked value; a screen shown
 * without the root (a preview, a test) tracks its own. It moves on at every local midnight
 * ([NativeHomeRepository.dayChanges]) and whenever the app returns to the foreground (date, time zone
 * or clock changed while away), so no screen keeps the day it was first composed on.
 */
val LocalToday = compositionLocalOf<LocalDate?> { null }

@Composable
fun rememberToday(): LocalDate = LocalToday.current ?: rememberTrackedToday()

/** One tracker: the value is read once at composition, then moved by midnight ticks and ON_RESUME. */
@Composable
fun rememberTrackedToday(now: () -> LocalDate = { LocalDate.now() }): LocalDate {
    var today by remember { mutableStateOf(now()) }
    LaunchedEffect(Unit) { NativeHomeRepository.dayChanges().drop(1).collect { today = it } }
    val owner = LocalLifecycleOwner.current
    DisposableEffect(owner) {
        val observer = LifecycleEventObserver { _, event -> if (event == Lifecycle.Event.ON_RESUME) today = now() }
        owner.lifecycle.addObserver(observer)
        onDispose { owner.lifecycle.removeObserver(observer) }
    }
    return today
}
