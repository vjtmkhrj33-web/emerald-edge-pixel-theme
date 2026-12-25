# Emerald Edge — Pixel 10 Pro XL + Nova Prime Theme

A custom-built, Google-inspired **Dark & Green** Android theme studio APK, native widget suite, Lines-style icon pack, and paired `1344 × 2992` wallpapers tailored for the **Pixel 10 Pro XL** and **Nova Launcher Prime**.

![Emerald Edge Preview](emerald_edge_v2_preview.png)

## Features
- **Scrollable Vertical Dock Widget (`VerticalDockWidgetProvider` / `VerticalDockService`)**: Place a vertically scrollable dock anywhere on your Nova home screen, with an in-app Dock Manager to **add, remove, reorder**, adjust **icon size (`28–56 dp`)**, and toggle a frosted dark pill background.
- **Vertical Persistent Search Bar (`VerticalSearchWidgetProvider`)**: Mimics the Pixel/Nova horizontal search bar vertically (`Google G`, `Voice Mic`, `Gemini`, `Play Store`, `Google Lens`) with toggles.
- **Emerald Edge Clock Widget (`EmeraldEdgeWidgetProvider`)**: Minimal Pixel-style clock, `#D1FAE5` mint-pill badge, and date.
- **Lines-Style Icon Pack (`appfilter.xml`)**: Custom white & mint (`#A7F3D0`) minimalist line-art icons mapped to **142 exact Pixel 10 Pro XL `ComponentInfo`s** for Nova Launcher (`Look & feel → Icon style → Emerald Edge`, with *Reshape legacy icons* OFF).
- **Wallpapers Studio**: Includes paired `1344 × 2992` Home & Lock wallpapers (`emerald_edge_home_1344x2992.png`, `emerald_edge_lock_1344x2992.png`), a 1-tap **Pure OLED Black (`#000000`)** preset, and a **Gallery Wallpaper Picker** with *Home Only* mode to preserve **Muviz Edge** AOD watches.
- **Ecosystem Hub**: Quick-launch integration for **Muviz Edge**, **OneStyle Widgets**, and **Nova Launcher**.

## Repository Structure
- `apk/` — Full Android source (`MainActivity`, `DockLaunchActivity`, `VerticalDockService`, `VerticalDockWidgetProvider`, `VerticalSearchWidgetProvider`, `EmeraldEdgeWidgetProvider`, `IconRegistry`, XML layouts, `appfilter.xml`, and `drawable-nodpi/` assets)
- `wallpapers/` — `1344 × 2992` Home & Lock PNGs
- `widgets/` — `EmeraldEdge_Pixel.kwgt`
- `EmeraldEdgeTheme.apk` — Pre-built, signed v3.4 APK
- `Nova_Prime_Setup_Guide.md` — Setup checklist
