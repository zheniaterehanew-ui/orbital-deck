# Agentic Workflow Showcase — Building OrbitalDeck with `@picoxr/pico-cli`

This document details how **OrbitalDeck** was built, tested, visually debugged, and recorded end-to-end using **Google Antigravity** paired directly with **`@picoxr/pico-cli` v1.0.1** and the **PICO OS 6.3.1 Emulator** (zero physical headset required).

## 1. Zero-Touch Toolchain Provisioning
```bash
npm install -g @picoxr/pico-cli
pico-cli doctor --fix
pico-cli emulator install --yes          # Provisioned PICO OS 6.3.1 Emulator (2.84 GB)
pico-cli emulator create --avd Pico_OS6 --yes
```

## 2. Official Volumetric Project Scaffolding
```bash
pico-cli project create \
  --sdk-type spatial \
  --template volumetric \
  --dir orbital-deck \
  --name OrbitalDeck \
  --package com.apexspatial.orbitaldeck
```

## 3. Closed-Loop Visual & Semantic Self-Debugging
Instead of blind coding, the AI agent ran an automated **build → install → launch → spatial screenshot → interact → inspect** loop:

1. **Iteration 1 (Baseline Spatial Render):**
   - Built `app-debug.apk` with `./gradlew testDebugUnitTest assembleDebug`.
   - Installed via `pico-cli app install` & launched via `pico-cli app launch com.apexspatial.orbitaldeck`.
   - Captured `--spatial --size 1920x1080` screenshots and inspected `pico-cli interact query --format json`.
   - **Issues Caught Automatically by Visual Inspection:**
     - Initial `AttachmentPanel` `IntSize(350, 590)` was interpreted in pixels at PICO OS 6 display density, clipping the lower controls.
     - `header_panel` at `y = 0.36m` sat near the top edge of the default `dp` volume.
     - Clickable Compose boxes lacked `contentDescription` semantics for automated `pico-cli interact act`.
     - Updating 160 orbital ring beads every frame caused unnecessary `TransformComponent` churn.

2. **Iteration 2 (Volumetric Scale, Accessibility & Golden Transfer Arc):**
   - Upgraded `AndroidManifest.xml` volumetric container to `1.65x1.05x1.10` meters.
   - Resized spatial `AttachmentPanel`s to crisp HD spatial dimensions (`1340x210`, `650x1080`, `670x1080`).
   - Added dirty-flag gating so orbital ring geometry updates only when altitude/inclination/mission changes (silky smooth animation).
   - Added a 22-node glowing golden **Hohmann Transfer Ellipse Arc** in 3D space.
   - Added `Modifier.semantics { contentDescription = ... }` to every interactive button and verified `Mission Guide`, `IGNITE HOHMANN BURN`, `GPS III Navstar`, and `Inclination Plus` live via `pico-cli interact act`.

3. **Iteration 3 (Automated 6DoF Spatial Capture):**
   - Used `pico-cli capture camera move --text "move forward 0.95 meters"` and lateral parallax sweeps (`move right 0.45 meters then turn left 22 degrees`) to frame and record genuine live 1080p spatial footage directly from the PICO OS 6.3.1 Emulator.
