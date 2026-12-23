# OrbitalDeck — Spatial Architecture & Verification Guide

## Volumetric Scene Layout (PICO Spatial SDK 6.3.4)
- **World Frame:** Right-handed 3D volumetric container declared via `pico.spatial.windowcontainer.*` manifest metadata.
- **Central Planet & Atmospheric Shell:** Procedural sphere meshes (`MeshResource.createSphere`) with physically scaled axial tilt and altitude-normalized orbital tracks.
- **Telemetry & Burn Control Panels:** Spatial Compose `AttachmentPanel` surfaces anchored around the orbital volume for Hohmann transfer delta-v calculation, orbital eccentricity inspection, and live inclination tuning.

## Physics & Determinism
- Keplerian two-body state propagation (`r(nu)`, vis-viva orbital velocity, Hohmann delta-v burns) is isolated in pure Kotlin so every calculation is verified via JVM JUnit tests (`./gradlew testDebugUnitTest`) without needing headset hardware.

## Reproducible Build & Emulator Verification
```bash
./gradlew testDebugUnitTest assembleDebug
```
Verified visually at 1080p on PICO OS 6.3.1 Emulator (`--spatial` volumetric mode) with zero UI clipping or compositor stalls.
