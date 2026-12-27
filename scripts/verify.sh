#!/usr/bin/env bash
set -euo pipefail

# Prüfscript für „Täschchen“ (Integrität, Datenschutz, Design-Regeln & optional Gradle/Lint)
# Verwendung:
#   ./scripts/verify.sh                     # Standard-Integritätsprüfungen
#   ./scripts/verify.sh --strict            # Strenge Prüfungen inkl. Code-Hygiene & Design-Regeln
#   ./scripts/verify.sh --strict --with-gradle  # Zusätzlich Unit-/Layout-Tests & Android Lint

ROOT_DIR="$(cd "$(dirname "${BASH_SOURCE[0]}")/.." && pwd)"
cd "$ROOT_DIR"

STRICT=false
WITH_GRADLE=false

for arg in "$@"; do
  case "$arg" in
    --strict)
      STRICT=true
      ;;
    --with-gradle)
      WITH_GRADLE=true
      ;;
    -h|--help)
      echo "Verwendung: ./scripts/verify.sh [--strict] [--with-gradle]"
      exit 0
      ;;
    *)
      echo "Unbekannte Option: $arg" >&2
      exit 2
      ;;
  esac
done

FAILURES=0
CHECKS=0

pass() {
  CHECKS=$((CHECKS + 1))
  printf "  ✓ %s\n" "$1"
}

fail() {
  CHECKS=$((CHECKS + 1))
  FAILURES=$((FAILURES + 1))
  printf "  ✗ %s\n" "$1" >&2
}

echo "=== Täschchen Integritätsprüfung (strict=$STRICT, gradle=$WITH_GRADLE) ==="

# 1. Offline- & Datenschutz-Garantie: keine unerwünschten Permissions im Manifest
MANIFEST="app/src/main/AndroidManifest.xml"
if [ -f "$MANIFEST" ]; then
  if grep -Eq 'android\.permission\.(INTERNET|ACCESS_FINE_LOCATION|ACCESS_COARSE_LOCATION|CAMERA|RECORD_AUDIO|READ_CONTACTS|READ_EXTERNAL_STORAGE|WRITE_EXTERNAL_STORAGE)' "$MANIFEST"; then
    fail "Verbotene Android-Permission in $MANIFEST gefunden (App muss 100% lokal/offline bleiben)"
  else
    pass "AndroidManifest enthält keine unerwünschten Netzwerk-/Tracking-Permissions"
  fi
else
  fail "$MANIFEST nicht gefunden"
fi

# 2. Keine Tracking-/Analytics-/Ad-Abhängigkeiten
if grep -Eiq '(firebase|crashlytics|admob|play-services-ads|appsflyer|mixpanel|amplitude|adjust|sentry)' gradle/libs.versions.toml app/build.gradle.kts; then
  fail "Unerwünschte Tracking-/Ad-/Analytics-Abhängigkeit entdeckt"
else
  pass "Keine Tracking-, Analytics- oder Werbe-Dependencies vorhanden"
fi

# 3. Update-Kompatibilität: applicationId darf sich nicht ändern
if grep -Fq 'applicationId = "com.jbkstr.einkaufsliste"' app/build.gradle.kts; then
  pass "applicationId unverändert (com.jbkstr.einkaufsliste)"
else
  fail "applicationId wurde geändert! Muss 'com.jbkstr.einkaufsliste' bleiben, um Updates ohne Datenverlust zu garantieren"
fi

# 4. Kein fallbackToDestructiveMigration erlaubt
if grep -Rnq 'fallbackToDestructiveMigration' app/src/main/java; then
  fail "fallbackToDestructiveMigration gefunden – explizite Room-Migration verwenden!"
else
  pass "Kein fallbackToDestructiveMigration im Produktivcode"
fi

# 5. Room-DB-Version & Migrationen konsistent
APP_DB="app/src/main/java/com/jbkstr/einkaufsliste/data/local/AppDatabase.kt"
DB_VERSION="$(grep -Eo 'version\s*=\s*[0-9]+' "$APP_DB" | head -n 1 | grep -Eo '[0-9]+')"
if [ -z "$DB_VERSION" ]; then
  fail "Konnte Room-Datenbankversion in $APP_DB nicht lesen"
else
  MIGRATION_OK=true
  if [ "$DB_VERSION" -gt 1 ]; then
    v=1
    while [ "$v" -lt "$DB_VERSION" ]; do
      next=$((v + 1))
      mig="MIGRATION_${v}_${next}"
      if ! grep -Eq "val[[:space:]]+$mig[[:space:]]*=" "$APP_DB"; then
        fail "Fehlende Room-Migration-Definition: $mig für DB-Version $DB_VERSION"
        MIGRATION_OK=false
      fi
      if ! grep -Eq "addMigrations\([^)]*$mig" "$APP_DB"; then
        fail "Room-Migration $mig ist nicht in addMigrations(...) registriert"
        MIGRATION_OK=false
      fi
      v=$next
    done
  fi
  if [ "$MIGRATION_OK" = true ]; then
    pass "Room-Datenbank (v$DB_VERSION) hat alle erwarteten Migrationen registriert"
  fi
fi

# 6. Alle 4 Plus Jakarta Sans TTF-Fonts vorhanden
FONTS_OK=true
for weight in regular medium semibold bold; do
  font_file="app/src/main/res/font/plus_jakarta_sans_${weight}.ttf"
  if [ ! -s "$font_file" ]; then
    fail "Font-Datei fehlt oder ist leer: $font_file"
    FONTS_OK=false
  fi
done
if [ "$FONTS_OK" = true ]; then
  pass "Alle 4 Plus Jakarta Sans Schriftdateien vorhanden"
fi

# 7. Alle 15 Material-3-Typografie-Stile in Type.kt definiert
TYPE_FILE="app/src/main/java/com/jbkstr/einkaufsliste/ui/theme/Type.kt"
TYPO_OK=true
for style in displayLarge displayMedium displaySmall headlineLarge headlineMedium headlineSmall titleLarge titleMedium titleSmall bodyLarge bodyMedium bodySmall labelLarge labelMedium labelSmall; do
  if ! grep -Eq "${style}[[:space:]]*=" "$TYPE_FILE"; then
    fail "Material-3-Typografie-Stil fehlt in Type.kt: $style"
    TYPO_OK=false
  fi
done
if [ "$TYPO_OK" = true ]; then
  pass "Alle 15 Material-3-Typografie-Stile in Type.kt auf Plus Jakarta Sans gesetzt"
fi

# 8. Hell- & Dunkelmodus Window-Themes vorhanden (gegen weiße Ränder beim Wechsel)
if grep -Fq 'android:windowBackground' app/src/main/res/values/themes.xml \
   && grep -Fq 'android:windowBackground' app/src/main/res/values-night/themes.xml; then
  pass "Window-Background in values/themes.xml und values-night/themes.xml gesetzt"
else
  fail "android:windowBackground fehlt in values/themes.xml oder values-night/themes.xml"
fi

# 9. App-Name & Pflichtdokumente
if grep -Fq '<string name="app_name">Täschchen</string>' app/src/main/res/values/strings.xml; then
  pass "App-Name in strings.xml ist „Täschchen“"
else
  fail "App-Name in strings.xml weicht von „Täschchen“ ab"
fi

DOCS_OK=true
for doc in AGENTS.md CLAUDE.md PRIVACY.md TERMS.md README.md; do
  if [ ! -s "$doc" ]; then
    fail "Pflichtdokument fehlt oder ist leer: $doc"
    DOCS_OK=false
  fi
done
if [ "$DOCS_OK" = true ]; then
  pass "Pflichtdokumente (AGENTS.md, CLAUDE.md, PRIVACY.md, TERMS.md, README.md) vorhanden"
fi

# 10. Rechtliche Links in AboutScreen.kt passen zum Repo
ABOUT_FILE="app/src/main/java/com/jbkstr/einkaufsliste/ui/about/AboutScreen.kt"
if grep -Fq 'https://github.com/jbkstr/taeschchen/blob/main/PRIVACY.md' "$ABOUT_FILE" \
   && grep -Fq 'https://github.com/jbkstr/taeschchen/blob/main/TERMS.md' "$ABOUT_FILE"; then
  pass "Datenschutz- & Nutzungsbedingungen-Links in AboutScreen.kt sind konsistent"
else
  fail "Rechtliche Links in AboutScreen.kt zeigen nicht auf jbkstr/taeschchen"
fi

# --- Strenge Prüfungen (--strict) ---
if [ "$STRICT" = true ]; then
  echo "--- Strict-Prüfungen ---"

  # 11. Keine Systemfont-Fallbacks im UI-Code
  if grep -RnqE 'FontFamily\.(Default|SansSerif)' app/src/main/java; then
    fail "[strict] Systemfont-Fallback (FontFamily.Default/SansSerif) gefunden – PlusJakartaSans verwenden"
  else
    pass "[strict] Keine Systemfont-Fallbacks im Produktivcode"
  fi

  # 12. Kein Dynamic Color (Moos & Terrakotta darf nicht überschrieben werden)
  if grep -RnqE 'dynamic(Light|Dark)ColorScheme' app/src/main/java; then
    fail "[strict] dynamicLight/DarkColorScheme gefunden – Moos & Terrakotta ist festes Theme"
  else
    pass "[strict] Festes Moos & Terrakotta Theme aktiv (kein Dynamic Color Override)"
  fi

  # 13. Keine Debug-Reste im Produktivcode
  if grep -RnqE '(^|[^A-Za-z0-9_])(println\(|Log\.(d|v|i)\(|TODO\(|FIXME)' app/src/main/java; then
    fail "[strict] Debug-Reste (println/Log.d/TODO/FIXME) in app/src/main/java gefunden"
  else
    pass "[strict] Keine Debug-Reste (println, Log.d, TODO, FIXME) im Produktivcode"
  fi

  # 14. Anti-Bloat-Prüfung: keine Prospekte-/Angebote-/Profil-Tabs
  if grep -RnqE '"(Prospekte|Angebote|Assistent|Konto erstellen)"' app/src/main/java; then
    fail "[strict] Unerwünschte Bloat-UI-Strings gefunden"
  else
    pass "[strict] Keine Bloat-UI-Elemente (Prospekte, Angebote, Assistent, Konto) vorhanden"
  fi

  # 15. Lint-Konfiguration & gültiger versionCode
  if [ -f "app/lint.xml" ] && grep -Eq 'versionCode\s*=\s*[1-9][0-9]*' app/build.gradle.kts; then
    pass "[strict] app/lint.xml vorhanden und versionCode gültig"
  else
    fail "[strict] app/lint.xml fehlt oder versionCode ungültig"
  fi
fi

# --- Optional: Gradle Tests & Android Lint ---
if [ "$WITH_GRADLE" = true ]; then
  echo "--- Gradle Tests & Android Lint ---"
  if command -v gradle >/dev/null 2>&1; then
    if [ "$STRICT" = true ]; then
      gradle testDebugUnitTest lintDebug --stacktrace
    else
      gradle testDebugUnitTest --stacktrace
    fi
    pass "Gradle-Prüfungen erfolgreich abgeschlossen"
  else
    fail "gradle nicht im PATH gefunden (--with-gradle benötigt lokales Gradle oder CI)"
  fi
fi

echo "=== Ergebnis: $((CHECKS - FAILURES))/$CHECKS Prüfungen bestanden ==="
if [ "$FAILURES" -gt 0 ]; then
  echo "FEHLER: $FAILURES Prüfung(en) fehlgeschlagen." >&2
  exit 1
fi
