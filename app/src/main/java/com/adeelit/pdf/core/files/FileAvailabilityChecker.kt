package com.adeelit.pdf.core.files

import android.content.Context
import android.net.Uri
import android.os.Environment
import android.provider.OpenableColumns
import dagger.hilt.android.qualifiers.ApplicationContext
import timber.log.Timber
import java.io.File
import java.util.concurrent.ConcurrentHashMap
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class FileAvailabilityChecker @Inject constructor(
    @ApplicationContext private val context: Context
) {
    private data class CacheEntry(val exists: Boolean, val timestamp: Long)
    private val cache = ConcurrentHashMap<String, CacheEntry>()

    fun checkExists(id: String, path: String?, uriString: String?, ttlMs: Long = 5000L): Boolean {
        val now = System.currentTimeMillis()
        cache[id]?.let { entry ->
            if (now - entry.timestamp < ttlMs) {
                return entry.exists
            }
        }
        val exists = computeExists(path, uriString)
        cache[id] = CacheEntry(exists, now)
        return exists
    }

    fun invalidate(id: String? = null) {
        if (id != null) {
            cache.remove(id)
        } else {
            cache.clear()
        }
    }

    fun computeExists(path: String?, uriString: String?): Boolean {
        if (!uriString.isNullOrBlank()) {
            val uri = try { Uri.parse(uriString) } catch (_: Exception) { null }
            if (uri != null) {
                if (uri.scheme == "content") {
                    try {
                        val projection = arrayOf(OpenableColumns.SIZE)
                        val cursor = context.contentResolver.query(uri, projection, null, null, null)
                        cursor?.use {
                            if (it.moveToFirst()) return true
                        }
                    } catch (e: SecurityException) {
                        Timber.w(e, "SecurityException checking content URI: $uriString")
                        return false
                    } catch (e: IllegalArgumentException) {
                        Timber.w(e, "IllegalArgumentException checking content URI: $uriString")
                        return false
                    } catch (e: java.io.FileNotFoundException) {
                        Timber.w(e, "FileNotFoundException checking content URI: $uriString")
                        return false
                    } catch (e: Exception) {
                        Timber.w(e, "Exception checking content URI: $uriString")
                        return false
                    }
                } else if (uri.scheme == "file") {
                    val filePath = uri.path
                    if (!filePath.isNullOrBlank() && File(filePath).isAbsolute) {
                        return File(filePath).exists()
                    }
                }
            }
        }

        if (!path.isNullOrBlank()) {
            if (File(path).isAbsolute) {
                return File(path).exists()
            } else if (path.startsWith("Documents/") || path.startsWith("Download/") || path.startsWith("DCIM/")) {
                val externalFile = File(Environment.getExternalStorageDirectory(), path)
                return externalFile.exists()
            }
        }

        return false
    }
}
