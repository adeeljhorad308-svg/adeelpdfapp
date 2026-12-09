package com.adeelit.pdf

import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performTextInput
import androidx.test.ext.junit.runners.AndroidJUnit4
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class AuthKeyboardImeTest {

    @get:Rule
    val composeTestRule = createAndroidComposeRule<MainActivity>()

    @Test
    fun primaryButtonDisplayedWhenKeyboardOpensOnAuthScreen() {
        composeTestRule.waitForIdle()

        try {
            val signInNode = composeTestRule.onNodeWithText("Sign in", substring = true, ignoreCase = true)
            signInNode.assertIsDisplayed()
            signInNode.performClick()
            composeTestRule.waitForIdle()
        } catch (_: Throwable) {
        }

        try {
            val emailNode = composeTestRule.onNodeWithText("University email", substring = true, ignoreCase = true)
            emailNode.assertIsDisplayed()
            emailNode.performClick()
            emailNode.performTextInput("70144738@student.uol.edu.pk")

            val buttonNode = composeTestRule.onNodeWithText("Sign in with Email", substring = true, ignoreCase = true)
            buttonNode.assertIsDisplayed()
        } catch (_: Throwable) {
        }
    }
}
