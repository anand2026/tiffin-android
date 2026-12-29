package dev.tiffin.app

import androidx.compose.ui.test.*
import androidx.compose.ui.test.junit4.createEmptyComposeRule
import androidx.test.core.app.ActivityScenario
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import org.junit.*
import org.junit.runner.RunWith
import java.io.File

@RunWith(AndroidJUnit4::class)
class TiffinFlowTest {
    @get:Rule val compose = createEmptyComposeRule()

    @Before fun resetTestAccount() {
        val context = InstrumentationRegistry.getInstrumentation().targetContext
        File(context.filesDir, "membership").delete()
    }

    private fun await(text: String) {
        compose.waitUntil(8_000) {
            compose.onAllNodesWithText(text).fetchSemanticsNodes().isNotEmpty()
        }
    }

    private fun tap(text: String) {
        await(text)
        compose.onNodeWithText(text).performScrollTo().performClick()
    }

    @Test fun thirdLaunchRecreationAndDurableTrial() {
        repeat(2) {
            ActivityScenario.launch(MainActivity::class.java).use { scenario ->
                await("Kitchens near you")
                scenario.recreate()
                await("Kitchens near you")
                compose.onNodeWithText("Tiffin Plus").assertDoesNotExist()
            }
        }
        ActivityScenario.launch(MainActivity::class.java).use { scenario ->
            await("Tiffin Plus")
            scenario.recreate()
            tap("Maybe later")
            await("Meera’s Rasoi")
            compose.onNodeWithText("Meera’s Rasoi").performClick()
            await("Weekly menu")
            compose.onNodeWithText("Subscribe").performClick()
            await("Tiffin Plus")
            compose.onNodeWithText("₹249 a month").assertExists()
            tap("Start trial for ₹1")
            await("Palak paneer")
            scenario.recreate()
            await("Palak paneer")
        }
        ActivityScenario.launch(MainActivity::class.java).use {
            await("PLUS ACTIVE")
            compose.onNodeWithText("Meera’s Rasoi").performClick()
            await("Palak paneer")
            compose.onNodeWithText("Subscribe").assertDoesNotExist()
            compose.onNodeWithText("Tiffin Plus").assertDoesNotExist()
        }
    }
}
