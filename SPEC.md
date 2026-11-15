# SPEC-001: TinyPalette (Dedicated Kids Coloring OS/App)
**Architecture & Functional Specification for Offline Low-Spec Android Tablets**

---

## 1. Executive Summary & Vision

### 1.1 The Concept
**TinyPalette** is a dedicated, distraction-free coloring and creative development application for Android tablets. Functioning conceptually like an **"Amazon Kindle for Art"**, it turns any Android tablet into a single-purpose digital canvas for kids.

### 1.2 Core Constraints & Hardware Envelope
| Metric | Constraint | Target Architecture Decision |
|---|---|---|
| **OS Target** | Android 8.0+ (API Level 26+) | Wide hardware compatibility on legacy & budget tablets |
| **Available Storage** | 1.0 GB – 1.4 GB total available on device | App payload + asset pack < **30 MB** (uses vector line art instead of raster images) |
| **Active RAM Budget** | Low RAM budget (< 100 MB active heap) | Hardware-accelerated custom `Canvas` drawing with single reusable bitmap buffer |
| **Network Dependency** | **100% Offline** | Zero network calls, zero external SDKs, zero telemetry |
| **Distraction-Free** | Student / Classroom safe | Native Android **Lock Task Mode (Kiosk Mode)** support |

---

## 2. Technical Stack & Architecture

### 2.1 Architecture Overview
- **Language**: Kotlin 2.x
- **UI Framework**: Android Jetpack Compose + Custom Hardware Accelerated `Canvas` / `SurfaceView`
- **Graphics Pipeline**: Vector Path Rasterizer + Scanline Flood Fill Engine
- **Local Persistence**: Jetpack DataStore / Room SQLite (ultra-lightweight, < 200 KB DB footprint)
- **Audio Engine**: Android `SoundPool` for low-latency tactile audio feedback (clicks, pops, cheerful chimes)

```mermaid
graph TD
    UI[Jetpack Compose UI & Dynamic Theme Controller] --> Engine[Canvas Drawing & Flood Fill Engine]
    Engine --> Buffer[Dual Layer Bitmap Buffer: LineArt + ColorLayer]
    UI --> LevelMgr[Level & Progression Manager]
    LevelMgr --> DataStore[Local Persistence: Room/DataStore]
    UI --> Kiosk[Kiosk / LockTask Manager]
```

---

## 3. Core Features & Gamification Engine

### 3.1 Dual-Layer Drawing & Coloring Engine
1. **Line-Art Layer (Top / Vector Mask)**:
   - Vector-based SVG / Android Vector Drawable line art outlines.
   - Guaranteed sharp lines at any tablet resolution with zero pixelation and near-zero file size (~5–15 KB per artwork).
2. **Color Layer (Bottom Bitmap)**:
   - User paint buffer where brushes and bucket fills are applied.
   - Allows coloring without destroying or drawing over black outline vectors.
3. **Drawing Tools**:
   - **Smart Bucket Fill**: Fast Scanline Flood-Fill algorithm constrained inside vector boundaries.
   - **Kid Brushes**: Crayon / Chalk / Smooth Marker / Sparkle Brush with variable radius.
   - **Smart Eraser**: Erases only color layer, keeps black line art intact.
   - **History Buffer**: 10-step memory-efficient circular Undo/Redo stack.

### 3.2 Candy-Crush Style Progression & Level Worlds
Artworks are organized into progressive "Worlds". Completing stages unlocks subsequent levels and earns 1–3 stars based on coloring completeness.

| World | Category | Dynamic UI Theme | Unlock Condition |
|---|---|---|---|
| **World 1: Safari Explorers** | Animals (Lion, Turtle, Elephant, Panda) | Jungle Green & Sunny Yellow | Starting World (Free) |
| **World 2: Enchanted Garden** | Plants & Flowers (Sunflower, Rose, Cactus, Tree) | Blossom Pink & Leaf Mint | 15 Stars |
| **World 3: Tiny Critters** | Insects (Butterfly, Ladybug, Honeybee, Snail) | Amber Honey & Sky Cyan | 30 Stars |
| **World 4: Chibi & Friends** | Cute Anime / Kids / Fantasy (Chibi Knight, Fairy, Cat Girl) | Pastel Lilac & Sunset Peach | 45 Stars |
| **World 5: Cosmic Voyage** | Space & Robots (Rocket, Planet, Astro-Pup, Mech) | Deep Galaxy Indigo & Neon Cyan | 60 Stars |

### 3.3 Dynamic Theme Adaptation
The entire UI chrome (toolbars, buttons, background scenery, decorative mascots) shifts colors smoothly to match the current selected world theme, keeping the experience vibrant and fresh.

### 3.4 Reference & Guidance Panel (As shown in Reference UI)
- **Side Reference Card**: Displays a mini colored sample image with toggleable hints.
- **Color Matching Aid**: Optional highlight on the color palette indicating recommended colors for each section.
- **Free Drawing Mode**: Blank canvas toggle for freehand creativity without predefined lines.

---

## 4. Kid-Centric Creative Features

1. **Animated Mascot Companion**: Responsive mascot (e.g., Happy Kitten / Sunny Bear) in the UI corner that cheers on milestones and winks on tool taps.
2. **Magical Sparkle / Rainbow Color Mode**: Special multi-hue paintbrush that shifts colors on every stroke.
3. **Sticker Stamp Tool**: Add cute decorative stickers (stars, hearts, paw prints) onto the finished piece.
4. **Artwork Gallery & Export**: Local gallery storage using compressed WebP (< 100 KB per artwork) with sharing/saving to device storage.
5. **Kiosk / Parent Lock**:
   - Optional PIN protection to exit to Android launcher.
   - Screen Pinning / Lock Task to prevent switching to YouTube or games.

---

## 5. Implementation Roadmap & Milestones

```mermaid
gantt
    title TinyPalette Development Plan
    dateFormat  YYYY-MM-DD
    section Phase 1: Foundation
    Project Scaffolding & Gradle Setup   :p1_1, 2026-11-13, 1d
    Design Tokens & Dynamic Theme Engine :p1_2, after p1_1, 1d
    section Phase 2: Drawing Core
    Dual-Layer Canvas Engine              :p2_1, after p1_2, 2d
    Scanline Flood Fill & Brush Tooling  :p2_2, after p2_1, 2d
    Undo/Redo & Save System              :p2_3, after p2_2, 1d
    section Phase 3: Game Progression
    Level Map & World Categories         :p3_1, after p2_3, 2d
    Vector Artwork Catalog & Reference UI:p3_2, after p3_1, 2d
    Reward System & Mascot Animations    :p3_3, after p3_2, 1d
    section Phase 4: Kiosk & Polish
    LockTask / Kiosk Mode Integration    :p4_1, after p3_3, 1d
    Memory & Performance Optimization   :p4_2, after p4_1, 1d
```
