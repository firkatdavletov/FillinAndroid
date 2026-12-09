package com.firkat.fillin.ui.navigation

import android.view.WindowManager
import androidx.activity.ComponentActivity
import androidx.activity.enableEdgeToEdge
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.test.SemanticsMatcher
import androidx.compose.ui.test.assert
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertIsEnabled
import androidx.compose.ui.test.assertIsNotEnabled
import androidx.compose.ui.test.assertIsNotFocused
import androidx.compose.ui.test.assertIsNotSelected
import androidx.compose.ui.test.assertIsSelected
import androidx.compose.ui.test.assertTextContains
import androidx.compose.ui.test.assertTextEquals
import androidx.compose.ui.test.filter
import androidx.compose.ui.test.getUnclippedBoundsInRoot
import androidx.compose.ui.test.hasAnyAncestor
import androidx.compose.ui.test.hasAnyDescendant
import androidx.compose.ui.test.hasContentDescription
import androidx.compose.ui.test.hasScrollAction
import androidx.compose.ui.test.hasSetTextAction
import androidx.compose.ui.test.hasTestTag
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.isDisplayed
import androidx.compose.ui.test.isEnabled
import androidx.compose.ui.test.isSelected
import androidx.compose.ui.test.junit4.StateRestorationTester
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onAllNodesWithTag
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onChildren
import androidx.compose.ui.test.onFirst
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performImeAction
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.test.performScrollToIndex
import androidx.compose.ui.test.performScrollToKey
import androidx.compose.ui.test.performScrollToNode
import androidx.compose.ui.test.performTextInput
import androidx.compose.ui.test.performTextReplacement
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.dp
import androidx.core.view.ViewCompat
import androidx.core.view.WindowInsetsCompat
import androidx.credentials.exceptions.GetCredentialCancellationException
import androidx.lifecycle.Lifecycle
import androidx.test.espresso.Espresso.closeSoftKeyboard
import com.firkat.fillin.feature.appaccess.domain.AppAccess
import com.firkat.fillin.feature.appaccess.domain.AppMode
import com.firkat.fillin.feature.auth.domain.AuthError
import com.firkat.fillin.feature.auth.domain.AuthFailure
import com.firkat.fillin.feature.auth.domain.AuthRepository
import com.firkat.fillin.feature.auth.domain.AuthSession
import com.firkat.fillin.feature.auth.domain.AuthUser
import com.firkat.fillin.feature.auth.domain.ServerAuthError
import com.firkat.fillin.feature.auth.domain.ServerAuthFailure
import com.firkat.fillin.feature.auth.domain.ServerAuthRepository
import com.firkat.fillin.feature.auth.domain.ServerUser
import com.firkat.fillin.feature.auth.ui.GoogleSignInLauncher
import com.firkat.fillin.feature.auth.ui.interactor.AuthAction
import com.firkat.fillin.feature.auth.ui.interactor.AuthInteractor
import com.firkat.fillin.feature.auth.ui.interactor.AuthReducer
import com.firkat.fillin.feature.auth.ui.interactor.AuthState
import com.firkat.fillin.feature.auth.ui.viewmodel.AuthViewModel
import com.firkat.fillin.feature.auth.ui.viewmodel.EmailConfirmationViewModel
import com.firkat.fillin.feature.auth.ui.viewmodel.EmailInputViewModel
import com.firkat.fillin.feature.auth.ui.viewmodel.PasswordFormViewModel
import com.firkat.fillin.feature.budgetconnection.BudgetConnectionDeviceTest
import com.firkat.fillin.feature.budgetconnection.ui.BudgetConnectionViewModel
import com.firkat.fillin.feature.budgetprofile.data.BudgetDatabaseFactory
import com.firkat.fillin.feature.budgetprofile.domain.BudgetProfileKind
import com.firkat.fillin.feature.budgetsetup.data.RoomActiveBudgetReadiness
import com.firkat.fillin.feature.budgetsetup.data.RoomLocalBudgetCreator
import com.firkat.fillin.feature.budgetsetup.data.RoomLocalBudgetRestorer
import com.firkat.fillin.feature.budgetsetup.domain.ActiveBudgetCheck
import com.firkat.fillin.feature.budgetsetup.domain.BudgetSetupMode
import com.firkat.fillin.feature.budgetsetup.domain.LocalBudgetCreator
import com.firkat.fillin.feature.categories.domain.model.CategoryKind
import com.firkat.fillin.feature.createfirstaccount.di.createFirstAccountModule
import com.firkat.fillin.feature.createfirstaccount.ui.FirstAccountSourceScreen
import com.firkat.fillin.feature.launch.presentation.LaunchViewModel
import com.firkat.fillin.feature.operationhistory.domain.model.Operation
import com.firkat.fillin.feature.operationhistory.domain.model.OperationHistoryFilter
import com.firkat.fillin.feature.operationhistory.domain.model.OperationType
import com.firkat.fillin.feature.operationhistory.domain.repository.NewOperation
import com.firkat.fillin.feature.operationhistory.domain.repository.OperationHistoryStore
import com.firkat.fillin.feature.plannedexpenses.domain.model.PlannedExpenseFrequency
import com.firkat.fillin.feature.plannedexpenses.domain.repository.PlannedExpensesRepository
import com.firkat.fillin.feature.plannedincomes.domain.repository.PlannedIncomesRepository
import com.firkat.fillin.feature.plannedoperations.domain.model.PlannedOperation
import com.firkat.fillin.feature.plannedoperations.domain.model.PlannedOperationType
import com.firkat.fillin.feature.plannedoperations.domain.model.PlannedOperationsFilter
import com.firkat.fillin.feature.plannedoperations.domain.repository.PlannedOperationsRepository
import com.firkat.fillin.feature.settings.di.settingsModule
import com.firkat.fillin.feature.sync.data.CloudBudgetSession
import com.firkat.fillin.feature.sync.data.SyncBudgetSettings
import com.firkat.fillin.ui.format.formatMoney
import com.firkat.fillin.ui.theme.FillinTheme
import java.time.LocalDate
import junit.framework.TestCase.assertEquals
import junit.framework.TestCase.assertFalse
import junit.framework.TestCase.assertNull
import junit.framework.TestCase.assertSame
import junit.framework.TestCase.assertTrue
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.awaitCancellation
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.plus
import kotlinx.coroutines.runBlocking
import kotlinx.coroutines.withTimeout
import kotlinx.serialization.json.Json
import org.junit.After
import org.junit.Rule
import org.junit.Test
import org.koin.compose.scope.UnboundKoinScope
import org.koin.compose.viewmodel.koinViewModel
import org.koin.core.annotation.KoinDelicateAPI
import org.koin.core.annotation.KoinExperimentalAPI
import org.koin.core.annotation.KoinInternalApi
import org.koin.core.module.dsl.viewModel
import org.koin.dsl.module

@OptIn(KoinExperimentalAPI::class, KoinDelicateAPI::class, KoinInternalApi::class)
class AppNavigationUiTest {
    private val firstAccountFromLaunch = AppRoute.CreateFirstAccount(FirstAccountSourceScreen.Launch)
    private val firstAccountFromAuth = AppRoute.CreateFirstAccount(FirstAccountSourceScreen.AuthenticationFlow)
    @get:Rule val compose = createAndroidComposeRule<ComponentActivity>()
    private val env = BudgetConnectionDeviceTest.Environment()
    private val access = object : AppAccess {
        override val mode = MutableStateFlow(AppMode.InternalFull)
        override val initialized = MutableStateFlow(true)
        fun revoke() {
            mode.value = AppMode.OfflineFree
        }
    }
    private var pickerCalls = 0
    private var authModelsCreated = 0
    private var profileCalls = 0
    private var lookupEmail: suspend (String) -> Boolean = { false }
    private var requestPasswordReset: suspend (String) -> Unit = { error("Unexpected password reset") }
    private var signInAction: suspend () -> Unit = { env.auth.login("owner") }
    private var emailSignInAction: suspend (String) -> Unit = { throw AuthFailure(AuthError.InvalidCredential) }
    private var reloadUserAction: suspend () -> Unit = {}
    private var sendVerificationAction: suspend () -> Unit = {}
    private var launcher = GoogleSignInLauncher {
        pickerCalls++
        "synthetic-credential"
    }
    private val auth = object : AuthRepository by env.auth {
        override suspend fun signInWithGoogle(
            idToken: String
        ) = signInAction()
        override suspend fun signInWithEmail(
            email: String,
            password: String
        ) = emailSignInAction(email)
        override suspend fun reloadUser() = reloadUserAction()
        override suspend fun register(
            email: String,
            password: String
        ) {
            env.auth.session.value = AuthSession.EmailVerificationRequired(
                AuthUser("new-user", null, email, setOf("password"), false)
            )
        }
        override suspend fun sendVerification() = sendVerificationAction()
    }
    private lateinit var navigation: AppNavigationViewModel
    private lateinit var authModel: AuthViewModel
    private lateinit var hostContent: @Composable () -> Unit
    private var routeComposed = false

    @Test fun existingCloudSetupOffersFamilyCodeWithoutCreatingAnotherBudget() {
        env.auth.login("owner")
        show(expectedRoute = firstAccountFromLaunch)
        openExistingBudgetSetup()
        compose.waitUntil(5000) {
            compose.onAllNodesWithText("Вступить в семейный бюджет").fetchSemanticsNodes().isNotEmpty()
        }
        compose.onNodeWithText("Вступить в семейный бюджет").performScrollTo().performClick()
        compose.onNodeWithText("Код приглашения").assertExists()
        assertTrue(env.server.creations.isEmpty())
        compose.onNodeWithTag("setup_back").performScrollTo().performClick()
        compose.onNodeWithText("Код приглашения").assertDoesNotExist()
    }

    @Test fun setupGoogleLoginReturnsToDraftInsteadOfReadyAccountBudget() {
        runBlocking {
            env.auth.login("owner")
            env.manager.restore()
            env.connection.connect("owner", env.connection.budgets("owner").single())
            env.auth.logout()
            env.manager.restore()
        }
        show()
        openExistingBudgetSetup()
        compose.onNodeWithTag("budget_setup_name").performScrollTo().performTextReplacement("Поездка")
        closeSoftKeyboard()
        compose.onNodeWithTag("setup_cloud").performScrollTo().performClick()
        compose.onNodeWithTag("setup_create").performScrollTo().performClick()
        compose.onNodeWithTag("auth_screen").assertIsDisplayed()
        compose.onNodeWithText("Продолжить с Google").performClick()
        compose.waitUntil(10000) { compose.onAllNodesWithTag("budget_setup_name").fetchSemanticsNodes().isNotEmpty() }
        compose.onNodeWithText("Поездка").assertExists()
        compose.onNodeWithTag("main_screen").assertDoesNotExist()
        assertTrue(env.server.creations.isEmpty())
    }

    @Test fun cancelingAuthenticationFromSetupKeepsDraftAndDoesNotReopenAuth() {
        show()
        openExistingBudgetSetup()
        compose.onNodeWithTag("budget_setup_name").performScrollTo().performTextReplacement("Поездка")
        closeSoftKeyboard()
        compose.onNodeWithTag("setup_cloud").performScrollTo().performClick()
        compose.onNodeWithTag("setup_create").performScrollTo().performClick()
        compose.onNodeWithTag("auth_screen").assertIsDisplayed()
        compose.runOnIdle { navigation.back() }
        compose.onNodeWithText("Поездка").assertExists()
        compose.onNodeWithTag("auth_screen").assertDoesNotExist()
    }

    @Test fun guestJoinAuthenticatesAndOpensTheInvitationPage() {
        show()
        openExistingBudgetSetup()
        compose.onNodeWithTag("setup_open_join").performScrollTo().performClick()
        compose.onNodeWithTag("auth_screen").assertIsDisplayed()
        compose.onNodeWithText("Продолжить с Google").performClick()
        compose.waitUntil(10000) { compose.onAllNodesWithTag("setup_code").fetchSemanticsNodes().isNotEmpty() }
        assertEquals(AppRoute.BudgetSetupJoin, navigation.backStack.last())
        assertTrue(env.server.creations.isEmpty())
    }

    @Test fun categoriesOpenFromProfileAndTheEditorSavesToTheOfflineList() {
        show(createdBudget = true)
        compose.onNodeWithContentDescription("Profile").performClick()
        compose.onNodeWithTag("profile_screen").assertIsDisplayed()
        compose.onNodeWithText("Категории").performScrollTo().performClick()
        compose.runOnIdle {
            assertEquals(listOf(AppRoute.Main, AppRoute.Profile, AppRoute.Categories), navigation.backStack)
        }
        compose.waitUntil(5000) {
            compose.onAllNodesWithText("Новая категория", useUnmergedTree = true).fetchSemanticsNodes().isNotEmpty()
        }
        compose.onNodeWithText("Новая категория", useUnmergedTree = true).performClick()
        compose.onNodeWithText("Новая категория").assertIsDisplayed()
        compose.runOnIdle { assertNull((navigation.backStack.last() as AppRoute.EditCategory).categoryId) }
        compose.onNodeWithText("Удалить").assertDoesNotExist()
        compose.onNodeWithText("Сохранить").assertIsNotEnabled()
        compose.onNodeWithText("Расход").assertIsSelected()
        compose.onNodeWithText("Доход").performClick().assertIsSelected()
        compose.onNode(hasSetTextAction()).performTextInput("Возврат за товар")
        closeSoftKeyboard()
        compose.onNodeWithText("Сохранить").assertIsEnabled().performClick()
        compose.waitUntil(5000) { navigation.backStack.lastOrNull() == AppRoute.Categories }
        compose.onNode(hasScrollAction()).performScrollToNode(hasText("Возврат за товар"))
        compose.onNodeWithText("Возврат за товар").performClick()
        compose.onNodeWithText("Редактирование").assertIsDisplayed()
        compose.onNodeWithText("Доход").assertIsSelected().assertIsNotEnabled()
        compose.onNodeWithText("Сохранить").assertIsNotEnabled()
        compose.onNodeWithText("Удалить").assertDoesNotExist()
        compose.onNode(hasSetTextAction()).performTextReplacement("Возврат за билет")
        closeSoftKeyboard()
        compose.runOnUiThread { compose.activity.onBackPressedDispatcher.onBackPressed() }
        compose.onNodeWithText("Продолжить редактирование").performClick()
        compose.onNodeWithText("Возврат за билет").assertExists()
        compose.onNodeWithContentDescription("Назад").performClick()
        compose.onNodeWithText("Выйти без сохранения").performClick()
        compose.onNode(hasScrollAction()).performScrollToNode(hasText("Возврат за товар"))
        compose.onNodeWithText("Возврат за товар").assertIsDisplayed()
        compose.onNodeWithContentDescription("Назад").performClick()
        compose.onNodeWithTag("profile_screen").assertIsDisplayed()
        compose.runOnIdle { assertEquals(listOf(AppRoute.Main, AppRoute.Profile), navigation.backStack) }
    }

    @Test fun categoryDraftSurvivesRecreationAndClosesOnBudgetSwitch() {
        show(createdBudget = true, fontScale = 2f)
        val runtime = requireNotNull(env.manager.active.value)
        val category = runBlocking {
            runtime.scope.get<com.firkat.fillin.feature.categories.domain.usecase.CreateCategory>()(
                "Поездки",
                CategoryKind.Expense,
                "CAR"
            )
        }
        compose.runOnIdle {
            navigation.openCategories()
            navigation.openCategoryEditor(runtime.scope.id, category.id)
        }
        compose.waitUntil(5000) { compose.onAllNodesWithText("Сохранить").fetchSemanticsNodes().isNotEmpty() }
        val delete = compose.onNodeWithText("Удалить").assertIsDisplayed()
        val save = compose.onNodeWithText("Сохранить").assertIsDisplayed()
        assertTrue(delete.getUnclippedBoundsInRoot().bottom <= save.getUnclippedBoundsInRoot().top)
        compose.onNode(hasSetTextAction()).performTextReplacement("Черновик поездок")
        closeSoftKeyboard()
        save.assertIsEnabled()
        compose.activityRule.scenario.recreate()
        compose.setContent(hostContent)
        compose.onNodeWithText("Черновик поездок").assertExists()
        save.assertIsEnabled()

        runBlocking {
            env.manager.select(env.registry.createLocal().id)
            val session = env.manager.active.value!!.scope.get<CloudBudgetSession>()
            session.createLocal("900.00".toBigDecimal(), session.today)
        }
        compose.waitUntil(5000) { navigation.backStack.none { it is AppRoute.EditCategory } }
        compose.onNodeWithText("Черновик поездок").assertDoesNotExist()
    }

    @Test fun editsAnInactiveBudgetFromProfileAndRetainsDraftOnRecreation() {
        compose.activityRule.scenario.onActivity {
            it.enableEdgeToEdge()
            it.window.setSoftInputMode(WindowManager.LayoutParams.SOFT_INPUT_ADJUST_RESIZE)
        }
        show(createdBudget = true, fontScale = 2f)
        val activeId = requireNotNull(env.manager.active.value).profile.id
        val editedId = runBlocking {
            val profile = env.registry.createLocal("Поездка")
            env.manager.select(profile.id)
            val session = requireNotNull(env.manager.active.value).scope.get<CloudBudgetSession>()
            session.createLocal("900.00".toBigDecimal(), session.today)
            env.manager.select(activeId)
            profile.id
        }

        fun openEditor() {
            compose.waitUntil(5000) { compose.onAllNodesWithText("Поездка").fetchSemanticsNodes().isNotEmpty() }
            val card = compose.onNodeWithText("Поездка").performScrollTo()
            card.onChildren().filter(hasContentDescription("Действия с бюджетом")).onFirst().performClick()
            compose.onNodeWithText("Редактировать").performScrollTo().performClick()
            compose.waitUntil(5000) {
                compose.onAllNodesWithTag("budget_management_input").fetchSemanticsNodes().isNotEmpty()
            }
            compose.runOnIdle { assertEquals(AppRoute.BudgetEdit(editedId), navigation.backStack.last()) }
        }

        compose.onNodeWithContentDescription("Profile").performClick()
        openEditor()
        val input = compose.onNodeWithTag("budget_management_input")
        val currency = compose.onNodeWithTag("budget_management_currency")
        val save = compose.onNodeWithTag("budget_management_confirm")
        val initialSaveBottom = save.getUnclippedBoundsInRoot().bottom
        input.assertTextContains("Поездка").performClick()
        compose.waitUntil(5000) {
            ViewCompat.getRootWindowInsets(compose.activity.window.decorView)
                ?.isVisible(WindowInsetsCompat.Type.ime()) == true
        }
        assertTrue(save.assertIsDisplayed().getUnclippedBoundsInRoot().bottom < initialSaveBottom)
        input.performTextReplacement("Черновик")
        closeSoftKeyboard()
        compose.runOnUiThread { compose.activity.onBackPressedDispatcher.onBackPressed() }
        compose.onNodeWithTag("profile_screen").assertIsDisplayed()
        assertEquals("Поездка", runBlocking { env.registry.find(editedId)?.name })

        openEditor()
        input.performTextReplacement("Летняя поездка")
        closeSoftKeyboard()
        currency.performScrollTo().performClick()
        compose.onNode(hasText("Тенге") and isSelected()).assertExists()
        compose.onNodeWithText("Евро").performScrollTo().assertIsNotSelected().performClick()
        currency.assertTextContains("Евро")
        save.assertIsDisplayed().performClick()
        compose.onNodeWithText("Сменить валюту бюджета?").assertIsDisplayed()
        compose.onNodeWithText("Отмена").performClick()
        input.assertTextContains("Летняя поездка")

        compose.activityRule.scenario.recreate()
        compose.setContent(hostContent)
        compose.waitUntil(5000) {
            compose.onAllNodesWithTag("budget_management_input").fetchSemanticsNodes().isNotEmpty()
        }
        input.assertTextContains("Летняя поездка")
        currency.assertTextContains("Евро")
        save.performClick()
        compose.onNodeWithText("Сменить валюту бюджета?").assertIsDisplayed()
        compose.onNode(hasText("Сохранить") and !hasTestTag("budget_management_confirm")).performClick()
        compose.waitUntil(5000) { navigation.backStack.lastOrNull() == AppRoute.Profile }
        assertEquals(activeId, env.manager.active.value?.profile?.id)
        runBlocking {
            val profile = requireNotNull(env.registry.find(editedId))
            assertEquals("Летняя поездка", profile.name)
            val database = BudgetDatabaseFactory(env.context).open(profile)
            try {
                assertEquals("EUR", database.operations().state()?.currency)
            } finally {
                database.close()
            }
        }
    }

    private fun show(
        createdBudget: Boolean = false,
        restoration: StateRestorationTester? = null,
        fontScale: Float = 1f,
        expectedRoute: AppRoute? = if (createdBudget) AppRoute.Main else AppRoute.Auth(),
        environment: BudgetConnectionDeviceTest.Environment? = null
    ) {
        val auth = environment?.auth ?: this.auth
        val env = environment ?: this.env
        compose.runOnUiThread {
            compose.activity.window.addFlags(android.view.WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
        }
        runBlocking {
            env.manager.restore()
            if (createdBudget) {
                env.manager.active.value!!.scope.get<CloudBudgetSession>()
                    .createLocal("321.00".toBigDecimal(), java.time.LocalDate.now().minusDays(1))
            }
        }
        env.koin.loadModules(
            listOf(
                createFirstAccountModule,
                settingsModule,
                module {
                    single<AppAccess> { access }
                    single<LocalBudgetCreator> {
                        RoomLocalBudgetCreator(
                            auth,
                            env.registry,
                            env.manager,
                            BudgetDatabaseFactory(env.context),
                            get()
                        )
                    }
                    viewModel { EmailInputViewModel { email -> lookupEmail(email) } }
                    viewModel { parameters ->
                        PasswordFormViewModel(parameters.get(), parameters.get(), auth) { email ->
                            requestPasswordReset(email)
                        }
                    }
                    viewModel { EmailConfirmationViewModel(auth) }
                    viewModel {
                        authModelsCreated++
                        AuthViewModel(
                            AuthState(session = auth.session.value),
                            AuthReducer(),
                            AuthInteractor(
                                auth,
                                object : ServerAuthRepository {
                                    override suspend fun authenticate(
                                        uid: String
                                    ): ServerUser {
                                        profileCalls++
                                        return ServerUser("server-$uid", uid, null, null)
                                    }
                                },
                                Dispatchers.Main.immediate
                            )
                        )
                    }
                    single {
                        ActiveBudgetCheck(
                            auth,
                            RoomLocalBudgetRestorer(env.registry, BudgetDatabaseFactory(env.context), env.manager),
                            RoomActiveBudgetReadiness(env.manager),
                            env.manager.applicationScope + Dispatchers.Main.immediate
                        )
                    }
                    viewModel { LaunchViewModel(auth, get()) }
                    viewModel {
                        AppNavigationViewModel(
                            auth,
                            get(),
                            budgetCheck = get(),
                            access = access,
                            activeBudget = env.manager
                        )
                    }
                    viewModel {
                        com.firkat.fillin.feature.budgetsetup.ui.BudgetSetupViewModel(
                            auth, env.connection, env.creation,
                            get<LocalBudgetCreator>(),
                            env.sharing, get(), dispatcher = Dispatchers.IO, access = access, localCount = env.registry.observeLocalCount()
                        )
                    }
                    viewModel {
                        com.firkat.fillin.feature.budgetsharing.ui.FamilyBudgetJoinViewModel(auth, env.sharing)
                    }
                    viewModel { com.firkat.fillin.feature.budgetsharing.ui.FamilyMembersViewModel(env.sharing) }
                    viewModel {
                        com.firkat.fillin.feature.budgetinvitation.ui.BudgetInvitationViewModel(object : com.firkat.fillin.feature.budgetinvitation.domain.BudgetInvitationRepository {
                            override val target = kotlinx.coroutines.flow.flowOf<com.firkat.fillin.feature.budgetinvitation.domain.InvitationTarget?>(
                                null
                            )
                            override fun isCurrent(
                                target: com.firkat.fillin.feature.budgetinvitation.domain.InvitationTarget
                            ) = false
                            override suspend fun current(
                                target: com.firkat.fillin.feature.budgetinvitation.domain.InvitationTarget
                            ): com.firkat.fillin.feature.budgetinvitation.domain.BudgetInvitation? = error("Unused")
                            override suspend fun create(
                                target: com.firkat.fillin.feature.budgetinvitation.domain.InvitationTarget
                            ): com.firkat.fillin.feature.budgetinvitation.domain.CreatedInvitation = error("Unused")
                            override suspend fun revoke(
                                target: com.firkat.fillin.feature.budgetinvitation.domain.InvitationTarget,
                                invitation: com.firkat.fillin.feature.budgetinvitation.domain.BudgetInvitation
                            ) = Unit
                        })
                    }
                    viewModel {
                        com.firkat.fillin.feature.budgetupload.ui.LocalBudgetUploadViewModel(auth, env.uploadConnection)
                    }
                    single<com.firkat.fillin.feature.profile.domain.ProfileBudgetsRepository> {
                        com.firkat.fillin.feature.profile.data.RoomProfileBudgetsRepository(
                            auth,
                            env.registry,
                            env.manager,
                            BudgetDatabaseFactory(env.context),
                            env.connection,
                            get(),
                            env.uploads,
                            access = access
                        )
                    }
                    viewModel {
                        com.firkat.fillin.feature.profile.ui.ProfileViewModel(get(), auth, access) {
                            "a625153f-4be5-47b1-adfa-2c404603c034"
                        }
                    }
                    viewModel {
                        val store = object : com.firkat.fillin.feature.profile.domain.DeletionStore {
                            override fun operations() =
                                emptyList<com.firkat.fillin.feature.profile.domain.DeletionOperation>()
                            override fun save(
                                operation: com.firkat.fillin.feature.profile.domain.DeletionOperation
                            ) = Unit
                            override fun blocked(
                                uid: String
                            ) = false
                            override fun block(
                                uid: String
                            ) = Unit
                            override fun finish(
                                uid: String
                            ) = Unit
                        }
                        com.firkat.fillin.feature.profile.ui.ProfileDeletionViewModel(
                            com.firkat.fillin.feature.profile.data.ProfileDeletionCoordinator(
                                store,
                                null,
                                auth,
                                token = { error("Unused") },
                                pause = {},
                                erase = {}
                            ),
                            auth
                        )
                    }
                    viewModel {
                        com.firkat.fillin.feature.budgetmanagement.ui.BudgetManagementViewModel(
                            com.firkat.fillin.feature.budgetmanagement.data.BudgetManagement(
                                env.context, env.registryDb, env.registry, env.manager, auth,
                                env.requests, env.uploads, get(), enqueue = {}
                            ),
                            auth
                        )
                    }
                    single<GoogleSignInLauncher> { launcher }
                    viewModel { parameters ->
                        BudgetConnectionViewModel(
                            auth,
                            env.connection,
                            env.creation,
                            parameters.getOrNull<Boolean>() ?: false
                        )
                    }
                }
            )
        )
        hostContent = {
            FillinTheme {
                UnboundKoinScope(env.koin.scopeRegistry.rootScope) {
                    val density = LocalDensity.current
                    CompositionLocalProvider(LocalDensity provides Density(density.density, fontScale)) {
                        authModel = koinViewModel(viewModelStoreOwner = compose.activity)
                        navigation = koinViewModel(viewModelStoreOwner = compose.activity)
                        val launch: LaunchViewModel = koinViewModel(viewModelStoreOwner = compose.activity)
                        LaunchedEffect(launch) { launch.start() }
                        FillinNavHost(
                            launch = launch,
                            onRouteComposed = { routeComposed = true }
                        )
                    }
                }
            }
        }
        if (restoration == null) compose.setContent(hostContent) else restoration.setContent(hostContent)
        if (expectedRoute == null) return
        val tag = when (expectedRoute) {
            is AppRoute.Auth -> "auth_screen"
            AppRoute.Main -> "main_screen"
            is AppRoute.CreateFirstAccount -> "create_first_account_screen"
            else -> error("Unexpected startup route: $expectedRoute")
        }
        compose.waitUntil(5000) { compose.onAllNodesWithTag(tag).fetchSemanticsNodes().isNotEmpty() }
        compose.runOnIdle { assertEquals(listOf(expectedRoute), navigation.backStack) }
    }

    private fun openExistingBudgetSetup() {
        compose.runOnIdle { navigation.openSetup(BudgetSetupMode.Local) }
        compose.onNodeWithTag("budget_setup_screen").assertIsDisplayed()
    }

    private fun detachHost() {
        compose.activityRule.scenario.onActivity { it.setContentView(android.widget.FrameLayout(it)) }
        compose.waitForIdle()
        compose.activityRule.scenario.onActivity { it.viewModelStore.clear() }
    }

    @After fun cleanup() {
        detachHost()
        env.close()
    }

    @Test fun coldLaunchWithLocalBudgetOpensMainAndBackFromAuthReturnsToProfile() {
        show(createdBudget = true)
        compose.onNodeWithContentDescription("Profile").performClick()
        compose.onNodeWithText("Авторизоваться").performScrollTo().performClick()
        compose.onNodeWithTag("auth_screen").assertIsDisplayed()
        compose.onNodeWithTag("profile_screen").assertDoesNotExist()
        compose.runOnIdle { compose.activity.onBackPressedDispatcher.onBackPressed() }
        compose.onNodeWithTag("profile_screen").assertIsDisplayed()
        assertEquals(listOf(AppRoute.Main, AppRoute.Profile), navigation.backStack)
    }

    @Test fun accountMethodsBackReturnsToProfile() {
        env.auth.login("owner")
        show(createdBudget = true)
        compose.onNodeWithContentDescription("Profile").performClick()
        compose.onNodeWithText("Способы входа").performScrollTo().performClick()
        compose.onNodeWithTag("method_google").assertIsDisplayed()

        compose.onNodeWithText("Назад").performClick()

        compose.onNodeWithTag("profile_screen").assertIsDisplayed()
        assertEquals(listOf(AppRoute.Main, AppRoute.Profile), navigation.backStack)
    }

    @Test fun localLaunchOpensMainWhileFirebaseRestores() {
        env.auth.session.value = AuthSession.Loading
        show(createdBudget = true)
        assertMainTabsAreRoot()
        compose.runOnIdle { env.auth.login("owner") }
        compose.waitUntil(5000) { authModel.state.value.session is AuthSession.Authenticated }
        assertMainTabsAreRoot()
        assertEquals(0, pickerCalls)
    }

    @Test fun googleSignInFromAuthenticationFlowReturnsToMainTabs() {
        show(createdBudget = true)
        compose.runOnIdle { navigation.openAuthentication() }
        compose.onNodeWithText("Продолжить с Google").performClick()
        compose.waitUntil(5000) { compose.onNodeWithTag("main_screen").isDisplayed() }
        assertMainTabsAreRoot()
        assertTrue(auth.session.value is AuthSession.Authenticated)
        assertEquals(1, pickerCalls)
    }

    @Test fun logoutClearsMainHistoryEvenWhenTheLocalBudgetStillExists() {
        env.auth.login("owner")
        show(createdBudget = true)
        compose.onNodeWithContentDescription("Profile").performClick()
        compose.onNodeWithTag("sign_out_profile").performScrollTo().performClick()
        compose.onNodeWithTag("sign_out_confirm").performClick()
        compose.waitUntil(5000) { compose.onNodeWithTag("main_screen").isDisplayed() }
        compose.runOnIdle { navigation.back() }
        assertEquals(listOf(AppRoute.Main), navigation.backStack)
        assertEquals(AuthSession.Anonymous, auth.session.value)
        assertEquals(0, pickerCalls)
    }

    @Test fun explicitCloudCreationOpensAuthAndEmailOpensEmailInput() {
        show()
        openExistingBudgetSetup()
        openSetupAuth()
        compose.onNodeWithTag("auth_screen").assertIsDisplayed()
        compose.onNodeWithText("Профиль").assertDoesNotExist()
        compose.onNodeWithText("Продолжить с email").performClick()
        compose.onNodeWithTag("email_input").assertIsDisplayed()
        compose.onNodeWithTag("password_input").assertDoesNotExist()
        compose.onNodeWithText("Назад").performClick()
        compose.onNodeWithTag("auth_screen").assertIsDisplayed()
        compose.onNodeWithText("Продолжить с email").performClick()
        compose.onNodeWithTag("email_input").assertIsDisplayed()
        compose.runOnUiThread { compose.activity.onBackPressedDispatcher.onBackPressed() }
        compose.onNodeWithTag("auth_screen").assertIsDisplayed()
    }

    @Test fun authAndEmailHeadersAreNearTopWithOriginalFormSpacing() {
        show()
        val screen = compose.onNodeWithTag("auth_screen").getUnclippedBoundsInRoot()
        val screenCenter = (screen.top + screen.bottom) / 2
        val brand = compose.onNodeWithText("Firkat Labs")
        val welcomeTitle = compose.onNodeWithText("Firk Money").getUnclippedBoundsInRoot()
        val welcomeSubtitle = compose.onNodeWithText("Управление финансами").getUnclippedBoundsInRoot()
        val guest = compose.onNodeWithText("Продолжить без авторизации").getUnclippedBoundsInRoot()

        assertTrue(brand.getUnclippedBoundsInRoot().top - screen.top <= 44.dp)
        assertTrue(screen.bottom - guest.bottom >= 24.dp)
        assertTrue((welcomeTitle.top + welcomeSubtitle.bottom) / 2 < screenCenter - 24.dp)

        compose.onNodeWithText("Продолжить с email").performClick()
        val emailTitle = compose.onNodeWithText("Вход по\nemail").getUnclippedBoundsInRoot()
        val emailField = compose.onNodeWithTag("email_input").getUnclippedBoundsInRoot()
        val emailSubmit = compose.onNodeWithTag("email_submit").getUnclippedBoundsInRoot()

        assertTrue(brand.getUnclippedBoundsInRoot().top - screen.top <= 64.dp)
        assertTrue(emailTitle.bottom < emailField.top)
        assertTrue(emailSubmit.top - emailField.bottom in 7.dp..9.dp)
    }

    @Test fun forgotPasswordSendsToEnteredEmailAndReturnsToSignIn() {
        lookupEmail = { true }
        val requests = mutableListOf<String>()
        val delivery = CompletableDeferred<Unit>()
        requestPasswordReset = {
            requests += it
            delivery.await()
        }
        show()

        compose.onNodeWithText("Продолжить с email").performClick()
        compose.onNodeWithTag("email_input").performTextInput("known@example.test")
        compose.onNodeWithTag("email_submit").performScrollTo().performClick()

        val password = compose.onNodeWithTag("password_input")
        val emptyPassword = SemanticsMatcher.expectValue(SemanticsProperties.EditableText, AnnotatedString(""))
        password.assert(emptyPassword)
        compose.onNodeWithText("Забыли пароль?").performScrollTo().performClick()
        compose.onNodeWithText("Письмо будет отправлено на known@example.test").assertIsDisplayed()
        compose.onNodeWithText("Восстановить пароль").performClick()
        compose.onNodeWithContentDescription("Восстановить пароль").assertIsNotEnabled()

        compose.activityRule.scenario.recreate()
        compose.setContent(hostContent)
        compose.onNodeWithContentDescription("Восстановить пароль").assertIsNotEnabled()
        compose.runOnIdle { assertEquals(listOf("known@example.test"), requests) }
        compose.runOnIdle { delivery.complete(Unit) }
        compose.onNodeWithText("Проверьте почту и перейдите по ссылке для восстановления пароля").assertIsDisplayed()
        compose.onNodeWithText("Вернуться").performClick()

        compose.onNodeWithText("Вернуться").assertDoesNotExist()
        compose.onNodeWithText("Введите\nпароль").assertIsDisplayed()
        password.assert(emptyPassword)
    }

    @Test fun emailInputValidatesAndOpensEachPasswordForm() {
        lookupEmail = { it == "known@example.test" }
        compose.runOnUiThread {
            compose.activity.enableEdgeToEdge()
            compose.activity.window.setSoftInputMode(WindowManager.LayoutParams.SOFT_INPUT_ADJUST_RESIZE)
        }
        show()
        compose.onNodeWithText("Продолжить с email").performClick()
        compose.onNodeWithTag("email_submit").performScrollTo().performClick()
        compose.onNodeWithText("Введите адрес электронной почты.").assertIsDisplayed()
        val input = compose.onNodeWithTag("email_input")
        input.performTextInput("bad")
        input.performImeAction()
        compose.onNodeWithText("Введите email в формате name@example.com.").performScrollTo().assertIsDisplayed()
        compose.onNodeWithTag("password_input").assertDoesNotExist()

        input.performTextReplacement("known@example.test")
        input.performImeAction()
        compose.onNodeWithText("Введите\nпароль").assertIsDisplayed()
        compose.onNodeWithText("known@example.test").assertIsDisplayed()
        val password = compose.onNodeWithTag("password_input")
        val submit = compose.onNodeWithTag("password_submit")
        val isEmpty = SemanticsMatcher.expectValue(SemanticsProperties.EditableText, AnnotatedString(""))
        submit.assertTextEquals("Войти").performScrollTo().performClick()
        compose.onNodeWithText("Введите пароль.").performScrollTo().assertIsDisplayed()
        password.performTextInput("a")
        password.assert(SemanticsMatcher.keyIsDefined(SemanticsProperties.Password))
        password.performImeAction()
        password.assertIsNotFocused()
        compose.onNodeWithText("Введите пароль.").assertDoesNotExist()

        compose.onNodeWithText("Назад").performScrollTo().performClick()
        input.assertTextEquals("known@example.test")
        compose.onNodeWithTag("email_submit").performScrollTo().performClick()
        password.assert(isEmpty)
        compose.onNodeWithText("Назад").performClick()

        input.performTextReplacement("new@example.test")
        compose.onNodeWithTag("email_submit").performScrollTo().performClick()
        compose.onNodeWithText("Создайте\nпароль").assertIsDisplayed()
        compose.onNodeWithText("new@example.test").assertIsDisplayed()
        compose.onNodeWithText("Забыли пароль?").assertDoesNotExist()
        password.performTextInput("short")
        submit.assertTextEquals("Зарегистрироваться").performScrollTo().performClick()
        compose.onNodeWithText("Пароль должен содержать не менее 12 символов.").performScrollTo().assertIsDisplayed()
        password.performTextReplacement("123456789012")
        password.performImeAction()
        compose.onNodeWithText("Проверьте\nпочту").assertIsDisplayed()
        compose.onNodeWithText("Откройте письмо для new@example.test, перейдите по ссылке и вернитесь сюда.")
            .assertIsDisplayed()
        compose.onNodeWithText("Я подтвердил(а) email").assertIsDisplayed()
        compose.onNodeWithText("Отправить письмо повторно").assertIsDisplayed()
        compose.onNodeWithText("Продолжить без авторизации").assertIsDisplayed()
        compose.onNodeWithText("Назад").performClick()
        compose.onNodeWithText("Создайте\nпароль").assertIsDisplayed()
        compose.onNodeWithText("Проверьте\nпочту").assertDoesNotExist()
        password.assertIsNotFocused()
        compose.onNodeWithText("Пароль должен содержать не менее 12 символов.").assertDoesNotExist()

        compose.runOnIdle { compose.activity.onBackPressedDispatcher.onBackPressed() }
        input.assertTextEquals("new@example.test")
        compose.onNodeWithTag("email_submit").performScrollTo().performClick()
        password.assert(isEmpty)
    }

    @Test fun unverifiedEmailSignInOpensConfirmationAndReturnsToPasswordForm() {
        val email = "known@example.test"
        lookupEmail = { it == email }
        emailSignInAction = { address ->
            env.auth.session.value = AuthSession.EmailVerificationRequired(
                AuthUser("known-user", null, address, setOf("password"), false)
            )
        }
        show()
        compose.onNodeWithText("Продолжить с email").performClick()
        compose.onNodeWithTag("email_input").performTextInput(email)
        compose.onNodeWithTag("email_submit").performScrollTo().performClick()
        val password = compose.onNodeWithTag("password_input")
        password.performTextInput("example-password")
        password.performImeAction()

        val confirmation = compose.onNodeWithText("Проверьте\nпочту")
        confirmation.assertIsDisplayed()
        compose.onNodeWithText("Откройте письмо для $email, перейдите по ссылке и вернитесь сюда.")
            .assertIsDisplayed()
        compose.onNodeWithText("Назад").performClick()
        compose.onNodeWithText("Введите\nпароль").assertIsDisplayed()
        compose.onNodeWithText(email).assertIsDisplayed()
        confirmation.assertDoesNotExist()
    }

    @Test fun emailLookup404OpensSignInWithInactiveRecoveryButton() {
        lookupEmail = { throw ServerAuthFailure(ServerAuthError.NotFound) }
        show()
        compose.onNodeWithText("Продолжить с email").performClick()
        val email = compose.onNodeWithTag("email_input")
        email.performTextInput("known@example.test")
        email.performImeAction()
        compose.waitUntil(5000) { compose.onAllNodesWithTag("password_submit").fetchSemanticsNodes().isNotEmpty() }

        compose.onNodeWithTag("password_submit").assertTextEquals("Войти")
        compose.onNodeWithText("Забыли пароль?").performScrollTo().assertIsDisplayed().performClick()
        compose.onNodeWithText("Восстановление пароля").assertDoesNotExist()
        compose.onNodeWithTag("password_submit").assertTextEquals("Войти")
    }

    @Test fun verifiedEmailSignInFromProfileOpensHome() {
        lookupEmail = { true }
        emailSignInAction = { email -> env.auth.session.value = AuthSession.Authenticated(AuthUser("owner", null, email)) }
        show(createdBudget = true)
        openEmailAuthenticationFromProfile()
        submitEmailPassword("known@example.test")

        compose.waitUntil(5000) { compose.onNodeWithTag("main_screen").isDisplayed() }
        compose.onNodeWithText("Проверьте\nпочту").assertDoesNotExist()
        assertEquals(listOf(AppRoute.Main), navigation.backStack)
    }

    @Test fun confirmationShowsUnverifiedAndResendFeedbackThenOpensHomeWhenVerified() {
        var sent = 0
        sendVerificationAction = { sent++ }
        show(createdBudget = true)
        openEmailAuthenticationFromProfile()
        submitEmailPassword("new@example.test")

        val check = compose.onNodeWithText("Я подтвердил(а) email")
        check.performScrollTo().performClick()
        val unverified = compose.onNodeWithText("Адрес пока не подтверждён. Проверьте письмо и повторите проверку.")
        unverified.assertIsDisplayed()
        compose.waitUntil(10000) { !unverified.isDisplayed() }

        compose.onNodeWithText("Отправить письмо повторно").performScrollTo().performClick()
        compose.onNodeWithText("Письмо подтверждения отправлено. Откройте его в браузере и вернитесь в приложение.")
            .performScrollTo().assertIsDisplayed()
        assertEquals(2, sent)

        compose.runOnIdle {
            reloadUserAction = {
                val pending = auth.session.value as AuthSession.EmailVerificationRequired
                env.auth.session.value = AuthSession.Authenticated(pending.user.copy(emailVerified = true))
            }
        }
        check.performScrollTo().performClick()
        compose.waitUntil(5000) { compose.onNodeWithTag("main_screen").isDisplayed() }
        assertEquals(listOf(AppRoute.Main), navigation.backStack)
    }

    @Test fun confirmationErrorsShowTemporarilyAndCanBeShownAgain() {
        reloadUserAction = { throw AuthFailure(AuthError.Network) }
        show()
        submitEmailPassword("new@example.test")

        val error = compose.onNodeWithText("Не удалось выполнить вход. Проверьте интернет и повторите попытку.")
        compose.onNodeWithText("Я подтвердил(а) email").performScrollTo().performClick()
        error.assertIsDisplayed()
        compose.waitUntil(10000) { !error.isDisplayed() }

        compose.runOnIdle { sendVerificationAction = { throw AuthFailure(AuthError.Network) } }
        compose.onNodeWithText("Отправить письмо повторно").performScrollTo().performClick()
        error.assertIsDisplayed()
    }

    @Test fun guestFromConfirmationOpensMainWithAnExistingBudget() {
        show(createdBudget = true)
        openEmailAuthenticationFromProfile()
        submitEmailPassword("new@example.test")

        compose.onNodeWithText("Продолжить без авторизации").performScrollTo().performClick()
        compose.onNodeWithTag("main_screen").assertIsDisplayed()
        assertEquals(listOf(AppRoute.Main), navigation.backStack)
        assertTrue(auth.session.value is AuthSession.EmailVerificationRequired)
    }

    @Test fun guestFromConfirmationWithoutABudgetOpensFirstAccount() {
        env.auth.session.value = AuthSession.EmailVerificationRequired(
            AuthUser("pending", null, "pending@example.test", setOf("password"), false)
        )
        show(expectedRoute = null)
        compose.waitUntil(5000) { compose.onAllNodesWithText("Проверьте\nпочту").fetchSemanticsNodes().isNotEmpty() }
        compose.onNodeWithText("Продолжить без авторизации").performScrollTo().performClick()
        compose.onNodeWithTag("create_first_account_screen").assertIsDisplayed()
        assertEquals(listOf(firstAccountFromAuth), navigation.backStack)
    }

    @Test fun guestFromConfirmationReturnsToTheBudgetDraftWithLocalStorage() {
        show()
        openExistingBudgetSetup()
        compose.onNodeWithTag("budget_setup_name").performScrollTo().performTextReplacement("Поездка")
        closeSoftKeyboard()
        openSetupAuth()
        submitEmailPassword("new@example.test")

        compose.onNodeWithText("Продолжить без авторизации").performScrollTo().performClick()
        compose.onNodeWithTag("budget_setup_name").assertTextContains("Поездка")
        compose.onNodeWithTag("setup_local").assertIsSelected()
        assertEquals(listOf(AppRoute.BudgetSetup(BudgetSetupMode.Local)), navigation.backStack)
    }

    private fun openEmailAuthenticationFromProfile() {
        compose.onNodeWithContentDescription("Profile").performClick()
        compose.onNodeWithText("Авторизоваться").performScrollTo().performClick()
    }

    private fun submitEmailPassword(
        email: String
    ) {
        compose.onNodeWithText("Продолжить с email").performClick()
        compose.onNodeWithTag("email_input").performTextInput(email)
        compose.onNodeWithTag("email_submit").performScrollTo().performClick()
        compose.waitUntil(5000) { compose.onAllNodesWithTag("password_input").fetchSemanticsNodes().isNotEmpty() }
        val password = compose.onNodeWithTag("password_input")
        password.performTextInput("example-password")
        password.performImeAction()
    }

    @Test fun registrationFormRemainsUsableAtDoubleFontScale() {
        show(fontScale = 2f)
        compose.onNodeWithText("Продолжить с email").performScrollTo().performClick()
        compose.onNodeWithTag("email_input").performScrollTo().performTextInput("new@example.test")
        closeSoftKeyboard()
        compose.onNodeWithTag("email_submit").performScrollTo().performClick()
        compose.waitUntil(5000) { compose.onAllNodesWithTag("password_input").fetchSemanticsNodes().isNotEmpty() }

        val password = compose.onNodeWithTag("password_input").performScrollTo().assertIsDisplayed()
        val submit = compose.onNodeWithTag("password_submit")
        submit.performScrollTo().assertIsDisplayed().performClick()
        compose.onNodeWithText("Введите пароль.").performScrollTo().assertIsDisplayed()
        password.performScrollTo().performTextInput("123456789012")
        closeSoftKeyboard()
        submit.performScrollTo().assertIsDisplayed().performClick()
        compose.onNodeWithText("Введите пароль.").assertDoesNotExist()
        compose.onNodeWithText("Отправить письмо повторно").performScrollTo().assertIsDisplayed()
    }

    @Test fun verificationScreenOpensOnlyAfterTheEmailIsSent() {
        val firstRequest = CompletableDeferred<Unit>()
        sendVerificationAction = { firstRequest.await() }
        val restoration = StateRestorationTester(compose)
        show(restoration = restoration)
        compose.onNodeWithText("Продолжить с email").performClick()
        compose.onNodeWithTag("email_input").performTextInput("new@example.test")
        compose.onNodeWithTag("email_submit").performScrollTo().performClick()
        compose.onNodeWithTag("password_input").performTextInput("123456789012")
        val submit = compose.onNodeWithTag("password_submit")
        submit.performScrollTo().performClick()

        val confirmation = compose.onNodeWithText("Проверьте\nпочту")
        confirmation.assertDoesNotExist()
        compose.runOnIdle { firstRequest.completeExceptionally(AuthFailure(AuthError.Network)) }
        confirmation.assertDoesNotExist()

        compose.runOnIdle { sendVerificationAction = {} }
        submit.performClick()
        confirmation.assertIsDisplayed()
        restoration.emulateSavedInstanceStateRestore()
        confirmation.assertIsDisplayed()
    }

    @Test fun leavingEmailCancelsLookupAndDropsItsResult() {
        val response = CompletableDeferred<Boolean>()
        lookupEmail = { response.await() }
        show()
        compose.onNodeWithText("Продолжить с email").performClick()
        compose.onNodeWithTag("email_input").performTextInput("known@example.test")
        compose.onNodeWithTag("email_input").performImeAction()
        compose.onNodeWithTag("email_submit").assertIsNotEnabled()
        compose.onNodeWithText("Назад").performClick()
        response.complete(true)
        compose.onNodeWithTag("auth_screen").assertIsDisplayed()
        compose.onNodeWithText("Продолжить с email").performClick()
        compose.onNodeWithTag("email_input").assertIsEnabled()
        compose.onNodeWithTag("password_input").assertDoesNotExist()
    }

    @Test fun pendingEmailCanReturnToLocalBudgetThroughProfile() {
        env.auth.session.value =
            AuthSession.EmailVerificationRequired(
                AuthUser("pending", null, "pending@example.test", setOf("password"), false)
            )
        val restoration = StateRestorationTester(compose)
        show(createdBudget = true, restoration = restoration, expectedRoute = null)
        val confirmation = compose.onNodeWithText("Проверьте\nпочту")
        compose.waitUntil(5000) {
            compose.onAllNodesWithText("Проверьте\nпочту").fetchSemanticsNodes().isNotEmpty()
        }
        compose.onNodeWithText("Откройте письмо для pending@example.test, перейдите по ссылке и вернитесь сюда.")
            .assertIsDisplayed()
        restoration.emulateSavedInstanceStateRestore()
        confirmation.assertIsDisplayed()
        compose.runOnIdle { compose.activity.onBackPressedDispatcher.onBackPressed() }
        compose.onNodeWithTag("auth_screen").assertIsDisplayed()
        confirmation.assertDoesNotExist()
        compose.onNodeWithText("Продолжить без авторизации").performClick()
        compose.onNodeWithContentDescription("Profile").performClick()
        compose.onNodeWithText("Подтвердите email").performScrollTo().performClick()
        compose.onNodeWithText("Я подтвердил email").assertExists()
        compose.onNodeWithText("Продолжить локально").performScrollTo().performClick()
        compose.onNodeWithTag("profile_screen").assertIsDisplayed()
        assertTrue(auth.session.value is AuthSession.EmailVerificationRequired)
        assertEquals(listOf(AppRoute.Main, AppRoute.Profile), navigation.backStack)
    }

    @Test fun missingFirebaseConfigurationStillAllowsOpeningFirstAccount() {
        env.auth.session.value = AuthSession.Unavailable
        show()
        compose.onNodeWithText("Продолжить без авторизации").performClick()
        compose.onNodeWithText("Первый счёт").assertIsDisplayed()
        compose.onNodeWithText("Продолжить без авторизации").assertDoesNotExist()
        compose.onNodeWithTag("main_screen").assertDoesNotExist()
        assertEquals(0, pickerCalls)
    }

    @Test fun pendingGooglePickerBlocksRepeatedActionsAndCancellationPermitsRetry() {
        val result = CompletableDeferred<String>()
        launcher = GoogleSignInLauncher {
            pickerCalls++
            result.await()
        }
        show()
        openExistingBudgetSetup()
        openSetupAuth()
        compose.onNodeWithText("Продолжить с Google").performClick()
        compose.waitUntil { pickerCalls == 1 }
        compose.onNodeWithContentDescription("Продолжить с Google").assertIsNotEnabled()
        compose.onNodeWithText("Продолжить с email").assertIsNotEnabled()
        compose.onNodeWithText("Продолжить без авторизации").assertIsNotEnabled()
        compose.runOnIdle { result.completeExceptionally(GetCredentialCancellationException("Synthetic cancellation")) }
        compose.waitUntil { !authModel.state.value.busy }
        compose.onNodeWithText("Продолжить с Google").assertIsEnabled()
        compose.onNodeWithTag("auth_screen").assertIsDisplayed()
        assertNull(authModel.state.value.error)
        assertEquals(1, pickerCalls)
    }

    @Test fun activityRecreationRetainsAuthModelAndDoesNotReloadRestoredProfile() {
        env.auth.login("owner")
        show(expectedRoute = firstAccountFromLaunch)
        compose.waitUntil { profileCalls == 1 }
        val originalModel = authModel
        compose.activityRule.scenario.recreate()
        compose.setContent(hostContent)
        compose.onNodeWithTag("create_first_account_screen").assertIsDisplayed()
        assertSame(originalModel, authModel)
        assertEquals(1, authModelsCreated)
        assertEquals(1, profileCalls)
    }

    @Test fun stoppingAuthCancelsOnlyPickerAndRestartAllowsOneNewRequest() {
        var cancellations = 0
        launcher = GoogleSignInLauncher {
            pickerCalls++
            try {
                awaitCancellation()
            } finally {
                cancellations++
            }
        }
        show()
        compose.onNodeWithText("Продолжить с Google").performClick()
        compose.waitUntil { pickerCalls == 1 }
        compose.activityRule.scenario.moveToState(Lifecycle.State.CREATED)
        compose.waitUntil { !authModel.state.value.busy && cancellations == 1 }
        compose.activityRule.scenario.moveToState(Lifecycle.State.RESUMED)
        compose.onNodeWithText("Продолжить с Google").assertIsEnabled().performClick()
        compose.waitUntil { pickerCalls == 2 }
        assertEquals(1, authModelsCreated)
    }

    @Test fun leavingAuthCancelsPickerWithoutCancellingSharedModel() {
        var cancelled = false
        launcher = GoogleSignInLauncher {
            pickerCalls++
            try {
                awaitCancellation()
            } finally {
                cancelled = true
            }
        }
        show(createdBudget = true)
        compose.onNodeWithContentDescription("Profile").performClick()
        compose.onNodeWithText("Авторизоваться").performScrollTo().performClick()
        compose.onNodeWithText("Продолжить с Google").performClick()
        compose.waitUntil { pickerCalls == 1 }
        compose.runOnIdle { navigation.back() }
        compose.onNodeWithTag("profile_screen").assertIsDisplayed()
        compose.waitUntil { cancelled && !authModel.state.value.busy }
        compose.onNodeWithText("Авторизоваться").performScrollTo().performClick()
        compose.onNodeWithText("Продолжить с Google").assertIsEnabled()
        assertEquals(1, authModelsCreated)
    }

    @Test fun FirebaseExchangeFinishesAfterNavigationWithOneSharedModelAndProfileLoad() {
        val completed = CompletableDeferred<Unit>()
        var cancelled = false
        signInAction = {
            env.auth.login("owner")
            try {
                completed.await()
            } finally {
                cancelled = !completed.isCompleted
            }
        }
        show(createdBudget = true)
        compose.onNodeWithContentDescription("Profile").performClick()
        compose.onNodeWithText("Авторизоваться").performScrollTo().performClick()
        compose.onNodeWithText("Продолжить с Google").performClick()
        // Synchronize with composition before reading SnapshotStateList from the test thread.
        compose.waitUntil(timeoutMillis = 10_000) {
            compose.onAllNodesWithTag("main_screen").fetchSemanticsNodes().isNotEmpty()
        }
        compose.runOnIdle { assertEquals(listOf(AppRoute.Main), navigation.backStack) }
        assertTrue(authModel.state.value.busy)
        assertFalse(cancelled)
        compose.runOnIdle { completed.complete(Unit) }
        compose.waitUntil(timeoutMillis = 10_000) { !authModel.state.value.busy && profileCalls == 1 }
        compose.onNodeWithTag("main_screen").assertIsDisplayed()
        assertEquals(1, authModelsCreated)
    }

    @Test fun errorWhileAuthStoppedIsShownOnceAfterRestart() {
        show()
        compose.activityRule.scenario.moveToState(Lifecycle.State.CREATED)
        compose.runOnUiThread {
            authModel.onAction(AuthAction.GoogleClicked)
            authModel.onAction(AuthAction.CredentialFailed(authModel.state.value.operationId, AuthError.Network))
        }
        assertEquals(AuthError.Network, authModel.state.value.error)
        compose.activityRule.scenario.moveToState(Lifecycle.State.RESUMED)
        compose.onNodeWithText("Не удалось выполнить вход. Проверьте интернет и повторите попытку.").assertIsDisplayed()
        compose.waitUntil(10000) { authModel.state.value.error == null }
        compose.activityRule.scenario.moveToState(Lifecycle.State.CREATED)
        compose.activityRule.scenario.moveToState(Lifecycle.State.RESUMED)
        compose.onNodeWithText(
            "Не удалось выполнить вход. Проверьте интернет и повторите попытку."
        ).assertDoesNotExist()
    }

    @Test fun GoogleFailureShowsSnackbarAndRetryReturnsToMain() {
        launcher = GoogleSignInLauncher {
            if (++pickerCalls == 1) throw AuthFailure(AuthError.Network)
            "synthetic-credential"
        }
        show(createdBudget = true)
        compose.onNodeWithContentDescription("Profile").performClick()
        compose.onNodeWithText("Авторизоваться").performScrollTo().performClick()
        compose.onNodeWithText("Продолжить с Google").performClick()
        compose.onNodeWithText("Не удалось выполнить вход. Проверьте интернет и повторите попытку.").assertIsDisplayed()
        compose.onNodeWithTag("auth_screen").assertIsDisplayed()
        compose.onNodeWithText("Продолжить с Google").performClick()
        compose.onNodeWithTag("main_screen").assertIsDisplayed()
        assertEquals(2, pickerCalls)
        assertEquals(listOf(AppRoute.Main), navigation.backStack)
    }

    @Test fun guestAuthStackSurvivesSavedStateRestoration() {
        val restoration = StateRestorationTester(compose)
        show(createdBudget = true, restoration = restoration)
        compose.onNodeWithContentDescription("Profile").performClick()
        compose.onNodeWithText("Авторизоваться").performScrollTo().performClick()
        restoration.emulateSavedInstanceStateRestore()
        compose.onNodeWithTag("auth_screen").assertIsDisplayed()
        compose.runOnIdle { navigation.back() }
        compose.onNodeWithTag("profile_screen").assertIsDisplayed()
        assertEquals(0, pickerCalls)
    }

    @Test fun registrationPasswordStepSurvivesSavedStateRestoration() {
        val email = "new@example.test"
        val restoration = StateRestorationTester(compose)
        show(restoration = restoration)
        compose.onNodeWithText("Продолжить с email").performClick()
        compose.onNodeWithTag("email_input").performTextInput(email)
        compose.onNodeWithTag("email_submit").performScrollTo().performClick()
        compose.onNodeWithText("Создайте\nпароль").assertIsDisplayed()

        restoration.emulateSavedInstanceStateRestore()

        compose.onNodeWithText("Создайте\nпароль").assertIsDisplayed()
        compose.onNodeWithText(email).assertIsDisplayed()
        compose.runOnIdle { compose.activity.onBackPressedDispatcher.onBackPressed() }
        compose.onNodeWithTag("email_input").assertIsDisplayed()
    }

    @Test fun firstAccountFromLaunchCanSwitchAccounts() {
        env.auth.login("owner")
        show(expectedRoute = firstAccountFromLaunch)
        val switchAccount = compose.onNodeWithText("Сменить аккаунт").performScrollTo()
        val createAccount = compose.onNodeWithText("Создать счёт").getUnclippedBoundsInRoot()
        assertTrue(switchAccount.getUnclippedBoundsInRoot().top >= createAccount.bottom)

        switchAccount.performClick()
        compose.onNodeWithTag("auth_screen").assertIsDisplayed()
        compose.onNodeWithTag("create_first_account_screen").assertDoesNotExist()
        assertEquals(listOf(AppRoute.Auth()), navigation.backStack)

        compose.onNodeWithText("Продолжить без авторизации").performClick()
        compose.onNodeWithTag("create_first_account_screen").assertIsDisplayed()
        compose.onNodeWithText("Сменить аккаунт").assertDoesNotExist()
        assertEquals(listOf(firstAccountFromAuth), navigation.backStack)
    }

    @Test fun coldLaunchGuestCreatesFirstAccountAndReopensTheSavedBudget() {
        show()
        assertEquals(listOf(AppRoute.Auth()), navigation.backStack)
        compose.onNodeWithText("Продолжить без авторизации").performClick()
        compose.onNodeWithTag("create_first_account_screen").assertIsDisplayed()
        assertEquals(listOf(firstAccountFromAuth), navigation.backStack)

        val name = compose.onNodeWithTag("first_account_name")
        val amount = compose.onNodeWithTag("first_account_amount")
        val currency = compose.onNodeWithTag("first_account_currency")
        name.performScrollTo().performTextReplacement("Наличные")
        amount.performScrollTo().performTextReplacement("1\u202F250,50")
        closeSoftKeyboard()

        currency.performScrollTo().performClick()
        compose.onNodeWithText("Казахстанский тенге · KZT").performScrollTo().performClick()
        currency.assertTextContains("Казахстанский тенге · KZT")
        compose.onNodeWithText("₸", useUnmergedTree = true).assertExists()
        currency.performClick()
        compose.onNodeWithText("Отмена").performScrollTo().performClick()
        currency.assertTextContains("Казахстанский тенге · KZT")

        compose.onNodeWithText("Создать счёт").performScrollTo().performClick()
        compose.waitUntil(5000) { compose.onAllNodesWithTag("main_screen").fetchSemanticsNodes().isNotEmpty() }
        assertMainTabsAreRoot()

        val profile = runBlocking {
            env.registry.selected(null).also { saved ->
                assertEquals("Наличные", saved.name)
                assertEquals(BudgetProfileKind.LOCAL, saved.kind)
                env.database(saved) { db ->
                    val content = requireNotNull(db.budget().content())
                    assertTrue(content.sync.localReady)
                    assertEquals("KZT", content.sync.currency)
                    val payload = content.records.single { it.kind == "BUDGET_SETTINGS" }.payload
                    val settings = env.koin.get<Json>().decodeFromString<SyncBudgetSettings>(payload)
                    assertEquals("1250.50", settings.openingBalance)
                }
            }
        }
        assertTrue(env.server.creations.isEmpty())

        detachHost()
        compose.activityRule.scenario.recreate()
        BudgetConnectionDeviceTest.Environment(
            registryName = env.registryName,
            backend = env.backend,
            deleteOnClose = false
        ).use { restarted ->
            try {
                show(expectedRoute = AppRoute.Main, environment = restarted)
                compose.onNodeWithTag("tab_Dashboard").assertIsSelected()
                assertEquals(profile.id, restarted.manager.active.value?.profile?.id)
            } finally {
                detachHost()
            }
        }
    }

    @Test fun googleLoginWithoutReadyBudgetOpensFirstAccount() {
        env.server.budgetExists = false
        show()
        compose.onNodeWithText("Продолжить с Google").performClick()
        compose.waitUntil(5000) { navigation.backStack.toList() == listOf(firstAccountFromAuth) }
        compose.onNodeWithTag("create_first_account_screen").assertIsDisplayed()
        assertEquals(1, pickerCalls)
    }

    @Test fun offlineProfileOpensSharedSetupAndBackKeepsSelectedBudget() {
        access.revoke()
        show(createdBudget = true)
        val original = env.manager.active.value!!.profile.id
        openProfileBudgetCreation()
        compose.onNodeWithTag("setup_cloud").assertDoesNotExist()
        compose.onNodeWithTag("budget_setup_name").performScrollTo().performTextReplacement("Черновик")
        closeSoftKeyboard()
        compose.onNodeWithContentDescription("Назад").assertDoesNotExist()
        compose.onNodeWithTag("setup_back").performScrollTo().assertTextEquals("Назад").performClick()
        compose.onNodeWithTag("profile_screen").assertIsDisplayed()
        compose.onNodeWithTag("budget_setup_screen").assertDoesNotExist()
        assertEquals(original, env.manager.active.value!!.profile.id)
        compose.onNodeWithText("Создать новый").performScrollTo().performClick()
        compose.onNodeWithTag("budget_setup_name").assertTextContains("Личный бюджет")
        compose.runOnUiThread { compose.activity.onBackPressedDispatcher.onBackPressed() }
        compose.onNodeWithTag("profile_screen").assertIsDisplayed()
    }

    @Test fun creatingFromProfileSelectsTheNewBudgetAndOpensDashboard() {
        show(createdBudget = true)
        openProfileBudgetCreation()
        compose.onNodeWithTag("budget_setup_name").performScrollTo().performTextReplacement("Отпуск")
        closeSoftKeyboard()
        compose.onNodeWithTag("setup_create").performScrollTo().performClick()
        compose.waitUntil(5000) { navigation.backStack.toList() == listOf(AppRoute.Main) }
        compose.onNodeWithTag("tab_Dashboard").assertIsSelected()
        assertEquals("Отпуск", env.manager.active.value!!.profile.name)
        compose.runOnIdle { navigation.back() }
        compose.onNodeWithTag("budget_setup_screen").assertDoesNotExist()
        assertTrue(env.server.creations.isEmpty())
    }

    @Test fun profileCloudCreationSurvivesAuthenticationAndActivityRecreation() {
        env.server.budgetExists = false
        show(createdBudget = true)
        openProfileBudgetCreation()
        compose.onNodeWithTag("budget_setup_name").performScrollTo().performTextReplacement("Поездка")
        closeSoftKeyboard()
        openSetupAuth()
        compose.onNodeWithText("Продолжить с Google").performClick()
        compose.waitUntil(5000) { compose.onAllNodesWithTag("budget_setup_name").fetchSemanticsNodes().isNotEmpty() }
        compose.activityRule.scenario.recreate()
        compose.setContent(hostContent)
        compose.onNodeWithTag("budget_setup_name").assertTextContains("Поездка")
        compose.waitUntil(5000) {
            compose.onAllNodes(hasTestTag("setup_create") and isEnabled()).fetchSemanticsNodes().isNotEmpty()
        }
        compose.onNodeWithTag("setup_create").performScrollTo().performClick()
        compose.waitUntil(5000) { navigation.backStack.toList() == listOf(AppRoute.Main) }
        compose.onNodeWithTag("tab_Dashboard").assertIsSelected()
        val (request, createdBudget) = env.server.creations.values.single()
        assertEquals("Поездка", request.name)
        assertEquals(createdBudget.id, env.manager.active.value!!.profile.budgetId)
    }

    private fun openProfileBudgetCreation() {
        compose.onNodeWithContentDescription("Profile").performClick()
        compose.onNodeWithText("Создать новый").performScrollTo().performClick()
        compose.onNodeWithTag("budget_setup_screen").assertIsDisplayed()
        compose.onNodeWithTag("budget_setup_date").assertDoesNotExist()
    }

    @Test fun localSetupRotationRetainsInput() {
        val restoration = StateRestorationTester(compose)
        show(restoration = restoration)
        openExistingBudgetSetup()
        compose.onNodeWithTag("budget_setup_balance").performScrollTo().performTextReplacement("456,78")
        restoration.emulateSavedInstanceStateRestore()
        compose.onNodeWithText("456,78").assertIsDisplayed()
        closeSoftKeyboard()
        compose.onNodeWithTag("auth_screen").assertDoesNotExist()
        compose.onNodeWithTag("main_screen").assertDoesNotExist()
    }

    @Test fun googleLoginFromExistingSetupResumesCloudSetupAndCreatesBudget() {
        env.server.budgetExists = false
        show()
        openExistingBudgetSetup()
        openSetupAuth()
        compose.onNodeWithText("Продолжить с Google").performClick()
        compose.waitUntil(5000) { compose.onAllNodesWithText("Название бюджета").fetchSemanticsNodes().isNotEmpty() }
        compose.onNodeWithTag("main_screen").assertDoesNotExist()
        compose.onNodeWithTag("auth_screen").assertDoesNotExist()
        compose.onNodeWithTag("setup_cloud").assertIsSelected()
        compose.onNodeWithTag("budget_setup_name").performTextReplacement("Семейный")
        closeSoftKeyboard()
        compose.onNodeWithText("Создать бюджет").performScrollTo().performClick()
        compose.waitUntil(5000) { compose.onAllNodesWithTag("main_screen").fetchSemanticsNodes().isNotEmpty() }
        assertEquals(listOf(AppRoute.Main), navigation.backStack)
        assertEquals(1, env.server.creations.size)
        assertEquals(1, pickerCalls)
    }

    @Test fun restoredGoogleAccountCanSelectCloudBudgetInExistingSetup() {
        env.auth.login("owner")
        show(expectedRoute = firstAccountFromLaunch)
        openExistingBudgetSetup()
        compose.onNodeWithText("Выберите бюджет").performScrollTo().performClick()
        compose.waitUntil(5000) {
            compose.onAllNodesWithText("Тестовый бюджет · Владелец").fetchSemanticsNodes().isNotEmpty()
        }
        compose.onNodeWithTag("main_screen").assertDoesNotExist()
        compose.onNodeWithText("Тестовый бюджет · Владелец").performClick()
        compose.waitUntil(5000) { compose.onAllNodesWithTag("main_screen").fetchSemanticsNodes().isNotEmpty() }
        assertEquals(listOf(AppRoute.Main), navigation.backStack)
        assertEquals(0, pickerCalls)
    }

    @Test fun offlineSetupIsImmediateAndGrantPreservesDraft() {
        access.revoke()
        show(expectedRoute = firstAccountFromLaunch)
        openExistingBudgetSetup()
        compose.onNodeWithTag("auth_screen").assertDoesNotExist()
        compose.onNodeWithTag("setup_cloud").assertDoesNotExist()
        compose.onNodeWithTag("budget_setup_name").performScrollTo().performTextReplacement("Поездка")
        closeSoftKeyboard()
        compose.runOnIdle { access.mode.value = AppMode.InternalFull }
        compose.onNodeWithTag("setup_cloud").assertExists()
        compose.onNodeWithText("Поездка").assertExists()
        compose.onNodeWithTag("auth_screen").assertDoesNotExist()
    }

    @Test fun startupShowsAuthWhileAccessInitializationIsPending() {
        access.initialized.value = false
        show()
        compose.runOnIdle { assertTrue(routeComposed) }
    }

    @Test fun revocationClosesCloudRouteAndHidesProfileActions() {
        show(createdBudget = true)
        compose.onNodeWithContentDescription("Profile").performClick()
        compose.onNodeWithText("Облачная синхронизация").performScrollTo().performClick()
        assertEquals(AppRoute.CloudSync, navigation.backStack.last())
        compose.runOnIdle { access.revoke() }
        val profileStack = listOf(AppRoute.Main, AppRoute.Profile)
        compose.waitUntil(5000) { navigation.backStack.toList() == profileStack }
        compose.runOnIdle {
            navigation.openAuthentication()
            navigation.openCloudSync()
            navigation.openFamilyAccess()
            assertEquals(profileStack, navigation.backStack)
        }
        compose.onNodeWithText("Авторизоваться").assertDoesNotExist()
        compose.onNodeWithText("Облачная синхронизация").assertDoesNotExist()
        compose.onNodeWithText("О приложении").performScrollTo().performClick()
        compose.onNodeWithText("a625153f-4be5-47b1-adfa-2c404603c034").assertIsDisplayed()
        compose.onNodeWithText("Проверить доступ").assertDoesNotExist()
    }

    @Test fun revokedCloudBudgetStaysVisibleAndRejectsWrites() {
        env.koin.loadModules(listOf(module { single<AppAccess> { access } }))
        val queued = runBlocking {
            env.auth.login("owner")
            env.manager.restore()
            env.connection.connect("owner", env.connection.budgets("owner").single())
            val runtime = requireNotNull(env.manager.active.value)
            requireNotNull(env.manager.acquire(runtime.profile.syncIdentity)).use { lease ->
                val store = lease.scope.get<com.firkat.fillin.feature.sync.data.BudgetStore>()
                store.enqueue("CREATE_CATEGORY") { it.copy(name = "Поездка", kind = "EXPENSE", icon = "FOOD") }
                store.pending().single()
            }
        }
        show(expectedRoute = AppRoute.Main)
        compose.runOnIdle { access.revoke() }
        compose.onNodeWithTag("tab_AddOperation").assertDoesNotExist()
        compose.onNodeWithContentDescription("Profile").performClick()
        compose.onNodeWithText("Облачный бюджет доступен только для чтения").assertExists()
        compose.onNodeWithText("Тестовый бюджет").assertExists()
        runBlocking {
            val runtime = env.manager.active.value!!
            val lease = env.manager.acquire(runtime.profile.syncIdentity)!!
            lease.use {
                val store = lease.scope.get<com.firkat.fillin.feature.sync.data.BudgetStore>()
                val before = store.pending()
                assertEquals(listOf(queued), before)
                val error = runCatching { store.enqueue("CREATE_CATEGORY") }.exceptionOrNull()
                assertEquals("access_denied", (error as? com.firkat.fillin.feature.sync.data.BudgetLocalFailure)?.code)
                assertEquals(before, store.pending())
            }
        }
        compose.runOnIdle {
            access.mode.value = AppMode.InternalFull
            navigation.back()
            navigation.openOperationCreate()
            assertEquals(AppRoute.OperationCreate, navigation.backStack.last())
        }
    }

    private fun openSetupAuth() {
        compose.onNodeWithTag("setup_cloud").performScrollTo().performClick()
        compose.onNodeWithTag("setup_create").performScrollTo().performClick()
    }

    @Test fun guestButtonFromProfileReturnsToExistingBudget() {
        show(createdBudget = true)
        compose.onNodeWithContentDescription("Profile").performClick()
        compose.onNodeWithText("Авторизоваться").performScrollTo().performClick()
        compose.onNodeWithText("Продолжить без авторизации").performClick()
        compose.onNodeWithTag("main_screen").assertIsDisplayed()
        compose.onNodeWithTag("budget_setup_screen").assertDoesNotExist()
        assertEquals(listOf(AppRoute.Main), navigation.backStack)
    }

    @Test fun allTabsNavigateAndSystemBackReturnsThroughDashboard() {
        show(createdBudget = true)
        assertMainTabsAreRoot()
        val tabs = mapOf(
            "History" to hasTestTag("operation_history_screen"),
            "Planned" to hasTestTag("main_plans_screen"),
            "Analytics" to (hasText("Аналитика") and SemanticsMatcher.keyIsDefined(SemanticsProperties.Heading))
        )
        for ((tab, content) in tabs) {
            compose.onNodeWithTag("tab_$tab").performClick().assertIsSelected()
            compose.onNodeWithTag("tab_Dashboard").assertIsNotSelected()
            compose.onNode(content).assertIsDisplayed()
            compose.onNodeWithText("Firk Money").assertIsDisplayed()
            compose.onNodeWithTag("tab_$tab").performClick().assertIsSelected()
            compose.runOnIdle { compose.activity.onBackPressedDispatcher.onBackPressed() }
            assertMainTabsAreRoot()
        }
        compose.onNodeWithTag("tab_Planned").performClick()
        compose.onNodeWithTag("tab_Dashboard").performClick()
        assertMainTabsAreRoot()
    }

    @Test fun mainTabContentExtendsBehindTheBottomBar() {
        show(createdBudget = true)
        seedSheetOperation()
        val bottomBar = compose.onNodeWithTag("main_tabs_bar")

        compose.onNodeWithTag("tab_History").performClick()
        val history = compose.onNodeWithTag("operation_history_list")
        compose.waitUntil(5000) { history.isDisplayed() }
        assertTrue(history.getUnclippedBoundsInRoot().bottom > bottomBar.getUnclippedBoundsInRoot().bottom)

        compose.onNodeWithTag("tab_Planned").performClick()
        val upcoming = compose.onNodeWithTag("plans-upcoming-list")
        assertTrue(upcoming.getUnclippedBoundsInRoot().bottom > bottomBar.getUnclippedBoundsInRoot().bottom)
        compose.onNodeWithText("Регулярные").performClick()
        val recurring = compose.onNodeWithTag("plans-recurring-list")
        assertTrue(recurring.getUnclippedBoundsInRoot().bottom > bottomBar.getUnclippedBoundsInRoot().bottom)

        compose.onNodeWithTag("tab_Analytics").performClick()
        val heading = hasText("Аналитика") and SemanticsMatcher.keyIsDefined(SemanticsProperties.Heading)
        val analytics = compose.onNode(hasScrollAction() and hasAnyDescendant(heading), useUnmergedTree = true)
        assertTrue(analytics.getUnclippedBoundsInRoot().bottom > bottomBar.getUnclippedBoundsInRoot().bottom)
    }

    @Test fun settingsOpensOutsideMainAndBackReturnsToAnalytics() {
        show(createdBudget = true)
        compose.onNodeWithContentDescription("Настройки").performClick()
        compose.onNodeWithText("Личный профиль").assertIsDisplayed()
        compose.onNodeWithText("Текущий бюджет").assertIsDisplayed()
        compose.onNodeWithText("Мой бюджет").assertIsDisplayed()
        compose.onNodeWithText("Данные").assertExists()
        compose.onNodeWithText("Приложение").assertExists()
        compose.onNodeWithContentDescription("Назад").performClick()
        compose.onNodeWithTag("tab_Dashboard").assertIsSelected()

        val analytics = compose.onNodeWithTag("tab_Analytics")
        analytics.assertTextEquals("Аналитика").performClick()
        compose.onNodeWithContentDescription("Настройки").performClick()
        compose.onNodeWithText("Настройки").assertIsDisplayed()
        compose.onNodeWithTag("main_tabs_bar").assertDoesNotExist()
        compose.runOnIdle { assertEquals(listOf(AppRoute.Main, AppRoute.Settings), navigation.backStack) }

        compose.onNodeWithContentDescription("Назад").performClick()
        analytics.assertIsSelected()
        compose.onNodeWithContentDescription("Настройки").performClick()
        compose.runOnIdle { compose.activity.onBackPressedDispatcher.onBackPressed() }
        analytics.assertIsSelected()
    }

    @Test fun recordFabOpensFullScreenAndBackReturnsToHistory() {
        show(createdBudget = true)
        compose.onNodeWithTag("tab_History").performClick()
        val fab = compose.onNodeWithTag("record_operation_fab")
        val bottomBar = compose.onNodeWithTag("main_tabs_bar")
        compose.onNodeWithContentDescription("Записать").assertIsDisplayed()
        assertTrue(fab.getUnclippedBoundsInRoot().bottom < bottomBar.getUnclippedBoundsInRoot().top)

        fab.performClick()
        compose.onNodeWithTag("operation_create_screen").assertIsDisplayed()
        compose.onNodeWithText("Запись операции").assertIsDisplayed()
        compose.runOnIdle { assertEquals(listOf(AppRoute.Main, AppRoute.OperationCreate), navigation.backStack) }
        bottomBar.assertDoesNotExist()

        closeSoftKeyboard()
        compose.runOnIdle { compose.activity.onBackPressedDispatcher.onBackPressed() }
        compose.onNodeWithTag("operation_history_screen").assertIsDisplayed()
        compose.onNodeWithTag("tab_History").assertIsSelected()
        fab.assertIsDisplayed()
        compose.waitUntil(5000) { compose.onAllNodesWithTag("history-create").fetchSemanticsNodes().isNotEmpty() }
        compose.onNodeWithTag("history-create").performClick()
        compose.onNodeWithTag("operation_create_screen").assertIsDisplayed()
    }

    @Test fun recordSlidesOverAStationaryMainScreenInBothDirections() {
        show(createdBudget = true)
        val main = compose.onNodeWithTag("main_screen")
        val bottomBar = compose.onNodeWithTag("main_tabs_bar")
        val record = compose.onNodeWithTag("operation_create_screen")
        val mainTop = main.getUnclippedBoundsInRoot().top
        val bottomBarPosition = bottomBar.getUnclippedBoundsInRoot()

        try {
            compose.mainClock.autoAdvance = false
            compose.onNodeWithTag("record_operation_fab").performClick()
            compose.mainClock.advanceTimeBy(96)
            assertEquals(mainTop, main.getUnclippedBoundsInRoot().top)
            assertEquals(bottomBarPosition, bottomBar.getUnclippedBoundsInRoot())
            assertTrue(record.getUnclippedBoundsInRoot().top > mainTop)

            compose.mainClock.autoAdvance = true
            record.assertIsDisplayed()
            assertEquals(mainTop, record.getUnclippedBoundsInRoot().top)

            compose.mainClock.autoAdvance = false
            compose.onNodeWithContentDescription("Закрыть запись операции").performClick()
            compose.mainClock.advanceTimeBy(96)
            assertEquals(mainTop, main.getUnclippedBoundsInRoot().top)
            assertEquals(bottomBarPosition, bottomBar.getUnclippedBoundsInRoot())
            assertTrue(record.getUnclippedBoundsInRoot().top > mainTop)
        } finally {
            compose.mainClock.autoAdvance = true
        }

        record.assertDoesNotExist()
        main.assertIsDisplayed()
    }

    @Test fun selectedMainTabSurvivesActivityRecreation() {
        show(createdBudget = true)
        compose.onNodeWithTag("tab_History").performClick()
        compose.onNodeWithTag("tab_Analytics").performClick()

        compose.activityRule.scenario.recreate()
        compose.setContent(hostContent)

        compose.onNodeWithTag("tab_Analytics").assertIsSelected()
        compose.runOnIdle { compose.activity.onBackPressedDispatcher.onBackPressed() }
        assertMainTabsAreRoot()
    }

    private fun assertMainTabsAreRoot() {
        compose.onNodeWithTag("main_screen").assertIsDisplayed()
        compose.onNodeWithTag("tab_Dashboard").assertIsSelected()
        compose.onNodeWithText("Мой бюджет").assertIsDisplayed()
        compose.onNodeWithTag("auth_screen").assertDoesNotExist()
        compose.onNodeWithTag("create_first_account_screen").assertDoesNotExist()
        compose.runOnIdle { assertEquals(listOf(AppRoute.Main), navigation.backStack) }
    }

    @Test fun profileDetailsOpenOutsideMainAndBackReturnsToProfile() {
        show(createdBudget = true)
        compose.onNodeWithContentDescription("Profile").performClick()
        compose.onNodeWithText("Семейный доступ").performScrollTo().performClick()
        compose.onNodeWithTag("family_access_screen").assertIsDisplayed()
        compose.onNodeWithTag("main_screen").assertDoesNotExist()
        assertEquals(listOf(AppRoute.Main, AppRoute.Profile, AppRoute.FamilyAccess), navigation.backStack)
        compose.onNodeWithContentDescription("Назад").performClick()
        compose.onNodeWithTag("profile_screen").assertIsDisplayed()
        compose.onNodeWithText("Облачная синхронизация").performScrollTo().performClick()
        compose.onNodeWithTag("cloud_sync_screen").assertIsDisplayed()
        compose.onNodeWithTag("main_screen").assertDoesNotExist()
        assertEquals(listOf(AppRoute.Main, AppRoute.Profile, AppRoute.CloudSync), navigation.backStack)
        compose.runOnIdle { compose.activity.onBackPressedDispatcher.onBackPressed() }
        compose.onNodeWithTag("profile_screen").assertIsDisplayed()
    }

    @Test fun familyGuestAuthenticationBackReturnsToFamilyScreen() {
        show(createdBudget = true)
        compose.onNodeWithContentDescription("Profile").performClick()
        compose.onNodeWithText("Семейный доступ").performScrollTo().performClick()
        compose.onNodeWithText("Авторизоваться").performScrollTo().performClick()
        compose.onNodeWithTag("auth_screen").assertIsDisplayed()
        compose.runOnIdle { compose.activity.onBackPressedDispatcher.onBackPressed() }
        compose.onNodeWithTag("family_access_screen").assertIsDisplayed()
        compose.onNodeWithTag("main_screen").assertDoesNotExist()
    }

    @Test fun recordFabIsAvailableOnlyOnDashboardAndHistory() {
        show(createdBudget = true)
        val fab = compose.onNodeWithTag("record_operation_fab")
        listOf("Planned", "Analytics").forEach { tab ->
            compose.onNodeWithTag("tab_$tab").performClick()
            fab.assertDoesNotExist()
        }
        listOf("Dashboard", "History").forEach { tab ->
            compose.onNodeWithTag("tab_$tab").performClick()
            fab.assertIsDisplayed().performClick()
            compose.onNodeWithTag("operation_create_screen").assertIsDisplayed()
            compose.onNodeWithTag("operation-create-input").assertIsDisplayed()
            compose.onNodeWithContentDescription("Закрыть запись операции").performClick()
            compose.waitUntil(5000) { navigation.backStack.toList() == listOf(AppRoute.Main) }
            compose.onNodeWithTag("tab_$tab").assertIsSelected()
            fab.assertIsDisplayed()
        }
    }

    @Test fun savingOperationFromDashboardReturnsToDashboardAndUpdatesHistory() {
        show(createdBudget = true)
        val store = requireNotNull(env.manager.active.value).scope.get<OperationHistoryStore>()
        val category = runBlocking {
            withTimeout(5000) {
                store.context.first { context -> context.categories.any { it.name == "Продукты" } }
                    .categories.single { it.name == "Продукты" }
            }
        }
        compose.onNodeWithTag("record_operation_fab").performClick()
        compose.onNodeWithTag("operation-create-input").performTextReplacement("42.50")
        closeSoftKeyboard()
        selectRecordedCategory(category.id)
        compose.onNodeWithTag("operation-create-category-list").performScrollToKey("save")
        compose.onNodeWithTag("operation-create-save").performClick()
        compose.waitUntil(5000) { compose.onAllNodesWithTag("tab_Dashboard").fetchSemanticsNodes().isNotEmpty() }
        compose.onNodeWithTag("tab_Dashboard").assertIsSelected()
        compose.onNodeWithTag("record_operation_fab").assertIsDisplayed()
        val operation = runBlocking {
            val filter = OperationHistoryFilter.currentMonth(LocalDate.now(java.time.ZoneId.of("Asia/Almaty")))
            withTimeout(5000) { store.observeHistory(filter, 20).first { it.items.isNotEmpty() }.items.single() }
        }
        assertEquals(category.id, operation.categoryId)
        assertEquals("42.50".toBigDecimal(), operation.amount)
        compose.onNodeWithTag("tab_History").performClick()
        compose.onNodeWithTag("operation-${operation.id}").assertIsDisplayed()
    }

    @Test fun createsAnOfflineCategoryAndUsesItWithoutLosingTheOperationDraft() {
        show(createdBudget = true)
        val store = env.manager.active.value!!.scope.get<OperationHistoryStore>()
        val today = LocalDate.now(java.time.ZoneId.of("Asia/Almaty"))
        val categoryGrid = compose.onNodeWithTag("operation-create-category-list")
        val amountInput = compose.onNodeWithTag("operation-create-input")

        OperationType.entries.forEach { type ->
            val isIncome = type == OperationType.Income
            val kind = if (isIncome) CategoryKind.Income else CategoryKind.Expense
            val name = if (isIncome) "Возврат страховки" else "Ремонт техники"
            val tab = compose.onNodeWithTag("operation-create-type-${type.apiValue}")
            val filter = OperationHistoryFilter.currentMonth(today).copy(type = type)

            compose.onNodeWithTag("record_operation_fab").performClick()
            tab.performClick().assertIsSelected()
            amountInput.performTextReplacement("42.50")
            closeSoftKeyboard()

            openRecordedCategoryPicker()
            compose.onNodeWithTag("operation-create-add-category").assertIsDisplayed().performClick()
            compose.onNodeWithText(if (isIncome) "Доход" else "Расход").assertIsSelected().assertIsNotEnabled()
            compose.onNodeWithText(if (isIncome) "Расход" else "Доход").assertIsNotSelected().assertIsNotEnabled()
            if (isIncome) {
                compose.onNodeWithContentDescription("Назад").performClick()
                compose.waitUntil(5000) { navigation.backStack.lastOrNull() == AppRoute.OperationCreate }
                openRecordedCategoryPicker()
                compose.onNodeWithTag("operation-create-add-category").performClick()
                val existingIncome = runBlocking {
                    withTimeout(5000) {
                        store.context.first { context -> context.categories.any { it.kind == kind } }
                            .categories.first { it.kind == kind }
                    }
                }
                val nameInput = compose.onNode(hasSetTextAction())
                nameInput.performTextInput(existingIncome.name)
                closeSoftKeyboard()
                compose.onNodeWithText("Сохранить").performClick()
                compose.onNodeWithText("Проверьте название и иконку").assertIsDisplayed()
                nameInput.assertTextContains(existingIncome.name)
            }

            compose.onNode(hasSetTextAction()).performTextReplacement(name)
            closeSoftKeyboard()
            compose.onNodeWithText("Сохранить").performClick()
            compose.waitUntil(5000) { navigation.backStack.lastOrNull() == AppRoute.OperationCreate }

            val category = runBlocking {
                withTimeout(5000) {
                    store.context.first { it.categories.any { category -> category.name == name } }
                        .categories.single { it.name == name }
                }
            }
            assertEquals(kind, category.kind)
            assertTrue(runBlocking { store.observeHistory(filter, 100).first().items.isEmpty() })
            categoryGrid.performScrollToIndex(0)
            tab.assertIsSelected()
            amountInput.assertTextContains("42.50")
            selectRecordedCategory(category.id)
            categoryGrid.performScrollToKey("save")
            compose.onNodeWithTag("operation-create-save").performClick()
            compose.waitUntil(5000) { navigation.backStack.lastOrNull() == AppRoute.Main }

            val operation = runBlocking {
                withTimeout(5000) { store.observeHistory(filter, 100).first { it.items.isNotEmpty() }.items.single() }
            }
            assertEquals(category.id, operation.categoryId)
            assertEquals(type, operation.type)
            assertEquals("42.50".toBigDecimal(), operation.amount)
        }
    }

    @Test fun cancellingOperationCreationKeepsHistoryFilter() {
        show(createdBudget = true)
        compose.onNodeWithTag("tab_History").performClick()
        compose.onNodeWithTag("history-type-INCOME").performClick()
        assertHistoryTypeSelected(OperationType.Income)
        compose.onNodeWithTag("record_operation_fab").performClick()
        compose.onNodeWithTag("operation-create-input").performTextInput("42")
        closeSoftKeyboard()
        compose.onNodeWithContentDescription("Закрыть запись операции").performClick()
        compose.onNodeWithTag("tab_History").assertIsSelected()
        assertHistoryTypeSelected(OperationType.Income)
    }

    private fun openRecordedCategoryPicker() {
        compose.onNodeWithTag("operation-create-category-list").performScrollToKey("all-categories")
        compose.onNodeWithTag("operation-create-all-categories").performClick()
    }

    private fun selectRecordedCategory(id: String) {
        openRecordedCategoryPicker()
        compose.onNodeWithTag("operation-create-category-picker").performScrollToKey(id)
        compose.onNodeWithTag("operation-create-category-$id").performClick()
    }

    @Test fun historyFilterSurvivesSwitchingTabsAndAuthentication() {
        show(createdBudget = true)
        compose.onNodeWithTag("tab_History").performClick()
        compose.onNodeWithTag("history-type-INCOME").performClick()
        assertHistoryTypeSelected(OperationType.Income)
        compose.onNodeWithTag("tab_Planned").performClick()
        compose.onNodeWithTag("tab_History").performClick()
        assertHistoryTypeSelected(OperationType.Income)
        compose.onNodeWithTag("tab_Dashboard").performClick()
        compose.onNodeWithContentDescription("Profile").performClick()
        compose.onNodeWithText("Авторизоваться").performScrollTo().performClick()
        compose.onNodeWithText("Продолжить без авторизации").performClick()
        compose.onNodeWithTag("tab_History").performClick()
        assertHistoryTypeSelected(OperationType.Income)
    }

    @Test fun dashboardShowsTheActiveBudgetBalanceOffline() {
        show(createdBudget = true)

        val balance = hasText(formatMoney("321.00".toBigDecimal(), "KZT")) and
            hasAnyAncestor(hasTestTag("dashboard-widget-total-balance"))
        compose.waitUntil(5000) { compose.onAllNodes(balance).fetchSemanticsNodes().isNotEmpty() }
        compose.onNode(balance).performScrollTo().assertIsDisplayed()
    }

    @Test fun dashboardDetailsStayOnTheDashboard() {
        show(createdBudget = true)
        compose.onNodeWithContentDescription("Открыть расчёт дневного лимита").performScrollTo().performClick()
        assertMainTabsAreRoot()

        compose.onNodeWithText("Подробный прогноз").performScrollTo().performClick()
        compose.onNodeWithText("Подробный прогноз").assertIsDisplayed()
        compose.runOnIdle { assertEquals(listOf(AppRoute.Main), navigation.backStack) }
    }

    @Test fun dashboardScrollSurvivesTabSwitchAndSavedStateRestoration() {
        val restoration = StateRestorationTester(compose)
        show(createdBudget = true, restoration = restoration, fontScale = 2f)
        compose.waitUntil(5000) { compose.onAllNodesWithTag("dashboard-grid").fetchSemanticsNodes().isNotEmpty() }
        compose.onNodeWithTag("dashboard-grid").performScrollToNode(hasTestTag("dashboard-widget-balance-forecast"))
        val top = compose.onNodeWithTag("dashboard-widget-balance-forecast").getUnclippedBoundsInRoot().top
        compose.onNodeWithTag("tab_History").performClick()
        compose.onNodeWithTag("tab_Dashboard").performClick()
        assertEquals(top, compose.onNodeWithTag("dashboard-widget-balance-forecast").getUnclippedBoundsInRoot().top)
        restoration.emulateSavedInstanceStateRestore()
        compose.onNodeWithTag("tab_Dashboard").assertIsSelected()
        compose.waitUntil(5000) {
            compose.onAllNodesWithTag("dashboard-widget-balance-forecast").fetchSemanticsNodes().isNotEmpty()
        }
        assertEquals(top, compose.onNodeWithTag("dashboard-widget-balance-forecast").getUnclippedBoundsInRoot().top)
    }

    @Test fun historyDetailsSupportEveryDismissMethodAndKeepTheFilter() {
        show(createdBudget = true)
        val operation = seedSheetOperation()
        compose.onNodeWithTag("tab_History").performClick()
        compose.onNodeWithTag("history-type-EXPENSE").performClick()
        val dismissals: List<() -> Unit> = listOf(
            { compose.onNodeWithTag("edit_operation_close").performClick() },
            { androidx.test.espresso.Espresso.pressBack() }
        )
        dismissals.forEach { dismiss ->
            openSheet(operation)
            dismiss()
            compose.waitUntil(5000) { compose.onAllNodesWithTag("operation_details").fetchSemanticsNodes().isEmpty() }
            assertEquals(listOf(AppRoute.Main), navigation.backStack)
            compose.onNodeWithTag("tab_History").assertIsSelected()
            compose.onNode(
                hasTestTag("history-total-EXPENSE") and hasAnyAncestor(hasTestTag("history-selected-total"))
            ).assertIsDisplayed()
        }
    }

    @Test fun backFromEditedOperationAsksBeforeReturningToHistory() {
        show(createdBudget = true)
        val operation = seedSheetOperation()
        compose.onNodeWithTag("tab_History").performClick()
        openSheet(operation)
        compose.onNodeWithTag("edit_operation_input").performTextReplacement("55.00")
        closeSoftKeyboard()
        androidx.test.espresso.Espresso.pressBack()
        compose.onNodeWithText("Отменить изменения?").assertIsDisplayed()
        compose.onNodeWithText("Отмена").performClick()
        compose.onNodeWithTag("edit_operation_input").assertTextEquals("55.00")
        androidx.test.espresso.Espresso.pressBack()
        compose.onNodeWithText("Подтвердить").performClick()
        compose.onNodeWithTag("operation_history_screen").assertIsDisplayed()
    }

    @Test fun detailsSaveLocallyAndShowSuccessOnHistoryOnEveryInvocation() {
        show(createdBudget = true)
        val operation = seedSheetOperation()
        compose.onNodeWithTag("tab_History").performClick()
        repeat(2) { attempt ->
            openSheet(operation)
            compose.onNodeWithTag("edit_operation_input").performTextReplacement("${50 + attempt}.00")
            closeSoftKeyboard()
            compose.onNodeWithTag("edit_operation_save").performClick()
            compose.waitUntil(5000) { compose.onAllNodesWithTag("operation_details").fetchSemanticsNodes().isEmpty() }
            compose.onNodeWithText("Изменения сохранены").assertIsDisplayed()
            assertEquals(listOf(AppRoute.Main), navigation.backStack)
            compose.onNodeWithTag("operation-${operation.id}").assertExists()
            compose.onNodeWithContentDescription("Закрыть").performClick()
        }
    }

    @Test fun detailsAndHistoryScrollSurviveSavedStateRestoration() {
        val restoration = StateRestorationTester(compose)
        show(createdBudget = true, restoration = restoration)
        val operations = (0..23).map { seedSheetOperation("Тестовая операция $it") }
        val operation = operations[12]
        compose.onNodeWithTag("tab_History").performClick()
        compose.onNodeWithTag("operation_history_list").performScrollToNode(hasTestTag("operation-${operation.id}"))
        val row = compose.onNodeWithTag("operation-${operation.id}")
        val top = row.getUnclippedBoundsInRoot().top
        openSheet(operation)
        val route = navigation.backStack.last()
        restoration.emulateSavedInstanceStateRestore()
        compose.onNodeWithTag("operation_details").assertIsDisplayed()
        assertEquals(route, navigation.backStack.last())
        compose.onNodeWithTag("edit_operation_close").performClick()
        compose.waitUntil(5000) { compose.onAllNodesWithTag("operation_details").fetchSemanticsNodes().isEmpty() }
        compose.onNodeWithTag("tab_History").assertIsSelected()
        assertEquals(top, row.getUnclippedBoundsInRoot().top)
    }

    @Test fun switchingBudgetDismissesDetailsWithoutOpeningAnEditorInTheNewBudget() {
        show(createdBudget = true)
        val operation = seedSheetOperation()
        compose.onNodeWithTag("tab_History").performClick()
        openSheet(operation)
        runBlocking {
            env.manager.select(env.registry.createLocal().id)
            val session = env.manager.active.value!!.scope.get<CloudBudgetSession>()
            session.createLocal("900.00".toBigDecimal(), session.today)
        }
        compose.waitUntil(5000) { compose.onAllNodesWithTag("operation_details").fetchSemanticsNodes().isEmpty() }
        assertEquals(listOf(AppRoute.Main), navigation.backStack)
        compose.onNodeWithText("Изменение расхода").assertDoesNotExist()
    }

    @Test fun detailsSurviveActivityRecreationAndReturnTheirAction() {
        show(createdBudget = true)
        val operation = seedSheetOperation()
        compose.onNodeWithTag("tab_History").performClick()
        compose.onNodeWithTag("history-type-EXPENSE").performClick()
        openSheet(operation)
        val route = navigation.backStack.last()
        compose.activityRule.scenario.recreate()
        compose.activityRule.scenario.onActivity { activity ->
            activity.window.addFlags(android.view.WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
        }
        compose.setContent(hostContent)
        compose.onNodeWithTag("operation_details").assertIsDisplayed()
        compose.onNodeWithTag("tab_History").assertDoesNotExist()
        assertEquals(route, navigation.backStack.last())
        compose.onNodeWithTag("edit_operation_input").performTextReplacement("55.00")
        compose.onNodeWithTag("edit_operation_save").performClick()
        compose.waitUntil(5000) { compose.onAllNodesWithTag("operation_details").fetchSemanticsNodes().isEmpty() }
        compose.onNodeWithText("Изменения сохранены").assertIsDisplayed()
        assertHistoryTypeSelected(OperationType.Expense)
    }

    @Test fun plannedEditorsSaveAboveTheListAndKeepTheSelectedFilter() {
        show(createdBudget = true)
        val operations = seedPlannedOperations()
        compose.onNodeWithTag("tab_Planned").performClick()
        for (operation in operations) {
            compose.onNodeWithTag("planning-filter-${operation.type.name}").performClick()
            compose.onNodeWithText(plannedCategoryName(operation)).performClick()
            compose.onNodeWithTag("planning-rule-editor").assertIsDisplayed()
            assertEquals(operation.type, (navigation.backStack.last() as AppRoute.PlanningRuleEditor).type)
            compose.onNodeWithTag("planned-editor-amount").performTextReplacement("450.00")
            closeSoftKeyboard()
            compose.onNodeWithTag("planned-editor-save").performClick()
            waitForPlannedSheetToClose()
            compose.onNodeWithTag("planning-filter-selected").assertIsDisplayed()
            compose.onNodeWithTag("planning-filter-${operation.type.name}").assertDoesNotExist()
            compose.onNodeWithText(plannedCategoryName(operation)).assertIsDisplayed()
            assertEquals(listOf(AppRoute.Main), navigation.backStack)
            val saved = runBlocking {
                env.manager.active.value!!.scope.get<PlannedOperationsRepository>()
                    .getPlannedOperations(PlannedOperationsFilter.currentMonth(operation.dueOn))
                    .items.first { it.key == operation.key }
            }
            val amount = when (saved) {
                is PlannedOperation.Expense -> saved.expense.plannedAmount
                is PlannedOperation.Income -> saved.income.plannedAmount
            }
            assertEquals(0, "450.00".toBigDecimal().compareTo(amount))
            compose.onNodeWithTag("planning-filter-reset").performClick()
        }
    }

    @Test fun plannedSheetKeepsUnsavedInputAcrossActivityRecreationAndCloseReturnsToTheList() {
        show(createdBudget = true)
        val operation = seedPlannedOperations().first { it.type == PlannedOperationType.Income }
        compose.onNodeWithTag("tab_Planned").performClick()
        compose.onNodeWithTag("planning-filter-Income").performClick()
        compose.onNodeWithText(plannedCategoryName(operation)).performClick()
        compose.onNodeWithTag("planned-editor-amount").performTextReplacement("999.00")
        closeSoftKeyboard()
        val route = navigation.backStack.last()
        compose.activityRule.scenario.recreate()
        compose.activityRule.scenario.onActivity { activity ->
            activity.window.addFlags(android.view.WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
        }
        compose.setContent(hostContent)
        compose.onNodeWithTag("planning-rule-editor").assertIsDisplayed()
        compose.onNodeWithTag("planned-editor-amount").assertTextContains("999.00")
        assertEquals(route, navigation.backStack.last())
        compose.onNodeWithTag("planned-editor-close").performClick()
        compose.onNodeWithText("Подтвердить").performClick()
        waitForPlannedSheetToClose()
        compose.onNodeWithTag("planning-filter-selected").assertIsDisplayed()
        compose.onNodeWithText(plannedCategoryName(operation)).performClick()
        compose.onNodeWithTag("planned-editor-amount").assertTextContains("200.00")
        androidx.test.espresso.Espresso.pressBack()
        waitForPlannedSheetToClose()
        compose.onNodeWithTag("planning-filter-selected").assertIsDisplayed()
    }

    @Test fun plannedCreationUsesSheetsAndBudgetSwitchDismissesTheEditor() {
        show(createdBudget = true)
        compose.onNodeWithTag("tab_Planned").performClick()
        compose.onNodeWithTag("planned-create").performClick()
        compose.onNodeWithTag("planning-rule-editor").assertIsDisplayed()
        assertEquals(PlannedOperationType.Expense, (navigation.backStack.last() as AppRoute.PlanningRuleEditor).type)
        compose.onNodeWithTag("planned-editor-close").performClick()
        waitForPlannedSheetToClose()

        compose.onNodeWithTag("planning-filter-Income").performClick()
        compose.onNodeWithTag("planned-create").performClick()
        compose.onNodeWithTag("planning-rule-editor").assertIsDisplayed()
        assertEquals(PlannedOperationType.Income, (navigation.backStack.last() as AppRoute.PlanningRuleEditor).type)
        compose.onNodeWithTag("planned-editor-close").performClick()
        waitForPlannedSheetToClose()
        compose.onNodeWithTag("planning-filter-reset").performClick()

        val operation = seedPlannedOperations().first { it.type == PlannedOperationType.Expense }
        compose.onNodeWithText(plannedCategoryName(operation)).performClick()
        compose.onNodeWithTag("planning-rule-editor").assertIsDisplayed()
        runBlocking {
            env.manager.select(env.registry.createLocal().id)
            val session = env.manager.active.value!!.scope.get<CloudBudgetSession>()
            session.createLocal("900.00".toBigDecimal(), session.today)
        }
        waitForPlannedSheetToClose()
        assertFalse(navigation.backStack.any { it is AppRoute.PlanningRuleEditor })
    }

    private fun waitForPlannedSheetToClose() {
        compose.waitUntil(5000) {
            compose.onAllNodesWithTag("planning-rule-editor").fetchSemanticsNodes().isEmpty()
        }
    }

    @Test fun mainPlansFiltersUpcomingAndSavesRuleFromBottomSheet() {
        show(createdBudget = true)
        val seeded = seedPlannedOperations()
        val expense = seeded.filterIsInstance<PlannedOperation.Expense>().first()
        val income = seeded.filterIsInstance<PlannedOperation.Income>().single()

        compose.onNodeWithTag("tab_Planned").performClick().assertIsSelected()
        compose.onNodeWithTag("main_plans_screen").assertIsDisplayed()
        compose.onNodeWithText("Предстоящие").assertIsSelected()
        compose.waitUntil(5000) {
            compose.onNodeWithTag("plans-occurrence-${expense.key}").isDisplayed()
        }
        compose.onNodeWithText("Доходы").performClick().assertIsSelected()
        compose.onNodeWithTag("plans-occurrence-${expense.key}").assertDoesNotExist()
        compose.onNodeWithTag("plans-occurrence-${income.key}").assertIsDisplayed()

        compose.onNodeWithText("Регулярные").performClick().assertIsSelected()
        val ruleKey = "plans-rule-Expense:${expense.expense.ruleId}"
        compose.onNodeWithText("Ежемесячные").assertIsDisplayed()
        compose.onNodeWithTag(ruleKey).performClick()
        val editor = navigation.backStack.last() as AppRoute.PlanningRuleEditor
        assertTrue(editor.asBottomSheet)
        assertEquals(expense.expense.ruleId, editor.ruleId)
        compose.waitUntil(5000) {
            compose.onAllNodes(hasTestTag("rule-name") and isEnabled()).fetchSemanticsNodes().isNotEmpty()
        }
        compose.onNodeWithTag("rule-name").performTextReplacement("Домашний интернет")
        closeSoftKeyboard()
        compose.onNodeWithTag("planned-editor-save").assertIsEnabled().performClick()
        waitForPlannedSheetToClose()
        compose.onNodeWithText("Регулярные").assertIsSelected()
        compose.onNodeWithTag(ruleKey).assertTextContains("Домашний интернет")

        compose.onNodeWithText("Предстоящие").performClick()
        compose.onNodeWithText("Доходы").assertIsSelected()
        compose.onNodeWithText("Расходы").performClick()
        compose.onAllNodesWithText("Домашний интернет").onFirst().assertIsDisplayed()
    }

    private fun plannedCategoryName(
        operation: PlannedOperation
    ): String = when (operation) {
        is PlannedOperation.Expense -> operation.expense.categoryName
        is PlannedOperation.Income -> operation.income.categoryName
    }

    private fun seedPlannedOperations(): List<PlannedOperation> = runBlocking {
        val scope = env.manager.active.value!!.scope
        val store = scope.get<OperationHistoryStore>()
        val context = store.context.first { it.initialSyncComplete && it.categories.isNotEmpty() }
        val today = LocalDate.now(java.time.ZoneId.of("Asia/Almaty"))
        scope.get<PlannedExpensesRepository>().createRule(
            context.categories.first { it.kind == CategoryKind.Expense }.id,
            "100.00".toBigDecimal(),
            PlannedExpenseFrequency.Monthly,
            today.dayOfMonth,
            today
        )
        scope.get<PlannedIncomesRepository>().createPlannedIncome(
            context.categories.first { it.kind == CategoryKind.Income }.id,
            "200.00".toBigDecimal(),
            today
        )
        scope.get<PlannedOperationsRepository>().getPlannedOperations(PlannedOperationsFilter.currentMonth(today)).items
    }

    private fun seedSheetOperation(
        description: String = "Тестовая операция"
    ): Operation = runBlocking {
        val store = env.manager.active.value!!.scope.get<OperationHistoryStore>()
        val context = store.context.first { it.initialSyncComplete && it.categories.isNotEmpty() }
        val category = context.categories.first { it.kind == CategoryKind.Expense }
        val today = LocalDate.now(java.time.ZoneId.of("Asia/Almaty"))
        store.create(NewOperation(OperationType.Expense, category.id, "42.00".toBigDecimal(), today, description))
        store.observeHistory(OperationHistoryFilter.currentMonth(today), 100).first { page ->
            page.items.any { it.description == description }
        }.items.first { it.description == description }
    }

    private fun assertHistoryTypeSelected(
        type: OperationType
    ) {
        val total =
            hasTestTag("history-total-${type.apiValue}") and hasAnyAncestor(hasTestTag("history-selected-total"))
        compose.waitUntil(5000) { compose.onAllNodes(total).fetchSemanticsNodes().isNotEmpty() }
        compose.onNode(total).assertIsDisplayed()
    }

    private fun openSheet(
        operation: Operation
    ) {
        compose.waitUntil(5000) {
            compose.onAllNodesWithTag("operation-${operation.id}").fetchSemanticsNodes().isNotEmpty()
        }
        compose.onNodeWithTag("operation-${operation.id}").performClick()
        compose.onNodeWithTag("operation_details").assertIsDisplayed()
        compose.waitUntil(5000) { compose.onAllNodesWithTag("edit_operation_input").fetchSemanticsNodes().isNotEmpty() }
        compose.runOnIdle {
            val details = navigation.backStack.last() as AppRoute.OperationDetails
            assertEquals(listOf(AppRoute.Main, details), navigation.backStack)
            assertEquals(operation.id, details.operationId)
            assertEquals(env.manager.active.value!!.scope.id, details.budgetScopeId)
        }
        compose.onNodeWithTag("main_tabs_bar").assertDoesNotExist()
    }

    @Test fun switchingBudgetKeepsProfileScrollPosition() {
        show(createdBudget = true)
        val other = runBlocking {
            val originalId = env.manager.active.value!!.profile.id
            val profile = env.registry.createLocal("Резервный бюджет")
            env.manager.select(profile.id)
            val session = env.manager.active.value!!.scope.get<CloudBudgetSession>()
            session.createLocal("900.00".toBigDecimal(), session.today)
            env.manager.select(originalId)
            profile
        }
        compose.onNodeWithContentDescription("Profile").performClick()
        val card = compose.onNodeWithText("Резервный бюджет")
        compose.waitUntil(5000) {
            compose.onAllNodesWithText("Резервный бюджет").fetchSemanticsNodes().isNotEmpty()
        }
        val sync = compose.onNodeWithText("Облачная синхронизация").performScrollTo()
        val position = sync.fetchSemanticsNode().boundsInRoot
        runBlocking { env.manager.select(other.id) }
        compose.waitUntil(5000) {
            compose.onAllNodes(hasText("Резервный бюджет") and isSelected()).fetchSemanticsNodes().isNotEmpty()
        }
        card.assertIsSelected()
        compose.onNodeWithTag("profile_screen").assertIsDisplayed()
        sync.assertIsDisplayed()
        assertEquals(position, sync.fetchSemanticsNode().boundsInRoot)
    }

    @Test fun switchingBudgetClearsMainModelsWithoutLeakingThePreviousFilter() {
        show(createdBudget = true)
        compose.onNodeWithTag("tab_History").performClick()
        compose.onNodeWithTag("history-type-INCOME").performClick()
        assertHistoryTypeSelected(OperationType.Income)
        runBlocking {
            env.manager.select(env.registry.createLocal().id)
            val session = env.manager.active.value!!.scope.get<CloudBudgetSession>()
            session.createLocal("900.00".toBigDecimal(), session.today)
        }
        compose.waitUntil(5000) {
            compose.onAllNodesWithTag("main_screen").fetchSemanticsNodes().isNotEmpty() &&
                !navigation.resolvingBudget.value
        }
        compose.onNodeWithTag("tab_History").performClick()
        compose.onNodeWithTag("history-selected-total").assertDoesNotExist()
        compose.onNodeWithTag("history-type-INCOME").assertIsNotSelected()
        compose.onNodeWithTag("history-type-EXPENSE").assertIsNotSelected()
    }
}
