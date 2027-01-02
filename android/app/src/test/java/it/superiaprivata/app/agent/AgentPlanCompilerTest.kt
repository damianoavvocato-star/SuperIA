package it.superiaprivata.app.agent

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class AgentPlanCompilerTest {
    private val registry = LocalToolRegistry(
        listOf(
            ToolSpec("media.inspect", "Analizza i file multimediali", ToolRisk.READ_ONLY),
            ToolSpec("media.timeline", "Prepara la timeline locale", ToolRisk.LOCAL_WRITE)
        )
    )

    @Test
    fun compilesRegisteredToolsInRequestedOrderWithoutExecutingThem() {
        val plan = AgentPlanCompiler.compile(
            taskId = "task-1",
            goal = "Prepara il progetto video",
            selectedToolIds = listOf("media.inspect", "media.timeline"),
            registry = registry
        )

        assertEquals(AgentTaskStatus.PLANNED, plan.status)
        assertEquals(
            listOf("media.inspect", "media.timeline"),
            plan.steps.map { it.toolId }
        )
        assertTrue(plan.steps.all { it.status == AgentStepStatus.PENDING })
    }

    @Test
    fun rejectsUnknownTools() {
        val failure = runCatching {
            AgentPlanCompiler.compile("task-2", "Obiettivo", listOf("unknown.tool"), registry)
        }.exceptionOrNull()

        assertTrue(failure is IllegalArgumentException)
    }

    @Test
    fun rejectsDuplicateToolsAndEmptyPlans() {
        assertTrue(runCatching {
            AgentPlanCompiler.compile("task-3", "Obiettivo", listOf("media.inspect", "media.inspect"), registry)
        }.exceptionOrNull() is IllegalArgumentException)

        assertTrue(runCatching {
            AgentPlanCompiler.compile("task-4", "Obiettivo", emptyList(), registry)
        }.exceptionOrNull() is IllegalArgumentException)
    }

    @Test
    fun enforcesMaximumPlanLength() {
        val manyTools = (1..33).map { index ->
            ToolSpec("tool.$index", "Strumento $index", ToolRisk.READ_ONLY)
        }
        val largeRegistry = LocalToolRegistry(manyTools)
        val tooMany = manyTools.map { it.id }

        assertTrue(runCatching {
            AgentPlanCompiler.compile("task-5", "Obiettivo", tooMany, largeRegistry)
        }.exceptionOrNull() is IllegalArgumentException)
    }
}
