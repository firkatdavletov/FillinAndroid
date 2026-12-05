package com.firkat.fillin.ui.navigation

import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModelStore
import androidx.lifecycle.viewModelScope
import com.firkat.fillin.feature.appaccess.domain.AppAccess
import com.firkat.fillin.feature.appaccess.domain.AppMode
import com.firkat.fillin.feature.auth.domain.AuthRepository
import com.firkat.fillin.feature.auth.domain.AuthSession
import com.firkat.fillin.feature.auth.domain.AuthUser
import com.firkat.fillin.feature.budgetsetup.domain.ActiveBudgetCheck
import com.firkat.fillin.feature.budgetsetup.domain.ActiveBudgetReadiness
import com.firkat.fillin.feature.budgetsetup.domain.BudgetSetupMode
import com.firkat.fillin.feature.budgetsetup.domain.LocalBudgetRestorer
import com.firkat.fillin.feature.budgetsetup.ui.interactor.SetupAuthTarget
import com.firkat.fillin.feature.budgetsetup.ui.interactor.SetupPage
import com.firkat.fillin.feature.createfirstaccount.ui.FirstAccountSourceScreen
import com.firkat.fillin.feature.launch.presentation.LaunchViewModel
import com.firkat.fillin.feature.main.ui.AppDestination
import com.firkat.fillin.feature.plannedoperations.domain.model.PlannedOperationType
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.NonCancellable
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runCurrent
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import kotlinx.coroutines.withContext
import org.junit.After
import org.junit.Assert.*
import org.junit.Before
import org.junit.Test

@OptIn(ExperimentalCoroutinesApi::class)
class AppNavigationViewModelTest {
    private val firstAccountFromLaunch = AppRoute.CreateFirstAccount(FirstAccountSourceScreen.Launch)
    private val firstAccountFromAuth = AppRoute.CreateFirstAccount(FirstAccountSourceScreen.AuthenticationFlow)
    private val models = ViewModelStore()
    private val launchModels = mutableMapOf<AppNavigationViewModel, LaunchViewModel>()
    private val observingLaunch = mutableSetOf<AppNavigationViewModel>()

    @Before fun setup() = Dispatchers.setMain(StandardTestDispatcher())

    @After fun cleanup() {
        models.clear()
        Dispatchers.resetMain()
    }

    @Test fun `forecast opens once from Main and Back restores Main`() = runTest {
        val model = model(FakeAuth(AuthSession.Anonymous)) { true }
        model.onLaunchShown()
        runCurrent()
        model.openForecast("local-budget")
        model.openForecast("local-budget")
        assertEquals(listOf(AppRoute.Main, AppRoute.ForecastDetails("local-budget")), model.backStack)
        model.back()
        assertEquals(listOf(AppRoute.Main), model.backStack)
    }

    @Test fun `cold launch without a budget waits for Firebase before showing first account`() = runTest {
        val auth = FakeAuth(AuthSession.Loading)
        var reads = 0
        val model = model(auth) {
            reads++
            false
        }
        assertTrue(model.backStack.isEmpty())
        model.onLaunchShown()
        runCurrent()
        assertTrue(model.backStack.isEmpty())
        assertEquals(1, reads)
        auth.session.value = AuthSession.Authenticated(USER)
        runCurrent()
        assertEquals(listOf(firstAccountFromLaunch), model.backStack)
        assertEquals(1, reads)
    }

    @Test fun `cold launch without a user opens the created local budget`() = runTest {
        for (session in listOf(AuthSession.Anonymous, AuthSession.Unavailable)) {
            val model = model(FakeAuth(session)) { true }
            model.onLaunchShown()
            runCurrent()
            assertEquals(listOf(AppRoute.Main), model.backStack)
        }
    }

    @Test fun `switching account replaces the launch form with Auth once`() = runTest {
        val model = model(FakeAuth(AuthSession.Authenticated(USER)), MutableStateFlow(false)) { false }
        model.onLaunchShown()
        runCurrent()
        assertEquals(listOf(firstAccountFromLaunch), model.backStack)

        model.switchAccountFromFirstAccount(firstAccountFromLaunch)
        model.switchAccountFromFirstAccount(firstAccountFromLaunch)
        model.back()
        assertEquals(listOf(AppRoute.Auth()), model.backStack)

        model.continueAsGuest()
        model.switchAccountFromFirstAccount(firstAccountFromAuth)
        assertEquals(listOf(firstAccountFromAuth), model.backStack)
    }

    @Test fun `empty device opens Auth and guest continues to first account`() = runTest {
        val model = model(FakeAuth()) { false }
        model.onLaunchShown()
        runCurrent()
        assertEquals(listOf(AppRoute.Auth()), model.backStack)
        model.continueAsGuest()
        assertEquals(listOf(firstAccountFromAuth), model.backStack)
    }

    @Test fun `restored unverified session opens confirmation with or without a local budget`() = runTest {
        val email = "pending@example.test"
        val session = AuthSession.EmailVerificationRequired(USER.copy(email = email, emailVerified = false))
        for (hasBudget in listOf(false, true)) {
            val auth = FakeAuth(AuthSession.Loading)
            val model = model(auth) { hasBudget }
            model.onLaunchShown()
            runCurrent()
            auth.session.value = session
            runCurrent()
            assertEquals(listOf(AppRoute.Auth(email)), model.backStack)
            model.continueAsGuestFromConfirmation()
            val guestRoute = if (hasBudget) AppRoute.Main else firstAccountFromAuth
            assertEquals(listOf(guestRoute), model.backStack)
        }
    }

    @Test fun `offline mode opens the local budget for an unverified session`() = runTest {
        val auth = FakeAuth(AuthSession.EmailVerificationRequired(USER.copy(emailVerified = false)))
        val access = object : AppAccess {
            override val mode = MutableStateFlow(AppMode.OfflineFree)
        }
        val model = model(auth, access = access) { true }
        model.onLaunchShown()
        runCurrent()
        assertEquals(listOf(AppRoute.Main), model.backStack)
    }

    @Test fun `stack stays empty until the host applies the launch effect`() = runTest {
        val model = model(FakeAuth()) { true }
        model.launch.start()
        runCurrent()
        assertTrue(model.backStack.isEmpty())

        model.navigateFromLaunch(model.launch.effects.first().destination)
        assertEquals(listOf(AppRoute.Main), model.backStack)
    }

    @Test fun `Main closes if the local budget becomes unavailable while Firebase restores`() = runTest {
        val ready = MutableStateFlow(true)
        val model = model(FakeAuth(AuthSession.Loading), ready) { true }
        model.onLaunchShown()
        runCurrent()
        assertEquals(listOf(AppRoute.Main), model.backStack)

        ready.value = false
        runCurrent()
        assertEquals(listOf(AppRoute.BudgetSetup(BudgetSetupMode.Local)), model.backStack)
        model.openOperationCreate()
        assertEquals(listOf(AppRoute.BudgetSetup(BudgetSetupMode.Local)), model.backStack)
    }

    @Test fun `empty device opens first account directly in OfflineFree`() = runTest {
        val access = object : AppAccess {
            override val mode = MutableStateFlow(AppMode.OfflineFree)
        }
        val model = model(FakeAuth(AuthSession.Unavailable), access = access) { false }
        model.onLaunchShown()
        runCurrent()
        assertEquals(listOf(firstAccountFromLaunch), model.backStack)
    }

    @Test fun `local budget restoration completes before opening Main`() = runTest {
        val result = CompletableDeferred<Boolean>()
        val model = model(FakeAuth()) { result.await() }
        model.onLaunchShown()
        runCurrent()
        assertTrue(model.backStack.isEmpty())
        result.complete(true)
        runCurrent()
        assertEquals(listOf(AppRoute.Main), model.backStack)
    }

    @Test fun `storage failure opens Auth and finishing an existing setup rechecks budget readiness`() = runTest {
        var reads = 0
        val model = model(FakeAuth()) { if (++reads == 1) error("Storage unavailable") else true }
        model.onLaunchShown()
        runCurrent()
        assertEquals(listOf(AppRoute.Auth()), model.backStack)
        assertFalse(model.resolvingBudget.value)

        model.openSetup(BudgetSetupMode.Local)
        assertEquals(listOf(AppRoute.BudgetSetup(BudgetSetupMode.Local)), model.backStack)
        model.finishSetup()
        runCurrent()
        assertEquals(listOf(AppRoute.Main), model.backStack)
        model.openOperationCreate()
        assertEquals(listOf(AppRoute.Main, AppRoute.OperationCreate), model.backStack)
    }

    @Test fun `storage failure opens first account when cloud access is disabled at launch`() = runTest {
        val access = object : AppAccess {
            override val mode = MutableStateFlow(AppMode.OfflineFree)
        }
        val model = model(FakeAuth(), access = access) { error("Storage unavailable") }
        model.onLaunchShown()
        runCurrent()
        assertEquals(listOf(firstAccountFromLaunch), model.backStack)
        assertFalse(model.resolvingBudget.value)
    }

    @Test fun `a restored user cancels an obsolete device budget check`() = runTest {
        val auth = FakeAuth()
        val result = CompletableDeferred<Boolean>()
        val model = model(auth) { result.await() }
        model.onLaunchShown()
        runCurrent()
        auth.session.value = AuthSession.Authenticated(USER)
        runCurrent()
        result.complete(false)
        runCurrent()
        assertEquals(listOf(AppRoute.Main), model.backStack)
    }

    @Test fun `guest opens first account once as the root route`() = runTest {
        val model = model(FakeAuth()) { false }
        model.onLaunchShown()
        runCurrent()
        model.continueAsGuest()
        model.continueAsGuest()
        assertEquals(listOf(firstAccountFromAuth), model.backStack)
        model.back()
        assertFalse(model.configuringBudget)
        assertEquals(listOf(firstAccountFromAuth), model.backStack)
    }

    @Test fun `guest can open Auth once and return to the existing Main`() = runTest {
        val model = model(FakeAuth()) { true }
        model.onLaunchShown()
        runCurrent()
        model.openAuthentication()
        model.openAuthentication()
        assertEquals(listOf(AppRoute.Main, AppRoute.Auth()), model.backStack)
        model.back()
        assertEquals(listOf(AppRoute.Main), model.backStack)
        model.openAuthentication()
        model.continueAsGuest()
        assertEquals(listOf(AppRoute.Main), model.backStack)
    }

    @Test fun `profile destinations are separate entries above Main and do not duplicate`() = runTest {
        val model = model(FakeAuth()) { true }
        model.onLaunchShown()
        runCurrent()
        model.openFamilyAccess()
        model.openFamilyAccess()
        model.openCloudSync()
        assertEquals(listOf(AppRoute.Main, AppRoute.FamilyAccess), model.backStack)
        model.back()
        model.openCloudSync()
        model.openCloudSync()
        assertEquals(listOf(AppRoute.Main, AppRoute.CloudSync), model.backStack)
        model.back()
        assertEquals(listOf(AppRoute.Main), model.backStack)
    }

    @Test fun `operation creation is a separate entry above Main and does not duplicate`() = runTest {
        val model = model(FakeAuth()) { true }
        model.onLaunchShown()
        runCurrent()
        model.openOperationCreate()
        model.openOperationCreate()
        assertEquals(listOf(AppRoute.Main, AppRoute.OperationCreate), model.backStack)
        model.back()
        assertEquals(listOf(AppRoute.Main), model.backStack)
    }

    @Test fun `profile setup stays open with a ready budget and only success selects dashboard`() = runTest {
        val ready = MutableStateFlow(true)
        val model = model(FakeAuth(), ready) { true }
        model.onLaunchShown()
        runCurrent()
        model.openBudgetCreation()
        assertEquals(listOf(AppRoute.Main), model.backStack)
        model.openProfile()
        val stack = listOf(AppRoute.Main, AppRoute.Profile, AppRoute.BudgetSetup(BudgetSetupMode.Local))
        model.openBudgetCreation()
        model.openBudgetCreation()
        ready.value = false
        runCurrent()
        ready.value = true
        runCurrent()
        assertEquals(stack, model.backStack)
        assertFalse(model.exitSetup())
        assertEquals(listOf(AppRoute.Main, AppRoute.Profile), model.backStack)

        model.openBudgetCreation()
        model.finishSetup()
        model.back()
        assertEquals(listOf(AppRoute.Main), model.backStack)
        assertEquals(AppDestination.Dashboard, model.mainDestination)
    }

    @Test fun `profile setup keeps its origin after restored authentication`() = runTest {
        val auth = FakeAuth()
        val saved = SavedStateHandle()
        fun newNavigation() = model(auth, saved = saved) { true }

        val original = newNavigation()
        original.onLaunchShown()
        runCurrent()
        original.openProfile()
        original.openBudgetCreation()
        original.authenticateForSetup(SetupAuthTarget.Create)
        assertEquals(
            listOf(AppRoute.Main, AppRoute.Profile, AppRoute.BudgetSetup(BudgetSetupMode.Local), AppRoute.Auth()),
            original.backStack
        )

        models.clear()
        auth.signInWithGoogle("synthetic")
        val restored = newNavigation()
        restored.onLaunchShown()
        runCurrent()
        assertTrue(restored.setupFromProfile)
        assertEquals(
            listOf(AppRoute.Main, AppRoute.Profile, AppRoute.BudgetSetup(BudgetSetupMode.Cloud)),
            restored.backStack
        )
        assertFalse(restored.exitSetup())
        assertEquals(listOf(AppRoute.Main, AppRoute.Profile), restored.backStack)
    }

    @Test fun `losing cloud access inside profile setup returns to the local form`() = runTest {
        val access = object : AppAccess {
            override val mode = MutableStateFlow(AppMode.InternalFull)
            fun revoke() {
                mode.value = AppMode.OfflineFree
            }
        }
        val model = model(FakeAuth(AuthSession.Authenticated(USER)), access = access) { true }
        model.onLaunchShown()
        runCurrent()
        model.openProfile()
        model.openBudgetCreation()
        model.showSetupPage(SetupPage.Join)
        assertEquals(AppRoute.BudgetSetupJoin, model.backStack.last())

        access.revoke()
        model.closeRestrictedRoutes()
        assertEquals(listOf(AppRoute.Main, AppRoute.Profile, AppRoute.BudgetSetup(BudgetSetupMode.Local)), model.backStack)
        assertTrue(model.setupFromProfile)
        assertFalse(model.exitSetup())
        assertFalse(model.configuringBudget)
    }

    @Test fun `operation creation cannot bypass setup and closes when budget becomes unavailable`() = runTest {
        val ready = MutableStateFlow(false)
        val model = model(FakeAuth(), ready) { false }
        model.onLaunchShown()
        runCurrent()
        model.continueAsGuest()
        model.openOperationCreate()
        assertEquals(listOf(firstAccountFromAuth), model.backStack)
        ready.value = true
        runCurrent()
        model.openOperationCreate()
        ready.value = false
        runCurrent()
        assertEquals(listOf(AppRoute.BudgetSetup(BudgetSetupMode.Local)), model.backStack)
    }

    @Test fun `guest can authenticate from each profile detail and back returns to it`() = runTest {
        val model = model(FakeAuth()) { true }
        model.onLaunchShown()
        runCurrent()
        model.openFamilyAccess()
        model.openAuthentication()
        assertEquals(listOf(AppRoute.Main, AppRoute.FamilyAccess, AppRoute.Auth()), model.backStack)
        model.back()
        assertEquals(AppRoute.FamilyAccess, model.backStack.last())
        model.back()
        model.openCloudSync()
        model.openAuthentication()
        assertEquals(listOf(AppRoute.Main, AppRoute.CloudSync, AppRoute.Auth()), model.backStack)
    }

    @Test fun `profile details cannot bypass budget setup`() = runTest {
        val model = model(FakeAuth()) { false }
        model.onLaunchShown()
        runCurrent()
        model.continueAsGuest()
        model.openFamilyAccess()
        model.openCloudSync()
        assertEquals(listOf(firstAccountFromAuth), model.backStack)
    }

    @Test fun `successful login returns to Main without duplicate entries`() = runTest {
        val auth = FakeAuth()
        val model = model(auth) { true }
        model.onLaunchShown()
        runCurrent()
        model.openAuthentication()
        auth.signInWithGoogle("synthetic")
        runCurrent()
        model.continueWithAccount()
        assertEquals(listOf(AppRoute.Main), model.backStack)
    }

    @Test fun `logout opens the local budget and clears account history`() = runTest {
        val auth = FakeAuth(AuthSession.Authenticated(USER))
        val localCheck = CompletableDeferred<Boolean>()
        var reads = 0
        val model = model(auth) {
            reads++
            localCheck.await()
        }
        model.onLaunchShown()
        runCurrent()
        model.openProfile()
        assertEquals(listOf(AppRoute.Main, AppRoute.Profile), model.backStack)

        auth.signOut()
        runCurrent()
        assertTrue(model.backStack.isEmpty())
        model.back()
        assertTrue(model.backStack.isEmpty())

        localCheck.complete(true)
        runCurrent()
        model.back()
        assertEquals(listOf(AppRoute.Main), model.backStack)
        assertEquals(1, reads)
    }

    @Test fun `rotation does not restart session observation or local budget inspection`() = runTest {
        var reads = 0
        val model = model(FakeAuth()) {
            reads++
            true
        }
        model.onLaunchShown()
        runCurrent()
        model.openAuthentication()
        model.onLaunchShown()
        runCurrent()
        assertEquals(listOf(AppRoute.Main, AppRoute.Auth()), model.backStack)
        assertEquals(1, reads)
    }

    @Test fun `Main waits for local commit and startup history is removed`() = runTest {
        val ready = MutableStateFlow(false)
        val model = model(FakeAuth(), ready) { false }
        model.onLaunchShown()
        runCurrent()
        model.continueAsGuest()
        val source = model.backStack.last() as AppRoute.CreateFirstAccount
        assertEquals(firstAccountFromAuth, source)
        model.continueAsGuest()
        assertEquals(1, model.backStack.size)
        model.selectMainDestination(AppDestination.History)
        ready.value = true
        runCurrent()
        model.back()
        assertEquals(listOf(AppRoute.Main), model.backStack)
        assertEquals(AppDestination.Dashboard, model.mainDestination)
        model.selectMainDestination(AppDestination.History)
        model.onFirstAccountCreated(source)
        assertEquals(AppDestination.History, model.mainDestination)
    }

    @Test fun `creation callback opens Dashboard before budget readiness arrives`() = runTest {
        val ready = MutableStateFlow(false)
        val model = model(FakeAuth(), ready) { false }
        model.onLaunchShown()
        runCurrent()
        model.continueAsGuest()
        val source = model.backStack.last() as AppRoute.CreateFirstAccount
        model.selectMainDestination(AppDestination.History)

        model.onFirstAccountCreated(source)
        assertEquals(listOf(AppRoute.Main), model.backStack)
        assertEquals(AppDestination.Dashboard, model.mainDestination)
        ready.value = true
        runCurrent()
        assertEquals(listOf(AppRoute.Main), model.backStack)
        assertEquals(AppDestination.Dashboard, model.mainDestination)
    }

    @Test fun `authenticated user without a budget starts at first account`() = runTest {
        val ready = MutableStateFlow(false)
        val model = model(FakeAuth(AuthSession.Authenticated(USER)), ready) { error("Unused") }
        model.onLaunchShown()
        runCurrent()
        assertEquals(listOf(firstAccountFromLaunch), model.backStack)
        ready.value = true
        runCurrent()
        assertEquals(listOf(AppRoute.Main), model.backStack)
    }

    @Test fun `auth callback and budget check open first account only once after sign in`() = runTest {
        val auth = FakeAuth()
        val ready = MutableStateFlow(false)
        val model = model(auth, ready) { false }
        model.onLaunchShown()
        runCurrent()
        auth.signInWithGoogle("synthetic")
        model.continueWithAccount()
        runCurrent()
        model.continueWithAccount()
        assertEquals(listOf(firstAccountFromAuth), model.backStack)
    }

    @Test fun `restored account waits for readiness before opening Main`() = runTest {
        val result = CompletableDeferred<Boolean>()
        val model = model(
            FakeAuth(AuthSession.Authenticated(USER)),
            source = ActiveBudgetReadiness {
                flow { emit(result.await()) }
            }
        ) { error("Unused") }
        model.onLaunchShown()
        runCurrent()
        assertTrue(model.backStack.isEmpty())
        assertTrue(model.resolvingBudget.value)
        result.complete(true)
        runCurrent()
        assertEquals(listOf(AppRoute.Main), model.backStack)
        assertFalse(model.resolvingBudget.value)
    }

    @Test fun `switching to an unconfigured profile requires setup again`() = runTest {
        val ready = MutableStateFlow(true)
        val model = model(FakeAuth(), ready) { true }
        model.onLaunchShown()
        runCurrent()
        ready.value = false
        runCurrent()
        assertEquals(AppRoute.BudgetSetup(BudgetSetupMode.Local), model.backStack.last())
        ready.value = true
        runCurrent()
        model.finishSetup()
        assertEquals(listOf(AppRoute.Main), model.backStack)
    }

    @Test fun `deleting the last budget from Profile opens setup and creating a budget returns to Main`() = runTest {
        val ready = MutableStateFlow(true)
        val model = model(FakeAuth(), ready) { true }
        model.onLaunchShown()
        runCurrent()
        model.openProfile()
        assertEquals(listOf(AppRoute.Main, AppRoute.Profile), model.backStack)

        ready.value = false
        runCurrent()
        assertEquals(listOf(AppRoute.BudgetSetup(BudgetSetupMode.Local)), model.backStack)
        assertTrue(model.configuringBudget)
        assertFalse(model.setupFromProfile)

        ready.value = true
        runCurrent()
        assertEquals(listOf(AppRoute.Main), model.backStack)
        assertFalse(model.configuringBudget)
    }

    @Test fun `late budget result for a previous account cannot navigate after logout`() = runTest {
        val auth = FakeAuth(AuthSession.Authenticated(USER))
        val oldResult = CompletableDeferred<Boolean>()
        val model = model(
            auth,
            source = ActiveBudgetReadiness {
                if (auth.session.value is AuthSession.Authenticated) {
                    flow {
                        val result = withContext(NonCancellable) { oldResult.await() }
                        emit(result)
                    }
                } else {
                    MutableStateFlow(false)
                }
            }
        ) { false }
        model.onLaunchShown()
        runCurrent()
        auth.signOut()
        runCurrent()
        oldResult.complete(true)
        runCurrent()
        assertEquals(listOf(firstAccountFromLaunch), model.backStack)
    }

    @Test fun `readiness failure opens Auth and allows continuing with the current account`() = runTest {
        val model = model(
            FakeAuth(AuthSession.Authenticated(USER)),
            source = ActiveBudgetReadiness { flow { error("Room unavailable") } }
        ) { error("Unused") }
        model.onLaunchShown()
        runCurrent()
        assertEquals(listOf(AppRoute.Auth()), model.backStack)
        assertFalse(model.resolvingBudget.value)
        model.continueWithAccount()
        assertEquals(listOf(firstAccountFromAuth), model.backStack)
    }

    @Test fun `readiness failure replaces the current start flow with Auth`() = runTest {
        for (continueAsGuest in listOf(false, true)) {
            val failure = CompletableDeferred<Unit>()
            val model = model(
                FakeAuth(),
                source = ActiveBudgetReadiness {
                    flow {
                        emit(false)
                        failure.await()
                        error("Room unavailable")
                    }
                }
            ) { false }
            model.onLaunchShown()
            runCurrent()
            assertEquals(listOf(AppRoute.Auth()), model.backStack)
            if (continueAsGuest) model.continueAsGuest()

            failure.complete(Unit)
            runCurrent()
            assertEquals(listOf(AppRoute.Auth()), model.backStack)
            assertFalse(model.configuringBudget)
        }
    }

    @Test fun `back from Auth after failed account restoration cannot reopen the previous budget`() = runTest {
        val auth = FakeAuth()
        val model = model(
            auth,
            source = ActiveBudgetReadiness {
                flow {
                    if (auth.session.value is AuthSession.Authenticated) error("Room unavailable")
                    emit(true)
                }
            }
        ) { true }
        model.onLaunchShown()
        runCurrent()
        model.openAuthentication()
        auth.signInWithGoogle("synthetic")
        runCurrent()
        assertEquals(listOf(AppRoute.Auth()), model.backStack)
        model.back()
        assertEquals(listOf(AppRoute.Auth()), model.backStack)
    }

    @Test fun `bottom sheet is a single entry above Main and ignores stale dismiss callbacks`() = runTest {
        val model = model(FakeAuth()) { true }
        model.onLaunchShown()
        runCurrent()
        model.openOperationDetails("operation", "history", "budget")
        val first = model.backStack.last() as AppRoute.OperationDetails
        model.openOperationDetails("other", "history", "budget")
        assertEquals(listOf(AppRoute.Main, first), model.backStack)
        assertTrue(model.dismissOperationDetails(first))
        assertEquals(listOf(AppRoute.Main), model.backStack)
        model.openOperationDetails("operation", "history", "budget")
        val second = model.backStack.last() as AppRoute.OperationDetails
        assertNotEquals(first.requestId, second.requestId)
        assertFalse(model.dismissOperationDetails(first))
        assertEquals(listOf(AppRoute.Main, second), model.backStack)
        model.back()
        assertEquals(listOf(AppRoute.Main), model.backStack)
    }

    @Test fun `bottom sheet cannot bypass setup and closes when budget becomes unavailable`() = runTest {
        val ready = MutableStateFlow(false)
        val model = model(FakeAuth(), ready) { false }
        model.onLaunchShown()
        runCurrent()
        model.continueAsGuest()
        model.openOperationDetails("operation", "history", "budget")
        assertEquals(listOf(firstAccountFromAuth), model.backStack)
        ready.value = true
        runCurrent()
        model.openOperationDetails("operation", "history", "budget")
        assertTrue(model.backStack.last() is AppRoute.OperationDetails)
        ready.value = false
        runCurrent()
        assertEquals(listOf(AppRoute.BudgetSetup(BudgetSetupMode.Local)), model.backStack)
    }

    @Test fun `logout removes the sheet and prevents a stale action reopening history`() = runTest {
        val auth = FakeAuth(AuthSession.Authenticated(USER))
        val model = model(auth) { true }
        model.onLaunchShown()
        runCurrent()
        model.openOperationDetails("operation", "history", "budget")
        val sheet = model.backStack.last() as AppRoute.OperationDetails
        auth.signOut()
        runCurrent()
        assertEquals(listOf(AppRoute.Main), model.backStack)
        assertFalse(model.dismissOperationDetails(sheet))
    }

    @Test fun `planned editor is a single overlay and stale dismissal cannot close a reopened editor`() = runTest {
        val model = model(FakeAuth()) { true }
        model.onLaunchShown()
        runCurrent()
        model.openPlannedOperationBottomSheet(PlannedOperationType.Expense, "budget")
        val first = model.backStack.last() as AppRoute.PlannedOperationBottomSheet
        model.openPlannedOperationBottomSheet(PlannedOperationType.Income, "budget")
        assertEquals(listOf(AppRoute.Main, first), model.backStack)
        model.dismissPlannedOperationBottomSheet(first)
        model.openPlannedOperationBottomSheet(PlannedOperationType.Income, "budget")
        val second = model.backStack.last() as AppRoute.PlannedOperationBottomSheet
        model.dismissPlannedOperationBottomSheet(first)
        assertEquals(listOf(AppRoute.Main, second), model.backStack)
        assertEquals(PlannedOperationType.Income, second.type)
        model.back()
        assertEquals(listOf(AppRoute.Main), model.backStack)
    }

    @Test fun `planned editor requires a ready budget and closes when access is lost`() = runTest {
        val ready = MutableStateFlow(false)
        val model = model(FakeAuth(), ready) { false }
        model.onLaunchShown()
        runCurrent()
        model.continueAsGuest()
        model.openPlannedOperationBottomSheet(PlannedOperationType.Income, "budget")
        assertEquals(listOf(firstAccountFromAuth), model.backStack)
        ready.value = true
        runCurrent()
        model.openPlannedOperationBottomSheet(PlannedOperationType.Expense, "budget")
        assertTrue(model.backStack.last() is AppRoute.PlannedOperationBottomSheet)
        ready.value = false
        runCurrent()
        assertEquals(listOf(AppRoute.BudgetSetup(BudgetSetupMode.Local)), model.backStack)
    }

    @Test fun `saving closes creation before an offer is ready and ignores duplicate callbacks`() = runTest {
        val model = model(FakeAuth()) { true }
        model.onLaunchShown()
        runCurrent()
        model.openOperationCreate()
        val result = com.firkat.fillin.feature.operationhistory.domain.repository.CreateOperationResult("operation")
        model.operationCreated(result, "budget")
        val request = requireNotNull(model.pendingPlanOffer)
        assertEquals(listOf(AppRoute.Main), model.backStack)
        model.operationCreated(result, "budget")
        assertSame(request, model.pendingPlanOffer)
        model.finishPlanOffer(request, canShow = true)
        val sheet = model.backStack.last() as AppRoute.OperationPlanLinkBottomSheet
        assertEquals("operation", sheet.operationId)
        assertEquals("budget", sheet.budgetScopeId)
        assertNull(model.pendingPlanOffer)
        assertTrue(model.dismissOperationPlanLink(sheet))
        model.finishPlanOffer(request, canShow = true)
        assertEquals(listOf(AppRoute.Main), model.backStack)
    }

    @Test fun `a new navigation action or a lookup without a result prevents an offer`() = runTest {
        val model = model(FakeAuth()) { true }
        model.onLaunchShown()
        runCurrent()
        model.openOperationCreate()
        val result = com.firkat.fillin.feature.operationhistory.domain.repository.CreateOperationResult("operation")
        model.operationCreated(result, "budget")
        model.finishPlanOffer(requireNotNull(model.pendingPlanOffer), canShow = false)
        assertEquals(listOf(AppRoute.Main), model.backStack)
        model.openOperationCreate()
        model.operationCreated(result, "budget")
        val stale = requireNotNull(model.pendingPlanOffer)
        model.openOperationCreate()
        model.back()
        model.finishPlanOffer(stale, canShow = true)
        assertEquals(listOf(AppRoute.Main), model.backStack)
    }

    @Test fun `setup login returns to the draft even when the account has a ready budget`() = runTest {
        val auth = FakeAuth()
        val ready = MutableStateFlow(false)
        val model = model(auth, ready) { false }
        model.onLaunchShown()
        runCurrent()
        model.openSetup(BudgetSetupMode.Local)
        model.authenticateForSetup(com.firkat.fillin.feature.budgetsetup.ui.interactor.SetupAuthTarget.Create)
        auth.signInWithGoogle("token")
        ready.value = true
        runCurrent()
        assertEquals(AppRoute.BudgetSetup(BudgetSetupMode.Cloud), model.backStack.last())
        assertFalse(model.backStack.contains(AppRoute.Main))
        model.finishSetup()
        assertEquals(listOf(AppRoute.Main), model.backStack)
    }

    @Test fun `canceling setup login returns to the same setup route`() = runTest {
        val model = model(FakeAuth(), MutableStateFlow(false)) { false }
        model.onLaunchShown()
        runCurrent()
        model.openSetup(BudgetSetupMode.Local)
        model.authenticateForSetup(com.firkat.fillin.feature.budgetsetup.ui.interactor.SetupAuthTarget.Create)
        assertEquals(AppRoute.Auth(), model.backStack.last())
        model.back()
        assertEquals(AppRoute.BudgetSetup(BudgetSetupMode.Local), model.backStack.last())
    }

    @Test fun `login to join resumes the invitation route`() = runTest {
        val auth = FakeAuth()
        val ready = MutableStateFlow(false)
        val model = model(auth, ready) { false }
        model.onLaunchShown()
        runCurrent()
        model.openSetup(BudgetSetupMode.Local)
        model.authenticateForSetup(com.firkat.fillin.feature.budgetsetup.ui.interactor.SetupAuthTarget.Join)
        auth.signInWithGoogle("token")
        runCurrent()
        assertEquals(AppRoute.BudgetSetupJoin, model.backStack.last())
    }

    @Test fun `pending setup login is restored before normal launch navigation`() = runTest {
        val saved = androidx.lifecycle.SavedStateHandle(mapOf("setup_active" to true, "setup_auth" to "Join"))
        val auth = FakeAuth(AuthSession.Authenticated(USER))
        val restored = model(auth, saved = saved) { false }
        restored.onLaunchShown()
        runCurrent()
        assertEquals(AppRoute.BudgetSetupJoin, restored.backStack.last())
        assertFalse(restored.backStack.contains(AppRoute.Main))
    }

    private fun TestScope.model(
        auth: AuthRepository,
        ready: MutableStateFlow<Boolean> = MutableStateFlow(true),
        source: ActiveBudgetReadiness = ActiveBudgetReadiness { ready },
        saved: SavedStateHandle = SavedStateHandle(),
        access: AppAccess = object : AppAccess {
            override val mode = MutableStateFlow(AppMode.InternalFull)
        },
        restore: suspend () -> Boolean
    ): AppNavigationViewModel {
        val localBudget = LocalBudgetRestorer { restore().also { ready.value = it } }
        val budgetCheck = ActiveBudgetCheck(auth, localBudget, source, backgroundScope)
        val navigation = AppNavigationViewModel(auth, saved, budgetCheck, access)
        val launch = LaunchViewModel(auth, budgetCheck)
        val key = models.keys().size
        models.put("navigation-$key", navigation)
        models.put("launch-$key", launch)
        launchModels[navigation] = launch
        return navigation
    }

    private val AppNavigationViewModel.launch get() = launchModels.getValue(this)

    private fun AppNavigationViewModel.onLaunchShown() {
        if (!observingLaunch.add(this)) return
        viewModelScope.launch {
            launch.effects.collect { effect ->
                if (launch.isCurrent(effect)) navigateFromLaunch(effect.destination)
            }
        }
        launch.start()
    }

    private class FakeAuth(initial: AuthSession = AuthSession.Anonymous) : AuthRepository {
        override val session = MutableStateFlow(initial)
        override suspend fun signInWithGoogle(
            idToken: String
        ) {
            session.value = AuthSession.Authenticated(USER)
        }
        override suspend fun signOut() {
            session.value = AuthSession.Anonymous
        }
    }

    private companion object {
        val USER = AuthUser("synthetic-uid", "User", null)
    }
}
