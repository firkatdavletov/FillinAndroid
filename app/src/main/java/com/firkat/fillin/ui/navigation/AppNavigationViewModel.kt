package com.firkat.fillin.ui.navigation

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.firkat.fillin.feature.appaccess.domain.AppAccess
import com.firkat.fillin.feature.auth.domain.AuthRepository
import com.firkat.fillin.feature.auth.domain.AuthSession
import com.firkat.fillin.feature.budgetprofile.data.ActiveBudgetManager
import com.firkat.fillin.feature.budgetsetup.domain.ActiveBudgetCheck
import com.firkat.fillin.feature.budgetsetup.domain.BudgetSetupMode
import com.firkat.fillin.feature.budgetsetup.ui.interactor.SetupAuthTarget
import com.firkat.fillin.feature.budgetsetup.ui.interactor.SetupPage
import com.firkat.fillin.feature.categories.domain.model.CategoryKind
import com.firkat.fillin.feature.createfirstaccount.ui.FirstAccountSourceScreen
import com.firkat.fillin.feature.launch.presentation.LaunchDestination
import com.firkat.fillin.feature.main.ui.AppDestination
import com.firkat.fillin.feature.operationhistory.domain.repository.CreateOperationResult
import com.firkat.fillin.feature.plannedoperations.domain.model.PlannedOperationType
import kotlin.time.TimeMark
import kotlin.time.TimeSource
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.filterNotNull
import kotlinx.coroutines.launch

internal data class NewOperationPlanOffer(val operationId: String, val scopeId: String, val started: TimeMark)

@Deprecated("Don't use this viewmodel")
class AppNavigationViewModel(
    private val auth: AuthRepository,
    private val savedState: SavedStateHandle,
    private val budgetCheck: ActiveBudgetCheck,
    private val access: AppAccess? = null,
    private val activeBudget: ActiveBudgetManager? = null
) : ViewModel() {
    private val entries = mutableStateListOf<AppRoute>()
    val backStack: List<AppRoute> get() = entries
    internal var pendingPlanOffer by mutableStateOf<NewOperationPlanOffer?>(null)
        private set
    private val resolving = MutableStateFlow(true)
    val resolvingBudget = resolving.asStateFlow()
    private var lastBudgetStatus: ActiveBudgetCheck.Status? = null
    private var receivedReadiness = false
    private var accountChanged = false
    private var budgetReady = false
    private var checkedSession: AuthSession? = null
    internal var mainDestination by mutableStateOf(
        AppDestination.entries.firstOrNull { it.name == savedState.get<String>("main_destination") }
            ?: AppDestination.Dashboard
    )
        private set
    private var setupActive: Boolean
        get() = savedState["setup_active"] ?: false
        set(value) {
            savedState["setup_active"] = value
        }
    private var setupAuth: String?
        get() = savedState["setup_auth"]
        set(value) {
            savedState["setup_auth"] = value
        }
    var setupFromProfile: Boolean
        get() = savedState["setup_from_profile"] ?: false
        private set(value) {
            savedState["setup_from_profile"] = value
        }

    val cloudAllowed get() = access?.cloudAllowed != false
    private val readOnly get() =
        !cloudAllowed &&
            activeBudget
                ?.active
                ?.value
                ?.profile
                ?.firebaseUid != null

    init {
        viewModelScope.launch {
            budgetCheck.status.filterNotNull().collect(::onBudgetStatusChanged)
        }
    }

    fun closeRestrictedRoutes() {
        if (access?.initialized?.value == false || cloudAllowed) return
        setupAuth = null
        val setupIndex = entries.indexOfFirst { it.isBudgetSetup() }
        if (setupActive && setupIndex >= 0) {
            while (entries.lastIndex > setupIndex) entries.removeAt(entries.lastIndex)
            showSetupPage(SetupPage.Create)
            return
        }
        val firstRestricted =
            entries.indexOfFirst {
                it is AppRoute.Auth ||
                    it == AppRoute.AccountMethods ||
                    it == AppRoute.CloudSync ||
                    it == AppRoute.FamilyAccess ||
                    it == AppRoute.BudgetSetupList ||
                    it == AppRoute.BudgetSetupJoin ||
                    (
                        readOnly &&
                            it !is AppRoute.OperationDetails &&
                            it != AppRoute.Categories &&
                            it != AppRoute.Profile &&
                            it != AppRoute.Main &&
                            it !is AppRoute.CreateFirstAccount &&
                            !it.isBudgetSetup() &&
                            it !is AppRoute.ForecastDetails &&
                            it !is AppRoute.DailyLimitDetails
                        )
            }
        if (firstRestricted == 0) {
            if (budgetReady) openMain() else openFirstAccountFromCurrentScreen()
        } else if (firstRestricted > 0) {
            while (entries.size > firstRestricted) entries.removeAt(entries.lastIndex)
        }
    }

    val configuringBudget: Boolean get() = setupActive

    internal fun selectMainDestination(
        destination: AppDestination
    ) {
        cancelPlanOffer()
        mainDestination = destination
        savedState["main_destination"] = destination.name
    }

    fun openBudgetCreation() {
        if (entries.lastOrNull() != AppRoute.Profile || !budgetReady || resolving.value) return
        cancelPlanOffer()
        setupFromProfile = true
        setupAuth = null
        setupActive = true
        entries.add(AppRoute.BudgetSetup(BudgetSetupMode.Local))
    }

    fun openForecast(
        scopeId: String
    ) = openMainDestination(AppRoute.ForecastDetails(scopeId))

    fun openDailyLimit(
        scopeId: String
    ) {
        if (entries.lastOrNull() == AppRoute.Main) entries.add(AppRoute.DailyLimitDetails(scopeId))
    }

    fun authenticateForSetup(
        target: SetupAuthTarget
    ) {
        if (entries.isEmpty() || !cloudAllowed || !setupActive ||
            auth.session.value is AuthSession.Authenticated
        ) {
            return
        }
        setupAuth = target.name
        if (entries.last() !is AppRoute.Auth) entries.add(AppRoute.Auth())
    }

    fun showSetupPage(
        page: SetupPage
    ) {
        val currentRoute = entries.lastOrNull() ?: return
        if (!setupActive || !currentRoute.isBudgetSetup() || (!cloudAllowed && page != SetupPage.Create)) return
        val route =
            when (page) {
                SetupPage.Create -> AppRoute.BudgetSetup(BudgetSetupMode.Local)
                SetupPage.List -> AppRoute.BudgetSetupList
                SetupPage.Join -> AppRoute.BudgetSetupJoin
            }
        if (currentRoute != route) entries[entries.lastIndex] = route
    }

    /** Returns true if the activity should close after leaving initial setup. */
    fun exitSetup(): Boolean {
        if (!setupActive || entries.lastOrNull()?.isBudgetSetup() != true) return false
        val returnToProfile = setupFromProfile
        clearSetup()
        if (returnToProfile) {
            if (budgetReady) entries.removeAt(entries.lastIndex) else openSetup(BudgetSetupMode.Local)
        }
        return !returnToProfile
    }

    fun finishSetup() {
        if (!setupActive || entries.lastOrNull()?.isBudgetSetup() != true) return
        budgetChosen()
        budgetCheck.recheckAfterSetup()
    }

    private fun clearSetup() {
        setupActive = false
        setupAuth = null
        setupFromProfile = false
    }

    private fun resumeSetup() {
        val target = setupAuth
        setupAuth = null
        showSetupRoot(
            if (target ==
                SetupAuthTarget.Join.name
            ) {
                AppRoute.BudgetSetupJoin
            } else {
                AppRoute.BudgetSetup(BudgetSetupMode.Cloud)
            }
        )
    }

    private fun showSetupRoot(
        route: AppRoute
    ) {
        if (setupFromProfile) {
            if (AppRoute.Profile in entries) {
                while (entries.last() != AppRoute.Profile) entries.removeAt(entries.lastIndex)
            } else {
                openMain()
                entries.add(AppRoute.Profile)
            }
            entries.add(route)
        } else {
            replaceWith(route)
        }
    }

    private fun onBudgetStatusChanged(
        state: ActiveBudgetCheck.Status
    ) {
        val session = state.attempt.session
        if (state == lastBudgetStatus || session != auth.session.value) return
        val uid = (session as? AuthSession.Authenticated)?.user?.uid
        val previousAttempt = lastBudgetStatus?.attempt
        if (previousAttempt !== state.attempt) {
            val previousUid = (previousAttempt?.session as? AuthSession.Authenticated)?.user?.uid
            if (uid == null && previousUid != null) {
                clearSetup()
                selectMainDestination(AppDestination.Dashboard)
                entries.clear()
            }
            // A local budget can open while Firebase is still restoring the startup session.
            if (previousAttempt?.session == AuthSession.Loading && session is AuthSession.EmailVerificationRequired &&
                cloudAllowed && entries.lastOrNull() !is AppRoute.Auth
            ) {
                entries.clear()
            }
            accountChanged = uid != previousUid
            receivedReadiness = false
        }
        lastBudgetStatus = state
        resolving.value = state is ActiveBudgetCheck.Status.Checking
        checkedSession = session.takeUnless { state is ActiveBudgetCheck.Status.Checking }
        budgetReady = state is ActiveBudgetCheck.Status.Checked && state.budgetReady
        if (entries.isEmpty()) return

        when (state) {
            is ActiveBudgetCheck.Status.Checking -> Unit

            is ActiveBudgetCheck.Status.Failed -> {
                if (cloudAllowed) {
                    clearSetup()
                    replaceWith(AppRoute.Auth())
                } else {
                    openSetup(BudgetSetupMode.Local)
                }
            }

            is ActiveBudgetCheck.Status.Checked -> {
                onBudgetChecked(uid != null, !receivedReadiness, accountChanged)
                receivedReadiness = true
            }
        }
    }

    internal fun navigateFromLaunch(destination: LaunchDestination) {
        val result = budgetCheck.status.value ?: return
        if (result is ActiveBudgetCheck.Status.Checking || entries.isNotEmpty() ||
            result.attempt.session != auth.session.value
        ) return
        // The launch effect can arrive before the navigation model receives the budget status.
        onBudgetStatusChanged(result)
        val confirmation = (destination as? LaunchDestination.EmailConfirmation)?.takeIf { cloudAllowed }
        if (result is ActiveBudgetCheck.Status.Failed) {
            clearSetup()
        } else {
            receivedReadiness = true
            if (setupActive) {
                when {
                    result.attempt.session is AuthSession.Authenticated && setupAuth != null && cloudAllowed -> resumeSetup()
                    confirmation != null && setupAuth == null -> {
                        clearSetup()
                        replaceWith(AppRoute.Auth(confirmation.email))
                    }
                    else -> restoreSetup(confirmation?.email)
                }
                return
            }
        }
        when (destination) {
            LaunchDestination.Main -> openMain()
            LaunchDestination.CreateFirstAccount -> openFirstAccount(FirstAccountSourceScreen.Launch)
            LaunchDestination.Auth, is LaunchDestination.EmailConfirmation -> when {
                cloudAllowed -> replaceWith(AppRoute.Auth(confirmation?.email))
                budgetReady -> openMain()
                else -> openFirstAccount(FirstAccountSourceScreen.Launch)
            }
        }
    }

    private fun onBudgetChecked(
        authenticated: Boolean,
        first: Boolean,
        accountChanged: Boolean
    ) {
        val route = entries.last()
        when {
            budgetReady && route is AppRoute.CreateFirstAccount -> onFirstAccountCreated(route)

            first && setupActive -> {
                if (authenticated && setupAuth != null && cloudAllowed) {
                    resumeSetup()
                } else if (!setupFromProfile &&
                    budgetReady &&
                    setupAuth == null &&
                    authenticated &&
                    route == AppRoute.BudgetSetup(BudgetSetupMode.Local)
                ) {
                    budgetChosen()
                }
            }

            first && authenticated && (accountChanged || route is AppRoute.Auth) -> {
                if (budgetReady) openMain() else openFirstAccountFromCurrentScreen()
            }

            budgetReady && !setupFromProfile && route.isBudgetSetup() && setupAuth == null -> budgetChosen()

            !budgetReady &&
                (
                    route is AppRoute.ForecastDetails ||
                        route is AppRoute.OperationDetails ||
                        route is AppRoute.OperationPlanLinkBottomSheet ||
                        route is AppRoute.PlanPaymentRemainder ||
                        route is AppRoute.PlannedOperationBottomSheet ||
                        route is AppRoute.PlanningRuleEditor ||
                        route is AppRoute.EditCategory ||
                        route is AppRoute.BudgetEdit ||
                        route in listOf(
                            AppRoute.Main,
                            AppRoute.Profile,
                            AppRoute.OperationCreate,
                            AppRoute.Categories,
                            AppRoute.FamilyAccess,
                            AppRoute.CloudSync
                        )
                    ) -> openSetup(BudgetSetupMode.Local)
        }
    }

    private fun restoreSetup(confirmationEmail: String?) {
        if (setupFromProfile) {
            showSetupRoot(AppRoute.BudgetSetup(BudgetSetupMode.Local))
        } else if (budgetReady && confirmationEmail == null) {
            replaceWith(AppRoute.Main)
            clearSetup()
            return
        } else {
            replaceWith(AppRoute.BudgetSetup(BudgetSetupMode.Local))
        }
        if (setupAuth != null && cloudAllowed) entries.add(AppRoute.Auth(confirmationEmail))
    }

    private fun budgetChosen() {
        selectMainDestination(AppDestination.Dashboard)
        clearSetup()
        openMain()
    }

    fun openAuthentication() {
        if (!cloudAllowed) return
        if (auth.session.value is AuthSession.Authenticated) {
            openAccountMethods()
            return
        }
        if (entries.lastOrNull() in listOf(
                AppRoute.Main,
                AppRoute.Profile,
                AppRoute.FamilyAccess,
                AppRoute.CloudSync
            ) &&
            auth.session.value !is AuthSession.Authenticated
        ) {
            entries.add(AppRoute.Auth())
        }
    }

    fun openAccountMethods() {
        if (cloudAllowed &&
            entries.lastOrNull() in listOf(AppRoute.Main, AppRoute.Profile, AppRoute.FamilyAccess, AppRoute.CloudSync)
        ) {
            entries.add(AppRoute.AccountMethods)
        }
    }

    fun openCategories() {
        openMainDestination(AppRoute.Categories, additionalSource = AppRoute.Profile)
    }

    fun openCategoryEditor(
        budgetScopeId: String,
        categoryId: String? = null
    ) {
        if (!readOnly && entries.lastOrNull() == AppRoute.Categories && budgetReady && !resolving.value) {
            entries.add(AppRoute.EditCategory(budgetScopeId, categoryId))
        }
    }

    fun openOperationCategoryEditor(
        budgetScopeId: String,
        kind: CategoryKind
    ) {
        if (!readOnly && entries.lastOrNull() == AppRoute.OperationCreate && budgetReady && !resolving.value) {
            entries.add(AppRoute.EditCategory(budgetScopeId, categoryId = null, lockedKind = kind))
        }
    }

    fun dismissCategoryEditor(
        route: AppRoute.EditCategory
    ) {
        if (entries.lastOrNull() == route) back()
    }

    fun openFamilyAccess() {
        if (cloudAllowed) openMainDestination(AppRoute.FamilyAccess, additionalSource = AppRoute.Profile)
    }

    fun openCloudSync() {
        if (cloudAllowed) openMainDestination(AppRoute.CloudSync, additionalSource = AppRoute.Profile)
    }

    fun openOperationCreate() = openMainDestination(AppRoute.OperationCreate)

    fun openOperationDetails(
        operationId: String,
        resultKey: String,
        budgetScopeId: String
    ) = openMainDestination(AppRoute.OperationDetails(operationId, resultKey, budgetScopeId))

    fun openProfile() = openMainDestination(AppRoute.Profile)

    fun openBudgetEdit(
        budgetId: String
    ) {
        if (entries.lastOrNull() == AppRoute.Profile) {
            openMainDestination(AppRoute.BudgetEdit(budgetId), additionalSource = AppRoute.Profile)
        }
    }

    fun closeBudgetEdit(
        route: AppRoute.BudgetEdit
    ) {
        if (entries.lastOrNull() == route) back()
    }

    /** Ignores callbacks from a sheet that is already exiting or belongs to an old budget. */
    fun dismissOperationDetails(
        route: AppRoute.OperationDetails
    ): Boolean {
        if (entries.lastOrNull() != route) return false
        back()
        return true
    }

    fun operationCreated(
        result: CreateOperationResult,
        scopeId: String
    ) {
        if (entries.lastOrNull() != AppRoute.OperationCreate) return
        back()
        if (entries.lastOrNull() == AppRoute.Main && !readOnly) {
            pendingPlanOffer = NewOperationPlanOffer(result.operationId, scopeId, TimeSource.Monotonic.markNow())
        }
    }

    internal fun finishPlanOffer(
        request: NewOperationPlanOffer,
        canShow: Boolean
    ) {
        if (pendingPlanOffer !== request) return
        pendingPlanOffer = null
        if (canShow) openMainDestination(AppRoute.OperationPlanLinkBottomSheet(request.operationId, request.scopeId))
    }

    internal fun cancelPlanOffer() {
        pendingPlanOffer = null
    }

    fun openOperationPlanPicker(
        route: AppRoute.OperationDetails
    ) {
        if (!readOnly &&
            entries.lastOrNull() == route
        ) {
            entries.add(AppRoute.OperationPlanPicker(route.operationId, route.budgetScopeId))
        }
    }

    internal fun openOperationPlanPicker(
        operationId: String,
        budgetScopeId: String
    ) = openMainDestination(AppRoute.OperationPlanPicker(operationId, budgetScopeId))

    internal fun openOperationPaymentRemainder(
        operationId: String,
        budgetScopeId: String,
        targetKey: String
    ) = openMainDestination(AppRoute.PlanPaymentRemainder(operationId, budgetScopeId, targetKey))

    fun openDetailsPlanningRule(
        route: AppRoute.OperationDetails,
        type: PlannedOperationType,
        ruleId: String
    ) {
        if (!readOnly && entries.lastOrNull() == route && budgetReady && !resolving.value) {
            entries.add(AppRoute.PlanningRuleEditor(route.budgetScopeId, type, ruleId))
        }
    }

    internal fun openPaymentRemainder(
        source: AppRoute,
        operationId: String,
        budgetScopeId: String,
        targetKey: String
    ) {
        if (readOnly || entries.lastOrNull() != source) return
        val route = AppRoute.PlanPaymentRemainder(operationId, budgetScopeId, targetKey)
        if (source is AppRoute.OperationDetails) {
            entries.add(route)
        } else {
            entries[entries.lastIndex] = route
        }
    }

    internal fun dismissPaymentRemainder(
        route: AppRoute.PlanPaymentRemainder
    ) {
        if (entries.lastOrNull() == route) back()
    }

    fun dismissOperationPlanLink(
        route: AppRoute.OperationPlanLinkBottomSheet
    ): Boolean {
        if (entries.lastOrNull() != route) return false
        back()
        return true
    }

    fun dismissPlanningRuleEditor(
        route: AppRoute.PlanningRuleEditor
    ) {
        if (entries.lastOrNull() == route) back()
    }

    fun openPlanningRuleEditor(
        type: PlannedOperationType,
        budgetScopeId: String,
        ruleId: String?
    ) = openMainDestination(AppRoute.PlanningRuleEditor(budgetScopeId, type, ruleId))

    fun openPlannedOperationBottomSheet(
        type: PlannedOperationType,
        budgetScopeId: String
    ) = openMainDestination(AppRoute.PlannedOperationBottomSheet(type, budgetScopeId))

    fun dismissPlannedOperationBottomSheet(
        route: AppRoute.PlannedOperationBottomSheet
    ) {
        if (entries.lastOrNull() == route) back()
    }

    private fun openMainDestination(
        route: AppRoute,
        additionalSource: AppRoute? = null
    ) {
        cancelPlanOffer()
        if (readOnly &&
            route !is AppRoute.ForecastDetails &&
            route !is AppRoute.DailyLimitDetails &&
            route !is AppRoute.OperationDetails &&
            route != AppRoute.Categories &&
            route != AppRoute.Profile
        ) {
            return
        }
        val source = entries.lastOrNull() ?: return
        if ((source == AppRoute.Main || source == additionalSource) && budgetReady && !resolving.value) {
            entries.add(route)
        }
    }

    fun continueAsGuest() {
        if (entries.lastOrNull() !is AppRoute.Auth || checkedSession != auth.session.value) return
        if (setupActive && setupAuth != null) {
            setupAuth = null
            if (entries.size > 1) entries.removeAt(entries.lastIndex)
            return
        }
        if (budgetReady) openMain() else openFirstAccount(FirstAccountSourceScreen.AuthenticationFlow)
    }

    internal fun continueAsGuestFromConfirmation(): Boolean {
        if (entries.lastOrNull() !is AppRoute.Auth) return false
        if (!setupActive || setupAuth == null) {
            continueAsGuest()
            return false
        }
        setupAuth = null
        showSetupRoot(AppRoute.BudgetSetup(BudgetSetupMode.Local))
        return true
    }

    fun continueWithAccount() {
        if (entries.lastOrNull() !is AppRoute.Auth ||
            checkedSession != auth.session.value ||
            auth.session.value !is AuthSession.Authenticated
        ) {
            return
        }
        if (setupActive && setupAuth != null) {
            resumeSetup()
            return
        }
        if (budgetReady) openMain() else openFirstAccount(FirstAccountSourceScreen.AuthenticationFlow)
    }

    fun back() {
        cancelPlanOffer()
        val route = entries.lastOrNull() ?: return
        if (route.isBudgetSetup()) {
            exitSetup()
            return
        }
        if (setupActive && route is AppRoute.Auth && setupAuth != null) setupAuth = null
        if (entries.size > 1) entries.removeAt(entries.lastIndex)
    }

    internal fun openSetup(
        mode: BudgetSetupMode
    ) {
        clearSetup()
        setupActive = true
        replaceWith(AppRoute.BudgetSetup(mode))
    }

    private fun openFirstAccountFromCurrentScreen() {
        val sourceScreen = if (entries.lastOrNull() is AppRoute.Auth) {
            FirstAccountSourceScreen.AuthenticationFlow
        } else {
            FirstAccountSourceScreen.Main
        }
        openFirstAccount(sourceScreen)
    }

    private fun openFirstAccount(
        sourceScreen: FirstAccountSourceScreen
    ) {
        if (entries.lastOrNull() is AppRoute.CreateFirstAccount) return
        clearSetup()
        replaceWith(AppRoute.CreateFirstAccount(sourceScreen))
    }

    internal fun switchAccountFromFirstAccount(
        source: AppRoute.CreateFirstAccount
    ) {
        if (entries.lastOrNull() == source && source.sourceScreen == FirstAccountSourceScreen.Launch) {
            replaceWith(AppRoute.Auth())
        }
    }

    internal fun onFirstAccountCreated(
        source: AppRoute.CreateFirstAccount
    ) {
        if (entries.lastOrNull() !== source) return
        budgetChosen()
        budgetCheck.recheckAfterSetup()
    }

    internal fun openMain() {
        cancelPlanOffer()
        if (AppRoute.Main in entries) {
            while (entries.last() != AppRoute.Main) entries.removeAt(entries.lastIndex)
        } else {
            replaceWith(AppRoute.Main)
        }
    }

    internal fun replaceWith(
        route: AppRoute
    ) {
        cancelPlanOffer()
        entries.clear()
        entries.add(route)
    }
}
