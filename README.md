# Täschchen

A lean, 100% local Android shopping list app built with Kotlin, Jetpack Compose, and Room — no accounts, no ads, no cloud, and no bloat.

## Features
- **Lists Overview**: Clean card-based overview with progress bars, per-list menu (rename / delete), and a Liquid Glass `+ Neue Liste` button.
- **Shopping List View**:
  - Permanently visible price summary (*Unchecked*, *Checked*, *Total*)
  - Checked items are dimmed and automatically sorted to the bottom of the same list
  - Swipe gestures (mark in cart / delete) with an Undo snackbar
  - Support for **negative prices** (e.g., bottle deposits or coupons), **percentage discounts**, and **weight-based pricing (kg / €/kg)**
  - **Self-learning supermarket order**: Long-press and drag items to reorder — Täschchen automatically remembers your personal aisle sequence for future lists
- **Local Item History**: *Frequent* (backed by actual purchase tracking) and *Recent* tabs with inline `−` / `+` steppers (0.1 kg steps for weight items).
- **Design**: Calm *Moss & Terracotta* palette on neutral light/dark backgrounds, Liquid Glass controls, bundled *Geologica* (`SHRP=100`, `CRSV=0`, `ss01`, `tnum`) typography, and smooth transitions.

## Quality & Verification
Run static integrity checks locally:
```bash
./scripts/verify.sh --strict
```
Run the full suite including unit, WCAG contrast, Room DB, Compose layout tests, and Android Lint:
```bash
./scripts/verify.sh --strict --with-gradle
```

## Legal
- [Privacy Policy](PRIVACY.md)
- [Terms of Use](TERMS.md)

## Automated APK Builds
Every push to `main` runs `./scripts/verify.sh --strict`, all automated tests, Android Lint, and builds an installable Debug APK (`taeschchen-debug-apk` under *Actions → Artifacts*).
