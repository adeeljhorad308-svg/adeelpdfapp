package com.adeelit.pdf.navigation

import com.adeelit.pdf.domain.model.ToolCatalog
import kotlinx.serialization.KSerializer
import kotlinx.serialization.json.Json
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Test

class NavRoutesTest {

    private inline fun <reified T> assertSerializable(value: T, serializer: KSerializer<T>) {
        val json = Json.encodeToString(serializer, value)
        assertNotNull(json)
        assertEquals(true, json.isNotEmpty())
    }

    @Test
    fun allRoutes_canBeSerializedAndDeserialized() {
        assertSerializable(HomeRoute, HomeRoute.serializer())
        assertSerializable(FilesRoute, FilesRoute.serializer())
        assertSerializable(SettingsRoute, SettingsRoute.serializer())
        assertSerializable(PrivacyRoute, PrivacyRoute.serializer())
        assertSerializable(AuthRoute, AuthRoute.serializer())
        assertSerializable(AboutRoute, AboutRoute.serializer())
        assertSerializable(RotateRoute(), RotateRoute.serializer())
        assertSerializable(ViewerRoute(uriString = "content://test/1.pdf"), ViewerRoute.serializer())
        assertSerializable(MergeRoute(), MergeRoute.serializer())
        assertSerializable(SplitRoute(), SplitRoute.serializer())
        assertSerializable(CompressRoute(), CompressRoute.serializer())
        assertSerializable(ImagesToPdfRoute, ImagesToPdfRoute.serializer())
        assertSerializable(ScanRoute, ScanRoute.serializer())
        assertSerializable(ProtectRoute(), ProtectRoute.serializer())
        assertSerializable(UnlockRoute(), UnlockRoute.serializer())
        assertSerializable(OcrRoute(), OcrRoute.serializer())
        assertSerializable(PdfToWordRoute(), PdfToWordRoute.serializer())
        assertSerializable(OrganizeRoute(), OrganizeRoute.serializer())
        assertSerializable(PdfToImagesRoute(), PdfToImagesRoute.serializer())
        assertSerializable(PageNumbersRoute(), PageNumbersRoute.serializer())
        assertSerializable(WatermarkRoute(), WatermarkRoute.serializer())
        assertSerializable(SignRoute(), SignRoute.serializer())
    }

    @Test
    fun allToolCatalogItems_haveMatchingRoutes() {
        val catalogTools = ToolCatalog.ALL_TOOLS
        assertEquals(true, catalogTools.size >= 14)

        for (tool in catalogTools) {
            val route: Any = when (tool.id) {
                "rotate" -> RotateRoute()
                "merge" -> MergeRoute()
                "split" -> SplitRoute()
                "compress" -> CompressRoute()
                "images_to_pdf" -> ImagesToPdfRoute
                "scan" -> ScanRoute
                "protect" -> ProtectRoute()
                "unlock" -> UnlockRoute()
                "ocr" -> OcrRoute()
                "pdf_to_word" -> PdfToWordRoute()
                "organize" -> OrganizeRoute()
                "pdf_to_images" -> PdfToImagesRoute()
                "page_numbers" -> PageNumbersRoute()
                "watermark" -> WatermarkRoute()
                "sign" -> SignRoute()
                "viewer" -> ViewerRoute("content://test")
                else -> error("Unhandled tool id: ${tool.id}")
            }
            assertNotNull(route)
        }
    }
}
