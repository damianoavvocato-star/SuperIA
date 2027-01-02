package it.superiaprivata.app.storage

/**
 * Estimates optional module storage before download.
 *
 * The planner never deletes user files and never assumes that a model is present.
 * Sizes are supplied by the module catalog after a package has been measured.
 */
data class StorageModule(
    val id: String,
    val estimatedBytes: Long,
    val required: Boolean = false
) {
    init {
        require(id.isNotBlank()) { "L'identificativo del modulo è obbligatorio" }
        require(estimatedBytes >= 0L) { "La dimensione non può essere negativa" }
    }
}

data class StoragePlan(
    val requiredBytes: Long,
    val optionalBytes: Long,
    val availableBytes: Long
) {
    val totalBytes: Long = requiredBytes + optionalBytes
    val canInstall: Boolean = totalBytes <= availableBytes
    val missingBytes: Long = (totalBytes - availableBytes).coerceAtLeast(0L)
}

/**
 * Pure planning logic; Android storage APIs and downloads belong to the host layer.
 * Callers should pass usableBytes from the app's internal files volume.
 */
object StorageBudgetPlanner {
    fun plan(
        modules: Collection<StorageModule>,
        selectedOptionalModuleIds: Set<String>,
        availableBytes: Long
    ): StoragePlan {
        require(availableBytes >= 0L) { "Lo spazio disponibile non può essere negativo" }
        val byId = modules.associateBy { it.id }
        require(byId.size == modules.size) { "Sono presenti moduli con ID duplicato" }
        require(selectedOptionalModuleIds.all { it in byId }) {
            "È stato selezionato un modulo sconosciuto"
        }
        require(selectedOptionalModuleIds.none { id -> byId.getValue(id).required }) {
            "I moduli obbligatori non vanno selezionati tra gli opzionali"
        }

        val requiredBytes = modules.filter { it.required }.sumOf { it.estimatedBytes }
        val optionalBytes = modules
            .filter { it.id in selectedOptionalModuleIds }
            .sumOf { it.estimatedBytes }

        return StoragePlan(
            requiredBytes = requiredBytes,
            optionalBytes = optionalBytes,
            availableBytes = availableBytes
        )
    }
}
