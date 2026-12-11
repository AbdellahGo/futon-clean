# Build and maintain Futon Clean

Futon Clean uses the application ID `io.github.landwarderer.futon.clean` and defaults to French on a new installation. Android gives it separate app-private storage. A native Futon backup can be imported explicitly for retention. The ordinary backup and encrypted vault formats can still carry quarantined records, including their original metadata.

## Windows build

Install JDK 21, Android SDK Platform 36 and Android SDK Build Tools 36.0.0. Set `ANDROID_HOME` to the SDK directory or set `sdk.dir` in the untracked `local.properties`. The pinned Gradle wrapper is 9.3.1. The first build resolves dependencies from the repositories in `settings.gradle`.

```powershell
.\gradlew.bat :app:assembleDebug :app:testDebugUnitTest :app:assembleDebugAndroidTest
python tools/verify-clean-apk.py app/build/outputs/apk/debug/app-debug.apk
.\gradlew.bat :app:lintDebug
```

The debug APK is written to `app/build/outputs/apk/debug/app-debug.apk` and signed with the local Android debug key. For repeat installations across different machines, use the same signing key. Keep any private release key and credentials outside the checkout.

With an Android device or emulator connected, run the focused integration coverage.

```powershell
.\gradlew.bat :app:connectedDebugAndroidTest '-Pandroid.testInstrumentationRunnerArguments.class=io.github.landwarderer.futon.core.content.CleanContentIntegrationTest'
```

## What this edition can verify

Version 10.2 adds three French Pepper&Carrot episodes for native, offline reading. The prior ONO catalogue remains a link to one reviewed title. See the [native source audit](futon-clean-native-sources.md) for the cleared media and the remaining publisher access gaps. Unclassified downloaded and imported files, including PDFs and novels, are unavailable inside Clean. Existing app-private data in original Futon and user files are retained. The Clean database keeps restored work records for backup and sync while its visibility view excludes them from reading, library search and browsing.

The policy requires a reviewed French adapter, positive per-work All Ages classification, complete classification metadata and consistent indicators. It then checks normalized labels, title, alternate titles, description and tags. A keyword match is one rejection signal. The native source also verifies the chapter and page against the packaged publisher edition. The upstream network prefetch fixture remains excluded because its synthetic source is unapproved. The excluded novel adapters' parser tests are retained under `app/src/unbundledNovelSourceTests`.

## Verification results for 10.2

- Gradle completed the debug build, the Android test APK and the JVM suite. JVM results were 220 passes, one existing skip and zero failures, including the four Pepper&Carrot integration tests.
- All nine focused Android instrumentation tests passed on an isolated Android 16 AVD. They covered the native reader activity, Android decoding of all 21 packaged images, the global search loading regression, synthetic rejections, backup quarantine and unapproved package and repository rejection.
- The signed production APK upgraded 10.1 successfully on that AVD. With airplane mode active and Wi-Fi off, the real app returned the title in global and source-specific searches, opened the three-chapter details page, launched the native reader and exported a 9,106,781-byte CBZ through the production download worker. The source-specific synthetic unknown query returned no work. Each of the 21 archived JPEGs matched the official publisher SHA-256 recorded at retrieval.
- APK inspection verified the allowlist, all 21 reviewed files and the absence of the unapproved concrete parsers across 22 DEX files. The signing certificate matches 10.1. Package `io.github.landwarderer.futon.clean`, version code `100002`, Android 6.0 and up, architectures `arm64-v8a`, `armeabi-v7a`, `x86` and `x86_64`.
- `dist/Futon-Clean-v10.2.apk` is 68,445,108 bytes. SHA-256 `757FB789F180DEA8BF69E0EBAC8AD6F332ADFA374FE3341FF8BEF1E747544194`.

## Verification results for 10.1

- Gradle completed `:app:assembleDebug`, `:app:assembleDebugAndroidTest` and `:app:testDebugUnitTest` using the local SDK and cached dependencies.
- The JVM suite reported 216 passes, one existing skip and zero failures. All five ONO integration cases passed. The cases exercise the production source registry, source and global searches, exact links, forged metadata and closed chapter and extension access.
- The Android test APK compiled. ADB could not attach to the disposable emulator, so Android instrumentation and the on-device browser handoff remain unverified.
- APK inspection verified `Futon Clean`, ID `io.github.landwarderer.futon.clean`, version code `100001`, Android API 23+ and four native architectures. All 22 DEX files passed parser exclusion checks. The APK signature matches 10.0.
- The signed APK in `dist/Futon-Clean-v10.1.apk` is 59,651,356 bytes. Its SHA-256 is `02E1E100B0DBB95ADBF1F3BB2BA4F09C315B55CA34188AF8CC181BFF7DB412C7`.

## Baseline verification results for 10.0

- The debug app and Android test APKs built successfully. Android build tools reported the launcher label `Futon Clean`, ID `io.github.landwarderer.futon.clean`, minimum SDK 23 and target SDK 36. APK signature verification passed.
- APK class inspection verified the empty configuration and the absence of the upstream concrete parser bundle, site parsers and remote novel implementations across all 22 DEX files.
- The JVM suite ran 212 tests. It reported 211 passes, one existing skip, and zero failures. The Gradle report is at `app/build/reports/tests/testDebugUnitTest/index.html`.
- A separate SQLite check applied the migration's view to the exported Room schema. Seven restricted DAO queries returned no rows. The six synthetic work and library records stayed in the raw tables.
- The focused Android integration tests compiled. The connected Gradle task reported no connected devices after the disposable emulators failed to attach through ADB. Device installation, instrumentation, and runtime UI behavior remain unverified.
- Android Lint reported 25 errors across seven unchanged files, including API-level checks, resource tint attributes and missing plural forms. See `app/build/intermediates/lint_intermediate_text_report/debug/lintReportDebug/lint-results-debug.txt`.

The debug APK SHA-256 is `CACCBFE4514F04D89AD5BB6909947BB12DE51FA7667B3906DF9931AFA55FD126`.

## Port an upstream release

1. Compare upstream against the audited base in [the source audit](futon-clean-source-audit.md). Review changed dependencies, generated parser registries, package scans and class loaders, deep links, image fetches, raw database queries, file readers and restoration paths.
2. Keep the clean application ID and source-free parser contract. The files under `parsers-contract` come from `clquwu/kotatsu-parsers-redo` at `22e1c623c9`. They include the upstream contract and shared utilities. They exclude the generated source enum and factory, the concrete bundle, site parsers, and the bundle-dependent link resolver and parser environment. Keep the corresponding GPL-3.0 license with that source. `app/src/unbundledNovelSources` holds the original novel adapters outside every compiled source set.
3. If approving a source, verify French work and chapter language, catalogue distribution and classification, exact parser identity and metadata provenance. Compile only that adapter. Verify results before exposing any cover, and bind chapter and image access to a verified work. Implement trusted persistence independent of imported metadata before changing the Room view. Add positive and negative integration tests with synthetic data before changing the JSON.
4. Keep repository and package approvals empty until every individual source can be vetted. If adding a package, enforce the pinned identity, signing fingerprint and integrity before any class loading, then enforce the individual source IDs and mandatory content policy.
5. Re-run the unit tests, targeted integration tests, migrations, lint and APK class inspection before installing an updated APK. Check that the signed update retains the Clean package identity and that backup round trips preserve quarantined records.

Futon and the vendored parser code are distributed under GPL-3.0. Keep the license notices and provide corresponding source when redistributing a modified binary in accordance with that license.
