package com.firkat.fillin.feature.operationhistory.ui

import com.firkat.fillin.feature.categories.domain.model.Category
import com.firkat.fillin.feature.categories.domain.model.CategoryKind
import com.firkat.fillin.feature.categories.domain.repository.CategoryUsageRepository
import com.firkat.fillin.feature.categories.domain.usecase.GetFrequentlyUsedCategories
import com.firkat.fillin.feature.operationhistory.domain.model.OperationType
import com.firkat.fillin.feature.operationhistory.domain.repository.NewOperation
import com.firkat.fillin.feature.operationhistory.domain.repository.OperationHistoryException
import com.firkat.fillin.feature.operationhistory.domain.repository.OperationHistoryStore
import java.time.Clock
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runCurrent
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import org.junit.After
import org.junit.Assert.*
import org.junit.Before
import org.junit.Test

@OptIn(ExperimentalCoroutinesApi::class)
class OperationCreateViewModelTest {
    @Before fun setUp() {
        Dispatchers.setMain(StandardTestDispatcher())
    }

    @After fun tearDown() {
        Dispatchers.resetMain()
    }

    @Test fun `category click only selects and save persists the operation offline`() = runTest {
        val repository = FakeOfflineHistory()
        repository.context.value = repository.context.value.copy(isOnline = false)
        val model = model(repository)
        runCurrent()
        model.onEvent(OperationCreateEvent.CreateInputChanged("5000"))
        model.onEvent(OperationCreateEvent.CreateCategoryClicked("expense-category"))
        assertEquals("expense-category", model.uiState.value.createEditor!!.selectedCategoryId)
        assertFalse(model.uiState.value.createEditor!!.isSaving)
        runCurrent()
        assertNull(repository.created)

        model.onEvent(OperationCreateEvent.CreateSaveClicked)
        assertTrue(model.uiState.value.createEditor!!.isSaving)
        runCurrent()
        assertNull(model.uiState.value.createEditor)
        assertEquals("5000.00", repository.created!!.amount.toPlainString())
        assertNull(repository.created!!.description)
        assertEquals(LocalDate.of(2026, 10, 24), repository.created!!.occurredOn)
    }

    @Test fun `finishing an invalid amount shows an error and editing clears it`() = runTest {
        val repository = FakeOfflineHistory()
        val model = model(repository)
        runCurrent()
        model.onEvent(OperationCreateEvent.CreateInputChanged("0"))
        model.onEvent(OperationCreateEvent.CreateInputFinished)
        assertNotNull(model.uiState.value.createEditor!!.inputError)
        assertFalse(model.uiState.value.createEditor!!.hasValidAmount)
        model.onEvent(OperationCreateEvent.CreateInputChanged("1200"))
        assertNull(model.uiState.value.createEditor!!.inputError)
        assertTrue(model.uiState.value.createEditor!!.hasValidAmount)
        assertNull(repository.created)
    }

    @Test fun `missing and mismatched categories cannot save but switching type can`() = runTest {
        val repository = FakeOfflineHistory()
        val model = model(repository)
        runCurrent()
        model.onEvent(OperationCreateEvent.CreateInputChanged("1200,0"))
        listOf("missing", "income-category").forEach {
            model.onEvent(OperationCreateEvent.CreateCategoryClicked(it))
            assertEquals(OperationCreateFeedback.InvalidCategory, model.uiState.value.createEditor!!.feedback)
            assertNull(repository.created)
        }
        model.onEvent(OperationCreateEvent.CreateCategoryClicked("expense-category"))
        model.onEvent(OperationCreateEvent.CreateTypeChanged(OperationType.Income))
        assertEquals("1200,0", model.uiState.value.createEditor!!.input)
        assertNull(model.uiState.value.createEditor!!.selectedCategoryId)
        model.onEvent(OperationCreateEvent.CreateCategoryClicked("income-category"))
        model.onEvent(OperationCreateEvent.CreateSaveClicked)
        runCurrent()
        assertEquals(OperationType.Income, repository.created!!.type)
    }

    @Test fun `pending local save blocks duplicate clicks editing and closing`() = runTest {
        val repository = FakeOfflineHistory()
        val gate = CompletableDeferred<Unit>()
        var attempts = 0
        val history = object : OperationHistoryStore by repository {
            override suspend fun create(
                operation: NewOperation,
                replacesRejectedId: String?
            ): com.firkat.fillin.feature.operationhistory.domain.repository.CreateOperationResult {
                attempts++
                gate.await()
                return repository.create(operation, replacesRejectedId)
            }
        }
        val model = model(repository, history)
        runCurrent()
        model.onEvent(OperationCreateEvent.CreateInputChanged("1200"))
        model.onEvent(OperationCreateEvent.CreateCategoryClicked("expense-category"))
        model.onEvent(OperationCreateEvent.CreateSaveClicked)
        runCurrent()
        model.onEvent(OperationCreateEvent.CreateSaveClicked)
        model.onEvent(OperationCreateEvent.CreateInputChanged("9999"))
        model.onEvent(OperationCreateEvent.CreateTypeChanged(OperationType.Income))
        model.onEvent(OperationCreateEvent.CreateClosed)
        assertEquals(1, attempts)
        assertEquals("1200", model.uiState.value.createEditor!!.input)
        assertEquals(OperationType.Expense, model.uiState.value.createEditor!!.type)
        gate.complete(Unit)
        runCurrent()
        assertNull(model.uiState.value.createEditor)
    }

    @Test fun `storage failure retains input and allows retry without invalid input highlighting`() = runTest {
        val repository = FakeOfflineHistory().apply { creationError = OperationHistoryException.Unknown }
        val model = model(repository)
        runCurrent()
        model.onEvent(OperationCreateEvent.CreateInputChanged("1200"))
        model.onEvent(OperationCreateEvent.CreateCategoryClicked("expense-category"))
        model.onEvent(OperationCreateEvent.CreateSaveClicked)
        runCurrent()
        val editor = model.uiState.value.createEditor!!
        assertEquals("1200", editor.input)
        assertFalse(editor.isSaving)
        assertNull(editor.inputError)
        assertEquals(OperationCreateFeedback.SaveFailed, editor.feedback)
        assertEquals("expense-category", editor.selectedCategoryId)
        repository.creationError = null
        model.onEvent(OperationCreateEvent.CreateSaveClicked)
        runCurrent()
        assertNull(model.uiState.value.createEditor)
    }

    @Test fun `category removal and unavailable budget are rechecked at save time`() = runTest {
        val repository = FakeOfflineHistory()
        val model = model(repository)
        runCurrent()
        model.onEvent(OperationCreateEvent.CreateInputChanged("1200"))
        model.onEvent(OperationCreateEvent.CreateCategoryClicked("expense-category"))
        repository.context.value = repository.context.value.copy(categories = emptyList())
        runCurrent()
        model.onEvent(OperationCreateEvent.CreateSaveClicked)
        assertEquals(OperationCreateFeedback.InvalidCategory, model.uiState.value.createEditor!!.feedback)
        repository.context.value = repository.context.value.copy(initialSyncComplete = false)
        runCurrent()
        model.onEvent(OperationCreateEvent.CreateSaveClicked)
        assertEquals(OperationCreateFeedback.Unavailable, model.uiState.value.createEditor!!.feedback)
        assertNull(repository.created)
    }

    @Test fun `new operation uses the current Almaty date even if midnight passes while typing`() = runTest {
        val almatyZone = ZoneId.of("Asia/Almaty")
        val midnight = LocalDate.of(2026, 10, 25).atStartOfDay(almatyZone).toInstant()
        var now = midnight.minusSeconds(1)
        val clock = object : Clock() {
            override fun instant() = now
            override fun getZone() = almatyZone
            override fun withZone(
                zone: ZoneId
            ): Clock = Clock.fixed(now, zone)
        }
        val repository = FakeOfflineHistory()
        val model = model(repository, clock = clock)
        runCurrent()
        assertEquals(LocalDate.of(2026, 10, 24), model.uiState.value.createEditor!!.occurredOn)
        model.onEvent(OperationCreateEvent.CreateInputChanged("1200"))
        model.onEvent(OperationCreateEvent.CreateCategoryClicked("expense-category"))
        now = midnight.plusSeconds(1)
        model.onEvent(OperationCreateEvent.CreateSaveClicked)
        runCurrent()
        assertEquals(LocalDate.of(2026, 10, 25), repository.created!!.occurredOn)
    }

    @Test fun `amount rejects text and excess decimals and guards against invalid save`() = runTest {
        val model = model(FakeOfflineHistory())
        runCurrent()
        model.onEvent(OperationCreateEvent.CreateInputChanged("12,50"))
        listOf("food 12", "12.345", "1,2.3", "-1").forEach {
            model.onEvent(OperationCreateEvent.CreateInputChanged(it))
            assertEquals("12,50", model.uiState.value.createEditor!!.input)
        }
        model.onEvent(OperationCreateEvent.CreateInputChanged(""))
        model.onEvent(OperationCreateEvent.CreateCategoryClicked("expense-category"))
        model.onEvent(OperationCreateEvent.CreateSaveClicked)
        assertNotNull(model.uiState.value.createEditor!!.inputError)
    }

    private fun model(
        repository: FakeOfflineHistory,
        history: OperationHistoryStore = repository,
        clock: Clock = Clock.fixed(Instant.parse("2026-10-24T05:00:00Z"), ZoneId.of("Asia/Almaty"))
    ): OperationCreateViewModel {
        val usage = object : CategoryUsageRepository {
            override fun observeFrequentlyUsed(
                limit: Int,
                kind: CategoryKind?
            ) = flowOf(emptyList<Category>())
            override fun observeRecentlyUsed(
                limit: Int,
                kind: CategoryKind?
            ) = flowOf(emptyList<Category>())
        }
        return OperationCreateViewModel(
            history,
            GetFrequentlyUsedCategories(usage),
            clock
        )
    }
}
