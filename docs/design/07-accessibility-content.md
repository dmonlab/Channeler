# 07 · Accessibility and Content

## 1. Accessibility contract

Accessibility requirements are treated as geometry and tokens, not a late audit.

### 1.1 Contrast
- **Text:** all labelled text resolves an on-color with **≥ 4.5:1** WCAG contrast against every background it can sit over — including every gradient stop, every animated fill/ambient/edge sample, and pressed/dimmed state. Test representative dynamic light/dark schemes and static light/dark schemes.
- **Non-text:** sparkle badge lobes are **≥ 3:1** against their disc; critical icons/indicators meet at least 3:1 against adjacent colors. Focus/selection is never color-only.
- **Dynamic on-role selection:** when choosing a label/content role for scheme-driven gradients, use the first candidate role with worst-case ≥ 4.5:1; if none passes, use the highest worst-case candidate. Never introduce white/black literals or custom scrims to patch contrast.
- **No low-contrast text** in light, dark, or sampled dynamic schemes — including over the brightest shimmer wave peak and dimmed press region.

### 1.2 Touch targets
- Minimum **48dp × 48dp** hit area even when the visual element is smaller (32dp filter chips, compact 36dp pills, icon buttons inside 24dp glyphs).
- Maintain comfortable spacing between adjacent targets (chips 8dp gaps, nav destinations evenly split ≥ 48dp).
- Touch targets never overlap the floating action pill/bottom bar in a way that blocks scroll/content; add bottom content padding.

### 1.3 Semantics and screen readers
- Interactive controls expose role (button, tab, checkbox, etc.) and a clear action label. Icon-only controls need content descriptions; decorative art (shimmer, halftone dots, gloss, sparkle, background gradients) is marked non-semantic.
- State is not color-only: pair with check indicators, text, icons, haptic/scale, or disabled styling/explanation.
- TalkBack/assistive focus order follows visual order (e.g., sheet: title → preview summary → smart actions → info panel → operations). Modal sheets/dialogs trap/route focus correctly and restore it on close.
- Bottom navigation accessibility labels remain full destination names even when visual labels cap at 1.3× scale.
- Loading/live regions announce meaningful state changes; snackbar Undo actions are reachable by assistive tech. Empty/error/read-only states expose title + helpful action.
- Disabled controls should explain why when the reason matters (read-only scope, no applicable actions) via visible supporting copy and accessible description.

### 1.4 Large text and narrow width
- Support font scale to **200%** with reflow, not just enlargement (see [`04-shape-spacing-layout.md`](04-shape-spacing-layout.md)).
- Use minimum heights (`heightIn(min)`) and allow rows/cards/sheets/pills to grow. No clipping, no ellipsis on primary action/nav labels, no mid-word breaks.
- Add previews/tests for 200% scale, light/dark, and dynamic on/off. Pure layout helpers make breakpoints deterministic and unit-testable.
- Primary content never requires horizontal scrolling on phones; horizontal scroll only for chips, breadcrumbs, preview strips.

### 1.5 Motion and input alternatives
- Respect OS reduced-motion settings: freeze continuous ambient shimmer to a static star grid; keep functionality and direct press feedback. Core actions work with animations disabled.
- Do not rely on motion, long-press, or hover alone to reach essential functionality. Long-press selection has an equivalent accessible action (overflow menu / selection control).
- Support keyboard/focus traversal where the platform allows; show visible focus using active scheme roles without breaking the borderless aesthetic.

## 2. Content and voice

### 2.1 Voice
- **Plain, honest, deterministic.** Say what will happen and what did happen.
- Prefer concrete nouns and counts: `Moved 3 items to Documents`, `128 GB (68% used)`.
- Never imply capabilities the product does not have (cloud sync, AI/LLM, notifications, accounts). If an action is deterministic, describe it as reviewable, not magical.
- Keep labels sentence case. Pill labels are never all-caps. Avoid jargon, cute filler, and exclamation marks in system messages.
- Buttons use verbs or short verb phrases matching the outcome (`Apply changes`, `Clear filter`, `Try again`, `Delete permanently`, `Undo`).

### 2.2 Naming and formatting
- Metadata format is consistent across the product: choose one pattern for size/type/date (e.g., `4.2 MB · 20:25, PDF Document` or `4.2 MB · PDF · Today`) and keep it everywhere.
- Use tabular figures for sizes, dates, and counts.
- Full names/paths that are ellipsized in lists must be available in the detail/utilities surface; show root/provider display names, never raw internal URIs.
- Counts and stats come from real data (or clearly mock data during prototyping), never invented production numbers.

### 2.3 Destructive and mutation safety copy
- Any move/rename/archive/compress/delete action must show a reviewable plan before execution. Plan titles: `Review changes`, primary action `Apply changes`, secondary `Cancel`.
- If nothing is applicable, show a positive empty message (`Nothing to organize here`) instead of an empty plan.
- Permanent deletion uses explicit confirmation (`Delete permanently?` with destructive `Delete` and `Cancel`); trash is not error-styled until permanent deletion is initiated.
- Partial failures state counts and offer `View details`. Success snackbars include `Undo` where undo is supported.
- Unavailable actions are hidden or disabled with a short honest reason (for example `Read-only folder`, `Needs folder access`) — never a silent no-op, fake scan result, or success message.

## 3. Shared state and microcopy reference

Adapt wording to the domain while keeping the pattern: specific title, short supporting hint, and at most one clear action.

| Situation | Title / message | Action |
|---|---|---|
| Empty container | `This folder is empty` (or `No items yet`) | Optional secondary action only |
| Empty filter | `No files match this filter` | `Clear filter` |
| Empty search | `No matches for "<query>"` | `Clear search` |
| No permission/root | `Choose a folder to get started` | `Choose folder` |
| Revoked access | `Access to this folder was removed` | `Reconnect` |
| Read-only | `Read-only folder` | None; explain why actions are disabled |
| Nothing to do | `Nothing to organize here` | Dismiss |
| Plan ready | `Review changes` | `Apply changes` / `Cancel` |
| Operation complete | `Moved N items to PDFs` | `Undo` |
| Partial failure | `Moved N items; M could not be moved` | `View details` |
| Permanent deletion | `Delete permanently?` | `Delete` (destructive) / `Cancel` |
| Loading | Skeleton/placeholder cards (no blocking dialog) | None |
| Provider error | Inline error card with short reason | `Try again` |

## 4. Accessibility acceptance checklist

- [ ] All text roles ≥ 4.5:1 in static and dynamic light/dark themes, including over brightest shimmer wave frame and pressed/dimmed state.
- [ ] Badge lobes ≥ 3:1 vs disc; decorative elements hidden from semantics.
- [ ] Every interactive control has ≥ 48dp target, role/label, and state not conveyed by color alone.
- [ ] TalkBack focus order follows visual order in sheets/dialogs; full destination names announced; disabled actions explain why.
- [ ] 200% font scale reflows categories/folders/pills/hero/sheets/cards without clipping, ellipsis on primary labels, or mid-word breaks; bottom nav labels cap at 1.3× single-line.
- [ ] Reduced motion freezes ambient grid while keeping functionality.
- [ ] Copy is honest, deterministic, sentence case, with explicit confirmation/destructive verbs and consistent metadata format.
- [ ] Unavailable features are disabled/hidden with reasons; no fake results or silent no-ops.
