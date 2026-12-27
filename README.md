# Einkaufsliste (Android)

Eine schlanke, komplett lokale Android-Einkaufslisten-App ohne Konto, ohne Prospekte und ohne Bloat.

## Features
- **Übersicht**: Reine Listen-Ansicht mit breiten Kacheln, Fortschrittsbalken, 3-Punkte-Menü (Umbenennen / Löschen) und `+ Neue Liste` Button.
- **Listen-Ansicht**:
  - Dauerhaft sichtbare Preisübersicht (*Nicht markiert*, *Markiert*, *Gesamt*)
  - Markierte Artikel werden visuell abgesetzt und automatisch ans Ende derselben Liste sortiert
  - Wischgesten: Rechts wischen = Im Einkaufswagen markieren, Links wischen = Löschen
  - **Negative Preise** möglich (z. B. Flaschenpfand oder Gutscheine)
  - **Prozentuale Rabatte**: `Einzelpreis × Menge × (1 − Rabatt %)`
- **Lokaler Artikel- & Preiskatalog**: Automatisch gespeicherte Artikel und letzte Preise über `+ Hinzufügen`, jederzeit bearbeitbar und löschbar.
- **Design**: Material You (Material 3) + Liquid-Glass-Bedienelemente, Hell- und Dunkelmodus.

## Automatischer APK-Build
Bei jedem Push auf `main` baut GitHub Actions automatisch die Unit-Tests und eine installierbare Debug-APK (`einkaufsliste-debug-apk` unter *Actions → Artifacts*).
