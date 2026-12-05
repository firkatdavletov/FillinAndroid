package com.firkat.fillin.feature.createfirstaccount.ui

import androidx.lifecycle.ViewModelStore
import com.firkat.fillin.R
import com.firkat.fillin.feature.budgetprofile.domain.BudgetCurrency
import com.firkat.fillin.feature.budgetsetup.domain.LocalBudgetCreator
import com.firkat.fillin.feature.createfirstaccount.ui.CreateFirstAccountAction.AmountChanged
import com.firkat.fillin.feature.createfirstaccount.ui.CreateFirstAccountAction.CreateClicked
import com.firkat.fillin.feature.createfirstaccount.ui.CreateFirstAccountAction.CurrencyClicked
import com.firkat.fillin.feature.createfirstaccount.ui.CreateFirstAccountAction.CurrencyPickerDismissed
import com.firkat.fillin.feature.createfirstaccount.ui.CreateFirstAccountAction.CurrencySelected
import com.firkat.fillin.feature.createfirstaccount.ui.CreateFirstAccountAction.NameChanged
import com.firkat.fillin.feature.createfirstaccount.ui.CreateFirstAccountAction.SwitchAccountClicked
import com.firkat.fillin.feature.sync.domain.BudgetConnectionFailure
import java.math.BigDecimal
import java.time.Clock
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneOffset
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runCurrent
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test

@OptIn(ExperimentalCoroutinesApi::class)
class CreateFirstAccountViewModelTest {
    private val dispatcher = StandardTestDispatcher()
    private val store = ViewModelStore()
    private val clock = Clock.fixed(Instant.parse("2026-12-04T21:00:00Z"), ZoneOffset.UTC)

    @Before fun setup() = Dispatchers.setMain(dispatcher)

    @After fun cleanup() {
        store.clear()
        Dispatchers.resetMain()
    }

    @Test fun `create saves the trimmed name grouped balance currency and Almaty date before navigation`() = runTest {
        val creator = RecordingCreator()
        val model = model(creator)
        assertEquals(BudgetCurrency.RUB, model.state.value.currency)
        assertEquals("0", model.state.value.amount)

        model.onAction(NameChanged("  Наличные  "))
        model.onAction(AmountChanged("1\u202F250,50"))
        model.onAction(CurrencyClicked)
        model.onAction(CurrencySelected(BudgetCurrency.KZT))
        model.onAction(CreateClicked)
        runCurrent()

        assertEquals(
            Creation("Наличные", "1250.50".toBigDecimal(), LocalDate.of(2026, 12, 5), BudgetCurrency.KZT),
            creator.calls.single()
        )
        assertEquals(CreateFirstAccountEvent.OpenHome, model.events.first())
    }

    @Test fun `initial and empty balances save as zero and negative decimal balances are supported`() = runTest {
        for ((input, expected) in listOf(null to "0.00", "  " to "0.00", "−21.5" to "-21.50", "12," to "12.00")) {
            val creator = RecordingCreator()
            val model = model(creator)
            model.onAction(NameChanged("Наличные"))
            input?.let { model.onAction(AmountChanged(it)) }
            model.onAction(CreateClicked)
            runCurrent()
            assertEquals(expected.toBigDecimal(), creator.calls.single().balance)
        }
    }

    @Test fun `invalid name and amount show field errors without creating a budget`() = runTest {
        val creator = RecordingCreator()
        val model = model(creator)
        model.onAction(NameChanged("x".repeat(81)))
        model.onAction(AmountChanged("12,345"))
        model.onAction(CreateClicked)
        assertTrue(model.state.value.nameInvalid)
        assertTrue(model.state.value.amountInvalid)

        model.onAction(NameChanged("Наличные"))
        assertFalse(model.state.value.nameInvalid)
        model.onAction(AmountChanged("100000000000000000"))
        model.onAction(CreateClicked)
        runCurrent()
        assertTrue(model.state.value.amountInvalid)
        assertFalse(model.state.value.isSaving)
        assertTrue(creator.calls.isEmpty())
    }

    @Test fun `save failure retains the draft and allows a successful retry`() = runTest {
        val creator = RecordingCreator()
        creator.failure = BudgetConnectionFailure("local_budget_limit")
        val model = model(creator)
        val events = mutableListOf<CreateFirstAccountEvent>()
        backgroundScope.launch { model.events.collect { events += it } }
        model.onAction(NameChanged("Наличные"))
        model.onAction(AmountChanged("12,50"))
        model.onAction(CurrencySelected(BudgetCurrency.EUR))
        model.onAction(CreateClicked)
        runCurrent()

        assertEquals(
            CreateFirstAccountState(
                name = "Наличные",
                amount = "12,50",
                currency = BudgetCurrency.EUR,
                saveError = R.string.local_budget_limit
            ),
            model.state.value
        )
        assertTrue(events.isEmpty())

        creator.failure = null
        model.onAction(CreateClicked)
        runCurrent()
        assertNull(model.state.value.saveError)
        assertEquals(2, creator.calls.size)
        assertEquals(listOf(CreateFirstAccountEvent.OpenHome), events)
    }

    @Test fun `pending save blocks repeated submits edits and switching accounts`() = runTest {
        val release = CompletableDeferred<Unit>()
        val creator = RecordingCreator { release.await() }
        val model = model(creator)
        val events = mutableListOf<CreateFirstAccountEvent>()
        backgroundScope.launch { model.events.collect { events += it } }
        model.onAction(NameChanged("Наличные"))
        model.onAction(CreateClicked)
        model.onAction(CreateClicked)
        runCurrent()

        assertTrue(model.state.value.isSaving)
        model.onAction(NameChanged("Другое"))
        model.onAction(CurrencyClicked)
        model.onAction(SwitchAccountClicked)
        runCurrent()
        assertEquals("Наличные", model.state.value.name)
        assertFalse(model.state.value.currencyPickerVisible)
        assertTrue(events.isEmpty())

        release.complete(Unit)
        runCurrent()
        model.onAction(CreateClicked)
        runCurrent()
        assertEquals(1, creator.calls.size)
        assertEquals(listOf(CreateFirstAccountEvent.OpenHome), events)
    }

    @Test fun `dismissing the picker leaves the selected currency intact`() {
        val model = model(RecordingCreator())
        model.onAction(CurrencyClicked)
        assertTrue(model.state.value.currencyPickerVisible)
        model.onAction(CurrencyPickerDismissed)

        assertFalse(model.state.value.currencyPickerVisible)
        assertEquals(BudgetCurrency.RUB, model.state.value.currency)
    }

    private fun model(
        creator: LocalBudgetCreator
    ) = CreateFirstAccountViewModel(creator, clock, dispatcher).also {
        store.put("first-account-${store.keys().size}", it)
    }

    private data class Creation(
        val name: String?,
        val balance: BigDecimal,
        val startedOn: LocalDate,
        val currency: BudgetCurrency
    )

    private class RecordingCreator(private val beforeResult: suspend () -> Unit = {}) : LocalBudgetCreator {
        val calls = mutableListOf<Creation>()
        var failure: Exception? = null

        override suspend fun createLocal(
            name: String?,
            balance: BigDecimal,
            startedOn: LocalDate
        ) = error("Expected the selected currency")

        override suspend fun createLocal(
            name: String?,
            balance: BigDecimal,
            startedOn: LocalDate,
            currency: BudgetCurrency
        ) {
            calls += Creation(name, balance, startedOn, currency)
            beforeResult()
            failure?.let { throw it }
        }
    }
}
