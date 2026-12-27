# Täschchen

Eine schlanke, komplett lokale Android-Einkaufslisten-App ohne Konto, ohne Werbung und ohne Bloat.

## Features
- **Übersicht**: Reine Listen-Ansicht mit breiten Kacheln, Fortschrittsbalken, 3-Punkte-Menü (*Umbenennen / Löschen*) und `+ Neue Liste` Button.
- **Einkaufsliste**:
  - Dauerhaft sichtbare Preisübersicht (*Nicht markiert*, *Markiert*, *Gesamt*)
  - Markierte Artikel werden abgedimmt und automatisch ans Ende derselben Liste sortiert
  - Wischgesten (*Im Einkaufswagen* / *Löschen*) mit Rückgängig-Snackbar
  - **Negative Preise** (z. B. Flaschenpfand oder Gutscheine), **prozentuale Rabatte** und **Gewichtsangaben (kg / KG-Preis)**
  - **Selbstlernender Supermarkt-Laufweg**: Artikel per langem Klick verschieben – Täschchen merkt sich automatisch deine Reihenfolge für künftige Listen
- **Artikel-Verlauf**: *Häufig* (echtes Kauf-Tracking) und *Aktuell* mit direktem `−` / `+` Stepper.
- **Design**: Moos & Terrakotta auf ruhigem neutralen Grund, Liquid-Glass-Bedienelemente, *Plus Jakarta Sans*, Hell- & Dunkelmodus.

## Rechtliches
- [Datenschutzerklärung](PRIVACY.md)
- [Nutzungsbedingungen](TERMS.md)

## Automatischer APK-Build
Bei jedem Push auf `main` baut GitHub Actions automatisch die Unit-Tests und eine installierbare Debug-APK (`taeschchen-debug-apk` unter *Actions → Artifacts*).
