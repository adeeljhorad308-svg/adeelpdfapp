package com.adeelit.pdf

import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import com.adeelit.pdf.core.designsystem.theme.AdeelPdfTheme
import org.junit.Rule
import org.junit.Test

class AppLockUiTest {

    @get:Rule
    val composeTestRule = createComposeRule()

    @Test
    fun testAppLockOverlayAndUnlock() {
        var isLocked = true

        composeTestRule.setContent {
            AdeelPdfTheme {
                if (isLocked) {
                    AppLockedOverlay(
                        onUnlockClick = {
                            isLocked = false
                        }
                    )
                } else {
                    androidx.compose.material3.Text("Home Screen Visible")
                }
            }
        }

        // Verify lock overlay is displayed
        composeTestRule.onNodeWithText("Adeel PDF is locked").assertIsDisplayed()

        // Perform unlock action
        composeTestRule.onNodeWithText("Unlock").performClick()

        // Verify Home is now visible
        composeTestRule.onNodeWithText("Home Screen Visible").assertIsDisplayed()
    }
}
