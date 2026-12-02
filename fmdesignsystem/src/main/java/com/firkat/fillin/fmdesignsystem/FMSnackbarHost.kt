package com.firkat.fillin.fmdesignsystem

import androidx.compose.foundation.layout.padding
import androidx.compose.material3.SnackbarDuration
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.SnackbarVisuals
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.Stable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalAccessibilityManager
import kotlinx.coroutines.withTimeoutOrNull

@Stable
class FMSnackbarHostState {
    internal var currentSnackbar by mutableStateOf<FMSnackbarVisuals?>(null)
        private set

    /** Shows a message and replaces the current message, if any. */
    fun showSnackbar(
        message: String,
        type: FMSnackbarType
    ) {
        currentSnackbar = FMSnackbarVisuals(message, type)
    }

    fun dismiss() {
        currentSnackbar = null
    }
}

/** Displays notifications from [hostState] in a [androidx.compose.material3.Scaffold] snackbar slot. */
@Composable
fun FMSnackbarHost(
    hostState: FMSnackbarHostState,
    modifier: Modifier = Modifier
) {
    val materialHostState = remember(hostState) { SnackbarHostState() }
    val accessibilityManager = LocalAccessibilityManager.current
    val currentSnackbar = hostState.currentSnackbar
    LaunchedEffect(hostState, currentSnackbar) {
        if (currentSnackbar != null) {
            val timeout = accessibilityManager?.calculateRecommendedTimeoutMillis(
                originalTimeoutMillis = SNACKBAR_TIMEOUT_MILLIS,
                containsIcons = true,
                containsText = true
            ) ?: SNACKBAR_TIMEOUT_MILLIS

            withTimeoutOrNull(timeout) {
                materialHostState.showSnackbar(currentSnackbar)
            }
            if (hostState.currentSnackbar === currentSnackbar) {
                hostState.dismiss()
            }
        }
    }

    SnackbarHost(
        hostState = materialHostState,
        modifier = modifier.padding(
            start = FMTheme.dimensions.spaceLarge,
            end = FMTheme.dimensions.spaceLarge,
            bottom = FMTheme.dimensions.spaceMedium
        )
    ) { data ->
        val visuals = data.visuals as FMSnackbarVisuals
        FMSnackbar(message = visuals.message, type = visuals.type)
    }
}

private const val SNACKBAR_TIMEOUT_MILLIS = 5_000L

internal class FMSnackbarVisuals(override val message: String, val type: FMSnackbarType) : SnackbarVisuals {
    override val actionLabel: String? = null
    override val withDismissAction = false

    // FMSnackbarHost applies the Firk Money timeout.
    override val duration = SnackbarDuration.Indefinite
}
