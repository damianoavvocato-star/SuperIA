package it.superiaprivata.app.agent

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertThrows
import org.junit.Assert.assertTrue
import org.junit.Test

class AgentCoreTest {
    @Test
    fun taskMovesThroughPlanAndExecution() {
        val created = AgentTask(id = "task-1", goal = "Organizza i documenti")
        val withSteps = AgentTaskMachine.addSteps(
            created,
            listOf(AgentStep("step-1", "documents.search", "Cerca i documenti locali"))
        )

        val planned = AgentTaskMachine.transition(withSteps, AgentTaskStatus.PLANNED)
        val running = AgentTaskMachine.transition(planned, AgentTaskStatus.RUNNING)
        val executingStep = AgentStepMachine.transition(withSteps.steps.single(), AgentStepStatus.RUNNING)
        val finishedStep = AgentStepMachine.transition(executingStep, AgentStepStatus.SUCCEEDED)
        val readyToComplete = running.copy(steps = listOf(finishedStep))
        val completed = AgentTaskMachine.transition(readyToComplete, AgentTaskStatus.SUCCEEDED)

        assertEquals(AgentTaskStatus.SUCCEEDED, completed.status)
        assertNull(completed.failureReason)
        assertEquals(1, completed.steps.size)
    }

    @Test
    fun externalAndDestructiveActionsRequireApproval() {
        val external = ToolSpec("mail.send", "Invia email", ToolRisk.EXTERNAL_SIDE_EFFECT)
        val destructive = ToolSpec("files.delete", "Elimina file", ToolRisk.DESTRUCTIVE)

        assertEquals(
            PolicyDecision.REQUIRE_APPROVAL,
            AgentPermissionPolicy.evaluate(external, emptySet())
        )
        assertEquals(
            PolicyDecision.REQUIRE_APPROVAL,
            AgentPermissionPolicy.evaluate(destructive, emptySet())
        )
        assertEquals(
            PolicyDecision.ALLOW,
            AgentPermissionPolicy.evaluate(external, emptySet(), userApprovedThisExecution = true)
        )
    }

    @Test
    fun missingCapabilityIsDeniedEvenIfUserApproved() {
        val tool = ToolSpec(
            id = "calendar.write",
            description = "Modifica calendario",
            risk = ToolRisk.LOCAL_WRITE,
            requiredCapabilities = setOf("calendar.write")
        )

        assertEquals(
            PolicyDecision.DENY,
            AgentPermissionPolicy.evaluate(
                tool,
                grantedCapabilities = emptySet(),
                userApprovedThisExecution = true
            )
        )
    }

    @Test
    fun taskCannotSkipRequiredLifecycleStates() {
        val task = AgentTask(id = "task-2", goal = "Crea un riepilogo")

        assertThrows(InvalidTaskTransition::class.java) {
            AgentTaskMachine.transition(task, AgentTaskStatus.SUCCEEDED)
        }
    }

    @Test
    fun failedTaskCanBePlannedAgainWithReasonCleared() {
        val task = AgentTask(id = "task-3", goal = "Analizza un file")
        val planned = AgentTaskMachine.transition(task, AgentTaskStatus.PLANNED)
        val running = AgentTaskMachine.transition(planned, AgentTaskStatus.RUNNING)
        val failed = AgentTaskMachine.transition(
            running,
            AgentTaskStatus.FAILED,
            failureReason = "Formato non supportato"
        )
        val retried = AgentTaskMachine.transition(failed, AgentTaskStatus.PLANNED)

        assertEquals("Formato non supportato", failed.failureReason)
        assertEquals(AgentTaskStatus.PLANNED, retried.status)
        assertNull(retried.failureReason)
    }

    @Test
    fun taskCannotSucceedWhileAnyStepIsPendingOrRunning() {
        val task = AgentTask(
            id = "task-steps",
            goal = "Completa i passaggi",
            status = AgentTaskStatus.RUNNING,
            steps = listOf(AgentStep("step-1", "files.read", "Leggi il file"))
        )

        assertThrows(IllegalStateException::class.java) {
            AgentTaskMachine.transition(task, AgentTaskStatus.SUCCEEDED)
        }
    }

    @Test
    fun stepMustFollowPendingRunningTerminalLifecycle() {
        val pending = AgentStep("step-2", "notes.write", "Salva la nota")
        val running = AgentStepMachine.transition(pending, AgentStepStatus.RUNNING)
        val succeeded = AgentStepMachine.transition(running, AgentStepStatus.SUCCEEDED)

        assertEquals(AgentStepStatus.SUCCEEDED, succeeded.status)
        assertThrows(InvalidStepTransition::class.java) {
            AgentStepMachine.transition(succeeded, AgentStepStatus.RUNNING)
        }
        assertThrows(InvalidStepTransition::class.java) {
            AgentStepMachine.transition(pending, AgentStepStatus.SUCCEEDED)
        }
    }

    @Test
    fun registryRejectsDuplicateToolIds() {
        val registry = LocalToolRegistry()
        val spec = ToolSpec("files.read", "Legge file locali", ToolRisk.READ_ONLY)
        registry.register(spec)

        assertEquals(spec, registry.find("files.read"))
        assertThrows(IllegalArgumentException::class.java) {
            registry.register(spec)
        }
        assertFalse(registry.all().isEmpty())
    }

    @Test
    fun localReadAndWriteToolsAreAllowedWithCapabilities() {
        val read = ToolSpec("notes.read", "Legge note", ToolRisk.READ_ONLY)
        val write = ToolSpec(
            "notes.write",
            "Salva una nota",
            ToolRisk.LOCAL_WRITE,
            requiredCapabilities = setOf("notes.write")
        )

        assertEquals(PolicyDecision.ALLOW, AgentPermissionPolicy.evaluate(read, emptySet()))
        assertEquals(
            PolicyDecision.ALLOW,
            AgentPermissionPolicy.evaluate(write, setOf("notes.write"))
        )
        assertTrue(AgentPermissionPolicy.evaluate(write, emptySet()) == PolicyDecision.DENY)
    }
}
