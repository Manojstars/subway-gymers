package com.kriyabreathing.app.platform

import android.content.Context
import android.content.Intent
import android.os.Build
import androidx.core.content.ContextCompat
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.asStateFlow

/** Commands arriving from the notification, MediaSession or audio focus. */
enum class SessionCommand {
    PAUSE, RESUME, END,
    /** Transient focus loss that allows ducking instead of pausing. */
    DUCK, UNDUCK
}

sealed interface SessionServiceState {
    data object Idle : SessionServiceState
    data class Active(
        val title: String,
        val techniqueId: String,
        val paused: Boolean
    ) : SessionServiceState
}

/**
 * UI-side wiring point for the session foreground service.
 *
 * The UI slice calls [start] when a session begins, [pause]/[resume]
 * when the practitioner uses in-app controls (so the notification and
 * MediaSession stay in sync), and [stop] at session end. Commands
 * originating outside the UI (notification actions, headset buttons,
 * audio-focus changes) are delivered on [commands]; the UI collects
 * them and drives SessionEngine (togglePause/stop) accordingly.
 */
object SessionServiceController {

    private val _state = MutableStateFlow<SessionServiceState>(SessionServiceState.Idle)
    val state: StateFlow<SessionServiceState> = _state.asStateFlow()

    private val _commands = MutableSharedFlow<SessionCommand>(extraBufferCapacity = 16)
    val commands: SharedFlow<SessionCommand> = _commands.asSharedFlow()

    fun start(context: Context, title: String, techniqueId: String) {
        val intent = Intent(context, SessionForegroundService::class.java)
            .setAction(SessionForegroundService.ACTION_START)
            .putExtra(SessionForegroundService.EXTRA_TITLE, title)
            .putExtra(SessionForegroundService.EXTRA_TECHNIQUE_ID, techniqueId)
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            ContextCompat.startForegroundService(context, intent)
        } else {
            context.startService(intent)
        }
    }

    fun pause(context: Context) = send(context, SessionForegroundService.ACTION_PAUSE)

    fun resume(context: Context) = send(context, SessionForegroundService.ACTION_RESUME)

    fun stop(context: Context) = send(context, SessionForegroundService.ACTION_STOP)

    private fun send(context: Context, action: String) {
        runCatching {
            context.startService(
                Intent(context, SessionForegroundService::class.java).setAction(action)
            )
        }
    }

    // ---- service-side callbacks (called by SessionForegroundService) ----

    internal fun onServiceState(state: SessionServiceState) {
        _state.value = state
    }

    internal fun onCommand(command: SessionCommand) {
        _commands.tryEmit(command)
    }
}
