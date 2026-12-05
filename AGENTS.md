# Icho — project rules

A calm focus app for Android. Kotlin + Jetpack Compose, single `app` module.
The app name is **Icho** everywhere in code and comments.

## Layout laws

- Every screen uses `BoxWithConstraints` and computes sizes as fractions of
  `maxWidth` / `maxHeight`. **This includes sizing inside pasted components**:
  fixed `dp`/`sp` from other AIs are re-based on `maxWidth` (e.g. `74.dp` on a
  360dp-wide reference → `maxWidth * 0.166f`), structure and values preserved.
- Never read `LocalConfiguration.current.screenHeightDp`.
- Apply status bar and navigation bar padding on every screen.
- Edge-to-edge is set once in `MainActivity`; do not call `enableEdgeToEdge`.

## Code coming from other tools / other AIs

The user often pastes code produced by other AIs (e.g. Claude, which isn't
told these rules) or modified versions of files already in this repo. Standing rule:

1. **Apply it, but re-adapt it to these project rules** — app name Icho, layout
   laws, CalSans, signing (`SIGNING.md`), the rest of this file. Other tools
   don't know this repo's rules.
2. **Do not change Claude's core structure, naming, logic, values or order** —
   keep its components, tunables, constants, comments and tab order intact;
   adjust only what conflicts with our laws or breaks compilation.
3. If a rule conflicts with the provided code (e.g. fixed `dp`/`sp` where we
   require `BoxWithConstraints` + `maxWidth`/`maxHeight` fractions), **keep the
   core and adapt the sizing**, and say what you changed in one line.
4. Never touch signing, keys, workflows' signing steps or secrets when adapting
   incoming code.

## Design

- Near-black canvas, warm cream type, one sage accent, ginkgo gold for completion.
- Wordmark uses the per-character blur reveal (`BlurRevealText`).
- **Font is CalSans everywhere** (`CalSansFamily`, bundled `cal_sans_semibold.ttf`, copied
  from Lutea). Never introduce another font. Keep it quiet: no bright cards, no heavy shadows.
- The ginkgo leaf is ours (`ic_ginkgo`), drawn from scratch. No Opal assets.

## Build

- No local Android SDK or JDK. Build and install through GitHub Actions:
  every push to `main` publishes the signed release APK to the `latest` release.
- Only release builds go to the user. The debug variant is for local work.
- **Signing is frozen.** Read `SIGNING.md`. Never generate, rotate or change a
  keystore, never fall back to debug signing for a published build.
- Push after every change and wait for a green build before calling it done.
