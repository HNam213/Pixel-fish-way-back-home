# Pixel Fish: Way Back Home

A 2D pixel-art fish adventure built with Java, libGDX and LWJGL3. Inspired by fish-growth arcade games, the player explores underwater environments, eats smaller fish, grows and avoids hazards.

## Current development status

Six playable levels are implemented; the level selection screen is designed for 20 levels. Maps 7–20 are not implemented yet. Maps 3–6 are temporarily unlocked for testing in the current source code.

- Maps 1–2: fish growth, scoring, schooling fish, surface interactions and bubbles.
- Map 3: fishing minigame with a rare fish.
- Map 4: nighttime reef and a comic cutscene.
- Map 5: Coral Paradise, reef hazards and firefish player sprites.
- Map 6: Twilight Reef, jellyfish, ambush coral, whirlpools and rare seahorse.
- Main menu, settings, level selection, sound/music and saved progress.

## Technology

Java · libGDX · LWJGL3 · Gradle Wrapper

## Run locally

Install JDK 21 (the included Gradle daemon configuration targets Java 21). From the directory containing `gradlew.bat`:

**Windows (PowerShell):**

```powershell
.\gradlew.bat lwjgl3:run
```

**Linux/macOS:**

```bash
chmod +x gradlew
./gradlew lwjgl3:run
```

Internet access is needed on the first build if Gradle and dependencies are not already cached. Build outputs and the generated asset manifest are intentionally excluded from version control.

## Project layout

```text
assets/     Runtime images, sprite sheets, music and sound effects
core/       Game logic, screens, levels, entities and managers
lwjgl3/     Desktop launcher and packaging configuration
gradle/     Gradle Wrapper and toolchain configuration
```

## Asset permissions

No license or third-party asset attribution list was supplied with this archive. Confirm the redistribution rights for art, music and sound effects before making the repository public.
