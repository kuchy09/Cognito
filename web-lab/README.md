# Cognito Virtual Lab

The Virtual Lab is a React and TypeScript module embedded in Cognito's Android app through a local WebView. It ships as local Android assets, so the 3D experience does not need a hosted website or a network connection at runtime.

## What is included

- Spring dynamics: adjustable load, live extension, force vectors, and a damped spring model.
- Thermal mixing: water volume, temperature probe, heating control, and live heat transfer estimate.
- Molecular explorer: DNA helix, capsid, and lattice models with magnification, focus, and illumination controls.
- Responsive controls, orbit/zoom gestures, and a native Android exit bridge.

## Build and integrate

Run `npm install` and `npm run build` from this directory. Vite writes the compiled app to `app/src/main/assets/lab`, where `ImmersiveLabWebView.kt` loads `index.html`. The Interactive 3D Lab card in `VirtualLabScreen.kt` opens the WebView; Android's Back action closes it.

The GitHub Actions workflow at `.github/workflows/build-lab-assets.yml` builds this directory after changes reach `main` and commits the Android bundle plus `package-lock.json`. Keep generated assets committed so Android Studio and AI Studio builds can consume them without running a separate front-end build.

## Extend the lab

Add a scene under `src/scenes`, add controls and room metadata in `src/App.tsx`, then route the new room from the room selector. Put reusable science calculations in `src/simulation`; keep them independent from the scene rendering so they can also power graphs, readings, and future lesson checks.

The UI uses system font fallbacks and local code assets; no remote fonts or runtime APIs are required.
