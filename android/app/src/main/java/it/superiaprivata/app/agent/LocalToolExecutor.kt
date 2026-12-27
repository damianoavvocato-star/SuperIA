package it.superiaprivata.app.agent

/** Data made available to a local tool. No network or provider access is implied. */
data class ToolExecutionContext(
    val task: AgentTask,
    val step: AgentStep,
    val grantedCapabilities: Set<String>
)

fun interface LocalToolHandler {
    fun execute(context: ToolExecutionContext): String
}

data class ToolExecutionResult(
    val task: AgentTask,
    val decision: PolicyDecision,
    val output: String? = null,
    val errorMessage: String? = null,
    val auditEvent: AuditEvent
)

/**
 * Executes exactly one pending local step.
 *
 * The caller owns persistence of the returned task and audit event. A denied or
 * approval-gated action never invokes its handler.
 */
class LocalToolExecutor(
    private val registry: LocalToolRegistry,
    private val handlers: Map<String, LocalToolHandler>,
    private val nowEpochMs: () -> Long
) {
    fun executeStep(
        task: AgentTask,
        stepId: String,
        grantedCapabilities: Set<String>,
        userApprovedThisExecution: Boolean = false
    ): ToolExecutionResult {
        require(task.status == AgentTaskStatus.RUNNING) {
            "L'attività deve essere in esecuzione"
        }
        val stepIndex = task.steps.indexOfFirst { it.id == stepId }
        require(stepIndex >= 0) { "Passaggio non trovato: $stepId" }
        val step = task.steps[stepIndex]
        require(step.status == AgentStepStatus.PENDING) {
            "Il passaggio non è in attesa"
        }
        val spec = registry.find(step.toolId)
            ?: throw IllegalArgumentException("Strumento non registrato: ${step.toolId}")
        val handler = handlers[spec.id]
            ?: throw IllegalArgumentException("Nessun esecutore locale per: ${spec.id}")

        val decision = AgentPermissionPolicy.evaluate(
            tool = spec,
            grantedCapabilities = grantedCapabilities,
            userApprovedThisExecution = userApprovedThisExecution
        )
        if (decision != PolicyDecision.ALLOW) {
            val action = if (decision == PolicyDecision.DENY) "denied" else "approval_required"
            return ToolExecutionResult(
                task = task,
                decision = decision,
                auditEvent = AuditEvent(
                    taskId = task.id,
                    action = action,
                    detail = "Strumento ${spec.id}; passaggio ${step.id}",
                    timestampEpochMs = nowEpochMs()
                )
            )
        }

        val runningStep = AgentStepMachine.transition(step, AgentStepStatus.RUNNING)
        val runningSteps = task.steps.toMutableList().also { it[stepIndex] = runningStep }
        val runningTask = task.copy(steps = runningSteps)
        return try {
            val output = handler.execute(
                ToolExecutionContext(runningTask, runningStep, grantedCapabilities.toSet())
            )
            val completedStep = AgentStepMachine.transition(runningStep, AgentStepStatus.SUCCEEDED)
            val completedSteps = runningTask.steps.toMutableList().also {
                it[stepIndex] = completedStep
            }
            ToolExecutionResult(
                task = runningTask.copy(steps = completedSteps),
                decision = decision,
                output = output,
                auditEvent = AuditEvent(
                    taskId = task.id,
                    action = "step_succeeded",
                    detail = "Strumento ${spec.id}; passaggio ${step.id}",
                    timestampEpochMs = nowEpochMs()
                )
            )
        } catch (failure: Exception) {
            val failedStep = AgentStepMachine.transition(runningStep, AgentStepStatus.FAILED)
            val failedSteps = runningTask.steps.toMutableList().also {
                it[stepIndex] = failedStep
            }
            val failedTask = AgentTaskMachine.transition(
                runningTask.copy(steps = failedSteps),
                AgentTaskStatus.FAILED,
                failureReason = failure.message ?: failure::class.java.simpleName
            )
            ToolExecutionResult(
                task = failedTask,
                decision = decision,
                errorMessage = failedTask.failureReason,
                auditEvent = AuditEvent(
                    taskId = task.id,
                    action = "step_failed",
                    detail = "Strumento ${spec.id}; passaggio ${step.id}; ${failedTask.failureReason}",
                    timestampEpochMs = nowEpochMs()
                )
            )
        }
    }
}
