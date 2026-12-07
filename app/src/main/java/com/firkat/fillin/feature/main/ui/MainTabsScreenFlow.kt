package com.firkat.fillin.feature.main.ui

import android.content.res.Configuration.UI_MODE_NIGHT_YES
import androidx.annotation.StringRes
import androidx.compose.animation.EnterTransition
import androidx.compose.animation.ExitTransition
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.WindowInsetsSides
import androidx.compose.foundation.layout.absolutePadding
import androidx.compose.foundation.layout.consumeWindowInsets
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.only
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Tab
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.saveable.rememberSaveableStateHolder
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.painter.Painter
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.em
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.navigation3.runtime.NavKey
import androidx.navigation3.runtime.entryProvider
import androidx.navigation3.runtime.rememberNavBackStack
import androidx.navigation3.ui.NavDisplay
import com.firkat.fillin.R
import com.firkat.fillin.feature.dashboard.ui.FirkMoneyDashboardRoute
import com.firkat.fillin.feature.operationhistory.ui.OperationHistoryDestination
import com.firkat.fillin.feature.operationhistory.ui.OperationHistoryScreenFlow
import com.firkat.fillin.feature.plannedoperations.domain.model.PlannedOperationType
import com.firkat.fillin.feature.sync.ui.BudgetSyncViewModel
import com.firkat.fillin.fmdesignsystem.FMIcons
import com.firkat.fillin.fmdesignsystem.FMTheme
import com.firkat.fillin.fmdesignsystem.R as FMR
import com.firkat.fillin.ui.component.SaldomiSnackbarHost
import kotlinx.serialization.Serializable
import org.koin.compose.viewmodel.koinViewModel

@Serializable
internal enum class MainTab(@param:StringRes val label: Int) : NavKey {
    Dashboard(R.string.navigation_dashboard),
    History(R.string.navigation_history),
    Planned(R.string.navigation_planned),
    AddOperation(R.string.notice);

    val icon @Composable get() = when (this) {
        Dashboard -> FMIcons.Home
        History -> FMIcons.Operations
        Planned -> FMIcons.Plans
        AddOperation -> FMIcons.Add
    }
}

@Composable
internal fun MainTabsScreenFlow(
    snackbarHostState: SnackbarHostState,
    budgetId: String,
    readOnly: Boolean,
    onOperationLinkSelected: (String) -> Unit,
    onOpenOperationPlan: (PlannedOperationType, String) -> Unit,
    onDecideOperationRemainder: (String, String) -> Unit,
    modifier: Modifier = Modifier
) {
    val backStack = rememberNavBackStack(MainTab.Dashboard)
    val historyStack = key(budgetId) { rememberNavBackStack(OperationHistoryDestination.List) }
    val historyStateHolder = key(budgetId) { rememberSaveableStateHolder() }
    val syncViewModel: BudgetSyncViewModel = koinViewModel()
    val sync by syncViewModel.context.collectAsStateWithLifecycle()
    val canWrite = !readOnly && sync.canWrite
    val isRecording = backStack.last() == MainTab.AddOperation
    val selectedTab = backStack.last { it != MainTab.AddOperation } as MainTab
    val isOperationDetails = selectedTab == MainTab.History &&
        historyStack.last() is OperationHistoryDestination.Details
    val onRecordClick = {
        if (canWrite && backStack.last() != MainTab.AddOperation) backStack.add(MainTab.AddOperation)
    }
    LaunchedEffect(
        readOnly,
        sync.ready,
        canWrite,
        isRecording
    ) {
        if (isRecording && (readOnly || (sync.ready && !canWrite))) {
            backStack.removeAt(backStack.lastIndex)
        }
    }

    FMTheme(
        darkTheme = isSystemInDarkTheme()
    ) {
        Scaffold(
            modifier = modifier
                .fillMaxSize()
                .testTag("main_screen"),
            topBar = { if (!isOperationDetails) MainTabsTopBar() },
            bottomBar = {
                if (!isOperationDetails) {
                    MainTabsBottomBar(
                        selectedTab = selectedTab,
                        showRecordButton = canWrite && !isRecording,
                        onRecordClick = onRecordClick,
                        onProfileClick = {},
                        onTabClick = { tab ->
                            if (backStack.last() == MainTab.AddOperation) backStack.removeAt(backStack.lastIndex)
                            if (tab != backStack.last()) {
                                if (backStack.size > 1) backStack.removeAt(backStack.lastIndex)
                                if (tab != MainTab.Dashboard) backStack.add(tab)
                            }
                        }
                    )
                }
            },
            snackbarHost = { SaldomiSnackbarHost(hostState = snackbarHostState) },
            contentWindowInsets = WindowInsets.safeDrawing
        ) { padding ->
            val layoutDirection = LocalLayoutDirection.current
            val bottomContentPadding = padding.calculateBottomPadding()
            val contentModifier = if (isOperationDetails) {
                Modifier.fillMaxSize()
            } else {
                Modifier
                    .fillMaxSize()
                    .absolutePadding(
                        left = padding.calculateLeftPadding(layoutDirection),
                        top = padding.calculateTopPadding(),
                        right = padding.calculateRightPadding(layoutDirection)
                    )
                    .consumeWindowInsets(padding)
            }
            NavDisplay(
                modifier = contentModifier,
                backStack = backStack,
                onBack = { if (!isOperationDetails && backStack.size > 1) backStack.removeAt(backStack.lastIndex) },
                transitionSpec = { EnterTransition.None togetherWith ExitTransition.None },
                popTransitionSpec = { EnterTransition.None togetherWith ExitTransition.None },
                predictivePopTransitionSpec = { EnterTransition.None togetherWith ExitTransition.None },
                entryProvider = entryProvider {
                    entry(MainTab.Dashboard) {
                        FirkMoneyDashboardRoute(bottomContentPadding = bottomContentPadding)
                    }
                    entry(MainTab.History) {
                        historyStateHolder.SaveableStateProvider(MainTab.History.name) {
                            OperationHistoryScreenFlow(
                                backStack = historyStack,
                                snackbarHostState = snackbarHostState,
                                bottomContentPadding = if (isOperationDetails) 0.dp else bottomContentPadding,
                                canWrite = canWrite,
                                onCreateOperationClick = onRecordClick,
                                onLinkSelected = onOperationLinkSelected,
                                onOpenPlan = onOpenOperationPlan,
                                onDecideRemainder = onDecideOperationRemainder
                            )
                        }
                    }
                    listOf(MainTab.Planned, MainTab.AddOperation).forEach { tab ->
                        entry(tab) {
                            Box(
                                modifier = Modifier
                                    .fillMaxSize()
                                    .padding(bottom = bottomContentPadding)
                                    .padding(16.dp),
                                contentAlignment = Alignment.Center
                            ) {
                                Text(
                                    text = stringResource(tab.label),
                                    modifier = Modifier.testTag("main_tab_content"),
                                    style = MaterialTheme.typography.titleMedium,
                                    textAlign = TextAlign.Center
                                )
                            }
                        }
                    }
                }
            )
        }
    }
}

@Composable
private fun MainTabsTopBar(
    modifier: Modifier = Modifier
) {
    val colors = MaterialTheme.colorScheme
    Column(
        modifier = modifier
            .fillMaxWidth()
            .windowInsetsPadding(WindowInsets.safeDrawing.only(WindowInsetsSides.Top + WindowInsetsSides.Horizontal)),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Row(
            modifier = Modifier.widthIn(max = 1080.dp).fillMaxWidth().padding(horizontal = 16.dp).heightIn(min = 60.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Image(
                painter = painterResource(FMR.drawable.fm_launcher_foreground),
                contentDescription = null,
                modifier = Modifier.size(36.dp)
            )
            Text(
                text = stringResource(R.string.welcome_title),
                modifier = Modifier.weight(1f),
                style = FMTheme.typography.displayTitle.copy(
                    fontSize = 23.sp,
                    lineHeight = 25.sp,
                    letterSpacing = (-0.06).em
                )
            )
        }
        HorizontalDivider(
            modifier = Modifier.widthIn(max = 1080.dp).fillMaxWidth().padding(horizontal = 16.dp),
            color = colors.outlineVariant
        )
    }
}

@Composable
private fun MainTabsBottomBar(
    selectedTab: MainTab,
    showRecordButton: Boolean,
    onTabClick: (MainTab) -> Unit,
    onProfileClick: () -> Unit,
    onRecordClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val colors = MaterialTheme.colorScheme
    Box(
        modifier = modifier
            .fillMaxWidth()
            .windowInsetsPadding(WindowInsets.safeDrawing.only(WindowInsetsSides.Bottom + WindowInsetsSides.Horizontal))
            .padding(start = 8.dp, end = 8.dp, bottom = 12.dp),
        contentAlignment = Alignment.BottomCenter
    ) {
        Column(
            Modifier
                .widthIn(max = 420.dp)
                .fillMaxWidth()
        ) {
            if (showRecordButton) {
                FloatingActionButton(
                    onClick = onRecordClick,
                    modifier = Modifier
                        .align(Alignment.End)
                        .padding(end = 2.dp, bottom = 12.dp)
                        .testTag("record_operation_fab"),
                    shape = CircleShape,
                    containerColor = colors.primary,
                    contentColor = colors.onPrimary
                ) {
                    Icon(
                        painter = FMIcons.Add,
                        contentDescription = stringResource(R.string.notice),
                        modifier = Modifier.size(26.dp)
                    )
                }
            }
            Surface(
                modifier = Modifier.fillMaxWidth().testTag("main_tabs_bar"),
                shape = CircleShape,
                color = Color.Transparent,
                border = BorderStroke(1.dp, colors.outlineVariant)
            ) {
                Row(
                    modifier = Modifier
                        .background(MaterialTheme.colorScheme.background.copy(alpha = 0.9f))
                        .padding(5.dp)
                        .height(IntrinsicSize.Min)
                        .selectableGroup(),
                    horizontalArrangement = Arrangement.spacedBy(2.dp)
                ) {
                    MainTab.entries.filter { it != MainTab.AddOperation }.forEach { tab ->
                        val selected = tab == selectedTab
                        MainTabsBarItem(
                            label = stringResource(tab.label),
                            icon = if (selected && tab == MainTab.Dashboard) FMIcons.HomeSelected else tab.icon,
                            selected = selected,
                            onClick = { onTabClick(tab) },
                            modifier = Modifier.weight(1f).testTag("tab_${tab.name}")
                        )
                    }
                    MainTabsBarItem(
                        label = stringResource(R.string.navigation_profile),
                        icon = FMIcons.Profile,
                        selected = false,
                        onClick = onProfileClick,
                        modifier = Modifier.weight(1f).testTag("tab_Profile")
                    )
                }
            }
        }
    }
}

@Composable
private fun MainTabsBarItem(
    label: String,
    icon: Painter,
    selected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val colors = MaterialTheme.colorScheme
    Tab(
        selected = selected,
        onClick = onClick,
        modifier = modifier
            .fillMaxHeight()
            .heightIn(min = 52.dp)
            .clip(CircleShape)
            .background(if (selected) colors.secondaryContainer else Color.Transparent),
        selectedContentColor = colors.secondary,
        unselectedContentColor = colors.onSurfaceVariant
    ) {
        Column(
            modifier = Modifier.padding(horizontal = 1.dp, vertical = 3.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(3.dp)
        ) {
            Icon(painter = icon, contentDescription = null, modifier = Modifier.size(23.dp))
            Text(
                text = label,
                style = FMTheme.typography.button.copy(
                    fontSize = 12.sp,
                    lineHeight = 14.4.sp,
                    fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium
                ),
                textAlign = TextAlign.Center,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

@Preview(name = "Light", widthDp = 411)
@Preview(name = "Dark", widthDp = 411, uiMode = UI_MODE_NIGHT_YES)
@Preview(name = "Large text", widthDp = 320, fontScale = 2f)
@Composable
private fun MainTabsTopBarPreview() {
    FMTheme(darkTheme = isSystemInDarkTheme()) {
        MainTabsTopBar(
            modifier = Modifier.background(MaterialTheme.colorScheme.surface)
        )
    }
}

@Preview(name = "Dashboard", widthDp = 411)
@Preview(name = "Dashboard dark", widthDp = 411, uiMode = UI_MODE_NIGHT_YES)
@Preview(name = "Large text", widthDp = 320, fontScale = 2f)
@Preview(name = "Wide screen", widthDp = 840)
@Composable
private fun DashboardTabPreview() {
    MainTabsBottomBarPreview(MainTab.Dashboard)
}

@Preview(name = "Operations", widthDp = 411)
@Preview(name = "Operations dark", widthDp = 411, uiMode = UI_MODE_NIGHT_YES)
@Composable
private fun OperationsTabPreview() {
    MainTabsBottomBarPreview(MainTab.History)
}

@Preview(name = "Plans", widthDp = 411)
@Preview(name = "Plans dark", widthDp = 411, uiMode = UI_MODE_NIGHT_YES)
@Composable
private fun PlansTabPreview() {
    MainTabsBottomBarPreview(MainTab.Planned)
}

@Preview(name = "Record", widthDp = 411)
@Preview(name = "Record dark", widthDp = 411, uiMode = UI_MODE_NIGHT_YES)
@Composable
private fun RecordScreenBottomBarPreview() {
    MainTabsBottomBarPreview(MainTab.Dashboard, showRecordButton = false)
}

@Composable
private fun MainTabsBottomBarPreview(
    selectedTab: MainTab,
    showRecordButton: Boolean = true
) {
    FMTheme(darkTheme = isSystemInDarkTheme()) {
        MainTabsBottomBar(
            selectedTab = selectedTab,
            showRecordButton = showRecordButton,
            onTabClick = {},
            onProfileClick = {},
            onRecordClick = {},
            modifier = Modifier.background(MaterialTheme.colorScheme.surface)
        )
    }
}
