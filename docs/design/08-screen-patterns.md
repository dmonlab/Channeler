# 08 · Screen Patterns

This file turns the tokens and components into reusable screen-level templates. Rename destinations and domain nouns for your product; keep the structural rules.

## 1. Navigation shell

### 1.1 Top-level tabs

Use up to four bottom-navigation destinations. Reference set:

| Tab | Destination type | Purpose |
|---|---|---|
| Home | Overview/dashboard | Hero primary actions, summary metrics, category grid, collections/shortcuts |
| Files / Browse | Root browser | Browse the primary content hierarchy; remembers last location within session |
| Tools | Hub | Deterministic operations across the content domain |
| Settings | Settings | Appearance/theme, behavior toggles, storage/access, history/trash, About |

Rules:

- A single navigation host owns these destinations. Bottom bar is shown on top-level destinations and while browsing inside a section in normal mode.
- Selection mode hides the bottom bar and switches the top bar to a contextual selection bar (with count/close/actions). The floating pill becomes `Actions (N)`.
- Active search shows a full-width back/close affordance and keeps the active query in screen state.
- Detail/utilities views are **modal bottom sheets** over the current screen, not navigation destinations.
- Large-text bottom bar: labels cap at 1.3× font scale while spacing tightens so labels stay single-line and readable; accessibility labels remain full names.

### 1.2 Primary flows

```text
Home
 ├─ Search bar ──────────────► search results (browse screen in search mode)
 ├─ Primary smart action ────► Preview plan sheet ─► Confirm ─► Execute ─► Snackbar "Undo"
 ├─ Secondary batch action ──► Options dialog ─► Preview plan ─► Confirm ─► Execute ─► Undo
 ├─ Category card ───────────► Browse screen (category scope)
 ├─ Collection/shortcut chip ─► Browse screen (filter applied)
 └─ Avatar/settings icon ────► Settings

Browse (root)
 ├─ Folder/content tile ─────► nested browse (breadcrumb grows)
 ├─ Item row tap ────────────► Item detail/utilities sheet
 ├─ Item row long-press ─────► selection mode ─► Actions (N) ─► action picker/sheet
 ├─ Search icon ─────────────► search within current scope (with "all scopes" affordance)
 └─ Floating pill ───────────► Preview plan for current scope ─► Confirm ─► Undo

Detail/utilities sheet
 ├─ Primary smart utility ───► preview or picker ─► confirm ─► execute ─► Undo
 ├─ File/content operations ─► preview ─► confirm ─► execute ─► Undo
 └─ Destructive/trash action ► confirmation ─► move to trash ─► Undo snackbar
```

### 1.3 Global behavior

- **Color:** the entire app follows the active mode (static Multicolor or dynamic). Toggling dynamic in Settings re-themes hero, categories, pills, badges, chrome in place with no layout change.
- **Large text:** every screen reflows at 200% per [`04-shape-spacing-layout.md`](04-shape-spacing-layout.md). No clipping, mid-word breaks, or overlap between floating pill, bottom bar, and content.
- **Safe mutations:** every mutating action goes through Preview plan → Confirm → Execute (progress) → Undo snackbar.

## 2. Overview / dashboard screen

Baseline section order on phones: compact app bar → search pill → hero card → summary/metric card → adaptive category grid → collections/shortcut chips → bottom navigation.

### 2.1 Top app bar
- Collapsing top app bar, compact **56dp** height when collapsed.
- Leading: circular sparkle badge as brand mark + product wordmark (`titleLarge` SemiBold). Badge colors follow active palette.
- Trailing: one real affordance (e.g., settings/avatar) opening Settings. Omit fake bells/notifications unless the product truly has activity/undo history to show there. No overflow menu unless it has real actions.

### 2.2 Search bar
- Pill, 56dp visual height, 28dp radius (pill), tonal surface, subtle leading search icon.
- Concrete placeholder (e.g., `Search files, folders & tags`). Typing filters current scope immediately; debounce only for real storage. Results show name, extension/tag-style matches where relevant. Submit switches to full results; clearing restores previous content.
- On Home, empty query leaves dashboard unchanged; don't navigate away on first keystroke.

### 2.3 Hero card
- Follows [`05-components.md`](05-components.md#3-hero--banner-card): static gradient, 120dp min height, 24–28dp radius, no glow/particles/texture, live deterministic stat line, two `SignaturePill` actions side by side with whole-pill flow wrapping.
- Primary action opens preview for the current focus scope; secondary opens compact options dialog (e.g., sort rule/rename prefix) then preview.
- If nothing applies, show positive empty message instead of an empty plan sheet. All actions local/deterministic.

### 2.4 Summary/metric card
- Tonal card, 76dp min height; title + value wrap; gradient progress `primary → tertiary` on `surfaceContainerHighest` track; non-bouncy spring; fill fraction exactly matches displayed percentage; tap opens detail/settings. No fake action buttons.

### 2.5 Category grid
- 2 rows × 3 columns normal (3 columns × 2 rows depending on count; reference six slots), 10dp gaps, 24dp radius cards: icon tile + label + small top-right `SparkleGlyph`.
- Static mode uses fixed mineral-pastel palettes; dynamic mode uses six direct scheme role pairs. Adaptive 3 → 2 → 1 horizontal tiles at high scale, 2 horizontal columns at ≥ 600dp. Tap opens scoped browse screen.

### 2.6 Collections / shortcuts row
- Horizontally scrollable pill chips, minimum 48dp touch height; 3–5 meaningful deterministic shortcuts (filter predicates centralised in domain rules).
- Tapping opens Browse with that filter visible as a selected/chipped scope header, clearable by the user.

### 2.7 Home states
| State | Behavior |
|---|---|
| First launch / no roots | Onboarding card to choose a folder/scope; dashboard still shows available summary + illustrated empty state for categories |
| Loading | Skeleton/placeholder cards, not blocking spinner |
| Empty category | Card remains; opening shows shared empty state with relevant action |
| Read-only scope | Inline badge/note in Browse; mutation pills disabled with explanation |
| Error | Inline retry card; never crash on provider failures |

## 3. Browse / explorer screen

Reference layout: header + breadcrumb, filter chip row, adaptive folder/content tile grid (2 columns), list rows (64dp), floating action pill.

### 3.1 Top bar and breadcrumbs
- At root, leading area shows current root title; when nested, back arrow returns one level. System back follows same rule, then returns to root/home.
- Title: bold, collapsing from oversized header to compact app bar; single line ellipsis; full path via breadcrumb.
- Breadcrumb below title (`Scope > Folder > Subfolder`), horizontally scrollable, ancestors tappable, root/provider display names only (never raw internal URIs). At root, compact app bar carries title and the large header/breadcrumb row is omitted to avoid duplication.
- Trailing: Search (toggles field), overflow menu: View (Grid/List; grid applies to folders, file/content layout follows chosen mode; default = screenshot layout folder grid + item list), Sort by (Name/Date/Size with ascending/descending indicator), Show hidden (off by default), Select all (only when selection possible).
- Search mode replaces title area with search field + close button.

### 3.2 Filter chip row
- Default chips follow domain (e.g., All, Unsorted, PDFs, Images, Tagged); category/collection-scoped entry may prepend active scope as removable chip.
- 32dp visual / 48dp touch; horizontally scrollable 8dp gaps; single-select applied to current scope; compact (no counts); never mutates data; composes with sort.

### 3.3 Folder/content tile grid
- 2 columns normal, 12dp gap, 24–28dp radius, tonal `surfaceContainerHigh`; selected `primaryContainer` + check indicator; long-press selects; tap opens/pushes breadcrumb.
- Content: icon tile, name up to 2 lines ellipsis, item count subtitle, trailing pin/tag indicator. 132dp min height, grows with font scale.
- Reflow: collapse to 1 column at `fontScale ≥ 1.6` or width `< 320dp`; wide windows add columns by width. Use shared tested layout helper; 200% preview required.

### 3.4 Item list rows
- `heightIn(min = 64.dp)`, grows at large scale; 40–44dp colored type/icon tile; title `titleMedium`; metadata `4.2 MB · 20:25, PDF Document` consistent format; trailing overflow.
- Names ellipsize single-line in lists; full name in detail sheet. Image thumbnails clipped to rounded tile shape with type icon fallback.
- Tap opens utilities sheet; long-press enters selection and selects; overflow menu exposes same safe operations as sheet.
- Selected rows tonal highlight + check. M2-style mock rows should use realistic sizes/dates/types during prototyping for layout comparison.

### 3.5 Floating action pill
- Bottom-end, 16dp edges, above bottom nav + insets, compact or default `SignaturePill` with ambient star-grid fill, 0.95 press squish, one haptic; no touch shimmer response; reduced motion freezes static.
- Normal: primary action label (e.g., `Organize`) opens preview plan for current scope. Selection: `Actions (N)` opens action chooser/sheet.
- Disabled with explanation if scope is read-only or no applicable actions; never silent no-op. Hidden while utilities sheet open; content padded so pill doesn't permanently cover rows.

### 3.6 Browse states
| State | Behavior |
|---|---|
| Loading | Subtle indicator/skeleton rows; keep app bar/breadcrumbs stable |
| Empty folder | `This folder is empty` + optional secondary action/permission hint |
| Filter empty | `No files match this filter` + `Clear filter` |
| Search empty | `No matches for "<query>"` + scope hint |
| Read-only | Inline lock chip near breadcrumb; mutation actions disabled with `Read-only folder` explanation |
| Provider error | Inline error card `Try again`; preserve navigation where possible |
| Permission revoked | Return to onboarding/empty root with explanation + reconnect action |

## 4. Item detail / utilities sheet

### 4.1 Structure (top to bottom)
1. Drag handle + 32dp top corners; modal, edge-to-edge, tonal surface, scrollable, partial expand default.
2. Preview card: large rounded thumbnail/document preview. If real rendered previews unavailable, show honest stylized preview card with icon, filename, skeleton lines — don't imply rendered PDF pages exist.
3. Filename + quick facts: full filename wrapping, size, type label, scope/root.
4. Smart utilities container: three compact Solid-style signature pills with small sparkle badges in flow/wrap row or horizontal scroll; vertical grouping at 200% if needed. Examples: move to matching folder, quick tag (existing + `New tag…`, saves locally + updates sheet immediately), group selected items (pick/create destination, preview move). Tonal controls inside use active scheme roles so they follow dynamic theme.
5. Info panel: key/value rows — Format, Size, Created/Modified, Full path; long values wrap or middle-ellipsis with copy affordance.
6. Operations list: standard rows with leading icon + trailing chevron: compress/export (collision-safe `<name>.zip` beside source, progress for large items), move to archive, batch rename (preview deterministic pattern), move to trash (confirmation, destructive styling only where appropriate, undo snackbar).
7. Unavailable actions hidden or disabled with short reason (e.g., compression on read-only root disabled rather than failing after tap).

### 4.2 Sheet behavior
- Partial expand default; expand full height for long previews/lists; content scrolls within sheet.
- Dismiss via drag down, scrim tap, or back. If operation in progress, keep sheet open with progress or transfer to persistent operation card so it isn't lost.
- Checkable state (tags/selection) updates underlying state immediately on change.
- Assistive focus order: title → preview summary → smart utilities → info panel → operations.

## 5. Tools / hub screen

- Hub of deterministic operations, each a tonal card with icon, title, one-line explanation, chevron:
  - Primary operation (choose scope, preview grouping)
  - Secondary operation (choose scope + deterministic sort/rename rule)
  - Additional tools disabled with clear honest reason until backed by real capability (e.g., `needs real folder access`); no fake scan results.
- Each active tool ends in the same `Preview plan sheet → Confirm → Execute → Undo` pipeline as Home/Browse actions.

## 6. Settings screen

Baseline sections:

- **Appearance** — Theme: System / Light / Dark. **Wallpaper colors (Material You)** switch (Android 12+ only): when on, every in-app element — pills, labels, badges, glyphs, hero card, category tiles, folders, progress, navigation, sheets, dialogs, inputs, ripples, disabled states — uses direct roles from the Material You ColorScheme; nothing stays custom. When off, complete static Multicolor default applies. Working default: off (`dynamicColor = false`). Supporting copy: brief explanation that it colors the whole app from wallpaper including pills, hero, categories, sparkles, and to turn it off for the signature palette. Choice persists across launches. Debug gallery chip mirrors it with Dynamic off default.
- **Browsing/Behavior** — Show hidden, default layout, sort preference. Persist.
- **Storage & access** — Connected roots/scopes with add/remove/release access; permission status. During mock stage, label mock root with clear "Connect folder (coming later)" explanation and request no permissions.
- **Trash & history** — Trash location/retention summary, restore/empty trash, recent undoable operations where available.
- **About** — version, offline/honesty statement, open-source licenses, debug gallery launcher (debug builds only).
- No sign-in, sync, cloud backup, notifications, or AI settings unless the product truly implements them.

Settings changes persist through a settings repository (e.g., DataStore). Edits that affect active UI (theme/dynamic) apply immediately.

## 7. Shared operation pipeline (safe mutations)

For every mutating operation:

1. **Preview plan sheet** — lists plan steps, skipped items/reasons, destination/summary; Apply changes / Cancel; scrollable at large text; modal sheet 32dp top corners.
2. **Confirm** — explicit Apply; destructive permanent deletion uses separate confirmation dialog with destructive styling and explicit verb.
3. **Execute** — progress shown for long operations; state updates; partial failures summarized.
4. **Undo** — success snackbar `<result summary>` + `Undo`; undo restores prior state and is itself announced; partial failure snackbar offers `View details`.
5. **No-op handling** — if nothing applies, show positive empty state instead of empty plan sheet; unavailable operations disabled with reason.

## 8. Visual acceptance checklist (apply to every screen before merge)

**Layout and brand**
- [ ] Screen follows expected section order and proportions (app bar, search, hero, summary, adaptive category grid, collections, bottom nav; or browse header, chips, grid, rows, floating pill).
- [ ] Detail sheet uses 32dp top corners, preview block, compact Solid-style utilities with ambient-only star-grid shimmer, info panel, operation rows.
- [ ] Signature pill matches locked contract: upright-star grid, 7/6dp cells, tip 0.04–0.54, 0.58 cap, two slow traveling bell-curve distortion bubbles, capped 0.48-cell stretch, stars mostly disappearing outside bubbles; no touch reaction; 0.95 press + one haptic; two-zone edge 0 → ~0.55 over 1.5dp → 1.0 by 7/6dp; no ring/shadow; whole-star text mask; hero static gradient no particles; fallback mirrors shader and stays animated; animators-off freezes static; visible four-lobe sparkle at 24–32dp; static pills have 14% top gloss.
- [ ] Progress bar fill matches its percentage label (68% in reference mock data).

**Color contract**
- [ ] Dynamic off: entire app uses locked static Multicolor default — obsidian/anthracite or porcelain neutrals, muted plum dark hero/pills with static 14% top gloss, lilac/plum light hero/pills with dark-plum content, white disc + Coral → Gold → Mint → Iris badge, six mineral-pastel category palettes.
- [ ] Dynamic on: every in-app element uses direct Material You ColorScheme roles — hero card, categories, signature fill/label, badges, glyphs, chrome. No literal colors, blends, whitening, or custom scrims; no fallback leakage.
- [ ] Dynamic badge disc + four lobes are direct scheme roles, distinguishable and legible in dark and light themes.
- [ ] Dynamic off vs on changes colors/label tones only; shape, layout, icon geometry, typography unchanged.
- [ ] No low-contrast text in light/dark/sampled dynamic schemes including over brightest wave peak and dimmed press.
- [ ] Dynamic color starts off and persists in Settings.

**Large text (200%) and narrow widths**
- [ ] Categories reflow 3 → 2 → 1 columns and use horizontal tiles at 200%; no mid-word breaks (`Downloa / ds`).
- [ ] Folders/content collapse to one column at high scale; names wrap up to two lines; cards grow instead of clipping.
- [ ] Hero pills wrap whole units; pill labels readable over brightest star-grid wave; no primary label ellipsized/clipped.
- [ ] Bottom bar keeps destination labels intact (capped 1.3×) with 80dp+ usable target; lists don't overlap floating pill.
- [ ] Summary/value rows and sheet rows grow/wrap cleanly; no horizontal scrolling for primary content.
- [ ] Debug gallery controls remain usable while previewing 200% components (chrome at normal scale).

**Flow and build hygiene**
- [ ] Search, chips, filter, sort, navigation, selection, sheet open/close, and mock preview/confirm/undo flows clickable and coherent.
- [ ] No network permission/AI SDK/analytics/remote fonts runtime references if product claims offline; guards automated.
- [ ] Automated checks cover token/color resolution, contrast, layout breakpoints, offline/no-internet guards, builds, lint, tests.
