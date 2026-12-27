package it.superiaprivata.app.agent

import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import android.content.Context
import java.io.File
import java.util.UUID
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class AgentPersistentStoreInstrumentedTest {
    private val context: Context
        get() = ApplicationProvider.getApplicationContext()

    @Test
    fun taskAndAuditSurviveStoreRecreation() {
        val archiveName = testArchiveName()
        try {
            val task = AgentTask(
                id = "task-persist-1",
                goal = "Ripristina una sessione di lavoro",
                status = AgentTaskStatus.RUNNING,
                steps = listOf(
                    AgentStep("step-1", "notes.read", "Leggi la nota", AgentStepStatus.SUCCEEDED),
                    AgentStep("step-2", "notes.write", "Salva il riepilogo", AgentStepStatus.PENDING)
                )
            )
            val event = AuditEvent(task.id, "step_succeeded", "notes.read; step-1", 123456L)

            AgentPersistentStore(context, archiveName).saveTask(task, event)
            val restoredStore = AgentPersistentStore(context, archiveName)

            assertEquals(task, restoredStore.loadTask(task.id))
            assertEquals(listOf(task), restoredStore.listTasks())
            assertEquals(listOf(event), restoredStore.readAuditEvents(task.id))
            assertNull(restoredStore.loadTask("missing-task"))
        } finally {
            deleteTestArchive(archiveName)
        }
    }

    @Test
    fun auditAppendIsIdempotentAndDoesNotReplaceEarlierEvents() {
        val archiveName = testArchiveName()
        try {
            val store = AgentPersistentStore(context, archiveName)
            val task = AgentTask(
                id = "task-audit-1",
                goal = "Verifica cronologia",
                status = AgentTaskStatus.PLANNED
            )
            val first = AuditEvent(task.id, "task_planned", "Piano creato", 100L)
            val second = AuditEvent(task.id, "approval_required", "share.send", 200L)

            store.saveTask(task, first)
            store.saveTask(task, first)
            store.saveTask(task, second)

            assertEquals(listOf(first, second), store.readAuditEvents(task.id))
        } finally {
            deleteTestArchive(archiveName)
        }
    }

    @Test
    fun persistedArchiveDoesNotExposeTaskTextInCleartext() {
        val archiveName = testArchiveName()
        try {
            val privateText = "obiettivo-riservato-" + UUID.randomUUID()
            val task = AgentTask(
                id = "task-encrypted-1",
                goal = privateText,
                status = AgentTaskStatus.CREATED
            )
            AgentPersistentStore(context, archiveName).saveTask(task)

            val file = File(File(context.filesDir, "agent"), archiveName)
            assertTrue(file.isFile)
            val storedBytes = String(file.readBytes(), Charsets.ISO_8859_1)
            assertFalse(storedBytes.contains(privateText))
            assertEquals(task, AgentPersistentStore(context, archiveName).loadTask(task.id))
        } finally {
            deleteTestArchive(archiveName)
        }
    }

    @Test
    fun interruptedRunningTaskIsFailedAndNeverResetForAutomaticReplay() {
        val archiveName = testArchiveName()
        try {
            val store = AgentPersistentStore(context, archiveName)
            val task = AgentTask(
                id = "task-interrupted-1",
                goal = "Operazione interrotta",
                status = AgentTaskStatus.RUNNING,
                steps = listOf(
                    AgentStep("step-running", "files.write", "Scrittura in corso", AgentStepStatus.RUNNING),
                    AgentStep("step-pending", "notes.read", "Passaggio successivo", AgentStepStatus.PENDING)
                )
            )
            store.saveTask(
                task,
                AuditEvent(task.id, "step_execution_started", "files.write", 100L)
            )

            val recovered = AgentPersistentStore(context, archiveName)
                .recoverInterruptedTasks(200L)

            assertEquals(1, recovered.size)
            assertEquals(AgentTaskStatus.FAILED, recovered.single().status)
            assertEquals(AgentStepStatus.FAILED, recovered.single().steps[0].status)
            assertEquals(AgentStepStatus.PENDING, recovered.single().steps[1].status)
            assertEquals(recovered.single(), store.loadTask(task.id))
            assertEquals(
                listOf("step_execution_started", "execution_interrupted"),
                store.readAuditEvents(task.id).map { it.action }
            )
            assertTrue(recovered.single().failureReason.orEmpty().contains("Verificare"))
        } finally {
            deleteTestArchive(archiveName)
        }
    }

    @Test
    fun persistentExecutorStoresCheckpointAndFinalResult() {
        val archiveName = testArchiveName()
        try {
            val store = AgentPersistentStore(context, archiveName)
            val spec = ToolSpec("local.echo", "Restituisce un testo", ToolRisk.READ_ONLY)
            val registry = LocalToolRegistry(listOf(spec))
            val executor = LocalToolExecutor(
                registry,
                mapOf(spec.id to LocalToolHandler { "eseguito" }),
                { 300L }
            )
            val persistent = PersistentLocalToolExecutor(store, registry, executor) { 300L }
            val task = AgentTask(
                id = "task-persistent-exec",
                goal = "Esegui e conserva il risultato",
                status = AgentTaskStatus.RUNNING,
                steps = listOf(AgentStep("step-1", spec.id, "Esegui echo"))
            )

            val result = persistent.executeStep(task, "step-1", emptySet())

            assertEquals(AgentStepStatus.SUCCEEDED, result.task.steps.single().status)
            assertEquals(result.task, store.loadTask(task.id))
            assertEquals(
                listOf("step_execution_started", "step_succeeded"),
                store.readAuditEvents(task.id).map { it.action }
            )
        } finally {
            deleteTestArchive(archiveName)
        }
    }

    @Test
    fun rejectsArchiveNamesThatCouldEscapePrivateAgentDirectory() {
        val invalidNames = listOf("../outside.enc", "/tmp/outside.enc", "nested/file.enc")
        invalidNames.forEach { name ->
            val failure = runCatching { AgentPersistentStore(context, name) }.exceptionOrNull()
            assertTrue("Il nome non valido deve essere rifiutato: $name", failure is IllegalArgumentException)
        }
    }

    private fun testArchiveName() = "agent-test-" + UUID.randomUUID() + ".enc"

    private fun deleteTestArchive(name: String) {
        val directory = File(context.filesDir, "agent")
        File(directory, name).delete()
        File(directory, "$name.bak").delete()
    }
}
