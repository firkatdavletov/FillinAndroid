package com.firkat.fillin.feature.auth.ui.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.firkat.fillin.feature.auth.domain.AuthError
import com.firkat.fillin.feature.auth.domain.AuthFailure
import com.firkat.fillin.feature.auth.domain.AuthRepository
import com.firkat.fillin.feature.auth.domain.AuthSession
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.receiveAsFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

internal enum class EmailConfirmationRequest { Check, Resend }

internal sealed interface EmailConfirmationEffect {
    data object OpenAccount : EmailConfirmationEffect
    data object OpenBudgetCreation : EmailConfirmationEffect
    data object EmailStillUnverified : EmailConfirmationEffect
    data class ShowError(val error: AuthError) : EmailConfirmationEffect
}

internal data class EmailConfirmationState(
    val request: EmailConfirmationRequest? = null,
    val emailSent: Boolean = false
)

internal class EmailConfirmationViewModel(private val repository: AuthRepository) : ViewModel() {
    private val mutableState = MutableStateFlow(EmailConfirmationState())
    val state = mutableState.asStateFlow()
    private val effectChannel = Channel<EmailConfirmationEffect>(Channel.BUFFERED)
    val effects = effectChannel.receiveAsFlow()

    fun onCheckEmail() = perform(EmailConfirmationRequest.Check) {
        repository.reloadUser()
        val session = repository.session.value
        if (session is AuthSession.Authenticated && session.user.emailVerified) {
            effectChannel.send(EmailConfirmationEffect.OpenAccount)
        } else {
            effectChannel.send(EmailConfirmationEffect.EmailStillUnverified)
        }
    }

    fun onResendEmail() = perform(EmailConfirmationRequest.Resend) {
        repository.sendVerification()
        mutableState.update { it.copy(emailSent = true) }
    }

    fun onContinueAsGuest() {
        if (state.value.request == null) {
            effectChannel.trySend(EmailConfirmationEffect.OpenBudgetCreation)
        }
    }

    private fun perform(
        request: EmailConfirmationRequest,
        action: suspend () -> Unit
    ) {
        if (state.value.request != null) return
        mutableState.value = EmailConfirmationState(request = request)
        viewModelScope.launch {
            try {
                action()
            } catch (cancelled: CancellationException) {
                throw cancelled
            } catch (failure: Exception) {
                val error = (failure as? AuthFailure)?.error ?: AuthError.SignInFailed
                effectChannel.send(EmailConfirmationEffect.ShowError(error))
            } finally {
                mutableState.update { it.copy(request = null) }
            }
        }
    }
}
