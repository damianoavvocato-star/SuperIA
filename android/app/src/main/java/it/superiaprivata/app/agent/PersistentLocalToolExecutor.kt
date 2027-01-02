package it.superiaprivata.app.agent

/**
 * Persistence boundary for tool execution.
 *
 * Before an allowed handler is invoked, the RUNNING step is durably stored.
 * A process death therefore leaves an explicit in-flight marker that can be
 * recovered as FAILED/unknown, never automatically replayed. The final task
 * snapshot and audit event are committed together after execution.
 */
class PersistentLocalToolExecutor(
    private val store: AgentPersistentStore,
    private val registry: LocalToolRegistry,
    private val executor: LocalToolExecutor,
    private val nowEpochMs: () -> Long
) {
    fun executeStep(
        task: AgentTask,
        stepId: String,
        grantedCapabilities: Set<String>,
        userApprovedThisExecution: Boolean = false
    ): ToolExecutionResult {
        require(task.status == AgentTaskStatus.RUNNING) {
            "L'attività deve essere in esecuzione."
        }
        val step = task.steps.firstOrNull { it.id == stepId }
            ?: throw IllegalArgumentException("Passaggio non trovato: $stepId")
        require(step.status == AgentStepStatus.PENDING) {
            "Il passaggio non è in attesa."
        }
        val spec = registry.find(step.toolId)
            ?: throw IllegalArgumentException("Strumento non registrato: ${step.toolId}")
        val decision = AgentPermissionPolicy.evaluate(
            spec,
            grantedCapabilities,
            userApprovedThisExecution
        )

        if (decision == PolicyDecision.ALLOW) {
            val runningStep = AgentStepMachine.transition(step, AgentStepStatus.RUNNING)
            val runningTask = task.copy(
                steps = task.steps.map { if (it.id == stepId) runningStep else it }
            )
            store.saveTask(
                runningTask,
                AuditEvent(
                    taskId = task.id,
                    action = "step_execution_started",
                    detail = "Strumento ${spec.id}; passaggio ${step.id}",
                    timestampEpochMs = nowEpochMs()
                )
            )
        } else {
            // Persist the attempt before returning an approval/denial result.
            store.saveTask(task)
        }

        return try {
            executor.executeStep(task, stepId, grantedCapabilities, userApprovedThisExecution)
                .also { result -> store.saveTask(result.task, result.auditEvent) }
        } catch (failure: Exception) {
            if (decision == PolicyDecision.ALLOW) {
                val failedSteps = task.steps.map { current ->
                    if (current.id == stepId) {
                        AgentStepMachine.transition(
                            AgentStepMachine.transition(current, AgentStepStatus.RUNNING),
                            AgentStepStatus.FAILED
                        )
                    } else current
                }
                val failedTask = AgentTaskMachine.transition(
                    task.copy(steps = failedSteps),
                    AgentTaskStatus.FAILED,
                    failure.message ?: failure::class.java.simpleName
                )
                store.saveTask(
                    failedTask,
                    AuditEvent(
                        taskId = task.id,
                        action = "step_failed",
                        detail = "Strumento ${spec.id}; passaggio ${step.id}; ${failedTask.failureReason}",
                        timestampEpochMs = nowEpochMs()
                    )
                )
            }
            throw failure
        }
    }

    /** Call during app/session restoration before presenting pending work. */
    fun recoverInterruptedTasks(): List<AgentTask> =
        store.recoverInterruptedTasks(nowEpochMs())
}
