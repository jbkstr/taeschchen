# Codebase Map – Täschchen

Compact navigation index for agents and developers. **Read this file before opening large source files**, then load only the specific line ranges (`Lstart-Lend`) or symbols needed for the task.

- **Main Kotlin package root**: `app/src/main/java/com/jbkstr/einkaufsliste/`
- **Test Kotlin package root**: `app/src/test/java/com/jbkstr/einkaufsliste/`
- **Refresh generated index**: `./scripts/update-codebase-map.py` (verified automatically by `./scripts/verify.sh --strict`)

---

## Architecture & Data Flow

```text
EinkaufslisteApp (DI container: AppDatabase, ShoppingRepository, ThemePreferences)
  └─ MainActivity (edge-to-edge window background, theme observer, EinkaufslisteNavHost)
       ├─ ListsOverviewScreen   (lists overview, progress cards, create/rename/delete)
       ├─ ListDetailScreen      (items list, price bar, swipe, drag&drop, edit bottom sheet)
       ├─ AddItemsScreen        (quick add + Frequent / Recent catalog tabs & steppers)
       ├─ SettingsScreen        (theme mode selector, saved lists entry, JSON backup export/import)
       ├─ SavedListsScreen      (manage & apply reusable saved shopping list templates)
       └─ AboutScreen           (app info, Privacy Policy & Terms links)
            │
            ▼
       ShoppingRepository ──► ShoppingDao ──► AppDatabase (Room SQLite, Entities)
            ├── PriceCalculator (totals, discounts, negative prices, kg formatting)
            ├── PositionLearner (global aisle order learning after drag & drop)
            └── BackupSerializer (JSON export/import & validation)
```

---

## Quick Task Routing

| Area / Task | Production Files | Tests |
|---|---|---|
| Navigation, routes, screen transitions & dark window setup | `MainActivity.kt`, `app/src/main/res/values/themes.xml`, `app/src/main/res/values-night/themes.xml` | `ui/LayoutIntegrityTest.kt` |
| Lists overview (cards, create/rename/delete dialogs) | `ui/overview/ListsOverviewScreen.kt`, `data/repository/ShoppingRepository.kt` | `ui/LayoutIntegrityTest.kt` |
| Shopping list detail (items, price bar, swipe, drag & drop, edit sheet) | `ui/detail/ListDetailScreen.kt`, `data/local/PriceCalculator.kt`, `data/local/PositionLearner.kt` | `ui/LayoutIntegrityTest.kt`, `data/local/PriceCalculatorTest.kt` |
| Add items & catalog history (*Häufig* / *Aktuell*, steppers, edit dialog) | `ui/catalog/AddItemsScreen.kt`, `data/repository/ShoppingRepository.kt` | `data/repository/ShoppingRepositoryIntegrityTest.kt` |
| Price, discount, negative deposit & kg math / formatting | `data/local/PriceCalculator.kt` | `data/local/PriceCalculatorTest.kt` |
| Self-learning supermarket aisle order | `data/local/PositionLearner.kt`, `data/repository/ShoppingRepository.kt`, `data/local/ShoppingDao.kt` | `data/local/PositionLearnerTest.kt`, `data/repository/ShoppingRepositoryIntegrityTest.kt` |
| Database schema, entities, SQL queries & Room migrations | `data/local/Entities.kt`, `data/local/AppDatabase.kt`, `data/local/ShoppingDao.kt` | `data/repository/ShoppingRepositoryIntegrityTest.kt` |
| Backup JSON export / import & merge/replace modes | `data/backup/BackupSerializer.kt`, `data/repository/ShoppingRepository.kt`, `ui/settings/SettingsScreen.kt` | `data/backup/BackupSerializerTest.kt`, `data/repository/ShoppingRepositoryIntegrityTest.kt` |
| Theme palette (*Moss & Terracotta*), shapes, typography, shared components & Liquid Glass | `ui/theme/Theme.kt`, `ui/theme/Shapes.kt`, `ui/theme/Type.kt`, `ui/theme/Components.kt`, `ui/theme/LiquidGlass.kt`, `data/preferences/ThemePreferences.kt` | `ui/theme/ThemeContrastTest.kt` |
| Settings screen (theme switcher, saved lists entry & backup UI) | `ui/settings/SettingsScreen.kt`, `data/preferences/ThemePreferences.kt` | `ui/LayoutIntegrityTest.kt` |
| Saved lists / reusable templates (create, edit, apply to lists, backups) | `ui/settings/SavedListsScreen.kt`, `data/repository/ShoppingRepository.kt`, `data/backup/BackupSerializer.kt` | `ui/LayoutIntegrityTest.kt`, `data/repository/ShoppingRepositoryIntegrityTest.kt`, `data/backup/BackupSerializerTest.kt` |
| About screen & legal links | `ui/about/AboutScreen.kt`, `PRIVACY.md`, `TERMS.md` | `scripts/verify.sh` |

---

## Key Config, Resources & Tooling

- `app/build.gradle.kts` — `applicationId` (`com.jbkstr.einkaufsliste`), `versionCode`/`versionName`, dependencies, Compose & Lint setup.
- `gradle/libs.versions.toml` — Version catalog for all Gradle dependencies.
- `app/lint.xml` — Android Lint rules (`abortOnError = true`).
- `app/src/main/AndroidManifest.xml` — Offline-only manifest (no `INTERNET` or tracking permissions).
- `app/src/main/res/values/strings.xml` — German app name (`Täschchen`).
- `app/src/main/res/values/themes.xml`, `app/src/main/res/values-night/themes.xml` — Light & dark window background colors.
- `scripts/verify.sh` — Static integrity, privacy, design guardrail, map sync, and Gradle/Lint checks.
- `scripts/update-codebase-map.py` — Regenerates or verifies the symbol index below.
- `.github/workflows/android-build.yml` — CI workflow (`verify.sh --strict`, unit/layout/contrast tests, Lint, Debug APK).

---

## Symbol & Line Index

<!-- BEGIN GENERATED INDEX -->
<!-- Auto-generated by ./scripts/update-codebase-map.py — do not edit manually. -->

### Production Code (`app/src/main/java/com/jbkstr/einkaufsliste/`)

- **`EinkaufslisteApp.kt`** (13 lines): `EinkaufslisteApp` (L8-13)
- **`MainActivity.kt`** (262 lines): `MainActivity` (L52-105), `@Composable EinkaufslisteNavHost` (L110-262)
  - Members: `onCreate` (L54-104)
- **`data/backup/BackupSerializer.kt`** (376 lines): `BackupImportMode` (L13-16), `BackupListEntry` (L18-21), `BackupSavedListEntry` (L23-26), `BackupData` (L28-39), `BackupFormatException` (L41), `BackupSerializer` (L48-376)
  - Members: `toJson` (L53-135), `fromJson` (L137-358)
- **`data/local/AppDatabase.kt`** (105 lines): `AppDatabase` (L21-105)
  - Members: `shoppingDao` (L23), `MIGRATION_1_2` (L29-41), `MIGRATION_2_3` (L43-55), `MIGRATION_3_4` (L57-90), `getInstance` (L92-103)
- **`data/local/Entities.kt`** (115 lines): `ShoppingListEntity` (L11-17), `ShoppingItemEntity` (L31-44), `CatalogItemEntity` (L50-62), `SavedListEntity` (L65-70), `SavedListItemEntity` (L84-97), `SavedListWithItems` (L99-106), `ShoppingListSummary` (L108-115)
- **`data/local/PositionLearner.kt`** (182 lines): `ReorderResult` (L3-7), `PositionLearner` (L24-182)
  - Members: `computeAfterDrag` (L32-92)
- **`data/local/PriceCalculator.kt`** (105 lines): `PriceSummary` (L8-12), `PriceCalculator` (L14-105)
  - Members: `calculateItemTotal` (L23-33), `calculateItemTotal` (L35-36), `calculateSummary` (L38-59), `roundToCents` (L61-64), `formatEuro` (L66-70), `formatQuantity` (L72-79), `formatAmountLabel` (L81-89), `formatDiscount` (L91-98), `parseGermanDecimal` (L100-104)
- **`data/local/ShoppingDao.kt`** (303 lines): `ShoppingDao` (L13-303)
  - Members: `observeListSummaries` (L30), `observeListById` (L33), `insertList` (L36), `renameList` (L39), `touchList` (L42), `deleteListById` (L45), `observeItemsForList` (L61), `findItemInListByNormalizedName` (L71-74), `insertItem` (L77), `updateItem` (L80), `updateItems` (L83), `deleteItem` (L86), `setItemChecked` (L89), `getItemsForListOnce` (L98), `setAllItemsChecked` (L101), `clearAllPricesInList` (L104), `deleteAllItemsInList` (L107), `observeSavedListsWithItems` (L113), `getSavedListWithItemsById` (L117), `getAllSavedLists` (L120), `getAllSavedListItems` (L123), `insertSavedList` (L126), `insertSavedListItems` (L129), `renameSavedList` (L132), `deleteSavedListById` (L135), `deleteAllSavedListItems` (L138), `deleteAllSavedLists` (L141), `saveListWithItems` (L144-153), `observeCatalogFrequent` (L163), `observeCatalogRecent` (L166), `getAllCatalogItemsWithPosition` (L169), `findCatalogByNormalizedName` (L172), `upsertCatalogItem` (L175), `updateCatalogItem` (L178), `updateCatalogItems` (L181), `deleteCatalogItem` (L184), `getAllLists` (L189), `getAllItems` (L192), `getAllCatalogItems` (L195), `insertItems` (L198), `upsertCatalogItems` (L201), `deleteAllItems` (L204), `deleteAllLists` (L207), `deleteAllCatalogItems` (L210), `replaceAllFromBackup` (L213-241), `mergeFromBackup` (L244-302)
- **`data/preferences/ThemePreferences.kt`** (35 lines): `ThemeMode` (L10-14), `ThemePreferences` (L18-35)
  - Members: `setThemeMode` (L30-34)
- **`data/repository/ShoppingRepository.kt`** (626 lines): `ShoppingRepository` (L21-626)
  - Members: `observeListSummaries` (L23), `observeListById` (L25), `observeItemsForList` (L27), `observeCatalogFrequent` (L29), `observeCatalogRecent` (L31), `observeSavedListsWithItems` (L33), `createList` (L35-40), `renameList` (L42-46), `deleteList` (L48-50), `addOrIncrementItemInList` (L57-123), `decrementItemInList` (L129-143), `persistReorderedUncheckedItems` (L149-194), `toggleItemChecked` (L205-209), `setItemChecked` (L211-222), `updateItem` (L224-241), `deleteItem` (L243-246), `restoreItem` (L248-251), `setAllItemsChecked` (L257-276), `restoreItemsCheckedState` (L281-294), `clearAllPricesInList` (L300-306), `restoreItemPrices` (L311-321), `deleteAllItemsInList` (L327-333), `restoreItems` (L335-339), `saveListSnapshot` (L347-370), `renameSavedList` (L372-376), `deleteSavedList` (L378-380), `createShoppingListFromSaved` (L387-425), `updateCatalogItem` (L427-460), `deleteCatalogItem` (L462-464), `exportBackup` (L468-496), `exportBackupJson` (L498), `importBackup` (L500-507), `importBackupJson` (L509-513), `normalizeName` (L623-624)
- **`ui/about/AboutScreen.kt`** (558 lines): `@Composable AboutScreen` (L114-289), `@Composable ExternalLinkRow` (L292-349), `@Composable LicensesBottomSheet` (L353-523), `@Composable LicenseEntryRow` (L526-558)
- **`ui/catalog/AddItemsScreen.kt`** (768 lines): `@Composable AddItemsScreen` (L104-365), `@Composable SearchCard` (L374-448), `@Composable CatalogItemRow` (L451-637), `@Composable EditCatalogItemBottomSheet` (L641-768)
- **`ui/detail/ListDetailScreen.kt`** (1495 lines): `@Composable ListDetailScreen` (L144-740), `@Composable KeepScrollPositionOnCheck` (L749-764), `Modifier` (L772-802), `@Composable PriceSummaryBar` (L805-848), `@Composable PriceSummaryColumn` (L851-888), `@Composable SwipeableShoppingItemRow` (L895-1036), `@Composable ShoppingItemRowContent` (L1042-1206), `@Composable EditItemBottomSheet` (L1210-1422), `@Composable SaveListDialog` (L1425-1495)
- **`ui/overview/ListsOverviewScreen.kt`** (550 lines): `@Composable ListsOverviewScreen` (L76-226), `@Composable ShoppingListCard` (L229-360), `@Composable EmptyListsState` (L363-398), `@Composable CreateListDialog` (L401-495), `@Composable RenameListDialog` (L498-550)
- **`ui/settings/SavedListsScreen.kt`** (684 lines): `@Composable SavedListsScreen` (L88-221), `@Composable SavedListCard` (L224-370), `@Composable SavedListPreviewBottomSheet` (L374-540), `@Composable RenameSavedListDialog` (L543-605), `@Composable EmptySavedListsState` (L608-643), `sortSavedItems` (L645-651), `calculateSavedListTotal` (L653-666), `formatSavedDateShort` (L668-675), `formatSavedDateDetailed` (L677-684)
- **`ui/settings/SettingsScreen.kt`** (715 lines): `@Composable SettingsScreen` (L79-354), `@Composable ImportBackupDialog` (L357-428), `@Composable ImportModeOption` (L431-491), `@Composable NavigationActionRow` (L494-549), `@Composable BackupActionRow` (L552-600), `@Composable ThemeOptionRow` (L603-683), `formatCountsShort` (L685-699), `formatCountsDetailed` (L701-715)
- **`ui/theme/Components.kt`** (754 lines): `@Composable TaeschchenDropdownMenu` (L67-90), `@Composable TaeschchenModalBottomSheet` (L97-117), `@Composable TaeschchenFieldLabel` (L124-143), `@Composable TaeschchenTonalTextField` (L150-220), `@Composable TaeschchenTonalTextField` (L227-297), `@Composable TonalFieldContainer` (L300-355), `@Composable TaeschchenSignTogglePill` (L362-398), `@Composable TaeschchenQuantityStepperField` (L406-541), `@Composable TaeschchenInnerStepperButton` (L544-564), `@Composable TaeschchenFieldUnitSuffix` (L570-581), `@Composable TaeschchenUnitModeToggle` (L588-624), `@Composable UnitModeSegmentItem` (L627-658), `@Composable TaeschchenSummaryCard` (L664-692), `@Composable TaeschchenPrimaryButton` (L698-717), `@Composable TaeschchenSecondaryButton` (L723-754)
- **`ui/theme/LiquidGlass.kt`** (236 lines): `@Composable LiquidGlassSurface` (L47-118), `FabAction` (L121-125), `@Composable liquidGlassFabHeight` (L132-135), `@Composable LiquidGlassFab` (L144-221), `@Composable Modifier` (L225-236)
- **`ui/theme/PersistentFab.kt`** (111 lines): `@Composable PersistentFab` (L45-100), `@Composable PersistentFabSpace` (L104-111)
- **`ui/theme/Shapes.kt`** (63 lines): `AppShapes` (L18-39), `AppDimens` (L45-52), `EinkaufslisteShapes` (L57-63)
- **`ui/theme/Theme.kt`** (135 lines): `MossClayLightColors` (L18-46), `MossClayDarkColors` (L48-76), `SemanticColors` (L78-84), `LocalSemanticColors` (L86-94), `@Composable EinkaufslisteTheme` (L97-135)
- **`ui/theme/Type.kt`** (202 lines): `Geologica` (L23-28), `GeologicaFeatureSettings` (L35-44), `EinkaufslisteTypography` (L51-202)

### Automated Tests (`app/src/test/java/com/jbkstr/einkaufsliste/`)

- **`data/backup/BackupSerializerTest.kt`** (295 lines, 4 tests): `BackupSerializerTest` (L24-295)
- **`data/local/PositionLearnerTest.kt`** (160 lines, 7 tests): `PositionLearnerTest` (L9-160)
- **`data/local/PriceCalculatorTest.kt`** (67 lines, 6 tests): `PriceCalculatorTest` (L7-67)
- **`data/repository/ShoppingRepositoryIntegrityTest.kt`** (436 lines, 10 tests): `ShoppingRepositoryIntegrityTest` (L29-436)
- **`ui/LayoutIntegrityTest.kt`** (809 lines, 19 tests): `LayoutIntegrityTest` (L60-809)
- **`ui/PersistentFabTest.kt`** (194 lines, 2 tests): `PersistentFabTest` (L42-194)
- **`ui/SwipedRowShapeTest.kt`** (149 lines, 1 tests): `SwipedRowShapeTest` (L42-149)
- **`ui/theme/ThemeContrastTest.kt`** (120 lines, 3 tests): `ThemeContrastTest` (L17-120)

<!-- END GENERATED INDEX -->
