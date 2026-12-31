# AGENTS.md – Project Guidelines for “Täschchen”

This document defines the binding rules, architectural decisions, and quality checks for the Android app **Täschchen** (`https://github.com/jbkstr/taeschchen`).

> **Codebase Map (Token-Efficient Reading)**: Before reading large source files or scanning the codebase broadly, consult [CODEBASE_MAP.md](CODEBASE_MAP.md) to locate the exact files, symbols, and line ranges (`Lstart-Lend`), then read only the relevant sections. Whenever Kotlin files or top-level/member symbols change, run `./scripts/update-codebase-map.py` so the map stays in sync.

---

## 1. Language & Repository Hygiene

- **Repository files in English**: All files in the repository—including `README.md`, `AGENTS.md`, `CLAUDE.md`, `CODEBASE_MAP.md`, `PRIVACY.md`, `TERMS.md`, scripts, code comments, KDoc, XML comments, and commit messages—MUST be written in **English**.
- **App UI in German**: All user-facing UI strings inside the Android app (`strings.xml`, Compose labels, snackbars, dialogs) remain in **German** (the app is built as a personal German-language shopping list app).
- **Conversation language**: Communicate with the user in **German**.

---

## 2. Product & Design Guardrails (Anti-Bloat)

- **100% local & private**: No user accounts, no cloud sync, no sharing tab, no flyers/deals, no ads, no tracking, and no unnecessary Android permissions (especially **no** `INTERNET` permission).
- **Color scheme “Moss & Terracotta”** (`ui/theme/Theme.kt`, `ui/theme/LiquidGlass.kt`):
  - **Neutral backgrounds** without color cast: warm paper white (`#F8F7F4`) in light mode, warm stone gray (`#141413`) in dark mode.
  - **Two soft accents**: Moss green (`primary`: progress bars, checkboxes, “Markiert” total, negative prices/deposits) & Terracotta (`secondary`: Liquid Glass FABs, discount badges).
  - **No Dynamic Color** (`dynamicLightColorScheme` / `dynamicDarkColorScheme`), so the system wallpaper never overrides the custom palette.
  - **Contrast**: All key text/surface combinations MUST meet at least **WCAG AA (≥ 4.5:1)** (enforced by `ThemeContrastTest`).
- **Typography** (`ui/theme/Type.kt`):
  - Bundled **Geologica** (`app/src/main/res/font/geologica_*.ttf`, static weights `400–700` instantiated at `SHRP = 100`, `CRSV = 0`, `slnt = 0` with OpenType `ss01` and `tnum` frozen into the default `cmap`) across **all 15** Material 3 typography styles (including `titleSmall` for tab headers).
  - No system font fallbacks (`FontFamily.Default` / `FontFamily.SansSerif`).
  - Tabular figures (`tnum`) and Stylistic Set 01 (`ss01`) are enabled globally across all 15 typography styles (`fontFeatureSettings = GeologicaFeatureSettings`).
- **Unified Shape System & Shared Components** (`ui/theme/Shapes.kt`, `ui/theme/Components.kt`, `ui/theme/Theme.kt`):
  - All corner radii MUST come from `AppShapes` (`EinkaufslisteShapes` bound in `EinkaufslisteTheme`) — never instantiate ad-hoc `RoundedCornerShape(...)` in screen files (enforced by `./scripts/verify.sh --strict`):
    - `AppShapes.Inner` (`12.dp`): inner nested segments, suggestion chips, and embedded controls inside `16.dp` containers (optical concentricity: `outer - padding = inner`).
    - `AppShapes.Control` (`16.dp`): all form inputs, steppers, toggles, modal action buttons, snackbars, and compact tiles.
    - `AppShapes.Menu` (`20.dp`): all dropdown / popup menus.
    - `AppShapes.Card` (`24.dp`): all cards, price summary bar, search card, and `LiquidGlassSurface` panels.
    - `AppShapes.Modal` (`28.dp`) / `AppShapes.Sheet` (`28.dp` top): dialogs, bottom sheets, and `LiquidGlassFab`.
    - `AppShapes.Pill` (`CircleShape`): circular badges, checkboxes, and progress tracks.
  - **Shared primitives**: Always use `TaeschchenDropdownMenu` (never raw `DropdownMenu`) and `TaeschchenModalBottomSheet` (never raw `ModalBottomSheet`) outside `ui/theme/Components.kt` (enforced by `./scripts/verify.sh --strict`).
  - **Soft Tonal Form Language (Item Editors & Sheets)**: Item edit sheets (`EditItemBottomSheet`, `EditCatalogItemBottomSheet`) use soft tonal `surfaceContainerHigh` controls (`AppDimens.ControlHeight = 52.dp`, `AppShapes.Control = 16.dp`) with external labels (`TaeschchenFieldLabel`) so side-by-side controls align on the exact same baseline, integrated inner pills (`TaeschchenSignTogglePill`, `TaeschchenQuantityStepperField`, `TaeschchenUnitModeToggle`), flat tonal summary cards (`TaeschchenSummaryCard` — no `LiquidGlassSurface` shadows inside flat sheets), and balanced `TaeschchenSecondaryButton` / `TaeschchenPrimaryButton` footers.
- **Transitions & Dark Mode**:
  - Calm, slow, smooth screen transitions (~460–520 ms, `GentleEasing` in `MainActivity.kt`) without abrupt scaling.
  - Both `res/values/themes.xml` and `res/values-night/themes.xml` as well as `window.setBackgroundDrawable(...)` must set the matching background color so white edges never flash in dark mode.
- **UX Details**:
  - “Neue Liste”, “Hinzufügen”, and “Fertig” are one single floating button (`PersistentFab`, hosted above the `NavHost` in `MainActivity.kt`): always the same size and position, never moving with screen transitions; only its label cross-fades softly at the pace of the screen transitions, and the “+” shared by two labels stands still. Never add a separate FAB to a screen. Only on the Add Items screen it rises with the on-screen keyboard.
  - `+ Neue Liste`, rename dialogs, and `+ Hinzufügen` immediately focus the text input and open the keyboard.
  - The Add Items screen shares the header of the list detail screen (same back arrow position, title “Hinzufügen”); its search card (“Suchen”) matches the price summary card in style, size, and position.
  - The Add Items screen has only the **Häufig** and **Aktuell** tabs (no local-storage hint texts), with a `−` / `+` stepper per item (**0.1 kg steps** for weight-based items).
  - Swipe gestures in the shopping list (*In cart* / *Delete*) always show a short **Undo** snackbar.
  - A swipe only triggers after covering `40 %` of the row width (`SwipeTriggerFraction`); quick short flicks spring back without effect.
  - While swiped, only the moving row is rounded (`AppShapes.Control`, eased in over the first `24.dp`) and stays opaque; the action color behind it remains a plain full-width bar without rounding or gaps.
  - Checked items are visually dimmed/struck through and automatically sorted to the bottom of the **same** list.
  - Checking or unchecking items never moves the scroll position; only the affected rows change place (`KeepScrollPositionOnCheck` in `ListDetailScreen.kt`).

---

## 3. Architecture & Data Safety

- **Tech stack**: Native Android with **Kotlin**, **Jetpack Compose**, **Material 3**, **Navigation Compose**, **Room (SQLite)**, and **DataStore Preferences**. Avoid unnecessary third-party libraries.
- **Update compatibility (CRITICAL)**:
  - **Never change** `applicationId` in `app/build.gradle.kts` (`com.jbkstr.einkaufsliste`), so new APKs can be installed directly over existing installations without losing local lists.
  - Whenever Room entities change, bump the database version in `AppDatabase.kt` and add + register an explicit `Migration` (`MIGRATION_x_y`). **`fallbackToDestructiveMigration()` is forbidden.**
- **Price, discount & weight logic** (`PriceCalculator.kt`):
  - Formula: `(unit price or price per kg) × (quantity or weight in kg) × (1 − discount% / 100)`.
  - **Negative prices** (e.g., bottle deposit `-0.25 €`, vouchers) are explicitly supported and subtracted properly.
  - Price summary (*Nicht markiert*, *Markiert*, *Gesamt*) stays permanently visible in the list detail view as a floating card; rows fade out softly while scrolling behind it.
  - The edit bottom sheet has **no** discount preset chips; next to the half-width discount input sits the `Menge / kg` toggle (switching `Einzelpreis (€)` ↔ `KG-Preis (€/kg)` and hiding the `−`/`+` buttons in `kg` mode).
- **Self-learning supermarket order** (`PositionLearner.kt`, `ShoppingRepository.kt`):
  - Unchecked items can be reordered via long-press drag & drop (`SwipeToDismissBox` is locked while dragging).
  - On drop, the item immediately learns its global relative position (`preferredPosition` in `catalog_items`).
  - A drop only learns the dragged item and items without a learned position. Positions stored in a list may be outdated and MUST never overwrite newer ones in `catalog_items`.
  - Items **without** a learned position always land at the very bottom of the unchecked items (`ORDER BY isChecked ASC, hasPreferredPosition DESC, sortOrder ASC, createdAt ASC`).
- **Purchase frequency**:
  - The **Häufig** tab sorts primarily by real purchases (`purchaseCount DESC`), tracked in the background whenever an item is checked off into the cart.
  - The **Aktuell** tab records every entry and lists them chronologically (`lastUsedAt DESC, id DESC`).

---

## 4. Build, Test & Quality Workflow

Before every commit/push to `main`:

1. **Versioning**: Increment `versionCode` (+1) and `versionName` in `app/build.gradle.kts` for functional or visible app changes.
2. **Codebase map sync**: If Kotlin files, top-level declarations, or public methods changed, refresh `CODEBASE_MAP.md`:
   ```bash
   ./scripts/update-codebase-map.py
   ```
3. **Strict static integrity check**:
   ```bash
   ./scripts/verify.sh --strict
   ```
   Verifies offline permissions, forbidden dependencies, unchanged `applicationId`, Room migrations, bundled fonts & all 15 typography styles, unified `AppShapes` & shared menu/sheet components, night window theme, legal docs/links, `CODEBASE_MAP.md` freshness, code hygiene, and anti-bloat rules.
4. **Automated tests & Android Lint** (locally with `--with-gradle` or in GitHub Actions):
   ```bash
   ./scripts/verify.sh --strict --with-gradle
   ```
   Or directly via Gradle:
   ```bash
   gradle testDebugUnitTest lintDebug assembleDebug
   ```
   Covers:
   - Logic tests (`PriceCalculatorTest`, `PositionLearnerTest`)
   - WCAG contrast tests (`ThemeContrastTest`)
   - Database & repository integrity tests (`ShoppingRepositoryIntegrityTest`)
   - Compose layout tests (`LayoutIntegrityTest`)
   - Android Lint (`app/lint.xml`, `abortOnError = true`)
5. **CI verification**: After pushing to `main`, wait for the GitHub Actions workflow (`.github/workflows/android-build.yml`) and confirm that checks, tests, lint, and the APK artifact (`taeschchen-debug-apk`) all succeed.

---

## 5. Collaboration Style

- **Before larger design, theme, or concept changes**, present concise options/previews first rather than making sweeping unilateral changes.
- Prefer **small, focused changes** and always protect existing features and user data.
- Keep `PRIVACY.md` and `TERMS.md` in sync whenever privacy behavior, permissions, or external links change.
