# QUL Mushaf Layouts Implementation Plan

> **For agentic workers:** REQUIRED SUB-SKILL: Use superpowers:subagent-driven-development (recommended) or superpowers:executing-plans to implement this plan task-by-task. Steps use checkbox (`- [ ]`) syntax for tracking.

**Goal:** Let readers inspect every named QUL Mushaf layout, see a verified complete download size, install eligible layouts for offline use, and read their original page and line breaks while keeping the existing King Fahd layout as the default fallback.

**Architecture:** Add a versioned in-app catalog and package manifest, then use a layout-aware repository to install verified resource bundles into app-private storage. A common page model feeds structured-text, glyph-font, or page-image renderers; the reader and its navigation use the selected layout's page count and surah/ayah/juz maps. Keep the current Quran data and rendering as the built-in layout implementation.

**Tech Stack:** Kotlin, Android, Jetpack Compose, coroutines, OkHttp already in the project, app-private files, JUnit/Robolectric. No new library is required by this plan.

**Spec:** `docs/superpowers/specs/2026-11-06-qul-all-mushaf-layouts-design.md`

## Global Constraints

- The built-in King Fahd 604-page layout stays selected by default and remains available as a fallback.
- List every individually named record in QUL's layout tool and Mushaf-layout resource listing; reconcile duplicates by stable ID and metadata. Use an unavailable WIP summary only when QUL gives no individual names or resource records.
- Do not invent catalog entries, resource IDs, file names, byte sizes, checksums, or license terms.
- Enable installation only when every required resource, exact byte size, SHA-256, compatible script/font/image, attribution, and reuse terms are verified.
- Show the complete verified package size and required components before starting a download; unknown size means disabled download.
- Store downloads under app-private files, verify before marking installed, and remove incomplete temporary files on cancellation or failure.
- Keep installed layouts across app updates; app uninstall removes their files. Do not add external backup or transfer.
- Render QUL page and line boundaries from the source data; preserve Quran strings byte-for-byte and do not inject or duplicate ayah markers.
- Never silently substitute another edition, script, or font. Expose ayah long-press only when the resource has a reliable ayah mapping.
- Validate with text and automated data checks only; do not perform screenshot or visual-review checks.

## Review Focus

- A package with missing or unclear reuse terms must remain visible but unavailable; pin this in `MushafLayoutCatalogTest`.
- A server response whose byte count or SHA-256 differs from the manifest must never become installed; pin this in `MushafLayoutPackageInstallerTest`.
- Cancellation or process interruption must leave no selectable partial package; pin cleanup and retry behavior in `MushafLayoutPackageInstallerTest`.
- A layout with a different page count must never be clamped to 604 or use the built-in page map; pin this in `MushafLayoutNavigationTest`.
- An image/page-only layout with no ayah mapping must remain readable without exposing ayah long-press; pin this in `MushafLayoutDataSourceTest` and `MushafLayoutRendererTest`.

---

### Task 1: Catalog, package manifest, and resource audit

**Files:**
- Create: `app/src/main/java/com/example/data/model/MushafLayoutModels.kt`
- Create: `app/src/main/java/com/example/data/local/MushafLayoutCatalog.kt`
- Create: `app/src/main/assets/mushaf_layout_catalog.json`
- Create: `app/src/main/assets/mushaf_layout_packages.json`
- Create: `app/src/main/assets/QUL_LAYOUT_ATTRIBUTION.md`
- Test: `app/src/test/java/com/example/data/local/MushafLayoutCatalogTest.kt`

**Interfaces:**
- Produces `MushafLayoutDescriptor(id: String, name: String, edition: String, script: String, pageCount: Int?, lineCount: Int?, renderer: MushafRendererKind?, status: MushafLayoutStatus, attribution: String, packageId: String?)`; renderer kinds are `STRUCTURED_LINES`, `GLYPH_FONT`, `PAGE_IMAGE`, and catalog statuses distinguish `AVAILABLE`, `INSTALLED`, `UNAVAILABLE`, and `WIP`.
- Produces `MushafPackageManifest(id: String, version: String, components: List<MushafPackageComponent>, totalBytes: Long, sha256: String?)` and `MushafPackageComponent(id: String, url: String, expectedBytes: Long, sha256: String, role: MushafResourceRole, licenseNote: String)`.
- Produces `MushafLayoutCatalog.load(context): MushafLayoutCatalogData` with all named public entries and a separate WIP summary; package records are available only for eligible resources.

- [ ] **Step 1: Write failing catalog validation tests**
  - `catalogIncludesEveryNamedLayoutAndResourceRecordWithoutInventingEntries`: check the catalog against a dated snapshot of both QUL listings, with source IDs and names, and verify any WIP summary has no individual public records to list.
  - `unknownLicenseOrMissingDependencyDisablesInstallation`: assert the entry is visible but unavailable and has no installable manifest.
  - `packageTotalEqualsSumOfVerifiedComponentSizes`: assert the total equals the exact sum and reject unknown/negative sizes, missing hashes, and incompatible component roles.
- [ ] **Step 2: Run the focused tests and confirm they fail**

  Run: `.\gradlew.bat :app:testDebugUnitTest --tests "com.example.data.local.MushafLayoutCatalogTest"`

  Expected: FAIL because the catalog model, loader, and validation do not exist.
- [ ] **Step 3: Audit and record QUL resources**
  - Inventory both the QUL layout tool and its Mushaf-layout resource listing. Record each named layout and resource record with its source page/link, stable source ID, current status, edition, script, page/line counts, rendering kind, and attribution; reconcile only proven duplicates.
  - For each candidate installable package, record every required resource's exact byte count and SHA-256, matching script/font/image, and resource-specific reuse terms. Keep any unverified entry visible but unavailable.
  - Record a WIP total as a summary only when QUL does not publish individual names or resource records. Do not treat a summary or paginated count as a named downloadable record.
- [ ] **Step 4: Implement catalog loading and validation**
  - Add the data types and JSON loader in the files listed above. Reject duplicate IDs, incomplete installable manifests, totals that do not equal component sums, and packages without explicit compatible renderer dependencies.
  - Keep all catalog and package metadata versioned with the app; the app must not call an undocumented QUL catalog API.
- [ ] **Step 5: Run the focused tests and confirm they pass**

  Run: `.\gradlew.bat :app:testDebugUnitTest --tests "com.example.data.local.MushafLayoutCatalogTest"`

  Expected: PASS; each named layout/resource record is represented from the dated listing snapshots, while only complete and rights-checked packages are installable.
- [ ] **Step 6: Commit the catalog and audit**

  Commit message: `feat: add verified QUL Mushaf layout catalog`

### Task 2: Verified package download and offline installation

**Files:**
- Create: `app/src/main/java/com/example/data/local/InstalledMushafLayoutStore.kt`
- Create: `app/src/main/java/com/example/data/repository/MushafLayoutPackageInstaller.kt`
- Test: `app/src/test/java/com/example/data/repository/MushafLayoutPackageInstallerTest.kt`

**Interfaces:**
- Consumes `MushafPackageManifest` and `MushafPackageComponent` from Task 1.
- `MushafLayoutPackageInstaller` exposes `suspend fun install(layoutId: String, onProgress: (receivedBytes: Long, totalBytes: Long) -> Unit): InstalledMushafLayout`, `fun cancel(layoutId: String)`, `suspend fun remove(layoutId: String)`, and `fun getInstalled(layoutId: String): InstalledMushafLayout?`.
- Uses injected `MushafResourceClient.download(component: MushafPackageComponent, destination: File, onProgress: (receivedBytes: Long) -> Unit)`; production uses existing OkHttp and tests use a deterministic fake.
- `InstalledMushafLayout` contains the layout ID, version, verified component paths, renderer kind, and page/navigation metadata paths.
- Store files under `files/mushaf_layouts/<layoutId>/<version>/`; write to a temporary sibling and publish installed metadata only after every component passes byte-count and SHA-256 checks.

- [ ] **Step 1: Write failing installer tests using an injected fake resource client**
  - `installVerifiesEveryComponentBeforePublishingInstalledRecord`: assert all files match manifest size/hash before `getInstalled` returns a record.
  - `sizeOrHashMismatchDeletesStagingAndDoesNotInstall`: assert a mismatch fails, staging is removed, and no installed record is returned.
  - `cancelRemovesPartialPackageAndRetryCanInstall`: cancel during a component, assert no partial package is selectable, then retry successfully.
  - `startupRemovesInterruptedStagingAndKeepsCompletedPackages`: simulate stale temporary data at initialization and assert completed package records remain available.
  - `removeDeletesOnlySelectedLayoutAndItsInstalledRecord`: install two fixtures, remove one, and verify the other still opens.
- [ ] **Step 2: Run the focused tests and confirm they fail**

  Run: `.\gradlew.bat :app:testDebugUnitTest --tests "com.example.data.repository.MushafLayoutPackageInstallerTest"`

  Expected: FAIL because the installer and store do not exist.
- [ ] **Step 3: Implement private storage and verified installation**
  - Inject a small resource-client interface so tests can supply deterministic bytes and failures; the production client uses the existing OkHttp dependency.
  - Stream downloads to temporary files, report aggregate progress, compare each exact byte count and SHA-256, and publish a single installed record only after all components pass.
  - On cancellation, network error, or verification failure, delete the staged package. Retry starts from a clean temporary package. Do not expose incomplete files as selectable.
  - Persist installed records atomically in app-private files. Remove stale staging directories during installer initialization. Retain completed versioned packages through normal updates; removal deletes only the selected layout's package.
- [ ] **Step 4: Run the focused tests and confirm they pass**

  Run: `.\gradlew.bat :app:testDebugUnitTest --tests "com.example.data.repository.MushafLayoutPackageInstallerTest"`

  Expected: PASS for verified install, mismatch, cancellation/retry, and isolated removal.
- [ ] **Step 5: Commit the installer**

  Commit message: `feat: install verified Mushaf layout packages offline`

### Task 3: Parse QUL layout resources into a common page source

**Files:**
- Create: `app/src/main/java/com/example/data/model/MushafPageContent.kt`
- Create: `app/src/main/java/com/example/data/local/MushafLayoutDataSource.kt`
- Create: `app/src/main/java/com/example/data/local/QulLayoutParsers.kt`
- Create: `app/src/test/java/com/example/data/local/MushafLayoutDataSourceTest.kt`
- Create: `app/src/test/resources/mushaf_layout_fixtures/` with one minimal real-format fixture per supported renderer/schema.

**Interfaces:**
- Consumes `InstalledMushafLayout` from Task 2.
- Produces `MushafLayoutDataSource.layout: MushafLayoutDescriptor`, `suspend fun getPage(pageNumber: Int): MushafPageContent`, `fun getPageForAyah(surahNumber: Int, ayahNumber: Int): Int?`, `fun getPageForSurah(surahNumber: Int): Int?`, and `fun getPageForJuz(juzNumber: Int): Int?`.
- `MushafPageContent` is a sealed model for structured lines, glyph-font lines, or page images and carries page/surah/juz metadata. `MushafLine` retains source line order, type/alignment, exact source text/words, and optional `AyahReference(surahNumber: Int, ayahNumber: Int)`; image pages carry a local image path and no invented word mapping.

- [ ] **Step 1: Write failing parser and mapping tests**
  - `structuredParserPreservesSourceTextLineOrderAndWordRanges`: assert exact strings, line types, order, and first/last word references match the source fixture.
  - `glyphParserRequiresItsDeclaredMatchingScriptAndFont`: assert a missing or mismatched font is rejected rather than substituted.
  - `imageParserReturnsLocalPageAndNoInventedAyahMapping`: assert image pages are represented as page content and ayah lookup returns `null` when absent.
  - `pageAndIndexLookupsUseLayoutMapsAndRespectPageCount`: assert surah/ayah/juz lookups return the fixture's pages and reject out-of-range page numbers.
- [ ] **Step 2: Run the focused tests and confirm they fail**

  Run: `.\gradlew.bat :app:testDebugUnitTest --tests "com.example.data.local.MushafLayoutDataSourceTest"`

  Expected: FAIL because the common page model, parsers, and source do not exist.
- [ ] **Step 3: Implement format-specific parsers and source maps**
  - Support only the concrete QUL schemas and renderer kinds represented by audited installable catalog entries. Parse each with an explicit manifest format/version adapter.
  - Preserve source strings and line boundaries exactly. Do not normalize, wrap into new Mushaf lines, or insert ayah ornaments.
  - Build page, surah, juz, and ayah maps from the resource data or explicitly audited package metadata. If a required map or renderer dependency is absent, fail validation and keep that layout unavailable.
- [ ] **Step 4: Run the focused tests and confirm they pass**

  Run: `.\gradlew.bat :app:testDebugUnitTest --tests "com.example.data.local.MushafLayoutDataSourceTest"`

  Expected: PASS for all audited fixture formats; unsupported/incomplete resources fail closed.
- [ ] **Step 5: Commit the page source**

  Commit message: `feat: parse QUL Mushaf layouts into page sources`

### Task 4: Layout selection, stable reading position, and dynamic navigation

**Files:**
- Modify: `app/src/main/java/com/example/data/repository/QuranRepository.kt`
- Modify: `app/src/main/java/com/example/ui/QuranViewModel.kt`
- Modify: `app/src/main/java/com/example/ui/screens/QuranScreen.kt`
- Modify: `app/src/main/java/com/example/ui/screens/QuranReaderView.kt`
- Test: `app/src/test/java/com/example/ui/MushafLayoutNavigationTest.kt`

**Interfaces:**
- Consumes `MushafLayoutDataSource` and installed-package state from Tasks 2–3.
- Produces `QuranUiState.selectedMushafLayoutId`, `mushafPageCount`, and current stable `surah/ayah` position; `QuranViewModel.selectMushafLayout(layoutId: String)` maps the stable surah/ayah to the selected layout page, persists the selection and last position, and reloads that page. When the built-in page has no reliable ayah key, persist its page and use the approved nearest-page fallback.
- `QuranRepository.getMushafPage(pageNumber: Int, layoutId: String): Flow<Result<MushafPageContent>>` uses the selected source and its `pageCount`; the built-in implementation continues to use the current verified data source. `QuranUiState.activeMushafPage` becomes `MushafPageContent?`.
- Surah and juz controls receive their destination page from the selected source map; they do not use the built-in 604-page maps for other layouts.

- [ ] **Step 1: Write failing navigation and persistence tests**
  - `selectingLayoutMapsCurrentAyahToNewPageAndPersistsLayoutId`: switch from the built-in fixture to a non-604-page fixture and assert the same surah/ayah opens at its mapped page after repository recreation.
  - `pageBoundsUseSelectedLayoutPageCount`: assert the last valid page is accepted and the next page is capped at that layout's page count, not 604.
  - `surahAndJuzDestinationsUseSelectedLayoutMaps`: assert both index actions navigate to the selected fixture's mapped pages.
  - `missingAyahMappingKeepsNearestValidPage`: assert the approved page fallback is used only when an ayah key is absent.
  - `builtinLayoutRemainsAvailableAfterPackageRemoval`: assert removing an installed selection falls back to the built-in layout without losing saved Quran content.
- [ ] **Step 2: Run the focused tests and confirm they fail**

  Run: `.\gradlew.bat :app:testDebugUnitTest --tests "com.example.ui.MushafLayoutNavigationTest"`

  Expected: FAIL because selection state and layout-aware repository navigation do not exist.
- [ ] **Step 3: Implement repository and view-model selection**
  - Persist the selected layout ID and latest page plus stable surah/ayah position in the existing Quran preferences; do not migrate or rewrite Quran content.
  - Replace 604-specific repository and view-model bounds with the selected source's page count. Keep 604 only inside the built-in layout descriptor/data source.
  - Remap current position on switch; use the nearest valid page only when the current ayah reference is unavailable. Route surah and juz destinations through the selected source maps.
- [ ] **Step 4: Run the focused tests and confirm they pass**

  Run: `.\gradlew.bat :app:testDebugUnitTest --tests "com.example.ui.MushafLayoutNavigationTest"`

  Expected: PASS for dynamic bounds, stable-position remap, persistence, and built-in fallback.
- [ ] **Step 5: Commit layout-aware navigation**

  Commit message: `feat: navigate using the selected Mushaf layout`

### Task 5: Render structured, glyph, and image pages without changing Quran content

**Files:**
- Create: `app/src/main/java/com/example/ui/screens/MushafPageRenderer.kt`
- Modify: `app/src/main/java/com/example/ui/screens/QuranReaderView.kt`
- Modify: `app/src/main/java/com/example/ui/screens/QuranScreen.kt`
- Test: `app/src/test/java/com/example/ui/MushafLayoutRendererTest.kt`

**Interfaces:**
- Consumes `MushafPageContent` and page metadata from Task 3.
- Produces renderer branches for structured text/line, matching glyph-font lines, and local page images. All branches receive the existing theme colors and selected font-size settings without changing their values.
- Ayah action callbacks are enabled only for content with explicit source ayah references; image-only content has page navigation and no ayah callback.
- `QuranReaderView` receives `pageCount: Int` and `getPageContent: suspend (Int) -> MushafPageContent`; each pager cell loads its own page, while pager bounds and jump controls use `pageCount`.

- [ ] **Step 1: Write failing text-renderer behavior tests**
  - `rendererUsesSourceLinesWithoutAddingMarkersOrReflowingLineBreaks`: assert rendered semantic text keeps the exact source lines and does not include generated ayah-number ornaments.
  - `rendererUsesOnlyPackageDeclaredFont`: assert glyph/text resources cannot fall back to the built-in font.
  - `imagePageExposesPageNavigationButNoAyahAction`: assert no ayah-long-press target is produced when the page contains no ayah map.
- [ ] **Step 2: Run the focused tests and confirm they fail**

  Run: `.\gradlew.bat :app:testDebugUnitTest --tests "com.example.ui.MushafLayoutRendererTest"`

  Expected: FAIL because the layout-specific renderer does not exist.
- [ ] **Step 3: Implement renderer branches and reader integration**
  - Render each source line as supplied; use explicit source word spans only when supplied by the package.
  - Load glyph fonts and page images only from the selected installed package. Do not borrow the built-in font or derive line breaks from screen width.
  - Update the pager to use the `pageCount` and `getPageContent` inputs from `QuranScreen`; load each page from the selected source and use dynamic bounds in the pager, jump dialog, page header/footer, and end-of-surah handling. Retain RTL swiping and current theme colors. Preserve built-in page 1/2 special handling inside the built-in renderer only.
  - Keep current Quran strings byte-for-byte intact and do not append or duplicate verse markers.
- [ ] **Step 4: Run the focused tests and confirm they pass**

  Run: `.\gradlew.bat :app:testDebugUnitTest --tests "com.example.ui.MushafLayoutRendererTest"`

  Expected: PASS for exact source line behavior, font pairing, and image page interaction limits.
- [ ] **Step 5: Commit the layout renderers**

  Commit message: `feat: render QUL Mushaf page formats`

### Task 6: Layout manager, size disclosure, and download controls

**Files:**
- Create: `app/src/main/java/com/example/ui/MushafLayoutViewModel.kt`
- Create: `app/src/main/java/com/example/ui/screens/MushafLayoutManagerSheet.kt`
- Modify: `app/src/main/java/com/example/ui/screens/QuranReaderView.kt`
- Modify: `app/src/main/java/com/example/ui/screens/QuranScreen.kt`
- Test: `app/src/test/java/com/example/ui/MushafLayoutManagerTest.kt`

**Interfaces:**
- Consumes catalog and package installer from Tasks 1–2, layout selection from Task 4, and renderer metadata from Task 3.
- Produces manager state for available, installed, WIP, downloading, and unavailable entries, including progress, verified total bytes, required component list, and attribution.
- `MushafLayoutViewModel.startDownload(layoutId: String)`, `cancelDownload(layoutId: String)`, `retryDownload(layoutId: String)`, `removeLayout(layoutId: String)`, and `selectLayout(layoutId: String)` delegate to the installer and Quran view-model/repository.

- [ ] **Step 1: Write failing manager state and action tests**
  - `availableEntryShowsExactTotalAndRequiredComponentsBeforeDownload`: assert the exact byte total and all component roles appear before the download action is enabled.
  - `unknownSizeOrUnavailableRightsDisableDownload`: assert no download action is exposed for incomplete manifest/license entries.
  - `downloadActionsReflectProgressCancelRetryAndInstalledState`: assert state transitions and that cancellation never appears as installed.
  - `selectAndRemoveActionsDelegateToSelectedLayoutOnly`: assert selection and removal preserve the built-in and other installed layouts.
- [ ] **Step 2: Run the focused tests and confirm they fail**

  Run: `.\gradlew.bat :app:testDebugUnitTest --tests "com.example.ui.MushafLayoutManagerTest"`

  Expected: FAIL because manager state and controls do not exist.
- [ ] **Step 3: Implement manager state and Compose controls**
  - Add a Mushaf layout manager entry to existing reading controls. Show edition, script, page/line counts, status, attribution, requirements, and exact total package size before download.
  - Show progress and expose cancel/retry/remove/select actions according to state. Keep WIP and license/resource-incomplete records visible but unavailable.
  - Connect successful selection to Task 4, and ensure downloading never starts merely by opening the manager.
- [ ] **Step 4: Run the focused tests and confirm they pass**

  Run: `.\gradlew.bat :app:testDebugUnitTest --tests "com.example.ui.MushafLayoutManagerTest"`

  Expected: PASS for disclosure, availability rules, progress, cancellation, selection, and removal.
- [ ] **Step 5: Commit the layout manager**

  Commit message: `feat: add Mushaf layout download manager`

### Task 7: End-to-end text validation and debug APK

**Files:**
- Create: `app/src/test/java/com/example/data/local/MushafLayoutPackageIntegrityTest.kt`
- Modify as needed: tests and source files from Tasks 1–6 only.

**Interfaces:**
- Consumes the completed catalog, installer, data sources, selection/navigation, and renderers.
- Produces a repeatable text-only validation run and a debug APK at `app/build/outputs/apk/debug/app-debug.apk`.

- [ ] **Step 1: Add package integrity checks**
  - `allInstallableManifestsHaveCompleteDependenciesAndExactChecksums`: verify every downloadable catalog package has all required components, matching size sums, SHA-256, renderer, font/script pairing, attribution, and license note.
  - `sourceFixtureTextAndLineBoundariesAreUnmodified`: verify every fixture page's ordered source strings and line boundaries remain unchanged through parsing and rendering-model creation.
  - `allLayoutPageRangesAndNavigationMapsStayWithinBounds`: verify each installable layout's page count, page keys, and surah/juz maps are internally valid.
- [ ] **Step 2: Run every Mushaf layout unit test without running screenshot tests**

  Run: `.\gradlew.bat :app:testDebugUnitTest --tests "com.example.data.local.MushafLayoutCatalogTest" --tests "com.example.data.local.MushafLayoutDataSourceTest" --tests "com.example.data.local.MushafLayoutPackageIntegrityTest" --tests "com.example.data.repository.MushafLayoutPackageInstallerTest" --tests "com.example.ui.MushafLayoutNavigationTest" --tests "com.example.ui.MushafLayoutRendererTest" --tests "com.example.ui.MushafLayoutManagerTest"`

  Expected: BUILD SUCCESSFUL; the command selects only the Mushaf layout tests and does not run screenshot/visual tests.
- [ ] **Step 3: Build the debug APK**

  Run: `.\gradlew.bat :app:assembleDebug`

  Expected: BUILD SUCCESSFUL and APK present at `app/build/outputs/apk/debug/app-debug.apk`.
- [ ] **Step 4: Inspect the APK contents as text/package metadata**
  - Confirm the APK still contains the built-in Quran data and new catalog metadata, but does not bundle the large optional layout packages.
  - Record APK file size and the final test/build result. Do not use screenshots or visual review.
- [ ] **Step 5: Commit final regression checks**

  Commit message: `test: verify QUL layout packages and debug APK`

---

## Self-review against the approved design

- **Catalog coverage:** Task 1 covers both QUL listings, named records, any nameless WIP summary, source status, package prerequisites, exact size/checksum, and license/attribution gate.
- **Offline installation:** Task 2 covers exact bytes and hash, progress, cancellation/retry, atomic publication, app-private persistence, removal, and update survival.
- **Data and presentation:** Task 3 supports explicit format adapters and maps; Task 5 handles structured, glyph, and image renderers with source line boundaries and no text/marker changes.
- **Navigation and persistence:** Task 4 removes reader-wide 604 assumptions, maps stable surah/ayah position, updates index/juz navigation, and preserves the built-in fallback.
- **Reader controls:** Task 6 exposes state, dependencies, total size, progress, and install lifecycle actions without an automatic download.
- **Acceptance:** Task 7 checks package integrity, text and line boundaries, navigation bounds, offline package inclusion policy, test suite, and debug APK; no visual review is requested.
- **Type consistency:** The catalog manifest feeds the installer; the installer returns `InstalledMushafLayout`; parsers consume it and create `MushafLayoutDataSource`; selection uses that source; renderers and manager consume the same layout IDs and metadata.
- **Review-focus mapping:** Catalog/license failures are pinned in Task 1; byte/hash/cancel failures in Task 2; unsupported ayah mappings in Tasks 3 and 5; non-604 page maps in Task 4.
- **Open implementation constraint:** If QUL does not publish an exact compatible resource set or the resource-specific terms needed to meet the manifest checks, that entry stays visible but unavailable, as required by the approved design.
