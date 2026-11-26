# Design: QUL Mushaf Layout Catalog and On-Demand Downloads

## Intent

Let readers choose among the Mushaf layouts published by QUL. A reader can see a layout's requirements and complete download size before downloading it, keep downloaded data on the device, and continue reading offline. This extends the current single-layout reader while preserving the selected layout's printed line breaks.

## What exists today

- `QuranReaderView` displays a single 604-page layout from `quran_pages_extracted.json` using the existing Uthmanic Hafs font.
- `VerifiedWordDocQuranDataSource` loads all page lines into memory; the pager, jump dialog, page header, and `QuranViewModel` assume pages 1–604.
- QUL describes layouts as line records with page number, line number/type, alignment, word range, and sometimes a surah number. Rendering also requires a compatible Quran script and font. Formats include structured text, glyph-based fonts, and page images.
- QUL's public Mushaf-layout tool currently lists 28 named layout records, while the Mushaf-layout resource page is a separate listing with its own pagination and resource records. Reconcile both by stable IDs and metadata before determining the current catalog or availability. QUL says resource schemas differ and it has no public API.
- Existing Quran pages and official KFGQPC search/tafsir assets must remain intact as the fallback/default until another layout is installed and selected.

## Goals

- Show all QUL layout entries the catalog can identify, including edition, script, page count, line count, rendering type, status, and attribution.
- Enable downloads only for published layouts whose complete compatible data/font/image set and usage terms have been checked.
- Show the exact total bytes for every required file before enabling a download. Unknown sizes or missing files must not be presented as a known total.
- Download only after the reader chooses a layout; save to app-private storage, verify checksums, and support safe resume/retry or discard of incomplete downloads.
- Make a successfully downloaded layout available offline and let the reader switch back to the built-in layout at any time.
- Render the layout's stored page and line boundaries directly; do not derive breaks from available width, insert verse markers, or modify Quran text.
- Preserve page/ayah reading position when switching by mapping the current ayah reference to its page in the new layout.
- Keep the app's existing theme colors and provide text-only validation; no visual review is part of this work.

## Non-goals

- Editing Quran text, fonts, or QUL resources.
- Supporting QUL work-in-progress resources for reading before QUL publishes the required files.
- Adding new tafsir, translation, audio, or recitation features as part of layout support.
- Replacing the current built-in layout or removing its offline fallback.

## Anti-goals

- Never silently substitute a different Mushaf edition, script, or font when a required pairing is missing.
- Never start a download before its full size and required components are shown.
- Never show an incomplete layout as ready for offline reading.
- Never let a layout with a different page count continue using hard-coded 604-page navigation limits.
- Never add or duplicate ayah-number ornaments in the rendered Quran text.

## Approaches considered

1. **On-demand compatible packages (chosen):** list the full catalog, download a layout and all compatible dependencies only when selected, show total size first, and retain it offline. This limits APK growth while supporting multiple resource types.
2. **Bundle all published resources in the APK:** easier first launch and offline access, but increases APK size for data/fonts/images users may never choose, and complicates updates.
3. **Replace the built-in layout with one QUL layout:** smaller implementation, but fails the request to offer all layouts and removes the existing fallback.

## Decisions

- The catalog includes every individually named layout record from QUL's layout tool and every separately named Mushaf-layout resource record. Reconcile duplicates only when stable IDs and metadata establish they are the same layout; otherwise retain both source records. If QUL reports a WIP total without publishing names or resource records, show it as an unavailable WIP group; do not invent placeholder layout names or IDs. Published layouts with missing assets, unverified size, or unclear reuse terms remain visible as unavailable and cannot be installed.
- Downloaded entries are assembled from their layout plus the exact matching Quran script, fonts, or page images. A package manifest records QUL resource IDs, source links, version/update date, exact component sizes, checksums, rendering mode, and attribution/license notes. The app fetches original resources from QUL rather than mirroring them in the APK or hosting a copy.
- Because QUL currently has no public API, the catalog and package manifest are versioned app data. A future catalog refresh requires an app update; downloads use the published direct resource files, not an undocumented runtime API.
- Before download, display the sum of the verified component sizes and list the required components. If a server cannot provide a reliable size matching the manifest, disable the download until the manifest is refreshed.
- Keep each installation under the app's private files directory. Download to temporary files, verify size and SHA-256, then atomically mark the package installed. A failed or cancelled download never becomes selectable.
- Installed packages survive ordinary app updates because they are stored in the app's private files directory; uninstalling the app removes them. No external backup or transfer behavior is added.
- Add a layout manager entry in the Mushaf controls with: installed/available/WIP states, edition and page/line counts, resource attribution, requirements, exact download size, progress, retry, remove, and select actions.
- Store the selected layout ID and last position. On selection, map the current surah/ayah key to its new page; if no key is available, keep the nearest valid page number.
- Introduce a layout-aware data source and page-count metadata; remove reader and view-model assumptions that every layout has 604 pages. Index and juz navigation must use each selected layout's page mapping.
- Use distinct renderers behind a common page model: structured word/line layouts use the supplied word boundaries; glyph layouts use only their matching glyph fonts/text; image layouts display supplied page images and retain page-level navigation. Ayah long-press is available only where source word/ayah mapping supports it.
- Preserve the current built-in layout as the initially selected default and fallback. Switching to a downloaded layout does not rewrite or replace its assets.
- Include KFGQPC and QUL source/credit links and preserve dataset-specific license notices. A resource without sufficient reuse information is not made downloadable until checked.

## Verification and acceptance

- Catalog audit: account for every QUL entry and record its current status; do not invent names, files, sizes, or license terms for unavailable resources.
- For each installable package: verify component byte counts and SHA-256 before installation; verify the page count, every page's line sequence, line type, and referenced word ranges against the source data.
- Confirm the app shows the full exact package size before download, cancellation/failure leaves no selectable package, and a completed package opens with network access disabled.
- Confirm switching layouts persists after process restart and restores the current ayah in the new page map; verify page bounds and page/juz/surah navigation for layouts with non-604 page counts.
- Confirm line boundaries are taken from layout data, Quran word strings are byte-for-byte preserved, no extra ayah markers are added, and the built-in 604-page fallback remains available.
- Validate in text and automated data checks only; do not conduct screenshot or visual-review checks.

## Risks and mitigations

- **Catalog completeness:** QUL's layout tool and resource listing expose different records and pagination. Reconcile named records using stable IDs and retain entries whose downloadable files are missing as unavailable rather than fabricating package metadata.
- **No public API:** resource IDs, links, and schemas can change. Pin a versioned catalog and checksums, and make refreshes explicit app releases.
- **Mixed rendering models:** glyph fonts, Unicode text, and images cannot share one text renderer. Route each layout through an explicitly declared renderer and reject incomplete pairings.
- **Unknown or changing licenses:** QUL says licensing varies by resource; record attribution and only enable downloads after the specific resource's reuse terms are clear. Unknown-license items remain visible but unavailable.
- **Storage and network use:** image/font packages may be large. Display complete size before download, use private storage, and provide removal for installed layouts.
- **Meaning of page number:** different editions use different page counts and mappings. Persist a surah/ayah key as the stable reading position and derive the page from the selected layout.

## Sources

- QUL layout catalog: https://qul.tarteel.ai/resources/mushaf-layout
- QUL layout listing: https://qul.tarteel.ai/mushaf_layouts
- QUL layout data/rendering documentation: https://qul.tarteel.ai/resources/mushaf-layout/10/docs
- QUL downloadable-resource guidance and API status: https://qul.tarteel.ai/docs/getting-started and https://qul.tarteel.ai/docs/faq
