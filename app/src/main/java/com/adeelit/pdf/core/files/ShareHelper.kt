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

            if (!copied && uri.scheme == "file" && uri.path != null) {
                val sourceFile = File(uri.path!!)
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

    private fun shareContentUri(context: Context, uri: Uri, title: String) {
        val shareIntent = Intent(Intent.ACTION_SEND).apply {
            type = "application/pdf"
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

        context.startActivity(chooserIntent)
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

        context.startActivity(chooserIntent)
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

        context.startActivity(chooserIntent)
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
