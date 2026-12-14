# Stinknet Trail Quest — Learn, Identify & Protect
Golden Phoenix FLL #61064. Buildless, mobile-friendly static website.

Public URL: https://goldenphoenixfll.github.io/FLL_BioGlow/awareness/
Source branch: `stinknet-website`. Publishing branch: `gh-pages` (root).

## Run locally
From the repository root: `python3 -m http.server 8765`, then open http://localhost:8765/awareness/.

## Publish safely
Commit and push `stinknet-website`, then run `bash scripts/deploy-awareness.sh`.
The script starts from the latest remote gh-pages and copies only awareness/. It never force-pushes or replaces the existing root site, robot code, or app. If another deployment advances gh-pages, push will reject; fetch and run again. Existing Pages settings should remain gh-pages / (root).

## Model
Uses https://teachablemachine.withgoogle.com/models/OoO-oNaHsh/ (stinknet, nonstinknet), TensorFlow.js 4.22.0 and Teachable Machine Image 0.8.5 via pinned jsDelivr URLs. Photos stay in the browser; model and library requests need internet. Camera requires localhost or HTTPS and permission. Closing the camera, switching away, or taking a photo stops camera tracks. A score is not a validated accuracy figure. Test with independent labeled photos before reporting model accuracy. A two-class model can be confidently wrong about unfamiliar plants.

## Survey and privacy
Nine topics: prior awareness, hiking frequency, before/after confidence, cleaning habits, station willingness, preferred features, AI use, suggestions. IDs and timestamps support export and receiver deduplication. No names, accounts, locations, or photos are requested. Suggestions are optional. Local storage is shared by users of the same browser profile and is not a durable central database. The page explains storage and requires consent. Export CSV before clearing browser data. CSV and backend text cells escape spreadsheet formulas.

Local results show Yes / all responses for station interest (Maybe is separate in exported data), plus mean(after − before) on a 1–5 scale. Before ratings are retrospective; report them as self-reported learning, not objective improvement. Local results are not global statistics. Repeated submissions are possible; this is an exploratory public survey, not a controlled study.

## Active Google Forms backend

The production website now submits through a Google Apps Script receiver owned by `goldenphoenixfll@gmail.com`. All nine survey topics are stored as real Google Forms responses and copied into the linked private Google Sheet. Email collection and public response summaries are disabled.

- [Manage form and responses](https://docs.google.com/forms/d/13VgQ9Zr8Ay0ODOgHM55oBL6H_WI1t3gPp1rYOGJfdRE/edit)
- [Private response spreadsheet](https://docs.google.com/spreadsheets/d/1mKMTUger0XLIIN32Ir3KgdzW1W9St7AFAvRZ-s7WRwQ/edit)
- [Apps Script project](https://script.google.com/home/projects/1wPu9zHgRaiAYC8YngpSVVTbtojZ0MFOgPhDE6FMJbYgwTISBR_pq12pI/edit)

Receiver source is `backend/GoogleForms.gs`. Run `setupSurvey` only from the team account in the script editor to create/connect the files; reruns reuse saved IDs. The public endpoint exposes `doPost` only; it validates answers and writes to the fixed survey. It does not expose response-reading APIs. Form item IDs are stored in private Script Properties; do not delete/recreate form questions without updating their mapping. The script also records a delivery log and deduplicates website UUIDs. The two additional Form fields are automatic record ID/time metadata, beyond the nine survey topics.

To update the receiver, edit Code.gs in this project, save, then Deploy > Manage deployments > Edit > New version. Keep the existing endpoint URL. Updating repository source alone does not update Apps Script. The backend remains an anonymous public receiver subject to Google quotas and potential spam. Browser delivery is opaque, so keep the local CSV backup and verify critical collection in Forms/Sheets.

Verified with an anonymous browser submission on December 13, 2026: response ID `58654064-cc2d-41f1-80bb-d114b2b56be5`. All topics, two preferred features, ratings 1 and 4, and the test marker arrived in Forms and Sheets. One explicitly labeled `TEST ONLY — backend connection verification. Exclude from research.` response remains for audit; exclude it from research analysis and Forms summary charts until the team removes it. Local test data was cleared.

## Alternative: direct private Google Sheets backend (not the active receiver)
1. Create a private team Google Sheet. Keep sharing restricted; do not publish the sheet.
2. Open Extensions > Apps Script. Paste `backend/Code.gs` into Code.gs.
3. In Project Settings > Script Properties, set `SPREADSHEET_ID` to the sheet ID from its URL.
4. Deploy > New deployment > Web app. Execute as the sheet owner; allow access to Anyone so public visitors can submit. Authorize the script with the team account. Some school/Workspace policies prohibit anonymous deployments.
5. Copy the deployment URL ending `/exec` into `surveyEndpoint` in `config.js`. Commit and republish.
6. Submit a clearly labeled test through the website. Confirm it appears in the private `Responses` tab. Remove the test row before collecting research data. Test again after script deployment updates (Manage deployments > Edit > New version).

The receiver validates required fields, serializes writes with a lock, deduplicates IDs, and neutralizes formula-like text. An anonymous public endpoint can receive spam; it is not authenticated, rate-limited, or suitable for sensitive data. Review entries before research analysis. Apps Script has quotas. Because cross-origin Apps Script submissions use no-cors, the browser cannot verify acceptance: it reports attempted delivery and retains the local CSV backup. There is no automatic retry; verify receipt in Sheets. The direct-Sheets receiver above is an alternative; the active deployment uses GoogleForms.gs instead.

## Content and photo sources
- https://www.extension.arizona.edu/publication/stinknet-southern-arizona
- https://desertlaboratory.arizona.edu/discover-tumamoc-hill/educational-materials/non-native-invasive-plants
- https://www.stinknet.org/
- Existing team sample photo: https://www.inaturalist.org/observations/57335899 (CC0); reused from the earlier Trail Quest app.

## Verification
JavaScript syntax and whitespace checks; mobile and desktop visual inspection; actual remote model inference using sample and uploaded photo; survey required fields, local save and reload persistence, expected 100% interest and +3.0 change for a disposable test, CSV download and test cleanup. Sample result: 66.7% stinknet / 33.3% nonstinknet. Physical camera capture still needs device testing. Google Forms receiver delivery was subsequently verified as described above. The single sample is not an accuracy evaluation.

## Shared visit counter
The footer shows a shared aggregate visit count, starting December 14, 2026. `visits.js` calls the existing Apps Script endpoint. Add `backend/Visits.gs` to the same project and deploy a new version when updating its server code. It uses Script Properties WEBSITE_VISITS and WEBSITE_VISITS_SINCE, protected by a script lock, independently of survey responses.

A visit is a browser tab session, not a verified unique person. Session storage suppresses increments on reload in that tab; blocked storage, separate tabs/devices, reopened sessions, automated requests, and bots can inflate counts. It is a simple outreach indicator, not audited analytics. No visitor identifier, name, location, or photo is sent to the counter or stored by its code; Google handles ordinary web request metadata. The fixed-callback public response includes only count and start date. Failure displays Unavailable rather than a fake total. Counts begin at installation and include verification visits; older visits cannot be recovered.

Verified: a separate tab advanced the total from 1 to 2, and reloading the original tab displayed 2 without another increment. Backend checks covered reads, increments, start date, and lock release.

## Team branding
The user-supplied `golen_phoenix_logo.png` is preserved as `assets/golden-phoenix-original.png`. Inline SVG viewports display the phoenix emblem and the original Golden Phoenix wordmark beside one another in the header and footer. This preserves the exact artistic lettering from the logo without substituting an unverified font. Accessible link labels identify Golden Phoenix FLL Team #61064.
