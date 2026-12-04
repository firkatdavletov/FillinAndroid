package com.firkat.fillin.feature.auth.ui.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.firkat.fillin.feature.auth.domain.EmailLookupRepository
import com.firkat.fillin.feature.auth.domain.ServerAuthError
import com.firkat.fillin.feature.auth.domain.ServerAuthFailure
import com.firkat.fillin.feature.auth.domain.isValidEmail
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

internal enum class EmailInputError { Required, Invalid, Network, Unavailable }

internal data class EmailInputState(
    val email: String = "",
    val error: EmailInputError? = null,
    val checking: Boolean = false
)

internal sealed interface EmailInputNavigation {
    data class InputPassword(val email: String) : EmailInputNavigation
    data class Registration(val email: String) : EmailInputNavigation
}

internal class EmailInputViewModel(private val repository: EmailLookupRepository) : ViewModel() {
    private val mutableState = MutableStateFlow(EmailInputState())
    val state = mutableState.asStateFlow()
    private val mutableNavigation = MutableSharedFlow<EmailInputNavigation>()
    val navigation = mutableNavigation.asSharedFlow()

    fun onEmailChanged(
        email: String
    ) {
        mutableState.update { if (it.checking) it else it.copy(email = email, error = null) }
    }

    fun onContinue() {
        val current = state.value
        if (current.checking) return

        val email = current.email.trim()
        val error = when {
            email.isEmpty() -> EmailInputError.Required
            email.length > 254 || !isValidEmail(email) -> EmailInputError.Invalid
            else -> null
        }
        if (error != null) {
            mutableState.update { it.copy(error = error) }
            return
        }

        mutableState.value = current.copy(email = email, checking = true, error = null)
        viewModelScope.launch {
            try {
                val destination = if (repository.exists(email)) {
                    EmailInputNavigation.InputPassword(email)
                } else {
                    EmailInputNavigation.Registration(email)
                }
                navigateTo(destination)
            } catch (failure: ServerAuthFailure) {
                if (failure.reason == ServerAuthError.NotFound) {
                    navigateTo(EmailInputNavigation.InputPassword(email))
                    return@launch
                }
                val lookupError = if (failure.reason == ServerAuthError.Network) {
                    EmailInputError.Network
                } else {
                    EmailInputError.Unavailable
                }
                mutableState.update { it.copy(error = lookupError) }
            } finally {
                mutableState.update { it.copy(checking = false) }
            }
        }
    }

    private suspend fun navigateTo(destination: EmailInputNavigation) {
        // During recreation, wait for the new collector before emitting this result.
        mutableNavigation.subscriptionCount.first { it > 0 }
        mutableNavigation.emit(destination)
    }
}
