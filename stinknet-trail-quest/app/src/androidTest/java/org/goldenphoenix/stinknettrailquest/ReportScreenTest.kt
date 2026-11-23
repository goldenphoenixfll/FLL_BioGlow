package org.goldenphoenix.stinknettrailquest

import android.os.ParcelFileDescriptor
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertIsEnabled
import androidx.compose.ui.test.assertIsNotEnabled
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.test.performTextInput
import androidx.test.platform.app.InstrumentationRegistry
import org.junit.Rule
import org.junit.Test
import org.junit.rules.ExternalResource
import java.util.UUID

class ReportScreenTest {
    @get:Rule(order = 0)
    val wakeDevice = object : ExternalResource() {
        override fun before() {
            // An asleep emulator can start instrumentation without displaying a Compose root.
            val automation = InstrumentationRegistry.getInstrumentation().uiAutomation
            val result = automation.executeShellCommand("input keyevent KEYCODE_WAKEUP")
            ParcelFileDescriptor.AutoCloseInputStream(result).use { it.readBytes() }
        }
    }

    @get:Rule(order = 1)
    val rule = createAndroidComposeRule<MainActivity>()

    @Test
    fun rehearsalReportRequiresInputsAndRestoresSavedResult() {
        val note = "Rehearsal " + UUID.randomUUID().toString().take(8)
        val save = rule.onNodeWithText("Save sighting")
        save.assertIsNotEnabled()
        rule.onNodeWithContentDescription("Rehearsal mode").performClick()
        rule.onNodeWithText("Use sample photo").performClick()
        save.assertIsNotEnabled()
        rule.onNodeWithText("Use demo location").performScrollTo().performClick()
        rule.onNodeWithText("Notes (optional)").performScrollTo().performTextInput(note)
        save.performScrollTo().assertIsEnabled().performClick()
        rule.waitUntil(5_000) {
            rule.onAllNodesWithText("Sighting saved on this device.").fetchSemanticsNodes().isNotEmpty()
        }
        rule.activityRule.scenario.recreate()
        rule.waitUntil(5_000) {
            rule.onAllNodesWithText(note).fetchSemanticsNodes().isNotEmpty()
        }
        rule.onNodeWithText("Latest saved sighting").performScrollTo()
        rule.onNodeWithText("Possible stinknet · Pending review").assertExists()
        rule.onNodeWithText("Find the station").performScrollTo().performClick()
        rule.onNodeWithText("Demo trail map").assertIsDisplayed()
        rule.onNodeWithText("Use demo station").performScrollTo().performClick()
        rule.onNodeWithText("Clean your boots").assertIsDisplayed()
        rule.onNodeWithText("Demo station · Rehearsal").assertIsDisplayed()
        rule.onNodeWithText("Back to trail").performClick()
        rule.onNodeWithText("Back to report").performClick()
        rule.onNodeWithText(note).performScrollTo().assertIsDisplayed()
    }
}
