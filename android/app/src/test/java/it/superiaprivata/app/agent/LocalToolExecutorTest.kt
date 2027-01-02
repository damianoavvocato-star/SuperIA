package it.superiaprivata.app.agent

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class LocalToolExecutorTest {
    private fun runningTask(toolId: String, risk: ToolRisk) =
        AgentTask(
            id = "task-exec",
            goal = "Esegui uno strumento locale",
            status = AgentTaskStatus.RUNNING,
            steps = listOf(AgentStep("step-1", toolId, "Esegui il passaggio"))
        )

    @Test
    fun executesPermittedLocalToolAndReturnsUpdatedSnapshot() {
        val spec = ToolSpec("notes.read", "Legge una nota", ToolRisk.READ_ONLY)
        val registry = LocalToolRegistry(listOf(spec))
        val executor = LocalToolExecutor(
            registry,
            mapOf("notes.read" to LocalToolHandler { "contenuto locale" }),
            { 1234L }
        )

        val result = executor.executeStep(runningTask(spec.id, spec.risk), "step-1", emptySet())

        assertEquals(PolicyDecision.ALLOW, result.decision)
        assertEquals("contenuto locale", result.output)
        assertEquals(AgentStepStatus.SUCCEEDED, result.task.steps.single().status)
        assertEquals(AgentTaskStatus.RUNNING, result.task.status)
        assertEquals("step_succeeded", result.auditEvent.action)
        assertEquals(1234L, result.auditEvent.timestampEpochMs)
    }

    @Test
    fun externalActionDoesNotRunWithoutApproval() {
        var invoked = false
        val spec = ToolSpec("share.send", "Invia contenuto", ToolRisk.EXTERNAL_SIDE_EFFECT)
        val executor = LocalToolExecutor(
            LocalToolRegistry(listOf(spec)),
            mapOf(spec.id to LocalToolHandler { invoked = true; "sent" }),
            { 10L }
        )

        val result = executor.executeStep(runningTask(spec.id, spec.risk), "step-1", emptySet())

        assertEquals(PolicyDecision.REQUIRE_APPROVAL, result.decision)
        assertFalse(invoked)
        assertEquals(AgentStepStatus.PENDING, result.task.steps.single().status)
        assertEquals("approval_required", result.auditEvent.action)
    }

    @Test
    fun missingCapabilityDeniesToolEvenWithApproval() {
        var invoked = false
        val spec = ToolSpec(
            "files.write",
            "Scrive un file",
            ToolRisk.LOCAL_WRITE,
            requiredCapabilities = setOf("files.write")
        )
        val executor = LocalToolExecutor(
            LocalToolRegistry(listOf(spec)),
            mapOf(spec.id to LocalToolHandler { invoked = true; "written" }),
            { 20L }
        )

        val result = executor.executeStep(
            runningTask(spec.id, spec.risk),
            "step-1",
            emptySet(),
            userApprovedThisExecution = true
        )

        assertEquals(PolicyDecision.DENY, result.decision)
        assertFalse(invoked)
        assertEquals("denied", result.auditEvent.action)
    }

    @Test
    fun handlerFailureMarksStepAndTaskFailed() {
        val spec = ToolSpec("documents.parse", "Legge documento", ToolRisk.READ_ONLY)
        val executor = LocalToolExecutor(
            LocalToolRegistry(listOf(spec)),
            mapOf(spec.id to LocalToolHandler { throw IllegalStateException("File non valido") }),
            { 30L }
        )

        val result = executor.executeStep(runningTask(spec.id, spec.risk), "step-1", emptySet())

        assertEquals(AgentTaskStatus.FAILED, result.task.status)
        assertEquals(AgentStepStatus.FAILED, result.task.steps.single().status)
        assertEquals("File non valido", result.errorMessage)
        assertEquals("step_failed", result.auditEvent.action)
        assertNull(result.output)
    }

    @Test
    fun approvedExternalActionCanRun() {
        val spec = ToolSpec("share.send", "Invia contenuto", ToolRisk.EXTERNAL_SIDE_EFFECT)
        val executor = LocalToolExecutor(
            LocalToolRegistry(listOf(spec)),
            mapOf(spec.id to LocalToolHandler { "confermato" }),
            { 40L }
        )

        val result = executor.executeStep(
            runningTask(spec.id, spec.risk),
            "step-1",
            emptySet(),
            userApprovedThisExecution = true
        )

        assertEquals(PolicyDecision.ALLOW, result.decision)
        assertEquals("confermato", result.output)
        assertNotNull(result.auditEvent)
        assertEquals(AgentStepStatus.SUCCEEDED, result.task.steps.single().status)
    }
}
