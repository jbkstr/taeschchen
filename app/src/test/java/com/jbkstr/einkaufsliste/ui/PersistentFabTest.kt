package com.jbkstr.einkaufsliste.ui

import androidx.activity.ComponentActivity
import androidx.compose.ui.test.assertHasClickAction
import androidx.compose.ui.test.assertTextEquals
import androidx.compose.ui.test.getUnclippedBoundsInRoot
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.DpRect
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.height
import androidx.compose.ui.unit.width
import androidx.core.graphics.Insets
import androidx.core.view.ViewCompat
import androidx.core.view.WindowInsetsCompat
import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import com.jbkstr.einkaufsliste.EinkaufslisteNavHost
import com.jbkstr.einkaufsliste.data.local.AppDatabase
import com.jbkstr.einkaufsliste.data.preferences.ThemeMode
import com.jbkstr.einkaufsliste.data.repository.ShoppingRepository
import com.jbkstr.einkaufsliste.ui.theme.EinkaufslisteTheme
import kotlinx.coroutines.runBlocking
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import kotlin.math.abs

/** Checks the floating button shared by all screens in the real navigation of the app. */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34], qualifiers = "w411dp-h891dp-xxhdpi")
class PersistentFabTest {

    @get:Rule
    val composeRule = createAndroidComposeRule<ComponentActivity>()

    private lateinit var db: AppDatabase
    private lateinit var repository: ShoppingRepository

    @Before
    fun setup() {
        db = Room.inMemoryDatabaseBuilder(
            ApplicationProvider.getApplicationContext(),
            AppDatabase::class.java
        )
            .allowMainThreadQueries()
            .setQueryExecutor { it.run() }
            .setTransactionExecutor { it.run() }
            .build()
        repository = ShoppingRepository(db.shoppingDao())
        runBlocking { repository.createList("Rewe") }
    }

    @After
    fun tearDown() {
        db.close()
    }

    private fun launchApp() {
        composeRule.setContent {
            EinkaufslisteTheme(themeMode = ThemeMode.LIGHT) {
                EinkaufslisteNavHost(
                    repository = repository,
                    themeMode = ThemeMode.LIGHT,
                    onChangeThemeMode = {}
                )
            }
        }
        letFabSettle()
    }

    /** Lets the screen transition and the double tap protection of the button pass. */
    private fun letFabSettle() {
        composeRule.waitForIdle()
        composeRule.mainClock.advanceTimeBy(700)
        composeRule.waitForIdle()
    }

    private fun fabBounds(): DpRect = composeRule.onNodeWithTag("fab").getUnclippedBoundsInRoot()

    private fun setInsets(navigationBar: Dp = 24.dp, keyboard: Dp = 0.dp) {
        val insets = with(composeRule.density) {
            WindowInsetsCompat.Builder()
                .setInsets(
                    WindowInsetsCompat.Type.navigationBars(),
                    Insets.of(0, 0, 0, navigationBar.roundToPx())
                )
                .setInsets(WindowInsetsCompat.Type.ime(), Insets.of(0, 0, 0, keyboard.roundToPx()))
                .build()
        }
        composeRule.runOnUiThread {
            ViewCompat.dispatchApplyWindowInsets(composeRule.activity.findViewById(android.R.id.content), insets)
        }
        composeRule.waitForIdle()
    }

    /** Runs [action] and checks every frame of the screen transition that follows. */
    private fun assertFabStandsStillDuring(step: String, expected: DpRect, action: () -> Unit) {
        composeRule.mainClock.autoAdvance = false
        action()
        repeat(45) { frame ->
            composeRule.mainClock.advanceTimeByFrame()
            assertEquals("$step, frame $frame", expected, fabBounds())
        }
        composeRule.mainClock.autoAdvance = true
        composeRule.waitForIdle()
        assertEquals("$step, at rest", expected, fabBounds())
    }

    @Test
    fun fabKeepsSizeAndPositionAcrossScreensAndOnlyFollowsTheKeyboardWhileAddingItems() {
        launchApp()
        setInsets()
        val fab = composeRule.onNodeWithTag("fab")
        fab.assertTextEquals("Neue Liste").assertHasClickAction()
        val resting = fabBounds()

        // The keyboard of a dialog leaves the button alone
        setInsets(keyboard = 300.dp)
        assertEquals(resting, fabBounds())
        setInsets()

        assertFabStandsStillDuring("overview to list", resting) {
            composeRule.onNodeWithText("Rewe").performClick()
        }
        fab.assertTextEquals("Hinzufügen")

        assertFabStandsStillDuring("list to add items", resting) { fab.performClick() }
        fab.assertTextEquals("Fertig")

        // While adding items, the button sits on top of the keyboard at every height of its animation
        val screenBottom = resting.bottom + 20.dp + 48.dp
        listOf(40.dp, 150.dp, 300.dp).forEach { keyboard ->
            setInsets(keyboard = keyboard)
            val bounds = fabBounds()
            val expectedBottom = minOf(resting.bottom, screenBottom - keyboard - 20.dp)
            assertTrue(
                "Keyboard $keyboard: button bottom ${bounds.bottom} must be $expectedBottom",
                abs((bounds.bottom - expectedBottom).value) <= 0.5f
            )
            assertEquals(resting.width.value, bounds.width.value, 0.01f)
            assertEquals(resting.height.value, bounds.height.value, 0.01f)
        }

        // Leaving with an open keyboard: the button comes down together with it and then stays put
        fab.performClick()
        letFabSettle()
        fab.assertTextEquals("Hinzufügen")
        setInsets(keyboard = 150.dp)
        assertTrue(fabBounds().bottom < resting.bottom)
        setInsets()
        assertEquals(resting, fabBounds())
        setInsets(keyboard = 300.dp)
        assertEquals(resting, fabBounds())
        setInsets()

        assertFabStandsStillDuring("list to overview", resting) {
            composeRule.onNodeWithContentDescription("Zurück").performClick()
        }
        fab.assertTextEquals("Neue Liste")

        // Screens without an action have no button
        composeRule.onNodeWithContentDescription("Einstellungen").performClick()
        composeRule.waitForIdle()
        fab.assertDoesNotExist()
    }

    @Test
    fun doubleTapDoesNotTriggerTheActionOfTheNextScreen() {
        launchApp()
        composeRule.onNodeWithText("Rewe").performClick()
        letFabSettle()

        val fab = composeRule.onNodeWithTag("fab")
        composeRule.mainClock.autoAdvance = false
        fab.performClick()
        composeRule.mainClock.advanceTimeBy(100)
        fab.assertTextEquals("Fertig")
        fab.performClick()
        composeRule.mainClock.autoAdvance = true
        letFabSettle()
        fab.assertTextEquals("Fertig")
    }
}
