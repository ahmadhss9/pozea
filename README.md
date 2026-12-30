# POZEA

POZEA is a lightweight Android pose coach for discovering, saving, analysing, and overlaying photography poses while using the camera app of your choice.

## Status

The project is being built incrementally. The initial MVP includes the Compose navigation shell, local pose data model, and overlay service foundation. Pinterest OAuth and production pose-landmark inference require app-specific credentials/model assets and remain explicitly marked as pending.

## Build

Open this directory in Android Studio (Ladybug or newer), allow Gradle sync, and run the `app` configuration on an Android 10+ device. No Pinterest secret is committed to this repository.

## Permissions

The overlay feature uses Android's official `SYSTEM_ALERT_WINDOW` permission. Users must explicitly grant it in system settings. POZEA does not bypass Android security restrictions.

## Planned milestones

- [x] Android project and Compose design system
- [x] Explore, Saved, and Settings navigation shell
- [x] Local pose repository contract
- [x] Overlay service foundation
- [ ] Room persistence and image cache
- [ ] On-device pose landmark inference and skeleton caching
- [ ] Interactive overlay controls and reference-image mode
- [ ] Pinterest OAuth/API integration

