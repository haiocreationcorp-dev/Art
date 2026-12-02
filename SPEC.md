# SPEC-002: TinyPalette — Offline Creativity Tablet App for Kids
**Spec-Driven Development (SDD) blueprint. Code, tests and docs derive from this file.**
Supersedes SPEC-001. Status: **implemented in this revision** (see §9 traceability).

---

## 1. Product statement

TinyPalette is a **single-purpose, tablet-only, fully offline** colouring and doodling
appliance for children — "a Kindle for art". It exists to boost creativity: colour 27
vector pictures, free-draw on five kinds of paper, stamp stickers, and be cheered on by
living mascots. Nothing else is on the device experience: no ads, no accounts, no web.

### 1.1 Hard constraints (non-negotiable)

| ID | Constraint | Enforcement |
|----|-----------|-------------|
| C-1 | **Tablet only** — smallest width >= 600 dp, landscape | `<supports-screens>` + `requiresSmallestWidthDp=600` + `uses-feature` touchscreen; runtime guard screen on phones |
| C-2 | **Zero internet** — no network permission, no network libraries, no cleartext | merged manifest has no `INTERNET`/`ACCESS_NETWORK_STATE` (`tools:node="remove"`), `usesCleartextTraffic=false`, verified by `apkanalyzer` in §8 |
| C-3 | **Low-end hardware** — API 26+, < 100 MB heap, APK < 30 MB | one fixed 1280x960 logical canvas, vector art (0 KB images), bounded undo (8 steps) |
| C-4 | **Private** — nothing leaves the device | `allowBackup=false`, `dataExtractionRules` exclude everything, no analytics |
| C-5 | **Kid-safe** — cannot wander off | Parent Gate (maths + number pad) guards Lock Task / kiosk toggle |

---

## 2. Audit of the previous revision (flaws found) and resolution

| ID | Severity | Flaw found in code | Resolution |
|----|----------|--------------------|-----------|
| F-01 | Blocker | Manifest references `@mipmap/ic_launcher` / `_round` that do not exist — **project cannot build**; no Gradle wrapper | Adaptive icon resources + wrapper (Gradle 8.14.8) |
| F-02 | Blocker | **Only 6 of 24** pictures have artwork; 18 levels silently render a generic smiley | 27 hand-authored vector templates, unit test asserts every level has one |
| F-03 | Critical | `key(bitmapVersion){ Image{ pointerInput } }` rebuilt the gesture detector on every touch event → strokes cancel/stutter; taps never draw a dot (drag slop) | One stable `pointerInput(Unit)` with `awaitEachGesture`; dots on tap; extra fingers/palms ignored |
| F-04 | Critical | Whole screen recomposed per touch-move (`bitmapVersion++`) | Engine revision read **only in the draw phase**; zero recomposition while drawing |
| F-05 | Critical | Eraser used `CLEAR` on a bitmap that also contained the outlines and white paper → erased lines, left transparent holes on blackboard | Three layers: paper (procedural) / colour layer (transparent) / line-art overlay (never touched) |
| F-06 | Critical | Undo restored with `drawBitmap` (SRC_OVER) so erased pixels never came back; snapshot allocation per stroke | `SnapshotHistory` (copy with SRC, pooled bitmaps, max 8) |
| F-07 | High | Star scoring counted *any* non-white pixel of the **whole canvas** (blackboard = 100 % instantly) | Score = painted share of the **picture's own regions** (region map) |
| F-08 | High | World unlocks always on: `unlockedWorlds = all`, every level `isUnlocked=true`; DataStore dependency unused, progress lost on exit; fake starting 3 stars | Real unlock rules + `SharedPreferences` persistence; fake stars removed |
| F-09 | High | Level data inconsistent: birds+insects share one world (duplicate stage numbers 1-5/1-4), Cosmic has 1 level | 6 worlds, 27 levels, unique ordered stages |
| F-10 | High | Changing paper in Doodle Pad **wiped the drawing**; window resize recreated engine and lost art | Paper is a separate layer; fixed logical canvas independent of screen size |
| F-11 | High | Artwork never saved (README promised it) | Auto-save/restore PNG per level + doodle |
| F-12 | High | Bucket fill leaked through anti-aliased outlines, halos remained, 2x full-bitmap copy per tap | Boundary mask (dark core) + precomputed region labels: fill is one array pass |
| F-13 | Medium | Touch targets 30–38 dp (kids need >= 48 dp); 9-12 sp labels | Min 52 dp targets, larger type, scrollable dock for 600 dp tablets |
| F-14 | Medium | No Back handling, kiosk state not tracked (`isKioskActive` plain var) | `BackHandler`, state read from `ActivityManager.lockTaskModeState` |
| F-15 | Medium | Parent gate needs soft keyboard | Number pad dialog |
| F-16 | Medium | Duplicate screens (`DrawingStudioScreen` / `CustomCanvasScreen` ~90 % identical) | One `StudioScreen` for both modes |
| F-17 | Low | `strings.xml` mojibake, `allowBackup=true`, `kotlinOptions` deprecated DSL, unused deps | Cleaned |
| F-18 | Low | Animations were minimal (rotating sun, 25 timed particles, one bobbing kitten) | See §5 |

---

## 3. Architecture

```mermaid
graph TD
  UI[Compose UI: Map / Studio / Dialogs] --> State[StudioState + MascotState + ParticleField]
  UI --> Engine[CanvasEngine]
  Engine --> Layers[Colour layer ARGB + SnapshotHistory]
  Engine --> Art[RasterArt: line-art overlay + RegionMap]
  Templates[ArtTemplates: vector Shapes] --> Art
  UI --> Repo[LevelRepository]
  Repo --> Prefs[(SharedPreferences)]
  Engine --> Store[ArtStore: PNG files]
  UI --> Kiosk[KioskManager + Parent Gate]
```

* **Rendering layers (bottom → top):** Paper (procedural, own GPU layer) → Colour layer (transparent bitmap: brush, fill, stamps, eraser) → Line-art overlay (never erasable) → Particles.
* **Logical canvas:** fixed **1280 x 960** (4:3 sheet), letter-boxed on any tablet; touch coordinates are mapped, so rotation/resizing never loses work.
* **Region map:** line art is rasterised once (white fill + black stroke, painter's order). Dark pixels = boundary; scanline labelling gives a `ShortArray` of region ids. Bucket fill = paint every pixel of one id. Score = painted pixels / all non-outside region pixels.
* **Doodle mode** has no art: bucket does a tolerance flood fill on the colour layer so kids can fill shapes they drew.
* **Memory budget:** colour 4.9 MB + overlay 4.9 MB + labels 2.5 MB + up to 8 undo snapshots 39 MB ≈ **52 MB**.

### 3.1 Worlds and unlock rules (R-1…R-3)

| World | Pictures | Stars to open |
|-------|----------|--------------|
| Safari Explorers | Turtle, Lion, Elephant, Panda, Koala, Giraffe | 0 |
| Sky Friends | Parrot, Owl, Duckling, Flamingo, Hummingbird | 6 |
| Enchanted Garden | Sunflower, Rose, Cactus, Oak, Strawberry | 11 |
| Tiny Critters | Butterfly, Bee, Ladybug, Snail | 16 |
| Chibi & Friends | Kitten, Puppy, Unicorn | 20 |
| Cosmic Voyage | Rocket, Planet, UFO, Robot | 23 |

Thresholds equal "every earlier picture finished with >= 1 star", so a child can always progress
by completing pictures; extra stars are a bonus, never a wall.

* R-1 a world is open when `totalStars >= requiredStars`.
* R-2 first picture of an open world is open; picture *n+1* opens when picture *n* has >= 1 star.
* R-3 stars never decrease (best score kept).

### 3.2 Scoring (R-4)
`fraction = painted / pictureArea`. **3 stars >= 0.80, 2 stars >= 0.50, 1 star >= 0.15**, below 0.15 the picture is *not* completed and the mascot encourages the child.

---

## 4. Tools

Pencil (grainy graphite), Crayon (waxy texture), Marker (solid), Paint brush (soft airbrush), Rainbow sparkle (cycling hue + glitter), **Stamps** (star, heart, flower, paw, smile, moon — drag to leave a trail), Bucket, Eraser, Undo / Redo (8), Clear. 12 colours + rainbow, 4 sizes (8/16/28/46 px).

---

## 5. "Alive" animation requirements (A-1…A-9)

| ID | Requirement |
|----|-------------|
| A-1 | **Particle field** (pooled, no per-frame allocation, frame-clock driven, sleeps when idle): stars, hearts, sparkles, confetti with gravity, spin, twinkle; emitted along the stroke, on fill (ring burst), on stamp, on completion (confetti + fireworks) |
| A-2 | **Sun mascot**: rotating, pulsing rays, breathing face, random blinking, pupils follow the finger, mouth opens and a bounce plays when the child paints |
| A-3 | **Kitten mascot**: bobbing, wagging tail, twitching ears, blinking, eyes track the finger, paw wave + jump on fill/complete |
| A-4 | **Ambient world backgrounds**: drifting clouds + flapping birds (Sky), falling petals (Garden), fireflies (Critters), floating hearts/stars (Chibi), twinkling stars + shooting star (Cosmic) |
| A-5 | **Map**: nodes bob with staggered phase, next level pulses a ring and bounces, star counter counts up, doodle button wiggles |
| A-6 | **Buttons** squash-and-spring on press (`bouncyClickable`) with haptic tick |
| A-7 | **Completion**: stars pop in sequence with overshoot spring + shine, confetti rain |
| A-8 | **Screen transitions**: scale + fade between Map ↔ Studio ↔ Doodle |
| A-9 | Animation must stay at display frame-rate on a mid tablet: no recomposition per frame, particle cap 240, ambient items <= 24 |

---

## 6. Tablet-only & offline specification

* **T-1** `requiresSmallestWidthDp=600`, `largeScreens/xlargeScreens` only, `uses-feature touchscreen required`, landscape (`sensorLandscape`).
* **T-2** Runtime guard: if `smallestScreenWidthDp < 600` show "TinyPalette is made for tablets" and no app content.
* **O-1** No `INTERNET`, no `ACCESS_NETWORK_STATE`; `tools:node="remove"` guards against library merges.
* **O-2** No dependency that performs I/O over the network; fonts, art, sound are in-APK / procedural.
* **O-3** `usesCleartextTraffic=false`, backups and cloud transfer disabled.

---

## 6b. Sound, vibration and Animal Park (X-1…X-6)

* **X-1** Background music loops on every screen, one tune per world (key, tempo and instrument differ). It is synthesised in code, so there is no audio file and no network.
* **X-2** Music is silent while the app is hidden, resting or charging, and cross-fades when the world changes.
* **X-3** Each tool has its own sound and vibration: pencil, crayon, marker, brush, sparkle (rising notes), stamp (thump), bucket (glug then chime), eraser. Moving strokes are throttled so they feel like texture, not a buzz.
* **X-4** Every kid button plays a soft tap. Finishing a picture plays a cheer and a vibration pattern.
* **X-5** One music-note switch on the map turns music, effects and vibration on or off together. The choice is remembered. `VIBRATE` is the only permission added.
* **X-6** Animal Park (the **Play** button): all six animals are always there. Tapping one makes it hop, speak in its own voice (woof, meow, tweet, squeak, blub, boop), show a speech bubble, throw hearts and vibrate. The buddy on the map does the same.

---

## 7. Parent gate & kiosk
Shield button → maths question + number pad → toggles Android Lock Task (screen pinning). State read from `ActivityManager`. Optional launcher (HOME) category so the tablet can boot straight into TinyPalette.

---

## 8. Acceptance criteria

| ID | Criterion | Verified by |
|----|-----------|-------------|
| AC-1 | `gradlew assembleDebug testDebugUnitTest` succeeds with 0 failures | build |
| AC-2 | Every one of the 27 levels resolves to a template | `ArtTemplatesTest` |
| AC-3 | Level unlock/persistence rules R-1…R-3 | `LevelRepositoryTest` |
| AC-4 | Scoring thresholds R-4 | `ScoringTest` |
| AC-5 | Region labelling separates enclosed areas and flags outside | `RegionMapTest` |
| AC-6 | Flood fill tolerance/barrier correct, no stack overflow on full canvas | `FloodFillTest` |
| AC-7 | Undo/redo restores exact snapshots, depth capped at 8 | `SnapshotHistoryTest` |
| AC-8 | APK manifest has **no** network permission | `apkanalyzer manifest permissions` |
| AC-9 | App installs and runs on a **tablet** AVD; map, studio, doodle reachable; strokes and fills draw | emulator screenshots |
| AC-10 | Phone-size window shows the tablet-only screen | UI guard (T-2) |
| AC-11 | Session limit, 30-min rest, grown-up override, natural-break reset, clock-rollback safety | `SessionGuardTest` |
| AC-12 | A world's pet is earned only when every picture of it has >= 1 star; earned pets persist; buddy must be an earned pet | `PetsTest` |
| AC-13 | Bird chime is synthesised in code: non-silent, clipped-free, fades to silence | `BirdChimeTest` |
| AC-14 | Last screen encodes/decodes safely; bad data falls back to the map | `ResumeCodecTest` |
| AC-15 | Emulator: charging (`dumpsys battery set ac 1`) shows the charging screen and blocks touch; unplug releases it | emulator screenshots |
| AC-16 | Emulator: with the play limit reached the rest screen shows a countdown; grown-up gate unlocks it | emulator screenshots |
| AC-17 | Emulator: force-stop mid-painting, relaunch → same picture and colours are back | emulator screenshots |
| AC-18 | Every sound is audible, un-clipped, starts and ends near silence; every animal has its own voice and words | `AudioSynthTest` |
| AC-19 | Each world has a distinct music loop that wraps without a click, and renders identically each time | `AudioSynthTest` |
| AC-20 | Emulator: Play opens Animal Park; tapping an animal shows its speech bubble and hearts; music `AudioTrack` is playing | emulator screenshots, `dumpsys audio` |


---

## 9. Traceability (requirement → code)

| Req | Code |
|-----|------|
| layers, F-03/04/05 | `core/canvas/CanvasEngine.kt`, `ui/canvas/StudioScreen.kt` |
| F-06 | `core/canvas/SnapshotHistory.kt` |
| F-07/12 | `core/canvas/RegionMap.kt`, `FloodFill.kt`, `ArtRaster.kt`, `Scoring.kt` |
| F-02/09 | `data/vector/ArtTemplates.kt`, `data/repository/LevelRepository.kt` |
| F-08/11 | `data/repository/ProgressStorage.kt`, `data/ArtStore.kt` |
| A-1 | `ui/fx/ParticleField.kt` |
| A-2/3 | `ui/mascot/AnimatedMascotView.kt` |
| A-4/6/8 | `ui/fx/Ambient.kt`, `ui/fx/Bouncy.kt`, `MainActivity.kt` |
| T-1/2, O-1…3 | `AndroidManifest.xml`, `ui/TabletOnlyScreen.kt` |
| X-1/2 | `core/audio/MusicSynth.kt`, `core/audio/GameAudio.kt`, `MainActivity.kt` |
| X-3/4 | `core/audio/Synth.kt`, `core/audio/GameAudio.kt`, `ui/canvas/PaintGestures.kt`, `ui/fx/Bouncy.kt` |
| X-5 | `ui/fx/SoundToggle.kt`, `data/AppPrefs.kt`, `AndroidManifest.xml` |
| X-6 | `ui/pets/AnimalPlayScreen.kt`, `ui/map/WorldMapScreen.kt` |
