# ML Lab (prototype)

An Android app to learn machine learning by seeing it, running it and changing it. This prototype has one lesson,
linear regression, in Hinglish.

- **Dekho:** drag a line through the data and watch the error.
- **Samjho:** gradient descent, one step at a time.
- **Chalao:** editable Python cells with real scikit-learn, which move the same graph.
- **Karo:** a challenge the app checks.

No login and no server of ours. Python (Pyodide, about 35 MB) downloads once, the first time code is run, and then
works offline. Code and answers stay on the phone.

## Build and test

Needs JDK 21 and the Android SDK (platform 36).

    ./gradlew testDebugUnitTest assembleRelease

The Python runner is tested in Chromium with the app's own address, headers and file rules (needs Node and Playwright):

    node tools/test_runner.mjs <folder with the files listed in app/src/main/assets/codelab.json>

`tools/make_manifest.py` rewrites that list for a new Pyodide version.

## Layout

| Path | What |
|---|---|
| `app/src/main/assets/runner/` | Python side: page, worker, `mllab` helper module |
| `app/src/main/assets/lessons/` | Lesson data and code |
| `PythonRunner.kt` | Hidden WebView; serves only the runner and the downloaded files, never the internet |
| `CodeLab.kt` | One-time download: resumes, checks SHA-256 |
| `LessonScreen.kt`, `HouseChart.kt`, `CodeCell.kt` | Screens |

## Before a Play release

- Deliver Python through a Play on-demand asset pack instead of the CDN (`CodeLab.kt`).
- Choose the final application id and a real signing key (the prototype uses the debug key).

Font: Baloo 2, SIL Open Font License (`docs/Baloo2-OFL.txt`).
