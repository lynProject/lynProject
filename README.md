# Music Practice & Setlist Companion

An Android app for musicians that keeps their repertoire, setlists and practice log in one place.
Built in Kotlin with Jetpack Compose for the Android Development final project (Topic 6).

| Dark mode | Light mode |
|---|---|
| ![Dark mode](docs/screenshots/dark-mode.jpg) | ![Light mode](docs/screenshots/light-mode.jpg) |

---

## 1. Project idea and intended users

**Users:** musicians — students, hobby players and gigging performers — who learn songs, practise them
and prepare sets for performances.

**Problem:** practice notes, song ideas and setlists usually live in separate notebooks, chat
messages and spreadsheets. It is hard to see which songs are ready to perform, how much each one has
been practised, and what order to play them in.

**Idea:** one app where the musician:

1. keeps a **repertoire** of songs with key, difficulty (1–5) and status
   (*Learning → Practicing → Performance ready*);
2. **finds songs online** and adds them in one tap;
3. builds **setlists** from the repertoire and puts them in order;
4. **logs practice sessions** per song and gets a **daily reminder** to practise.

---

## 2. Team members and contribution summary

| Member | GitHub | Main contributions |
|---|---|---|
| **Lyn Jeradeh** | `lynProject` | Project setup and shared foundation (Room database, navigation, dependency setup in `LynApplication`). **Repertoire**: song list with status filter and search, add/edit form, delete with confirmation. **Online song search**: Retrofit client for the iTunes Search API, the five search states, adding a result with a chosen status, Room migration 2→3 (`artist` column), 5 unit tests. **Final UI**: Midnight Lavender design, shared components, typography and contrast, light/dark mode with a saved choice. **Reminder time setting** (added on top of Rym's reminder): time picker, saved time, rescheduling at the new time, 1 unit test. |
| **Rym Jeradeh** | `rym43` | **Setlists**: `setlists` and `setlist_songs` tables (many-to-many with a position), create/delete setlists, add songs from the repertoire, reorder with up/down arrows saved immediately. **Practice log + daily reminder**: `practice_sessions` table with Room migration 3→4, logging sessions with validation (1–600 minutes), per-song totals, WorkManager daily reminder that only notifies if nothing was practised that day, runtime notification permission, 6 unit tests. |

**Git workflow:** every feature was developed on its own short-lived branch
(`feature/lyn-repertoire`, `feature/rym-setlist`, `feature/lyn-song-search`,
`feature/rym-practice-reminders`, `feature/ui-redesign`) in small, focused commits, and merged into
`master` through a pull request reviewed by the other team member. The commit history shows who
wrote each part.

---

## 3. Main features implemented

**Repertoire** (Lyn)
- List of songs with title, artist, key, a difficulty indicator and a coloured status chip.
- Filter by status and search by title or artist.
- Add / edit form with validation (title is required), five-step difficulty selector and three
  status options; delete with a confirmation dialog.

**Online song search** (Lyn)
- Searches Apple's music catalogue through the public **iTunes Search API**.
- Clear screen states: idle, loading, results, no results, and error with **Try again**
  (no internet and server errors are told apart).
- **Add** asks for the song's status, saves it in the repertoire and changes to **Added**, so the
  same song cannot be added twice.
- End-to-end flow: **Compose UI → ViewModel → repository → Retrofit API and Room → visible result**.

**Setlists** (Rym)
- Create and delete setlists; add songs from the repertoire.
- Numbered order with **move up / move down** buttons; every move is saved to Room immediately,
  so the order survives closing the app.

**Practice log and daily reminder** (Rym)
- Log a session per song (minutes + optional notes); invalid minutes are rejected with a message.
- Practice dashboard: total time, number of sessions, songs practised, and time per song.
- **Daily reminder** with **WorkManager**: runs at a time the user picks (default 18:00), even when
  the app is closed, and only notifies on days with no practice logged.
- Asks for the **notification permission** (Android 13+) at the moment it is needed, with a
  shortcut to Settings if it was refused. *Preview reminder now* shows the notification immediately.

**Appearance**
- Light and dark themes (**System / Light / Dark**), saved across restarts; switching does not reset
  the screen or lose typed text.

**In numbers:** 7 screens · 3 bottom-navigation tabs · 4 database tables (version 4, 2 migrations) ·
1 REST API · 1 background capability with a runtime permission · 12 unit tests.

---

## 4. Technologies and Android concepts used

| Concept | How it is used |
|---|---|
| **Kotlin + Jetpack Compose (Material 3)** | All UI. Screens are split into a stateful part (gets the ViewModel) and a stateless part (state hoisting), with shared components in `ui/components`. Custom light and dark colour schemes in `ui/theme`. |
| **Navigation Compose** | Seven screens, three bottom tabs, IDs passed as route arguments (e.g. `setlist_detail/{setlistId}`). |
| **ViewModel / MVVM** | One ViewModel per screen, exposing a `StateFlow` UI state; screens collect it with `collectAsStateWithLifecycle`. |
| **Coroutines and Flow** | Room queries return `Flow`, combined in ViewModels with `combine` and `stateIn`; network calls are `suspend` functions; a new search cancels the previous one. |
| **Room** | Entities, DAOs with custom SQL (JOIN, GROUP BY, COUNT, SUM), foreign keys with cascade delete, `@Transaction`, and two hand-written migrations that keep the user's data. |
| **Retrofit + Gson** | Calls the iTunes Search API; errors are mapped to clear messages (no connection / server error). |
| **WorkManager** | Unique periodic work for the daily reminder (`ExistingPeriodicWorkPolicy.UPDATE`, so a new time replaces the old schedule) and one-time work for the preview. |
| **Notifications + runtime permission** | Notification channel, `POST_NOTIFICATIONS` requested with the Activity Result API. |
| **SharedPreferences** | Stores the two settings (theme choice, reminder time). |
| **Unit tests (JUnit 4)** | Search result mapping with a fake API; reminder timing and minutes validation. |

### Architecture

```mermaid
flowchart LR
    UI["Compose screens<br/>(display state, send events)"] -- events --> VM["ViewModels<br/>(StateFlow UI state)"]
    VM -- state --> UI
    VM --> R["Repositories"]
    R --> DB[("Room database<br/>songs · setlists · setlist_songs · practice_sessions")]
    R --> API["Retrofit<br/>iTunes Search API"]
    VM --> WM["WorkManager<br/>daily reminder"]
    WM --> N["Notification"]
```

Data flows in one direction: the user acts → the ViewModel calls a repository → Room or the API
returns data as a `Flow` or a `suspend` result → the `StateFlow` updates → Compose redraws the screen.
Shared objects (database, repositories, API client, scheduler, settings) are created once in
`LynApplication` and passed to ViewModels by their factories.

**Project structure**

```
app/src/main/java/com/example/lynproject/
├── data/            Room entities, DAOs, database, migrations, repositories, settings
│   └── remote/      Retrofit interface and API response classes
├── reminder/        WorkManager worker, scheduler, notification, reminder time
├── ui/
│   ├── components/  shared Compose components (cards, chips, buttons, states…)
│   ├── navigation/  routes, NavHost and bottom bar
│   ├── repertoire/  Repertoire list + add/edit (Lyn)
│   ├── search/      online song search (Lyn)
│   ├── setlist/     setlists + setlist detail (Rym)
│   ├── practice/    practice dashboard + practice log (Rym)
│   ├── settings/    theme ViewModel
│   └── theme/       colours, typography, shapes
├── LynApplication.kt
└── MainActivity.kt
```

---

## 5. Setup and run instructions

**Requirements**
- A recent **Android Studio** that supports Android Gradle Plugin 9.4 (it includes the JDK).
- An emulator or phone with **Android 8.0 (API 26) or newer**. Tested on the
  *Medium Phone* emulator with Android 15 (API 35).
- An internet connection for the online song search.

**Run the app**
1. Clone the repository:
   ```bash
   git clone https://github.com/lynProject/lynProject.git
   ```
2. In Android Studio choose **File → Open** and select the `lynProject` folder.
3. Wait for the Gradle sync to finish.
4. Select the `app` run configuration and a device, then click **Run ▶**.
5. When you turn on the daily reminder, allow notifications.

**Install the APK instead** (no Android Studio needed)
- Download `app-debug.apk` from the repository's **Releases**, copy it to the phone, open it and allow
  installing from this source. On an emulator, drag the file onto the emulator window.

**Run the unit tests**
```bash
./gradlew testDebugUnitTest
```
or right-click `app/src/test` in Android Studio → **Run 'Tests in …'**.
Results: `app/build/reports/tests/testDebugUnitTest/index.html`.

---

## 6. Known limitations and future improvements

**Known limitations**
- **No audio and no streaming**, by design: the project brief excludes music streaming, so the app
  only stores song information.
- **No album artwork:** search results show a placeholder tile to avoid an extra image library.
- The online search needs an internet connection, and the iTunes Search API allows roughly
  20 requests per minute.
- All data is stored **only on the device**: no account, backup or sync between devices.
- **One daily reminder** for all songs; no per-song or weekly schedules.
- Setlists are reordered with **arrow buttons**, not drag and drop.
- The musical key is free text, not chosen from a list.
- Tests cover the data and reminder logic (unit tests); there are no automated UI tests yet.
- The interface is in English only.

**Future improvements**
- Drag-and-drop reordering and sharing or exporting a setlist (PDF or text).
- Practice statistics over time (weekly chart, practice streaks, goals per song).
- More reminder options: several times, chosen days, or a reminder per song.
- Optional cloud backup and sync between devices.
- Album artwork in search results, and a key picker in the song form.
- Compose UI tests for the main flows, and translations.
