package com.jbkstr.einkaufsliste.ui

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.semantics.SemanticsActions
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertIsFocused
import androidx.compose.ui.test.assertIsSelected
import androidx.compose.ui.test.click
import androidx.compose.ui.test.getUnclippedBoundsInRoot
import androidx.compose.ui.test.hasScrollToIndexAction
import androidx.compose.ui.test.hasSetTextAction
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.onRoot
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performImeAction
import androidx.compose.ui.test.performScrollToIndex
import androidx.compose.ui.test.performSemanticsAction
import androidx.compose.ui.test.performTextInput
import androidx.compose.ui.test.performTouchInput
import androidx.compose.ui.test.swipeLeft
import androidx.compose.ui.test.swipeRight
import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import com.jbkstr.einkaufsliste.data.local.AppDatabase
import com.jbkstr.einkaufsliste.data.local.PriceCalculator
import com.jbkstr.einkaufsliste.data.preferences.ThemeMode
import com.jbkstr.einkaufsliste.data.repository.ShoppingRepository
import com.jbkstr.einkaufsliste.ui.about.AboutScreen
import com.jbkstr.einkaufsliste.ui.catalog.AddItemsScreen
import com.jbkstr.einkaufsliste.ui.detail.ListDetailScreen
import com.jbkstr.einkaufsliste.ui.overview.ListsOverviewScreen
import com.jbkstr.einkaufsliste.ui.settings.SavedListsScreen
import com.jbkstr.einkaufsliste.ui.settings.SettingsScreen
import com.jbkstr.einkaufsliste.ui.theme.EinkaufslisteTheme
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import java.util.concurrent.ConcurrentLinkedQueue
import kotlin.math.abs
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

/**
 * Automated Compose layout and UI integrity tests for all core screens in Täschchen.
 */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34], qualifiers = "w411dp-h891dp-xxhdpi")
class LayoutIntegrityTest {

    @get:Rule
    val composeRule = createComposeRule()

    private lateinit var db: AppDatabase
    private lateinit var repository: ShoppingRepository

    // Lets a test keep database writes pending, like a device where they take longer than an animation
    @Volatile
    private var holdTransactions = false
    private val heldTransactions = ConcurrentLinkedQueue<Runnable>()

    private fun releaseTransactions() {
        holdTransactions = false
        while (true) (heldTransactions.poll() ?: break).run()
    }

    @Before
    fun setup() {
        db = Room.inMemoryDatabaseBuilder(
            ApplicationProvider.getApplicationContext(),
            AppDatabase::class.java
        )
            .allowMainThreadQueries()
            .setQueryExecutor { it.run() }
            .setTransactionExecutor { if (holdTransactions) heldTransactions += it else it.run() }
            .build()
        repository = ShoppingRepository(db.shoppingDao())
    }

    @After
    fun tearDown() {
        db.close()
    }

    @Test
    fun overviewScreenHasNoBloatAndRendersCoreActions() {
        runBlocking {
            val id = repository.createList("Wocheneinkauf")
            repository.addOrIncrementItemInList(id, "Bananen")
            repository.addOrIncrementItemInList(id, "Hafermilch")
            val first = repository.observeItemsForList(id).first().first()
            repository.setItemChecked(first, true)
        }

        composeRule.setContent {
            EinkaufslisteTheme(themeMode = ThemeMode.DARK) {
                ListsOverviewScreen(
                    repository = repository,
                    showCreateDialog = false,
                    onDismissCreateDialog = {},
                    onOpenList = {},
                    onOpenSettings = {},
                    onOpenAbout = {}
                )
            }
        }

        composeRule.waitForIdle()
        composeRule.onNodeWithText("Listen").assertIsDisplayed()
        composeRule.onNodeWithText("Wocheneinkauf").assertIsDisplayed()
        composeRule.onNodeWithText("1/2").assertIsDisplayed()
        composeRule.onNodeWithContentDescription("Über Täschchen").assertIsDisplayed()
        composeRule.onNodeWithContentDescription("Einstellungen").assertIsDisplayed()

        // Anti-bloat: no flyers, assistant, or profile tabs
        composeRule.onNodeWithText("Prospekte").assertDoesNotExist()
        composeRule.onNodeWithText("Assistent").assertDoesNotExist()
        composeRule.onNodeWithText("Profil").assertDoesNotExist()
    }

    @Test
    fun listDetailScreenShowsPriceSummaryAndWeightToggleInEditSheet() {
        val listId = runBlocking {
            val id = repository.createList("Kaufland")
            repository.addOrIncrementItemInList(
                listId = id,
                name = "Bananen",
                unitPrice = 2.00,
                discountPercent = 20.0,
                isByWeight = false
            )
            repository.addOrIncrementItemInList(
                listId = id,
                name = "Flaschenpfand",
                unitPrice = -1.00,
                discountPercent = 0.0,
                isByWeight = false
            )
            id
        }

        composeRule.setContent {
            EinkaufslisteTheme(themeMode = ThemeMode.DARK) {
                ListDetailScreen(
                    listId = listId,
                    repository = repository,
                    onBack = {}
                )
            }
        }

        composeRule.waitForIdle()
        // Permanently visible price summary
        composeRule.onNodeWithText("Nicht markiert").assertIsDisplayed()
        composeRule.onNodeWithText("Markiert").assertIsDisplayed()
        composeRule.onNodeWithText("Gesamt").assertIsDisplayed()

        // Items + discount + negative deposit price
        composeRule.onNodeWithText("Bananen").assertIsDisplayed()
        composeRule.onNodeWithText("Rabatt -20%").assertIsDisplayed()
        composeRule.onNodeWithText("Flaschenpfand").assertIsDisplayed()

        // Open edit sheet and verify unit price auto-focus & count -> kg toggle behavior
        composeRule.onNodeWithText("Bananen").performClick()
        composeRule.mainClock.advanceTimeBy(250)
        composeRule.waitForIdle()

        composeRule.onNodeWithText("Einzelpreis (€)").assertIsDisplayed()
        composeRule.onNodeWithText("2,00").assertIsDisplayed()
        composeRule.onNodeWithContentDescription("Weniger").assertIsDisplayed()
        composeRule.onNodeWithContentDescription("Mehr").assertIsDisplayed()
        // No discount presets present
        composeRule.onNodeWithText("Kein Rabatt").assertDoesNotExist()

        // Switch to kg: price label updates and -/+ steppers disappear
        composeRule.onNodeWithText("kg").performSemanticsAction(SemanticsActions.OnClick)
        composeRule.waitForIdle()

        composeRule.onNodeWithText("KG-Preis (€/kg)").assertIsDisplayed()
        composeRule.onNodeWithText("Gewicht (kg)").assertIsDisplayed()
        composeRule.onNodeWithContentDescription("Weniger").assertDoesNotExist()
        composeRule.onNodeWithContentDescription("Mehr").assertDoesNotExist()
    }

    @Test
    fun listDetailScreenOptionsMenuExposesAllBulkAndSaveActions() {
        val listId = runBlocking {
            val id = repository.createList("Rewe")
            repository.addOrIncrementItemInList(id, "Bananen", unitPrice = 1.99)
            repository.addOrIncrementItemInList(id, "Hafermilch", unitPrice = 1.49)
            val first = repository.observeItemsForList(id).first().first()
            repository.setItemChecked(first, true)
            id
        }

        composeRule.setContent {
            EinkaufslisteTheme(themeMode = ThemeMode.DARK) {
                ListDetailScreen(
                    listId = listId,
                    repository = repository,
                    onBack = {}
                )
            }
        }

        composeRule.waitForIdle()
        composeRule.onNodeWithContentDescription("Listen-Optionen").assertIsDisplayed()
        composeRule.onNodeWithContentDescription("Listen-Optionen").performClick()
        composeRule.waitForIdle()

        composeRule.onNodeWithText("Alle Artikel markieren").assertIsDisplayed()
        composeRule.onNodeWithText("Alle Haken entfernen").assertIsDisplayed()
        composeRule.onNodeWithText("Liste speichern").assertIsDisplayed()
        composeRule.onNodeWithText("Alle Preise löschen").assertIsDisplayed()
        composeRule.onNodeWithText("Alle Artikel löschen").assertIsDisplayed()
    }

    @Test
    fun listDetailScreenChecksAndUnchecksItemsWithoutDuplicateKeyCrash() {
        val listId = runBlocking {
            val id = repository.createList("Rewe")
            repository.addOrIncrementItemInList(id, "Bananen", unitPrice = 1.99)
            repository.addOrIncrementItemInList(id, "Hafermilch", unitPrice = 1.49)
            id
        }

        composeRule.setContent {
            EinkaufslisteTheme(themeMode = ThemeMode.DARK) {
                ListDetailScreen(
                    listId = listId,
                    repository = repository,
                    onBack = {}
                )
            }
        }

        composeRule.waitForIdle()

        // Checking off an item moves it from unchecked to checked section without duplicate LazyColumn keys
        composeRule.onNodeWithContentDescription("Bananen in den Einkaufswagen").performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithContentDescription("Bananen aus Einkaufswagen entfernen").assertIsDisplayed()

        // Checking off the remaining unchecked item also succeeds
        composeRule.onNodeWithContentDescription("Hafermilch in den Einkaufswagen").performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithContentDescription("Hafermilch aus Einkaufswagen entfernen").assertIsDisplayed()

        // Unchecking moves the item back cleanly
        composeRule.onNodeWithContentDescription("Bananen aus Einkaufswagen entfernen").performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithContentDescription("Bananen in den Einkaufswagen").assertIsDisplayed()
    }

    @Test
    fun undoAfterSwipeDeleteBringsRowBackIntoView() {
        assertUndoAfterSwipeDeleteRestoresRow(checked = false, slowDatabase = true)
    }

    @Test
    fun undoAfterSwipeDeleteBringsCheckedRowBackIntoView() {
        assertUndoAfterSwipeDeleteRestoresRow(checked = true, slowDatabase = true)
    }

    @Test
    fun undoAfterDraggingRowToTheEdgeBringsItBackIntoView() {
        assertUndoAfterSwipeDeleteRestoresRow(checked = false, slowDatabase = false)
    }

    /**
     * Deletes "Bananen" by swipe, taps undo, and expects the row at its original position, twice in a row.
     *
     * The row only counts as dismissed once it has fully reached the edge. That happens when the swipe
     * animation finishes before the database write does ([slowDatabase], which can happen on a device),
     * or when the finger drags the row all the way.
     */
    private fun assertUndoAfterSwipeDeleteRestoresRow(checked: Boolean, slowDatabase: Boolean) {
        val listId = runBlocking {
            val id = repository.createList("Rewe")
            repository.addOrIncrementItemInList(id, "Bananen", unitPrice = 1.99)
            repository.addOrIncrementItemInList(id, "Hafermilch", unitPrice = 1.49)
            if (checked) {
                val bananas = repository.observeItemsForList(id).first().first { it.name == "Bananen" }
                repository.setItemChecked(bananas, true)
            }
            id
        }

        composeRule.setContent {
            EinkaufslisteTheme(themeMode = ThemeMode.DARK) {
                ListDetailScreen(
                    listId = listId,
                    repository = repository,
                    onBack = {}
                )
            }
        }

        composeRule.waitForIdle()
        val originalBounds = composeRule.onNodeWithText("Bananen").getUnclippedBoundsInRoot()

        // The second round proves that the restored row can be swiped and undone again
        repeat(2) {
            holdTransactions = slowDatabase
            composeRule.onNodeWithText("Bananen").performTouchInput {
                swipeLeft(startX = centerX, endX = centerX - if (slowDatabase) 600f else 2000f)
            }
            composeRule.waitForIdle()
            releaseTransactions()
            composeRule.waitForIdle()
            composeRule.onNodeWithText("Bananen").assertDoesNotExist()
            composeRule.onNodeWithText("„Bananen“ gelöscht").assertIsDisplayed()

            composeRule.onNodeWithText("Rückgängig").performClick()
            composeRule.waitForIdle()

            composeRule.onNodeWithText("Bananen").assertIsDisplayed()
            assertEquals(
                originalBounds,
                composeRule.onNodeWithText("Bananen").getUnclippedBoundsInRoot()
            )
        }
    }

    @Test
    fun swipingRowIntoCartCountsOnePurchase() {
        assertSwipesIntoCartAndBackCountOnce(dragDistance = 700f)
    }

    @Test
    fun draggingRowToTheRightEdgeCountsOnePurchase() {
        assertSwipesIntoCartAndBackCountOnce(dragDistance = 2000f)
    }

    /** Swipes "Bananen" into the cart, undoes it, swipes it in again and back out, checking the count each time. */
    private fun assertSwipesIntoCartAndBackCountOnce(dragDistance: Float) {
        val listId = runBlocking {
            val id = repository.createList("Rewe")
            repository.addOrIncrementItemInList(id, "Bananen", unitPrice = 1.99)
            repository.addOrIncrementItemInList(id, "Hafermilch", unitPrice = 1.49)
            id
        }

        composeRule.setContent {
            EinkaufslisteTheme(themeMode = ThemeMode.DARK) {
                ListDetailScreen(
                    listId = listId,
                    repository = repository,
                    onBack = {}
                )
            }
        }
        composeRule.waitForIdle()

        fun swipeRow() {
            composeRule.onNodeWithText("Bananen").performTouchInput {
                swipeRight(startX = centerX, endX = centerX + dragDistance)
            }
            composeRule.waitForIdle()
        }

        fun assertState(step: String, checked: Boolean, purchases: Int) = runBlocking {
            val item = repository.observeItemsForList(listId).first().first { it.name == "Bananen" }
            val catalogItem = db.shoppingDao().getAllCatalogItems().first { it.name == "Bananen" }
            assertEquals("$step: checked", checked, item.isChecked)
            assertEquals("$step: purchases", purchases, catalogItem.purchaseCount)
        }

        swipeRow()
        assertState("into cart", checked = true, purchases = 1)

        composeRule.onNodeWithText("Rückgängig").performClick()
        composeRule.waitForIdle()
        assertState("undo", checked = false, purchases = 0)

        swipeRow()
        assertState("into cart again", checked = true, purchases = 1)

        swipeRow()
        assertState("out of cart", checked = false, purchases = 0)
    }

    @Test
    fun swipeActionTileFillsOnlyTheUncoveredSpaceNextToTheRow() {
        val listId = runBlocking {
            val id = repository.createList("Rewe")
            repository.addOrIncrementItemInList(id, "Bananen", unitPrice = 1.99)
            id
        }
        composeRule.setContent {
            EinkaufslisteTheme(themeMode = ThemeMode.LIGHT) {
                ListDetailScreen(listId = listId, repository = repository, onBack = {})
            }
        }
        composeRule.waitForIdle()

        val gap = 8f
        val screenWidth = composeRule.onRoot().getUnclippedBoundsInRoot().right.value
        fun nameLeft() = composeRule.onNodeWithText("Bananen", useUnmergedTree = true)
            .getUnclippedBoundsInRoot().left.value
        val restingLeft = nameLeft()
        composeRule.onNodeWithTag("swipe_action_tile").assertDoesNotExist()

        listOf(400f to "In den Wagen", -400f to "Löschen").forEach { (distance, label) ->
            composeRule.onNodeWithText("Bananen").performTouchInput {
                down(center)
                repeat(10) { moveBy(Offset(distance / 10, 0f)) }
            }
            composeRule.waitForIdle()

            val offset = nameLeft() - restingLeft
            val tile = composeRule.onNodeWithTag("swipe_action_tile", useUnmergedTree = true)
                .getUnclippedBoundsInRoot()
            composeRule.onNodeWithText(label, useUnmergedTree = true).assertIsDisplayed()
            if (distance > 0) {
                assertEquals("$label: gap to the screen edge", gap, tile.left.value, 1f)
                assertEquals("$label: gap to the row", offset - gap, tile.right.value, 1f)
            } else {
                assertEquals("$label: gap to the screen edge", screenWidth - gap, tile.right.value, 1f)
                assertEquals("$label: gap to the row", screenWidth + offset + gap, tile.left.value, 1f)
            }

            // Moving back before letting go triggers nothing and leaves no trace of the tile
            composeRule.onNodeWithText("Bananen").performTouchInput {
                repeat(10) { moveBy(Offset(-distance / 10, 0f)) }
                advanceEventTime(500)
                up()
            }
            composeRule.waitForIdle()
            assertEquals(restingLeft, nameLeft(), 0.5f)
            composeRule.onNodeWithTag("swipe_action_tile").assertDoesNotExist()
        }
        composeRule.onNodeWithContentDescription("Bananen in den Einkaufswagen", useUnmergedTree = true).assertExists()
    }

    @Test
    fun rowsScrollBehindFloatingPriceSummaryWithoutReceivingItsTouches() {
        val listId = runBlocking {
            val id = repository.createList("Rewe")
            repeat(30) { repository.addOrIncrementItemInList(id, "Artikel $it", unitPrice = 1.0) }
            id
        }

        composeRule.setContent {
            EinkaufslisteTheme(themeMode = ThemeMode.LIGHT) {
                ListDetailScreen(
                    listId = listId,
                    repository = repository,
                    onBack = {}
                )
            }
        }
        composeRule.waitForIdle()

        val summaryBefore = composeRule.onNodeWithText("Gesamt").getUnclippedBoundsInRoot()
        val firstRow = composeRule.onNodeWithText("Artikel 0").getUnclippedBoundsInRoot()
        assertTrue("First row must start below the price summary", firstRow.top > summaryBefore.bottom)

        // Scroll until the first row sits right behind the price summary
        val distance = firstRow.top - summaryBefore.top
        composeRule.onNode(hasScrollToIndexAction()).performSemanticsAction(SemanticsActions.ScrollBy) {
            it(0f, with(composeRule.density) { distance.toPx() })
        }
        composeRule.waitForIdle()

        val summaryAfter = composeRule.onNodeWithText("Gesamt").getUnclippedBoundsInRoot()
        val scrolledRow = composeRule.onNodeWithText("Artikel 0").getUnclippedBoundsInRoot()
        assertTrue("Price summary must stay in place", summaryAfter == summaryBefore)
        assertTrue(
            "Row (${scrolledRow.top}) must scroll behind the price summary (${summaryAfter.top})",
            abs(scrolledRow.top.value - summaryAfter.top.value) <= 1f
        )

        // Tapping the price summary must not open the row hidden behind it
        composeRule.onNodeWithText("Gesamt").performTouchInput { click() }
        composeRule.mainClock.advanceTimeBy(250)
        composeRule.waitForIdle()
        composeRule.onNodeWithText("Einzelpreis (€)").assertDoesNotExist()
    }

    @Test
    fun addItemsScreenShowsOnlyFrequentAndRecentWithStepper() {
        val listId = runBlocking {
            val id = repository.createList("Lidl")
            repository.addOrIncrementItemInList(id, "Gurke", unitPrice = 0.99)
            id
        }

        composeRule.setContent {
            EinkaufslisteTheme(themeMode = ThemeMode.LIGHT) {
                AddItemsScreen(
                    listId = listId,
                    repository = repository,
                    onDone = {}
                )
            }
        }

        composeRule.mainClock.advanceTimeBy(300)
        composeRule.waitForIdle()

        composeRule.onNodeWithText("Häufig").assertIsDisplayed()
        composeRule.onNodeWithText("Aktuell").assertIsDisplayed()
        composeRule.onNodeWithText("Katalog").assertDoesNotExist()

        // Stepper visible for active item on list
        composeRule.onNodeWithText("Gurke").assertIsDisplayed()
        composeRule.onNodeWithContentDescription("Anzahl verringern").assertIsDisplayed()
        composeRule.onNodeWithContentDescription("Anzahl erhöhen").assertIsDisplayed()

        // Horizontal swipe switches between Häufig (page 0) and Aktuell (page 1)
        composeRule.onNodeWithText("Häufig").assertIsSelected()
        composeRule.onNodeWithTag("add_items_pager").performTouchInput { swipeLeft() }
        composeRule.waitForIdle()
        composeRule.onNodeWithText("Aktuell").assertIsSelected()

        composeRule.onNodeWithTag("add_items_pager").performTouchInput { swipeRight() }
        composeRule.waitForIdle()
        composeRule.onNodeWithText("Häufig").assertIsSelected()

        // Catalog options menu & unified EditCatalogItemBottomSheet
        composeRule.onNodeWithContentDescription("Artikel-Optionen").performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithText("Bearbeiten").performClick()
        composeRule.waitForIdle()

        composeRule.onNodeWithText("Artikel bearbeiten").assertIsDisplayed()
        composeRule.onNodeWithText("Letzter Preis (€)").assertIsDisplayed()
        composeRule.onNodeWithText("Standard-Rabatt (%)").assertIsDisplayed()
        composeRule.onNodeWithText("Einheit").assertIsDisplayed()

        composeRule.onNodeWithText("kg").performSemanticsAction(SemanticsActions.OnClick)
        composeRule.waitForIdle()
        composeRule.onNodeWithText("Letzter KG-Preis (€/kg)").assertIsDisplayed()
    }

    @Test
    fun addItemsHeaderMatchesListDetailHeader() {
        val listId = runBlocking { repository.createList("Lidl") }
        var showAddItems by mutableStateOf(false)

        composeRule.setContent {
            EinkaufslisteTheme(themeMode = ThemeMode.LIGHT) {
                if (showAddItems) {
                    AddItemsScreen(listId = listId, repository = repository, onDone = {})
                } else {
                    ListDetailScreen(
                        listId = listId,
                        repository = repository,
                        onBack = {}
                    )
                }
            }
        }
        composeRule.waitForIdle()
        val listBack = composeRule.onNodeWithContentDescription("Zurück").getUnclippedBoundsInRoot()
        val listTitle = composeRule.onNodeWithText("Lidl").getUnclippedBoundsInRoot()
        val priceCard = composeRule.onNodeWithTag("price_summary_card").getUnclippedBoundsInRoot()

        showAddItems = true
        composeRule.waitForIdle()
        composeRule.mainClock.advanceTimeBy(300)
        composeRule.waitForIdle()
        val addTitle = composeRule.onNodeWithText("Hinzufügen").getUnclippedBoundsInRoot()
        assertEquals(listBack, composeRule.onNodeWithContentDescription("Zurück").getUnclippedBoundsInRoot())
        assertEquals(listTitle.left, addTitle.left)
        assertEquals(listTitle.top, addTitle.top)
        assertEquals(priceCard, composeRule.onNodeWithTag("search_card").getUnclippedBoundsInRoot())

        // The input is focused right away, filters or offers a new item, and can be cleared again
        val input = composeRule.onNode(hasSetTextAction())
        composeRule.onNodeWithText("Suchen").assertIsDisplayed()
        input.assertIsFocused()
        input.performTextInput("Gurke")
        composeRule.onNodeWithText("Suchen").assertDoesNotExist()
        composeRule.onNodeWithText("„Gurke“ hinzufügen").assertIsDisplayed()
        composeRule.onNodeWithContentDescription("Leeren").performClick()
        composeRule.onNodeWithText("Suchen").assertIsDisplayed()

        input.performTextInput("Gurke")
        input.performImeAction()
        composeRule.waitForIdle()
        val names = runBlocking { repository.observeItemsForList(listId).first().map { it.name } }
        assertEquals(listOf("Gurke"), names)
    }

    @Test
    fun addingSuggestionClearsSearchButChangingQuantityKeepsIt() {
        val listId = runBlocking {
            // The other list only fills the catalog, so both items show up as suggestions
            val otherListId = repository.createList("Rewe")
            repository.addOrIncrementItemInList(otherListId, "Tomaten")
            repository.addOrIncrementItemInList(otherListId, "Gurke")
            repository.createList("Lidl")
        }
        fun quantities() = runBlocking {
            repository.observeItemsForList(listId).first().associate { it.name to it.quantity }
        }

        composeRule.setContent {
            EinkaufslisteTheme(themeMode = ThemeMode.LIGHT) {
                AddItemsScreen(listId = listId, repository = repository, onDone = {})
            }
        }
        composeRule.mainClock.advanceTimeBy(300)
        composeRule.waitForIdle()

        // Adding a suggestion that is not on the list yet clears the search and keeps the focus
        val input = composeRule.onNode(hasSetTextAction())
        input.performTextInput("Toma")
        composeRule.onNodeWithText("Gurke").assertDoesNotExist()
        composeRule.onNodeWithText("Tomaten").performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithText("Suchen").assertIsDisplayed()
        composeRule.onNodeWithText("Gurke").assertIsDisplayed()
        input.assertIsFocused()
        assertEquals(mapOf("Tomaten" to 1.0), quantities())

        // Changing the quantity of an item on the list keeps the search, via the stepper and the row
        input.performTextInput("Toma")
        composeRule.onNodeWithContentDescription("Anzahl erhöhen").performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithText("Tomaten").performClick()
        composeRule.waitForIdle()
        assertEquals(mapOf("Tomaten" to 3.0), quantities())
        composeRule.onNodeWithContentDescription("Anzahl verringern").performClick()
        composeRule.waitForIdle()
        assertEquals(mapOf("Tomaten" to 2.0), quantities())
        composeRule.onNodeWithText("Toma").assertIsDisplayed()
        composeRule.onNodeWithText("Gurke").assertDoesNotExist()
    }

    @Test
    fun settingsScreenRendersAppearanceAndBackupOptions() {
        composeRule.setContent {
            EinkaufslisteTheme(themeMode = ThemeMode.SYSTEM) {
                SettingsScreen(
                    themeMode = ThemeMode.SYSTEM,
                    repository = repository,
                    onChangeThemeMode = {},
                    onBack = {}
                )
            }
        }

        composeRule.waitForIdle()
        composeRule.onNodeWithText("Einstellungen").assertIsDisplayed()
        composeRule.onNodeWithText("Darstellung").assertIsDisplayed()
        composeRule.onNodeWithText("Systemstandard").assertIsDisplayed()
        composeRule.onNodeWithText("Hell").assertIsDisplayed()
        composeRule.onNodeWithText("Dunkel").assertIsDisplayed()
        composeRule.onNodeWithText("Gespeicherte Listen").assertIsDisplayed()
        composeRule.onNodeWithText("Datensicherung").assertIsDisplayed()
        composeRule.onNodeWithText("Sicherung erstellen").assertIsDisplayed()
        composeRule.onNodeWithText("Sicherung importieren").assertIsDisplayed()
    }

    @Test
    fun savedListsScreenRendersSavedListAndPreviewSheet() {
        runBlocking {
            val id = repository.createList("Wocheneinkauf")
            repository.addOrIncrementItemInList(id, "Bananen", unitPrice = 1.99)
            repository.addOrIncrementItemInList(id, "Hafermilch", unitPrice = 1.49)
            repository.saveListSnapshot(id, "Standard-Woche")
        }

        composeRule.setContent {
            EinkaufslisteTheme(themeMode = ThemeMode.DARK) {
                SavedListsScreen(
                    repository = repository,
                    onBack = {},
                    onOpenCreatedList = {}
                )
            }
        }

        composeRule.waitForIdle()
        composeRule.onNodeWithText("Gespeicherte Listen").assertIsDisplayed()
        composeRule.onNodeWithText("Standard-Woche").assertIsDisplayed()

        composeRule.onNodeWithText("Standard-Woche").performClick()
        composeRule.waitForIdle()

        composeRule.onNodeWithText("Bananen").assertIsDisplayed()
        composeRule.onNodeWithText("Hafermilch").assertIsDisplayed()
        composeRule.onNodeWithText("Als Einkaufsliste laden").assertIsDisplayed()
    }

    @Test
    fun aboutScreenRendersDescriptionAndLegalLinks() {
        composeRule.setContent {
            EinkaufslisteTheme(themeMode = ThemeMode.DARK) {
                AboutScreen(onBack = {})
            }
        }

        composeRule.waitForIdle()
        composeRule.onNodeWithText("Über Täschchen").assertIsDisplayed()
        composeRule.onNodeWithContentDescription("Täschchen App-Icon").assertIsDisplayed()
        composeRule.onNodeWithText("Datenschutzerklärung").assertIsDisplayed()
        composeRule.onNodeWithText("Nutzungsbedingungen").assertIsDisplayed()
        composeRule.onNodeWithText("Lizenzen").assertIsDisplayed()

        composeRule.onNodeWithText("Lizenzen").performClick()
        composeRule.mainClock.advanceTimeBy(250)
        composeRule.waitForIdle()
        composeRule.onNodeWithText("Schriftart: Geologica").assertIsDisplayed()
        composeRule.onNodeWithText("SIL OFL 1.1").assertIsDisplayed()
        composeRule.onNodeWithText("AndroidX & Jetpack Compose").assertIsDisplayed()
        composeRule.onNodeWithText("Vollständigen OFL-Lizenztext anzeigen")
            .performSemanticsAction(SemanticsActions.OnClick)
        composeRule.mainClock.advanceTimeBy(350)
        composeRule.waitForIdle()
        composeRule.onNodeWithText("Lizenztext ausblenden").assertIsDisplayed()
        composeRule.onNodeWithText("SIL OPEN FONT LICENSE Version 1.1", substring = true).assertExists()
    }

    @Test
    fun shoppingItemRowElementsShareVerticalCenter() {
        val listId = runBlocking {
            val id = repository.createList("Rewe")
            repository.addOrIncrementItemInList(id, "Hafermilch", unitPrice = 1.99)
            repository.addOrIncrementItemInList(id, "Hafermilch", unitPrice = 1.99)
            repository.addOrIncrementItemInList(id, "Brot", unitPrice = 2.50)
            id
        }

        composeRule.setContent {
            EinkaufslisteTheme(themeMode = ThemeMode.LIGHT) {
                ListDetailScreen(
                    listId = listId,
                    repository = repository,
                    onBack = {}
                )
            }
        }

        composeRule.waitForIdle()

        val expectedPrice = PriceCalculator.formatEuro(3.98)
        val checkboxBounds = composeRule
            .onNodeWithContentDescription("Hafermilch in den Einkaufswagen", useUnmergedTree = true)
            .getUnclippedBoundsInRoot()
        val nameBounds = composeRule
            .onNodeWithText("Hafermilch", useUnmergedTree = true)
            .getUnclippedBoundsInRoot()
        val amountBounds = composeRule
            .onNodeWithText("2×", useUnmergedTree = true)
            .getUnclippedBoundsInRoot()
        val priceBounds = composeRule
            .onNodeWithText(expectedPrice, useUnmergedTree = true)
            .getUnclippedBoundsInRoot()

        val checkboxCenterY = (checkboxBounds.top.value + checkboxBounds.bottom.value) / 2f
        val nameCenterY = (nameBounds.top.value + nameBounds.bottom.value) / 2f
        val amountCenterY = (amountBounds.top.value + amountBounds.bottom.value) / 2f
        val priceCenterY = (priceBounds.top.value + priceBounds.bottom.value) / 2f

        assertTrue(
            "Checkbox ($checkboxCenterY) and item name ($nameCenterY) must share the same vertical center",
            abs(checkboxCenterY - nameCenterY) <= 1f
        )
        assertTrue(
            "Checkbox ($checkboxCenterY) and amount ($amountCenterY) must share the same vertical center",
            abs(checkboxCenterY - amountCenterY) <= 1f
        )
        assertTrue(
            "Checkbox ($checkboxCenterY) and price ($priceCenterY) must share the same vertical center",
            abs(checkboxCenterY - priceCenterY) <= 1f
        )
    }

    @Test
    fun checkingItemsKeepsScrollPosition() {
        val listId = runBlocking {
            val id = repository.createList("Rewe")
            (10..39).forEach { repository.addOrIncrementItemInList(id, "Artikel $it") }
            id
        }
        composeRule.setContent {
            EinkaufslisteTheme(themeMode = ThemeMode.LIGHT) {
                ListDetailScreen(listId = listId, repository = repository, onBack = {})
            }
        }
        composeRule.waitForIdle()

        fun top(name: String) =
            composeRule.onNodeWithText(name, useUnmergedTree = true).getUnclippedBoundsInRoot().top.value
        fun tapCheckbox(name: String) = composeRule
            .onNodeWithContentDescription("$name in den Einkaufswagen", useUnmergedTree = true)
            .performSemanticsAction(SemanticsActions.OnClick)

        // At the very top: the next row takes the place of the checked one
        val firstTop = top("Artikel 10")
        tapCheckbox("Artikel 10")
        composeRule.waitForIdle()
        assertEquals(firstTop, top("Artikel 11"), 1f)

        // Undo by swipe on the first row: the row returns to its old place instead of hiding above the list
        composeRule.onNodeWithText("Artikel 11").performTouchInput { swipeRight() }
        composeRule.waitForIdle()
        assertEquals(firstTop, top("Artikel 12"), 1f)
        composeRule.onNodeWithText("Rückgängig").performClick()
        composeRule.waitForIdle()
        assertEquals(firstTop, top("Artikel 11"), 1f)

        // Scrolled into the middle: checking the topmost row must not move the rest of the list either
        composeRule.onNode(hasScrollToIndexAction()).performScrollToIndex(8)
        composeRule.waitForIdle()
        val scrolledTop = top("Artikel 19")
        val belowTop = top("Artikel 20")
        tapCheckbox("Artikel 19")
        composeRule.waitForIdle()
        assertEquals(scrolledTop, top("Artikel 20"), 1f)

        // Checking a row further down leaves the rows above it untouched
        tapCheckbox("Artikel 22")
        composeRule.waitForIdle()
        assertEquals(scrolledTop, top("Artikel 20"), 1f)
        assertEquals(belowTop, top("Artikel 21"), 1f)
    }
}
