# 10 · New App Checklist

Use this sequence to stand up a new app that matches the style from its first screen. Each phase has exit criteria; do not skip the token/theme foundation to "style components later."

## Phase 0 — Product decisions (30–60 min)

- [ ] Choose product name/wordmark and domain nouns (what is a "folder/item", primary scope, etc.).
- [ ] Name six category slots for your domain (or fewer, reusing the palette mapping deliberately).
- [ ] Decide offline/honesty stance: what actions are deterministic/local? Remove any fake cloud/AI/notification affordances from plans.
- [ ] Decide whether the platform supports an OS dynamic palette. If yes, plan an explicit "Wallpaper colors" setting, default off, persisted. If no, static Multicolor is the only scheme.
- [ ] Pick one rounded icon family and asset strategy (vector/local drawables).
- [ ] Copy this `docs/design/` folder into the repo and fill in the customization slots in [`09-design-tokens-template.md`](09-design-tokens-template.md).

**Exit:** design docs customized; no unresolved `[Slot]` placeholders in final UI copy.

## Phase 1 — Theme and token layer

- [ ] Implement semantic color roles for static light/dark exactly from [`02-color-system.md`](02-color-system.md) (or record a deliberate palette revision and apply it consistently).
- [ ] Implement OS dynamic scheme resolution (platform-supported) using direct roles only; wire explicit setting with default off and persistence.
- [ ] Implement the signature palette resolver as one pure, unit-testable function: badge disc/lobes, glyph lobes, pill fill/label/gloss, hero gradient/content, category palettes. Static branch reads fallback tokens only; dynamic branch reads direct scheme roles only and selects the first passing on-role with ≥ 4.5:1 worst-case (else highest worst-case).
- [ ] Implement typography object, shape tokens, spacing scale, motion tokens, icon-size tokens. No literals in components.
- [ ] Add contrast tests for static light/dark and representative dynamic light/dark schemes; assert label/content ≥ 4.5:1, badge lobes ≥ 3:1, and dynamic outputs membership in scheme roles (or selected lists).
- [ ] Add token guard (grep/lint/test) preventing literal colors/raw radii/raw font sizes in component/screen code.

**Exit:** a root theme wrapper provides active scheme + resolved signature palette; tokens compile; unit tests pass; switching a fake dynamic flag changes palette objects without any component-specific logic.

## Phase 2 — Layout helpers

- [ ] Implement pure breakpoint helpers for category grid, content/folder grid, hero/pill flow, and nav label cap from `(fontScale, width)`: category 3 → 2 at `fontScale ≥ 1.3` or width `< 340dp` → 1 horizontal tile at `≥ 1.8` (2 horizontal columns at width ≥ 600dp); content grid 2 → 1 at `≥ 1.6` or width `< 320dp` (wider screens add columns).
- [ ] Add unit tests for helpers at boundary values (1.0, 1.3, 1.6, 1.8, 2.0; widths 319/320/339/340/599/600).
- [ ] Define inset/floating-pill placement helpers (16dp edges, above nav + system insets; bottom content padding).

**Exit:** tested helpers reused by previews and screens; no per-screen magic thresholds.

## Phase 3 — Core visual components

Build in this order, each with light/dark and 200% previews:

- [ ] `SparkleBadge` / `SparkleGlyph` — vector/Canvas path, four clipped lobes, static white disc with Coral → Gold → Mint → Iris (multi-stop), dynamic `surfaceContainerLowest` disc with scheme lobes; ≥ 3:1 lobe contrast; non-semantic.
- [ ] `SignaturePill` — anatomy, Hero/Solid/Tonal, default 44dp/32dp badge/`labelLarge` and compact 36dp/24dp/`labelMedium`; min 48dp touch; `heightIn` growth; press scale 0.95 `pressSpring`; one confirm haptic; subtle clipped ripple; flow wrapping; semantic button role; disabled styling.
- [ ] Shimmer renderer — primary shader + fully animated fallback renderer per [`06-motion-haptics.md`](06-motion-haptics.md) (upright 4-point stars on 45° lattice, 7/6dp cells, tip 0.04–0.54 cap 0.58, two slow traveling bell-curve distortion bubbles, capped 0.48-cell stretch, stars mostly disappearing outside bubbles, two-zone edge 7/6dp with 1.5dp feather at 0.55, whole-star label mask −40% energy/−38% max size, no touch uniforms, no aura/ring/shadow, static-only 14% top gloss, reduced-motion freeze, draw-phase clock). Include debug force-fallback chip.
- [ ] `HeroCard` — static gradient (muted plum dark / lilac light), dynamic two-stop `primaryContainer → secondaryContainer`, min 120dp, 28dp radius, no glow/particles, stat line + wrapping signature pills.
- [ ] `SearchPillBar` — 56dp pill tonal field, 16dp content padding, leading icon, close/back mode.
- [ ] `SummaryCard` — 76dp+ tonal card, wrap title/value, gradient progress `primary → tertiary` on `surfaceContainerHighest`, non-bouncy spring, exact fraction test.
- [ ] `CategoryCard` + `CategoryGrid` — adaptive 3/2/1 + horizontal tile variant, icon tile with 10% `onContainer` background, static sparkle accent, palette-driven colors.
- [ ] `ContentTileCard` + `ContentGrid` — 2 columns 12dp gap 132dp min height, selected tonal/check, adaptive single column; `ListRow` (min 64dp, 40–44dp icon tile, ellipsize title, overflow) and shared icon tile.
- [ ] Chips — filter chip row (32dp visual / 48dp touch, 8dp gaps, selected filled tonal, unselected subtle) and collection chip (48dp touch height).
- [ ] `BottomBar` — 4 destinations, tonal indicator pill, 80dp + inset target, label cap 1.3× single line, full semantic labels.
- [ ] `FloatingPill` — bottom-end 16dp, wraps Solid pill, disabled-with-explanation behavior, hidden when detail sheet open.
- [ ] `DetailSheet` structure + `InfoPanel` + `OperationRow` + dialogs + shared states (skeleton loading, centered empty, filter/search empty, inline error retry, read-only chip).

**Exit:** all components exist in a debug gallery with normal and 200% scale, light/dark, dynamic on/off (where applicable); no literal colors except token files; contrast/reflow tests pass.

## Phase 4 — App shell and screen patterns

- [ ] Build the single navigation host with up to four top-level destinations (Overview, Browse, Hub/Tools, Settings) and bottom bar visibility rules. Selection mode hides bottom bar, swaps top bar to contextual selection, floating pill → `Actions (N)`.
- [ ] Implement Home/Overview in baseline order: compact collapsing app bar (56dp, sparkle badge + wordmark), search pill, hero card, summary card, adaptive category grid, collections chips, bottom nav. Follow [`08-screen-patterns.md`](08-screen-patterns.md).
- [ ] Implement Browse: root/nested navigation stack, collapsing title, scrollable breadcrumbs with display names, search mode, filter chip row, adaptive folder/content grid, list rows, overflow menu (View/Sort/Show hidden/Select all), floating pill, selection mode, read-only/empty/error states.
- [ ] Implement Detail/Utilities modal bottom sheet: 32dp top corners, drag handle, preview block (honest placeholder when real previews absent), filename/facts, smart utilities compact signature pills, info panel with copy, operation rows, partial expand → full height, focus order.
- [ ] Implement Hub/Tools: tonal cards with icon/title/explanation/chevron; active tools route to the shared operation pipeline; unavailable tools disabled with honest reasons.
- [ ] Implement Settings: Appearance (Theme System/Light/Dark + Wallpaper colors switch default off with persisted state and explanatory copy), Behavior defaults persisted, scope/access section (honest mock/permission state), Trash/history, About with offline/honesty statement + licenses (+ debug gallery launcher in debug builds only). No fake sign-in/sync/AI settings.
- [ ] Implement shared operation pipeline: Preview plan sheet (steps/skipped reasons, Apply/Cancel) → confirm → progress (survives dismiss) → result snackbar with Undo; permanent deletion confirmation with destructive styling; partial failure details; positive no-op state. Make it reusable across Home/Browse/Detail/Hub.
- [ ] Ensure all primary flows in [`08-screen-patterns.md`](08-screen-patterns.md) are clickable with mock data backed by clear gateway interfaces so real storage can replace mocks later.

**Exit:** all destinations reachable; mock preview/confirm/undo works end-to-end; states exist for loading/empty/filter-empty/search-empty/read-only/error; selection mode and search behave globally.

## Phase 5 — Verification and hardening

- [ ] Automated tests:
  - token/palette resolution tests (static fills/labels; dynamic membership in scheme roles; contrast ≥ 4.5:1; badge lobes ≥ 3:1; no custom blends in dynamic mode)
  - layout breakpoint tests
  - progress fraction test
  - UI flow tests for navigation, search, filters, selection, sheets, plan preview/undo, settings persistence, system back
  - if product claims offline: manifest/build guard tests for no network permission/SDK/analytics and no remote fonts
- [ ] Builds: debug + release compile; lint 0 errors; merged manifests checked.
- [ ] Visual acceptance checklist from [`08-screen-patterns.md`](08-screen-patterns.md#8-visual-acceptance-checklist-apply-to-every-screen-before-merge) run on a real device/emulator in light/dark + dynamic on/off + 200% + narrow width. On-device review is a required gate before feature expansion.
- [ ] Reduced-motion / animator-scale-0 check: shimmer freezes to static star grid; actions work; press/haptics unaffected. Accessibility scan: labels, roles, focus order, targets, contrast.
- [ ] Performance check: shimmer on draw-phase clock; no per-frame recomposition; scrolling smooth.
- [ ] Documentation updated: design docs reflect any recorded revisions; README describes actual implemented features honestly; test/CI commands documented.

**Exit:** all checks above pass and are recorded; the app's first screen looks unmistakably like this design language without visual drift across modes and scales.

## Suggested implementation slices (if building with an AI agent or small team)

1. Theme + tokens + contrast tests + debug token screen.
2. Sparkle badge + signature pill (static first, dynamic labels, press/haptic, 200% layout) with previews.
3. Hero card + summary card + search bar + category grid (static + dynamic).
4. Navigation shell + bottom bar + Home screen flow with mock data.
5. Browse screen + chips + tile grid + rows + selection + floating pill.
6. Detail sheet + operations + preview/confirm/undo pipeline + states.
7. Hub + Settings + persistence + About/licenses.
8. Shimmer renderer parity + reduced motion + performance + full acceptance sweep (can be done earlier if pill must be "locked" before screens; previews can use static placeholder fill until then).

> Note: If the signature pill shimmer is the signature motif, lock it in a debug gallery with explicit previews (static, dynamic, 200%, fallback, reduced motion) before mass-producing screens, so later screens do not drift.
