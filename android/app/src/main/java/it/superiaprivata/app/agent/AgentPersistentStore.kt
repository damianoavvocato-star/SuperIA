package it.superiaprivata.app.agent

import android.content.Context
import android.security.keystore.KeyGenParameterSpec
import android.security.keystore.KeyProperties
import android.util.AtomicFile
import org.json.JSONArray
import org.json.JSONObject
import java.io.File
import java.security.KeyGenerator
import java.security.KeyStore
import java.security.MessageDigest
import javax.crypto.Cipher
import javax.crypto.SecretKey
import javax.crypto.spec.GCMParameterSpec

/**
 * Encrypted, device-local persistence for agent task snapshots and audit events.
 *
 * The archive is private to the app and encrypted with a non-exportable Android
 * Keystore key. Writes replace the complete authenticated archive atomically.
 * Audit events are append-only through this API: there is intentionally no
 * update or delete operation for them.
 *
 * Callers must not put passwords, access tokens, raw document contents, or
 * other secrets in task descriptions or audit details.
 */
class AgentPersistentStore(context: Context, archiveName: String = ARCHIVE_NAME) {
    private val appContext = context.applicationContext
    private val directory = File(appContext.filesDir, DIRECTORY_NAME)
    private val archive = AtomicFile(File(directory, archiveName))

    init {
        require(archiveName.matches(Regex("[a-zA-Z0-9_.-]{1,80}")) && archiveName != "." && archiveName != "..") {
            "Nome archivio attività non valido."
        }
        check(directory.exists() || directory.mkdirs()) {
            "Impossibile creare l'archivio attività."
        }
        check(directory.canonicalFile.parentFile?.canonicalFile == appContext.filesDir.canonicalFile) {
            "Percorso archivio attività non valido."
        }
    }

    /** Saves the latest task snapshot and optionally appends one audit event atomically. */
    @Synchronized
    fun saveTask(task: AgentTask, auditEvent: AuditEvent? = null) {
        validateTask(task)
        require(auditEvent == null || auditEvent.taskId == task.id) {
            "L'evento di audit deve appartenere all'attività salvata."
        }
        auditEvent?.let(::validateAuditEvent)

        val state = readState()
        val tasks = state.getJSONArray(KEY_TASKS)
        val existingIndex = (0 until tasks.length()).firstOrNull {
            tasks.getJSONObject(it).getString(KEY_ID) == task.id
        }
        val encodedTask = encodeTask(task)
        if (existingIndex == null) tasks.put(encodedTask) else tasks.put(existingIndex, encodedTask)

        if (auditEvent != null) appendAuditEventOnce(state.getJSONArray(KEY_AUDIT), auditEvent)
        writeState(state)
    }

    /** Restores one task snapshot, including its ordered steps. */
    @Synchronized
    fun loadTask(taskId: String): AgentTask? {
        require(taskId.isNotBlank()) { "ID attività obbligatorio." }
        val tasks = readState().getJSONArray(KEY_TASKS)
        for (index in 0 until tasks.length()) {
            val item = tasks.getJSONObject(index)
            if (item.getString(KEY_ID) == taskId) return decodeTask(item)
        }
        return null
    }

    /** Returns saved task snapshots in their stored order. */
    @Synchronized
    fun listTasks(): List<AgentTask> {
        val tasks = readState().getJSONArray(KEY_TASKS)
        return (0 until tasks.length()).map { decodeTask(tasks.getJSONObject(it)) }
    }

    /**
     * Marks in-flight work as interrupted after process death. It is never
     * silently reset to PENDING: a local or external side effect may already
     * have happened, so the user must inspect the result before retrying.
     */
    @Synchronized
    fun recoverInterruptedTasks(nowEpochMs: Long): List<AgentTask> {
        require(nowEpochMs >= 0L) { "Data di ripristino non valida." }
        val recovered = mutableListOf<AgentTask>()
        listTasks().filter { it.status == AgentTaskStatus.RUNNING }.forEach { task ->
            val interruptedSteps = task.steps.map { step ->
                if (step.status == AgentStepStatus.RUNNING) {
                    AgentStepMachine.transition(step, AgentStepStatus.FAILED)
                } else step
            }
            val failed = AgentTaskMachine.transition(
                task.copy(steps = interruptedSteps),
                AgentTaskStatus.FAILED,
                "Esecuzione interrotta dalla chiusura dell'app. Verificare eventuali effetti prima di riprovare."
            )
            val event = AuditEvent(
                taskId = task.id,
                action = "execution_interrupted",
                detail = "Ripristino sicuro: esito dell'ultimo passaggio non determinabile.",
                timestampEpochMs = nowEpochMs
            )
            saveTask(failed, event)
            recovered += failed
        }
        return recovered
    }

    /**
     * Reads audit events without exposing a mutation or deletion API.
     * A null taskId returns the complete local audit history.
     */
    @Synchronized
    fun readAuditEvents(taskId: String? = null): List<AuditEvent> {
        require(taskId == null || taskId.isNotBlank()) { "ID attività non valido." }
        val events = readState().getJSONArray(KEY_AUDIT)
        return (0 until events.length()).mapNotNull { index ->
            val item = events.getJSONObject(index)
            if (taskId == null || item.getString(KEY_TASK_ID) == taskId) decodeAuditEvent(item)
            else null
        }
    }

    private fun appendAuditEventOnce(events: JSONArray, event: AuditEvent) {
        val eventId = auditIdentity(event)
        for (index in 0 until events.length()) {
            if (events.getJSONObject(index).getString(KEY_EVENT_ID) == eventId) return
        }
        events.put(encodeAuditEvent(event, eventId))
    }

    private fun readState(): JSONObject {
        val input = try {
            archive.openRead()
        } catch (_: java.io.FileNotFoundException) {
            return emptyState()
        }
        val packed = input.use { stream ->
            val output = java.io.ByteArrayOutputStream()
            val buffer = ByteArray(DEFAULT_BUFFER_SIZE)
            var total = 0
            while (true) {
                val count = stream.read(buffer)
                if (count < 0) break
                total += count
                require(total <= MAX_ARCHIVE_BYTES) { "Archivio attività oltre il limite consentito." }
                output.write(buffer, 0, count)
            }
            output.toByteArray()
        }
        require(packed.size > IV_BYTES + GCM_TAG_BYTES) { "Archivio attività incompleto." }
        val cipher = Cipher.getInstance(TRANSFORMATION)
        cipher.init(
            Cipher.DECRYPT_MODE,
            getExistingKey(),
            GCMParameterSpec(TAG_BITS, packed.copyOfRange(0, IV_BYTES))
        )
        val clear = cipher.doFinal(packed.copyOfRange(IV_BYTES, packed.size))
        val state = JSONObject(String(clear, Charsets.UTF_8))
        require(state.getInt(KEY_VERSION) == FORMAT_VERSION) {
            "Versione archivio attività non supportata."
        }
        require(state.optJSONArray(KEY_TASKS) != null && state.optJSONArray(KEY_AUDIT) != null) {
            "Struttura archivio attività non valida."
        }
        return state
    }

    private fun writeState(state: JSONObject) {
        val clear = state.toString().toByteArray(Charsets.UTF_8)
        require(clear.size <= MAX_ARCHIVE_BYTES - IV_BYTES - GCM_TAG_BYTES) {
            "Archivio attività pieno: esporta o archivia le attività prima di continuare."
        }
        val cipher = Cipher.getInstance(TRANSFORMATION)
        cipher.init(Cipher.ENCRYPT_MODE, getOrCreateKey())
        val packed = cipher.iv + cipher.doFinal(clear)
        var output: java.io.FileOutputStream? = null
        try {
            output = archive.startWrite()
            output.write(packed)
            archive.finishWrite(output)
        } catch (failure: Exception) {
            if (output != null) archive.failWrite(output)
            throw failure
        }
    }

    private fun emptyState() = JSONObject()
        .put(KEY_VERSION, FORMAT_VERSION)
        .put(KEY_TASKS, JSONArray())
        .put(KEY_AUDIT, JSONArray())

    private fun encodeTask(task: AgentTask) = JSONObject()
        .put(KEY_ID, task.id)
        .put(KEY_GOAL, task.goal)
        .put(KEY_STATUS, task.status.name)
        .put(KEY_FAILURE, task.failureReason ?: JSONObject.NULL)
        .put(KEY_STEPS, JSONArray().apply {
            task.steps.forEach { step ->
                put(JSONObject()
                    .put(KEY_ID, step.id)
                    .put(KEY_TOOL_ID, step.toolId)
                    .put(KEY_DESCRIPTION, step.description)
                    .put(KEY_STATUS, step.status.name))
            }
        })

    private fun decodeTask(item: JSONObject): AgentTask {
        val stepsJson = item.getJSONArray(KEY_STEPS)
        val steps = (0 until stepsJson.length()).map { index ->
            val step = stepsJson.getJSONObject(index)
            AgentStep(
                id = step.getString(KEY_ID),
                toolId = step.getString(KEY_TOOL_ID),
                description = step.getString(KEY_DESCRIPTION),
                status = AgentStepStatus.valueOf(step.getString(KEY_STATUS))
            )
        }
        return AgentTask(
            id = item.getString(KEY_ID),
            goal = item.getString(KEY_GOAL),
            status = AgentTaskStatus.valueOf(item.getString(KEY_STATUS)),
            steps = steps,
            failureReason = if (item.isNull(KEY_FAILURE)) null else item.getString(KEY_FAILURE)
        )
    }

    private fun encodeAuditEvent(event: AuditEvent, eventId: String) = JSONObject()
        .put(KEY_EVENT_ID, eventId)
        .put(KEY_TASK_ID, event.taskId)
        .put(KEY_ACTION, event.action)
        .put(KEY_DETAIL, event.detail)
        .put(KEY_TIMESTAMP, event.timestampEpochMs)

    private fun decodeAuditEvent(item: JSONObject) = AuditEvent(
        taskId = item.getString(KEY_TASK_ID),
        action = item.getString(KEY_ACTION),
        detail = item.getString(KEY_DETAIL),
        timestampEpochMs = item.getLong(KEY_TIMESTAMP)
    )

    private fun auditIdentity(event: AuditEvent): String {
        val canonical = listOf(
            event.taskId,
            event.action,
            event.detail,
            event.timestampEpochMs.toString()
        ).joinToString("\u0000")
        return MessageDigest.getInstance("SHA-256")
            .digest(canonical.toByteArray(Charsets.UTF_8))
            .joinToString("") { byte -> "%02x".format(byte) }
    }

    private fun validateTask(task: AgentTask) {
        require(task.id.isNotBlank() && task.goal.isNotBlank()) {
            "Attività priva di identificativo o obiettivo."
        }
        require(task.steps.all {
            it.id.isNotBlank() && it.toolId.isNotBlank() && it.description.isNotBlank()
        }) { "Attività con passaggi non validi." }
        require(task.steps.map { it.id }.distinct().size == task.steps.size) {
            "L'attività contiene ID passaggio duplicati."
        }
    }

    private fun validateAuditEvent(event: AuditEvent) {
        require(event.taskId.isNotBlank() && event.action.isNotBlank()) {
            "Evento di audit privo di identificativo o azione."
        }
        require(event.timestampEpochMs >= 0L) { "Data evento di audit non valida." }
    }

    private fun getExistingKey(): SecretKey {
        val store = KeyStore.getInstance(ANDROID_KEY_STORE).apply { load(null) }
        return store.getKey(KEY_ALIAS, null) as? SecretKey
            ?: throw IllegalStateException(
                "Chiave attività non disponibile: archivio preservato, nessuna nuova chiave è stata creata."
            )
    }

    private fun getOrCreateKey(): SecretKey {
        val store = KeyStore.getInstance(ANDROID_KEY_STORE).apply { load(null) }
        (store.getKey(KEY_ALIAS, null) as? SecretKey)?.let { return it }
        val generator = KeyGenerator.getInstance(KeyProperties.KEY_ALGORITHM_AES, ANDROID_KEY_STORE)
        generator.init(
            KeyGenParameterSpec.Builder(
                KEY_ALIAS,
                KeyProperties.PURPOSE_ENCRYPT or KeyProperties.PURPOSE_DECRYPT
            )
                .setKeySize(256)
                .setBlockModes(KeyProperties.BLOCK_MODE_GCM)
                .setEncryptionPaddings(KeyProperties.ENCRYPTION_PADDING_NONE)
                .setRandomizedEncryptionRequired(true)
                .build()
        )
        return generator.generateKey()
    }

    private companion object {
        const val DIRECTORY_NAME = "agent"
        const val ARCHIVE_NAME = "agent_state.enc"
        const val ANDROID_KEY_STORE = "AndroidKeyStore"
        const val KEY_ALIAS = "superia_agent_state_aes"
        const val TRANSFORMATION = "AES/GCM/NoPadding"
        const val IV_BYTES = 12
        const val GCM_TAG_BYTES = 16
        const val TAG_BITS = 128
        const val FORMAT_VERSION = 1
        const val MAX_ARCHIVE_BYTES = 8 * 1024 * 1024

        const val KEY_VERSION = "version"
        const val KEY_TASKS = "tasks"
        const val KEY_AUDIT = "audit"
        const val KEY_ID = "id"
        const val KEY_GOAL = "goal"
        const val KEY_STATUS = "status"
        const val KEY_FAILURE = "failureReason"
        const val KEY_STEPS = "steps"
        const val KEY_TOOL_ID = "toolId"
        const val KEY_DESCRIPTION = "description"
        const val KEY_EVENT_ID = "eventId"
        const val KEY_TASK_ID = "taskId"
        const val KEY_ACTION = "action"
        const val KEY_DETAIL = "detail"
        const val KEY_TIMESTAMP = "timestampEpochMs"
    }
}
