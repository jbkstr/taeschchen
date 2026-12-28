#!/usr/bin/env bash
set -euo pipefail

# Verification script for "Täschchen" (integrity, privacy, design guardrails, and optional Gradle/Lint)
# Usage:
#   ./scripts/verify.sh                        # Standard integrity checks
#   ./scripts/verify.sh --strict               # Strict checks including code hygiene & design guardrails
#   ./scripts/verify.sh --strict --with-gradle # Also runs unit/layout tests & Android Lint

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
      echo "Usage: ./scripts/verify.sh [--strict] [--with-gradle]"
      exit 0
      ;;
    *)
      echo "Unknown option: $arg" >&2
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

echo "=== Täschchen Integrity Verification (strict=$STRICT, gradle=$WITH_GRADLE) ==="

# 1. Offline & privacy guarantee: no forbidden permissions in manifest
MANIFEST="app/src/main/AndroidManifest.xml"
if [ -f "$MANIFEST" ]; then
  if grep -Eq 'android\.permission\.(INTERNET|ACCESS_FINE_LOCATION|ACCESS_COARSE_LOCATION|CAMERA|RECORD_AUDIO|READ_CONTACTS|READ_EXTERNAL_STORAGE|WRITE_EXTERNAL_STORAGE)' "$MANIFEST"; then
    fail "Forbidden Android permission found in $MANIFEST (app must stay 100% local/offline)"
  else
    pass "AndroidManifest contains no network or tracking permissions"
  fi
else
  fail "$MANIFEST not found"
fi

# 2. No tracking, analytics, or ad dependencies
if grep -Eiq '(firebase|crashlytics|admob|play-services-ads|appsflyer|mixpanel|amplitude|adjust|sentry)' gradle/libs.versions.toml app/build.gradle.kts; then
  fail "Forbidden tracking, analytics, or ad dependency detected"
else
  pass "No tracking, analytics, or ad dependencies present"
fi

# 3. Update compatibility: applicationId must never change
if grep -Fq 'applicationId = "com.jbkstr.einkaufsliste"' app/build.gradle.kts; then
  pass "applicationId unchanged (com.jbkstr.einkaufsliste)"
else
  fail "applicationId changed! Must remain 'com.jbkstr.einkaufsliste' to preserve user data across updates"
fi

# 4. No destructive Room migrations allowed
if grep -Rnq 'fallbackToDestructiveMigration' app/src/main/java; then
  fail "fallbackToDestructiveMigration found — always write explicit Room migrations"
else
  pass "No fallbackToDestructiveMigration in production code"
fi

# 5. Room DB version and migrations consistency
APP_DB="app/src/main/java/com/jbkstr/einkaufsliste/data/local/AppDatabase.kt"
DB_VERSION="$(grep -Eo 'version\s*=\s*[0-9]+' "$APP_DB" | head -n 1 | grep -Eo '[0-9]+')"
if [ -z "$DB_VERSION" ]; then
  fail "Could not parse Room database version in $APP_DB"
else
  MIGRATION_OK=true
  if [ "$DB_VERSION" -gt 1 ]; then
    v=1
    while [ "$v" -lt "$DB_VERSION" ]; do
      next=$((v + 1))
      mig="MIGRATION_${v}_${next}"
      if ! grep -Eq "val[[:space:]]+$mig[[:space:]]*=" "$APP_DB"; then
        fail "Missing Room migration definition: $mig for DB version $DB_VERSION"
        MIGRATION_OK=false
      fi
      if ! grep -Eq "addMigrations\([^)]*$mig" "$APP_DB"; then
        fail "Room migration $mig is not registered in addMigrations(...)"
        MIGRATION_OK=false
      fi
      v=$next
    done
  fi
  if [ "$MIGRATION_OK" = true ]; then
    pass "Room database (v$DB_VERSION) has all required migrations registered"
  fi
fi

# 6. All 4 Plus Jakarta Sans TTF font files exist
FONTS_OK=true
for weight in regular medium semibold bold; do
  font_file="app/src/main/res/font/plus_jakarta_sans_${weight}.ttf"
  if [ ! -s "$font_file" ]; then
    fail "Missing or empty font file: $font_file"
    FONTS_OK=false
  fi
done
if [ "$FONTS_OK" = true ]; then
  pass "All 4 Plus Jakarta Sans font files are present"
fi

# 7. All 15 Material 3 typography styles defined in Type.kt
TYPE_FILE="app/src/main/java/com/jbkstr/einkaufsliste/ui/theme/Type.kt"
TYPO_OK=true
for style in displayLarge displayMedium displaySmall headlineLarge headlineMedium headlineSmall titleLarge titleMedium titleSmall bodyLarge bodyMedium bodySmall labelLarge labelMedium labelSmall; do
  if ! grep -Eq "${style}[[:space:]]*=" "$TYPE_FILE"; then
    fail "Material 3 typography style missing in Type.kt: $style"
    TYPO_OK=false
  fi
done
if [ "$TYPO_OK" = true ]; then
  pass "All 15 Material 3 typography styles are configured with Plus Jakarta Sans"
fi

# 8. Light & night window themes set windowBackground (prevents white edges in dark mode)
if grep -Fq 'android:windowBackground' app/src/main/res/values/themes.xml \
   && grep -Fq 'android:windowBackground' app/src/main/res/values-night/themes.xml; then
  pass "android:windowBackground set in both values/themes.xml and values-night/themes.xml"
else
  fail "android:windowBackground missing in values/themes.xml or values-night/themes.xml"
fi

# 9. App name & required repository documentation
if grep -Fq '<string name="app_name">Täschchen</string>' app/src/main/res/values/strings.xml; then
  pass "App name in strings.xml is 'Täschchen'"
else
  fail "App name in strings.xml does not match 'Täschchen'"
fi

DOCS_OK=true
for doc in AGENTS.md CLAUDE.md CODEBASE_MAP.md PRIVACY.md TERMS.md README.md; do
  if [ ! -s "$doc" ]; then
    fail "Required repository document missing or empty: $doc"
    DOCS_OK=false
  fi
done
if [ "$DOCS_OK" = true ]; then
  pass "Required repository documents (AGENTS.md, CLAUDE.md, CODEBASE_MAP.md, PRIVACY.md, TERMS.md, README.md) exist"
fi

# 10. Legal links in AboutScreen.kt match repository
ABOUT_FILE="app/src/main/java/com/jbkstr/einkaufsliste/ui/about/AboutScreen.kt"
if grep -Fq 'https://github.com/jbkstr/taeschchen/blob/main/PRIVACY.md' "$ABOUT_FILE" \
   && grep -Fq 'https://github.com/jbkstr/taeschchen/blob/main/TERMS.md' "$ABOUT_FILE"; then
  pass "Privacy Policy & Terms of Use links in AboutScreen.kt match jbkstr/taeschchen"
else
  fail "Legal links in AboutScreen.kt do not point to jbkstr/taeschchen"
fi

# --- Strict checks (--strict) ---
if [ "$STRICT" = true ]; then
  echo "--- Strict Checks ---"

  # 11. No system font fallbacks in UI code
  if grep -RnqE 'FontFamily\.(Default|SansSerif)' app/src/main/java; then
    fail "[strict] System font fallback (FontFamily.Default/SansSerif) found — use PlusJakartaSans"
  else
    pass "[strict] No system font fallbacks in production code"
  fi

  # 12. No Dynamic Color overrides (Moss & Terracotta must remain fixed)
  if grep -RnqE 'dynamic(Light|Dark)ColorScheme' app/src/main/java; then
    fail "[strict] dynamicLight/DarkColorScheme found — Moss & Terracotta must remain the fixed theme"
  else
    pass "[strict] Fixed Moss & Terracotta theme active (no Dynamic Color override)"
  fi

  # 13. No debug leftovers in production code
  if grep -RnqE '(^|[^A-Za-z0-9_])(println\(|Log\.(d|v|i)\(|TODO\(|FIXME)' app/src/main/java; then
    fail "[strict] Debug leftovers (println/Log.d/TODO/FIXME) found in app/src/main/java"
  else
    pass "[strict] No debug leftovers (println, Log.d, TODO, FIXME) in production code"
  fi

  # 14. Anti-bloat guard: no flyers/deals/assistant/account UI strings
  if grep -RnqE '"(Prospekte|Angebote|Assistent|Konto erstellen)"' app/src/main/java; then
    fail "[strict] Forbidden bloat UI string detected"
  else
    pass "[strict] No bloat UI elements (Prospekte, Angebote, Assistent, Konto) present"
  fi

  # 15. Lint config & valid versionCode
  if [ -f "app/lint.xml" ] && grep -Eq 'versionCode\s*=\s*[1-9][0-9]*' app/build.gradle.kts; then
    pass "[strict] app/lint.xml exists and versionCode is valid"
  else
    fail "[strict] app/lint.xml missing or versionCode invalid"
  fi

  # 16. Codebase map is synchronized with source files and has no broken paths
  if command -v python3 >/dev/null 2>&1; then
    if python3 scripts/update-codebase-map.py --check >/dev/null 2>&1; then
      pass "[strict] CODEBASE_MAP.md is up to date with source files"
    else
      fail "[strict] CODEBASE_MAP.md is out of sync — run ./scripts/update-codebase-map.py"
    fi
  else
    fail "[strict] python3 not found (required to verify CODEBASE_MAP.md)"
  fi

  # 17. Unified shape tokens: no ad-hoc RoundedCornerShape outside ui/theme/Shapes.kt
  AD_HOC_SHAPES="$(grep -Rnw 'RoundedCornerShape' app/src/main/java --exclude='Shapes.kt' || true)"
  if [ -n "$AD_HOC_SHAPES" ]; then
    fail "[strict] Ad-hoc RoundedCornerShape found outside ui/theme/Shapes.kt — use AppShapes tokens"
  else
    pass "[strict] All corner radii use centralized AppShapes tokens (ui/theme/Shapes.kt)"
  fi

  # 18. Shared rounded dropdown menus & modal bottom sheets outside ui/theme/Components.kt
  RAW_MENUS_OR_SHEETS="$(grep -RnE '(^|[^A-Za-z0-9_])(DropdownMenu|ModalBottomSheet)\(' app/src/main/java --exclude='Components.kt' || true)"
  if [ -n "$RAW_MENUS_OR_SHEETS" ]; then
    fail "[strict] Raw DropdownMenu/ModalBottomSheet found outside ui/theme/Components.kt — use TaeschchenDropdownMenu / TaeschchenModalBottomSheet"
  else
    pass "[strict] All dropdown menus and modal bottom sheets use shared Taeschchen components"
  fi

  # 19. MaterialTheme binds EinkaufslisteShapes
  THEME_FILE="app/src/main/java/com/jbkstr/einkaufsliste/ui/theme/Theme.kt"
  if grep -Eq 'shapes[[:space:]]*=[[:space:]]*EinkaufslisteShapes' "$THEME_FILE"; then
    pass "[strict] EinkaufslisteTheme binds EinkaufslisteShapes"
  else
    fail "[strict] EinkaufslisteTheme must pass shapes = EinkaufslisteShapes"
  fi
fi

# --- Optional: Gradle tests & Android Lint ---
if [ "$WITH_GRADLE" = true ]; then
  echo "--- Gradle Tests & Android Lint ---"
  if command -v gradle >/dev/null 2>&1; then
    if [ "$STRICT" = true ]; then
      gradle testDebugUnitTest lintDebug --stacktrace
    else
      gradle testDebugUnitTest --stacktrace
    fi
    pass "Gradle checks succeeded"
  else
    fail "gradle not found in PATH (--with-gradle requires local Gradle or CI)"
  fi
fi

echo "=== Summary: $((CHECKS - FAILURES))/$CHECKS checks passed ==="
if [ "$FAILURES" -gt 0 ]; then
  echo "ERROR: $FAILURES check(s) failed." >&2
  exit 1
fi
