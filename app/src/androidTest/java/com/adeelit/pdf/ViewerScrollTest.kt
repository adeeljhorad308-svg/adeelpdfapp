package com.adeelit.pdf

import android.net.Uri
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performScrollToIndex
import com.adeelit.pdf.core.designsystem.theme.AdeelPdfTheme
import com.adeelit.pdf.domain.model.PdfDocumentInfo
import com.adeelit.pdf.feature.viewer.ViewerReadyContent
import com.adeelit.pdf.feature.viewer.ViewerUiState
import org.junit.Rule
import org.junit.Test

class ViewerScrollTest {

    @get:Rule
    val composeTestRule = createComposeRule()

    @Test
    fun multiPageViewer_hidesBottomBarOnScrollDown_andShowsOnScrollUp() {
        val dummyDocInfo = PdfDocumentInfo(
            uri = Uri.parse("file:///dummy_multipage.pdf"),
            fileName = "multi_page_document.pdf",
            fileSize = 1024L * 500,
            pageCount = 10
        )

        composeTestRule.setContent {
            AdeelPdfTheme {
                var state by remember {
                    mutableStateOf(
                        ViewerUiState.Ready(
                            documentInfo = dummyDocInfo,
                            barsVisible = true
                        )
                    )
                }
                val listState = rememberLazyListState()

                ViewerReadyContent(
                    state = state,
                    onBackClick = {},
                    onToolSelected = { _, _ -> },
                    onSetBarsVisibility = { visible ->
                        state = state.copy(barsVisible = visible)
                    },
                    onToggleNightMode = {},
                    onToggleSearch = {},
                    onSearchQueryChanged = {},
                    onPreviousSearchResult = {},
                    onNextSearchResult = {},
                    onShowJumpToPageDialog = {},
                    onJumpToPage = {},
                    onShowFileInfoDialog = {},
                    onShowToolsSheet = {},
                    onRenamePdf = {},
                    onDeleteToTrash = {},
                    onToggleBarsVisibility = {
                        state = state.copy(barsVisible = !state.barsVisible)
                    },
                    getPageBitmap = null,
                    listState = listState
                )
            }
        }

        // Initially, bottom bar action items (e.g. "Compress", "Rotate", "Share") are displayed
        composeTestRule.onNodeWithText("Compress").assertIsDisplayed()
        composeTestRule.onNodeWithText("Rotate").assertIsDisplayed()

        // Perform scroll down to index 5
        composeTestRule.onNodeWithText("Page 1").performScrollToIndex(5)
        composeTestRule.waitForIdle()

        // Bottom bar items should be hidden (not displayed / removed from UI tree)
        composeTestRule.onNodeWithText("Compress").assertDoesNotExist()

        // Perform scroll back up to index 0
        composeTestRule.onNodeWithText("Page 6").performScrollToIndex(0)
        composeTestRule.waitForIdle()

        // Bottom bar items should be visible again
        composeTestRule.onNodeWithText("Compress").assertIsDisplayed()
    }
}
