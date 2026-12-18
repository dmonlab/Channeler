# UI Design Aesthetic Guidelines — Reusable Template

> **Version 1.0** · A platform-neutral specification for a calm, tactile, expressive interface style.
> Distilled from a locked Material 3 Expressive reference implementation. Examples use `dp` for density-independent size units and `sp` for user-scalable type units; map these to `pt`/`px`/`rem` on other platforms (`1dp ≈ 1pt` or `4px` at baseline).

This folder is a **complete aesthetic + interaction language** you can drop into any app repository, hand to a designer, or give to an AI coding agent. Use it to:

1. **Create a new app** that matches this visual and interaction style from day one.
2. **Refactor an existing app** so its colors, type, spacing, components, motion, and accessibility feel consistent with this style.

It is intentionally generic: no screen names, product names, or domain features are required. Defaults are concrete so the style is reproducible, and clearly marked slots show where to plug in your product's own categories, copy, and icons.

---

## Design DNA at a glance

| Pillar | One-line rule |
|---|---|
| **Calm canvas, confident actions** | Most surfaces use quiet tonal neutrals. The saturated signature accent is reserved for hero moments and the 1–2 most important actions. |
| **Tactile, not skeuomorphic** | Soft tonal surfaces, generous squircles, pill controls, gentle spring press feedback. No hard borders, glass panels, or heavy drop shadows. |
| **Optimistic but safe** | Motion is springy and responsive, but destructive or moving operations always show a plan, ask for confirmation, and offer Undo. |
| **One signature motif** | A four-point multi-color sparkle inside a circular badge marks the product and its primary pills. It appears sparingly — never on every surface. |
| **Expressive without noise** | One continuous ambient motion is allowed: the flowing star-grid fill inside enabled primary pills. Everything else stays still and calm. |
| **One theme, chosen by the user** | Either the complete static Multicolor palette or the OS dynamic palette (for example Material You). No partial mixing, no ad-hoc colors. Default to the static palette. |
| **Accessibility is part of the geometry** | 48dp touch targets, 4.5:1 text contrast, deterministic 200% text reflow, no mid-word breaks, reduced-motion support. |

---

## File map

| File | What it covers |
|---|---|
| [`README.md`](README.md) | This overview, how to use the template, customization contract, non-negotiables. |
| [`01-design-principles.md`](01-design-principles.md) | Design intent, hierarchy, color budget, signature motif discipline, tone, do/don't. |
| [`02-color-system.md`](02-color-system.md) | Token architecture, static Multicolor light/dark schemes, accent and motif tokens, category palette, dynamic-theme contract, contrast rules. |
| [`03-typography.md`](03-typography.md) | Type scale, font policy, truncation/wrapping, figures, text-scaling behavior. |
| [`04-shape-spacing-layout.md`](04-shape-spacing-layout.md) | Shape tokens, 4dp spacing grid, component dimensions, icons, adaptive reflow breakpoints. |
| [`05-components.md`](05-components.md) | Anatomy and specs for the signature pill, sparkle badge, hero card, search, cards, chips, rows, nav, sheets, states, dialogs. |
| [`06-motion-haptics.md`](06-motion-haptics.md) | Spring tokens, press feedback, ambient star-grid contract, reduced motion, haptics, performance rules. |
| [`07-accessibility-content.md`](07-accessibility-content.md) | Contrast, touch targets, semantics, large-text contract, voice/microcopy, state copy patterns, destructive safety. |
| [`08-screen-patterns.md`](08-screen-patterns.md) | Generic navigation shell, dashboard, browse, detail sheet, hub, settings, operation pipeline, states, acceptance checklist. |
| [`09-design-tokens-template.md`](09-design-tokens-template.md) | Copyable token sheet plus cross-platform naming and CSS/theme mapping for new or existing codebases. |
| [`10-new-app-checklist.md`](10-new-app-checklist.md) | Step-by-step build order and exit criteria for a greenfield app. |
| [`11-refactor-playbook.md`](11-refactor-playbook.md) | Audit, token mapping, migration order, common failure modes, and QA for existing apps. |
| [`12-ai-agent-prompt.md`](12-ai-agent-prompt.md) | Ready-to-use prompts for AI coding assistants generating or refactoring UI with this template. |

---

## How to use this template

### A. Build a new app

1. Copy this folder into `docs/design/` of the new repository.
2. Fill in the **Customization slots** (product wordmark, icon set, domain category names, copy). Keep every rule in the **Non-negotiables** section intact.
3. Implement the theme layer first: color roles, type scale, shapes, spacing, motion tokens. Expose **one active color scheme** plus **one resolved signature palette** to all components — never read literal colors in screens.
4. Build the shared components in [`05-components.md`](05-components.md) in this order: sparkle badge → signature action pill → hero card → cards/chips/rows → navigation → sheets/dialogs → states.
5. Add a **debug component gallery** (normal scale + 200% scale + light/dark + dynamic on/off). Use it as the visual contract for every screen.
6. Follow [`10-new-app-checklist.md`](10-new-app-checklist.md) and automate contrast, token-leak, and 200% reflow checks.

### B. Refactor an existing app

1. Read [`01-design-principles.md`](01-design-principles.md) and [`11-refactor-playbook.md`](11-refactor-playbook.md).
2. Inventory every hardcoded color, radius, font size, spacing value, and shadow. Map each to a token from [`02-color-system.md`](02-color-system.md) / [`03-typography.md`](03-typography.md) / [`04-shape-spacing-layout.md`](04-shape-spacing-layout.md).
3. Introduce the theme and token layer before touching component visuals. Replace hardcoded values screen by screen, then reshape components to match [`05-components.md`](05-components.md).
4. Remediate interaction and accessibility: press springs, haptics, preview/confirm/undo, 200% reflow, semantics labels.
5. Run the acceptance checklist in [`08-screen-patterns.md`](08-screen-patterns.md) and the failure-mode list in [`11-refactor-playbook.md`](11-refactor-playbook.md).

### C. Use with an AI coding agent

Point the agent at this folder and paste the applicable prompt from [`12-ai-agent-prompt.md`](12-ai-agent-prompt.md). Tell it to treat [`README.md`](README.md) and the "Non-negotiables" below as hard constraints, and to include a token/contrast/reflow self-check in its final report.

---

## Customization contract

### Keep fixed (style-defining laws)

- The seven design pillars and color budget: quiet surface canvas, signature accent reserved for hero/primary moments.
- The complete static Multicolor palette defaults (obsidian/porcelain neutrals, plum accent family, white-disc four-color sparkle badge) **or** a deliberate redesign of that palette applied consistently to both static and dynamic modes.
- Dynamic-mode law: **only direct roles from the active OS color scheme**, no literal colors, blends, whitening, or custom scrims. Static fallback is all-or-nothing.
- The signature four-point sparkle motif geometry and its four-lobe coloring rule.
- The ambient-only star-grid pill shimmer, two-zone soft edges, and whole-star readability attenuation; no touch-reactive distortion.
- Shape family (pills, 32dp-top sheets, 28/24/20dp squircles), 4dp spacing grid, 16dp screen padding, 48dp touch targets.
- Motion feel: quick lightly bouncy press spring (scale 0.95), medium-bouncy reveals, non-bouncy standard state changes, one confirm haptic.
- 200% text reflow rules, no mid-word breaks, 4.5:1 text contrast, 3:1 non-text contrast.
- Preview → Confirm → Execute → Undo for mutating/destructive operations.

### Swap for your product

- Wordmark/brand name, app bar title, screen copy and empty-state copy.
- Icon set (use one rounded, consistent-stroke family) and any domain-specific illustrations inside empty states.
- The six category **names** (keep six semantic slots and choose which palette role each slot uses) or map your domain's categories onto the six provided tones.
- Feature-specific content inside hero cards, summaries, cards, rows, sheets, and settings.
- The exact implementation framework (Compose, SwiftUI, Flutter, web, etc.), as long as tokens and behavior match.

### Never do

- Hardcode fallback colors inside dynamic-mode components, or leave hero/category colors fixed when dynamic is on.
- Introduce new custom hues, gradients, or blended colors in dynamic mode.
- Turn every button, chip, or card into a signature pill; sprinkle the sparkle motif everywhere; add continuous sparkle animation.
- Let the pill shimmer react to taps or add touch ripple/dimple/push distortions over it.
- Use fixed heights for text containers; break words mid-word at large font scale (`Downloa / ds` is a failure); use 1dp gray borders around every card.
- Animate scroll/list updates with long bouncy springs; skip reduced-motion handling.
- Rely on color alone for state; use unlabeled decorative icons for destructive or ambiguous actions.

---

## The 12 non-negotiables

1. **One active scheme:** components consume semantic roles from the active theme; screens never read literal colors.
2. **Complete mode switch:** static-off uses the full Multicolor palette; dynamic-on uses only direct OS palette roles. Shape/layout/type never change when switching.
3. **Calm canvas:** most surfaces are neutral scheme surfaces; accent fills are for a hero card and the 1–2 most important actions per surface.
4. **One signature motif:** four-point sparkle in a circular badge, colored by the active palette, used as wordmark mark, primary-pill badges, and one small accent per card.
5. **One ambient motion:** the upright-star lattice shimmer flows only inside enabled Solid/Hero signature pills; no touch reaction; reduced motion freezes it.
6. **Tactile controls:** pills and primary controls press to 0.95 scale on a quick spring with one confirm haptic; ripple stays subtle.
7. **Shape system:** pill = fully rounded; sheets = 32dp top corners; hero/large cards = 28dp; cards = 24dp; small cards/icon tiles = 20dp/14dp. No ad-hoc radii.
8. **4dp grid:** 16dp screen padding, 20–24dp between sections, 8–12dp within; 48dp minimum touch targets.
9. **Readable by construction:** 4.5:1 text contrast over all gradient/animation stops; 3:1 non-text badge lobes; 200% text reflows and grows containers via `heightIn(min)`.
10. **Plan before mutation:** every move/delete/batch action shows a plan, confirms, executes with progress, and offers Undo via snackbar.
11. **Offline-honest fonts and assets:** system sans-serif by default; vector/shader-drawn shimmer and sparkle; no remote fonts or raster glow GIFs.
12. **One theme, chosen by the user:** dynamic/wallpaper color is an explicit setting, off by default; when on, every in-app element follows it.

---

## Suggested repo placement

```text
docs/design/
├── README.md                      # this file
├── 01-design-principles.md
├── 02-color-system.md
├── 03-typography.md
├── 04-shape-spacing-layout.md
├── 05-components.md
├── 06-motion-haptics.md
├── 07-accessibility-content.md
├── 08-screen-patterns.md
├── 09-design-tokens-template.md
├── 10-new-app-checklist.md
├── 11-refactor-playbook.md
└── 12-ai-agent-prompt.md
```
