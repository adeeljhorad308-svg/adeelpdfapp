package com.adeelit.pdf

import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.test.ext.junit.runners.AndroidJUnit4
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class HomeRouteNavigationTest {

    @get:Rule
    val composeTestRule = createAndroidComposeRule<MainActivity>()

    @Test
    fun tapMergeTileFromHome_doesNotCrash() {
        composeTestRule.waitForIdle()
        val mergeNode = composeTestRule.onNodeWithText("Merge PDF", substring = true, ignoreCase = true)
        if (composeTestRule.onAllNodesWithText("Merge PDF", substring = true, ignoreCase = true).fetchSemanticsNodes().isNotEmpty()) {
            mergeNode.performClick()
            composeTestRule.waitForIdle()
        }
    }

    @Test
    fun tapProtectTileFromHome_doesNotCrash() {
        composeTestRule.waitForIdle()
        val protectNode = composeTestRule.onNodeWithText("Protect PDF", substring = true, ignoreCase = true)
        if (composeTestRule.onAllNodesWithText("Protect PDF", substring = true, ignoreCase = true).fetchSemanticsNodes().isNotEmpty()) {
            protectNode.performClick()
            composeTestRule.waitForIdle()
        }
    }
}
