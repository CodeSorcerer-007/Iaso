package com.iaso.app

import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.iaso.app.core.designsystem.IasoTheme
import com.iaso.app.core.security.AppLockCrypto
import com.iaso.app.ui.lock.AppLockScreen
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class SwissUiComponentsTest {

    @get:Rule
    val composeRule = createComposeRule()

    @Test
    fun appLockScreen_rejectsWrongPinAndUnlocksWithValidPin() {
        var unlocked = false
        val expectedHash = AppLockCrypto.hashPin("2580")

        composeRule.setContent {
            IasoTheme(darkTheme = false) {
                AppLockScreen(
                    expectedPinHash = expectedHash,
                    biometricAvailable = false,
                    hapticsEnabled = false,
                    onUnlockSuccess = { unlocked = true },
                    onRequestBiometric = {}
                )
            }
        }

        composeRule.onNodeWithText("Iaso is Locked").assertIsDisplayed()

        repeat(4) { composeRule.onNodeWithText("1").performClick() }
        composeRule.onNodeWithText("Incorrect PIN. Try again.").assertIsDisplayed()
        assertFalse(unlocked)

        composeRule.onNodeWithText("2").performClick()
        composeRule.onNodeWithText("5").performClick()
        composeRule.onNodeWithText("8").performClick()
        composeRule.onNodeWithText("0").performClick()
        assertTrue(unlocked)
    }
}
