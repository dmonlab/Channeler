# 05 · Component Library

## 0. Shared component contract

Every reusable component should:

- Consume active theme roles / resolved signature palette; **no literal colors**, no hardcoded screen margins, no ad-hoc radii or type sizes.
- Accept `modifier` and size/placement from the parent.
- Expose semantics (role + clear label) for interactive controls; mark decorative shimmer, dots, gloss, sparkle, and background art as non-semantic.
- Use `heightIn(min = …)`, never fixed heights for text containers, with a minimum 48dp interactive area where tappable.
- Support disabled state with a clear visual + accessibility explanation where applicable; disabled controls do not animate signature fills.
- Include previews for light, dark, dynamic on/off (where relevant), and 200% text scale. Ship a debug component gallery as the visual contract.

Recommended build order: sparkle badge → signature action pill → hero card → cards/chips/rows → navigation → sheets/dialogs → states.

---

## 1. Signature action pill (`SignaturePill`)

The single most recognizable component. Reserved for the 1–2 most important actions on a surface (hero actions, floating action pill, sheet smart actions).

### 1.1 Anatomy

```text
╭──────────────────────────────────────────────╮
│  ( ✦ )   Primary action label                │
╰──────────────────────────────────────────────╯
   circular badge     label: labelLarge / labelMedium Medium
   with 4-point       colored for active palette; vertically centered
   multi-color star
```

| Variant | Visual height | Badge | Label | Use |
|---|---|---|---|---|
| Default | 44dp | 32dp | `labelLarge` | Hero actions, FAB/floating pill, sheet actions |
| Compact | 36dp | 24dp | `labelMedium` | Smart utilities rows, dense action bars |

Both sit inside a minimum **48dp** interactive area and grow via `heightIn` if 200% labels need more height. Badge is vertically centered, 4–6dp from the start edge; label starts 6–10dp after the badge with 14–18dp end padding. Label never wraps to multiple lines inside a single pill; the **whole pill wraps** to the next row in a flow layout.

### 1.2 Styles

| Style | Fill | Label | Motion |
|---|---|---|---|
| **Hero** | Static fallback hero fill: dark `#533B49 → #765267 → #8A5C73`; light `#EAD9F8 → #F3E8FD → #C58AF9`. Dynamic: direct scheme roles `surfaceContainerHighest → primaryContainer → tertiaryContainer`. | Static dark `#F5EBF0`; static light `#3F2A37`; dynamic: first passing on-role (see [`02-color-system.md`](02-color-system.md#52-label-contrast-algorithm-dynamic-mode)). | Ambient star-grid shimmer + static-only top gloss |
| **Solid** | Static fallback solid fill: dark `#3F2A37 → #533B49 → #765267`; light `#EAD9F8 → #F3E8FD → #C58AF9`. Dynamic: same direct scheme roles as Hero. | Same as Hero | Ambient star-grid shimmer + static-only top gloss |
| **Tonal** | Plain active-scheme `primaryContainer` | `onPrimaryContainer` | Static, no shimmer |
| **Disabled** | Plain static `onSurface`-derived low-contrast body; clearly disabled | Lower-contrast label | Static, no shimmer |

Enabled Solid/Hero pills in static mode add a color-only **static top gloss**: `#FFFFFF` at 14% alpha fading to transparent across the top edge. Dynamic mode has **no gloss**.

### 1.3 Layer order (back to front)

1. **Clipped pill body** containing the halftone fill.
   - **Enabled Solid/Hero:** upright stars on a fixed 45°-rotated lattice with a flowing energy field (full contract in [`06-motion-haptics.md`](06-motion-haptics.md#3-signature-shimmer-contract)).
     - Grid: 7dp default / 6dp compact cells; screen-upright concave four-point stars; tip radius 0.04–0.54 of a cell driven by the energy field, hard-capped at **0.58 cell**; stars stay upright and whole, never rotate; bell-curve bubble displacement is capped at 0.48 cell so stretched neighbors stay below the arm-crossing limit, never merging into checkerboards.
     - Flow: two slow traveling distortion bubbles with Gaussian bell-curve falloff swell/brighten stars and stretch local spacing radially outward; stars outside the bubbles mostly disappear (energy/visibility 0). No global coherent warp, liquid overlay, caustic shapes, or extra surface layers.
     - Touch: **ignores taps entirely** — no dimple, release wave, outward push, or touch-origin tracking.
     - Reduced motion: when OS animators are disabled, freeze to a static star grid; keep functionality, press scale, and haptic behavior. The fallback renderer itself stays fully animated (it is not the reduced-motion path).
   - **Edge translucency + gradient fade:** rounded-pill two-zone soft edge over a 7dp/6dp band: fill alpha **0 at the exact boundary → ~0.55 across a 1.5dp outer feather → 1.0 by the inner edge** (`outer*0.55 + inner*0.45`). No base-color ring, no elevation shadow. Edge stars shrink to 50% radius and fade with the same opacity curve. Shader path writes alpha per pixel and premultiplies RGB; fallback accumulates ~14 concentric rounded layers with the same curve plus per-star SDF factors.
   - **Whole-star modulation + text-zone readability:** evaluate all per-star fields (ambient energy, edge factor, measured label mask) **once at each star's cell center** and apply uniformly to the entire star. Stars are never half-shrunk/half-faded at mask boundaries. Measure the label rect (+4dp pad, 8dp feather) and attenuate whole stars inside it: energy −40%, max size −38%. **No background aura, scrim, or rectangular shape behind text.** Only background gradient/flow and fill alpha stay per pixel. Light labels on dark fills may keep a subtle glyph-shaped shadow from the active base role (≈1dp offset, ≈3dp blur, ~58% alpha); dark labels get none.
2. **No readability scrim/panel/aura.** Label contrast comes from a passing on-role ≥ 4.5:1 over sampled fill/ambient/edge states plus whole-star attenuation. Static labels: `#F5EBF0` dark fallback, `#3F2A37` light fallback, both verified ≥ 4.5:1.
3. **Gloss/stardust:** Tonal/disabled stay plain static. Enabled Solid/Hero have no stardust particles or separate dynamic overlay; the grid energy field is the only texture. Static-only top gloss as above; no gloss in dynamic mode. No Approach-1 perimeter glow layered on top.
4. **Sparkle badge:** circular disc + four-lobe four-point sparkle vector (Coral TL, Gold TR, Mint BR, Iris BL in static fallback; dynamic: `surfaceContainerLowest` disc with `primary`/`tertiary`/`secondary`/`onSurfaceVariant` lobes). Native multi-stop gradient, never a blank disc or single center radial blob. Drawn as vector/Canvas path, never raster images.
5. **Label:** active label color, medium weight, vertically centered, never all-caps.

### 1.4 Interaction and sizing rules

- Rest scale `1f`; pressed scale `0.95f` animated with `pressSpring`; release returns with gentle overshoot.
- Trigger one light confirm haptic on press/confirm. Do not vibrate on scroll or chip toggles.
- Ripple is clipped to the pill fill and subtle so the star grid remains visible.
- No layout shift when loading: a loading state may swap the start badge for a small progress indicator but preserves pill dimensions.
- Labels wrap as whole pills in a flow layout / wrapping row; no mid-word breaks; stack pills vertically when a row would clip.
- Expose button role + clear label. Disabled/enabled state is never communicated by color alone (press scale, haptic, disabled styling/alpha too).
- Suggested API: `SignaturePill(text, onClick, modifier, enabled, compact, style, interactionSource)` where `style ∈ {Hero, Solid, Tonal}`.

---

## 2. Sparkle badge and glyph

- **`SparkleBadge`:** circular disc behind the four-point sparkle. 32dp default / 24dp compact inside pills; also used as the app-bar brand mark (circular badge + wordmark). Static fallback: pure white disc + Coral TL / Gold TR / Mint BR / Iris BL lobes (gradient order Coral → Gold → Mint → Iris). Dynamic: `surfaceContainerLowest` disc + `primary` TL / `tertiary` TR / `secondary` BR / `onSurfaceVariant` BL.
- **`SparkleGlyph`:** standalone same four-lobe star used as small accents on cards and inside the hero card; **same lobes everywhere, no special on-brand variant**. One small static accent per category/content card at top-right. Never continuously animated.
- Composite lobes by clipping a four-lobe radial/multi-stop gradient to the vector path; avoid a single center radial that collapses the star into one blob. Draw as vector/Canvas path. Lobe contrast against disc ≥ 3:1. Decorative only: no semantics.

---

## 3. Hero / banner card

- Static linear-gradient background, minimum 120dp height, 24–28dp radius (use `hero` 28dp), **no glow, stardust, particles, texture overlays, or large illustrations**.
- Static fallback: dark gradient `#6B4B5D → #533B49 → #3F2A37` with `#F5EBF0` content; light gradient `#F3E8FD → #EAD9F8 → #DDC6F3` with `#3F2A37` content.
- Dynamic: static **two-stop** `primaryContainer → secondaryContainer` (no pale tertiary edge) with the first passing scheme on-role from `[onPrimaryContainer, onSecondaryContainer, onSurface]`; no glow/particles.
- Content: short live deterministic status line (for example `18 loose items in Downloads` or `Everything is tidy in Downloads`), plus 1–2 `SignaturePill` actions side by side when width permits; a wrapping flow layout wraps whole pills at larger text scales. Never duplicate the hero's accent blob as another decorative layer.
- Optional small `SparkleGlyph` uses active lobes. Card grows with content via padding/`heightIn`, never a fixed height.

---

## 4. Search pill bar

- Pill-shaped, 56dp visual height (grows at large font scale), tonal surface, subtle leading search icon, 16dp horizontal content padding.
- Placeholder is an honest, concrete description (for example `Search items, folders & tags`). Typing filters immediately (debounce only when needed for real storage). Distinguish inline results state vs pushed results route consistently; do not navigate away on the first keystroke.
- Includes a tonal icon-button helper for leading/trailing actions. In search mode, replace title area with the field and a full-width close/back affordance; keep active query in screen state.

---

## 5. Summary / storage card (metric + progress)

- Tonal rounded card, minimum 76dp height, `cardLarge` 28dp radius.
- Primary line: title + value (for example `Internal Storage` and `128 GB (68% used)`). Title/value wrap through a flow/wrap row at large font scale.
- Linear progress: rounded caps, gradient fill `primary → tertiary` from the active scheme on `surfaceContainerHighest` track, animated with `standardSpring` (non-bouncy). **The fill fraction must equal the exact value (`used / total`) and match the displayed percentage**; unit-test the fraction.
- Tapping opens the corresponding detail/settings surface. No fake controls ("clean now"). Critically-full state may switch fill to `error` at a documented threshold only.

---

## 6. Category squircle card + adaptive grid

- 24dp-radius squircle card with: icon tile (uses `onContainer` at 10% alpha behind icon), category label, and one small top-right static `SparkleGlyph` accent.
- Colors resolve from the signature palette by category slot; the card never hardcodes colors. Dynamic on uses the six direct scheme role pairs; dynamic off uses the fixed mineral-pastel pairs. Toggling dynamic re-themes tiles in place with no layout change.
- Adaptive category grid: 3 columns × 2 rows normal, 10dp gaps; 2 columns at `fontScale ≥ 1.3` or width `< 340dp`; single column of **horizontal tiles** (icon tile + label + sparkle) at `fontScale ≥ 1.8` or high scale, with 2 horizontal columns at ≥ 600dp. Never shrink text or split words.
- Tap opens the scoped content destination. Counts, if shown, come from real data (mock/fake data during prototyping, never invented production values).

---

## 7. Content / folder tile card

- 2-column grid normal on phones, 12dp gap, 24–28dp radius, tonal container `surfaceContainerHigh`; selected uses `primaryContainer` plus clear check indicator; long-press enters selection mode.
- Content: icon tile, name (up to 2 lines with ellipsis), subtitle (for example `16 items`), optional trailing pin/tag indicator. Minimum height 132dp; cards grow with font scale and may differ in height only when text wraps.
- Adaptive: collapses to 1 column when `fontScale ≥ 1.6` or width `< 320dp`; wide windows add columns by width.
- Tap opens the item; selection applies across items in the current scope.

---

## 8. Chips

### Filter chip row
- Default set follows your domain; category/collection-scoped entry may prepend the active scope as a removable chip.
- Visual height 32dp, touch target 48dp, horizontally scrollable with 8dp gaps. Single-select filter applied to the current scope; filtering never mutates underlying data and composes with sort order.
- Selected = filled tonal style; unselected = subtle tonal/outlined without harsh borders. Active-scheme roles only.

### Collection / tag chip
- Pill chip with vertical touch height 48dp (visual pill can be smaller), optional count, active-scheme roles only. Horizontally scrollable row. Tapping opens the filtered destination with the filter visible and clearable.

---

## 9. List row + icon tile

- `heightIn(min = 64.dp)` (never fixed), grows at large font scale. Leading 40–44dp colored icon/thumbnail tile (rounded per shape tokens), title (`titleMedium`), metadata subtitle (`bodySmall`/`bodyMedium`, tabular figures), trailing overflow menu icon. Image thumbnails clip to the tile's rounded shape with a type-icon fallback while loading/on failure.
- Title ellipsizes single-line in lists; full name available in detail sheet. Selected rows show tonal highlight + check indicator.
- Tap opens detail/utilities; long-press enters selection mode and selects the item; overflow menu exposes the same safe operations as the sheet.
- Shared icon-tile component resolves colors from the active category palette so list rows and detail previews match.

---

## 10. Bottom navigation

- Four destinations max in the primary bar (reference: Home, Files, Tools, Settings — rename for your product). Tonal indicator pill behind the active destination's icon. Target height 80dp plus system navigation inset.
- Labels cap at **1.3×** font scale while spacing tightens so all labels stay intact, single-line, no ellipsis/mid-word breaks. Accessibility/TalkBack labels remain the full destination names.
- Hidden in selection mode: the bottom bar collapses and the top bar becomes a contextual selection bar; the floating action pill switches to a selection action label (for example `Actions (N)`).
- Shown on top-level destinations and while browsing inside a section in normal mode. Modal sheets are overlays, not destinations.

---

## 11. Floating action pill

- Wraps `SignaturePill` (Solid fill) at bottom-end, 16dp from screen edges, offset above bottom navigation and system insets. Compact or default size.
- Normal mode: primary contextual action (for example `Organize`). Selection mode with N > 0: `Actions (N)` opening an action chooser/sheet.
- Disabled with an explanation when the current scope is read-only or has no applicable actions; never silently no-op. Hidden while a full detail/utilities sheet is open. Ensure list content has bottom padding so nothing is permanently obscured.

---

## 12. Modal bottom sheet, info panel, operation rows

- Sheet: drag handle, 32dp top corners, modal, edge-to-edge, tonal surface, scrollable content, partial expand by default and expandable for long content. Scrim tap, drag down, and back dismiss. If an operation runs, preserve progress (in-sheet or persistent card). TalkBack focus order follows visual order: title → preview summary → smart/primary actions → info panel → operation list.
- **Preview block** at top: large rounded thumbnail/preview card. If real rendered previews (for example PDF pages) are not implemented, show an honest stylized preview card with icon, filename, and skeleton text lines — never imply rendered pages exist.
- **Filename + quick facts:** full filename (wrapping), size, type, root/location.
- **Smart utilities container:** three compact Solid-style signature pills in a wrapping flow layout / horizontal scroll row with small sparkle badges; group vertically at 200% if a row would clip. Each opens a preview or picker.
- **Info panel:** key/value rows (Format, Size, Created/Modified, Full path) with wrapping values, optional middle ellipsis + copy affordance for long paths.
- **Operation rows:** standard tappable rows with leading icon tile (scheme roles), title, supporting text, trailing chevron, disabled/destructive states as appropriate. Unavailable actions hidden or disabled with a short honest reason (for example disabled rather than failing after tap on a read-only scope).
- Destructive operations (permanent delete, trash) use confirmation patterns; trash is not error-styled until permanent deletion begins.

---

## 13. States: loading, empty, error, read-only

- **Loading:** skeletons/placeholder cards or subtle indicator; keep app bar, breadcrumbs, and surrounding chrome stable; no blocking full-screen spinner for content areas.
- **Empty:** shared centered empty state with clear title, optional secondary action only when useful, permission-aware hint.
- **Filter/search empty:** specific message including query when relevant + `Clear filter` / `Clear search` action.
- **Read-only:** inline lock chip/note near context; mutation pills disabled with a short `Read-only` explanation; never silently no-op.
- **Error:** inline retry card with `Try again`; preserve navigation/state where possible; never crash on provider failures.
- **Permission revoked / missing root:** explanatory onboarding/empty state with reconnect/choose action.
- Build one shared empty-state component plus static skeleton placeholders, inline error card, and read-only chip; preview light/dark.

---

## 14. Dialogs and confirmation

- Compact option dialogs (e.g., sort/batch options), tag/group pickers, confirmation dialogs, and progress dialogs share the same tonal surface, 24–28dp corner radii, theme typography, and scrollable content at large font scale.
- One primary action per dialog, right-aligned or bottom flow; destructive actions use `error` roles and explicit verb labels (`Delete permanently`, `Cancel`) rather than ambiguous `OK`.
- Selection/checkable state updates the underlying state immediately on confirm; dialogs never close silently on error — show inline explanation.
