package com.adeelit.pdf.core.pdf

import android.content.Context
import com.google.android.gms.common.moduleinstall.ModuleInstall
import com.google.android.gms.common.moduleinstall.ModuleInstallRequest
import com.google.mlkit.vision.documentscanner.GmsDocumentScannerOptions
import com.google.mlkit.vision.documentscanner.GmsDocumentScanning
import timber.log.Timber

object ScannerModuleInitializer {

    fun preloadScannerModule(context: Context) {
        try {
            val moduleInstallClient = ModuleInstall.getClient(context)
            val options = GmsDocumentScannerOptions.Builder()
                .setGalleryImportAllowed(true)
                .setPageLimit(50)
                .setResultFormats(
                    GmsDocumentScannerOptions.RESULT_FORMAT_JPEG,
                    GmsDocumentScannerOptions.RESULT_FORMAT_PDF
                )
                .setScannerMode(GmsDocumentScannerOptions.SCANNER_MODE_FULL)
                .build()

            val scannerClient = GmsDocumentScanning.getClient(options)

            moduleInstallClient.areModulesAvailable(scannerClient)
                .addOnSuccessListener { response ->
                    if (!response.areModulesAvailable()) {
                        val request = ModuleInstallRequest.newBuilder()
                            .addApi(scannerClient)
                            .build()
                        moduleInstallClient.installModules(request)
                            .addOnSuccessListener {
                                Timber.d("Scanner module installation initiated successfully")
                            }
                            .addOnFailureListener { e ->
                                Timber.w(e, "Scanner module installation failed")
                            }
                    } else {
                        Timber.d("Scanner module is already available")
                    }
                }
                .addOnFailureListener { e ->
                    Timber.w(e, "Failed to check scanner module availability")
                }
        } catch (e: Exception) {
            Timber.w(e, "Failed to initialize scanner module silent download")
        }
    }
}
