package it.superiaprivata.app.multimedia

import android.content.ContentResolver
import android.content.Context
import android.media.MediaMetadataRetriever
import android.net.Uri
import android.security.keystore.KeyGenParameterSpec
import android.security.keystore.KeyProperties
import android.util.AtomicFile
import androidx.core.content.FileProvider
import java.io.FileOutputStream
import org.json.JSONObject
import java.io.ByteArrayInputStream
import java.io.File
import java.io.FileInputStream
import java.io.InputStream
import java.security.KeyStore
import java.util.UUID
import javax.crypto.Cipher
import javax.crypto.CipherInputStream
import javax.crypto.CipherOutputStream
import javax.crypto.KeyGenerator
import javax.crypto.SecretKey
import javax.crypto.spec.GCMParameterSpec

/**
 * Encrypted private archive scoped to one chat workspace.
 * Import copies the selected item; cleanup never deletes the original URI.
 */
class MediaWorkspaceRepository(context: Context, workspaceId: String) {
    private val appContext = context.applicationContext
    private val resolver: ContentResolver = appContext.contentResolver
    private val workspaceId = UUID.fromString(workspaceId).toString()
    private val root = File(appContext.filesDir, "media/$workspaceId")

    init {
        check(root.exists() || root.mkdirs()) { "Impossibile creare l'archivio multimediale privato." }
        check(root.canonicalFile.parentFile?.canonicalFile == File(appContext.filesDir, "media").canonicalFile) {
            "Percorso archivio multimediale non valido."
        }
    }

    fun import(sourceUri: Uri, source: MediaAssetSource = MediaAssetSource.IMPORTED): MediaAsset {
        require(sourceUri.scheme == ContentResolver.SCHEME_CONTENT) {
            "È possibile importare solo URI content:// selezionati dall'utente."
        }
        val mime = resolver.getType(sourceUri)?.takeIf { it.contains('/') }
            ?: throw IllegalArgumentException("Tipo di file multimediale non riconosciuto.")
        val id = UUID.randomUUID().toString()
        val createdAt = System.currentTimeMillis()
        // Read metadata from the selected URI before encrypting its bytes.
        // Unsupported containers must not block import.
        val durationMs = readDurationMs(sourceUri, mime)
        val mediaFile = File(root, "$id.media.enc")
        val metadataFile = File(root, "$id.meta.enc")
        var size = 0L
        val input = resolver.openInputStream(sourceUri)
            ?: throw IllegalStateException("Impossibile leggere il file selezionato.")
        val mediaAtomic = AtomicFile(mediaFile)
        var mediaOutput: java.io.FileOutputStream? = null
        try {
            val cipher = Cipher.getInstance(TRANSFORMATION).apply {
                init(Cipher.ENCRYPT_MODE, getOrCreateKey())
            }
            mediaOutput = mediaAtomic.startWrite()
            mediaOutput.write(cipher.iv)
            // CipherOutputStream must finalize the GCM tag, but must not close
            // AtomicFile's descriptor before finishWrite() syncs and commits it.
            val nonClosingOutput = object : java.io.FilterOutputStream(mediaOutput) {
                override fun close() { flush() }
            }
            CipherOutputStream(nonClosingOutput, cipher).use { encrypted ->
                input.use { sourceStream ->
                    val buffer = ByteArray(DEFAULT_BUFFER_SIZE)
                    while (true) {
                        val count = sourceStream.read(buffer)
                        if (count < 0) break
                        size += count
                        require(size <= MAX_ASSET_BYTES) { "Il file supera il limite di 500 MB." }
                        encrypted.write(buffer, 0, count)
                    }
                }
            }
            mediaAtomic.finishWrite(mediaOutput)
            mediaOutput = null
            require(size > 0L) { "Il file selezionato è vuoto." }

            val metadata = JSONObject()
                .put("id", id)
                .put("workspaceId", workspaceId)
                .put("sourceUri", sourceUri.toString())
                .put("mimeType", mime)
                .put("sizeBytes", size)
                .put("createdAtEpochMs", createdAt)
                .put("source", source.name)
                .put("state", MediaAssetState.READY.name)
                .apply { durationMs?.let { put("durationMs", it) } }
                .toString().toByteArray(Charsets.UTF_8)
            writeEncryptedMetadata(metadataFile, metadata)
        } catch (error: Exception) {
            if (mediaOutput != null) mediaAtomic.failWrite(mediaOutput)
            AtomicFile(mediaFile).delete()
            AtomicFile(metadataFile).delete()
            throw error
        }
        return MediaAsset(id, workspaceId, sourceUri.toString(), mime, size, createdAt, source, durationMs = durationMs)
    }

    /**
     * Imports an AI-produced image into this workspace's encrypted archive.
     * A short-lived FileProvider URI reuses the same validated import path;
     * the temporary cleartext staging file is deleted immediately afterwards.
     */
    fun importGenerated(output: MediaAiOutput, source: MediaAssetSource = MediaAssetSource.GENERATED): MediaAsset {
        require(source == MediaAssetSource.GENERATED || source == MediaAssetSource.AI_MASK) { "Sorgente non valida per un'immagine AI." }
        require(output.mimeType in SUPPORTED_IMAGE_MIME_TYPES) {
            "Il risultato generato deve essere un'immagine PNG, JPEG o WebP."
        }
        require(output.bytes.size <= MAX_GENERATED_IMAGE_BYTES) {
            "L'immagine generata supera il limite di 12 MB."
        }
        // Validate the actual encoded image before writing any cleartext staging
        // file. Provider metadata alone is not trusted: MIME and dimensions must
        // agree with what Android's decoder reads from the image header.
        val imageBounds = android.graphics.BitmapFactory.Options().apply {
            inJustDecodeBounds = true
        }
        android.graphics.BitmapFactory.decodeByteArray(
            output.bytes, 0, output.bytes.size, imageBounds
        )
        require(imageBounds.outWidth > 0 && imageBounds.outHeight > 0) {
            "Il risultato AI non contiene un'immagine leggibile."
        }
        require(imageBounds.outMimeType == output.mimeType) {
            "Il formato dichiarato dal provider non corrisponde all'immagine ricevuta."
        }
        require(imageBounds.outWidth == output.width && imageBounds.outHeight == output.height) {
            "Le dimensioni dichiarate dal provider non corrispondono all'immagine ricevuta."
        }
        val stagingRoot = File(appContext.filesDir, "editor-exports")
        check(stagingRoot.exists() || stagingRoot.mkdirs()) {
            "Impossibile creare l'area temporanea per l'immagine generata."
        }
        val canonicalStagingRoot = stagingRoot.canonicalFile
        require(canonicalStagingRoot.parentFile == appContext.filesDir.canonicalFile) {
            "Percorso temporaneo non valido."
        }
        val extension = when (output.mimeType) {
            "image/png" -> "png"
            "image/jpeg" -> "jpg"
            "image/webp" -> "webp"
            else -> error("Formato immagine non supportato.")
        }
        val stagedFile = File.createTempFile("superia-generated-", ".$extension", canonicalStagingRoot)
        try {
            FileOutputStream(stagedFile).use { stream ->
                stream.write(output.bytes)
                stream.fd.sync()
            }
            val contentUri = FileProvider.getUriForFile(
                appContext,
                "${appContext.packageName}.fileprovider",
                stagedFile
            )
            return import(contentUri, source)
        } finally {
            // Cleanup is best-effort: a successful encrypted import must not be
            // reported as failed merely because the temporary file could not be removed.
            if (stagedFile.exists()) stagedFile.delete()
        }
    }

    fun importAiMask(mask: android.graphics.Bitmap): MediaAsset {
        val bytes = java.io.ByteArrayOutputStream().use { output ->
            check(mask.compress(android.graphics.Bitmap.CompressFormat.PNG, 100, output)) {
                "Impossibile codificare la maschera AI."
            }
            output.toByteArray()
        }
        return try {
            importGenerated(MediaAiOutput("image/png", bytes, mask.width, mask.height), MediaAssetSource.AI_MASK)
        } finally {
            bytes.fill(0)
        }
    }

    fun list(includeInternal: Boolean = false): List<MediaAsset> = metadataFiles().map { file ->
        val item = JSONObject(String(readEncryptedMetadata(file), Charsets.UTF_8))
        val id = item.getString("id")
        require(file.name == "$id.meta.enc" && UUID.fromString(id).toString() == id) {
            "Identificativo archivio multimediale non valido."
        }
        require(File(root, "$id.media.enc").let { it.isFile || File(it.absolutePath + ".bak").isFile }) { "File multimediale mancante per $id." }
        MediaAsset(
            id = id,
            workspaceId = item.getString("workspaceId"),
            contentUri = item.getString("sourceUri"),
            mimeType = item.getString("mimeType"),
            sizeBytes = item.getLong("sizeBytes"),
            createdAtEpochMs = item.getLong("createdAtEpochMs"),
            source = MediaAssetSource.valueOf(item.getString("source")),
            state = MediaAssetState.valueOf(item.getString("state")),
            // Old encrypted metadata remains readable; missing duration means unknown.
            durationMs = if (item.has("durationMs") && !item.isNull("durationMs")) item.optLong("durationMs").takeIf { it > 0L } else null
        ).also { require(it.workspaceId == workspaceId) { "Asset appartenente a un altro progetto." } }
    }.filter { includeInternal || it.source != MediaAssetSource.AI_MASK }
        .sortedByDescending { it.createdAtEpochMs }

    /** Opens the app-owned encrypted copy for processing without touching the original URI. */
    fun openDecrypted(id: String): InputStream {
        require(UUID.fromString(id).toString() == id) { "Identificativo multimediale non valido." }
        val file = File(root, "$id.media.enc").canonicalFile
        require(file.parentFile == root.canonicalFile && file.isFile) {
            "Asset multimediale non appartenente a questo progetto."
        }
        val raw = FileInputStream(file)
        try {
            val iv = ByteArray(IV_BYTES)
            var offset = 0
            while (offset < iv.size) {
                val count = raw.read(iv, offset, iv.size - offset)
                require(count > 0) { "Archivio multimediale incompleto." }
                offset += count
            }
            val cipher = Cipher.getInstance(TRANSFORMATION)
            cipher.init(Cipher.DECRYPT_MODE, getExistingKey(), GCMParameterSpec(TAG_BITS, iv))
            return CipherInputStream(raw, cipher)
        } catch (error: Exception) {
            raw.close()
            throw error
        }
    }

    /**
     * Reads one READY image from this workspace's encrypted archive for an
     * explicitly approved online edit. The original URI is never opened.
     */
    fun readImageForAi(id: String): ByteArray {
        val asset = list().firstOrNull { it.id == id }
            ?: throw IllegalArgumentException("La foto non appartiene a questo workspace.")
        require(asset.state == MediaAssetState.READY && asset.mediaKind == MediaKind.IMAGE) {
            "È possibile inviare all'AI soltanto una foto pronta."
        }
        require(asset.sizeBytes in 1..MAX_AI_SOURCE_IMAGE_BYTES.toLong()) {
            "La foto supera il limite di 12 MB per l'elaborazione AI."
        }
        return openDecrypted(id).use { input ->
            val output = java.io.ByteArrayOutputStream()
            val buffer = ByteArray(DEFAULT_BUFFER_SIZE)
            var total = 0
            while (true) {
                val count = input.read(buffer)
                if (count < 0) break
                total += count
                require(total <= MAX_AI_SOURCE_IMAGE_BYTES) {
                    "La foto supera il limite di 12 MB per l'elaborazione AI."
                }
                output.write(buffer, 0, count)
            }
            output.toByteArray()
        }
    }

    fun readMaskForAi(id: String): ByteArray {
        val asset = list(includeInternal = true).firstOrNull { it.id == id }
            ?: throw IllegalArgumentException("La maschera non appartiene a questo workspace.")
        require(asset.source == MediaAssetSource.AI_MASK &&
            asset.state == MediaAssetState.READY && asset.mediaKind == MediaKind.IMAGE) {
            "L'asset selezionato non è una maschera AI valida."
        }
        require(asset.sizeBytes in 1..MAX_AI_SOURCE_IMAGE_BYTES.toLong()) {
            "La maschera supera il limite di 12 MB per l'elaborazione AI."
        }
        return openDecrypted(id).use { input ->
            val output = java.io.ByteArrayOutputStream()
            val buffer = ByteArray(DEFAULT_BUFFER_SIZE)
            var total = 0
            while (true) {
                val count = input.read(buffer)
                if (count < 0) break
                total += count
                require(total <= MAX_AI_SOURCE_IMAGE_BYTES) {
                    "La maschera supera il limite di 12 MB per l'elaborazione AI."
                }
                output.write(buffer, 0, count)
            }
            output.toByteArray()
        }
    }

    /** Deletes one asset owned by this workspace, including internal AI masks only. */
    fun deleteAsset(id: String) {
        require(UUID.fromString(id).toString() == id) { "Identificativo multimediale non valido." }
        val asset = list(includeInternal = true).firstOrNull { it.id == id }
            ?: return
        require(asset.workspaceId == workspaceId) { "Asset appartenente a un altro progetto." }
        val mediaFile = File(root, "$id.media.enc")
        val metadataFile = File(root, "$id.meta.enc")
        AtomicFile(mediaFile).delete()
        AtomicFile(metadataFile).delete()
        check(!mediaFile.exists() && !File(mediaFile.absolutePath + ".bak").exists() &&
            !metadataFile.exists() && !File(metadataFile.absolutePath + ".bak").exists()) {
            "Impossibile eliminare completamente l'asset multimediale."
        }
    }

    /** Removes only this workspace's encrypted copies; original source URIs are never deleted. */
    fun deleteAll() {
        val canonicalRoot = root.canonicalFile
        require(canonicalRoot.parentFile?.canonicalFile == File(appContext.filesDir, "media").canonicalFile) {
            "Percorso archivio multimediale non valido."
        }
        val files = root.listFiles().orEmpty()
        require(files.all { it.isFile && it.name.matches(Regex("[0-9a-fA-F-]{36}\\.(media|meta)\\.enc(\\.bak)?")) }) {
            "Sono presenti file non riconosciuti: nessun elemento è stato eliminato."
        }
        files.map {
            if (it.name.endsWith(".bak")) File(it.absolutePath.removeSuffix(".bak")) else it
        }.distinctBy { it.absolutePath }
            .forEach { AtomicFile(it).delete() }
        check(root.listFiles().orEmpty().isEmpty()) { "Impossibile completare la cancellazione degli asset." }
        check(root.delete() || !root.exists()) { "Impossibile rimuovere l'archivio del progetto." }
    }

    private fun readDurationMs(uri: Uri, mimeType: String): Long? {
        if (!mimeType.startsWith("video/") && !mimeType.startsWith("audio/")) return null
        val retriever = MediaMetadataRetriever()
        return try {
            retriever.setDataSource(appContext, uri)
            retriever.extractMetadata(MediaMetadataRetriever.METADATA_KEY_DURATION)
                ?.toLongOrNull()
                ?.takeIf { it > 0L }
        } catch (_: Exception) {
            null
        } finally {
            runCatching { retriever.release() }
        }
    }

    private fun metadataFiles(): List<File> {
        val files = root.listFiles().orEmpty()
        require(files.all { it.isFile && (it.name.endsWith(".media.enc") || it.name.endsWith(".meta.enc") ||
            it.name.endsWith(".media.enc.bak") || it.name.endsWith(".meta.enc.bak")) }) {
            "L'archivio contiene file non riconosciuti."
        }
        return files.asSequence().filter { it.name.endsWith(".meta.enc") || it.name.endsWith(".meta.enc.bak") }
            .map { if (it.name.endsWith(".meta.enc.bak")) File(it.absolutePath.removeSuffix(".bak")) else it }
            .distinctBy { it.absolutePath }
            .filter { it.exists() || File(it.absolutePath + ".bak").exists() }
            .sortedBy { it.name }.toList()
    }

    private fun writeEncryptedMetadata(file: File, clear: ByteArray) {
        val cipher = Cipher.getInstance(TRANSFORMATION).apply { init(Cipher.ENCRYPT_MODE, getOrCreateKey()) }
        val atomic = AtomicFile(file)
        var output: java.io.FileOutputStream? = null
        try {
            output = atomic.startWrite()
            output.write(cipher.iv)
            output.write(cipher.doFinal(clear))
            atomic.finishWrite(output)
        } catch (error: Exception) {
            if (output != null) atomic.failWrite(output)
            throw error
        }
    }

    private fun readEncryptedMetadata(file: File): ByteArray {
        val packed = AtomicFile(file).openRead().use { it.readBytes() }
        require(packed.size > IV_BYTES + 16) { "Metadati multimediali non validi." }
        val cipher = Cipher.getInstance(TRANSFORMATION)
        cipher.init(Cipher.DECRYPT_MODE, getExistingKey(),
            GCMParameterSpec(TAG_BITS, packed.copyOfRange(0, IV_BYTES)))
        return cipher.doFinal(packed.copyOfRange(IV_BYTES, packed.size))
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
        const val MAX_ASSET_BYTES = 500L * 1024L * 1024L
        const val MAX_GENERATED_IMAGE_BYTES = 12 * 1024 * 1024
        const val MAX_AI_SOURCE_IMAGE_BYTES = 12 * 1024 * 1024
        val SUPPORTED_IMAGE_MIME_TYPES = setOf("image/png", "image/jpeg", "image/webp")
    }
}
