package it.superiaprivata.app.agent

/**
 * Provider-independent task and tool foundation for SuperIA.
 *
 * This module deliberately has no network, Android UI, or third-party AI dependency.
 * It coordinates deterministic local tools; an AI planner can be attached later
 * through an explicit interface without granting it direct execution privileges.
 */
enum class AgentTaskStatus {
    CREATED,
    PLANNED,
    WAITING_FOR_APPROVAL,
    RUNNING,
    SUCCEEDED,
    FAILED,
    CANCELLED
}

enum class AgentStepStatus {
    PENDING,
    RUNNING,
    SUCCEEDED,
    FAILED,
    SKIPPED
}

enum class ToolRisk {
    READ_ONLY,
    LOCAL_WRITE,
    EXTERNAL_SIDE_EFFECT,
    DESTRUCTIVE
}

enum class PolicyDecision {
    ALLOW,
    REQUIRE_APPROVAL,
    DENY
}

data class AgentStep(
    val id: String,
    val toolId: String,
    val description: String,
    val status: AgentStepStatus = AgentStepStatus.PENDING
)

data class AgentTask(
    val id: String,
    val goal: String,
    val status: AgentTaskStatus = AgentTaskStatus.CREATED,
    val steps: List<AgentStep> = emptyList(),
    val failureReason: String? = null
)

data class ToolSpec(
    val id: String,
    val description: String,
    val risk: ToolRisk,
    val requiredCapabilities: Set<String> = emptySet()
)

data class AuditEvent(
    val taskId: String,
    val action: String,
    val detail: String,
    val timestampEpochMs: Long
)

class InvalidTaskTransition(
    current: AgentTaskStatus,
    requested: AgentTaskStatus
) : IllegalStateException("Transizione attività non valida: $current -> $requested")

/** Pure state machine: callers persist returned task snapshots in their own storage. */
object AgentTaskMachine {
    private val allowedTransitions = mapOf(
        AgentTaskStatus.CREATED to setOf(AgentTaskStatus.PLANNED, AgentTaskStatus.CANCELLED),
        AgentTaskStatus.PLANNED to setOf(
            AgentTaskStatus.WAITING_FOR_APPROVAL,
            AgentTaskStatus.RUNNING,
            AgentTaskStatus.CANCELLED
        ),
        AgentTaskStatus.WAITING_FOR_APPROVAL to setOf(
            AgentTaskStatus.RUNNING,
            AgentTaskStatus.CANCELLED
        ),
        AgentTaskStatus.RUNNING to setOf(
            AgentTaskStatus.WAITING_FOR_APPROVAL,
            AgentTaskStatus.SUCCEEDED,
            AgentTaskStatus.FAILED,
            AgentTaskStatus.CANCELLED
        ),
        AgentTaskStatus.FAILED to setOf(AgentTaskStatus.PLANNED, AgentTaskStatus.CANCELLED),
        AgentTaskStatus.SUCCEEDED to emptySet(),
        AgentTaskStatus.CANCELLED to emptySet()
    )

    fun transition(
        task: AgentTask,
        next: AgentTaskStatus,
        failureReason: String? = null
    ): AgentTask {
        require(task.id.isNotBlank()) { "L'identificativo dell'attività è obbligatorio" }
        require(task.goal.isNotBlank()) { "L'obiettivo dell'attività è obbligatorio" }
        if (next !in allowedTransitions.getValue(task.status)) {
            throw InvalidTaskTransition(task.status, next)
        }
        if (next == AgentTaskStatus.SUCCEEDED && task.steps.any {
                it.status != AgentStepStatus.SUCCEEDED && it.status != AgentStepStatus.SKIPPED
            }
        ) {
            throw IllegalStateException("Un'attività non può riuscire con passaggi ancora incompleti")
        }
        return task.copy(
            status = next,
            failureReason = if (next == AgentTaskStatus.FAILED) {
                failureReason?.takeIf(String::isNotBlank) ?: "Errore non specificato"
            } else {
                null
            }
        )
    }

    fun addSteps(task: AgentTask, steps: List<AgentStep>): AgentTask {
        require(task.status == AgentTaskStatus.CREATED || task.status == AgentTaskStatus.PLANNED) {
            "I passaggi possono essere modificati solo prima dell'esecuzione"
        }
        require(steps.all { it.id.isNotBlank() && it.toolId.isNotBlank() && it.description.isNotBlank() }) {
            "Ogni passaggio deve avere id, strumento e descrizione"
        }
        val existingIds = task.steps.map { it.id }.toSet()
        require(steps.none { it.id in existingIds }) { "ID passaggio duplicato" }
        return task.copy(steps = task.steps + steps)
    }
}


class InvalidStepTransition(
    current: AgentStepStatus,
    requested: AgentStepStatus
) : IllegalStateException("Transizione passaggio non valida: $current -> $requested")

/** Enforces an explicit lifecycle for every executable step. */
object AgentStepMachine {
    private val allowedTransitions = mapOf(
        AgentStepStatus.PENDING to setOf(AgentStepStatus.RUNNING, AgentStepStatus.SKIPPED),
        AgentStepStatus.RUNNING to setOf(AgentStepStatus.SUCCEEDED, AgentStepStatus.FAILED),
        AgentStepStatus.SUCCEEDED to emptySet(),
        AgentStepStatus.FAILED to emptySet(),
        AgentStepStatus.SKIPPED to emptySet()
    )

    fun transition(step: AgentStep, next: AgentStepStatus): AgentStep {
        require(step.id.isNotBlank()) { "L'identificativo del passaggio è obbligatorio" }
        require(step.toolId.isNotBlank()) { "Lo strumento del passaggio è obbligatorio" }
        if (next !in allowedTransitions.getValue(step.status)) {
            throw InvalidStepTransition(step.status, next)
        }
        return step.copy(status = next)
    }
}

/** In-memory registry for local tools. Persistence/versioning is added by the host module. */
class LocalToolRegistry(specs: Collection<ToolSpec> = emptyList()) {
    private val tools = linkedMapOf<String, ToolSpec>()

    init {
        specs.forEach(::register)
    }

    fun register(spec: ToolSpec) {
        require(spec.id.isNotBlank()) { "ID strumento obbligatorio" }
        require(spec.description.isNotBlank()) { "Descrizione strumento obbligatoria" }
        require(tools.putIfAbsent(spec.id, spec) == null) {
            "Strumento già registrato: ${spec.id}"
        }
    }

    fun find(toolId: String): ToolSpec? = tools[toolId]

    fun all(): List<ToolSpec> = tools.values.toList()
}

/** Default-deny policy for actions that can affect other people or destroy user data. */
object AgentPermissionPolicy {
    fun evaluate(
        tool: ToolSpec,
        grantedCapabilities: Set<String>,
        userApprovedThisExecution: Boolean = false
    ): PolicyDecision {
        if (!grantedCapabilities.containsAll(tool.requiredCapabilities)) {
            return PolicyDecision.DENY
        }
        return when (tool.risk) {
            ToolRisk.READ_ONLY, ToolRisk.LOCAL_WRITE -> PolicyDecision.ALLOW
            ToolRisk.EXTERNAL_SIDE_EFFECT, ToolRisk.DESTRUCTIVE ->
                if (userApprovedThisExecution) PolicyDecision.ALLOW
                else PolicyDecision.REQUIRE_APPROVAL
        }
    }
}
