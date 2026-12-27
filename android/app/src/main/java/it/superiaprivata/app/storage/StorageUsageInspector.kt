package it.superiaprivata.app.storage

import android.content.Context
import android.os.StatFs
import java.io.File

/**
 * Reads real internal-storage usage for SuperIA without scanning or changing user media.
 *
 * The reported app footprint covers this app's installed APK/splits and private
 * files/cache. It intentionally does not claim ownership of files in shared storage.
 */
data class StorageUsageSnapshot(
    val availableInternalBytes: Long,
    val totalInternalBytes: Long,
    val installedPackageBytes: Long,
    val privateFilesBytes: Long,
    val cacheBytes: Long
) {
    val appManagedBytes: Long
        get() = installedPackageBytes + privateFilesBytes + cacheBytes

    val usedInternalBytes: Long
        get() = (totalInternalBytes - availableInternalBytes).coerceAtLeast(0L)
}

object StorageUsageInspector {
    fun inspect(context: Context): StorageUsageSnapshot {
        val appContext = context.applicationContext
        val stats = StatFs(appContext.filesDir.absolutePath)
        val available = stats.availableBytes.coerceAtLeast(0L)
        val total = stats.totalBytes.coerceAtLeast(0L)
        val packageBytes = packageFiles(appContext).sumOf(::fileSize)
        val privateFiles = fileSize(appContext.filesDir) +
            fileSize(appContext.noBackupFilesDir)
        val cache = fileSize(appContext.cacheDir) +
            appContext.externalCacheDirs.orEmpty().filterNotNull().sumOf(::fileSize)

        return StorageUsageSnapshot(
            availableInternalBytes = available,
            totalInternalBytes = total,
            installedPackageBytes = packageBytes,
            privateFilesBytes = privateFiles,
            cacheBytes = cache
        )
    }

    private fun packageFiles(context: Context): List<File> =
        buildList {
            add(File(context.applicationInfo.sourceDir))
            context.applicationInfo.splitSourceDirs
                ?.mapTo(this, ::File)
        }

    private fun fileSize(file: File): Long {
        if (!file.exists()) return 0L
        if (file.isFile) return file.length().coerceAtLeast(0L)
        return file.listFiles()?.sumOf(::fileSize) ?: 0L
    }
}
