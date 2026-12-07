package com.firkat.fillin.feature.sync.data

import androidx.room.withTransaction
import com.firkat.fillin.core.database.*
import com.firkat.fillin.feature.budgetprofile.domain.BudgetCurrency
import com.firkat.fillin.feature.categories.domain.model.isValidCategoryName
import com.firkat.fillin.feature.operationhistory.data.local.*
import com.firkat.fillin.feature.operationhistory.data.sync.OperationSyncScheduler
import com.firkat.fillin.feature.operationhistory.domain.repository.*
import com.firkat.fillin.feature.operationhistory.domain.usecase.OperationPlanSuggestionPolicy
import com.firkat.fillin.feature.plannedoperations.domain.model.*
import com.firkat.fillin.feature.sync.domain.*
import java.time.Clock
import java.time.LocalDate
import java.time.ZoneId
import java.util.UUID
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.*
import kotlinx.coroutines.withContext
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.jsonObject

class BudgetLocalFailure(val code: String) : Exception(code)

class BudgetStore(
    private val database: OperationDatabase,
    private val scheduler: OperationSyncScheduler,
    private val json: Json,
    private val clock: Clock = Clock.system(ZoneId.of("Asia/Almaty")),
    private val canWrite: () -> Boolean = { true },
    private val currencyOverride: Flow<BudgetCurrencyOverride> = flowOf(BudgetCurrencyOverride()),
    private val suggestionPolicy: OperationPlanSuggestionPolicy = OperationPlanSuggestionPolicy()
) : BudgetSyncControl,
    OperationPlanLinkStore,
    OperationPlanOfferStore,
    PlanPaymentRemainderStore {
    internal fun checkWritable() {
        if (!canWrite()) throw BudgetLocalFailure("access_denied")
    }

    private val dao get() = database.budget()

    internal suspend fun accountingStart() = java.time.Instant.parse(
        requireNotNull(dao.content()).sync.accountingStartedAt
    ).atZone(ZoneId.of("Asia/Almaty")).toLocalDate()

    internal fun currentDate() = today()
    private fun today() = LocalDate.now(clock.withZone(ZoneId.of("Asia/Almaty")))

    internal fun observeContent(): Flow<BudgetContent?> =
        combine(dao.observeContent(), currencyOverride) { content, override ->
            content?.withCurrency(override)
        }

    val currency: Flow<BudgetCurrency> =
        combine(database.operations().observeState(), currencyOverride) { state, override ->
            BudgetCurrency.valueOf(override.resolve(state))
        }.distinctUntilChanged()

    private fun BudgetContent.withCurrency(
        override: BudgetCurrencyOverride
    ): BudgetContent {
        val currency = override.resolve(sync)
        return if (currency == sync.currency) this else copy(sync = sync.copy(currency = currency))
    }

    private fun BudgetCurrencyOverride.resolve(
        state: OperationSyncState?
    ): String = pending ?: confirmed?.takeIf { version > (state?.currencyVersion ?: -1) } ?: state?.currency
        ?: BudgetCurrency.KZT.name

    private suspend fun currentContent() = dao.content()?.withCurrency(currencyOverride.first())

    internal fun project(
        content: BudgetContent
    ) = BudgetProjection(content, json, today())

    internal suspend fun snapshot(): BudgetProjection = project(requireNotNull(currentContent()))

    override val context: Flow<BudgetSyncContext> =
        observeContent().map { content ->
            if (content == null) {
                BudgetSyncContext()
            } else {
                val blocked =
                    content.sync.errorCode in
                        setOf("email_not_verified", "scope_changed", "unauthorized", "access_denied")
                BudgetSyncContext(
                    content.sync.localReady || content.sync.initialSyncComplete,
                    (content.sync.localReady || content.sync.initialSyncComplete) &&
                        content.sync.role == "OWNER" &&
                        (!blocked || content.sync.protocolVersion >= 4),
                    content.sync.isSyncing,
                    content.commands.count {
                        it.status == "PENDING" ||
                            it.status == "ACKNOWLEDGED" &&
                            (it.receiptRevision ?: Long.MAX_VALUE) > content.sync.lastRevision
                    },
                    content.sync.errorCode,
                    content.commands
                        .filter {
                            it.status in setOf("CONFLICT", "REJECTED", "BLOCKED")
                        }.sortedBy { it.createdOrder }
                        .map { issue(content, it) },
                    content.commands
                        .filter {
                            it.status == "PENDING" ||
                                it.status == "ACKNOWLEDGED" &&
                                (it.receiptRevision ?: Long.MAX_VALUE) > content.sync.lastRevision
                        }.sortedBy {
                            it.createdOrder
                        }.map { issue(content, it).let { issue -> "${issue.title}: ${issue.local}" } },
                    cloudEnabled = content.sync.cloudEnabled,
                    lastSyncedAt = content.sync.lastSyncedAt,
                    keepLocalAccess = content.sync.protocolVersion >= 4,
                    importedLocalOnly = content.sync.importedLocalOnly
                )
            }
        }

    fun observeCategories() = dao.observeContent().map { content ->
        if (content == null ||
            content.sync.protocolVersion < 4 &&
            content.sync.errorCode in setOf("unauthorized", "access_denied", "scope_changed")
        ) {
            emptyList()
        } else {
            project(content).categoryList()
        }
    }

    fun observePlans(
        filter: PlannedOperationsFilter
    ) = observePlans { filter }

    internal fun observePlans(
        filter: () -> PlannedOperationsFilter
    ) = observeContent()
        .filter {
            (it?.sync?.localReady == true || it?.sync?.initialSyncComplete == true) ||
                it?.sync?.errorCode in setOf("unauthorized", "access_denied", "scope_changed")
        }.map { content ->
            if (content == null ||
                !(content.sync.localReady || content.sync.initialSyncComplete)
            ) {
                throw BudgetLocalFailure("not_initialized")
            }
            if (content.sync.protocolVersion < 4 &&
                content.sync.errorCode in
                setOf("unauthorized", "access_denied", "scope_changed")
            ) {
                throw BudgetLocalFailure("forbidden")
            }
            project(content).plans(filter())
        }.flowOn(kotlinx.coroutines.Dispatchers.Default)

    fun observePlanningRules(
        includeSettled: Boolean = false,
        includeInactiveIncomeRules: Boolean = false
    ) = observeContent()
        .filter {
            (it?.sync?.localReady == true || it?.sync?.initialSyncComplete == true) ||
                it?.sync?.errorCode in setOf("unauthorized", "access_denied", "scope_changed")
        }.map { content ->
            if (content == null ||
                !(content.sync.localReady || content.sync.initialSyncComplete)
            ) {
                throw BudgetLocalFailure("not_initialized")
            }
            if (content.sync.protocolVersion < 4 &&
                content.sync.errorCode in
                setOf("unauthorized", "access_denied", "scope_changed")
            ) {
                throw BudgetLocalFailure("forbidden")
            }
            project(content).planningRules(includeSettled, includeInactiveIncomeRules)
        }.flowOn(kotlinx.coroutines.Dispatchers.Default)

    fun observeHistoryContent(): Flow<LocalHistoryContent?> = observeContent().map { c ->
        c?.let {
            project(it).let { p ->
                LocalHistoryContent(it.sync, p.operations.values.toList(), p.categories.values.toList())
            }
        }
    }

    suspend fun historySnapshot(): LocalHistoryContent? = currentContent()?.let { c ->
        project(c).let { LocalHistoryContent(c.sync, it.operations.values.toList(), it.categories.values.toList()) }
    }

    override fun observeLinks(
        operationId: String
    ): Flow<OperationPlanLinks> = observeOfferContext(operationId).map {
        if (canWrite()) it.links else it.links.copy(remainder = null)
    }.distinctUntilChanged()

    override fun observeOfferContext(
        operationId: String
    ): Flow<OperationPlanLinkContext> = observeContent().map { content ->
        content?.let { project(it).planLinkContext(operationId) } ?: OperationPlanLinkContext()
    }.distinctUntilChanged().flowOn(Dispatchers.Default)

    override suspend fun proposal(
        operationId: String
    ): OperationPlanOffer? = withContext(Dispatchers.Default) {
        val content = currentContent() ?: return@withContext null
        val payload = dao.proposal(content.sync.scopeKey, operationId)
            ?.takeIf { it.decision == "PENDING" }?.payload ?: return@withContext null
        if ("formatVersion" in json.parseToJsonElement(payload).jsonObject) {
            val stored = json.decodeFromString<StoredPlanOffer>(payload)
            stored.offer.takeIf { stored.formatVersion == OFFER_FORMAT_VERSION }
        } else {
            // Old records can be read explicitly, but never start a new automatic offer.
            val operation = project(content).planLinkContext(operationId).operation ?: return@withContext null
            val plan = json.decodeFromString<SuggestedPlan>(payload).copy(currency = operation.currency)
            OperationPlanOffer(operation, PlanSuggestion.Recommended(plan))
        }
    }

    override suspend fun prepareOffer(
        operationId: String
    ): Boolean = withContext(Dispatchers.Default) {
        checkWritable()
        val content = currentContent() ?: return@withContext false
        writable(content, allowMember = true)
        val scope = content.sync.scopeKey
        if (dao.proposal(scope, operationId) != null) return@withContext false
        val projection = project(content)
        val context = projection.planLinkContext(operationId)
        val offer = context.operation?.let { operation ->
            val suggestion = suggestionPolicy.suggest(
                operation,
                projection.categories[operation.categoryId]?.dictionaryKey,
                context.isLinked,
                alreadyProcessed = false,
                context.links.candidates
            )
            if (suggestion == PlanSuggestion.None) null else OperationPlanOffer(operation, suggestion)
        }
        database.withTransaction {
            checkWritable()
            val state = database.operations().state() ?: return@withTransaction false
            if (state.scopeKey != scope || dao.proposal(scope, operationId) != null) {
                return@withTransaction false
            }
            writable(content.copy(sync = state), allowMember = true)
            val payload = offer?.let { json.encodeToString(StoredPlanOffer(OFFER_FORMAT_VERSION, it)) }
            dao.putProposal(
                OperationPlanProposal(
                    scope,
                    operationId,
                    payload,
                    if (offer ==
                        null
                    ) {
                        "NONE"
                    } else {
                        "PENDING"
                    }
                )
            )
            offer != null
        }
    }

    override suspend fun confirmOffer(
        operationId: String,
        operation: PlanLinkOperation,
        plan: SuggestedPlan
    ) = database.withTransaction {
        checkWritable()
        val content = currentContent() ?: throw BudgetLocalFailure("not_initialized")
        writable(content, allowMember = true)
        val stored = dao.proposal(content.sync.scopeKey, operationId)
        val context = project(content).planLinkContext(operationId)
        if (stored?.decision != "PENDING" || context.isLinked || context.operation == null) {
            throw BudgetLocalFailure("plan_unavailable")
        }
        if (!operation.matches(context.operation)) throw BudgetLocalFailure("operation_changed")
        val current = context.links.candidates.firstOrNull {
            it.target.stableKey == plan.target.stableKey && it.target.type == plan.target.type
        } ?: throw BudgetLocalFailure("plan_unavailable")
        if (!plan.matches(current)) throw BudgetLocalFailure("plan_changed")
        writeLink(operationId, current, operation.version, stored.payload)
    }

    override suspend fun dismissProposal(
        operationId: String
    ) = database.withTransaction {
        checkWritable()
        val content = dao.content() ?: return@withTransaction
        val old = dao.proposal(content.sync.scopeKey, operationId)
        dao.putProposal(OperationPlanProposal(content.sync.scopeKey, operationId, old?.payload, "DISMISSED"))
    }

    override suspend fun setLink(
        operationId: String,
        plan: SuggestedPlan,
        operationVersion: Long
    ) {
        database.withTransaction {
            writeLink(operationId, plan, operationVersion, json.encodeToString(plan))
        }
    }

    private suspend fun writeLink(
        operationId: String,
        plan: SuggestedPlan,
        operationVersion: Long,
        payload: String?
    ) {
        enqueue("SET_OPERATION_PLAN_LINK", operationId, operationVersion) {
            it.copy(planTarget = plan.target, expectedPlanVersion = plan.version)
        }
        val scope = requireNotNull(dao.content()).sync.scopeKey
        dao.putProposal(OperationPlanProposal(scope, operationId, payload, "CONFIRMED"))
    }

    override suspend fun removeLink(
        operationId: String,
        operationVersion: Long
    ) {
        database.withTransaction {
            enqueue("REMOVE_OPERATION_PLAN_LINK", operationId, operationVersion)
            dismissProposal(operationId)
        }
    }

    override suspend fun decide(
        operationId: String,
        shown: PlanPaymentRemainder,
        close: Boolean
    ) = database.withTransaction {
        checkWritable()
        val content = currentContent() ?: throw BudgetLocalFailure("not_initialized")
        writable(content)
        val projection = project(content)
        val current = projection.links(operationId).remainder
            ?: throw BudgetLocalFailure("plan_unavailable")
        if (!shown.plan.matches(current.plan) ||
            shown.appliedAmount.compareTo(current.appliedAmount) != 0 ||
            shown.expectedOn != current.expectedOn
        ) throw BudgetLocalFailure("plan_changed")
        val target = current.plan.target
        val expense = target.type == "EXPENSE"
        if (!close && expense) return@withTransaction
        val id = target.planId ?: target.stableKey
        val contributors = projection.paymentContributors(target, id)
        val dependencies = content.commands.filter {
            it.kind == "LEDGER" && it.entityId in contributors &&
                it.status in setOf("PENDING", "CONFLICT", "BLOCKED", "REJECTED")
        }.map { it.requestId }
        val type = when {
            !close -> "CONFIRM_REMAINDER_INCOME"
            expense -> "CLOSE_EXPENSE"
            else -> "CLOSE_INCOME"
        }
        enqueue(type, id, current.plan.version, additionalDependencies = dependencies) {
            it.copy(
                ruleId = target.ruleId,
                dueOn = target.dueOn.takeIf { expense },
                scheduledOn = target.scheduledOn.takeIf { !expense && target.ruleId != null },
                expectedAppliedAmount = current.appliedAmount.toPlainString(),
                remainderAmount = current.plan.remainingAmount.takeUnless { close },
                remainderDueOn = current.expectedOn?.toString().takeUnless { close },
                remainderReceived = current.appliedAmount.toPlainString().takeUnless { close }
            )
        }
        Unit
    }

    override fun requestSync() = scheduler.schedule()

    override suspend fun retryRejectedCommands() {
        database.withTransaction {
            val content = dao.content() ?: return@withTransaction
            if (content.sync.role != "OWNER" ||
                !canWrite() ||
                !(content.sync.localReady || content.sync.initialSyncComplete)
            ) {
                return@withTransaction
            }
            // Replay the exact v4 request: changing its ID or frozen payload could duplicate a commit.
            content.commands.filter { it.protocolVersion >= 4 && it.status == "REJECTED" }.forEach {
                dao.update(it.copy(status = "PENDING", errorCode = null))
            }
            // Only release dependencies whose parents are now eligible; conflicts stay blocked.
            do {
                val commands = dao.commands(content.sync.scopeKey).associateBy { it.requestId }
                val ready = commands.values.filter { item ->
                    item.protocolVersion >= 4 &&
                        item.status == "BLOCKED" &&
                        item.errorCode == "dependency_failed" &&
                        (
                            listOfNotNull(item.predecessor, item.dependency) +
                                json.decodeFromString<List<String>>(item.dependencies)
                            ).all { parent ->
                            commands[parent]?.status in setOf("PENDING", "ACKNOWLEDGED")
                        }
                }
                ready.forEach { dao.update(it.copy(status = "PENDING", errorCode = null)) }
            } while (ready.isNotEmpty())
        }
        scheduler.schedule()
    }

    suspend fun enqueue(
        type: String,
        entityId: String = UUID.randomUUID().toString(),
        expectedVersion: Long? = null,
        observedCategoryRevision: Long? = null,
        additionalDependencies: List<String> = emptyList(),
        edit: (BudgetSyncCommand) -> BudgetSyncCommand = { it }
    ): String {
        database.withTransaction {
            checkWritable()
            val content = dao.content() ?: throw BudgetLocalFailure("not_initialized")
            writable(
                content,
                type in setOf("CREATE_OPERATION", "UPDATE_OPERATION", "REFUND_OPERATION") ||
                    type in BudgetProjection.LINK_COMMANDS
            )
            val projection = project(content)
            var command =
                edit(
                    BudgetSyncCommand(
                        UUID.randomUUID().toString(),
                        content.sync.householdId,
                        content.sync.memberId,
                        type,
                        entityId,
                        today().toString()
                    )
                )
            if (content.sync.protocolVersion >= 4) {
                val category = projection.categories[entityId]
                val income = projection.incomeRules[entityId] ?: projection.incomes[entityId]
                if (type == "UPDATE_CATEGORY" &&
                    category != null
                ) {
                    command =
                        command.copy(
                            name = command.name ?: category.name,
                            icon = command.icon ?: category.iconCode,
                            kind = category.kind
                        )
                }
                if (type in setOf("UPDATE_INCOME", "UPDATE_INCOME_RULE") &&
                    income != null
                ) {
                    command =
                        command.copy(
                            categoryId = command.categoryId ?: income.categoryId,
                            amount =
                            command.amount ?: income.amount,
                            dueOn = command.dueOn ?: income.dueOn
                        )
                }
                if (type == "UPDATE_RULE") {
                    projection.plans(PlannedOperationsFilter())
                    projection.rules[entityId]?.let { rule ->
                        command =
                            command.copy(
                                categoryId = command.categoryId ?: rule.categoryId,
                                frequency =
                                command.frequency ?: rule.frequency,
                                scheduleValue = if (command.frequency ==
                                    "ONCE"
                                ) {
                                    null
                                } else {
                                    command.scheduleValue ?: rule.scheduleValue
                                },
                                startsOn =
                                command.startsOn ?: rule.startsOn
                            )
                    }
                }
                if (type in setOf("UPDATE_OPERATION", "REFUND_OPERATION")) {
                    projection.operations[entityId]?.let { operation ->
                        command = command.copy(
                            categoryId = if (command.replaceDetails) command.categoryId else operation.categoryId,
                            kind = operation.type,
                            occurredOn = operation.occurredOn,
                            description = if (command.replaceDetails) command.description else operation.description
                        )
                    }
                }
            }
            val kind = command.entityKind()
            var prior =
                content.commands
                    .filter {
                        it.entityId == entityId &&
                            it.kind == kind &&
                            it.status != "CANCELLED" &&
                            !(
                                it.status == "ACKNOWLEDGED" &&
                                    (it.receiptRevision ?: Long.MAX_VALUE) <= content.sync.lastRevision
                                )
                    }.maxByOrNull { it.createdOrder }
            if (prior?.status in setOf("CONFLICT", "REJECTED") && content.sync.protocolVersion >= 4) {
                val failed = requireNotNull(prior)
                dao.update(failed.copy(status = "CANCELLED"))
                content.commands.filter {
                    it.requestId != failed.requestId &&
                        (
                            it.predecessor == failed.requestId ||
                                it.dependency == failed.requestId ||
                                failed.requestId in json.decodeFromString<List<String>>(it.dependencies)
                            )
                }.forEach { child ->
                    require(child.wirePayload == null)
                    dao.update(
                        child.copy(
                            predecessor = if (child.predecessor ==
                                failed.requestId
                            ) {
                                command.requestId
                            } else {
                                child.predecessor
                            },
                            dependency = if (child.dependency ==
                                failed.requestId
                            ) {
                                command.requestId
                            } else {
                                child.dependency
                            },
                            dependencies = rebindDependencies(child, failed.requestId, command.requestId),
                            status = "PENDING",
                            errorCode = null
                        )
                    )
                }
                prior = null
            }
            if (prior?.status in setOf("CONFLICT", "REJECTED", "BLOCKED")) throw BudgetLocalFailure("conflict")
            if (expectedVersion != null) {
                val visible =
                    when (kind) {
                        "RECURRING_RULE" -> {
                            projection.plans(PlannedOperationsFilter())
                            projection.rules[entityId]?.version
                        }

                        "INCOME_RULE" -> (projection.incomeRules[entityId] ?: projection.incomes[entityId])?.version
                        "EXPECTED_INCOME" -> {
                            projection.incomes[entityId]?.version
                        }

                        "RECURRING_OCCURRENCE" -> {
                            command.dueOn?.let { due ->
                                projection.plans(
                                    PlannedOperationsFilter(
                                        period = PlannedOperationPeriod.Custom,
                                        dateFrom = LocalDate.parse(due),
                                        dateTo = LocalDate.parse(due)
                                    )
                                )
                            }
                            projection.occurrences[entityId]?.version
                        }

                        "LEDGER" -> {
                            projection.operations[entityId]?.version
                        }

                        else -> {
                            null
                        }
                    }
                if (visible != expectedVersion) throw BudgetLocalFailure("conflict")
            }
            val canonicalToken = observedCategoryRevision ?: token(content, kind, entityId) ?: when {
                type == "UPDATE_INCOME_RULE" -> token(content, "EXPECTED_INCOME", entityId)
                command.expectedAppliedAmount != null -> 0L
                else -> null
            }
            validate(command, projection, content)
            val dependency =
                command.categoryId?.let { category ->
                    content.commands
                        .lastOrNull {
                            it.entityId == category &&
                                it.kind == "CATEGORY" &&
                                it.status != "CANCELLED" &&
                                !(
                                    it.status == "ACKNOWLEDGED" &&
                                        (it.receiptRevision ?: Long.MAX_VALUE) <= content.sync.lastRevision
                                    )
                        }?.requestId
                }
            val order = maxOf(clock.millis(), (content.commands.maxOfOrNull { it.createdOrder } ?: 0) + 1)
            dao.enqueue(
                BudgetOutbox(
                    command.requestId,
                    content.sync.scopeKey,
                    entityId,
                    kind,
                    json.encodeToString(command.copy(expectedToken = canonicalToken)),
                    order,
                    prior?.requestId,
                    dependency,
                    protocolVersion = if (content.sync.protocolVersion >= 4) 4 else 2,
                    dependencies = json.encodeToString(
                        (content.commands.filter {
                            it.entityId in
                                setOfNotNull(command.ruleId, command.planTarget?.ruleId, command.planTarget?.planId) &&
                                it.status != "CANCELLED"
                        }.map { it.requestId } + additionalDependencies).distinct()
                    )
                )
            )
        }
        runCatching { scheduler.schedule() }
        return entityId
    }

    private fun writable(
        content: BudgetContent,
        allowMember: Boolean = false
    ) {
        if (!(content.sync.localReady || content.sync.initialSyncComplete)) throw BudgetLocalFailure("not_initialized")
        if ((content.sync.role != "OWNER" && !(allowMember && content.sync.role == "MEMBER")) ||
            content.sync.protocolVersion < 4 &&
            content.sync.errorCode in setOf("unauthorized", "access_denied", "scope_changed")
        ) {
            throw BudgetLocalFailure("forbidden")
        }
    }

    private fun token(
        c: BudgetContent,
        kind: String,
        id: String
    ): Long? = if (kind == "LEDGER") {
        c.operations.find { it.id == id }?.version
    } else if (kind ==
        "CATEGORY"
    ) {
        c.categories.find { it.id == id }?.revision
    } else {
        c.records
            .find {
                it.kind == kind && it.id == id
            }?.let { json.decodeFromString<SyncPlanRecord>(it.payload).version }
    }

    private fun validate(
        c: BudgetSyncCommand,
        p: BudgetProjection,
        content: BudgetContent
    ) {
        if (c.type in BudgetProjection.LINK_COMMANDS) {
            val operation = p.operations[c.entityId] ?: throw BudgetLocalFailure("not_found")
            if (operation.status != "POSTED" ||
                operation.syncStatus == "REJECTED" ||
                operation.hasOriginalValuation
            ) {
                throw BudgetLocalFailure("invalid")
            }
            if (c.type == "SET_OPERATION_PLAN_LINK") {
                val target = requireNotNull(c.planTarget)
                val plan =
                    p.links(c.entityId).candidates.firstOrNull {
                        it.target.stableKey == target.stableKey &&
                            it.target.type == target.type
                    }
                        ?: throw BudgetLocalFailure("plan_unavailable")
                if (plan.version != c.expectedPlanVersion) throw BudgetLocalFailure("plan_changed")
            }
        }
        if (c.type == "UPDATE_OPERATION" &&
            c.categoryId != null &&
            c.categoryId != p.operations[c.entityId]?.categoryId &&
            p.links(c.entityId).current.isNotEmpty()
        ) {
            throw BudgetLocalFailure("unlink_before_category_change")
        }
        if (c.type != "CLOSE_EXPENSE" || !c.entityId.contains("@")) UUID.fromString(c.entityId)
        c.amount?.let { requireMoney(it.toBigDecimal()) }
        c.categoryId?.let { id ->
            val category = p.categories[id] ?: throw BudgetLocalFailure("invalid")
            val expected = if (c.type.endsWith("INCOME") ||
                c.type.endsWith("INCOME_RULE") ||
                c.type in setOf("CREATE_OPERATION", "UPDATE_OPERATION") &&
                c.kind == "INCOME"
            ) {
                "INCOME"
            } else {
                "EXPENSE"
            }
            if (category.archived || category.kind != expected) throw BudgetLocalFailure("invalid")
        }
        if (c.type.endsWith("CATEGORY")) {
            val old = p.categories[c.entityId]
            if (c.type != "CREATE_CATEGORY" && (old == null || old.archived)) throw BudgetLocalFailure("not_found")
            c.name?.let { name ->
                if (!isValidCategoryName(name) ||
                    p.categories.values.any { it.id != c.entityId && it.name.equals(name, true) }
                ) {
                    throw BudgetLocalFailure("invalid")
                }
                if (old?.dictionaryKey == "OTHER" && name != old.name) throw BudgetLocalFailure("invalid")
            }
            c.icon?.let { if (it.isBlank()) throw BudgetLocalFailure("invalid") }
            if (c.type == "CREATE_CATEGORY" &&
                (c.kind !in setOf("EXPENSE", "INCOME") || p.categories.size >= 100)
            ) {
                throw BudgetLocalFailure("invalid")
            }
            if (c.type == "DELETE_CATEGORY" &&
                (
                    old?.dictionaryKey == "OTHER" ||
                        old?.kind != "EXPENSE" ||
                        p.categories.values.none { it.dictionaryKey == "OTHER" }
                    )
            ) {
                throw BudgetLocalFailure("invalid")
            }
        }
        if (c.replaceDetails &&
            (
                c.type !in setOf("UPDATE_OPERATION", "CREATE_RULE", "UPDATE_RULE") ||
                    c.categoryId == null ||
                    c.description.orEmpty().length > 160
                )
        ) {
            throw BudgetLocalFailure("invalid")
        }
        if (c.type in setOf("UPDATE_OPERATION", "REFUND_OPERATION")) {
            val operation = p.operations[c.entityId] ?: throw BudgetLocalFailure("not_found")
            val allowedTypes = if (c.type == "UPDATE_OPERATION") setOf("EXPENSE", "INCOME") else setOf("EXPENSE")
            if (operation.type !in allowedTypes ||
                operation.hasOriginalValuation ||
                operation.status != "POSTED"
            ) {
                throw BudgetLocalFailure("invalid")
            }
            val refunds = p.operations.values.filter {
                it.refundOf == c.entityId &&
                    it.status == "POSTED" &&
                    it.syncStatus != "REJECTED"
            }
            if (c.type == "UPDATE_OPERATION" && refunds.isNotEmpty()) throw BudgetLocalFailure("invalid")
            if (c.type == "REFUND_OPERATION" &&
                operation.originalAmount.toBigDecimal() <= refunds.sumOf { it.originalAmount.toBigDecimal() }
            ) {
                throw BudgetLocalFailure("invalid")
            }
        }
        c.incomeFrequency?.let {
            if (it !in
                com.firkat.fillin.feature.dailylimit.domain.IncomeFrequency.entries.map { f -> f.name }
            ) {
                throw BudgetLocalFailure("invalid")
            }
        }
        c.ruleName?.let { if (it.isBlank() || it.length > 160) throw BudgetLocalFailure("invalid") }
        c.incomeName?.let { if (it.isBlank() || it.length > 160) throw BudgetLocalFailure("invalid") }
        if (c.type in setOf("CONFIRM_REMAINDER_INCOME", "CLOSE_INCOME")) {
            val item = p.plans(
                PlannedOperationsFilter(
                    period = PlannedOperationPeriod.Custom,
                    dateFrom = LocalDate.of(1, 1, 1),
                    dateTo = today().plusYears(5)
                )
            ).items
                .filterIsInstance<PlannedOperation.Income>().firstOrNull { it.id == c.entityId }?.income
                ?: throw BudgetLocalFailure("not_found")
            if (c.type == "CLOSE_INCOME") {
                if (item.receivedAmount.signum() <= 0 ||
                    c.expectedAppliedAmount?.toBigDecimalOrNull()?.compareTo(item.receivedAmount) != 0
                ) throw BudgetLocalFailure("invalid")
            } else {
                val amount = c.remainderAmount?.toBigDecimalOrNull() ?: throw BudgetLocalFailure("invalid")
                if (amount.signum() <= 0 ||
                    amount.scale() > 2 ||
                    amount > item.remainingAmount ||
                    c.remainderReceived?.toBigDecimalOrNull()?.compareTo(item.receivedAmount) != 0 ||
                    LocalDate.parse(c.remainderDueOn) < today()
                ) {
                    throw BudgetLocalFailure("invalid")
                }
            }
        }
        c.dueOn?.let {
            if (c.type != "CLOSE_EXPENSE" && LocalDate.parse(it) < LocalDate.parse(c.authoredOn) &&
                !(
                    c.type in setOf("UPDATE_INCOME", "UPDATE_INCOME_RULE") &&
                        it == (p.incomeRules[c.entityId] ?: p.incomes[c.entityId])?.dueOn
                    )
            ) {
                throw BudgetLocalFailure("invalid")
            }
        }
        if (c.type == "CREATE_RULE" || c.type == "UPDATE_RULE" && c.replaceDetails) {
            val start = LocalDate.parse(c.startsOn)
            val accountingStart =
                java.time.Instant
                    .parse(
                        content.sync.accountingStartedAt
                    ).atZone(ZoneId.of("Asia/Almaty"))
                    .toLocalDate()
            if (start < accountingStart &&
                !(c.type == "UPDATE_RULE" && c.startsOn == p.rules[c.entityId]?.startsOn) ||
                !when (c.frequency) {
                    "ONCE" ->
                        c.scheduleValue == null &&
                            (
                                start >= LocalDate.parse(c.authoredOn) ||
                                    c.type == "UPDATE_RULE" &&
                                    start.toString() == p.rules[c.entityId]?.startsOn
                                )
                    "MONTHLY" -> c.scheduleValue in 1..31
                    "WEEKLY" -> c.scheduleValue in 1..7
                    else -> false
                }
            ) {
                throw BudgetLocalFailure("invalid")
            }
        }
        if (c.type in setOf("UPDATE_INCOME", "DELETE_INCOME", "CLOSE_EXPENSE")) {
            val all =
                p.plans(
                    PlannedOperationsFilter(
                        period = PlannedOperationPeriod.Custom,
                        dateFrom = LocalDate.of(1, 1, 1),
                        dateTo = today().plusYears(5)
                    )
                )
            val target = all.items.find { it.id == c.entityId }
            if (target == null &&
                (c.type == "CLOSE_EXPENSE" || p.incomes[c.entityId]?.status != "SCHEDULED")
            ) {
                throw BudgetLocalFailure("not_found")
            }
            if (c.type == "CLOSE_EXPENSE" &&
                (target !is PlannedOperation.Expense || !target.expense.canBeClosed)
            ) {
                throw BudgetLocalFailure("invalid")
            }
        }
        if (c.type in setOf("UPDATE_RULE", "DELETE_RULE")) {
            p.plans(PlannedOperationsFilter())
            if (p.rules[c.entityId]?.active != true) throw BudgetLocalFailure("not_found")
        }
    }

    suspend fun prepare(
        item: BudgetOutbox
    ): BudgetSyncCommand? = database.withTransaction {
        val current = dao.command(item.requestId) ?: return@withTransaction null
        if (current.status != "PENDING") return@withTransaction null
        current.wirePayload?.let { return@withTransaction json.decodeFromString<BudgetSyncCommand>(it) }
        val parents = (
            listOfNotNull(current.predecessor, current.dependency) +
                json.decodeFromString<List<String>>(current.dependencies)
            ).distinct().mapNotNull { dao.command(it) }
        if (parents.any { it.status in setOf("CONFLICT", "REJECTED", "BLOCKED", "CANCELLED") }) {
            dao.update(current.copy(status = "BLOCKED", errorCode = "dependency_failed"))
            return@withTransaction null
        }
        if (parents.any { it.status != "ACKNOWLEDGED" }) return@withTransaction null
        var intent = json.decodeFromString<BudgetSyncCommand>(current.intent)
        if (current.kind == "LEDGER" && intent.type != "CREATE_OPERATION") {
            val legacyCreate = database.operations().outboxForOperation(intent.entityId)
            if (legacyCreate != null) {
                if (legacyCreate.errorCode !=
                    null
                ) {
                    dao.update(current.copy(status = "BLOCKED", errorCode = "dependency_failed"))
                }
                return@withTransaction null
            }
        }
        if (current.protocolVersion >= 4 && intent.type == "CLOSE_EXPENSE" && intent.ruleId == null) {
            val projection = project(requireNotNull(dao.content()))
            projection.plans(PlannedOperationsFilter())
            val occurrence = projection.occurrences[intent.entityId]
            intent = intent.copy(ruleId = occurrence?.ruleId, dueOn = occurrence?.dueOn)
        }
        val prior = current.predecessor?.let { dao.command(it) }
        if (intent.type == "SET_OPERATION_PLAN_LINK") {
            val target = requireNotNull(intent.planTarget)
            val projectedIncomeId = if (target.type == "INCOME" && target.ruleId != null && target.scheduledOn != null) {
                UUID.nameUUIDFromBytes("income:${target.ruleId}:${target.scheduledOn}".toByteArray()).toString()
            } else {
                null
            }
            if (projectedIncomeId != null && target.planId == projectedIncomeId) {
                // The server owns the UUID of a materialized income. The series and date identify the same payment.
                intent = intent.copy(planTarget = target.copy(planId = null))
            }
            val targetParent = parents.filter {
                it.entityId == target.planId || it.entityId == target.ruleId
            }.maxByOrNull { it.createdOrder }
            // Income versions come from their own receipt. A rule receipt is not an occurrence version.
            if (target.type == "INCOME" &&
                targetParent?.entityId == target.planId &&
                targetParent?.receiptToken != null
            ) {
                intent =
                    intent.copy(expectedPlanVersion = targetParent.receiptToken)
            }
        }
        val wire = if (prior != null) intent.copy(expectedToken = prior.receiptToken) else intent
        dao.update(current.copy(wirePayload = json.encodeToString(wire)))
        wire
    }

    suspend fun promoteLegacyConflict(
        item: BudgetOutbox
    ) = database.withTransaction {
        val current = dao.command(item.requestId) ?: return@withTransaction
        val intent = json.decodeFromString<BudgetSyncCommand>(current.intent)
        val replacement = intent.copy(requestId = UUID.randomUUID().toString())
        dao.update(current.copy(status = "CANCELLED"))
        dao.enqueue(
            current.copy(
                requestId = replacement.requestId,
                intent = json.encodeToString(replacement),
                wirePayload = null,
                status = "PENDING",
                errorCode = null,
                receiptRevision = null,
                receiptToken = null,
                protocolVersion = 4
            )
        )
        dao.commands(current.scopeKey).filter {
            it.requestId != current.requestId &&
                (
                    it.predecessor == current.requestId ||
                        it.dependency == current.requestId ||
                        current.requestId in json.decodeFromString<List<String>>(it.dependencies)
                    )
        }.forEach { child ->
            require(child.wirePayload == null)
            dao.update(
                child.copy(
                    predecessor = if (child.predecessor ==
                        current.requestId
                    ) {
                        replacement.requestId
                    } else {
                        child.predecessor
                    },
                    dependency = if (child.dependency ==
                        current.requestId
                    ) {
                        replacement.requestId
                    } else {
                        child.dependency
                    },
                    dependencies = rebindDependencies(child, current.requestId, replacement.requestId),
                    status = "PENDING",
                    errorCode = null
                )
            )
        }
    }

    suspend fun cancelRejectedOperation(
        id: String
    ) {
        checkWritable()
        val content = requireNotNull(dao.content())
        content.commands.filter {
            it.entityId == id && it.status in setOf("REJECTED", "BLOCKED")
        }.forEach { dao.update(it.copy(status = "CANCELLED")) }
    }

    suspend fun hasFailures(): Boolean = dao
        .content()
        ?.commands
        .orEmpty()
        .any { it.status in setOf("CONFLICT", "REJECTED", "BLOCKED") }

    suspend fun pending(): List<BudgetOutbox> = dao
        .commands(
            database
                .operations()
                .state()
                ?.scopeKey
                .orEmpty()
        ).filter {
            it.status ==
                "PENDING"
        }

    suspend fun acknowledge(
        item: BudgetOutbox,
        receipt: BudgetCommandReceipt
    ) = database.withTransaction {
        require(
            receipt.requestId == item.requestId &&
                receipt.revision >= 0 &&
                receipt.entityToken != null &&
                receipt.entityToken >= 0
        )
        val current = requireNotNull(dao.command(item.requestId))
        dao.update(
            current.copy(
                status = "ACKNOWLEDGED",
                receiptRevision = receipt.revision,
                receiptToken = receipt.entityToken,
                errorCode = null
            )
        )
    }

    suspend fun fail(
        item: BudgetOutbox,
        status: String,
        code: String
    ) = database.withTransaction {
        dao.command(item.requestId)?.let { dao.update(it.copy(status = status, errorCode = code)) }
    }

    suspend fun operationCategoryReady(
        categoryId: String
    ): Boolean {
        val content = dao.content() ?: return false
        return (
            content.categories.any { it.id == categoryId && !it.archived } ||
                content.commands.any {
                    it.entityId == categoryId && it.kind == "CATEGORY" && it.status == "ACKNOWLEDGED"
                }
            ) &&
            content.commands.none {
                it.entityId == categoryId &&
                    it.kind == "CATEGORY" &&
                    it.status !in
                    setOf(
                        "ACKNOWLEDGED",
                        "CANCELLED"
                    ) &&
                    !(
                        it.status == "PENDING" &&
                            json.decodeFromString<BudgetSyncCommand>(it.intent).type == "DELETE_CATEGORY"
                        )
            }
    }

    override suspend fun resolve(
        id: String,
        reapply: Boolean
    ) {
        database.withTransaction {
            val content = requireNotNull(dao.content())
            writable(content)
            checkWritable()
            val failed = dao.command(id) ?: return@withTransaction
            val intent = json.decodeFromString<BudgetSyncCommand>(failed.intent)
            val descendants = mutableSetOf(id)
            var changed: Boolean
            do {
                changed = false
                content.commands.forEach {
                    if (it.predecessor in descendants ||
                        it.dependency in descendants ||
                        json.decodeFromString<List<String>>(it.dependencies).any { dependency ->
                            dependency in
                                descendants
                        }
                    ) {
                        changed = descendants.add(it.requestId) || changed
                    }
                }
            } while (changed)
            if (reapply) {
                if (intent.type in BudgetProjection.LINK_COMMANDS || intent.expectedAppliedAmount != null) {
                    throw BudgetLocalFailure("confirmation_required")
                }
                val canonical = token(content, failed.kind, failed.entityId)
                if (canonical == null && !intent.type.startsWith("CREATE_")) throw BudgetLocalFailure("not_found")
                val replacement = intent.copy(requestId = UUID.randomUUID().toString(), expectedToken = canonical)
                validate(
                    replacement,
                    project(
                        content.copy(
                            commands =
                            content.commands.filter {
                                it.requestId !in
                                    descendants
                            }
                        )
                    ),
                    content
                )
                dao.update(failed.copy(status = "CANCELLED"))
                dao.enqueue(
                    failed.copy(
                        requestId = replacement.requestId,
                        intent = json.encodeToString(replacement),
                        predecessor = null,
                        dependency = null,
                        wirePayload = null,
                        status = "PENDING",
                        errorCode = null,
                        receiptRevision = null,
                        receiptToken = null
                    )
                )
                content.commands.filter { it.requestId in descendants && it.requestId != id }.forEach { child ->
                    // Never change an attempted request: only blocked descendants can be rebased safely.
                    require(child.wirePayload == null)
                    dao.update(
                        child.copy(
                            predecessor =
                            if (child.predecessor ==
                                id
                            ) {
                                replacement.requestId
                            } else {
                                child.predecessor
                            },
                            dependency = if (child.dependency == id) replacement.requestId else child.dependency,
                            dependencies = rebindDependencies(child, id, replacement.requestId),
                            status = "PENDING",
                            errorCode = null
                        )
                    )
                }
            } else {
                content.commands
                    .filter {
                        it.requestId in descendants
                    }.forEach { dao.update(it.copy(status = "CANCELLED")) }
            }
        }
        runCatching { scheduler.schedule() }
    }

    private fun rebindDependencies(
        child: BudgetOutbox,
        oldId: String,
        newId: String
    ): String = json.encodeToString(
        json.decodeFromString<List<String>>(child.dependencies).map {
            if (it ==
                oldId
            ) {
                newId
            } else {
                it
            }
        }
    )

    private fun issue(
        c: BudgetContent,
        item: BudgetOutbox
    ): BudgetSyncIssue {
        val intent = json.decodeFromString<BudgetSyncCommand>(item.intent)
        val category = c.categories.find { it.id == item.entityId }
        val record =
            c.records
                .find {
                    it.id == item.entityId && it.kind == item.kind
                }?.let { json.decodeFromString<SyncPlanRecord>(it.payload) }
        val title =
            when (item.kind) {
                "LEDGER" -> "Операция"
                "CATEGORY" -> "Категория"
                "RECURRING_RULE" -> "Правило расхода"
                "EXPECTED_INCOME" -> "Плановый доход"
                else -> "Обязательство"
            }
        val action =
            when {
                intent.type == "SET_OPERATION_PLAN_LINK" -> "Связь с планом"
                intent.type == "REMOVE_OPERATION_PLAN_LINK" -> "Снятие связи с планом"
                intent.type.startsWith("CREATE") -> "Создание"

                intent.type.startsWith("DELETE") -> "Удаление"

                intent.type in setOf("CLOSE_EXPENSE", "CLOSE_INCOME") -> "Закрытие"

                else -> "Изменение"
            }
        val symbol = BudgetCurrency.valueOf(c.sync.currency).symbol
        val local =
            listOfNotNull(
                action,
                intent.name,
                intent.amount?.let {
                    "$it $symbol"
                },
                intent.dueOn,
                intent.startsOn
            ).joinToString(" · ")
        val server =
            category?.let { it.name + if (it.archived) " (в архиве)" else "" }
                ?: record?.let {
                    listOfNotNull(
                        c.categories
                            .find { category ->
                                category.id == it.categoryId
                            }?.name,
                        it.amount?.let { value -> "$value $symbol" },
                        it.dueOn,
                        when (it.status) {
                            "SCHEDULED" -> "Запланировано"
                            "PAID" -> "Закрыто"
                            "CANCELLED" -> "Отменено"
                            else -> null
                        }
                    ).joinToString(" · ")
                }
                ?: "Объект отсутствует"
        val available =
            category?.archived == false ||
                record?.let { it.active != false && it.status !in setOf("CANCELLED", "PAID") } == true
        return BudgetSyncIssue(
            item.requestId,
            title,
            local,
            server,
            item.status,
            item.status != "BLOCKED" &&
                intent.type !in BudgetProjection.LINK_COMMANDS &&
                intent.expectedAppliedAmount == null &&
                (available || intent.type.startsWith("CREATE_"))
        )
    }
}

private const val OFFER_FORMAT_VERSION = 1

@Serializable
private data class StoredPlanOffer(val formatVersion: Int, val offer: OperationPlanOffer)
