# 03 · Typography

## 1. Font policy

- **Default font:** the platform system sans-serif (Roboto on most Android devices), referenced as `FontFamily.SansSerif`. The app must render fully offline.
- Do not bundle or fetch a proprietary/remote display font unless properly licensed font files are added and shipped locally. No runtime font fetching.
- Use **one family** across the product. Express hierarchy with size, weight, and color role — not extra typefaces.
- Keep type mixed-case. **Pill labels are medium weight and never all-caps.**

## 2. Type scale

Use scalable type units (`sp`, or `rem` on web) so OS font scaling applies. Line heights are exact pairings.

| Role | Size / line height | Weight | Usage |
|---|---|---|---|
| `displayLarge` | 57 / 64 | Regular (400) | Optional oversized marketing/onboarding display |
| `displayMedium` | 45 / 52 | Regular (400) | Optional oversized display |
| `displaySmall` | 36 / 44 | SemiBold (600) | Optional large hero display |
| `headlineLarge` | 30 / 36 | Bold (700) | Collapsing directory/page title, large top-level title |
| `headlineMedium` | 28 / 34 | SemiBold (600) | Optional section display |
| `headlineSmall` | 24 / 30 | SemiBold (600) | Hero stat or section emphasis |
| `titleLarge` | 20 / 26 | SemiBold (600) | Brand wordmark, primary section headers |
| `titleMedium` | 16 / 22 | SemiBold (600) | Card titles, folder names, item names |
| `titleSmall` | 14 / 20 | SemiBold (600) | Compact item titles, subsection labels |
| `bodyLarge` | 16 / 24 | Regular (400) | Primary body copy |
| `bodyMedium` | 14 / 20 | Regular (400) | Supporting copy, metadata lines |
| `bodySmall` | 12 / 16 | Regular (400) | Secondary metadata, timestamps, paths |
| `labelLarge` | 14 / 18 | Medium (500) | Pill labels, primary buttons, chips |
| `labelMedium` | 12 / 16 | Medium (500) | Badges, counts, compact chips |
| `labelSmall` | 11 / 16 | Medium (500) | Tiny labels, optional |

Reference weights: Bold = 700, SemiBold = 600, Medium = 500, Regular = 400. Letter spacing in the reference: displayLarge −0.25sp; headlineLarge −0.2sp; bodyLarge 0.15sp; bodyMedium 0.1sp; bodySmall 0.2sp; labelLarge 0.1sp; labelMedium 0.3sp; labelSmall 0.4sp; others 0.

### Minimum role set for a compact product

If you do not need display styles, these eight roles cover the whole app: `headlineLarge`, `headlineSmall`, `titleLarge`, `titleMedium`, `bodyMedium`, `bodySmall`, `labelLarge`, `labelMedium`.

## 3. Rules

- Pill labels use `labelLarge` (compact variant `labelMedium`) at medium weight, sentence case, **never all-caps**.
- Item names (files, folders, rows) are single-line with ellipsis in lists; card/grid tiles allow up to **two lines** with ellipsis. The full name stays available in the detail/utilities sheet.
- Metadata uses **tabular figures** where available so sizes, dates, and counts align (e.g., `4.2 MB · 20:25, PDF Document` or `4.2 MB · PDF · Today` — choose one consistent format per product).
- Page/directory titles collapse smoothly on scroll. Avoid jitter by keeping the collapsed app-bar height fixed (for example 56dp) and the oversized header in one line with ellipsis.
- Prefer whole-value wrapping over shrinking text. In dense cards, let titles wrap on word boundaries up to the allowed line count, then ellipsize.
- Secondary metadata may ellipsize only when the full value is available elsewhere (for example a full path in a detail sheet). **Primary action and navigation labels must remain fully readable at 200%.**
- Use theme typography roles, not ad-hoc font sizes. If you add a style, register it as a named token.

## 4. Text scaling contract (up to 200%)

- **Font scaling up to 200% must reflow the layout, not just enlarge text.**
- Do not use fixed heights for containers that hold text; use `heightIn(min = …)` and let rows/cards grow.
- Single words must never break mid-word (`Downloa / ds` is a failure). If a label cannot fit on a line at the current column count, **reduce the column count or switch to a horizontal tile variant** before shrinking text or breaking the word.
- Fixed-height containers referenced in baseline layouts are minimums, not maxima: search bar 56dp, hero card 120dp, summary card 76dp, list row 64dp, tile cards 132dp, chips 32dp visual, nav 80dp target all grow as needed.
- Primary action and navigation labels must stay intact (no clipping, ellipsis, or mid-word breaks). Bottom-navigation labels cap at **1.3×** font scale while spacing tightens so all destinations stay single-line and readable; accessibility labels remain the full destination names.
- Font scaling behavior must be deterministic and testable through layout helpers; avoid ad-hoc per-screen thresholds. Define breakpoints once (see [`04-shape-spacing-layout.md`](04-shape-spacing-layout.md)).
- Add 200% previews for the category grid, folder/content cards, signature pills, and hero card. In a debug gallery, keep gallery chrome/controls at normal scale and scale only the component preview stage to 200%.

## 5. Content sizing heuristics

| Element | Baseline type | Wrapping/truncation rule |
|---|---|---|
| App bar wordmark | `titleLarge` SemiBold | Single line, no ellipsis |
| Collapsing page title | `headlineLarge` Bold → compact app bar title | Collapsed title single line with ellipsis; full path/breadcrumb available |
| Hero stat line | `headlineSmall` or `titleMedium` | Wraps on word boundaries; grows card |
| Card title / folder / file name | `titleMedium` SemiBold | Grid card up to 2 lines; list single line with ellipsis; full name in detail sheet |
| Supporting copy / metadata | `bodyMedium` / `bodySmall` | Optional ellipsis; tabular figures for numbers/dates/sizes |
| Pill label | `labelLarge` Medium (compact `labelMedium`) | Whole pill wraps to next row; never split a word |
| Chip label | `labelLarge` / `labelMedium` | Whole chip stays intact; horizontal scroll allowed |
| Badge/count | `labelMedium` Medium | Short numeric/text badge; no wrapping needed |
| Navigation label | `labelMedium` Medium | Single line, cap at 1.3× scale, no ellipsis |
