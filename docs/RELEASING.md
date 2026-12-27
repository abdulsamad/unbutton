# Releasing Unbutton

The **Release** workflow builds and signs the app on GitHub with `scripts/release.sh`
and leaves a draft release. You test the draft's APK on a phone, then publish it. The
same script also works from your own machine.

The workflow has two jobs on separate machines. **build** has the signing key and runs
Gradle, but its GitHub token can only read. **draft** can publish, but never runs Gradle
and checks the signature again first. Code from a library still runs next to the key
during the build, so review dependency changes before you approve a run.

## Signing key

The key is not in this repo. It lives in its own folder:

| File in `~/.android/keystores/unbutton/` | What it is |
|---|---|
| `release.keystore` | PKCS12, RSA 4096, alias `unbutton`, valid for 30 years |
| `signing.env` | Path, alias and passwords. Read by `app/build.gradle.kts` |

Public certificate SHA-256, also checked by `scripts/release.sh`:

```
89ee78d067ea4f7ad5ed207b1b552804e4c8d5683f6a611f8898a21bf9dc09e8
```

> [!CAUTION]
> **Back up the whole folder somewhere safe outside this machine**, such as a password
> manager. If the key is lost, no update can install over an existing Unbutton, and
> everyone has to uninstall first. Never commit, print or share these files.

Without the key, `assembleRelease` fails on purpose.

## GitHub setup, once

Do this before the first run of the workflow. GitHub offers required reviewers on
private repos only with some paid plans, so the simplest time is right after the repo
goes public. Public repos also get free Actions minutes.

1. **Settings > Environments > New environment**, named `release`.
2. Turn on **Required reviewers** and add yourself. Turn off **Allow administrators to
   bypass**.
3. Under **Deployment branches and tags**, allow only `main`.
4. Only then add the secrets, to the environment and not the repo:

   ```sh
   base64 -i ~/.android/keystores/unbutton/release.keystore | gh secret set UNBUTTON_KEYSTORE_BASE64 --env release
   gh secret set UNBUTTON_SIGNING_ENV --env release < ~/.android/keystores/unbutton/signing.env
   ```

GitHub then holds a copy of the key, so keep two-factor authentication on. Secrets
cannot be read back, so they are not a backup.

## Versions

- `VERSION_NAME` in `gradle.properties` is the only place the version is set.
- `versionCode` is derived from it: `1.2.3` becomes `10203`.
- Tags are `v1.2.3`. The file is always `unbutton.apk`, so
  `releases/latest/download/unbutton.apk` always serves the newest version.
- Installed apps find updates by the `v1.2.3` tag and download `unbutton.apk` from it, so
  never change either name, or rename the repo, without a plan for old versions.

## Cut a release

1. In `CHANGELOG.md`, move the notes from `## [Unreleased]` to a new
   `## [x.y.z] - YYYY-MM-DD` section.
2. Set `VERSION_NAME=x.y.z` in `gradle.properties`, commit and push `main`.
3. Start the workflow and approve it when GitHub asks:

   ```sh
   gh workflow run release.yml -f version=x.y.z
   ```

   Without Actions minutes, run `scripts/release.sh x.y.z` on your machine instead. It
   creates the same draft.
4. Install the draft's APK on a phone and test lock, the panel and wave to wake. Release
   builds are shrunk, so a working debug build does not prove this one works:

   ```sh
   gh release download vx.y.z -p unbutton.apk -D dist --clobber
   adb install -r dist/unbutton.apk
   ```

   A debug build has a different key, so uninstall that one first.
5. Publish the draft. This creates the tag:

   ```sh
   gh release edit vx.y.z --draft=false --latest
   ```

To build and check without uploading anything: `scripts/release.sh x.y.z --dry-run`.

The script stops if you are not on a clean, pushed `main`, the version or changelog does
not match, the version is not newer than the last tag, a test or lint fails, or the APK
is signed with a different key.

## If something goes wrong

- **A bad release is out:** publish a new patch version. Never reuse a version number.
- **The workflow failed:** delete a half-made draft with `gh release delete vx.y.z`, fix
  the cause and start a new run.
- **Unexpected certificate:** the build used another key. Check the secrets, or
  `signing.env` on your machine, before anything else.
