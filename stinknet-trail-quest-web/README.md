# Stinknet Trail Quest for the web

Golden Phoenix #61064's browser demo uses the same TensorFlow Lite classifier as the Android app. The app processes photos on the device and stores reports, locations, review status, and cleaning check-ins in browser storage.

## Run locally

From this directory, run these commands with Node.js 22.12 or later.

    npm ci
    npm run dev

Use the sample photo, demo location, and demo check-in to try the full flow without granting device permissions. Camera and geolocation require browser permission and a secure origin such as HTTPS or localhost.

## Build for GitHub Pages

    npm ci
    npm run build
    npm run preview

The build goes into dist/. It uses relative paths so the assets also load under /FLL_BioGlow/. The gh-pages branch stores the published build. Its SOURCE_COMMIT.txt identifies the source revision.

The sample photo is CC0 from [iNaturalist observation 57335899](https://www.inaturalist.org/observations/57335899).
