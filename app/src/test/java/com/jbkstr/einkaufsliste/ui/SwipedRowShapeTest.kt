package com.jbkstr.einkaufsliste.ui

import android.graphics.Bitmap
import android.os.Handler
import android.os.Looper
import android.view.PixelCopy
import androidx.activity.ComponentActivity
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.test.getUnclippedBoundsInRoot
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performTouchInput
import androidx.compose.ui.unit.dp
import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import com.jbkstr.einkaufsliste.data.local.AppDatabase
import com.jbkstr.einkaufsliste.data.preferences.ThemeMode
import com.jbkstr.einkaufsliste.data.repository.ShoppingRepository
import com.jbkstr.einkaufsliste.ui.detail.ListDetailScreen
import com.jbkstr.einkaufsliste.ui.theme.EinkaufslisteTheme
import com.jbkstr.einkaufsliste.ui.theme.MossClayLightColors
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotEquals
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode
import kotlin.math.roundToInt

/** Checks real pixels of a swiped row: rounded and opaque, in front of a plain full-width action color. */
@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [34], qualifiers = "w411dp-h560dp-xxhdpi")
class SwipedRowShapeTest {

    @get:Rule
    val composeRule = createAndroidComposeRule<ComponentActivity>()

    private lateinit var db: AppDatabase
    private lateinit var repository: ShoppingRepository

    @Before
    fun setup() {
        System.setProperty(PIXEL_COPY_MODE, "hardware")
        db = Room.inMemoryDatabaseBuilder(
            ApplicationProvider.getApplicationContext(),
            AppDatabase::class.java
        )
            .allowMainThreadQueries()
            .setQueryExecutor { it.run() }
            .setTransactionExecutor { it.run() }
            .build()
        repository = ShoppingRepository(db.shoppingDao())
    }

    @After
    fun tearDown() {
        db.close()
        System.clearProperty(PIXEL_COPY_MODE)
    }

    private fun screenshot(): Bitmap {
        composeRule.waitForIdle()
        val window = composeRule.activity.window
        val bitmap = Bitmap.createBitmap(window.decorView.width, window.decorView.height, Bitmap.Config.ARGB_8888)
        composeRule.runOnUiThread {
            PixelCopy.request(window, bitmap, {}, Handler(Looper.getMainLooper()))
        }
        composeRule.waitForIdle()
        return bitmap
    }

    @Test
    fun onlyTheMovingRowIsRounded() {
        val listId = runBlocking {
            val id = repository.createList("Rewe")
            listOf("Bananen", "Hafermilch", "Eier").forEach { repository.addOrIncrementItemInList(id, it) }
            repository.setItemChecked(repository.observeItemsForList(id).first().first { it.name == "Eier" }, true)
            id
        }
        composeRule.setContent {
            EinkaufslisteTheme(themeMode = ThemeMode.LIGHT) {
                ListDetailScreen(listId = listId, repository = repository, onBack = {})
            }
        }
        composeRule.waitForIdle()

        val cart = MossClayLightColors.primaryContainer
        val delete = MossClayLightColors.errorContainer
        assertRowShape("Hafermilch", distance = 600f, actionColor = cart)
        assertRowShape("Hafermilch", distance = -600f, actionColor = delete)
        assertRowShape("Eier", distance = 600f, actionColor = cart)
    }

    private fun assertRowShape(name: String, distance: Float, actionColor: Color) {
        val row = composeRule.onNodeWithText(name)
        val bounds = with(composeRule.density) {
            row.getUnclippedBoundsInRoot().let { it.top.toPx()..it.bottom.toPx() }
        }
        val rest = screenshot()
        val middle = ((bounds.start + bounds.endInclusive) / 2).roundToInt()
        val rowColorAtRest = rest.getPixel(3, middle)

        row.performTouchInput {
            down(center)
            repeat(10) { moveBy(Offset(distance / 10, 0f)) }
        }
        val offset = with(composeRule.density) { row.getUnclippedBoundsInRoot().left.toPx() }.roundToInt()
        val swiped = screenshot()

        // Leading edge of the moving row, a few pixels inside
        val inset = with(composeRule.density) { 2.dp.roundToPx() }
        val edge = if (distance > 0) offset + inset else swiped.width + offset - 1 - inset
        val screenEdge = if (distance > 0) 0 else swiped.width - 1
        val top = bounds.start.roundToInt() + inset
        val bottom = bounds.endInclusive.roundToInt() - 1 - inset

        assertNotEquals("$name $distance: row must have moved", 0, offset)
        listOf(top, bottom).forEach { y ->
            assertEquals("$name $distance: corner at $y is cut off", actionColor.toArgb(), swiped.getPixel(edge, y))
            assertEquals(
                "$name $distance: action color fills the corner of the screen",
                actionColor.toArgb(),
                swiped.getPixel(screenEdge, y)
            )
        }
        assertEquals("$name $distance: row keeps its color", rowColorAtRest, swiped.getPixel(edge, middle))

        // Moving back before letting go restores the row exactly
        row.performTouchInput {
            repeat(10) { moveBy(Offset(-distance / 10, 0f)) }
            advanceEventTime(500)
            up()
        }
        assertEquals("$name $distance: square again at rest", true, rest.sameAs(screenshot()))
    }

    private companion object {
        const val PIXEL_COPY_MODE = "robolectric.pixelCopyRenderMode"
    }
}
