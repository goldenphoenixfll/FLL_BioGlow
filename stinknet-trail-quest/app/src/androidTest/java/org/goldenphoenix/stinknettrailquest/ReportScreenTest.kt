package org.goldenphoenix.stinknettrailquest

import android.os.ParcelFileDescriptor
import androidx.compose.ui.test.assert
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertIsEnabled
import androidx.compose.ui.test.assertIsNotEnabled
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.semantics.SemanticsActions
import androidx.compose.ui.test.hasScrollAction
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.test.performSemanticsAction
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
        rule.onNodeWithText("I cleaned my boots").performScrollTo().performClick()
        rule.waitUntil(5_000) {
            rule.onAllNodesWithText("Cleaning recorded · Self-reported").fetchSemanticsNodes().isNotEmpty()
        }
        rule.activityRule.scenario.recreate()
        rule.onNodeWithText("Clean your boots").assertExists()
        rule.onNode(hasScrollAction()).performSemanticsAction(SemanticsActions.ScrollBy) { it(0f, 500f) }
        rule.waitUntil(5_000) {
            rule.onAllNodesWithText("Cleaning recorded · Self-reported").fetchSemanticsNodes().isNotEmpty()
        }
        rule.onNodeWithText("Cleaning recorded · Self-reported").performScrollTo().assertIsDisplayed()
        rule.onNodeWithText("I cleaned my boots").assertDoesNotExist()
        rule.onNodeWithText("Open ranger review").performScrollTo().performClick()
        rule.onNodeWithText("Local demo").assertIsDisplayed()
        rule.onNodeWithText(note).assert(hasText("Demo location · 33.30620, -111.84130")).performClick()
        rule.onNodeWithText("Sample image").assertExists()
        rule.onNodeWithText("Demo location", substring = true).assertExists()
        rule.onNodeWithText("Verify sighting").performScrollTo().performClick()
        rule.waitUntil(5_000) {
            rule.onAllNodesWithText("Verified").fetchSemanticsNodes().isNotEmpty()
        }
        rule.onNodeWithText("Back to sightings").performScrollTo().performClick()
        rule.onNodeWithText(note).assert(hasText("Verified")).performClick()
        rule.onNodeWithText("Needs follow-up").performScrollTo().performClick()
        rule.waitUntil(5_000) {
            rule.onAllNodesWithText("Reviewed ·", substring = true).fetchSemanticsNodes().isNotEmpty() &&
                rule.onAllNodesWithText("Needs follow-up").fetchSemanticsNodes().size == 2
        }
        rule.onNodeWithText("Back to sightings").performScrollTo().performClick()
        rule.onNodeWithText(note).assert(hasText("Needs follow-up"))
        rule.onNodeWithText("Back to station").performClick()
        rule.onNodeWithText("Back to trail").performScrollTo().performClick()
        rule.onNodeWithText("Back to report").performScrollTo().performClick()
        rule.onNodeWithText(note).performScrollTo().assertIsDisplayed()
    }
}
