# GalleryGo

**GalleryGo** is a multi-module Android and Wear OS application for discovering museums and art galleries, browsing exhibitions and events, exploring artworks, listening to background audio guides, and saving favorites for offline access.

The project pairs a **mobile app (`:app`)** built with Kotlin, XML ViewBinding, Navigation Component, Firebase, Room, Google Maps, and Media3 with a **Wear OS companion app (`:wear`)** built with Jetpack Compose for Wear OS and the Wearable Data Layer API.

---

## Table of Contents

- [Features](#features)
  - [Mobile App (`:app`)](#mobile-app-app)
  - [Wear OS Companion App (`:wear`)](#wear-os-companion-app-wear)
- [Architecture](#architecture)
- [Tech Stack](#tech-stack)
- [Project Structure](#project-structure)
- [Navigation Flow](#navigation-flow)
- [Wear OS Communication Protocol](#wear-os-communication-protocol)
- [Firestore Data Schema](#firestore-data-schema)
- [Getting Started](#getting-started)
  - [Prerequisites](#prerequisites)
  - [Configuration](#configuration)
  - [Running the Apps](#running-the-apps)
- [Permissions](#permissions)
- [Author](#author)
- [License](#license)

---

## Features

### Mobile App (`:app`)

- **Home Discovery** — Real-time horizontal carousel of featured venues from Cloud Firestore with quick links to Search, Map, and Events.
- **Interactive Map** — Google Maps integration displaying venue markers, live user location via Fused Location Provider, a custom zoom `SeekBar`, a recenter FAB, and a distance-sorted list of nearby venues (prioritizing Birmingham and London, then sorting by proximity).
- **Instant Client-Side Search** — Fast, case-insensitive filtering across cached Firestore venues (name, location, category, tags) and artworks (title, artist, venue name), with quick favorite toggling.
- **Venue Details** — Hero imagery, dynamic tag chips, and a tabbed view (`Overview`, `Artworks` 2-column grid, and `Visit Info` with address, opening hours, and contact details).
- **Artwork Details** — High-resolution artwork view (via Coil with crossfade transitions and custom OkHttp `User-Agent`), metadata, description, bookmark toggle, and direct launch to the audio guide.
- **Background Audio Guide** — Full-screen audio player backed by Media3 (`ExoPlayer` + `MediaSessionService` foreground service), track list, seek slider, skip controls, and continuous playback across fragments.
- **Events & Exhibitions** — Real-time listing of upcoming events filterable by category chips, linking directly to the host venue's detail screen.
- **Offline Saved Collection** — Bookmarked venues and artworks stored locally in Room (`gallerygo_database`) with tabbed filtering (`Venues` / `Artworks`) and two-way sync to Firestore when signed in.
- **Authentication & Profile** — Firebase Email/Password sign-up and login, 24-hour local session tracking via `SessionManager`, auto-generated 10-digit numeric gallery ID, and cloud-synced **Theme** (Light / Dark / System) and **Text Size** preferences.

### Wear OS Companion App (`:wear`)

- **4-Page Swipeable Interface** (`HorizontalPager` with `TimeText` and `HorizontalPageIndicator`):
  1. **Audio Guide Controller** — Displays current track title, circular progress indicator, elapsed time, and Play/Pause, Next, and Previous controls sent directly to the phone.
  2. **Artwork Details** — Scrollable `ScalingLazyColumn` displaying the artwork currently viewed on the phone (title, artist, description).
  3. **Venue Info** — Displays the currently viewed venue's name, opening hours, and distance.
  4. **Nearby Venues** — Scrollable list of up to 5 nearby venues synced from the mobile app.
- **Standalone Mode & Previews** — Configured with `com.google.android.wearable.standalone = true` and initialized with sample mock data for emulator testing and Compose previews.

---

## Architecture

The mobile module follows **MVVM (Model–View–ViewModel)** with a **Repository pattern** separating UI, state management, and data sources:

```text
UI (Fragments / Activities + ViewBinding)
        │
        ▼
ViewModels (LiveData + viewModelScope)
        │
        ▼
Repositories (Kotlin Flow / callbackFlow)
   ├── Cloud Firestore  (venues, artworks, events, tracks, users)
   ├── Firebase Auth    (email/password authentication)
   └── Room Database    (local offline saved items)

PlaybackService (Media3 MediaSessionService) ◄──► AudioGuideFragment (MediaController)
        │                                       ◄──► WearMessageListenerService (MessageClient)
        ▼
WearDataManager (DataClient) ─────────────────────► Wear OS MainActivity (OnDataChangedListener)
```

- **State & Persistence:** Firestore listeners emit real-time updates wrapped in `callbackFlow`. Room exposes reactive `Flow<List<SavedItemEntity>>` queries, combined with Firestore results in ViewModels such as `SearchViewModel`.
- **Cross-Device Sync:** Both `:app` and `:wear` share `applicationId = "com.example.gallerygo"` so the Wearable Data Layer API can exchange `DataItem` payloads and playback command messages seamlessly.

---

## Tech Stack

| Category | Libraries / Tools |
| --- | --- |
| **Language** | Kotlin `2.2.10` (Java 11 target) |
| **Build System** | AGP `9.2.1`, Gradle Version Catalog (`libs.versions.toml`), KSP `2.3.2` |
| **UI (Mobile)** | XML Layouts, ViewBinding, Material Components `1.12.0`, ConstraintLayout `2.2.0` |
| **UI (Wear OS)** | Jetpack Compose BoM `2024.04.01`, Wear Compose `1.3.1`, Material Icons Extended |
| **Navigation** | Jetpack Navigation `2.9.6` (Fragment, UI, Safe Args) |
| **Lifecycle** | ViewModel & LiveData `2.8.7` |
| **Backend & Auth** | Firebase BoM `33.7.0` (`firebase-auth-ktx`, `firebase-firestore-ktx`), Coroutines Play Services `1.9.0` |
| **Local Storage** | Room `2.8.4` (`room-runtime`, `room-ktx`, KSP compiler), `SharedPreferences` |
| **Audio Playback** | AndroidX Media3 `1.5.1` (`exoplayer`, `session`, `ui`) |
| **Maps & Location** | Google Maps SDK `20.0.0`, Play Services Location `21.3.0` |
| **Wearable Sync** | Play Services Wearable `18.1.0` |
| **Image Loading** | Coil `2.7.0`, OkHttp `4.12.0` |
| **Testing** | JUnit `4.13.2`, AndroidX JUnit `1.2.1`, Espresso `3.6.1` |

| Module | `namespace` | `applicationId` | `minSdk` | `targetSdk` | `compileSdk` |
| --- | --- | --- | --- | --- | --- |
| `:app` | `com.example.gallerygo` | `com.example.gallerygo` | `24` | `35` | `36.1` |
| `:wear` | `com.example.gallerygo.wear` | `com.example.gallerygo` | `26` | `35` | `36.1` |

---

## Project Structure

```text
GalleryGo/
├── app/                                      # Mobile Android application
│   ├── src/main/
│   │   ├── java/com/example/gallerygo/
│   │   │   ├── GalleryGoApplication.kt       # Firebase & custom Coil ImageLoader setup
│   │   │   ├── MainActivity.kt               # Single-activity host, bottom nav, theme & permissions
│   │   │   ├── audio/
│   │   │   │   └── PlaybackService.kt        # Media3 foreground service + Wear state sync
│   │   │   ├── data/
│   │   │   │   ├── local/                    # Room AppDatabase, SavedItemDao, SavedItemEntity
│   │   │   │   └── repository/               # Artwork, Event, Saved, Track & Venue repositories
│   │   │   ├── model/
│   │   │   │   └── Models.kt                 # Firestore data classes (Venue, Artwork, Event, Track)
│   │   │   ├── ui/
│   │   │   │   ├── adapter/                  # RecyclerView adapters
│   │   │   │   ├── artwork/                  # ArtworkDetailFragment & ViewModel
│   │   │   │   ├── audio/                    # AudioGuideFragment & ViewModel
│   │   │   │   ├── auth/                     # LoginFragment, SignupFragment & AuthViewModel
│   │   │   │   ├── events/                   # EventsFragment & ViewModel
│   │   │   │   ├── home/                     # HomeFragment & ViewModel
│   │   │   │   ├── map/                      # MapFragment & ViewModel
│   │   │   │   ├── profile/                  # ProfileFragment
│   │   │   │   ├── saved/                    # SavedFragment & ViewModel
│   │   │   │   ├── search/                   # SearchFragment & ViewModel
│   │   │   │   └── venue/                    # VenueDetailFragment & ViewModel
│   │   │   ├── util/
│   │   │   │   ├── SessionManager.kt         # 24h session timer & local theme/text preferences
│   │   │   │   └── StateViewHelper.kt        # Reusable empty/error state view helper
│   │   │   └── wear/
│   │   │       ├── WearDataManager.kt        # Sends DataItems to Wear OS
│   │   │       └── WearMessageListenerService.kt # Receives playback commands from Wear OS
│   │   ├── res/                              # Layouts, drawables, navigation graph, themes
│   │   └── AndroidManifest.xml
│   ├── build.gradle.kts
│   └── google-services.json.example          # Sanitized Firebase config template
├── wear/                                     # Wear OS companion application
│   ├── src/main/
│   │   ├── java/com/example/gallerygo/wear/
│   │   │   └── MainActivity.kt               # Compose UI, pager screens & DataClient listener
│   │   ├── res/values/strings.xml
│   │   └── AndroidManifest.xml
│   └── build.gradle.kts
├── gradle/libs.versions.toml                 # Centralized dependency & plugin versions
├── build.gradle.kts
└── settings.gradle.kts
```

---

## Navigation Flow

The mobile app uses a single-activity architecture (`MainActivity`) with a 5-tab `BottomNavigationView` defined in `app/src/main/res/navigation/nav_graph.xml`:

- **Bottom Tabs:** `Home` · `Map` · `Events` · `Saved` · `Profile`
- **Detail & Secondary Destinations:**
  - `Home` → `Search`, `Venue Detail`, `Map`, `Events`
  - `Events` → `Venue Detail`
  - `Search` → `Venue Detail`, `Artwork Detail`
  - `Saved` → `Venue Detail`, `Artwork Detail`
  - `Venue Detail` → `Artwork Detail` (via `venueId` Safe Arg)
  - `Artwork Detail` → `Audio Guide` (via `artworkId` Safe Arg)
  - `Profile` → `Login` → `Sign Up`

Re-selecting or switching to the `Home` or `Map` tab refreshes its live data.

---

## Wear OS Communication Protocol

Communication uses the **Google Play Services Wearable Data Layer API**:

### Phone → Watch (`DataClient`)

| Path | Payload Keys | Trigger |
| --- | --- | --- |
| `/audio_guide` | `title`, `currentTime`, `totalTime`, `isPlaying`, `progress`, `timestamp` | Every 2s while `PlaybackService` runs, plus on play/pause and track transitions |
| `/artwork_detail` | `title`, `artist`, `year`, `description`, `imageUrl`, `timestamp` | When an artwork is opened in `ArtworkDetailFragment` |
| `/venue_info` | `name`, `hours`, `distance`, `timestamp` | When a venue is opened in `VenueDetailFragment` |
| `/nearby_venues` | `venues` (`String[]` formatted as `"name\|distance"`), `timestamp` | When `MapFragment` loads nearby venues (top 5) |

### Watch → Phone (`MessageClient`)

| Path | Message Payload | Action |
| --- | --- | --- |
| `/playback_command` | `"toggle_play"` | Toggles play/pause on `PlaybackService` |
| `/playback_command` | `"next"` | Calls `seekToNext()` |
| `/playback_command` | `"previous"` | Calls `seekToPrevious()` |

---

## Firestore Data Schema

To populate the app with your own Firebase backend, create the following Cloud Firestore collections:

- **`venues`**
  - `id` *(String)*, `name` *(String)*, `location` *(String)*, `distance` *(String)*, `category` *(String)*, `imageUrl` *(String)*, `description` *(String)*, `tags` *(Array<String>)*, `isFeatured` *(Boolean)*
  - Optional: `address` *(String)*, `openingHours` *(String)*, `admissionPrice` *(String)*, `contact` *(String)*, `latitude` *(Number)*, `longitude` *(Number)*
- **`artworks`**
  - `id` *(String)*, `title` *(String)*, `artist` *(String)*, `year` *(String)*, `imageUrl` *(String)*, `description` *(String)*, `venueId` *(String)*, `venueName` *(String)*, `isFavorite` *(Boolean)*, `audioTrackId` *(String, optional)*
- **`tracks`** *(also supports sub-collection `artworks/{artworkId}/tracks`)*
  - `id` *(String)*, `number` *(Number)*, `title` *(String)*, `artist` *(String)*, `duration` *(String)*, `audioUrl` *(String)*, `isActive` *(Boolean)*, `artworkId` *(String, optional)*
- **`events`**
  - `id` *(String)*, `title` *(String)*, `venueName` *(String)*, `dateMonth` *(String)*, `dateDay` *(String)*, `timeRange` *(String)*, `category` *(String)*, `imageUrl` *(String, optional)*, `venueId` *(String, optional)*
- **`users/{uid}`** *(created/updated automatically by the app)*
  - `uid`, `name`, `email`, `numericId`, `createdAt`, `lastLogin`, `settings: { theme, textSize }`
  - Sub-collection: `users/{uid}/saved_items/{itemId}`

---

## Getting Started

### Prerequisites

- **Android Studio** (supporting AGP `9.2.1` and Android SDK API `36.1` with Build Tools `36.1.0` / `36.0.0`)
- **JDK 11+**
- A **Firebase project** with **Authentication (Email/Password)** and **Cloud Firestore** enabled
- A **Google Cloud API key** with **Maps SDK for Android** enabled
- *(Optional)* A **Wear OS emulator or physical watch** paired with the mobile device/emulator via Wear OS Companion / ADB port forwarding

### Configuration

1. **Clone the repository:**
   ```bash
   git clone https://github.com/<your-username>/GalleryGo.git
   cd GalleryGo
   ```
2. **Firebase Setup:**
   - Register an Android app with package name `com.example.gallerygo` in the Firebase Console.
   - Download `google-services.json` and place it at `app/google-services.json` (gitignored; see `app/google-services.json.example` for the expected format).
   - Enable **Email/Password** sign-in under **Authentication → Sign-in method**.
   - Create a **Cloud Firestore** database and populate it using the [Firestore Data Schema](#firestore-data-schema).
3. **Google Maps API Key:**
   - Add your Maps SDK for Android API key to your gitignored `local.properties` file in the project root:
     ```properties
     MAPS_API_KEY=your_google_maps_api_key_here
     ```
   - `app/build.gradle.kts` injects this value into `AndroidManifest.xml` via `manifestPlaceholders["MAPS_API_KEY"]` (with fallback to the `MAPS_API_KEY` environment variable for CI builds).

### Running the Apps

- **Mobile App (`:app`):**
  1. Open the project in Android Studio and let Gradle sync.
  2. Select the **`app`** run configuration and run it on a phone emulator or physical device (`API 24+`).
- **Wear OS App (`:wear`):**
  1. Start a Wear OS emulator (`API 26+`) or connect a physical watch.
  2. Select the **`wear`** run configuration and deploy it.
  3. Pair the phone and watch emulators (in Android Studio **Device Manager → Pair Wearable**) to enable live Data Layer sync and remote playback commands.

From the command line:

```bash
# Build both debug APKs
./gradlew :app:assembleDebug :wear:assembleDebug

# Run unit tests
./gradlew testDebugUnitTest
```

---

## Permissions

Declared in `app/src/main/AndroidManifest.xml`:

| Permission | Purpose |
| --- | --- |
| `INTERNET` | Fetching Firestore data, loading artwork/venue images, and streaming audio tracks |
| `ACCESS_FINE_LOCATION` / `ACCESS_COARSE_LOCATION` | Showing user location and sorting nearby venues on the map |
| `FOREGROUND_SERVICE` / `FOREGROUND_SERVICE_MEDIA_PLAYBACK` | Continuous background audio guide playback via `PlaybackService` |
| `POST_NOTIFICATIONS` | Displaying media playback notification controls (requested at runtime on Android 13+) |

---

## Author

**Abdulrazig Adam**

---

## License

This project is licensed under the [MIT License](LICENSE). Copyright © 2026 Abdulrazig Adam.
