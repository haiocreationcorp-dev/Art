# TinyPalette 🎨 — Dedicated Kid Coloring OS / Tablet App

> **Spec-Driven Development (SDD)**: Architected specifically for dedicated Android tablets in offline classroom or home environments.

---

## 🌟 Key Features

1. **Kindle-Style Dedicated Tablet Experience**:
   - 100% Offline with zero internet permissions.
   - Built-in **Parents & Teachers Gate** with **Android LockTask / Screen Pinning** to prevent switching apps.
   - Landscape-locked sticky immersive full screen.

2. **Ultra-Low Memory & Storage Footprint**:
   - **Vector Line Art Engine**: Algorithmic vector paths instead of multi-megabyte raster images. 0 KB image storage bloat and crystal-clear outlines on any screen DPI.
   - **Dual-Layer Canvas Architecture**:
     - *Top Layer*: Crisp vector line art outlines.
     - *Bottom Layer*: Hardware-accelerated bitmap canvas for fills, crayons, markers, and sparkle brushes.
   - **Non-Recursive Scanline Flood Fill**: Instant tap-to-fill with bounded memory stack and no stack-overflow risk.
   - **Compact Undo/Redo Pool**: Circular buffer capped at 8 history steps to prevent RAM spikes.
   - **Total APK Payload**: ~12 MB | **Runtime RAM**: < 50 MB (fits comfortably in 1 GB available storage).

3. **Candy-Crush Style Progression & Dynamic UI Theming**:
   - 5 Themed Worlds:
     - 🦁 **Safari Explorers** (Animals)
     - 🌻 **Enchanted Garden** (Plants & Flowers)
     - 🦋 **Tiny Critters** (Insects)
     - 🐱 **Chibi & Friends** (Anime & Fantasy)
     - 🚀 **Cosmic Voyage** (Space & Tech)
   - Dynamic UI Chrome that shifts colors based on active world.
   - Star rating system (1–3 stars based on coloring completeness).

4. **Kid-Centric Tools & Mascots (Matching UI Reference)**:
   - **Reference Card** preview with left/right toggle arrows.
   - **Animated Mascots**: Radiant smiling sun with spinning rays + peeking kitten companion in the canvas corner.
   - **Tools**: Smooth Brush, Jitter Crayon, Rainbow Sparkle Magic Brush, Bucket Fill, Smart Eraser, Undo, Redo, Clear.
   - **Color Dock**: 12 vibrant kid swatches + Rainbow sweep gradient + 3 brush sizes.

---

## 🏗️ Project Structure

```
TinyPalette/
├── SPEC.md                                     # Spec-Driven Development Blueprint
├── app/
│   ├── src/main/
│   │   ├── AndroidManifest.xml                 # Immersive, Kiosk-compatible configuration
│   │   └── java/com/tinypalette/app/
│   │       ├── MainActivity.kt                 # Fullscreen controller & routing
│   │       ├── core/
│   │       │   ├── canvas/
│   │       │   │   ├── CanvasEngine.kt         # Dual-layer bitmap + vector compositor
│   │       │   │   ├── ScanlineFloodFill.kt    # Non-recursive fast flood fill
│   │       │   │   ├── ToolType.kt             # Tool definitions
│   │       │   │   └── UndoRedoBuffer.kt       # Low-RAM circular snapshot buffer
│   │       │   ├── theme/
│   │       │   │   ├── WorldTheme.kt           # 5 World color palettes
│   │       │   │   ├── ThemeState.kt           # Dynamic Compose theme provider
│   │       │   │   └── ColorPalettes.kt        # 12 vibrant swatches & brush sizes
│   │       │   └── kiosk/
│   │       │       └── KioskManager.kt         # Screen pinning & lock task mode
│   │       ├── data/
│   │       │   ├── model/Level.kt              # Level & Progress data structures
│   │       │   ├── repository/LevelRepository.kt# Progression, unlocks & stars
│   │       │   └── vector/VectorPathTemplates.kt# Scalable vector line art (Turtle, Cat, etc.)
│   │       └── ui/
│   │           ├── canvas/
│   │           │   ├── DrawingCanvasView.kt    # Main studio screen (matching mockup)
│   │           │   ├── ReferenceCardView.kt    # Reference sample card
│   │           │   └── ToolDockView.kt         # Tools card & Bottom color bar
│   │           ├── map/WorldMapScreen.kt       # Candy-Crush winding level map
│   │           ├── dialogs/
│   │           │   ├── LevelCompletedDialog.kt # Cheerful star victory popup
│   │           │   └── ParentLockDialog.kt     # Math-gated parent / kiosk unlock
│   │           └── mascot/AnimatedMascotView.kt# Smiling Sun & Peeking Kitten
│   └── src/test/                               # Unit test suite
```
