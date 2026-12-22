# OrbitalDeck — Native PICO OS 6 Volumetric Orbital Mechanics & Mission Control Studio

**Competition:** Build with AI — PICO Space Program (Devpost)  
**Tracks:** Native Spatial SDK Track (Kotlin / Android) + Best Use of Agentic Workflow (`@picoxr/pico-cli` + Google Antigravity)  
**1080p Live PICO OS 6 Emulator Demo:** https://youtu.be/HibsRxwbW4Y  
**Direct Installable APK (v1.0.0):** https://github.com/zheniaterehanew-ui/orbital-deck/releases/download/v1.0.0/OrbitalDeck-v1.0.apk  
**License:** MIT (`LICENSE`)

![OrbitalDeck in PICO OS 6 Mixed Reality](demo/orbital_hero.png)

---

## Overview

**OrbitalDeck** is a native **PICO Spatial SDK 6.3.4** volumetric mixed-reality application that turns any room into an interactive **3D Orbital Mechanics & Astrodynamics Mission Control Studio**.

Built from the ground up for PICO OS 6's volumetric `SpatialView` and `AttachmentPanel` architecture, OrbitalDeck renders a real-time **3D PBR textured Earth**, **5 inclined Keplerian orbital shells**, **multi-part 3D solar-wing spacecraft**, an animated **golden Hohmann Transfer trajectory & probe**, and a **curved 3-panel spatial cockpit** floating seamlessly in mixed reality.

| Live Hohmann Transfer Burn (LEO → GEO) | 6DoF 3D Volumetric Depth & Parallax |
| :---: | :---: |
| ![Hohmann Transfer Burn](demo/orbital_burn.png) | ![Volumetric Parallax](demo/orbital_parallax.png) |

---

## Key Spatial Features

1. **Volumetric 3D Earth & Multi-Orbit ECS Scene (`HomeVolume.kt`):**
   - Procedural equirectangular **PBR Earth Globe** (`TextureResource.create(Bitmap)`) with continents, oceans, cloud wisps, polar ice caps, subtle orbital telemetry grid, 23.4° axial tilt, translucent cyan atmospheric halo, and directional sunlight.
   - **5 Real Orbital Regimes** rendered as glowing inclined 3D orbital shells with orbiting 3D spacecraft (metallic bus + textured solar wing arrays + color-coded beacons):
     - **ISS Expedition** (`LEO · 408 km · 51.6°`)
     - **Starlink Shell 1** (`LEO · 550 km · 53.0°`)
     - **GPS III Navstar** (`MEO · 20,200 km · 55.0°`)
     - **GEO Relay Sat** (`GEO · 35,786 km · 1.5°`)
     - **Lunar Transfer** (`TLI · 180,000 km · 24.0°`)
2. **Real NASA Astrodynamics & Hohmann Transfer Engine (`OrbitalPhysics.kt`):**
   - Computes live orbital velocity ($v = \sqrt{\mu / r}$), orbital period ($T = 2\pi\sqrt{a^3/\mu}$), orbits/day, escape velocity, and exact two-burn **Hohmann Transfer** budgets ($\Delta v_1$, $\Delta v_2$, total $\Delta v$, transfer duration, and Tsiolkovsky propellant mass fraction at $I_{sp} = 348\text{ s}$).
   - Verified with JUnit unit tests (`OrbitalPhysicsTest.kt`: ISS speed `7.66 km/s`, GEO sidereal day `1436 min`, LEO→GEO transfer `~3,854 m/s`).
3. **Curved 3-Panel Spatial Cockpit (`OrbitalDeckPanels.kt`):**
   - Built with PICO `Material.Regular` glassmorphic `AttachmentPanel`s angled symmetrically around the 3D Earth (`header_panel`, `mission_panel`, `transfer_panel`) plus a 1-tap **Mission Guide** onboarding banner.
   - Full spatial accessibility semantics (`contentDescription`) on every button, enabling 100% programmatic verification via `pico-cli interact`.

---

## Agentic Workflow (`@picoxr/pico-cli` + Google Antigravity)

OrbitalDeck was engineered, verified, visually iterated, and captured end-to-end using an autonomous **AI Coding Agent + PICO CLI** loop without a physical headset—see [AGENTIC_WORKFLOW.md](AGENTIC_WORKFLOW.md) for the exact command log:

- `pico-cli doctor --fix` & `pico-cli emulator install --yes` (automated Android SDK 35 + PICO OS 6.3.1 Emulator provisioning)
- `pico-cli project create --sdk-type spatial --template volumetric`
- `./gradlew testDebugUnitTest assembleDebug` (unit-tested APK build)
- `pico-cli emulator start --avd Pico_OS6` → `pico-cli app install` → `pico-cli app launch`
- `pico-cli capture screenshot --spatial --size 1920x1080` (visual self-critique loop that caught and fixed `IntSize` panel clipping & volumetric scale!)
- `pico-cli interact act` (automated semantic UI testing across all 3 floating spatial panels)
- `pico-cli capture camera move` (6DoF close-up framing & parallax walkthrough capture)

---

## Testing & Installation Instructions (Judges)

### Option A: Install Pre-Built APK on PICO OS 6 Emulator or Headset
1. Download `OrbitalDeck-v1.0.apk` from the GitHub Releases page (or build via `./gradlew assembleDebug`).
2. Start PICO OS 6 Emulator (`pico-cli emulator start --avd Pico_OS6`) or connect a PICO headset over ADB.
3. Install and launch:
   ```bash
   pico-cli app install OrbitalDeck-v1.0.apk --replace
   pico-cli app launch com.apexspatial.orbitaldeck
   ```
4. Try tapping **Mission Guide**, switching between **ISS / GPS III / GEO**, stepping **Altitude** & **Inclination** up/down, and clicking **IGNITE HOHMANN BURN** to watch the golden transfer spacecraft fly from LEO to GEO!

### Option B: Build & Test from Source
```bash
./gradlew testDebugUnitTest assembleDebug
```
The compiled APK is output to `app/build/outputs/apk/debug/app-debug.apk`.
