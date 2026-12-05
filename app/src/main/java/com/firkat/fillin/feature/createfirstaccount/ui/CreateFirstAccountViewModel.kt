package com.firkat.fillin.feature.createfirstaccount.ui

import androidx.lifecycle.ViewModel
import com.firkat.fillin.feature.budgetprofile.domain.BudgetCurrency
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.receiveAsFlow
import kotlinx.coroutines.flow.update

internal data class CreateFirstAccountState(
    val name: String = "",
    val amount: String = "0",
    val currency: BudgetCurrency = BudgetCurrency.RUB,
    val currencyPickerVisible: Boolean = false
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

internal class CreateFirstAccountViewModel : ViewModel() {
    private val mutableState = MutableStateFlow(CreateFirstAccountState())
    val state = mutableState.asStateFlow()
    private val switchAccountChannel = Channel<Unit>(Channel.CONFLATED)
    val switchAccountEvents = switchAccountChannel.receiveAsFlow()

    fun onAction(
        action: CreateFirstAccountAction
    ) {
        when (action) {
            is CreateFirstAccountAction.NameChanged -> mutableState.update { it.copy(name = action.value) }
            is CreateFirstAccountAction.AmountChanged -> mutableState.update { it.copy(amount = action.value) }
            CreateFirstAccountAction.CurrencyClicked -> mutableState.update { it.copy(currencyPickerVisible = true) }
            is CreateFirstAccountAction.CurrencySelected -> mutableState.update {
                it.copy(currency = action.currency, currencyPickerVisible = false)
            }
            CreateFirstAccountAction.CurrencyPickerDismissed -> mutableState.update {
                it.copy(currencyPickerVisible = false)
            }
            CreateFirstAccountAction.CreateClicked -> Unit
            CreateFirstAccountAction.SwitchAccountClicked -> switchAccountChannel.trySend(Unit)
        }
    }
}
