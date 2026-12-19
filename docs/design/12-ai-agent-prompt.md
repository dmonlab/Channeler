# 12 · AI Agent Prompt Templates

Use these prompts with an AI coding assistant when generating or refactoring UI from this template. Attach or point the agent at the whole folder and include the relevant product context. Replace `[bracketed]` text before sending.

---

## Prompt A — New app / new screen generation

```text
You are implementing UI for [PRODUCT] using the design guidelines in docs/design/ (README.md and files 01–12). Treat the design system as a locked contract, not inspiration.

Product context:
- Platform/framework: [e.g., Kotlin Compose, SwiftUI, Flutter, React/CSS]
- Screen(s) to build: [names + purpose of each]
- Domain nouns: [e.g., folders/items/tags, projects/tasks]
- Category slots (6): [Slot1=…, Slot2=…, …]
- Data available: [models/mock data/gateway; what is real vs mock]
- Platform dynamic theming support: [yes (Material You/OS palette) / no]
- Icon family and existing theme entry point(s): [paths]

Before editing, read README.md, 01-design-principles.md, 02-color-system.md, 03-typography.md, 04-shape-spacing-layout.md, 05-components.md, 06-motion-haptics.md, 07-accessibility-content.md, 08-screen-patterns.md, and 09-design-tokens-template.md.

Hard constraints:
1. Implement the theme/token layer first if missing: one active scheme (static Multicolor default; dynamic OS palette as explicit persisted setting default off), one pure resolved signature palette (badge disc/lobes, glyph lobes, pill fill/label/gloss, hero stops/content, six category pairs). No literal colors, radii, font sizes, or one-off spacing in screens/components.
2. Dynamic mode uses ONLY direct active-scheme roles (or the specified on-role selection lists with ≥ 4.5:1 worst-case); no blends, whitening, custom scrims, or fallback leakage. Static mode uses only fallback tokens. Toggling modes must not change shape/layout/type.
3. Follow the component anatomy and sizes in 05-components.md exactly, including the signature pill: upright four-point star lattice, 7/6dp cells, tip 0.04–0.54 cap 0.58, two slow traveling bell-curve distortion bubbles, capped 0.48-cell stretch, stars mostly disappearing outside bubbles, two-zone edge 7/6dp with 1.5dp feather at 0.55, whole-star label mask (−40% energy, −38% max size), no aura/scrim/ring/shadow, static-only 14% top gloss, no touch reaction, draw-phase clock, animated fallback parity, reduced-motion static freeze, 0.95 press spring + one confirm haptic.
4. Use heightIn(min=…), never fixed heights for text; minimum 48dp touch targets; reflow category grid 3→2→1 horizontal tiles (2 horizontal cols ≥600dp; 2 cols at fontScale≥1.3 or width<340dp; horizontal tiles at ≥1.8) and content grid 2→1 at ≥1.6 or width<320dp; whole pills wrap as units; nav labels cap 1.3× single line; no mid-word breaks/clipped primary labels at 200%.
5. All mutating/destructive actions use Preview plan → Confirm → Execute/progress → result snackbar with Undo; destructive confirmation uses error roles + explicit verb; no silent no-ops; unavailable actions disabled/hidden with short honest reasons; no fake cloud/AI/notification affordances or invented data.
6. Use system sans-serif (no remote fonts), vector/Canvas/shader-drawn shimmer/sparkle (no raster glow assets), one rounded icon family; expose semantics + non-semantic decoration as specified.
7. Keep changes consistent with existing project structure/style, do not delete unrelated user work, and do not add network permissions/SDKs/analytics unless explicitly required.

Implementation order:
a) Inspect existing theme/tokens/components/screens and report gaps.
b) Add/adjust tokens + pure layout helpers + tests (palette contrast/membership, breakpoints, progress fraction).
c) Implement or update shared components with previews (light/dark, dynamic on/off where relevant, normal + 200%).
d) Build screens in the section order/structure from 08-screen-patterns.md using mock data through a clear gateway interface if real data isn't wired yet.
e) Add tests covering navigation/flows, settings persistence, reduced motion/freeze behavior where practical, and guards against literal colors in UI code.

Verification (required in your final report):
- List files changed and which components/screens use which tokens.
- Run build/tests/lint and report results.
- Self-check the visual acceptance checklist in 08-screen-patterns.md and flag anything not verifiable without a device.
- Confirm no literal colors outside token definitions; static and dynamic resolution tests pass; 200% breakpoint tests pass; no fake capabilities added.
```

---

## Prompt B — Refactor an existing UI to this style

```text
Refactor the UI of [PRODUCT] to follow the design guidelines in docs/design/ (README.md and files 01–12). Preserve behavior, data flow, navigation semantics, and tests unless explicitly changing presentation. Work in reviewable slices and do not delete unfamiliar/user changes.

Scope:
- App/framework/location: [paths]
- Areas to refactor: [screens/components or "all UI"]
- Platform dynamic theming support: [yes/no; if yes, add explicit persisted setting default off]
- Existing theme/token sources, icon family, screenshots/tests: [paths/notes]
- Domain category slots (6): [Slot1=…, …]

Read README.md and 01–11 before editing. Treat README "Customization contract" and "12 non-negotiables" as hard constraints.

Process:
1. Audit: produce an inventory of literal colors, ad-hoc fonts/radii/spacing, fixed text heights, sub-48dp touch targets, borders/shadows/glass, duplicate custom components, touch-reactive/auto-looping animation, missing preview/confirm/undo, missing semantics, and 200% overflow risks across the target UI. Put the audit table in your response (and docs/design/refactor-audit.md if asked).
2. Foundations first: add semantic color roles (complete static light/dark Multicolor; OS dynamic if supported as explicit persisted default-off setting), pure signature palette resolver with no blends/custom scrims in dynamic mode, single type object (system sans), shape/spacing/motion/icon tokens, and a debug gallery route/surface (debug-only if it's an app screen). Add contrast/membership tests and a token-leak guard/test.
3. Map legacy values to roles (backgrounds→surface, cards→surfaceContainer steps, primary CTA→Tonal pill or SignaturePill only for the 1–2 top actions per surface, smart/hero→HeroCard + Solid/Hero pill, selected→primaryContainer + check, error→error roles, category accents→six palette slots resolved centrally). Do not invent new hues per screen; if no role fits, use an existing role or record a deliberate design revision.
4. Migrate shared components in the order from 11-refactor-playbook.md (sparkle badge/glyph → SignaturePill → HeroCard → SearchPillBar → SummaryCard/progress → category/content cards+adaptive grids+ListRow/icon tile → chips → BottomBar → FloatingPill → DetailSheet/InfoPanel/OperationRow/dialogs → shared states). Keep each component's API/placement flexible (modifier, no hardcoded margins), min-height semantics, 48dp targets, disabled behavior, semantics, previews (light/dark, dynamic on/off, 200%). Delete legacy variants once unused.
5. Layout/a11y pass: replace fixed text heights with heightIn(min), add pure tested breakpoint helpers (category 3→2→1 horizontal tiles at 2 cols when fontScale≥1.3/width<340dp; horizontal tiles ≥1.8, 2 horizontal cols ≥600dp; content grid 2→1 at ≥1.6 or width<320dp; wide adds columns), flow-wrap whole pills, cap nav labels 1.3× single-line, no mid-word breaks/clipping at 200%, focus order, semantics vs decorative, reduced-motion freeze for shimmer, no color-only state.
6. Screen/flow pass: apply 08-screen-patterns.md structure (app shell ≤4 tabs, selection mode behavior, Overview order, Browse header/breadcrumbs/chips/grid/rows/floating pill/menu/states, Detail sheet structure incl. wrapping compact Solid smart pills/info panel/operation rows/focus order, Hub cards with disabled reasons, Settings Appearance/Behavior/Trash/About persisted + no fake controls, shared states), operation pipeline Preview plan → Confirm → Execute/progress (survives dismiss) → Undo snackbar + destructive confirmation + partial failure details + positive no-op; copy voice from 07-accessibility-content.md (plain/honest/deterministic/sentence case, pills never all caps).
7. Signature motion: implement the locked shimmer contract from 06-motion-haptics.md if pills are in scope (upright whole stars on fixed 45° lattice, 7/6dp cells, tip 0.04–0.54 cap 0.58, two slow traveling bell-curve distortion bubbles, capped 0.48-cell stretch, stars mostly disappearing outside bubbles, two-zone edge 7/6dp/1.5dp feather at 0.55, whole-star label mask −40% energy/−38% max size, no touch uniforms/dimple/ripple/push, no aura/scrim/ring/shadow, static-only 14% top gloss, no gloss dynamic, draw-phase clock, guard shader failure with fully animated fallback, force-fallback debug toggle, OS animators-off → static star grid while press/haptics stay). If split into a later slice, keep the pill API stable with a static placeholder fill for now.
8. Tests/guards: palette resolution (static fills/labels; dynamic direct-role membership; ≥4.5:1 text; ≥3:1 lobes; no custom blends dynamic), breakpoint helpers, progress fraction, UI flows (navigation/search/filters/selection/sheets/preview/undo/settings persistence/back), reduced-motion behavior, builds/lint, and any offline/no-network manifest guards if product claims offline.
9. Verification: run build/tests/lint. Report changed files, audit before/after, tests run + results, and a screen-by-screen pass/fail against the visual acceptance checklist in 08-screen-patterns.md, noting anything requiring on-device review (shimmer look/press feel/fallback parity).

Common failure modes to avoid: partial dynamic theming or fallback leakage; custom scrims/blends in dynamic mode; shimmer touching taps, stars rotating/merging, half-modulated stars, ring/shadow, frozen fallback or recomposition per frame; fixed grids at 200% / mid-word breaks; 1dp borders/drop-shadow cards; signature-pill inflation; continuous sparkle/card animation; remote/bundled unlicensed fonts; fake toggles/data/affordances; scaling the whole gallery instead of only the preview stage. Flag any existing behavior that conflicts with safety/accessibility so the user can decide before you change it.
```

---

## Prompt C — Focused slice: implement or lock one component

```text
Implement/refine [COMPONENT] for [PRODUCT] according to docs/design/ (README.md and relevant sections: 01 principles, 02 color, 03 type, 04 shape/spacing/reflow, 05 components, 06 motion, 07 accessibility).

Context: framework [X], theme entry [path], tokens [path], existing component [path or new], call sites [screens].
Requirements:
- Consume only active theme roles + resolved signature palette; no literal colors/radii/font sizes/spacing. [If SignaturePill: follow its locked anatomy + shimmer contract exactly, including fallback parity, draw-phase clock, reduced-motion freeze, static-only top gloss, 0.95 press spring, one confirm haptic, no touch shimmer reaction.]
- Flexible API: accepts modifier, no hardcoded margins, exposes enabled/compact/style/etc. as applicable; min 48dp touch; heightIn(min) growth; semantics for interaction, decorative art non-semantic; disabled behavior clear and non-animated.
- Previews: light, dark, dynamic on/off where relevant, normal + 200% text scale, narrow width; keep gallery chrome at normal scale.
- Tests: contrast/resolution/layout fraction/breakpoint or interaction tests appropriate to the component; guard against literal colors outside token files.
- Report: files changed, test/build results, and checklist pass/fail items.
Do not refactor unrelated screens; keep the change scoped and consistent with surrounding code.
```

---

## Prompt D — Audit only (no edits)

```text
Audit the UI in [paths] against docs/design/ (README.md and files 01–11) without editing files. Produce a Markdown table: File/Component | Area (color/type/shape/spacing/reflow/a11y/motion/safety/content) | Observed violation (quote line/value) | Target token/component/rule | Severity (blocker/high/medium/low). Prioritize the audit by: dynamic/color contract violations, accessibility/200% failures, signature pill/shimmer drift, safety/plan-undo gaps, component/token drift, copy. Also list 3–5 concrete first PRs you recommend, each small and reviewable. Do not invent checks you couldn't verify from the source.
```
