package com.firkat.fillin.feature.createfirstaccount.ui

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.firkat.fillin.R
import com.firkat.fillin.feature.budgetconnection.domain.budgetCreationFieldErrors
import com.firkat.fillin.feature.budgetprofile.domain.BudgetCurrency
import com.firkat.fillin.feature.budgetsetup.domain.LocalBudgetCreator
import com.firkat.fillin.feature.budgetsetup.ui.accessErrorResource
import com.firkat.fillin.feature.sync.domain.BudgetConnectionFailure
import java.time.Clock
import java.time.LocalDate
import java.time.ZoneId
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.receiveAsFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

internal data class CreateFirstAccountState(
    val name: String = "",
    val amount: String = "0",
    val currency: BudgetCurrency = BudgetCurrency.RUB,
    val currencyPickerVisible: Boolean = false,
    val nameInvalid: Boolean = false,
    val amountInvalid: Boolean = false,
    val isSaving: Boolean = false,
    val saveError: Int? = null
)

internal sealed interface CreateFirstAccountAction {
    data class NameChanged(val value: String) : CreateFirstAccountAction
    data class AmountChanged(val value: String) : CreateFirstAccountAction
    data object CurrencyClicked : CreateFirstAccountAction
    data class CurrencySelected(val currency: BudgetCurrency) : CreateFirstAccountAction
    data object CurrencyPickerDismissed : CreateFirstAccountAction
    data object CreateClicked : CreateFirstAccountAction
    data object SwitchAccountClicked : CreateFirstAccountAction
}

internal enum class CreateFirstAccountEvent { SwitchAccount, OpenHome }

internal class CreateFirstAccountViewModel(
    private val localBudgetCreator: LocalBudgetCreator,
    private val clock: Clock = Clock.systemUTC(),
    private val ioDispatcher: CoroutineDispatcher = Dispatchers.IO
) : ViewModel() {
    private val mutableState = MutableStateFlow(CreateFirstAccountState())
    val state = mutableState.asStateFlow()
    private val eventChannel = Channel<CreateFirstAccountEvent>(Channel.CONFLATED)
    val events = eventChannel.receiveAsFlow()

    fun onAction(
        action: CreateFirstAccountAction
    ) {
        if (state.value.isSaving) return
        when (action) {
            is CreateFirstAccountAction.NameChanged -> mutableState.update {
                it.copy(name = action.value, nameInvalid = false, saveError = null)
            }
            is CreateFirstAccountAction.AmountChanged -> mutableState.update {
                it.copy(amount = action.value, amountInvalid = false, saveError = null)
            }
            CreateFirstAccountAction.CurrencyClicked -> mutableState.update { it.copy(currencyPickerVisible = true) }
            is CreateFirstAccountAction.CurrencySelected -> mutableState.update {
                it.copy(currency = action.currency, currencyPickerVisible = false, saveError = null)
            }
            CreateFirstAccountAction.CurrencyPickerDismissed -> mutableState.update {
                it.copy(currencyPickerVisible = false)
            }
            CreateFirstAccountAction.CreateClicked -> createAccount()
            CreateFirstAccountAction.SwitchAccountClicked -> eventChannel.trySend(CreateFirstAccountEvent.SwitchAccount)
        }
    }

    private fun createAccount() {
        val form = state.value
        val amount = normalizeFirstAccountAmount(form.amount).orEmpty()
        val errors = budgetCreationFieldErrors(form.name, amount)
        if (!errors.isEmpty) {
            mutableState.update { it.copy(nameInvalid = errors.name, amountInvalid = errors.balance, saveError = null) }
            return
        }

        val openingBalance = amount.toBigDecimal().setScale(2)
        val startedOn = LocalDate.now(clock.withZone(ZoneId.of("Asia/Almaty")))
        mutableState.update { it.copy(isSaving = true, currencyPickerVisible = false, saveError = null) }
        viewModelScope.launch {
            try {
                withContext(ioDispatcher) {
                    localBudgetCreator.createLocal(form.name.trim(), openingBalance, startedOn, form.currency)
                }
                eventChannel.trySend(CreateFirstAccountEvent.OpenHome)
            } catch (cancelled: CancellationException) {
                mutableState.update { it.copy(isSaving = false) }
                throw cancelled
            } catch (failure: Exception) {
                val code = (failure as? BudgetConnectionFailure)?.code.orEmpty()
                val message = if (code == "account_changed") {
                    R.string.first_account_auth_changed
                } else {
                    accessErrorResource(code) ?: R.string.first_account_save_error
                }
                mutableState.update { it.copy(isSaving = false, saveError = message) }
            }
        }
    }
}

private val decimalAmount = Regex("[+-]?(?:(?:\\d+|\\d{1,3}(?:[ \u00A0\u202F]\\d{3})+)(?:[,.]\\d*)?|[,.]\\d+)")

internal fun normalizeFirstAccountAmount(
    input: String
): String? {
    val amount = input.trim().ifEmpty { "0" }.replace('−', '-')
    if (amount.length > 64 || !decimalAmount.matches(amount)) return null
    return amount.filterNot(Char::isWhitespace).replace(',', '.')
}
