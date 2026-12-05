# SuperIA Android signing and update policy

## Single source of installable APKs

Only `.github/workflows/android-apk-test.yml` may produce an installable APK for users and testers. It restores the repository's stable Android signing keystore from the four required GitHub Actions secrets:

- `SUPERIA_KEYSTORE_BASE64`
- `SUPERIA_KEYSTORE_PASSWORD`
- `SUPERIA_KEY_ALIAS`
- `SUPERIA_KEY_PASSWORD`

The workflow fails if any secret is missing, builds with that signing identity, verifies the APK signature and uploads the artifact. Do not distribute APKs built locally with Gradle's automatically generated debug key, or APKs from a workflow that does not restore this same keystore.

`.github/workflows/android-apk-build.yml` is test-only and must not publish a second APK signed with a different key.

## Android update compatibility

Android permits an in-place update only when the installed package name and signing certificate are compatible, and the incoming version code is not lower. SuperIA's application ID is `it.superiaprivata.app`; keep it stable for normal updates.

If a device already has an APK signed with a different certificate (for example, an earlier locally generated debug APK), Android cannot be made to accept the new certificate as an update. This is a one-time migration: uninstall that old installation, then install the canonical APK from the signed workflow. This removes app-private local data, so export anything important first. After that migration, distribute only APKs from the canonical workflow so future updates retain the same signing identity.

Never generate a new keystore to solve an update conflict. Losing or replacing the stable keystore would break updates for every existing installation signed with it.
