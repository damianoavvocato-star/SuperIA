package it.superiaprivata.app.multimedia

import android.content.ContentResolver
import android.content.Context
import android.net.Uri
import android.util.AtomicFile
import org.json.JSONObject
import java.io.ByteArrayOutputStream
import java.io.File
import java.nio.ByteBuffer
import java.security.KeyStore
import java.util.UUID
import javax.crypto.Cipher
import javax.crypto.KeyGenerator
import javax.crypto.SecretKey
import javax.crypto.spec.GCMParameterSpec
import android.security.keystore.KeyGenParameterSpec
import android.security.keystore.KeyProperties

/**
 * Private, encrypted media archive scoped to one chat workspace.
 *
 * Imports are copied from the read-only source URI. Deletion touches only the
 * UUID-named encrypted copies inside this repository; it never deletes or edits
 * the original item selected by the user.
 */
class MediaWorkspaceRepository(context: Context, workspaceId: String) {
    private val appContext = context.applicationContext
    private val resolver: ContentResolver = appContext.contentResolver
    private val workspaceId = UUID.fromString(workspaceId).toString()
    private val root = File(appContext.filesDir, "media/$workspaceId")

    init {
        check(root.exists() || root.mkdirs()) { "Impossibile creare l'archivio multimediale privato." }
        check(root.canonicalFile.parentFile?.canonicalFile ==
            File(appContext.filesDir, "media").canonicalFile) {
            "Percorso archivio multimediale non valido."
        }
    }

    data class StoredMediaAsset(val asset: MediaAsset, internal val archive: File)

    fun import(sourceUri: Uri, source: MediaAssetSource = MediaAssetSource.IMPORTED): StoredMediaAsset {
        require(sourceUri.scheme == ContentResolver.SCHEME_CONTENT) {
            "È possibile importare solo URI content:// selezionati dall'utente."
        }
        val mime = resolver.getType(sourceUri)?.takeIf { it.contains('/') }
            ?: throw IllegalArgumentException("Tipo di file multimediale non riconosciuto.")
        val id = UUID.randomUUID().toString()
        val clear = resolver.openInputStream(sourceUri)?.use { input ->
            val output = ByteArrayOutputStream()
            val buffer = ByteArray(DEFAULT_BUFFER_SIZE)
            var total = 0L
            while (true) {
                val count = input.read(buffer)
                if (count < 0) break
                total += count
                require(total <= MAX_ASSET_BYTES) { "Il file supera il limite di 500 MB." }
                output.write(buffer, 0, count)
            }
            output.toByteArray()
        } ?: throw IllegalStateException("Impossibile leggere il file selezionato.")
        require(clear.isNotEmpty()) { "Il file selezionato è vuoto." }
        val createdAt = System.currentTimeMillis()
        val metadata = JSONObject()
            .put("id", id)
            .put("workspaceId", workspaceId)
            .put("sourceUri", sourceUri.toString())
            .put("mimeType", mime)
            .put("sizeBytes", clear.size)
            .put("createdAtEpochMs", createdAt)
            .put("source", source.name)
            .put("state", MediaAssetState.READY.name)
            .toString().toByteArray(Charsets.UTF_8)
        val payload = ByteBuffer.allocate(4 + metadata.size + clear.size)
            .putInt(metadata.size).put(metadata).put(clear).array()
        val cipher = Cipher.getInstance(TRANSFORMATION)
        cipher.init(Cipher.ENCRYPT_MODE, getOrCreateKey())
        val packed = cipher.iv + cipher.doFinal(payload)
        val archive = File(root, "$id.media.enc")
        val atomic = AtomicFile(archive)
        var stream: java.io.FileOutputStream? = null
        try {
            stream = atomic.startWrite()
            stream.write(packed)
            atomic.finishWrite(stream)
        } catch (error: Exception) {
            if (stream != null) atomic.failWrite(stream)
            throw error
        }
        return StoredMediaAsset(
            MediaAsset(id, workspaceId, sourceUri.toString(), mime, clear.size.toLong(),
                createdAt, source, MediaAssetState.READY),
            archive
        )
    }

    fun list(): List<MediaAsset> = archives().map { file ->
        val packed = AtomicFile(file).openRead().use { it.readBytes() }
        require(packed.size > IV_BYTES + TAG_BYTES) { "Archivio multimediale non valido: ${file.name}" }
        val cipher = Cipher.getInstance(TRANSFORMATION)
        cipher.init(Cipher.DECRYPT_MODE, getExistingKey(),
            GCMParameterSpec(TAG_BITS, packed.copyOfRange(0, IV_BYTES)))
        val payload = cipher.doFinal(packed.copyOfRange(IV_BYTES, packed.size))
        require(payload.size >= 4) { "Metadati multimediali non validi." }
        val buffer = ByteBuffer.wrap(payload)
        val metadataLength = buffer.int
        require(metadataLength > 0 && metadataLength <= buffer.remaining()) {
            "Lunghezza metadati multimediali non valida."
        }
        val metadataBytes = ByteArray(metadataLength).also(buffer::get)
        val item = JSONObject(String(metadataBytes, Charsets.UTF_8))
        val id = item.getString("id")
        require(file.name == "$id.media.enc" && UUID.fromString(id).toString() == id) {
            "Identificativo archivio multimediale non valido."
        }
        MediaAsset(
            id = id,
            workspaceId = item.getString("workspaceId"),
            contentUri = item.getString("sourceUri"),
            mimeType = item.getString("mimeType"),
            sizeBytes = item.getLong("sizeBytes"),
            createdAtEpochMs = item.getLong("createdAtEpochMs"),
            source = MediaAssetSource.valueOf(item.getString("source")),
            state = MediaAssetState.valueOf(item.getString("state"))
        ).also { require(it.workspaceId == workspaceId) { "Asset appartenente a un altro progetto." } }
    }.sortedByDescending { it.createdAtEpochMs }

    /** Removes only this workspace's encrypted copies; original source URIs are never deleted. */
    fun deleteAll() {
        val canonicalRoot = root.canonicalFile
        require(canonicalRoot.parentFile?.canonicalFile == File(appContext.filesDir, "media").canonicalFile) {
            "Percorso archivio multimediale non valido."
        }
        val files = root.listFiles().orEmpty()
        require(files.all { it.isFile && it.name.matches(Regex("[0-9a-fA-F-]{36}\\.media\\.enc(\\.bak)?")) }) {
            "Sono presenti file non riconosciuti: nessun elemento è stato eliminato."
        }
        files.filter { it.name.endsWith(".media.enc") }.forEach { AtomicFile(it).delete() }
        check(root.listFiles().orEmpty().isEmpty()) { "Impossibile completare la cancellazione degli asset." }
        check(root.delete() || !root.exists()) { "Impossibile rimuovere l'archivio del progetto." }
    }

    private fun archives(): List<File> {
        val files = root.listFiles().orEmpty()
        require(files.all { it.isFile && (it.name.endsWith(".media.enc") || it.name.endsWith(".media.enc.bak")) }) {
            "L'archivio contiene file non riconosciuti."
        }
        return files.mapNotNull {
            when {
                it.name.endsWith(".media.enc.bak") -> File(it.absolutePath.removeSuffix(".bak"))
                it.name.endsWith(".media.enc") -> it
                else -> null
            }
        }.distinctBy { it.absolutePath }.filter { it.exists() || File(it.absolutePath + ".bak").exists() }
    }

    private fun getExistingKey(): SecretKey {
        val store = KeyStore.getInstance(ANDROID_KEY_STORE).apply { load(null) }
        return store.getKey(KEY_ALIAS, null) as? SecretKey
            ?: throw IllegalStateException("Chiave Keystore multimediale non disponibile.")
    }

    private fun getOrCreateKey(): SecretKey {
        val store = KeyStore.getInstance(ANDROID_KEY_STORE).apply { load(null) }
        (store.getKey(KEY_ALIAS, null) as? SecretKey)?.let { return it }
        val generator = KeyGenerator.getInstance(KeyProperties.KEY_ALGORITHM_AES, ANDROID_KEY_STORE)
        generator.init(KeyGenParameterSpec.Builder(KEY_ALIAS,
            KeyProperties.PURPOSE_ENCRYPT or KeyProperties.PURPOSE_DECRYPT)
            .setKeySize(256)
            .setBlockModes(KeyProperties.BLOCK_MODE_GCM)
            .setEncryptionPaddings(KeyProperties.ENCRYPTION_PADDING_NONE)
            .setRandomizedEncryptionRequired(true)
            .build())
        return generator.generateKey()
    }

    private companion object {
        const val ANDROID_KEY_STORE = "AndroidKeyStore"
        const val KEY_ALIAS = "superia_media_assets_aes"
        const val TRANSFORMATION = "AES/GCM/NoPadding"
        const val IV_BYTES = 12
        const val TAG_BITS = 128
        const val TAG_BYTES = 16
        const val MAX_ASSET_BYTES = 500L * 1024L * 1024L
    }
}
