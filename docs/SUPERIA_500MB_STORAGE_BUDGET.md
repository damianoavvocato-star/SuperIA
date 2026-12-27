# SuperIA — 500 MB storage budget

Status: architecture target and acceptance criteria; not yet enforced by the Android build.

## Product target

Keep the **SuperIA-managed installation footprint at or below 500 MiB** on a device, excluding user-selected source media and user-created exports that the user explicitly chooses to keep. Do not silently delete user content to meet the budget.

The limit is a product constraint, not a claim that the current APK/install already meets it. Measure the actual release APK/AAB and installed footprint on a clean device before claiming compliance.

## Proposed allocation

| Area | Target ceiling |
|---|---:|
| Base application (code, UI, bundled resources and native libraries) | 180 MiB |
| Optional engine/model packages retained locally | 220 MiB |
| Temporary cache and previews | 50 MiB |
| Internal metadata, indexes and agent/chat databases | 25 MiB |
| Growth reserve | 25 MiB |
| **Total** | **500 MiB** |

All figures use MiB (1 MiB = 1,048,576 bytes). The Android app's actual installed size can differ from APK/AAB download size because of ABI splits, resource splits, extraction and filesystem allocation.

## Architecture rules

1. Keep the base app useful without bundling large AI weights, OCR language packs, sample media, or optional editing engines.
2. Package optional capabilities as independently versioned, signed modules or downloadable assets. Download only after the user invokes a capability and confirms if the download is substantial.
3. Keep model weights outside Git history and ordinary APK assets. Store only manifests, hashes, compatibility metadata and licensing/provenance records in Git.
4. Every downloadable package must declare compressed size, estimated installed size, version, SHA-256, supported device/API/ABI, source and license/provenance.
5. Verify package hash and compatibility before activation; use atomic install/update and retain a rollback path.
6. Maintain an LRU cache with a hard 50 MiB ceiling. Cache entries are disposable; user files and exports are not.
7. Provide a storage screen showing base app, optional packages, cache and user content separately, with explicit removal controls for optional packages.
8. When the 220 MiB optional-package budget is full, ask the user which unused package to remove; never silently remove a user-selected package or generated file.
9. Do not promise fully offline or self-hosted frontier-level AI under this storage budget. Small on-device models may be optional experiments; heavier inference can remain a separately chosen remote capability.
10. Use original SuperIA implementations and assets under the clean-room policy; modularization does not authorize copying third-party code, weights, datasets, or branding.

## Build and device acceptance gates

- Add a release-size report for APK/AAB and per-ABI outputs.
- Fail CI if the base installed-size estimate exceeds 180 MiB or if the aggregate SuperIA-managed package budget exceeds 500 MiB; warnings should begin at 90% of each ceiling.
- Measure installed footprint on a clean Android device/emulator, including native library extraction and app-private files.
- Test download, verification, activation, update, rollback, removal, low-storage handling and cache eviction.
- Verify on the Realme C75 before declaring the 500 MiB target achieved.
- Publish the exact artifact and test-run links with every size claim.

## Current status

The current Gradle module still declares several media/document/OCR dependencies in the main app module. No measured release-size report or on-device footprint measurement is recorded in this document. Therefore, the current app is **not yet certified** against the 500 MiB target.

