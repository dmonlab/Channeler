# 09 · Design Tokens Template (Portable)

Copy this file into your project and fill in the bracketed slots. Keep the **Contract** column intact: it is what makes the style feel like this system across platforms.

## 1. Token naming and layers

Use three layers so refactoring and dynamic theming stay safe:

```text
primitive tokens      raw values only (never referenced by screens)
  └─ semantic roles   e.g. surface, onSurface, primaryContainer, accentContainer
       └─ component tokens (optional aliases) e.g. pillFillLabel, sheetShape
```

Rules:

- Screens/components reference **semantic roles** (or a resolved palette object), never literals.
- Provide **one active scheme** (static Multicolor or dynamic OS palette) plus one **resolved signature palette**.
- Provide a central typography object, shape object, spacing scale, and motion object; never inline values in components.
- Dynamic mode reads only direct OS scheme roles and selects paired on-roles. Static mode reads only fallback tokens.

## 2. Starter token sheet (fill in)

### 2.1 Identity slots
| Slot | Your value | Notes |
|---|---|---|
| Product name / wordmark | `[ProductName]` | App-bar brand text, `titleLarge` SemiBold |
| Domain category slots (1–6) | `[Slot1] … [Slot6]` | Map to the six palette tones (Mint/Coral/Iris/Plum/Gold/Moonstone) |
| Icon set | `[Rounded icon family]` | One family, consistent stroke; 24/20/18dp sizes |
| Signature motif glyph | Four-point sparkle (default) | Keep geometry; coloring follows active lobes |
| Default corner/motion feel | Calm expressive (default) | Keep locked rules unless recording a design revision |

### 2.2 Color roles (semantic names)
Use Material-role names as a shared vocabulary even on non-Material platforms; map to your platform equivalents. Full reference values are in [`02-color-system.md`](02-color-system.md).

| Role group | Required roles | Reference default (static mode) |
|---|---|---|
| Core | `primary`, `onPrimary`, `primaryContainer`, `onPrimaryContainer`, `inversePrimary` | Light `#1A73E8` / `#FFFFFF` / `#D2E3FC` / `#041E49` / `#8AB4F8`; dark `#8AB4F8` / `#0E2447` / `#1F293B` / `#D2E3FC` / `#1A73E8` |
| Secondary | `secondary`, `onSecondary`, `secondaryContainer`, `onSecondaryContainer` | Light `#188038` / `#FFFFFF` / `#CEEAD6` / `#072711`; dark `#81C995` / `#0F331A` / `#1D2F25` / `#CEEAD6` |
| Tertiary | `tertiary`, `onTertiary`, `tertiaryContainer`, `onTertiaryContainer` | Light `#B06000` / `#FFFFFF` / `#FEEFC3` / `#261900`; dark `#FDD663` / `#3B2E00` / `#362F1B` / `#FEEFC3` |
| Error | `error`, `onError`, `errorContainer`, `onErrorContainer` | Light `#D93025` / `#FFFFFF` / `#FAD2CF` / `#410E0B`; dark `#F28B82` / `#410E0B` / `#382324` / `#FAD2CF` |
| Surfaces | `background`, `surface`, `onBackground`, `onSurface`, `surfaceVariant`, `onSurfaceVariant`, `surfaceTint`, `inverseSurface`, `inverseOnSurface` | Light `#F8F8FA` canvas, `#18181B` ink, `#EFEFF4`/`#686873` variant, tint `#1A73E8`, inverse `#18181B`/`#F8F8FA`; dark `#121214` canvas, `#F2F2F7` ink, `#27272D`/`#A0A0AB` variant, tint `#8AB4F8`, inverse `#F2F2F7`/`#121214` |
| Surface containers | `Lowest / Low / Container / High / Highest` | Light `#FFFFFF / #F3F3F7 / #FFFFFF / #EFEFF4 / #E5E5EC`; dark `#0E0E10 / #18181C / #1E1E22 / #27272D / #533B49` |
| Outlines/scrim | `outline`, `outlineVariant`, `scrim` | Light `#C6C6D0`, `#E0E0E7`, `#000000`; dark `#4A4A55`, `#2E2E35`, `#000000` |
| Bright/dim | `surfaceBright`, `surfaceDim` | Light `#FFFFFF`, `#E5E5EC`; dark `#27272D`, `#121214` |

### 2.3 Signature fallback tokens
| Token | Reference default |
|---|---|
| `accentContainer` | `#533B49` |
| `accentGradientStart` | `#6B4B5D` |
| `accentGradientEnd` | `#3F2A37` |
| `accentHeroPillStart` / `End` | `#533B49` / `#8A5C73` |
| `onAccent` | `#F5EBF0` |
| `onAccentLight` (light-mode content on lilac/plum) | `#3F2A37` |
| `accentTopGloss` | `#FFFFFF` @ 14% → transparent (static only; `null` dynamic) |
| `accentShadow` | `#24151F` (optional low alpha) |
| `badgeDisc` | `#FFFFFF` |
| `motifCoral` / `motifGold` / `motifMint` / `motifIris` | `#F28B82` / `#FDD663` / `#81C995` / `#8AB4F8` |
| Solid pill dark | `#3F2A37 → #533B49 → #765267`, label `#F5EBF0` |
| Hero pill dark | `#533B49 → #765267 → #8A5C73`, label `#F5EBF0` |
| Solid/Hero pill light | `#EAD9F8 → #F3E8FD → #C58AF9`, label `#3F2A37` |
| Hero card dark | `#6B4B5D → #533B49 → #3F2A37`, content `#F5EBF0` |
| Hero card light | `#F3E8FD → #EAD9F8 → #DDC6F3`, content `#3F2A37` |

### 2.4 Dynamic-mode mapping
| Element | Dynamic resolution |
|---|---|
| Pill fill | `surfaceContainerHighest → primaryContainer → tertiaryContainer` |
| Pill label | First of `[onPrimaryContainer, onSurface, onSecondaryContainer, onTertiaryContainer]` with ≥ 4.5:1 worst-case over sampled fill mixes; else highest worst-case in list |
| Hero card | Two-stop `primaryContainer → secondaryContainer`; content = first of `[onPrimaryContainer, onSecondaryContainer, onSurface]` with ≥ 4.5:1 worst-case over gradient samples; else highest worst-case |
| Badge disc / lobes | `surfaceContainerLowest` / `primary` TL, `tertiary` TR, `secondary` BR, `onSurfaceVariant` BL |
| Glyph lobes | Same as badge lobes everywhere |
| Category pairs (1–6) | `primaryContainer`/`onPrimaryContainer`, `tertiaryContainer`/`onTertiaryContainer`, `secondaryContainer`/`onSecondaryContainer`, `surfaceContainerHigh`/`onSurface`, `surfaceContainerHighest`/`onSurface`, `surfaceVariant`/`onSurfaceVariant` |
| Gloss | None |
| Everything else | Direct active OS scheme roles; no literals, no blends |

### 2.5 Category palette worksheet
| Your slot | Reference tone | Static light container / on | Static dark container / on | Dynamic container / content |
|---|---|---|---|---|
| `[Slot 1]` | Mint | `#E6F4EA` / `#072711` | `#1D2F25` / `#CEEAD6` | `primaryContainer` / `onPrimaryContainer` |
| `[Slot 2]` | Coral | `#FCE8E6` / `#410E0B` | `#382324` / `#FAD2CF` | `tertiaryContainer` / `onTertiaryContainer` |
| `[Slot 3]` | Iris | `#E8F0FE` / `#041E49` | `#1F293B` / `#D2E3FC` | `secondaryContainer` / `onSecondaryContainer` |
| `[Slot 4]` | Plum | `#F3E8FD` / `#533B49` | `#533B49` / `#F3E8FD` | `surfaceContainerHigh` / `onSurface` |
| `[Slot 5]` | Gold | `#FEF7E0` / `#261900` | `#362F1B` / `#FEEFC3` | `surfaceContainerHighest` / `onSurface` |
| `[Slot 6]` | Moonstone | `#F1F3F4` / `#18181B` | `#25282E` / `#F2F2F7` | `surfaceVariant` / `onSurfaceVariant` |

### 2.6 Non-color token values
| Group | Values |
|---|---|
| Spacing | 4, 8, 12, 16, 20, 24, 32; screen padding 16; section gap 20–24; intra-section 8–12; touch target 48 |
| Shapes | pill = full; sheetTop = 32 top; hero/cardLarge = 28; card = 24; cardSmall = 20; iconTile = 14; badge = circle |
| Type roles | headlineLarge 30/36 Bold; headlineSmall 24/30 SemiBold; titleLarge 20/26 SemiBold; titleMedium 16/22 SemiBold; bodyMedium 14/20 Regular; bodySmall 12/16 Regular; labelLarge 14/18 Medium; labelMedium 12/16 Medium (system sans-serif) |
| Motion | pressSpring damping 0.75 / stiffness 300; expressive medium-bouncy low; standard no-bouncy medium-low; quickFade 180ms; press scale 0.95 |
| Shimmer | 45° lattice; 7dp/6dp cells; tip 0.04–0.54, cap 0.58; two slow traveling bell-curve distortion bubbles; stretch capped at 0.48 cell; stars mostly disappear outside bubbles; edge band 7dp/6dp; 1.5dp feather at 0.55; text mask −40% energy / −38% max size |
| Breakpoints | Category 3 → 2 at fontScale ≥ 1.3 or width < 340dp → 1 horizontal at ≥ 1.8 (2 cols ≥ 600dp); Folder 2 → 1 at ≥ 1.6 or width < 320dp; nav labels cap 1.3×; text scale target 200% |
| Icons | 24 standard / 20 dense rows / 18 badge glyph |
| Counts/labels | Surface container steps for hierarchy; no 1dp card borders; 0.95 pill press; one confirm haptic; no touch shimmer reaction |

## 3. Cross-platform mapping examples

### 3.1 CSS custom properties (web)

```css
:root {
  /* Active semantic roles — inject static or dynamic values from the theme resolver */
  --color-primary: #1a73e8;
  --color-on-primary: #ffffff;
  --color-primary-container: #d2e3fc;
  --color-on-primary-container: #041e49;
  --color-surface: #f8f8fa;
  --color-on-surface: #18181b;
  --color-surface-container-lowest: #ffffff;
  --color-surface-container-low: #f3f3f7;
  --color-surface-container: #ffffff;
  --color-surface-container-high: #efeff4;
  --color-surface-container-highest: #e5e5ec;
  --color-outline: #c6c6d0;
  --color-error: #d93025;

  /* Resolved signature palette (static or dynamic resolver output) */
  --accent-container: #533b49;
  --on-accent: #f5ebf0;
  --sparkle-coral: #f28b82;
  --sparkle-gold: #fdd663;
  --sparkle-mint: #81c995;
  --sparkle-iris: #8ab4f8;

  /* Shape/space/type/motion */
  --radius-pill: 999px;
  --radius-sheet-top: 32px 32px 0 0;
  --radius-hero: 28px;
  --radius-card-large: 28px;
  --radius-card: 24px;
  --radius-card-small: 20px;
  --radius-icon-tile: 14px;
  --space-1: 4px; --space-2: 8px; --space-3: 12px; --space-4: 16px;
  --space-5: 20px; --space-6: 24px; --space-8: 32px;
  --touch-min: 48px;
  --font-sans: system-ui, -apple-system, "Segoe UI", Roboto, sans-serif;
  --dur-press: 160ms; --ease-press: cubic-bezier(.2,.8,.2,1);
}
```

Notes for web: set `color-scheme` on the root; use `rem` for all type and allow 200% browser zoom/text scaling; resolve dynamic/theming colors at runtime in one theme module and never hardcode values in component CSS; reduce an active role's alpha with `color-mix`/alpha only for allowed texture/icon tiles. If you support OS accent/palette, generate the full role set from it; otherwise use the static Multicolor role set.

### 3.2 Compose (Android) mapping
- `SynapseTheme`-style root composable wraps `MaterialExpressiveTheme(colorScheme, motionScheme = expressive, shapes, typography)`.
- Provide `LocalColorScheme` via theme and a `LocalSignaturePalette` (`staticCompositionLocalOf`) resolved once from `(colorScheme, darkTheme, dynamicColor)`.
- Dynamic scheme: `dynamicLightColorScheme(context)` / `dynamicDarkColorScheme(context)` on API 31+ (Android 12+); static scheme otherwise. Default `dynamicColor = false`.
- Use `RoundedCornerShape` tokens, `WindowInsets` handling, `heightIn(min = …)`, `AGSL RuntimeShader` on API 33+ with Canvas fallback, draw-phase frame clock for shimmer.

### 3.3 Design-tool mapping (Figma/tokens studio)
- Two variable collections/modes: `Color/Static` (Light/Dark) and `Color/Dynamic` (Light/Dark aliases), plus a `Signature` collection whose values switch by mode.
- Publish variables: surface containers, signature pill fill/label, badge lobes, category container/on, radii, spacing, type styles, motion notes.
- Use auto-layout everywhere with min-height semantics and hugging text; create component variants for pill (Hero/Solid/Tonal × Default/Compact × Enabled/Disabled), chips (Selected/Unselected/Scope), rows (Default/Selected/Disabled), cards (Default/Selected/Pinned/Trailing).
- Provide 200% text-scale frames for category grid, folder cards, hero pills; never apply scale to whole mockups only — reflow frames.

## 4. Pre-merge token audit

- [ ] No raw hex/rgb/hsl literals outside the token definition files and tests.
- [ ] No raw spacing/radius/font-size literals in screen/component files; use tokens.
- [ ] All dynamic-mode outputs are direct members of the active OS scheme roles (or selected on-role list); no blends/whitening/scrims.
- [ ] All static-mode outputs are fallback tokens; no dynamic values leak into fallback.
- [ ] Theme toggle re-themes every component without layout change.
- [ ] Contrast tests pass for static light/dark and representative dynamic light/dark schemes (text ≥ 4.5:1, badge lobes ≥ 3:1).
- [ ] 200% reflow helpers and previews exist; no fixed heights on text containers; no mid-word breaks.
- [ ] Shimmer renderer parity verified; fallback animated; reduced motion freezes; no per-frame recomposition.
- [ ] Debug/token gallery shows normal + 200% components with chrome at normal scale.
