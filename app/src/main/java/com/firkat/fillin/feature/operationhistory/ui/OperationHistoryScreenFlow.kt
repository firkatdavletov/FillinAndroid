package com.firkat.fillin.feature.operationhistory.ui

import androidx.compose.animation.EnterTransition
import androidx.compose.animation.ExitTransition
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.SnackbarHostState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalResources
import androidx.compose.ui.unit.Dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.navigation3.rememberViewModelStoreNavEntryDecorator
import androidx.navigation3.runtime.NavBackStack
import androidx.navigation3.runtime.NavKey
import androidx.navigation3.runtime.entryProvider
import androidx.navigation3.runtime.rememberDecoratedNavEntries
import androidx.navigation3.runtime.rememberSaveableStateHolderNavEntryDecorator
import androidx.navigation3.scene.SinglePaneSceneStrategy
import androidx.navigation3.scene.rememberNavigationEventState
import androidx.navigation3.scene.rememberSceneState
import androidx.navigation3.ui.NavDisplay
import com.firkat.fillin.feature.plannedoperations.domain.model.PlannedOperationType
import com.firkat.fillin.ui.component.SnackbarType
import com.firkat.fillin.ui.component.showSaldomiSnackbar
import kotlinx.coroutines.launch
import kotlinx.serialization.Serializable
import org.koin.compose.viewmodel.koinViewModel

@Serializable
internal sealed interface OperationHistoryDestination : NavKey {
    @Serializable
    data object List : OperationHistoryDestination

    @Serializable
    data class Details(val operationId: String) : OperationHistoryDestination
}

@Composable
internal fun OperationHistoryScreenFlow(
    backStack: NavBackStack<NavKey>,
    snackbarHostState: SnackbarHostState,
    bottomContentPadding: Dp,
    canWrite: Boolean,
    onCreateOperationClick: () -> Unit,
    onLinkSelected: (String) -> Unit,
    onOpenPlan: (PlannedOperationType, String) -> Unit,
    onDecideRemainder: (String, String) -> Unit,
    modifier: Modifier = Modifier,
    historyViewModel: OperationHistoryViewModel = koinViewModel()
) {
    val resources = LocalResources.current
    val snackbarScope = rememberCoroutineScope()
    val entries = rememberDecoratedNavEntries(
        backStack = backStack,
        entryDecorators = listOf(
            rememberSaveableStateHolderNavEntryDecorator(),
            rememberViewModelStoreNavEntryDecorator()
        ),
        entryProvider = entryProvider {
            entry(OperationHistoryDestination.List) {
                val state by historyViewModel.uiState.collectAsStateWithLifecycle()
                OperationHistoryScreen(
                    state = state,
                    onEvent = historyViewModel::onEvent,
                    onOperationClick = { id ->
                        if (backStack.lastOrNull() == OperationHistoryDestination.List) {
                            backStack.add(OperationHistoryDestination.Details(id))
                        }
                    },
                    onCreateOperationClick = onCreateOperationClick,
                    canWrite = canWrite,
                    bottomBarOverlap = bottomContentPadding,
                    parentHandlesTopInset = true
                )
            }
            entry<OperationHistoryDestination.Details> { destination ->
                val operationId = destination.operationId
                OperationDetailsRoute(
                    operationId = operationId,
                    readOnly = !canWrite,
                    onLinkSelected = { onLinkSelected(operationId) },
                    onOpenPlan = onOpenPlan,
                    onDecideRemainder = { targetKey -> onDecideRemainder(operationId, targetKey) },
                    onClose = {
                        if (backStack.lastOrNull() == destination) backStack.removeAt(backStack.lastIndex)
                    },
                    onResult = { result ->
                        if (backStack.lastOrNull() == destination) {
                            backStack.removeAt(backStack.lastIndex)
                            snackbarScope.launch {
                                snackbarHostState.showSaldomiSnackbar(
                                    resources.getString(result.outcome.historyMessage),
                                    type = SnackbarType.Success
                                )
                            }
                        }
                    }
                )
            }
        }
    )
    // The existing editor handles Back so it can confirm discarding changes.
    val strategies = remember { listOf(SinglePaneSceneStrategy<NavKey>()) }
    val scenes = rememberSceneState(entries, sceneStrategies = strategies, onBack = {})
    NavDisplay(
        sceneState = scenes,
        navigationEventState = rememberNavigationEventState(scenes),
        modifier = modifier.fillMaxSize(),
        transitionSpec = { EnterTransition.None togetherWith ExitTransition.None },
        popTransitionSpec = { EnterTransition.None togetherWith ExitTransition.None },
        predictivePopTransitionSpec = { EnterTransition.None togetherWith ExitTransition.None }
    )
}
