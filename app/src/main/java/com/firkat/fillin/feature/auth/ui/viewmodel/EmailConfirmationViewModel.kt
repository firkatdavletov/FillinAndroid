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

internal enum class EmailConfirmationNotice { StillUnverified, EmailSent }

internal enum class EmailConfirmationDestination { Account, BudgetCreation }

internal data class EmailConfirmationState(
    val request: EmailConfirmationRequest? = null,
    val notice: EmailConfirmationNotice? = null,
    val error: AuthError? = null
)

internal class EmailConfirmationViewModel(private val repository: AuthRepository) : ViewModel() {
    private val mutableState = MutableStateFlow(EmailConfirmationState())
    val state = mutableState.asStateFlow()
    private val navigationChannel = Channel<EmailConfirmationDestination>(Channel.BUFFERED)
    val navigation = navigationChannel.receiveAsFlow()

    fun onCheckEmail() = perform(EmailConfirmationRequest.Check) {
        repository.reloadUser()
        val session = repository.session.value
        if (session is AuthSession.Authenticated && session.user.emailVerified) {
            navigationChannel.send(EmailConfirmationDestination.Account)
        } else {
            mutableState.update { it.copy(notice = EmailConfirmationNotice.StillUnverified) }
        }
    }

    fun onResendEmail() = perform(EmailConfirmationRequest.Resend) {
        repository.sendVerification()
        mutableState.update { it.copy(notice = EmailConfirmationNotice.EmailSent) }
    }

    fun onContinueAsGuest() {
        if (state.value.request == null) {
            navigationChannel.trySend(EmailConfirmationDestination.BudgetCreation)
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
                mutableState.update { it.copy(error = error) }
            } finally {
                mutableState.update { it.copy(request = null) }
            }
        }
    }
}
