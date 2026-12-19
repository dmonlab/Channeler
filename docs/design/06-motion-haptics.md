# 06 · Motion and Haptics

## 1. Motion tokens

| Token | Spec | Usage |
|---|---|---|
| `pressSpring` | `spring(dampingRatio = 0.75f, stiffness = 300f)` | Signature pill press/release scale |
| `expressiveSpring` | `spring(dampingRatio = DampingRatioMediumBouncy, stiffness = StiffnessLow)` | Sheet reveal, card expand, FAB morph, list reorder |
| `standardSpring` | `spring(dampingRatio = DampingRatioNoBouncy, stiffness = StiffnessMediumLow)` | Selection change, chip toggle, progress/color changes |
| `quickFade` | 150–200ms tween (reference constant 180ms) | Crossfades, small content swaps |
| `shimmerClock` | Draw-phase frame clock; slow traveling bell-curve distortion bubbles | Energy field inside enabled Solid/Hero signature pills; no touch input |
| `pressSpring` + haptic | 0.95 squish, single confirm haptic on click | Standard primary button feedback; shimmer ignores taps |

On platforms without spring APIs, approximate: press = very short (≈100–180ms) lightly overshooting curve; expressive reveals = low-frequency, medium-bounce spring; standard changes = smooth non-bouncy ease/spring. Preserve the *feel* (quick tactile press, playful reveals, calm state changes), not just durations.

## 2. Interaction rules

### Signature pill press
- Rest scale `1f`; pressed scale `0.95f` animated with `pressSpring`; release returns with a gentle overshoot.
- Trigger one light confirm haptic on press/confirm. Do not vibrate on every scroll or chip toggle.
- Ripple/indication is clipped to the pill fill and stays subtle so the star grid remains visible.
- Disabled and Tonal pills do not animate their fill; disabled pills lower contrast to a clearly disabled state.
- Loading state may swap the start badge for a small progress indicator while preserving pill dimensions to avoid layout shift.

### Everything else
- Animate direct manipulation responses quickly and springily; avoid long bouncy springs on scrolling or list updates.
- Toast/snackbar Undo appears with standard non-bouncy easing.
- No continuous animation on cards, sparkles, badges, navigation, or hero cards.

## 3. Signature shimmer contract

This is the **only continuous motion** in the design language and the exact contract for the enabled Solid/Hero signature-pill fill. Treat it as locked unless you explicitly record a design revision.

### 3.1 Geometry and lattice
- A fixed **45°-rotated lattice** of concave, **screen-upright four-point stars** (astroid/concave-diamond shape).
- Cell size: **7dp default / 6dp compact**.
- Tip radius: spans **0.04–0.54 of a cell** as energy pulses; **hard cap 0.58 cell**. Stars stay upright and whole, never rotate with the lattice, and never deform from bubble displacement; the shader samples the 3x3 lattice neighborhood so each star stays rigid and is clipped only by the pill boundary. Distortion is locally bounded so stretched neighbors stay clear of the arm-crossing limit.

### 3.2 Ambient flow
- Two slow deterministic distortion bubbles follow different Lissajous paths across the pill (primary radius 4.2 cells, secondary 2.9 cells; speeds ~0.33–0.46 rad/s). Their Gaussian bell-curve influence (`exp(-d²/r²)`) energizes stars and stretches local spacing radially outward, like a traveling distortion of the star fabric.
- Each bubble's bell curve multiplies star energy and size and adds radial displacement weighted by `0.25` (secondary weight `0.72`); total displacement is capped at **0.48 cell**. This is evaluated once per star cell center so whole stars modulate together.
- Energy is smoothstepped over field values 0.02..0.85: outside the bubbles energy falls to **0** so stars mostly disappear, while peaks swell stars to their tip cap. Visibility fades over the first 0.40 of star energy and brightness spans 0.30..0.90 before edge/label factors.
- No global coherent warp: only the traveling bubbles move and stretch stars. Taps produce only the normal 0.95 press scale, subtle ripple, and one confirm haptic.

### 3.3 Edge translucency (two-zone soft edge)
- Edge band: **7dp default / 6dp compact** measured by the rounded-pill SDF.
- Fill opacity curve: **0 at exact boundary → ~0.55 across a 1.5dp outer feather → 1.0 by the inner edge of the band** (`outer*0.55 + inner*0.45`).
- No base-color ring; no elevation shadow; no hard outline.
- Edge stars shrink to **50% radius** and fade with the same per-star opacity curve.
- Shader path writes alpha per pixel and premultiplies RGB; fallback accumulates ~14 concentric rounded layers with the same curve plus per-star SDF factors.

### 3.4 Whole-star modulation and text-zone readability
- Evaluate all per-star fields (ambient energy, edge factor, measured label mask) **once at each star's cell center** and apply uniformly to the whole star in both shader and fallback. Stars are never half-shrunk or half-faded at boundaries; only background gradient/flow and fill alpha remain per pixel.
- Measure the label rect (onGloballyPositioned, +4dp pad, 8dp feather). Attenuate whole stars inside the label zone: **energy −40%, max size −38%**.
- **No background aura, scrim, or rectangular shape behind text.** Contrast comes from the verified label role (≥ 4.5:1 over sampled states) plus attenuation.
- Light labels on dark fills (dark fallback and dark dynamic fills) may keep a subtle glyph-shaped shadow from the active base role (≈1dp offset, ≈3dp blur, ~58% alpha); dark labels get none. No non-scheme shadow colors.

### 3.5 Gloss and colors
- Static fallback Solid/Hero: add only the color-only **static top gloss** (`#FFFFFF` at 14% alpha fading to transparent across the top edge). No stardust particles or separate dynamic overlay.
- Dynamic mode: **no gloss**, direct scheme role fill (`surfaceContainerHighest → primaryContainer → tertiaryContainer`), resolved on-role label.
- Tonal and disabled pills stay plain static.

### 3.6 Renderer parity and performance
- Primary renderer (for example an AGSL `RuntimeShader` on API 33+) and a fully animated fallback renderer (for example a Compose Canvas fallback on older APIs / shader failure / debug forced-fallback) must match visually.
- Shader uniforms (reference): `iResolution`, `iTime`, `iCellSize`, `uMaxOffset`, edge/text uniforms, base/highlight/sparkle colors, star-radius uniforms. **No press/touch uniforms exist.**
- The shader rotates only the cell lattice, computes each star in screen-aligned coordinates (upright), mirrors the fallback's bubble field, star radix (`sqrt` astroid metric = fallback quadratic star), radius caps, capped bell-curve displacement, whole-star edge/text factors, and two-zone fill alpha.
- Drive animation from a **draw-phase frame clock**, not per-frame state recomposition. Keep the fallback fully animated on all APIs; it is not the reduced-motion path. Include a debug force-fallback toggle in the gallery.

### 3.7 Scope and reduced motion
- Ambient shimmer applies to **enabled Solid and Hero pills only**. Tonal keeps plain `primaryContainer`; disabled stays plain static.
- **OS-level reduced motion:** only when system animators are disabled (Remove animations / animator scale 0 / battery-saver animators-off), freeze the ambient field to a static star grid. Keep all functionality, press scale, and haptic behavior. Respect system animation scale; core actions remain usable if animations are disabled.

## 4. Haptics

- One light confirm/click haptic per primary press/release (reference: `HapticFeedbackType.Confirm` on Android).
- Do not vibrate on scroll, list updates, chip toggles, or continuous animation frames.
- Haptics supplement, never replace, visual press scale and semantic state.

## 5. Motion acceptance checks

- [ ] Pill press scales to 0.95 on `pressSpring` with gentle overshoot + one confirm haptic.
- [ ] Shimmer is ambient-only: no touch reaction, no dimple/ripple/push uniforms.
- [ ] Stars stay upright and whole; 7/6dp cells; 0.04–0.54 energy-driven tip; 0.58 cap; two slow bell-curve distortion bubbles; radial displacement capped at 0.48 cell; stars mostly disappear outside bubbles.
- [ ] Two-zone edge 0 → ~0.55 over 1.5dp → 1.0 by 7/6dp; no ring/shadow.
- [ ] Label-zone mask attenuates whole stars (−40% energy, −38% max size); no aura/rectangle; light label on dark fill may have subtle glyph shadow.
- [ ] Renderer parity verified visually and via test/preview where possible; fallback fully animated; shader failure path safe.
- [ ] OS animators-off freezes shimmer to static grid while keeping press feedback/haptics.
- [ ] No per-frame recomposition; animation runs on draw-phase clock.
- [ ] Static fallback pills show 14% white top gloss; dynamic pills show none.
