# 04 · Shape, Spacing, and Layout

## 1. Shape tokens

Use theme shape tokens; **do not hand-type per-component radii**. For "squircle" cards, a continuous rounded shape or `RoundedCornerShape` is acceptable; a custom smooth-corner path can replace it later without changing sizing.

| Token | Shape | Usage |
|---|---|---|
| `pill` | Fully rounded (50%, `CircleShape`) | Signature action pills, filter chips, search bar, FAB/floating pill, small badges |
| `badgeCircle` | Circle | Sparkle badge, avatar |
| `sheetTop` | 32dp top corners, 0dp bottom | Modal bottom sheets |
| `hero` | 28dp corner radius | Hero/banner card |
| `cardLarge` | 28dp | Summary/storage card, metadata panels |
| `card` | 24dp | Category cards, folder/content cards, flat tiles |
| `cardSmall` | 20dp | Compact tiles, utility tiles |
| `iconTile` | 14dp | Icon tiles inside cards/rows (or follow the containing tile's radius proportionally) |
| `bottomBar` | 28dp top corners, 0dp bottom (when floating/sheet-like) | Optional floating bottom navigation container |
| Material shape scale (if platform uses it) | `extraSmall` 8, `small` 12, `medium` 20, `large` 24, `extraLarge` 28 | Map to the token scale above |

**Elevation/shadow stance:** tonal hierarchy over shadow. Solid/Hero signature pills have **no elevation shadow** and no base-color ring. Prefer surface-container steps. If ambient shadow is used on floating chrome, use the `accentShadow` token at low alpha only.

## 2. Spacing and layout grid

- **Base grid: 4dp.** Common steps: **4, 8, 12, 16, 20, 24, 32** (use these tokens only).
- **Screen horizontal padding: 16dp** on phones (increase with window size classes on tablets/desktop; content max-width keeps primary reading comfortable).
- **Vertical gap between major sections: 20–24dp; within a section: 8–12dp.**
- **Minimum touch target: 48dp × 48dp**, even when the visible chip or icon is smaller. Expand hit area, not the visual.
- Icons: **24dp standard, 20dp inside dense rows, 18dp inside pill badges.** Use one rounded icon family with consistent stroke weight (for example local Material Symbols Rounded vectors).

## 3. Baseline component dimensions

All `min` heights are minimums that grow with font scale; never clamp text with fixed heights.

| Element | Baseline size |
|---|---|
| Top app bar (compact) | 56dp height |
| Search bar | 56dp visual height, pill shape, 16dp horizontal content padding, 28dp radius |
| Hero card | 120dp minimum height, 24–28dp radius, grows via padding/`heightIn` |
| Summary/storage card | 76dp minimum height, 28dp radius; title/value wrap via flow/wrap row |
| Category grid | 3 columns × 2 rows on phones, 10dp gaps, 24dp-radius cards; icon tile + label + small top-right static sparkle accent |
| Folder/content tile grid | 2 columns on phones, 12dp gap, 132dp minimum card height, 24dp radius; icon tile, name up to 2 lines, count subtitle, optional pin/tag indicator |
| List row | 64dp minimum height, 40–44dp colored type/icon tile, title + metadata, trailing overflow; selected = tonal highlight + check indicator |
| Filter chips | 32dp visual height, 48dp touch target, 8dp horizontal gaps, horizontally scrollable; selected = filled tonal, unselected = subtle tonal/outlined without harsh borders |
| Collection/tag chips | 48dp touch height (visual pill may be smaller) |
| Pill chips | Whole pill wraps; no text clipping |
| Signature action pill (default) | 44dp visual height, 32dp badge, `labelLarge` |
| Signature action pill (compact) | 36dp visual height, 24dp badge, `labelMedium` |
| Search field in app bar | 56dp height, tonal surface, subtle leading search icon |
| Floating action pill | Bottom-end, 16dp from screen edges, offset above bottom nav and system insets; compact or default size |
| Bottom navigation | 80dp target height plus system navigation inset; active destination gets a tonal indicator pill behind the icon |
| Modal bottom sheet | 32dp top corners, drag handle, edge-to-edge, tonal surface, scrollable content, partial expand by default and expandable for long content |
| Progress bar | Rounded caps, height per component (e.g., ~8dp inside summary cards), fill gradient `primary → tertiary`, track `surfaceContainerHighest` |
| Sparkle badge | 32dp default / 24dp compact inside pills, 18dp glyph variant inside compact glyph slots; badge sits 4–6dp from the pill's start edge |

## 4. Adaptive layout and large-text reflow

Define **pure helper functions** (tested and reused by all screens and previews) for column counts and layout variants from `fontScale` and available width. Avoid ad-hoc per-screen thresholds.

### 4.1 Breakpoints

| Context | Normal | Medium-large / narrow | High scale (includes 200%) |
|---|---|---|---|
| Category grid | 3 columns of squircle cards | 2 columns when `fontScale ≥ 1.3` or width `< 340dp` | 1 column of **horizontal tiles** (icon tile + label + sparkle) when `fontScale ≥ 1.8`; 2 horizontal columns on ≥ 600dp widths |
| Folder/content grid | 2 columns | 2 columns (names may use both lines) | 1 column when `fontScale ≥ 1.6` or width `< 320dp`; wide screens add columns by width |
| Hero actions | Side by side when they fit | `FlowRow` wraps whole pills | Pills stack as whole units; never split a label |
| Pill labels | Single line | Single line; whole pill wraps to next row | Pill body stays tall enough for the 200% label (grows via `heightIn` if needed); no mid-word breaks, clipping, or ellipsis for normal action labels |
| Bottom navigation | Four labels at normal scale | Spacing tightens | Labels capped at 1.3×, single line, no ellipsis; icons keep their size |
| Summary cards / list rows | Compact rows | Value wraps to a second line | Cards grow with `heightIn`; text wraps on word boundaries |
| Debug component gallery (if present) | All controls visible | Normal scale | Top bar, chips, and section descriptions stay at **normal scale**; only the component stage renders at 200% so controls remain usable |

### 4.2 Rules

- Single words must never break mid-word. If a label cannot fit on a line at the current column count, **reduce the column count or switch to the horizontal tile variant** before shrinking text or breaking the word.
- Do not use fixed heights for text containers; use `heightIn(min = …)` and allow rows/cards to grow.
- Primary action and navigation labels must remain fully readable at 200%. Secondary metadata may ellipsize only when a full value is available elsewhere.
- Wide windows: add columns by available width (category horizontal tiles 2 columns at ≥ 600dp; folder grid expands with width), and cap content width so lines stay readable.
- Primary content never requires horizontal scrolling on phones; horizontal scroll is reserved for chips, breadcrumbs, and preview strips.
- Text scaling behavior must be deterministic and testable through layout helpers.
- Add 200% previews for category grid, folder/content cards, signature pills, and hero card.

## 5. Window and inset handling

- Apply system bar insets to top app bars, bottom navigation, sheets, and floating pills.
- Floating pills sit above bottom navigation and system navigation insets; list content is padded so rows never hide permanently behind the floating pill or nav bar.
- Collapsing top app bars keep a fixed collapsed height (56dp) and collapse smoothly on scroll.
- Modal sheets are edge-to-edge with scrim tap, drag-down, and back dismissal. If an operation is in progress, keep progress visible (in-sheet or persistent operation card) rather than losing it on dismiss.
