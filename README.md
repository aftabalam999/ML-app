# ML Lab (prototype)

An Android app to learn machine learning by seeing it, running it and changing it, in Hinglish.

- **A starting path:** before the first lesson the app asks how much Python the learner knows: none (starts with Python),
  some (four questions decide), or well (starts with supervised learning). They can skip it, and change it on the home screen.
- **Python:** 7 short lessons from the very first line of code (variables, lists and loops, if/else, functions, dictionaries, NumPy).
- **Supervised Learning:** from the start, 32 lessons: regression, building a good model,
  classification, trees and beyond, real-world questions (ROC-AUC, rare cases, text, time series), and two projects.
- **Data Science:** 14 lessons: pandas, a little statistics, and four projects on real Indian data (fertiliser and crops,
  Mumbai's rain, the price of tea, the climate of 30 cities). `tools/get_datasets.py` fetched the data and names its sources
  and licence (CC BY 4.0); each project says where its data is from, and so does `assets/licences.txt`.
- **Unsupervised Learning:** 33 lessons: clustering (K-Means to HDBSCAN, GMM, spectral), fewer dimensions (PCA to t-SNE,
  NMF, ICA, topics, autoencoder), odd-one-out detection, association rules, and two projects. Little maths, mostly
  pictures, and in each lesson how the algorithm solves the problem, step by step.
- **Reinforcement Learning:** 29 lessons in the same style: bandits, planning in a small maze, learning by playing
  (Monte Carlo to Q-learning and Dyna-Q), deep and policy methods (DQN, PPO, SAC), MCTS, RLHF, and two projects.
- **PyTorch aur Deep Learning:** 22 lessons, from the first tensor to CNN, LSTM, attention, the Transformer and a tiny language model.
  Real PyTorch has no build for the phone, so `import torch` finds `assets/runner/torch.py`: a small one written with
  NumPy, with the same names, shapes and error messages. `python3 tools/test_torch.py` checks its gradients and results.
- **AI Engineer:** 15 lessons: LLMs, embeddings, semantic search, RAG, agents and MCP, quantization, speech and voice, and
  using AI responsibly.
- **Software Engineer:** 16 lessons on turning a model into a product: APIs, databases, caching, Docker, scaling, testing,
  security, and a career map. The code is small Python simulations; the app does not teach JavaScript and says so.
- **Cards to look up and remember:** 126 interview questions (a short Hinglish answer, an everyday example, a full answer of about 180 words, an English line to say)
  and 100 errors (what, why, how to spot, how to fix), with search. A card marked "Yaad hai" comes back after 3, 7, 16
  and 35 days, as quiz questions do, and five cards count as a day's work for the streak. They are in
  `assets/decks/`; a card's `id` never changes, and `lesson` links the lesson that teaches it (`Deck.kt`, `DeckScreens.kt`).
- Most lessons on models have a long explanation in words after the pictures (**Detail**): why, how step by step, formulas,
  examples worked with numbers, code, common mistakes and interview questions. They are in `assets/details/<slug>.json`, read only
  when the lesson opens, and `Detail.kt` lists the kinds of blocks. `tools/check_details.py` checks their form. What they
  cover follows two long courses the owner chose; the words, examples and numbers are our own, and numbers are worked out in Python.
- Each of these explanations has **films** ("Chalta hua chitra"): a few frames with a line of words each, in which dots, bars and
  arrows glide from one step to the next. The learner plays them or goes frame by frame (`Film.kt`). `tools/films/<slug>.py` draws
  them with numbers worked out in Python; `python3 tools/make_films.py <slug> --look /tmp/look` writes `assets/films/<slug>.json`,
  puts the film at its place in the explanation, and refuses words that do not fit. Never edit `assets/films/` by hand.
- Every lesson has cards with pictures to read (**Padho**), a four-question
  **Quiz** to tap through, editable Python cells with real scikit-learn
  (**Chalao**) and a challenge the app checks (**Karo**). The linear regression lesson also has a graph to drag
  (**Dekho**) and gradient descent step by step (**Samjho**).
- **Mock interview:** ten interview cards, each from another topic, those not known yet first. The learner answers aloud, looks
  at the answer and marks themself; nothing is recorded. A good answer marks the card as known (`Interview.kt`).
- **Certificate:** a picture with the learner's name for each finished track, to share or save (`Certificate.kt`). It says that
  the lessons were done and that it is no supervised exam. The name stays on the phone and is not in the backup file.
- **Apna model:** the learner draws with a finger and teaches the phone: numbers (up to 3, 5, 9, 20, 50 or 99), shapes,
  arrows, signs, English and Hindi letters, pictures, or a model of their own with the names they give. Each model has a
  ten-question quiz the app marks, free play, and the data to look at. From 20 up a number is split into its digits, so
  about 17 written numbers teach all of 1 to 50. Plain KNN in Kotlin (`OwnModel.kt`, `OwnProjects.kt`): no Python, no
  download, no permission, and the drawings stay on the phone (and in the backup file the learner saves).
- **Apna data:** a table of two number columns from the learner's own life, typed or pasted from a spreadsheet. The app
  draws it, fits a line, predicts, and writes the same model in Python. "Bharosa karein?" is honest: every row is left out
  once, the miss is compared with always saying the average, and it speaks up about a slip of the finger, a bend, copied
  rows, too few rows, and predictions outside the data. Its limits were tried on thousands of made-up tables
  (`OwnDataTest.kt`); `tools/check_own_data.mjs` compares the Python with the app. All on the phone (`OwnData.kt`).
  A table may also have up to four columns to look at, and yes or no as its answer (`OwnDataWide.kt`): ridge or logistic
  regression, the same as scikit-learn's, judged the same way. `OwnDataWideTest` keeps chance from looking like a model.
- **Khaali notebook:** blank pages for any Python the learner likes: cells to write, run and keep (`Notebook.kt`). Nothing is
  marked, and it counts for no streak or badge. A notebook is kept as a lesson with only cells, so running, Stop and errors
  work as in lessons. Before a cell runs, the ones above it run if Python does not have them yet, except empty ones and those
  whose last run failed or was stopped: an endless loop must not come back by itself. At most 20 notebooks of 20 cells of
  10,000 characters; longer code is refused, never cut. They are in the backup file.
- **Roz ka reminder:** a notification once a day at a time the learner picks; off until they turn it on. None on a day a
  quiz or challenge is done, and once a week after a week away. All on the phone, no server (`Reminder.kt`). Android may
  bring it about ten minutes late, up to an hour if the phone is asleep: exact alarms would need a special permission.
- **Bug pakdo:** 15 pieces of broken code to repair, Python slips and real ML mistakes (testing on training data, a
  scaler fitted on test data, features in the wrong order). Some stop with an error, some run and give a wrong answer.
  Listed in `assets/bugs.json`, one file each in `assets/bugs/`; `tools/check_bugs.mjs` proves in real Python that the
  broken code fails the way its `kind` says and that the solution passes, and writes the answer.

No server of ours. Python (Pyodide, about 40 MB with pandas) downloads once, the first time code is run, and then works offline.
Code, answers and progress stay on the phone.
pandas came later: files marked `extra` in `codelab.json`. A phone with the older 35 MB goes on working, and is asked for the
remaining 5 MB only when code imports pandas.

## Login

The app's owner asked for a Google login before anything else (23 Dec 2026). This goes against our playbook's default
of no login until a feature needs one, so it is written down here. Only the learner's first name is kept, on the phone.

Google login needs a "Web application" OAuth client id from Google Cloud, and an "Android" client for the app's
package name and signing key (SHA-1) in the same project. Put the web client id in `gradle.properties` as
`googleClientId=...` (it is not a secret). While it is empty there is no login page and the app opens straight away
(`Account.NEEDED`). Login with a real Google account has not been tested yet.

## Lessons

`app/src/main/assets/courses.json` lists the tracks, sections and lessons in order. Each lesson is one file in
`app/src/main/assets/lessons/`. A lesson's `id` never changes and is never reused: saved code and progress are kept
under it. Lessons are long text with code, so they live in the repo and not in a Google Sheet.

A lesson's `quiz` has four questions, each with `text`, `options` and `why`. The right option comes **first** in the
file; the app shuffles them. A question whose answer Python can work out has a `check` expression, and
`check_lessons.mjs` fails if Python does not print exactly the right option. The others need a person to read them.
Write wrong options as long and as sensible as the right one: a test fails when the longest or the shortest option is right
too often.

A lesson whose `data` has a `naksha` (such a `map`) also gets `chalo` (one step), `dikhao` (print the world), `kaam_sab`,
`jagahein` and `shuru` from the `mllab` module. `bootstrap.py` and `Maze.kt` hold the same rules; a pit costs 10 unless
`data` has a `gaddha`.

A lesson's `files` (name and text) are there for its code to open, so `pd.read_csv("bikri.csv")` works as on a computer.

Ids of lessons and bugs share one row of numbers: bugs have 401 to 415, the Data Science track 701 to 714.

A cell may use variables from the cells above it: the app runs those first when Python does not have them yet. The
challenge must stand on its own.

A challenge has two `hints`, opened one tap at a time: the first says which idea to use, the second nearly shows the
code, with a blank to fill. Code goes between backticks. The last tap shows the lines of `solution` that `code` does
not have, so nobody writes that answer twice. `check_lessons.mjs` fails if a hint already gives the whole answer.

A lesson's `cards` are what Padho shows. A card has a `title` and any of `text`, `figure`, `caption` and `points`
(a list of short lines). A `figure` holds only data; `Figures.kt` and
`Visuals.kt` draw it:

| `type` | Fields | Draws |
|---|---|---|
| `scatter` | `x`, `y`, and optionally `group` (0 or 1 per dot), `fit` (`line` or `curve`), `mark` (`[x, y]`), `xLabel`, `yLabel` | Dots, with the fitted line worked out by the app |
| `bars` | `labels`, `values`, optionally `highlight` | A bar chart (values of 0 or more) |
| `table` | `headers`, `rows`, optionally `mark` (a column to colour) | A table |
| `flow` | `steps` | Boxes joined by arrows |
| `split` | `rows` of `parts` (`size`, `kind`: `train`, `test` or `rest`, `text`) | One bar cut into parts, as for train and test |
| `tree` | `root`: a node has `text` and, for a question, `yes` and `no` nodes | A decision tree |
| `sigmoid` | none | The S-shaped curve of logistic regression |
| `knn` | `x`, `y`, `group`, `names` (of group 0 and 1), `mark` (where the new dot starts), `xLabel`, `yLabel` | Playable: tap to move the new dot, slide K |
| `degree` | `x`, `y` (train), `testX`, `testY` | Playable: slide the degree of the curve, see both errors |
| `threshold` | `scores` (0 to 1), `actual` (0 or 1) | Playable: slide the threshold, see precision and recall |
| `kmeans` | `x`, `y`, `xLabel`, `yLabel` | Playable: K-Means one step per press |
| `dbscan` | `x`, `y`, `reach` (choices of eps), `minSamples` | Playable: slide eps, see the groups |
| `dendrogram` | `leaves`, `joins`: `[part, part, height]` as SciPy's `linkage` | Playable: slide the cut, see the groups |
| `grid` | `map` (rows of `S` start, `G` treasure, `X` pit, `#` wall, `.` floor), optionally `values`, `arrows` (`^v<>`), `path`, `robot` | A little world for reinforcement learning |
| `gridplay` | `map`, `mode` (`value` or `q`) | Playable: spread values, or let a robot learn by Q-learning |
| `bandit` | `chances` | Playable: which machine wins most? |
| `discount` | `prize` | Playable: slide gamma |
| `pca` | `x`, `y`, `xLabel`, `yLabel` | Playable: turn the line, see how much spread is kept |
| `treeplay` | `x`, `y`, `group`, `names`, `xLabel`, `yLabel` | Playable: how many questions deep may the tree go? |
| `road` | as `treeplay`, group 0 below and 1 above, and `slopes` (the choices) | Playable: tilt the SVM's road until it is widest |
| `valley` | `x`, `y`, `rates` (the choices) | Playable: pick a learning rate, go down the error step by step |
| `neuron` | as `treeplay` | Playable: turn the weights of one neuron |

The playable ones are worked out in Kotlin (`PlayModels.kt`, `LinearModel.kt`); `LogicTest` compares them with numbers
from scikit-learn.

Learners asked for pictures instead of paragraphs, so most cards say their words in a picture, and text above it stays
to a line or two:

| `type` | Fields | Draws |
|---|---|---|
| `story` | `panels` of `icons` (1 to 3), `join` (`arrow`, `plus`, `not` or none), `text`; `numbered` | A small comic |
| `compare` | `sides` of `title`, `icon`, `lines`, `good` (1 tick, -1 cross, 0 neither) | Things side by side |
| `formula` | `parts`: `[text, meaning]`; a part with no meaning is a sign | A formula in coloured blocks |
| `boxes` | `rows` of `name`, `cells`, `tops` (small text above), `mark` | Variables and lists as boxes |
| `code` | `rows`: `[line, what it does]` | Code explained line by line |
| `lines` | `x`, `curves` (`name`, `y`), and optionally `dotX`, `dotY`, `marks`, `low`, `high`, labels | Curves |
| `network` | `layers`, `names` | A neural network |
| `crowd` | `icon`, `groups`: `[count, name]` | A crowd of icons |
| `heat` | `headers`, `rows` of `name`, `values` | A table, darker for bigger numbers, orange for minus |
| `pixels` | `photos` of `name`, `rows`; `top` (the blackest value) | Small grey photos |
| `trick` | `icon`, `say`, `parts`: `[key, meaning]` | How to remember it. **Every lesson's last card.** |

`scatter` also takes `line` (`[slope, intercept]`, instead of `fit`), `misses` (`miss` or `square`), `band`, `cutX`,
`names`, `centers`, `ovals` and `arrows`; `group` may go up to 4, and -1 means in no group. Icon names are in `Icons.kt`; a test fails on an unknown one. `CardsTest` draws every lesson into
`app/build/screens/cards`: look through them after changing a card.

Numbers in pictures and captions are copied from what the lesson's own code prints (`check_lessons.mjs --show`).

When a challenge asks something new, give its `id` a new name too (`challenge-2`): phones keep the learner's code under
it, and old code must not turn up under a new question.

Answers are worked out, never typed. This runs every cell and every challenge of every lesson in the same Python the
app uses, and fails if a lesson breaks or an answer in a file is wrong (`--write` stores the answers):

    npm i pyodide@314.0.8        # once, in any folder
    node <repo>/tools/check_lessons.mjs          # --only=slug,slug for a few

## Lesson videos

Every lesson with a long explanation has a video of 3 to 4 minutes: Ella at a blackboard, with the lesson's own moving pictures
drawn in chalk. They are made with NavGurukul's `chalk-video` kit and its public Hindi voice (navgurukul/hindi-english-voice).

- `video/scripts/<slug>.json`: what is said, written and drawn. `video/series.json`: the videos in order.
- `python video/make_all.py <kit folder>` makes what is missing or older than its script, into `video/out/` (not in the repo).
  `python video/listen.py` lists the lines a speech recogniser heard differently, for a person to listen to.
- `tools/videos.py list` writes their sizes and checksums for the app; `tools/videos.py upload` puts the files in the GitHub release
  the app downloads them from. Upload **before** releasing an app that names them. Files that are public are never changed:
  old apps check them against their own list. Videos made again go to a new release (`RELEASE` in that file).

## Updates for installed apps

The `direct` version updates itself. The home screen has one button, "Update check karo". It reads
`update.json` from this repo's `main` branch, or from a public mirror if a network blocks that address. If that names a
newer version, the app downloads the APK from the GitHub release, checks its SHA-256 and that it is this app, and hands it to Android's
installer, which asks the learner. Code and progress are kept. The app never looks by itself (the owner's choice,
23 Dec 2026), so learners must be told when there is something new.

To publish an update: raise `appVersionCode` and `appVersionName` in `gradle.properties`, merge to `main`, then

    tools/release.sh "what is new, for learners"

The script ends by making the mirror show the new version. If it says the mirror still shows an old one, run
`tools/refresh_mirror.sh` again a few minutes later.

- **The signing key must never change.** Android refuses an update signed with another key, and learners would have
  to uninstall (and lose their progress). Today the APK is signed with the debug key of the laptop that made the first
  release; its fingerprint is in `tools/signing-cert.sha256`, and `release.sh` refuses any other key. Move to a proper
  keystore kept safely outside the repo before the app has many learners.
- The first time, Android asks the learner to allow ML Lab to install apps.
- A phone with a version from before 0.3 has no updater: install 0.3 by hand once.
- **The Play version has none of this** (see "Two versions"): Play updates apps itself and does not allow apps to
  update themselves.

## Streak and badges

The streak comes first on the home screen, with the last seven days and whether today is done; a thin row under it
shows the badges earned so far. Badges are a surprise: nothing tells the learner which others exist.

A day counts when the learner finishes a quiz or a revision, or solves a challenge; opening the app does not. A streak stands until
the next day is over without any of them. Days follow the phone's own clock and time zone.

`badgesFor` in `Rewards.kt` lists the badges. Each section and track gets one by itself. A badge's `id` is saved on
phones, so it never changes, and an earned badge is never taken back. A new one opens by itself the
moment it is earned ("Naya badge unlock hua!"). Everything stays on the phone.

## Revision

Every quiz question the learner has answered comes back after some days: a wrong one the next day, a right one after 3, then 7, 16 and
35 days (`Review.kt`). While some are waiting, the home screen offers up to eight at a time. A question is remembered by
its lesson's id and its place in the quiz, so replace a question in place and do not reorder them.

## Backup

Uninstalling the app deletes its data, and Android's own backup is off. "Progress ka backup" on the home screen saves
all progress and code to a JSON file of the learner's choice and reads it back (`Backup.kt`). Reading a file adds to
what is on the phone: nothing done is lost, and where both have code for a cell, the phone's stays. The learner's name
is not in the file.

## Look

Laid out like NavGurukul's Ella app, from its Play screenshots: a pale page, raised white cards, pill buttons, bright
tiles, heavy Baloo headings and a path of numbered lessons. The colours (`Theme.kt`) and the character, Dotty
(`Components.kt`), are ML Lab's own; Ella stays in her own app.

`CardsTest` draws the cards of every lesson at the width of a small phone into `app/build/screens/cards/`. Look through
them after changing a lesson or a picture: the test catches crashes, not words that wrap badly.

## Build and test

Needs JDK 21 and the Android SDK (platform 36).

    ./gradlew testDirectDebugUnitTest assembleDirectRelease

The Python runner is tested in Chromium with the app's own address, headers and file rules (needs Node and Playwright):

    node tools/test_runner.mjs <folder with the files listed in app/src/main/assets/codelab.json>

`tools/check_lessons.mjs` and `tools/check_bugs.mjs` run every lesson and bug in the same Python (see their first lines).

`tools/make_manifest.py` rewrites that list for a new Pyodide version.

## Layout

| Path | What |
|---|---|
| `app/src/main/assets/runner/` | Python side: page, worker, `mllab` helper module |
| `app/src/main/assets/lessons/` | Lesson data and code |
| `Lesson.kt` | Lessons, tracks and the catalog |
| `Updater.kt` | Finds, downloads and installs a newer version |
| `Detail.kt` | The long explanation of a lesson: its parts and how they look |
| `Film.kt` | The moving pictures in it: reading, moving and drawing them |
| `Videos.kt`, `VideoScreen.kt` | The video of a lesson: downloading, keeping and playing it |
| `Figure.kt`, `Figures.kt` | The pictures in lesson cards: their data and how they are drawn |
| `Theme.kt`, `Components.kt` | Colours, fonts and the shared cards, top bar and progress bar |
| `StartScreen.kt` | "How much Python do you know?" and the path that follows |
| `Account.kt`, `HomeScreens.kt` | Google login, the home screen and the list of lessons |
| `Quiz.kt` | One go at a quiz |
| `BugScreens.kt` | "Bug pakdo": the list of bugs and the screen to repair one |
| `OwnModel.kt`, `OwnProjects.kt`, `OwnModelScreen.kt` | "Apna model": drawings, the models that learn them, and their screens |
| `Notebook.kt`, `NotebookScreen.kt` | "Khaali notebook": the learner's own pages of Python, and their screens |
| `Interview.kt`, `Certificate.kt` | The mock interview, and the certificate of a finished track |
| `Rewards.kt`, `StreakAndBadges.kt` | Streak and badges: the rules, and how they look |
| `PythonRunner.kt` | Hidden WebView; serves only the runner and the downloaded files, never the internet |
| `CodeLab.kt` | One-time download: goes on by itself when a weak network breaks, resumes, checks SHA-256 |
| `LessonScreen.kt`, `HouseChart.kt`, `CodeCell.kt` | Screens |

## Before a release

`tools/check_all.sh` runs every lesson, bug and the small PyTorch in the app's Python (about half a minute). `tools/release.sh`
and `tools/play_build.sh` start with it and stop if anything fails. Once the app is on Play, run `tools/release.sh` with
`PLAY_PAGE=<its address>`: phones with the GitHub version then show how to move without losing progress.

## Two versions

| | `direct` (from GitHub) | `play` (from Google Play) |
|---|---|---|
| Login | Google login, if a client id is set | none |
| Updates | "Update check karo" (`Updater.kt`) | by Play |
| Python | downloaded once (40 MB) | inside the app (`fetchPython` in `app/build.gradle.kts`) |
| Lesson videos | downloaded one by one, played in the app | open in the browser |
| Internet permission | yes | **no** |
| Signed with | this Mac's debug key; must never change | an upload key, then Google's |

The differences are `BuildConfig.LOGIN`, `SELF_UPDATE`, `PYTHON_INSIDE` and `INTERNET`, and the folders `app/src/direct` and `app/src/play`.
`PlayVersionTest` keeps the promises made on Play.

    ./gradlew testDirectDebugUnitTest assembleDirectRelease
    ./gradlew testPlayDebugUnitTest bundlePlayRelease

`tools/play_build.sh` tests the Play version and builds the signed bundle to upload. The upload key stays outside the repo
(`~/keys/ml-lab`) and its password in the Mac's Keychain. If it is lost, Google can replace it: Play Console, App signing,
"Request upload key reset". The listing, pictures and form answers are in `store/`.

Font: Baloo 2, SIL Open Font License (`docs/Baloo2-OFL.txt`).
