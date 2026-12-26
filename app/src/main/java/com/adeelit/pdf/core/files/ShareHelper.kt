package com.adeelit.pdf.core.files

import android.content.ClipData
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import androidx.core.content.FileProvider
import java.io.File
import java.io.FileOutputStream

object ShareHelper {

    fun sharePdf(context: Context, file: File, title: String = "Share PDF") {
        val uri = FileProvider.getUriForFile(
            context,
            "${context.packageName}.fileprovider",
            file
        )
        shareContentUri(context, uri, title)
    }

    fun shareUri(context: Context, uri: Uri, title: String = "Share PDF") {
        try {
            // Guarantee PDF bytes exist in our own FileProvider directory for 100% reliable external app access
            val sharedDir = File(context.cacheDir, "shared_pdfs").apply { mkdirs() }
            val tempFile = File(sharedDir, "Shared_Document_${System.currentTimeMillis()}.pdf")

            var copied = false
            try {
                context.contentResolver.openInputStream(uri)?.use { input ->
                    FileOutputStream(tempFile).use { output ->
                        input.copyTo(output)
                        copied = true
                    }
                }
            } catch (_: Exception) {
                copied = false
            }

            val filePath = uri.path
            if (!copied && uri.scheme == "file" && filePath != null) {
                val sourceFile = File(filePath)
                if (sourceFile.exists()) {
                    sourceFile.copyTo(tempFile, overwrite = true)
                    copied = true
                }
            }

            if (copied && tempFile.length() > 0) {
                val fileProviderUri = FileProvider.getUriForFile(
                    context,
                    "${context.packageName}.fileprovider",
                    tempFile
                )
                shareContentUri(context, fileProviderUri, title)
            } else {
                shareContentUri(context, uri, title)
            }
        } catch (_: Exception) {
            shareContentUri(context, uri, title)
        }
    }

    /** Copies a saved Word file into our own FileProvider folder; null if it cannot be read. */
    private fun copyDocxToShareDir(context: Context, uri: Uri): Uri? {
        return try {
            val sharedDir = File(context.cacheDir, "shared_pdfs").apply { mkdirs() }
            val tempFile = File(sharedDir, "Shared_Word_${System.currentTimeMillis()}.docx")
            val filePath = uri.path
            val input = if (uri.scheme == "file" && filePath != null) {
                java.io.FileInputStream(File(filePath))
            } else {
                context.contentResolver.openInputStream(uri)
            }
            input?.use { stream -> FileOutputStream(tempFile).use { out -> stream.copyTo(out) } }
            if (tempFile.length() > 0) {
                FileProvider.getUriForFile(context, "${context.packageName}.fileprovider", tempFile)
            } else null
        } catch (_: Exception) {
            null
        }
    }

    /** Shares a Word (.docx) file. */
    fun shareDocx(context: Context, uri: Uri, title: String = "Share Word file") {
        val shareUri = copyDocxToShareDir(context, uri) ?: uri
        shareContentUri(context, shareUri, title, DOCX_MIME_TYPE)
    }

    /** Word apps tried first, so the file opens straight in one of them without a chooser. */
    private val WORD_APPS = listOf(
        "com.microsoft.office.word",
        "cn.wps.moffice_eng",
        "cn.wps.moffice.lite.abroad.transsion",
        "com.google.android.apps.docs.editors.docs",
        "com.microsoft.office.officehubrow"
    )

    /**
     * Opens a Word (.docx) file straight in Microsoft Word (or WPS Office / Google Docs when Word is not installed).
     * Falls back to the system's choice of app. Returns false when no app can open it.
     */
    fun openDocx(context: Context, uri: Uri): Boolean {
        val openUri = copyDocxToShareDir(context, uri) ?: uri
        val intent = Intent(Intent.ACTION_VIEW).apply {
            setDataAndType(openUri, DOCX_MIME_TYPE)
            clipData = ClipData.newRawUri("Word document", openUri)
            addFlags(
                Intent.FLAG_GRANT_READ_URI_PERMISSION or
                    Intent.FLAG_GRANT_WRITE_URI_PERMISSION or
                    Intent.FLAG_ACTIVITY_NEW_TASK
            )
        }
        val installed = try {
            context.packageManager.queryIntentActivities(intent, 0).map { it.activityInfo.packageName }.toSet()
        } catch (_: Exception) {
            emptySet()
        }
        val preferred = WORD_APPS.firstOrNull { it in installed }
        if (preferred != null) {
            try {
                context.grantUriPermission(
                    preferred,
                    openUri,
                    Intent.FLAG_GRANT_READ_URI_PERMISSION or Intent.FLAG_GRANT_WRITE_URI_PERMISSION
                )
                context.startActivity(Intent(intent).setPackage(preferred))
                return true
            } catch (_: Exception) {
                // Try the system's choice below.
            }
        }
        return try {
            context.startActivity(intent)
            true
        } catch (_: Exception) {
            false
        }
    }

    private fun shareContentUri(context: Context, uri: Uri, title: String, mimeType: String = "application/pdf") {
        val shareIntent = Intent(Intent.ACTION_SEND).apply {
            type = mimeType
            putExtra(Intent.EXTRA_STREAM, uri)
            clipData = ClipData.newRawUri("PDF Document", uri)
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
        }

        val chooserIntent = Intent.createChooser(shareIntent, title).apply {
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }

        try {
            val resInfoList = context.packageManager.queryIntentActivities(
                chooserIntent,
                PackageManager.MATCH_DEFAULT_ONLY
            )
            for (resolveInfo in resInfoList) {
                val packageName = resolveInfo.activityInfo.packageName
                context.grantUriPermission(
                    packageName,
                    uri,
                    Intent.FLAG_GRANT_READ_URI_PERMISSION
                )
            }
        } catch (_: Exception) {
            // Ignore
        }

        try {
            context.startActivity(chooserIntent)
        } catch (_: android.content.ActivityNotFoundException) {
            // No app can handle the share request.
        }
    }

    fun shareMultipleUris(context: Context, uris: List<Uri>, title: String = "Share PDFs") {
        if (uris.isEmpty()) return
        if (uris.size == 1) {
            shareUri(context, uris.first(), title)
            return
        }

        val arrayList = ArrayList<Uri>()
        val sharedDir = File(context.cacheDir, "shared_pdfs").apply { mkdirs() }

        uris.forEachIndexed { index, uri ->
            try {
                val tempFile = File(sharedDir, "Shared_Doc_${index}_${System.currentTimeMillis()}.pdf")
                var copied = false
                context.contentResolver.openInputStream(uri)?.use { input ->
                    FileOutputStream(tempFile).use { output ->
                        input.copyTo(output)
                        copied = true
                    }
                }
                if (copied && tempFile.length() > 0) {
                    val fpUri = FileProvider.getUriForFile(
                        context,
                        "${context.packageName}.fileprovider",
                        tempFile
                    )
                    arrayList.add(fpUri)
                } else {
                    arrayList.add(uri)
                }
            } catch (_: Exception) {
                arrayList.add(uri)
            }
        }

        val shareIntent = Intent(Intent.ACTION_SEND_MULTIPLE).apply {
            type = "application/pdf"
            putParcelableArrayListExtra(Intent.EXTRA_STREAM, arrayList)
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
        }

        val chooserIntent = Intent.createChooser(shareIntent, title).apply {
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }

        try {
            context.startActivity(chooserIntent)
        } catch (_: android.content.ActivityNotFoundException) {
            // No app can handle the share request.
        }
    }

    fun shareMultipleImages(context: Context, uris: List<Uri>, title: String = "Share Images") {
        if (uris.isEmpty()) return
        if (uris.size == 1) {
            shareUri(context, uris.first(), title)
            return
        }

        val arrayList = ArrayList<Uri>()
        val sharedDir = File(context.cacheDir, "shared_images").apply { mkdirs() }

        uris.forEachIndexed { index, uri ->
            try {
                val tempFile = File(sharedDir, "Shared_Image_${index}_${System.currentTimeMillis()}.jpg")
                var copied = false
                context.contentResolver.openInputStream(uri)?.use { input ->
                    FileOutputStream(tempFile).use { output ->
                        input.copyTo(output)
                        copied = true
                    }
                }
                if (copied && tempFile.length() > 0) {
                    val fpUri = FileProvider.getUriForFile(
                        context,
                        "${context.packageName}.fileprovider",
                        tempFile
                    )
                    arrayList.add(fpUri)
                } else {
                    arrayList.add(uri)
                }
            } catch (_: Exception) {
                arrayList.add(uri)
            }
        }

        val shareIntent = Intent(Intent.ACTION_SEND_MULTIPLE).apply {
            type = "image/*"
            putParcelableArrayListExtra(Intent.EXTRA_STREAM, arrayList)
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
        }

        val chooserIntent = Intent.createChooser(shareIntent, title).apply {
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }

        try {
            context.startActivity(chooserIntent)
        } catch (_: android.content.ActivityNotFoundException) {
            // No app can handle the share request.
        }
    }

    fun openFolder(context: Context, uri: Uri) {
        try {
            val intent = Intent(Intent.ACTION_VIEW).apply {
                setDataAndType(uri, "image/*")
                addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            }
            context.startActivity(intent)
        } catch (_: Exception) {
            try {
                val intent = Intent(Intent.ACTION_GET_CONTENT).apply {
                    type = "image/*"
                    addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                }
                context.startActivity(intent)
            } catch (_: Exception) {}
        }
    }
}
