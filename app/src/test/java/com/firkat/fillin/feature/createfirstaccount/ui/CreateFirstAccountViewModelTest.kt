package com.firkat.fillin.feature.createfirstaccount.ui

import com.firkat.fillin.feature.budgetprofile.domain.BudgetCurrency
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class CreateFirstAccountViewModelTest {
    @Test fun `create preserves the name currency and partial decimal input`() {
        val viewModel = CreateFirstAccountViewModel()
        assertEquals(BudgetCurrency.RUB, viewModel.state.value.currency)
        assertEquals("0", viewModel.state.value.amount)

        viewModel.onAction(CreateFirstAccountAction.NameChanged("Наличные"))
        viewModel.onAction(CreateFirstAccountAction.AmountChanged("12,"))
        viewModel.onAction(CreateFirstAccountAction.CurrencyClicked)
        viewModel.onAction(CreateFirstAccountAction.CurrencySelected(BudgetCurrency.KZT))
        viewModel.onAction(CreateFirstAccountAction.CreateClicked)

        assertEquals(
            CreateFirstAccountState(name = "Наличные", amount = "12,", currency = BudgetCurrency.KZT),
            viewModel.state.value
        )
    }

    @Test fun `dismissing the picker leaves the selected currency intact`() {
        val viewModel = CreateFirstAccountViewModel()
        viewModel.onAction(CreateFirstAccountAction.CurrencyClicked)
        assertTrue(viewModel.state.value.currencyPickerVisible)
        viewModel.onAction(CreateFirstAccountAction.CurrencyPickerDismissed)

        assertFalse(viewModel.state.value.currencyPickerVisible)
        assertEquals(BudgetCurrency.RUB, viewModel.state.value.currency)
    }
}
