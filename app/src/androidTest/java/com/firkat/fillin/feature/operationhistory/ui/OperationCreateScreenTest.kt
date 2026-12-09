package com.firkat.fillin.feature.operationhistory.ui

import android.graphics.Bitmap
import android.view.WindowManager
import androidx.activity.ComponentActivity
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.width
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.semantics.SemanticsActions
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.test.*
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.text.TextLayoutResult
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.dp
import androidx.core.view.ViewCompat
import androidx.core.view.WindowInsetsCompat
import androidx.lifecycle.ViewModelStore
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.test.espresso.Espresso.closeSoftKeyboard
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import com.firkat.fillin.R
import com.firkat.fillin.feature.categories.domain.model.Category
import com.firkat.fillin.feature.categories.domain.model.CategoryIcon
import com.firkat.fillin.feature.categories.domain.model.CategoryKind
import com.firkat.fillin.feature.categories.domain.repository.CategoryUsageRepository
import com.firkat.fillin.feature.categories.domain.usecase.GetFrequentlyUsedCategories
import com.firkat.fillin.feature.operationhistory.domain.model.*
import com.firkat.fillin.feature.operationhistory.domain.repository.*
import com.firkat.fillin.fmdesignsystem.FMTheme
import java.io.File
import java.time.Clock
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.map
import org.junit.After
import org.junit.Assert.*
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class OperationCreateScreenTest {
    @get:Rule val compose = createAndroidComposeRule<ComponentActivity>()
    private val models = ViewModelStore()
    private val history = RecordingHistory()
    private lateinit var model: OperationCreateViewModel

    @Test fun openingFocusesInputAndPositionsCategoriesAboveVisibleKeyboard() {
        show()
        assertKeyboardVisible()
        compose.onNodeWithTag("operation-create-input").assertIsFocused()
        compose.onNodeWithTag("operation-create-quick-category-expense-0").performScrollTo().assertIsDisplayed()
        screenshot("operation-create-keyboard.png")
    }

    @Test fun switchingTypesFiltersCategoriesAndKeepsFocus() {
        show()
        assertKeyboardVisible()
        compose.onNodeWithTag("operation-create-quick-category-expense-0").assertExists()
        compose.onNodeWithTag("operation-create-quick-category-income-0").assertDoesNotExist()
        compose.onNodeWithTag("operation-create-type-INCOME").performClick().assertIsSelected()
        compose.onNodeWithTag("operation-create-quick-category-income-0").assertExists()
        compose.onNodeWithTag("operation-create-quick-category-expense-0").assertDoesNotExist()
        compose.onNodeWithTag("operation-create-input").assertIsFocused()
        assertKeyboardVisible()
    }

    @Test fun invalidAmountDisablesSaveAndShowsInlineError() {
        show()
        val input = compose.onNodeWithTag("operation-create-input")
        input.performTextReplacement("0")
        compose.onNodeWithTag("operation-create-quick-category-expense-0").performScrollTo().performClick()
        input.assert(SemanticsMatcher.keyIsDefined(SemanticsProperties.Error))
        val message = compose.activity.getString(R.string.operation_record_invalid_amount)
        compose.onNodeWithText(message).assertExists()
        val save = compose.onNodeWithTag("operation-create-save")
        save.performScrollTo().assertIsNotEnabled()
        assertTrue(history.created.isEmpty())

        input.performScrollTo().performTextReplacement("1200")
        input.assert(SemanticsMatcher.keyNotDefined(SemanticsProperties.Error))
        compose.onNodeWithTag("operation-create-category-list").performScrollToKey("save")
        save.performClick()
        compose.waitUntil { model.uiState.value.createEditor == null }
        assertNull(history.created.single().description)
        assertEquals("1200.00", history.created.single().amount.toPlainString())
    }

    @Test fun emptyCategoriesShowExplanationAndKeepInputAvailable() {
        history.context.value = history.context.value.copy(categories = emptyList())
        show()
        compose.onNodeWithTag("operation-create-no-categories").performScrollTo().assertIsDisplayed()
        compose.onNodeWithTag("operation-create-all-categories").assertExists()
        compose.onNodeWithTag("operation-create-input").assertIsFocused()
    }

    @Test fun largeFontKeepsCategoriesVisibleAboveKeyboard() {
        show(fontScale = 2f)
        assertKeyboardVisible()
        compose.onNodeWithTag("operation-create-input").assertIsDisplayed()
        compose.onNodeWithTag("operation-create-category-list").performScrollToKey("quick-category-expense-0")
        compose.onNodeWithTag("operation-create-quick-category-expense-0").assertIsDisplayed()
        screenshot("operation-create-large-font.png")
    }

    @Test fun dismissedKeyboardDoesNotReopenWhenSwitchingType() {
        show()
        assertKeyboardVisible()
        closeSoftKeyboard()
        compose.waitUntil(5000) {
            ViewCompat.getRootWindowInsets(
                compose.activity.window.decorView
            )?.isVisible(WindowInsetsCompat.Type.ime()) ==
                false
        }
        screenshot("operation-create.png")
        compose.onNodeWithTag("operation-create-type-INCOME").performClick()
        compose.waitForIdle()
        assertFalse(
            ViewCompat.getRootWindowInsets(compose.activity.window.decorView)!!.isVisible(WindowInsetsCompat.Type.ime())
        )
    }

    @Test fun withoutUsageSevenCategoriesAppearAndAllContainsTheRest() {
        show()
        closeSoftKeyboard()
        val grid = compose.onNodeWithTag("operation-create-category-list")
        grid.performScrollToKey("quick-category-expense-6")
        compose.onNodeWithTag("operation-create-quick-category-expense-6").assertIsDisplayed()
        compose.onNodeWithTag("operation-create-quick-category-expense-7").assertDoesNotExist()
        compose.onNodeWithTag("operation-create-all-categories").performScrollTo().performClick()
        compose.onNodeWithTag("operation-create-category-picker").performScrollToKey("expense-11")
        compose.onNodeWithTag("operation-create-category-expense-11").assertIsDisplayed()
        compose.onNodeWithTag("operation-create-category-income-0").assertDoesNotExist()
    }

    @Test fun fillsRemainingSlotsOncePerCategoryAfterTheRankedCategories() {
        show(usedCategoryIndices = listOf(5, 2))
        closeSoftKeyboard()
        val grid = compose.onNodeWithTag("operation-create-category-list")
        grid.performScrollToKey("quick-category-expense-0")
        val rankedFirst = compose.onNodeWithTag("operation-create-quick-category-expense-5").getUnclippedBoundsInRoot()
        val rankedSecond = compose.onNodeWithTag("operation-create-quick-category-expense-2").getUnclippedBoundsInRoot()
        val firstFallback = compose.onNodeWithTag("operation-create-quick-category-expense-0").getUnclippedBoundsInRoot()
        assertTrue(listOf(rankedFirst, rankedSecond, firstFallback).zipWithNext().all { (first, second) ->
            first.top < second.top || (first.top == second.top && first.left < second.left)
        })
        (0..6).forEach { index ->
            grid.performScrollToKey("quick-category-expense-$index")
            compose.onNodeWithTag("operation-create-quick-category-expense-$index").assertIsDisplayed()
        }
        compose.onNodeWithTag("operation-create-quick-category-expense-7").assertDoesNotExist()
        compose.onNodeWithTag("operation-create-all-categories").assertIsDisplayed()
    }

    @Test fun categoriesAreDisabledWhileSaving() {
        val context = history.context.value
        val used = context.categories.filter { it.kind == CategoryKind.Expense }.take(1)
        compose.setContent {
            FMTheme(darkTheme = false) {
                OperationCreateScreen(
                    editor = OperationCreateUiState(
                        occurredOn = LocalDate.now(CLOCK),
                        isSaving = true,
                        frequentlyUsed = used
                    ),
                    context = context,
                    onEvent = {},
                    onCreateCategory = {}
                )
            }
        }
        compose.onNodeWithTag("operation-create-quick-category-expense-0").assertIsNotEnabled()
        compose.onNodeWithTag("operation-create-all-categories").assertIsNotEnabled()
        compose.onNodeWithTag("operation-create-save").performScrollTo().assertIsNotEnabled()
    }

    @Test fun categoryLabelsFitMoreLettersWhileKeepingOneLine() {
        val short = "Дом"
        val medium = "Подработка"
        val long = "Обслуживание семейного автомобиля"
        val category = previewOperationCategories().first()
        compose.setContent {
            FMTheme(darkTheme = false) {
                Column(Modifier.width(76.dp)) {
                    listOf(short, medium, long).forEach { name ->
                        OperationCategoryTile(category.copy(name = name), false, true, {})
                    }
                }
            }
        }

        fun layoutOf(name: String): TextLayoutResult {
            val layouts = mutableListOf<TextLayoutResult>()
            compose.onNodeWithText(name, useUnmergedTree = true)
                .performSemanticsAction(SemanticsActions.GetTextLayoutResult) { it(layouts) }
            return layouts.single()
        }

        assertFalse(layoutOf(short).isLineEllipsized(0))
        val compact = layoutOf(medium)
        assertEquals(1, compact.lineCount)
        assertFalse(compact.isLineEllipsized(0))
        val truncated = layoutOf(long)
        assertEquals(1, truncated.lineCount)
        assertTrue(truncated.isLineEllipsized(0))
    }

    @Test fun emptyCategoryListOffersCreationWithoutAnAmount() {
        var requestedKind: CategoryKind? = null
        history.context.value = history.context.value.copy(categories = emptyList())
        show(onCreateCategory = { requestedKind = it })
        compose.onNodeWithTag("operation-create-type-INCOME").performClick()
        closeSoftKeyboard()
        compose.onNodeWithTag("operation-create-all-categories").performScrollTo().performClick()
        compose.onNodeWithTag("operation-create-add-category").assertIsDisplayed().performClick()
        compose.runOnIdle { assertEquals(CategoryKind.Income, requestedKind) }
    }

    @Test fun canSaveFromFullList() {
        show()
        compose.onNodeWithTag("operation-create-input").performTextReplacement("12,50")
        compose.onNodeWithTag("operation-create-all-categories").performScrollTo().performClick()
        compose.onNodeWithTag("operation-create-category-picker").performScrollToKey("expense-9")
        compose.onNodeWithTag("operation-create-category-expense-9").performClick()
        saveSelection("expense-9")
    }

    @Test fun canSaveFromFrequentlyUsed() {
        show(usedCategoryIndices = listOf(0))
        compose.onNodeWithTag("operation-create-input").performTextReplacement("12,50")
        compose.onNodeWithTag("operation-create-quick-category-expense-0").performScrollTo().performClick().assertIsSelected()
        saveSelection("expense-0")
    }

    private fun saveSelection(id: String) {
        assertTrue(history.created.isEmpty())
        compose.onNodeWithTag("operation-create-save").performScrollTo().performClick()
        compose.waitUntil { model.uiState.value.createEditor == null }
        assertEquals(id, history.created.single().categoryId)
        assertEquals("12.50", history.created.single().amount.toPlainString())
    }

    private fun screenshot(
        name: String
    ) {
        val instrumentation = InstrumentationRegistry.getInstrumentation()
        val bitmap = instrumentation.uiAutomation.takeScreenshot()
        File(instrumentation.targetContext.getExternalFilesDir(null), name).outputStream().use {
            bitmap.compress(Bitmap.CompressFormat.PNG, 100, it)
        }
        bitmap.recycle()
    }

    private fun show(
        fontScale: Float = 1f,
        usedCategoryIndices: List<Int> = emptyList(),
        onCreateCategory: ((CategoryKind) -> Unit)? = null
    ) {
        compose.activityRule.scenario.onActivity {
            it.enableEdgeToEdge()
            it.window.setSoftInputMode(WindowManager.LayoutParams.SOFT_INPUT_ADJUST_RESIZE)
        }
        val usage = object : CategoryUsageRepository {
            override fun observeFrequentlyUsed(
                limit: Int,
                kind: CategoryKind?
            ) = used(kind, limit)
            override fun observeRecentlyUsed(
                limit: Int,
                kind: CategoryKind?
            ) = used(kind, limit)
            private fun used(
                kind: CategoryKind?,
                limit: Int
            ) = history.context.map { context ->
                val categories = context.categories.filter { it.kind == kind }
                usedCategoryIndices.mapNotNull(categories::getOrNull).take(limit)
            }
        }
        model =
            OperationCreateViewModel(
                history,
                GetFrequentlyUsedCategories(usage),
                CLOCK
            )
        models.put("creator", model)
        compose.setContent {
            val state by model.uiState.collectAsStateWithLifecycle()
            val density = LocalDensity.current
            CompositionLocalProvider(LocalDensity provides Density(density.density, fontScale)) {
                FMTheme(darkTheme = false) {
                    OperationCreateScreen(
                        state.createEditor,
                        state.offline,
                        model::onEvent,
                        onCreateCategory = onCreateCategory
                    )
                }
            }
        }
        compose.waitUntil {
            val state = model.uiState.value
            state.offline.initialSyncComplete &&
                state.createEditor?.frequentlyUsed?.size == usedCategoryIndices.size
        }
    }

    private fun assertKeyboardVisible() {
        compose.waitUntil(5000) {
            ViewCompat.getRootWindowInsets(
                compose.activity.window.decorView
            )?.isVisible(WindowInsetsCompat.Type.ime()) ==
                true
        }
    }

    @After fun cleanup() {
        compose.runOnIdle { models.clear() }
    }

    private class RecordingHistory :
        OperationHistoryStore,
        OperationHistoryRepository {
        override fun observeOperation(
            id: String
        ) = flowOf<Operation?>(null)
        override val context = MutableStateFlow(
            OfflineHistoryContext(
                initialSyncComplete = true,
                accountingStartedOn = LocalDate.of(2026, 1, 1),
                categories = CategoryKind.entries.flatMap { kind ->
                    (0..11).map {
                        val expense = kind == CategoryKind.Expense
                        val examples = previewOperationCategories().filter { category -> category.kind == kind }
                        val example = examples.getOrNull(it)
                        Category(
                            "${if (expense) "expense" else "income"}-$it",
                            example?.name ?: "Категория $it",
                            kind,
                            example?.icon
                                ?: CategoryIcon(if (expense) "OTHER" else "INCOME", if (expense) "📦" else "💰")
                        )
                    }
                }
            )
        )
        val created = mutableListOf<NewOperation>()
        override fun observeHistory(
            filter: OperationHistoryFilter,
            limit: Int
        ) = flowOf(OperationPage(emptyList(), null))
        override fun requestSync() = Unit
        override suspend fun create(
            operation: NewOperation,
            replacesRejectedId: String?
        ): com.firkat.fillin.feature.operationhistory.domain.repository.CreateOperationResult {
            created +=
                operation
            return com.firkat.fillin.feature.operationhistory.domain.repository.CreateOperationResult("created")
        }
        override suspend fun getOperations(
            limit: Int,
            cursor: Long?,
            filter: OperationHistoryFilter
        ): OperationPage = error("Unused")
        override suspend fun updateOperationAmount(
            id: String,
            version: Long,
            amount: java.math.BigDecimal
        ): Operation = error("Unused")
        override suspend fun refundPurchase(
            id: String,
            version: Long
        ) = Unit
    }

    companion object {
        private val CLOCK = Clock.fixed(Instant.parse("2026-10-24T05:00:00Z"), ZoneId.of("Asia/Almaty"))
    }
}
