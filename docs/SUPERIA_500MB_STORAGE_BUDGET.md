# SuperIA — single-APK and 500 MiB storage requirement

Status: product architecture requirement and acceptance criteria; implementation and size compliance are not yet verified.

## Non-negotiable product requirement

SuperIA is distributed as **one installable Android APK**. The user installs that APK and does not have to download or install separate model files, engine packs, feature modules, plug-ins, or companion applications to use the product.

SuperIA's AI runs online. The APK contains the Android client, original user interface, local orchestration, security and the functionality that can reasonably run on-device without large AI weights. AI inference and heavy compute run on SuperIA-controlled online infrastructure or through explicitly selected online services where unavoidable. Do not download AI models to the phone.

A normal user may still choose to import or export their own photos, videos and documents. Those are user content, not app installation packages. Do not silently delete user content.

## Size target

- One distributable APK: maximum target **500 MiB**.
- Installed SuperIA footprint: target **500 MiB or less**, measured separately from the APK download size.
- No separate model downloads, optional engine packages, feature packs, or background downloads of executable/model assets.
- Temporary cache should have a separately enforced ceiling of 50 MiB and must be safely clearable.
- Keep user-selected media and user-created exports separate in storage reporting; never misrepresent them as APK size.

The APK file size and installed footprint are different measurements: Android may extract native libraries and allocate additional app-private data. Both must be measured before claiming compliance.

## Architecture rules

1. Ship one universal installable APK as the user-facing deliverable. Do not ask the user to install split feature packages or model assets.
2. Keep large AI weights, inference runtimes intended for local model execution, OCR model packs, sample media and optional engine payloads out of the APK and off the device.
3. Execute heavy AI inference online. Prefer a SuperIA-owned backend and original orchestration where feasible; any third-party online service must be explicitly identified, legally reviewed and never represented as SuperIA's own model.
4. Keep backend services, model weights, training data and server-side compute outside the Android APK and outside the phone. Version and back them up independently; Git stores source, manifests, checksums and provenance metadata, not large model binaries.
5. The app must handle network loss gracefully, explain when an online capability is unavailable, and never silently switch to downloading a local model.
6. Keep local storage for the APK, app code/resources, encrypted chat/task metadata, user-approved settings and bounded temporary cache only.
7. Enforce a 50 MiB cache ceiling with safe eviction. Do not delete user media, exports or chat content without explicit user action.
8. Avoid a dependency or asset in the APK unless it is required for the single-app experience. Prefer lightweight Android platform APIs and remove unused libraries after verifying functionality.
9. Use original SuperIA implementations and assets under the clean-room policy. This requirement does not permit copying third-party code, weights, datasets or branding.
10. A single APK does not make online AI infrastructure free: server hosting, GPUs, bandwidth, maintenance and model development still have costs. Do not promise unlimited free online inference until a sustainable, verified provider/backend exists.

## Build and device acceptance gates

- Build one installable APK artifact; do not make separate model/engine downloads part of the user workflow.
- Generate and publish a report of APK bytes and installed app footprint.
- Add a CI budget check that fails when the APK exceeds 500 MiB; begin warnings at 450 MiB.
- Measure installed footprint on a clean emulator and on the Realme C75, including native library extraction and app-private files.
- Test first install, update-in-place, signature continuity, network unavailable/recovery, media import/export, cache eviction and storage reporting.
- Publish the exact APK artifact and test-run links with every size claim.
- Do not release an APK as compliant until both APK size and installed footprint have been measured and meet the target.

## Current status

The current Gradle module still declares media, document and OCR dependencies in the main app module. No measured release APK size or physical-device installed footprint is recorded here. The project is therefore **not yet certified** against the 500 MiB target. The current agent foundation is local orchestration code, not a complete proprietary AI model. The app's online inference architecture and backend capacity still require implementation and verification.
