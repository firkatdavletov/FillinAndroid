package com.firkat.fillin.feature.plannedoperations.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListScope
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.SecondaryScrollableTabRow
import androidx.compose.material3.SecondaryTabRow
import androidx.compose.material3.Tab
import androidx.compose.material3.TabRowDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.em
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.firkat.fillin.R
import com.firkat.fillin.feature.plannedoperations.domain.model.PlannedOperation
import com.firkat.fillin.feature.plannedoperations.domain.model.PlannedOperationType
import com.firkat.fillin.feature.plannedoperations.domain.model.PlanningFrequency
import com.firkat.fillin.feature.plannedoperations.domain.model.PlanningRule
import com.firkat.fillin.fmdesignsystem.FMIcons
import com.firkat.fillin.fmdesignsystem.FMTheme
import java.time.LocalDate
import java.time.format.DateTimeFormatter
import java.util.Locale
import org.koin.compose.viewmodel.koinViewModel

internal val plansLocale: Locale = Locale.forLanguageTag("ru-RU")
private val plansDateFormat = DateTimeFormatter.ofPattern("d MMMM yyyy", plansLocale)

@Composable
internal fun MainPlansRoute(
    canWrite: Boolean,
    onEditRule: (PlanningRule) -> Unit,
    bottomBarOverlap: Dp,
    modifier: Modifier = Modifier,
    viewModel: MainPlansViewModel = koinViewModel()
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    MainPlansScreen(
        state = state,
        canWrite = canWrite,
        onEvent = viewModel::onEvent,
        onEditRule = onEditRule,
        modifier = modifier,
        bottomBarOverlap = bottomBarOverlap
    )
}

@Composable
internal fun MainPlansScreen(
    state: MainPlansUiState,
    canWrite: Boolean,
    onEvent: (MainPlansEvent) -> Unit,
    onEditRule: (PlanningRule) -> Unit,
    modifier: Modifier = Modifier,
    bottomBarOverlap: Dp = 0.dp
) {
    val upcomingListState = key(state.type) { rememberLazyListState() }
    val recurringListState = rememberLazyListState()
    val onRetry = { onEvent(MainPlansEvent.Retry) }

    BoxWithConstraints(
        modifier = modifier.fillMaxSize().testTag("main_plans_screen"),
        contentAlignment = Alignment.TopCenter
    ) {
        val wide = maxWidth > 700.dp
        val stackAmounts = maxWidth < 340.dp || LocalDensity.current.fontScale >= 1.5f
        val titleSize = (maxWidth.value * 0.048f).coerceIn(36f, 58f).sp
        val gutters = if (wide) 32.dp else 16.dp
        val listContentPadding = PaddingValues(bottom = 24.dp + bottomBarOverlap)
        Column(
            modifier = Modifier
                .padding(horizontal = gutters)
                .widthIn(max = 1080.dp)
                .fillMaxSize()
                .padding(top = if (wide) 32.dp else 22.dp)
        ) {
            Text(
                text = stringResource(R.string.planning_title),
                modifier = Modifier.semantics { heading() }.padding(bottom = if (wide) 24.dp else 10.dp),
                style = FMTheme.typography.displayTitle.copy(
                    fontSize = titleSize,
                    lineHeight = titleSize * 1.05f,
                    letterSpacing = (-0.055).em,
                    fontWeight = FontWeight.SemiBold
                )
            )
            PlansSectionTabs(
                selectedSection = state.section,
                onSectionSelected = { onEvent(MainPlansEvent.SectionSelected(it)) }
            )

            when (state.section) {
                PlansSection.Upcoming -> {
                    val onTypeSelected = { type: PlannedOperationType? ->
                        onEvent(MainPlansEvent.TypeSelected(type))
                    }
                    val visiblePlans = remember(state.upcoming, state.type) {
                        (state.upcoming as? PlansContent.Ready)?.items.orEmpty()
                            .filter { state.type == null || it.type == state.type }
                            .sortedBy { it.dueOn }
                    }
                    Row(
                        modifier = Modifier.weight(1f).padding(top = if (wide) 24.dp else 16.dp),
                        horizontalArrangement = Arrangement.spacedBy(if (wide) 32.dp else 0.dp)
                    ) {
                        if (wide) {
                            PlansUpcomingControls(
                                period = state.period,
                                formatDate = plansDateFormat,
                                selectedType = state.type,
                                onTypeSelected = onTypeSelected,
                                modifier = Modifier.weight(0.7f)
                            )
                        }
                        LazyColumn(
                            state = upcomingListState,
                            modifier = Modifier.weight(1.45f).fillMaxHeight().testTag("plans-upcoming-list"),
                            contentPadding = listContentPadding
                        ) {
                            if (!wide) {
                                item("controls") {
                                    PlansUpcomingControls(
                                        period = state.period,
                                        formatDate = plansDateFormat,
                                        selectedType = state.type,
                                        onTypeSelected = onTypeSelected,
                                        modifier = Modifier.padding(bottom = 16.dp)
                                    )
                                }
                            }
                            upcomingItems(
                                content = state.upcoming,
                                visiblePlans = visiblePlans,
                                type = state.type,
                                today = state.period.today,
                                formatDate = plansDateFormat,
                                wide = wide,
                                stackAmounts = stackAmounts,
                                onRetry = onRetry
                            )
                        }
                    }
                }

                PlansSection.Recurring -> {
                    LazyColumn(
                        state = recurringListState,
                        modifier = Modifier.widthIn(max = 720.dp).fillMaxWidth()
                            .weight(1f).padding(top = if (wide) 24.dp else 16.dp)
                            .testTag("plans-recurring-list"),
                        contentPadding = listContentPadding
                    ) {
                        recurringItems(
                            content = state.recurring,
                            formatDate = plansDateFormat,
                            wide = wide,
                            stackAmounts = stackAmounts,
                            onEditRule = onEditRule.takeIf { canWrite },
                            onRetry = onRetry
                        )
                    }
                }
            }
        }
    }
}

@Composable
internal fun PlansSectionTabs(
    selectedSection: PlansSection,
    onSectionSelected: (PlansSection) -> Unit,
    modifier: Modifier = Modifier
) {
    val colors = MaterialTheme.colorScheme
    SecondaryScrollableTabRow(
        selectedTabIndex = selectedSection.ordinal,
        modifier = modifier.fillMaxWidth(),
        edgePadding = 0.dp,
        minTabWidth = 0.dp,
        containerColor = colors.background,
        indicator = {
            TabRowDefaults.SecondaryIndicator(
                modifier = Modifier.tabIndicatorOffset(selectedSection.ordinal, matchContentSize = false),
                height = 2.dp,
                color = colors.secondary
            )
        },
        divider = { HorizontalDivider(color = colors.outlineVariant) }
    ) {
        PlansSection.entries.forEach { section ->
            Tab(
                selected = section == selectedSection,
                onClick = { onSectionSelected(section) },
                modifier = Modifier.heightIn(min = 48.dp),
                selectedContentColor = colors.secondary,
                unselectedContentColor = colors.onSurfaceVariant
            ) {
                Text(
                    text = stringResource(
                        when (section) {
                            PlansSection.Upcoming -> R.string.plans_upcoming
                            PlansSection.Recurring -> R.string.plans_recurring
                        }
                    ),
                    modifier = Modifier.padding(
                        start = if (section == PlansSection.Upcoming) 2.dp else 12.dp,
                        end = 12.dp,
                        top = 8.dp,
                        bottom = 8.dp
                    ),
                    style = FMTheme.typography.button
                )
            }
        }
    }
}

private val planTypes = listOf(null, PlannedOperationType.Expense, PlannedOperationType.Income)

@Composable
internal fun PlansUpcomingControls(
    period: PlansPeriod,
    formatDate: DateTimeFormatter,
    selectedType: PlannedOperationType?,
    onTypeSelected: (PlannedOperationType?) -> Unit,
    modifier: Modifier = Modifier
) {
    val colors = MaterialTheme.colorScheme
    val selectedIndex = planTypes.indexOf(selectedType)
    Column(modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(9.dp)) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Icon(
                painter = FMIcons.Plans,
                contentDescription = null,
                modifier = Modifier.size(18.dp),
                tint = colors.onSurfaceVariant
            )
            Text(
                text = stringResource(
                    R.string.plans_date_range,
                    formatDate.format(period.today),
                    formatDate.format(period.endInclusive)
                ),
                style = FMTheme.typography.status.copy(fontSize = 12.sp, lineHeight = 17.sp),
                color = colors.onSurfaceVariant
            )
        }
        SecondaryTabRow(
            selectedTabIndex = selectedIndex,
            modifier = Modifier.fillMaxWidth().border(1.dp, colors.outline),
            containerColor = colors.surfaceContainerLow,
            indicator = {
                TabRowDefaults.SecondaryIndicator(
                    modifier = Modifier.tabIndicatorOffset(selectedIndex, matchContentSize = false),
                    height = 2.dp,
                    color = colors.secondary
                )
            },
            divider = {}
        ) {
            planTypes.forEachIndexed { index, type ->
                val selected = type == selectedType
                Tab(
                    selected = selected,
                    onClick = { onTypeSelected(type) },
                    modifier = Modifier.heightIn(min = 48.dp)
                        .background(if (selected) colors.secondaryContainer else colors.surfaceContainerLow)
                        .drawBehind {
                            if (index > 0) {
                                val x = if (layoutDirection == LayoutDirection.Ltr) 0f else size.width
                                drawLine(colors.outlineVariant, Offset(x, 0f), Offset(x, size.height), 1.dp.toPx())
                            }
                        },
                    selectedContentColor = colors.secondary,
                    unselectedContentColor = colors.onSurfaceVariant
                ) {
                    Text(
                        text = stringResource(
                            when (type) {
                                null -> R.string.planned_operations_all
                                PlannedOperationType.Expense -> R.string.planned_operations_expenses
                                PlannedOperationType.Income -> R.string.planned_operations_incomes
                            }
                        ),
                        modifier = Modifier.padding(horizontal = 4.dp, vertical = 8.dp),
                        style = FMTheme.typography.button.copy(fontSize = 14.sp, lineHeight = 18.sp),
                        textAlign = TextAlign.Center
                    )
                }
            }
        }
    }
}

private fun LazyListScope.upcomingItems(
    content: PlansContent<PlannedOperation>,
    visiblePlans: List<PlannedOperation>,
    type: PlannedOperationType?,
    today: LocalDate,
    formatDate: DateTimeFormatter,
    wide: Boolean,
    stackAmounts: Boolean,
    onRetry: () -> Unit
) {
    when (content) {
        PlansContent.Loading -> item("loading") { PlansListStatus(stringResource(R.string.plans_loading)) }
        is PlansContent.Error -> item("error") {
            PlansListStatus(stringResource(content.error.messageResource), onRetry = onRetry)
        }
        is PlansContent.Ready -> {
            if (visiblePlans.isEmpty()) {
                item("empty") {
                    val filtered = content.items.isNotEmpty() && type != null
                    val title = when {
                        !filtered -> R.string.plans_empty_upcoming
                        type == PlannedOperationType.Income -> R.string.plans_empty_incomes
                        else -> R.string.plans_empty_expenses
                    }
                    PlansEmptyCard(
                        title = stringResource(title),
                        hint = stringResource(
                            if (filtered) R.string.plans_empty_filtered_hint else R.string.plans_empty_upcoming_hint
                        )
                    )
                }
            } else {
                val (overdue, upcoming) = visiblePlans.partition { it.dueOn < today }
                if (overdue.isNotEmpty()) {
                    upcomingSection(overdue, formatDate, overdue = true, wide, stackAmounts)
                }
                if (upcoming.isNotEmpty()) {
                    upcomingSection(upcoming, formatDate, overdue = false, wide, stackAmounts, overdue.isNotEmpty())
                }
            }
        }
    }
}

private fun LazyListScope.upcomingSection(
    plans: List<PlannedOperation>,
    formatDate: DateTimeFormatter,
    overdue: Boolean,
    wide: Boolean,
    stackAmounts: Boolean,
    separated: Boolean = false
) {
    item(key = "section-$overdue", contentType = "section") {
        Text(
            text = stringResource(if (overdue) R.string.plans_overdue else R.string.plans_scheduled),
            modifier = Modifier.semantics { heading() }
                .padding(top = if (separated) 24.dp else 0.dp, bottom = 9.dp),
            style = FMTheme.typography.button.copy(fontSize = 17.sp),
            color = if (overdue) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.onSurface
        )
    }
    plans.groupBy { it.dueOn }.entries.forEachIndexed { dayIndex, (date, items) ->
        item(key = "date-$date", contentType = "heading") {
            PlansListHeading(formatDate.format(date), separated = dayIndex > 0)
        }
        itemsIndexed(items, key = { _, plan -> plan.key }, contentType = { _, _ -> "plan" }) { index, plan ->
            if (index > 0) HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
            UpcomingPlanRow(plan, overdue, wide, stackAmounts)
        }
    }
}

private fun LazyListScope.recurringItems(
    content: PlansContent<PlanningRule>,
    formatDate: DateTimeFormatter,
    wide: Boolean,
    stackAmounts: Boolean,
    onEditRule: ((PlanningRule) -> Unit)?,
    onRetry: () -> Unit
) {
    when (content) {
        PlansContent.Loading -> item("loading") { PlansListStatus(stringResource(R.string.plans_loading)) }
        is PlansContent.Error -> item("error") {
            PlansListStatus(stringResource(content.error.messageResource), onRetry = onRetry)
        }
        is PlansContent.Ready -> {
            if (content.items.isEmpty()) {
                item("empty") {
                    PlansEmptyCard(
                        title = stringResource(R.string.plans_empty_recurring),
                        hint = stringResource(R.string.plans_empty_recurring_hint)
                    )
                }
            }
            val byFrequency = content.items.groupBy { it.frequency }
            PlanningFrequency.entries.filter { it in byFrequency }.forEachIndexed { groupIndex, frequency ->
                item(key = "frequency-${frequency.name}", contentType = "heading") {
                    PlansListHeading(stringResource(frequency.titleResource), separated = groupIndex > 0)
                }
                itemsIndexed(
                    byFrequency.getValue(frequency),
                    key = { _, rule -> rule.key },
                    contentType = { _, _ -> "rule" }
                ) { index, rule ->
                    if (index > 0) HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                    RecurringPlanRow(
                        rule = rule,
                        formatDate = formatDate,
                        wide = wide,
                        stackAmounts = stackAmounts,
                        onClick = onEditRule?.let { edit -> { edit(rule) } }
                    )
                }
            }
        }
    }
}
