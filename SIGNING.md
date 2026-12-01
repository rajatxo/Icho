# Release signing — do not change

Icho has **one** release key. It lives only in this repo's GitHub Actions
secrets and is never committed. Every AI or agent must leave it alone.

| | |
|---|---|
| Key | RSA 4096, alias `icho`, subject `CN=Icho, O=Icho, C=IN` |
| Certificate SHA-256 | `CA:2F:4A:4C:AB:36:DB:96:22:19:3D:2A:0B:3A:35:1F:8E:91:AA:D5:B2:24:92:30:BC:5E:9B:38:98:75:4A:FA` |
| Secrets | `ICHO_KEYSTORE_BASE64`, `ICHO_STORE_PASSWORD`, `ICHO_KEY_ALIAS`, `ICHO_KEY_PASSWORD` |
| Workflow | `.github/workflows/build.yml` |
| Published APK | `icho-release.apk` in the `latest` release |
| Install URL | https://github.com/rajatxo/Icho/releases/latest/download/icho-release.apk |

## Rules

1. **Never** generate, replace, rotate or commit a keystore.
2. **Never** change `signingConfig` in `app/build.gradle.kts`, or the signing
   steps in the workflow.
3. **Never** fall back to debug signing for a published build.
4. If the signing secrets are missing, **stop and ask** — do not publish.
5. Do not commit `keystore.properties`, `*.jks` or `*.p12`.

The workflow fails before building if the key is missing, and verifies the
APK certificate fingerprint after building. A build with any other key cannot
be published.

## Why

Android only updates an installed app when the new APK is signed with the same
key. A different key forces the user to uninstall first, which erases app data.
The old build from an earlier AI was signed with a throwaway `CN=Android Debug`
key generated per CI run. That is exactly what this file prevents.

## Prompt for another AI

> Read `SIGNING.md` before touching the build. Icho's release key is fixed in
> the GitHub Actions secrets (`ICHO_*`). Never generate or rotate a keystore,
> never change the signing config or the workflow signing steps, and never
> publish a debug-signed APK. Build only through GitHub Actions and publish
> `icho-release.apk`.
