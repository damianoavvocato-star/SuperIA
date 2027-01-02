package it.superiaprivata.app.agent

/**
 * Converts an explicitly selected sequence of registered local tools into a
 * validated plan. It does not infer intent, call a model, request permissions,
 * or execute tools; those remain separate, auditable stages.
 */
object AgentPlanCompiler {
    fun compile(
        taskId: String,
        goal: String,
        selectedToolIds: List<String>,
        registry: LocalToolRegistry
    ): AgentTask {
        require(taskId.isNotBlank()) { "ID attività obbligatorio." }
        require(goal.isNotBlank()) { "Obiettivo attività obbligatorio." }
        require(selectedToolIds.isNotEmpty()) { "Il piano deve contenere almeno uno strumento." }
        require(selectedToolIds.size <= MAX_STEPS) {
            "Il piano supera il numero massimo di passaggi consentito."
        }
        require(selectedToolIds.distinct().size == selectedToolIds.size) {
            "Il piano contiene strumenti duplicati."
        }

        val steps = selectedToolIds.mapIndexed { index, toolId ->
            val spec = registry.find(toolId)
                ?: throw IllegalArgumentException("Strumento non registrato: $toolId")
            AgentStep(
                id = "step-${index + 1}",
                toolId = spec.id,
                description = spec.description
            )
        }
        val created = AgentTask(id = taskId, goal = goal)
        val withSteps = AgentTaskMachine.addSteps(created, steps)
        return AgentTaskMachine.transition(withSteps, AgentTaskStatus.PLANNED)
    }

    private const val MAX_STEPS = 32
}
