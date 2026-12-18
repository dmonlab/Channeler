# 02 · Color System

## 1. Architecture

The theme resolves **one active color scheme** and provides it through the platform theme (roles named like Material 3 `ColorScheme` here; map to equivalent semantic roles elsewhere). On top of that it resolves **one signature palette** that derives every motif, pill, hero, and category color from the active mode.

```text
Theme
├── active ColorScheme (static Multicolor light/dark OR dynamic OS light/dark)
├── resolved SignaturePalette
│   ├── badge disc + four lobe colors
│   ├── glyph four lobe colors (same as badge lobes)
│   ├── solid pill fill (base / highlight / sparkle) + label
│   ├── hero pill fill (base / highlight / sparkle) + label
│   ├── hero card stops (start / middle / end) + content
│   ├── category palettes (container / onContainer) × N
│   └── static-only top gloss (null in dynamic mode)
└── semantic motion/shape/type tokens
```

**Hard rule:** screens and components never read literal colors directly. They read active scheme roles or the resolved signature palette. Literal color values exist only inside the static fallback token table(s), the fallback category table, and tests.

## 2. Static Multicolor default (dynamic off)

Working default: **dynamic color is off**. Static mode is a complete, fixed palette in two modes: matte obsidian/anthracite dark and porcelain light. It is the fallback palette and is never read in dynamic mode.

### 2.1 Core role tokens

| Role | Light | Dark |
|---|---|---|
| `primary` | `#1A73E8` | `#8AB4F8` |
| `onPrimary` | `#FFFFFF` | `#0E2447` |
| `primaryContainer` | `#D2E3FC` | `#1F293B` |
| `onPrimaryContainer` | `#041E49` | `#D2E3FC` |
| `inversePrimary` | `#8AB4F8` | `#1A73E8` |
| `secondary` | `#188038` | `#81C995` |
| `onSecondary` | `#FFFFFF` | `#0F331A` |
| `secondaryContainer` | `#CEEAD6` | `#1D2F25` |
| `onSecondaryContainer` | `#072711` | `#CEEAD6` |
| `tertiary` | `#B06000` | `#FDD663` |
| `onTertiary` | `#FFFFFF` | `#3B2E00` |
| `tertiaryContainer` | `#FEEFC3` | `#362F1B` |
| `onTertiaryContainer` | `#261900` | `#FEEFC3` |
| `error` | `#D93025` | `#F28B82` |
| `onError` | `#FFFFFF` | `#410E0B` |
| `errorContainer` | `#FAD2CF` | `#382324` |
| `onErrorContainer` | `#410E0B` | `#FAD2CF` |

### 2.2 Neutral and surface roles

| Role | Light | Dark |
|---|---|---|
| `background` / `surface` | `#F8F8FA` | `#121214` |
| `onBackground` / `onSurface` | `#18181B` | `#F2F2F7` |
| `surfaceVariant` | `#EFEFF4` | `#27272D` |
| `onSurfaceVariant` | `#686873` | `#A0A0AB` |
| `surfaceTint` | `#1A73E8` | `#8AB4F8` |
| `inverseSurface` | `#18181B` | `#F2F2F7` |
| `inverseOnSurface` | `#F8F8FA` | `#121214` |
| `outline` | `#C6C6D0` | `#4A4A55` |
| `outlineVariant` | `#E0E0E7` | `#2E2E35` |
| `scrim` | `#000000` | `#000000` |
| `surfaceBright` | `#FFFFFF` | `#27272D` |
| `surfaceDim` | `#E5E5EC` | `#121214` |
| `surfaceContainerLowest` | `#FFFFFF` | `#0E0E10` |
| `surfaceContainerLow` | `#F3F3F7` | `#18181C` |
| `surfaceContainer` | `#FFFFFF` | `#1E1E22` |
| `surfaceContainerHigh` | `#EFEFF4` | `#27272D` |
| `surfaceContainerHighest` | `#E5E5EC` | `#533B49` (muted dark plum anchor) |

> The dark `surfaceContainerHighest` deliberately carries the muted dark-plum accent anchor `#533B49`. Keep this behavior if you keep the static palette.

## 3. Signature accent tokens (static fallback only)

Use generic semantic names in code (for example `accentContainer`, `accentGradientStart`). Values below are the locked reference defaults for the muted dark plum family.

| Token | Default | Usage |
|---|---|---|
| `accentContainer` | `#533B49` | Dark `surfaceContainerHighest` and hero/pill anchor (muted dark plum) |
| `accentGradientStart` | `#6B4B5D` | Lighter mauve end of the dark hero card gradient |
| `accentGradientEnd` | `#3F2A37` | Deep plum end of the dark hero card gradient |
| `accentHeroPillStart` / `End` | `#533B49` / `#8A5C73` | Static fallback highlight range for the Hero signature pill |
| `onAccent` | `#F5EBF0` | Dark-fallback pill and hero-card label/icons on plum |
| `accentTopGloss` | `#FFFFFF` at 14% alpha → transparent | Static top-edge gloss on fallback Solid/Hero pills only; **null** in dynamic mode |
| `accentShadow` | `#24151F` | Optional soft ambient shadow, low alpha (not used as a pill outline) |
| `badgeDisc` | `#FFFFFF` | Static fallback circular disc behind the sparkle |
| `motifCoral` | `#F28B82` | Sparkle gradient start / upper-left lobe |
| `motifGold` | `#FDD663` | Sparkle gradient stop / upper-right lobe |
| `motifMint` | `#81C995` | Sparkle gradient stop / lower-right lobe |
| `motifIris` | `#8AB4F8` | Sparkle gradient end / lower-left lobe |

**Static pill and hero fills** (all sampled stops keep ≥ 4.5:1 against the label):

| Context | Fill stops (base → highlight → sparkle) | Label |
|---|---|---|
| Solid pill — dark | `#3F2A37 → #533B49 → #765267` | `#F5EBF0` (`onAccent`) |
| Hero pill — dark | `#533B49 → #765267 → #8A5C73` | `#F5EBF0` (`onAccent`) |
| Solid pill — light | `#EAD9F8 → #F3E8FD → #C58AF9` | `#3F2A37` |
| Hero pill — light | `#EAD9F8 → #F3E8FD → #C58AF9` | `#3F2A37` |
| Hero card — dark | `#6B4B5D → #533B49 → #3F2A37` | `#F5EBF0` |
| Hero card — light | `#F3E8FD → #EAD9F8 → #DDC6F3` | `#3F2A37` |

Light theme uses lilac/plum hero and pill panels with dark-plum content so no dark blocks sit on the porcelain canvas. If contrast drops in a custom dark palette, deepen the end color before lightening the label. Keep all plum stops in one family.

## 4. Category palette

Category color selection belongs to the signature palette resolver, **not** hardcoded per card, so cards re-theme automatically with the active mode. Provide six semantic category slots; rename them for your domain but keep the slot-to-tone mapping or assign deliberately.

### Dynamic off — fixed mineral-pastel palette

| Slot (reference mapping) | Tone token | Light container | Light onContainer | Dark container | Dark onContainer |
|---|---|---|---|---|---|
| Slot 1 (Downloads) | Mint | `#E6F4EA` | `#072711` | `#1D2F25` | `#CEEAD6` |
| Slot 2 (Images) | Coral | `#FCE8E6` | `#410E0B` | `#382324` | `#FAD2CF` |
| Slot 3 (Documents) | Iris | `#E8F0FE` | `#041E49` | `#1F293B` | `#D2E3FC` |
| Slot 4 (Audio) | Plum | `#F3E8FD` | `#533B49` | `#533B49` | `#F3E8FD` |
| Slot 5 (Archives) | Gold | `#FEF7E0` | `#261900` | `#362F1B` | `#FEEFC3` |
| Slot 6 (Trash) | Moonstone | `#F1F3F4` | `#18181B` | `#25282E` | `#F2F2F7` |

Extended accent tokens for cards, folder/file accents, filter chips, and storage segments: Iris `#8AB4F8` (dark container `#1F293B`, light `#E8F0FE`); Coral `#F28B82` (`#382324`, `#FCE8E6`); Gold `#FDD663` (`#362F1B`, `#FEF7E0`); Mint `#81C995` (`#1D2F25`, `#E6F4EA`); Moonstone `#B4BCC8` (`#25282E`, `#F1F3F4`); Plum `#C58AF9` (`#533B49`, `#F3E8FD`).

### Dynamic on — direct scheme role pairs (no custom hues)

| Slot | Container role | Content role |
|---|---|---|
| 1 | `primaryContainer` | `onPrimaryContainer` |
| 2 | `tertiaryContainer` | `onTertiaryContainer` |
| 3 | `secondaryContainer` | `onSecondaryContainer` |
| 4 | `surfaceContainerHigh` | `onSurface` |
| 5 | `surfaceContainerHighest` | `onSurface` |
| 6 | `surfaceVariant` | `onSurfaceVariant` |

Category icons use the content role; the icon tile uses `onContainer` at 10% alpha. In dynamic mode the first three tiles are wallpaper-accent containers and the last three are scheme-neutral surfaces, keeping the grid theme-coherent in light and dark.

## 5. Dynamic mode contract (OS palette, for example Material You)

- On platforms with a wallpaper/system palette (Android 12+ Material You, or an equivalent OS accent system), offer an explicit setting "Wallpaper colors" in Appearance. Default: **off**. Persist the choice. If unsupported, hide/disable the setting with an explanation.
- Dynamic mode uses the system's light or dark scheme matched to the active light/dark theme. **Every** in-app element follows it — pills, labels, badges, glyphs, hero card, category tiles, folders, storage, navigation, sheets, dialogs, inputs, ripples, disabled states.
- **No custom colors in dynamic mode:** direct scheme roles only. No literal colors, no `lerp`/blending, no whitening, no hand-made scrim colors. Reducing a scheme role's alpha for texture/icon-tile backgrounds is allowed; introducing a new hue or shade is not.
- Pill/badge alpha for disabled/texture states and `Icon`/`Text` tints still apply.

### 5.1 Dynamic palette resolution

| Element | Dynamic-off (static fallback) | Dynamic-on (direct scheme roles only) |
|---|---|---|
| Backgrounds, surfaces, containers, outline, scrim, search, cards, sheets, dialogs, menus, snackbars, inputs, ripples | Static scheme | Active scheme roles |
| Tonal pills, chips, selected grid/folder states, bottom-nav indicator, progress, disabled tonal states | Static scheme | Active scheme roles |
| Solid/Hero pill fill + flow | See static fills (§3) | `base = surfaceContainerHighest`, `highlight = primaryContainer`, `sparkle = tertiaryContainer`; **no custom gloss** |
| Solid/Hero pill label | `onAccent` (dark-fallback `#F5EBF0`, light-fallback `#3F2A37`) | First role in `[onPrimaryContainer, onSurface, onSecondaryContainer, onTertiaryContainer]` reaching 4.5:1 over all sampled fill mixes; if none passes, the highest-contrast role in that list. No white/black literals, no custom scrim. |
| Hero card background | Static gradient (§3) | Static **two-stop** `primaryContainer → secondaryContainer` (no pale tertiary edge, no glow/particles) |
| Hero card content | `onAccent` | First role in `[onPrimaryContainer, onSecondaryContainer, onSurface]` passing 4.5:1 against sampled gradient stops; otherwise highest-contrast of that list |
| Sparkle badge disc + lobes, glyph lobes | Disc `#FFFFFF`; lobes Coral TL / Gold TR / Mint BR / Iris BL | Disc `surfaceContainerLowest`; lobes `primary` TL, `tertiary` TR, `secondary` BR, `onSurfaceVariant` BL. `SparkleGlyph` uses the same lobes everywhere (including the dynamic hero card). |
| Category tiles | Six static mineral-pastel pairs (§4) | Six direct scheme role pairs (§4) |

### 5.2 Label contrast algorithm (dynamic mode)

1. Sample the pill fill at its three stops plus mixes between base→highlight and highlight→sparkle at `t = 0.25, 0.5, 0.75` (and equivalent gradient interpolation samples for the hero card).
2. For each candidate "on" role in priority order, compute the worst-case WCAG contrast ratio (`(L_lighter + 0.05) / (L_darker + 0.05)`) against all samples.
3. Pick the first candidate with worst-case ≥ **4.5:1**; if none passes, pick the candidate with the best worst-case contrast.
4. Never fall back to a literal white/black or a custom scrim when no role passes.

### 5.3 Theme-invariance rule

Switching dynamic on/off changes **colors and label tones only**. Pill/badge/hero/category shape, sizing, icon geometry, layout, and typography stay identical. Toggling the setting must visibly re-theme every in-app element, including the hero card and category tiles, without re-layout.

## 6. Semantic colors

- Errors and destructive confirmations use the active scheme's `error` / `errorContainer` roles. Trash is not styled as an error until the user initiates permanent deletion.
- Storage or primary progress uses a `primary` → `tertiary` gradient from the active scheme on a `surfaceContainerHighest` track, so it follows dynamic theming. Switch the fill to `error` only when critically full at a documented threshold.
- Undo confirmations use a standard snackbar with an action; do not invent a new accent color for success.

## 7. Contrast and audit requirements

- All labelled text resolves an on-color with **≥ 4.5:1** contrast against every gradient stop, fill mix, animation wave state, and pressed/dimmed region. Tests cover representative dynamic light/dark schemes.
- Badge sparkle lobes are **≥ 3:1** against their disc and remain distinguishable in dark and light themes.
- Static-mode palette resolution may only use static fallback tokens; dynamic-mode resolution may only read scheme roles and choose among paired on-roles. It must not blend or compute new colors.
- Literal colors are restricted to the static token definitions and fallback category table. Add an automated check or grep-based guard to prevent literals leaking into components/screens.
- Verify: fallback fills/labels; dynamic fills/badge/hero/category colors are direct members of the active scheme's roles; label/content contrast ≥ 4.5:1 in light and dark dynamic schemes; badge lobes ≥ 3:1 against disc; no custom blended colors in dynamic resolution.
