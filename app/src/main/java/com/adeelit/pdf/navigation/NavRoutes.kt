package com.adeelit.pdf.navigation

import kotlinx.serialization.Serializable

@Serializable
object HomeRoute

@Serializable
object FilesRoute

@Serializable
object SettingsRoute

@Serializable
object PrivacyRoute

@Serializable
data class LegalRoute(val documentId: String)

@Serializable
object AuthRoute

@Serializable
object AboutRoute

@Serializable
object TrashRoute

@Serializable
data class RotateRoute(val initialUri: String? = null)

@Serializable
data class ViewerRoute(val uriString: String)

@Serializable
data class MergeRoute(val initialUri: String? = null)

@Serializable
data class SplitRoute(val initialUri: String? = null)

@Serializable
data class CompressRoute(val initialUri: String? = null)

@Serializable
object ImagesToPdfRoute

@Serializable
object ScanRoute

@Serializable
data class ProtectRoute(val initialUri: String? = null)

@Serializable
data class UnlockRoute(val initialUri: String? = null)

@Serializable
data class OcrRoute(val initialUri: String? = null)

@Serializable
data class PdfToWordRoute(val initialUri: String? = null)

@Serializable
data class OrganizeRoute(val initialUri: String? = null)

@Serializable
data class PdfToImagesRoute(val initialUri: String? = null)

@Serializable
data class PageNumbersRoute(val initialUri: String? = null)

@Serializable
data class WatermarkRoute(val initialUri: String? = null)

@Serializable
data class SignRoute(val initialUri: String? = null)
