# 11 · Refactor Playbook (Existing App → This Style)

Use this playbook to bring an existing app's UI into alignment with the template without rewriting product logic. Work in thin, reviewable slices: **tokens/theme first, then components, then screens, then motion/a11y/polish**.

## 0. Guardrails before touching UI

- [ ] Snapshot current key screens (light/dark, large text) and note existing flows/tests so regressions are visible.
- [ ] Identify app-level theme entry point(s) and where colors/fonts/shapes/spacing currently come from (theme, constants, inline literals, XML/JSON/CSS, design tokens).
- [ ] Decide scope: full app vs a feature area. Never mix half-migrated dynamic-mode colors across a screen; migrate a screen completely in one PR where possible.
- [ ] Keep behavior, data, navigation semantics, and accessibility labels intact unless explicitly in scope.
- [ ] Do not delete existing screens/flows without checking for user work and tests; refactor presentation first.

## 1. Audit and inventory

Produce a table (include in PR description or `docs/design/refactor-audit.md`) listing every UI source file and its violations:

| Area | Find | Example violations to log |
|---|---|---|
| Literal colors | hex/rgb/hsl/named colors in screens/components | `#533B49` in a screen file, random blues, opacity hacks for scrims |
| Dynamic color leakage | fixed hues inside themeable components; literals when dynamic on | white text forced on primary, custom gradient in dynamic mode |
| Typography | ad-hoc font sizes/weights/families; all-caps button labels; remote fonts | `fontSize = 13.sp`, font downloads |
| Shape | inline radii; mismatched corner styles | 16dp button, 12dp sheet, 28dp mixed with 4dp |
| Spacing/layout | fixed heights on text containers; magic padding; tiny touch targets | `height(48.dp)` on label chip, 28dp icon button touch area |
| Components | custom buttons/cards/chips duplicating shared ones; heavy borders/shadows/glass | 1dp gray card borders, drop-shadow cards, glass panels |
| Motion | long bouncy list animations; continuous sparkle/spinner decoration; touch-reactive shimmer | ad-hoc shimmers on every card, animation ignoring reduced motion |
| Safety | destructive actions without confirmation/undo; silent failures; fake affordances | delete immediately with no plan, fake "clean now" button |
| Accessibility | low contrast, color-only states, missing semantics, 200% clipping/mid-word breaks | ellipsized action labels at 200%, chips 24dp tall with no expanded hit area |
| Content | jargon/hype copy, inconsistent metadata format, invented numbers | "AI magic", mixed date formats |
| Gallery/previews | no isolated preview surface | can't inspect components in light/dark/200% |

**Exit:** audited inventory with counts and a prioritized migration list per screen/component.

## 2. Build the token/theme foundation first

- [ ] Add semantic color roles matching [`02-color-system.md`](02-color-system.md) (adapt to the app's platform: CSS variables/theme object/SwiftUI environment/Compose `ColorScheme`). Provide complete static light and dark schemes. If the platform supports OS dynamic palette, implement it as an explicit setting, default off, persisted; if not, skip it and use static.
- [ ] Add the **signature palette resolver** as a pure function returning motif/badge, pill fills/labels/gloss, hero stops/content, and category container/on pairs for static and dynamic branches. Put all existing signature-like tokens there; delete duplicates.
- [ ] Add a **single type object** (system sans-serif; define the eight core roles at minimum; map legacy sizes to the nearest role, then remove legacy sizes from components).
- [ ] Add shape, spacing, motion, and icon-size tokens. Wire platform theme wrapper so every screen inherits typography/shapes/colors by default.
- [ ] Add contrast and resolution tests early (static light/dark; representative dynamic schemes; dynamic outputs are direct scheme roles; text ≥ 4.5:1; badge lobes ≥ 3:1).
- [ ] Add a **debug component gallery** screen (or storybook/preview route) showing existing primitives restyled: light/dark, dynamic on/off (if supported), normal/200% scale, with chrome at normal scale. Keep it debug-only if it's an app screen.
- [ ] Add a token-leak guard (grep/test/lint rule) that fails CI if raw color/radius/font-size literals appear in UI screen/component files outside token/config definitions (allow-list a small exemption list at first if needed, then burn it down).

**Exit:** theme wrapper compiles; existing screens still render (even if old visuals remain via compatibility aliases); tests for resolver/contrast pass; gallery route opens.

**Mapping strategy for legacy colors:** map each legacy hex/semantic usage to the closest new role:

| Legacy usage | Likely target |
|---|---|
| App background | `background`/`surface` |
| Card/panel background | `surfaceContainerLow/Container/High` based on emphasis |
| Primary CTA button | Tonal pill (`primaryContainer`/`onPrimaryContainer`) or `SignaturePill` only if it is one of the 1–2 most important actions on the surface |
| "Smart"/hero CTA | `SignaturePill` Solid/Hero; hero panel → `HeroCard` |
| Text primary/secondary/tertiary | `onSurface` / `onSurfaceVariant` / outline/disabled role |
| Dividers/borders | Prefer surface-container steps; keep only functional `outlineVariant` separators where needed |
| Error/destructive | `error`/`errorContainer` roles |
| Selected item | `primaryContainer`/`onPrimaryContainer` tonal state + check indicator |
| Category/type accent | One of the six category palette slots resolved by palette, never per-card literal |

If a legacy color has no close role, do **not** create an ad-hoc new role for one screen; choose an existing role or record a deliberate palette revision in the design docs.

## 3. Migrate shared components (then delete legacy variants)

Order (skip components the product doesn't need; don't force irrelevant ones):

1. `SparkleBadge`/`SparkleGlyph` (vector/four-lobe, active palette, non-semantic).
2. `SignaturePill` (Hero/Solid/Tonal, default/compact, press spring 0.95, one haptic, subtle ripple, min 48dp target, `heightIn`, flow wrapping, semantics, disabled state). Add shimmer renderer + fallback + reduced-motion freeze + debug force-fallback. If shimmer cannot land in the first PR, ship the component API and static fill, then add shimmer in a dedicated slice.
3. `HeroCard` (static gradient, no glow/particles, dynamic two-stop roles, content contrast resolver).
4. `SearchPillBar`.
5. `SummaryCard` + gradient progress (exact fraction test).
6. `CategoryCard` + adaptive grid; `ContentTileCard` + adaptive grid; `ListRow` + shared icon tile.
7. Filter chips + collection chips.
8. Bottom navigation (4 destinations, tonal indicator, 80dp + inset, label cap 1.3×, semantic labels).
9. Floating pill.
10. Detail/utilities sheet structure + `InfoPanel` + `OperationRow` + dialogs.
11. Shared states: skeleton loading, centered empty, filter/search empty, inline error retry, read-only chip.

Component migration method (for each):

- [ ] Define the target API/spec from [`05-components.md`](05-components.md) before changing call sites.
- [ ] Implement using tokens only; support `modifier`/placement from parent; min heights via `heightIn`; semantics; disabled behavior.
- [ ] Add gallery previews: light/dark, dynamic on/off if applicable, normal + 200% text scale.
- [ ] Migrate call sites screen-by-screen or by codebase-wide replacement where mechanical; remove legacy component/old variants once unused.
- [ ] Add/update tests for palette resolution, interaction, layout helper thresholds.

**Exit:** no duplicate custom button/card/chip implementations left in migrated screens; gallery shows token-perfect components; tests pass.

## 4. Migrate layout and accessibility behavior

- [ ] Replace fixed heights on text containers with minimums; let cards/rows/sheets/pills grow.
- [ ] Add pure, unit-tested breakpoint helpers for category/content grids and reuse in previews/screens: category 3 → 2 at `fontScale ≥ 1.3` or width < 340dp → 1 horizontal tile at `≥ 1.8` (2 horizontal columns ≥ 600dp); content grid 2 → 1 at `≥ 1.6` or width < 320dp; wide screens add columns by width.
- [ ] Switch whole-pill action groups to wrapping flow layouts; stack vertically when a row would clip; never split labels mid-word; make horizontal tile variant for category high scale.
- [ ] Cap bottom-nav labels at 1.3× single-line while spacing tightens; keep icons same size; keep full semantic labels.
- [ ] Enforce 48dp touch targets on all interactive controls (expand hit targets of chips/icon buttons without enlarging visuals).
- [ ] Verify focus order in sheets/dialogs; add content descriptions to icon-only controls; mark decorative shimmer/sparkle/gloss background as non-semantic; ensure state never color-only.
- [ ] Verify every screen at 200% and narrow widths (for example 320/340dp): no clipping of action/nav labels, no ellipsis of primary labels, no mid-word breaks (`Downloa / ds`), no overlap with floating pill/bottom bar, no horizontal scroll for primary content.
- [ ] Ensure appearance/theme settings persist; dynamic mode switch re-themes whole app with no layout change.
- [ ] Add reduced-motion handling for shimmer; freeze to static star grid when animators disabled; keep press scale/haptics/functionality.

**Exit:** large-text/narrow-width sweep clean; a11y scan clean; reduced-motion behavior verified.

## 5. Migrate screens and flows

For each screen, use [`08-screen-patterns.md`](08-screen-patterns.md) as the structural reference, adapted to the product's domain:

- [ ] **Navigation shell:** top-level destinations ≤ 4; bottom bar visibility rules; selection mode hides bottom bar, swaps top bar, pill → `Actions (N)`; search mode affordance; modal detail sheet not a destination.
- [ ] **Overview/Home:** compact collapsing app bar (56dp, sparkle badge + wordmark), search pill, hero card, summary/metric card, adaptive category grid, collection chips, bottom nav in expected order. Omit fake affordances (bell without notifications, overflow without real actions).
- [ ] **Browse/Explorer:** header + breadcrumbs (display names, horizontal scroll, tappable ancestors, omitted at root), search mode, filter chips (32dp visual / 48dp touch, single-select, clearable scope chip), adaptive folder/content grid, list rows, overflow menu (View/Sort/Show hidden/Select all), floating pill, selection mode, states.
- [ ] **Detail sheet:** 32dp top corners, drag handle, partial→full expand, honest preview block, filename/facts, compact Solid signature pills in wrap row, info panel with wrapping/copy, operation rows with disabled reasons, focus order, progress persistence.
- [ ] **Hub/Tools:** tonal cards with icon/title/one-liner/chevron; active ops go through preview pipeline; unavailable ops disabled with reason, no fake results.
- [ ] **Settings:** Appearance (Theme System/Light/Dark + Wallpaper colors switch default off with persisted choice and explanatory copy), Behavior defaults persisted, roots/access honest state, trash/history, About (version, offline/honesty statement, licenses), debug gallery launcher debug-only. No sign-in/sync/cloud/AI settings unless implemented.
- [ ] **Operation pipeline:** apply Preview plan sheet → confirm → progress → result snackbar with Undo to every mutating/destructive flow; explicit destructive confirmation; partial failure details; positive no-op state instead of empty plan; disabled-with-reason instead of silent no-op.
- [ ] **States:** loading skeletons, centered empty with optional secondary action, filter/search empty with clear action, inline error retry, read-only inline note, permission-revoked reconnect state. Replace blocking spinners where content-level.
- [ ] **Copy:** apply [`07-accessibility-content.md`](07-accessibility-content.md): plain/honest/deterministic, sentence-case labels (pills never all-caps), verb buttons, consistent metadata format, tabular figures, real/mock data clearly sourced, remove fake AI/cloud/notification claims and fake metrics.
- [ ] Move any large one-off screen code toward reusable components/tokens rather than restyling inline; keep diff reviewable.

**Exit:** migrated screens pass the visual acceptance checklist in [`08-screen-patterns.md`](08-screen-patterns.md#8-visual-acceptance-checklist-apply-to-every-screen-before-merge) and all primary flows remain functional.

## 6. Common failure modes and fixes

| Failure mode | Symptom | Fix |
|---|---|---|
| Partial dynamic mode | Some elements stay fixed when OS palette changes | Resolve everything through active scheme roles / signature resolver; remove fallback literals from dynamic branch; add membership test |
| Custom scrim to "fix" contrast | Translucent black/white rectangles behind labels in dynamic mode | Use on-role selection algorithm with ≥ 4.5:1 worst-case; whole-star attenuation only in pill; no aura/scrim shape |
| Blended dynamic colors | New shades computed from scheme roles | Use direct roles only; alpha allowed only for texture/icon-tile backgrounds; badge lobes direct |
| Static/dynamic layout drift | Shape/size changes when toggling theme | Keep geometry/type/layout independent of color mode; colors-only swap; previews for both |
| Shimmer drift | Stars rotate/merge/checkerboard; touch changes wave; half-lit stars; ring/shadow; fallback frozen | Follow locked shimmer contract; stars upright/whole evaluated per star center; no touch uniforms; no base ring/shadow; keep fallback animated; freeze only on OS reduced motion |
| Fixed grids at 200% | `Downloa / ds`, clipped labels, overlapping pill | Use tested breakpoint helpers; reflow category to horizontal tiles, content to 1 col; `heightIn`; flow-wrap whole pills; cap nav labels 1.3× |
| 1dp card borders/drop shadows | Cards feel outlined/heavy, off-style | Use surface-container tonal steps; remove decorative shadows/borders; keep only functional outline roles |
| Signature pill inflation | Every button becomes a sparkly pill | Reserve Solid/Hero for 1–2 most important actions; use Tonal pills/text buttons/rows/chips elsewhere |
| Over-animation | Sparkles/badges/cards animate continuously; bouncy lists | Only ambient pill fill moves; everything else static until direct manipulation; short non-bouncy standard springs for state/progress |
| Font shortcuts | Bundled/remote display font or all-caps pills | System sans-serif; no network fonts; medium weight sentence case |
| Settings theater | Toggles that don't persist or don't affect UI; fake "connect" flows | Persist real settings; apply immediately; hide/disable unsupported features with honest copy; no fake controls |
| Gallery unusable at 200% | Whole debug screen scales so controls are unreachable | Keep gallery chrome normal scale; scale only component preview stage |
| Color-only status | Selected/error/read-only signaled only by hue | Add check icon, label, chip, text explanation, semantics; verify reduced color vision |

## 7. Suggested PR sequence

1. **PR1 — Foundations:** token files, theme wrapper, signature palette resolver + tests, debug gallery shell, token-leak guard.
2. **PR2 — Primitives:** SparkleBadge/Glyph, SignaturePill static Tonal/Solid/Hero + press/haptic + 200% previews; HeroCard; SearchPillBar.
3. **PR3 — Cards/chips/rows:** SummaryCard+progress, category cards/grid, content tile/grid, ListRow+icon tile, chips, shared states.
4. **PR4 — Chrome & shell:** BottomBar, FloatingPill, app bars/breadcrumbs, selection mode, nav shell.
5. **PR5 — Sheets & operations:** DetailSheet structure, InfoPanel, OperationRow, dialogs, preview/confirm/undo pipeline wired to flows.
6. **PR6 — Screen migrations:** Overview → Browse → Detail → Hub → Settings in coherent batches, each with gallery previews and flow tests.
7. **PR7 — Signature shimmer renderer:** shader + animated fallback + parity + reduced motion + performance + debug fallback toggle.
8. **PR8 — Polish & gates:** full acceptance checklist, a11y scan, 200% sweep, copy audit, offline/guard tests, docs update, legacy code deletion.
   *(Swap PR7 earlier if you want the shimmer locked before screen migration; shipping a static placeholder API in PR2 avoids rework.)*

## 8. Refactor exit criteria

- [ ] Zero literal colors/radii/font sizes/spacing in migrated component/screen code (enforced by guard).
- [ ] Static Multicolor and dynamic modes both complete and visually accepted; toggling changes only color/label tones.
- [ ] All shared components match [`05-components.md`](05-components.md); no legacy duplicates remain in migrated areas.
- [ ] Signature pill shimmer matches contract (upright whole stars, ambient-only, two-zone edge, whole-star mask, static gloss only in fallback, fallback parity, reduced-motion freeze, draw-phase clock).
- [ ] 200% text + narrow width reflow clean across every screen; no overlapping floating pill/nav; 48dp targets; contrast and semantic checks pass.
- [ ] Every mutating/destructive flow has preview/confirm/progress/undo/confirmation/no-op handling; unavailable features honest and disabled with reasons.
- [ ] Debug gallery (light/dark/dynamic/200%, chrome normal scale) exists and is used for reviews.
- [ ] Builds, tests, lint, guards pass; README/docs honestly describe current status; any design revisions are recorded explicitly.
