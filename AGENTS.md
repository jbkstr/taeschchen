# AGENTS.md – Projektrichtlinien für „Täschchen“

Diese Datei definiert die verbindlichen Regeln, Architektur-Entscheidungen und Qualitätsprüfungen für die Android-App **Täschchen** (`https://github.com/jbkstr/taeschchen`).

---

## 1. Produkt- & Design-Leitplanken (Anti-Bloat)

- **100 % lokal & privat**: Keine Benutzerkonten, keine Cloud, kein Teilen-Tab, keine Prospekte/Angebote, keine Werbung, kein Tracking, keine unnötigen Android-Permissions (insbesondere **kein** `INTERNET`).
- **Sprache**: Alle UI-Texte, Fehlermeldungen, Commit-Nachrichten und Antworten an den Nutzer sind auf **Deutsch**.
- **Farbschema „Moos & Terrakotta“** (`ui/theme/Theme.kt`, `ui/theme/LiquidGlass.kt`):
  - **Neutrale Hintergründe** ohne Farbstich: warmes Papierweiß (`#F8F7F4`) im Hellmodus, warmes Steingrau (`#141413`) im Dunkelmodus.
  - **Zwei sanfte Akzente**: Moosgrün (`primary`: Fortschritt, Checkboxen, „Markiert“-Summe, negative Preise/Pfand) & Terrakotta (`secondary`: Liquid-Glass-FABs, Rabatt-Hinweis).
  - **Kein Dynamic Color** (`dynamicLightColorScheme`/`dynamicDarkColorScheme`), damit das Farbschema nicht vom System-Wallpaper überschrieben wird.
  - **Kontraste**: Alle Text-/Flächen-Kombinationen müssen mindestens **WCAG AA (≥ 4,5:1)** erfüllen (abgesichert durch `ThemeContrastTest`).
- **Typografie** (`ui/theme/Type.kt`):
  - Durchgängig fest gebundelte **Plus Jakarta Sans** (`app/src/main/res/font/plus_jakarta_sans_*.ttf`) in **allen 15** Material-3-Typografie-Stilen (inkl. `titleSmall` für Tab-Header).
  - Keine Systemfont-Fallbacks (`FontFamily.Default` / `FontFamily.SansSerif`).
  - Preise, Mengen und Zähler nutzen Tabular Figures (`fontFeatureSettings = "tnum"`).
- **Übergänge & Dunkelmodus**:
  - Ruhige, langsame und weiche Fensterübergänge (~460–520 ms, `GentleEasing` in `MainActivity.kt`) ohne abrupte Skalierung.
  - Sowohl `res/values/themes.xml` als auch `res/values-night/themes.xml` sowie `window.setBackgroundDrawable(...)` müssen den passenden Hintergrund setzen, damit im Dunkelmodus keine weißen Ränder aufblitzen.
- **UX-Details**:
  - `+ Neue Liste`, Umbenennen und `+ Hinzufügen` öffnen sofort Fokus & Tastatur.
  - Im Hinzufügen-Fenster gibt es nur die Tabs **Häufig** und **Aktuell** (ohne Speicher-Hinweistexte), mit `−` / `+` Stepper pro Artikel (bei Gewicht in **0,1-kg-Schritten**).
  - Wischgesten in der Einkaufsliste (*Im Einkaufswagen* / *Löschen*) bieten immer eine kurze **Rückgängig**-Snackbar.
  - Markierte Artikel werden abgedimmt/durchgestrichen und automatisch ans Ende **derselben** Liste sortiert.

---

## 2. Architektur & Datenschutz-Kern

- **Tech-Stack**: Nativ Android mit **Kotlin**, **Jetpack Compose**, **Material 3**, **Navigation Compose**, **Room (SQLite)** und **DataStore Preferences**. Keine unnötigen Fremd-Libraries.
- **Update-Kompatibilität (KRITISCH)**:
  - `applicationId` in `app/build.gradle.kts` (`com.jbkstr.einkaufsliste`) **niemals ändern**, damit neue APKs über bestehende Installationen aktualisiert werden können, ohne lokale Listen zu verlieren.
  - Bei **jeder** Änderung an Room-Entities muss die DB-Version in `AppDatabase.kt` erhöht und eine explizite `Migration` (`MIGRATION_x_y`) geschrieben und registriert werden. **`fallbackToDestructiveMigration()` ist verboten.**
- **Preis-, Rabatt- & Gewichtslogik** (`PriceCalculator.kt`):
  - Formel: `(Einzelpreis oder KG-Preis) × (Menge oder Gewicht in kg) × (1 − Rabatt% / 100)`.
  - **Negative Preise** (z. B. Flaschenpfand `-0,25 €`, Gutscheine) sind explizit erwünscht und werden korrekt verrechnet.
  - Preisübersicht (*Nicht markiert*, *Markiert*, *Gesamt*) ist in der Listenansicht dauerhaft sichtbar.
  - Im Bearbeiten-Sheet gibt es **keine** Rabatt-Presets; neben dem halbbreiten Rabattfeld sitzt der `Menge / kg`-Schalter (wechselt `Einzelpreis (€)` ↔ `KG-Preis (€/kg)` und blendet bei `kg` die `−`/`+`-Buttons aus).
- **Selbstlernender Supermarkt-Laufweg** (`PositionLearner.kt`, `ShoppingRepository.kt`):
  - Unmarkierte Artikel lassen sich per langem Klick verschieben (Drag & Drop sperrt währenddessen `SwipeToDismissBox`).
  - Beim Loslassen lernt der Artikel direkt seine globale relative Position (`preferredPosition` in `catalog_items`).
  - Artikel **ohne** gelernte Position landen immer ganz unten in der Liste der nicht markierten Artikel (`ORDER BY isChecked ASC, hasPreferredPosition DESC, sortOrder ASC, createdAt ASC`).
- **Kauf-Häufigkeit**:
  - Der Tab **Häufig** sortiert primär nach echten Käufen (`purchaseCount DESC`), die beim Abhaken im Einkaufswagen im Hintergrund mitgezählt werden.
  - Der Tab **Aktuell** speichert jede Eingabe und zeigt sie chronologisch (`lastUsedAt DESC, id DESC`).

---

## 3. Build-, Test- & Qualitäts-Workflow

Vor jedem Commit/Push auf `main`:

1. **Versionierung**: Bei funktionalen oder sichtbaren Änderungen `versionCode` (+1) und `versionName` in `app/build.gradle.kts` erhöhen.
2. **Statische Integritätsprüfung (`--strict`)**:
   ```bash
   ./scripts/verify.sh --strict
   ```
   Prüft u. a. Offline-Permissions, verbotene Dependencies, unveränderte `applicationId`, Room-Migrationen, Fonts & alle 15 Typo-Stile, Night-Theme, Rechtstexte/Links, Code-Hygiene und Bloat-Freiheit.
3. **Automatisierte Tests & Lint** (lokal mit `--with-gradle` oder über GitHub Actions):
   ```bash
   ./scripts/verify.sh --strict --with-gradle
   ```
   Bzw. direkt via Gradle:
   ```bash
   gradle testDebugUnitTest lintDebug assembleDebug
   ```
   Umfasst:
   - Logik-Tests (`PriceCalculatorTest`, `PositionLearnerTest`)
   - WCAG-Kontrast-Tests (`ThemeContrastTest`)
   - Datenbank- & Repository-Integritätstests (`ShoppingRepositoryIntegrityTest`)
   - Compose-Layout-Tests (`LayoutIntegrityTest`)
   - Android Lint (`app/lint.xml`, `abortOnError = true`)
4. **CI-Verifikation**: Nach jedem Push auf `main` den GitHub-Actions-Workflow (`.github/workflows/android-build.yml`) abwarten und sicherstellen, dass Tests, Lint und der APK-Build (`taeschchen-debug-apk`) grün abschließen.

---

## 4. Arbeitsweise mit dem Nutzer

- **Vor größeren Design-, Theme- oder Konzept-Entscheidungen** zuerst kurze Optionen/Vorschläge zeigen (gerne visuell), statt eigenmächtig große Umbauten vorzunehmen.
- **Kleine, fokussierte Änderungen** bevorzugen; bestehende Features und Nutzerdaten immer schützen.
- Bei Änderungen an Datenschutz, Permissions oder externen Links `PRIVACY.md` und `TERMS.md` im Repo-Root synchron halten.
