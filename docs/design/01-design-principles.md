# 01 · Design Principles

## 1. Design intent

The product should feel like a **next-generation, honest tool**: intelligent in presentation, calm in use, and transparent in behavior.

- **Tactile, not skeuomorphic.** Soft tonal surfaces, generous squircles, and pill controls with subtle depth. No hard borders, no glassmorphism panels, no heavy drop shadows.
- **Calm canvas, confident actions.** Most of the screen uses neutral active-scheme surface roles. The accent family (muted dark plum in the static palette) is reserved for hero moments and primary "do the smart thing" actions.
- **Optimistic but safe.** Motion is springy and responsive. Destructive or moving operations always show a plan before execution.
- **One signature motif.** A four-point multi-color sparkle inside a circular badge identifies the product and its primary pills. It is not sprinkled on every surface. Its colors follow the active palette: a pure white disc with a Coral → Gold → Mint → Iris multi-stop gradient when dynamic color is off; a `surfaceContainerLowest` disc with scheme-derived lobes when dynamic color is on.
- **Expressive without noise.** A tiny sparkle accent on cards is enough. Only the signature pill carries continuous motion — a diagonally rotated lattice of four-point stars/diamonds flowing across the pill fill as a wave of size and brightness. Everything else stays calm.
- **One theme, chosen by the user.** When OS/wallpaper dynamic color (for example Material You) is enabled, every theme-driven control — including the signature pill's animated fill, sparkle badges, and accent glyphs — follows that scheme. When it is off, the complete static Multicolor default applies. No partial or ad-hoc mixing.

## 2. The color budget (hierarchy rule)

Think of color as a finite budget per screen.

| Layer | Share of screen | What belongs here |
|---|---|---|
| **Canvas and surfaces** | ~85–90% | Background, surface containers, tonal cards, search field, navigation, sheets, dialogs, inputs, list rows. Use active scheme surface roles or the static obsidian/porcelain neutrals. |
| **Semantic category and status tones** | small, localized | Category cards/tiles, file-type icon tiles, storage progress, error/destructive states, selected tonal states. Six restrained mineral-pastel tones in static mode; direct scheme role pairs in dynamic mode. |
| **Signature accent** | one hero moment + 1–2 actions per surface | Hero/banner card gradient, enabled primary "smart" action pills, floating action pill, sparkle badge/glyph. |

Rules:

- On any given surface, reserve the signature action pill for the **one or two most important actions**. Do not turn every button, chip, or card into one.
- The bridge between neutral and accent is **tonal hierarchy**: use surface-container steps (`surfaceContainerLowest` → `Highest`) and tonal pills/chips rather than outlines and shadows.
- Keep tonal hierarchy through surface-container steps. **Do not add 1dp gray borders around every card.**
- If everything is accented, nothing is. Decorative sparkles are static, small, and limited to one accent per card.

## 3. Signature motif discipline

- **What it is:** a crisp four-point sparkle vector clipped to a circular badge. In static mode the disc is pure white (`#FFFFFF`) and the four lobes are Coral (top-left), Gold (top-right), Mint (bottom-right), and Iris (bottom-left), reading as a native multi-stop gradient — never a blank disc or a single center radial blob. In dynamic mode the disc is `surfaceContainerLowest` and the lobes are `primary`, `tertiary`, `secondary`, and `onSurfaceVariant` in that same quadrant order.
- **Where it appears:** brand mark in the app bar, inside primary signature pill badges, and as a small top-right accent on category/content cards. `SparkleGlyph` uses the same four-lobe coloring everywhere.
- **Where it does not appear:** every button, every chip, every decorative divider, loading spinners, or as a substitute for a clear icon or text label.
- **Never animate the standalone sparkle.** Only the signature pill's fill carries continuous ambient motion.
- Draw the sparkle and shimmer with vector/Canvas/shader code — **never bundle raster glow images or animation GIFs**.

## 4. Expressive without noise

There is exactly **one continuous motion** in the system: the ambient upright-star lattice inside enabled Solid/Hero signature pills. It flows as slow traveling bell-curve distortion bubbles that swell and brighten stars, stretch local spacing, and let stars mostly disappear outside the bubbles. It ignores taps. Everything else (cards, sparkles, navigation, lists) is still until directly manipulated.

- Notifications of success use motion only as a short spring/scale response to the user's own action.
- Loading states use skeletons/placeholders instead of blocking spinners where possible.
- Haptics confirm direct taps on primary actions; they do not fire on scroll or chip toggles.

## 5. Optimistic but safe

The interface feels alive, but never surprises the user with unreviewed data changes.

1. Any move, rename, archive, compress, or delete operation starts with a **deterministic plan** (what will happen, what will be skipped, why).
2. The user sees a **preview sheet** and explicitly applies/cancels.
3. Progress is shown for long operations; the operation survives sheet dismissal or is kept visible.
4. Completion is announced in a **snackbar with Undo**. Partial failures report counts and offer details.
5. Permanent deletion uses explicit destructive confirmation and error roles; trash is not styled as an error until permanent deletion is initiated.
6. Unavailable actions are hidden or disabled with a **short, honest reason** — never a silent no-op and never a fake success.

## 6. One theme, chosen by the user

The theme system resolves **one active color scheme** and exposes it through the platform theme. Components consume semantic roles from it.

| Mode | What the user sees | How components get color |
|---|---|---|
| **Static Multicolor (default, dynamic off)** | Complete fixed palette: matte obsidian/anthracite dark or porcelain light neutrals, muted dark plum hero/pills, white-disc Coral → Gold → Mint → Iris sparkle, six mineral-pastel category tones. In light theme the hero/pills become light lilac/plum panels with dark-plum content so no dark blocks sit on a light canvas. | Fixed fallback tokens only. |
| **Dynamic (OS palette, for example Material You, dynamic on)** | Every in-app element follows the wallpaper/OS palette: pills, hero card, categories, folders, storage, navigation, sheets, badges, accent sparkles, dialogs, inputs, ripples. | Direct roles from the active OS scheme only. No literal colors, no `lerp`/blending, no whitening, no hand-made scrims. Reducing a scheme role's alpha for texture/icon-tile backgrounds is allowed; introducing a new hue or shade is not. |

Switching dynamic on/off changes colors and label tones, **not** shape, sizing, icon geometry, or layout. Dynamic color is an explicit setting (for example "Wallpaper colors") in Appearance settings, available where the platform supports it, and **off by default**. On non-Android platforms, use the OS-provided accent/system palette if one exists; otherwise the static Multicolor palette is the sole active scheme.

## 7. Accessibility and adaptation are built in

- Touch targets are at least **48dp × 48dp**, even when the visible chip is 32dp tall.
- Labelled text resolves a paired "on" color with **≥ 4.5:1** contrast against every gradient/animation stop. Non-text badge lobes are **≥ 3:1** against their disc.
- Text scale up to **200%** must reflow layout and grow containers — not just enlarge text. No clipping, no ellipsis on primary labels, no mid-word breaks.
- Behavior is deterministic and testable through pure layout helpers; previews include normal and 200% scales in light and dark.
- Decorative shimmer, halftone dots, gloss, and sparkle carry **no semantics**. State is never communicated by color alone; pair it with scale, haptics, icons, text, or layout.

## 8. Voice and feel

- Plain, honest, deterministic language. Prefer "Review changes", "Moved 3 items to Documents", "This folder is empty" over hype or anthropomorphic assistant copy.
- Do not imply cloud, sync, AI, notifications, or network capabilities the product does not actually have.
- "Smart" actions are deterministic and explainable: the plan sheet states exactly what each step will do.

## 9. Do and don't

| Do | Don't |
|---|---|
| In dynamic mode, make every in-app color a direct active-scheme role — pills, labels, badges, glyphs, hero card, categories, chrome | Use literal colors, blends, whitening, or custom scrims in dynamic mode, or leave hero/category colors fixed when dynamic is on |
| Keep fixed Multicolor tokens only for the dynamic-off fallback | Hardcode fallback colors into dynamic-mode components alongside scheme roles |
| Keep the star lattice upright and whole: 7/6dp cells, 0.04–0.54 energy-driven tip, 0.58 cap, 0.48-cell capped bell-curve bubble stretch, full star fade-out outside bubbles, two-zone edge fade, whole-star text/edge attenuation | Let stars rotate with the lattice or merge into checkerboards; make the shimmer react to taps; reintroduce dimple/ripple/push or custom colors in dynamic mode |
| Keep shimmer ambient-only; standard 0.95 press squish and one haptic only; fallback renderer stays fully animated; animators-off freezes to a static grid | Add touch dimple/ripple/push overlays, freeze the fallback renderer, or recompose the pill every frame |
| Static mode: muted plum (dark) or lilac/plum (light) fills with correct content color and a visible four-lobe sparkle at 24–32dp; dynamic mode: pure scheme-role fills and badges with resolved on-colors | Let a single center radial gradient collapse the star into one orange blob; leave the white disc blank; use a blended fourth badge tone or custom scrim in dynamic mode |
| Reflow grids and tiles before labels break mid-word | Keep fixed 3/2-column grids at 200% and accept `Downloa / ds` |
| Keep debug gallery chrome at normal scale while previewing 200% components | Scale the whole gallery header/controls to 200% so the test screen becomes unusable |
| Reserve the signature pill for the one or two most important actions on a surface | Turn every button, chip, and card into a signature pill |
| Keep tonal hierarchy through surface-container steps | Add 1dp gray borders around every card |
| Draw shimmer and sparkle with vector/shader code | Bundle raster glow images or animation GIFs |
| Use one small, static sparkle accent per card | Animate sparkles continuously or distract from content labels |
| Animate press with a short spring and light haptic | Use long bouncy animations on scrolling or list updates |
| Provide clear text labels alongside icons | Rely on unlabeled sparkle icons for destructive or ambiguous actions |
| Check contrast, all-dynamic coloring, ambient-only shimmer, fallback parity, and 200% reflow for any explicit design revision | Assume baseline colors, merged stars, or fixed grids pass accessibility/visual review as-is |
