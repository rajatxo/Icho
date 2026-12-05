# Icho — project rules

A calm focus app for Android. Kotlin + Jetpack Compose, single `app` module.
The app name is **Icho** everywhere in code and comments.

## Layout laws

- Every screen uses `BoxWithConstraints` and computes sizes as fractions of
  `maxWidth` / `maxHeight`.
- Never read `LocalConfiguration.current.screenHeightDp`.
- Apply status bar and navigation bar padding on every screen.
- Edge-to-edge is set once in `MainActivity`; do not call `enableEdgeToEdge`.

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
