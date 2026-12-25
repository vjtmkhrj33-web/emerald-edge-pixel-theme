# Emerald Edge — Pixel 10 Pro XL + Nova Prime Theme Guide

Custom-built **Google-inspired Dark & Green** setup for **Pixel 10 Pro XL (1344 × 2992)**, designed to look stock-refined while giving you a one-handed **vertical right-edge icon rail** and keeping all your existing **Nova Prime gestures untouched**.

---

## What's in This Bundle

| Asset | File | Purpose |
|---|---|---|
| **Home Wallpaper** | [emerald_edge_home_1344x2992.png](file:///c:/PROJECTS/pixel-nova-theme/wallpapers/emerald_edge_home_1344x2992.png) | Native `1344 × 2992` dark-emerald fern macro with dark right-edge & upper-left negative space |
| **Lock Wallpaper** | [emerald_edge_lock_1344x2992.png](file:///c:/PROJECTS/pixel-nova-theme/wallpapers/emerald_edge_lock_1344x2992.png) | Paired `1344 × 2992` lock screen wallpaper with calm bokeh in the upper third for the Pixel clock |
| **KWGT Widget** | [EmeraldEdge_Pixel.kwgt](file:///c:/PROJECTS/pixel-nova-theme/widgets/EmeraldEdge_Pixel.kwgt) | Left-center weather + mint-pill clock (`19° clear sky`, humidity/wind, `07:11 PM` pill, date) |

---

## Step 1: Apply the Paired Wallpapers

1. Copy both PNG files from `wallpapers/` to your Pixel 10 Pro XL (`Downloads` or `Pictures/Wallpapers`).
2. Long-press your home screen (or open **Wallpaper & style**):
   - Set **`emerald_edge_home_1344x2992.png`** as **Home screen**.
   - Set **`emerald_edge_lock_1344x2992.png`** as **Lock screen**.
3. In **Wallpaper & style → Lock screen**:
   - Choose the **minimal/stock Pixel clock** and pick the **dark emerald / sage green** Material You color swatch so the lock screen matches your home screen seamlessly.

---

## Step 2: Configure Nova Prime (Vertical Rail, Gestures Untouched)

> [!NOTE]
> Do **not** reset or alter **Nova Settings → Gestures & inputs** — all your existing swipes, double-taps, and pinch gestures stay exactly as you configured them.

1. **Disable the Horizontal Dock** (so the vertical rail owns the full height):
   - `Nova Settings → Home screen → Dock → Enable` → **OFF**
2. **Set Up the Vertical Rail Grid**:
   - `Nova Settings → Home screen → Desktop grid` → **`9 × 6`** (or `10 × 6` if you want 9–10 icons in the rail)
   - Turn **Subgrid positioning** → **ON**
   - `Padding`: **Width = Medium**, **Height = Small**
3. **Apply Minimalist Line Icons**:
   - Install **Lines** (or **Lines Free / Lines Pro**) from the Play Store.
   - `Nova Settings → Look & feel → Icon style → Icon theme` → select **Lines**.
   - `Nova Settings → Home screen → Icon layout`:
     - **Icon size**: `85%`–`90%`
     - **Label**: **OFF**
4. **Place Your Vertical Rail Shortcuts**:
   - Drag your favorite 8–9 apps into the **rightmost column** (column 6), stacked vertically from top to bottom.
5. **Status Bar & Search**:
   - `Nova Settings → Look & feel → Show notification bar` → **ON**, **Transparent notification bar** → **ON**, **Dark icons** → **OFF** (keeps status bar icons crisp white).

---

## Step 3: Import the Emerald Edge KWGT Widget

1. Copy **`EmeraldEdge_Pixel.kwgt`** to your phone.
2. Long-press the **left-center** area of your Nova home screen → **Widgets → KWGT** (pick a `4 × 2` or `4 × 3` widget and resize it to sit cleanly in the left-center dark bokeh zone).
3. Tap the blank KWGT widget → **Load Preset** (folder icon at top) → **Import** → select **`EmeraldEdge_Pixel.kwgt`** → **Save**.

### Color Palette Reference
- **OLED Shadow / Base:** `#020805`
- **Mint Condition Text:** `#A7F3D0`
- **Mint Pill Background:** `#D1FAE5`
- **Deep Emerald Pill Text:** `#064E3B`
- **Detail / Date Text:** `#D1D5DB` / `#E5E7EB`
