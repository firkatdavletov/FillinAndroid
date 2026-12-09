package com.firkat.fillin.feature.operationhistory.ui

import android.content.Context
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.test.assertIsSelected
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.test.performTextInput
import androidx.lifecycle.ViewModelStore
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.firkat.fillin.R
import com.firkat.fillin.feature.categories.data.repository.OfflineCategoryUsageRepository
import com.firkat.fillin.feature.categories.domain.usecase.GetFrequentlyUsedCategories
import com.firkat.fillin.feature.operationhistory.data.OfflineTestEnvironment
import com.firkat.fillin.feature.operationhistory.data.SyntheticSyncApi
import com.firkat.fillin.feature.operationhistory.data.local.OperationDatabase
import com.firkat.fillin.feature.operationhistory.domain.model.OperationSyncStatus
import com.firkat.fillin.ui.component.FeatureScaffold
import com.firkat.fillin.ui.theme.FillinTheme
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class OfflineOperationEntryTest {
    @get:Rule val compose = createComposeRule()

    @Test fun createIncomeAndExpenseOfflineThenSynchronizeWithoutDuplicateRows() {
        val db = Room.inMemoryDatabaseBuilder(
            ApplicationProvider.getApplicationContext<Context>(),
            OperationDatabase::class.java
        ).build()
        val api = SyntheticSyncApi()
        val env = OfflineTestEnvironment(db, api)
        runBlocking { env.synchronizer.synchronize() }
        env.connectivity.online.value = false
        val model =
            OperationHistoryViewModel(
                env.repository,
                OfflineTestEnvironment.CLOCK
            )
        val store = ViewModelStore().apply { put("history", model) }
        var creator by mutableStateOf<OperationCreateViewModel?>(null)
        try {
            compose.setContent {
                val state by model.uiState.collectAsStateWithLifecycle()
                val createState = creator?.uiState?.collectAsStateWithLifecycle()?.value
                FillinTheme {
                    if (createState?.createEditor !=
                        null
                    ) {
                        OperationCreateScreen(createState.createEditor, createState.offline, creator!!::onEvent)
                    } else {
                        FeatureScaffold(R.string.operation_history_title) {
                            OperationHistoryScreen(state, model::onEvent)
                        }
                    }
                }
            }
            compose.waitUntil { model.uiState.value.offline.initialSyncComplete }
            compose.runOnIdle { creator = creatorViewModel(env).also { store.put("creator", it) } }
            compose.onNodeWithTag("operation-create-input").performTextInput("10.01")
            compose.onNodeWithTag("operation-create-all-categories").performScrollTo().performClick()
            compose.onNodeWithTag("operation-create-category-" + api.expenseCategory.id).performClick()
            compose.onNodeWithTag("operation-create-save").performScrollTo().performClick()
            compose.waitUntil {
                creator!!.uiState.value.createEditor == null && model.uiState.value.operations.size == 1
            }
            assertEquals(OperationSyncStatus.Pending, model.uiState.value.operations.single().syncStatus)
            compose.runOnIdle { creator = creatorViewModel(env).also { store.put("creator", it) } }
            compose.onNodeWithTag("operation-create-type-INCOME").performScrollTo().performClick().assertIsSelected()
            compose.onNodeWithTag("operation-create-input").performTextInput("100.02")
            compose.onNodeWithTag("operation-create-all-categories").performScrollTo().performClick()
            compose.onNodeWithTag("operation-create-category-" + api.incomeCategory.id).performClick()
            compose.onNodeWithTag("operation-create-save").performScrollTo().performClick()
            compose.waitUntil {
                creator!!.uiState.value.createEditor == null && model.uiState.value.operations.size == 2
            }
            assertEquals(0, api.postCount)
            assertEquals(List(2) { OperationSyncStatus.Pending }, model.uiState.value.operations.map { it.syncStatus })
            env.connectivity.online.value = true
            runBlocking { env.synchronizer.synchronize() }
            compose.waitUntil {
                model.uiState.value.operations
                    .all { it.syncStatus == OperationSyncStatus.Synced }
            }
            assertEquals(2, model.uiState.value.operations.size)
            assertEquals(2, api.received.size)
        } finally {
            compose.runOnIdle { store.clear() }
            db.close()
        }
    }
}

private fun creatorViewModel(
    env: OfflineTestEnvironment
): OperationCreateViewModel {
    val categories = object : com.firkat.fillin.feature.categories.domain.repository.CategoriesRepository {
        override fun observeCategories() = env.repository.context.map { it.categories }
        override suspend fun getCategories() = observeCategories().first()
        override suspend fun createCategory(
            name: String,
            kind: com.firkat.fillin.feature.categories.domain.model.CategoryKind,
            iconCode: String
        ) = error("Unused")
        override suspend fun updateCategory(
            id: String,
            name: String?,
            iconCode: String?
        ) = error("Unused")
        override suspend fun deleteCategory(
            id: String
        ) = error("Unused")
    }
    val usage = OfflineCategoryUsageRepository(env.database.categoryUsage(), categories)
    return OperationCreateViewModel(
        env.repository,
        GetFrequentlyUsedCategories(usage),
        OfflineTestEnvironment.CLOCK
    )
}
