# CS Roadmap

A minimal, strict black-and-white offline Android app in Kotlin, Jetpack Compose, Room, and Jetpack Glance that renders your personal Computer Science roadmap as a vertically scrollable flowchart widget on your home screen.

## Features

- **Strict Monochrome Theme (App + Widget)**:
  - Pure black background (`#000000`) and dark charcoal glass widget surface (`#111111` at 90% opacity).
  - Completed (`Done`) nodes: solid white fill (`#FFFFFF`) with black text (`#000000`).
  - Active (`In Progress`) nodes: dark fill (`#111111`) with a `2dp` white border (`#FFFFFF`) and white text.
  - Upcoming (`Todo`) nodes: dark fill (`#0A0A0A`) with a `1dp` muted gray border (`#444444`) and gray text (`#888888`).
  - Connectors and arrows: white (`#FFFFFF`) along completed/active paths, muted gray (`#444444`) along upcoming paths.
- **Scrollable Home-Screen Flowchart Widget (Jetpack Glance `LazyColumn`)**:
  - Each phase tier (`Phase node -> branching child nodes`, max 2 children per row) is rendered as a compact `RGB_565` Canvas-to-Bitmap strip with seamless top/bottom vertical connector stems meeting cleanly between rows.
  - Dynamic memory budgeting keeps the total widget bitmap payload lightweight for smooth scrolling and Binder/RemoteViews safety on OxygenOS.
  - Every status change, checkbox toggle, add/edit, reorder, or deletion in the app immediately calls `RoadmapWidget().updateAll(context)`.
- **Offline Room Storage & Edit Roadmap Mode**:
  - Pre-seeded offline with a 12-item CS roadmap grouped into logical phases (`Math`, `Core CS`, `Algorithms`, `Systems`, `Networking`, `Databases`, `Theory`, `Security`, `AI / ML`).
  - Dedicated **Edit Roadmap** mode (also launched directly from the widget's **Edit** button) with long-press drag handles, up/down reorder arrows, edit/delete actions with undo snackbar, and a **Pin Widget** shortcut.

## Project Structure

- `app/src/main/java/com/theluckynd/roadmap/data/` — Room entity, DAO, seeded database, `RoadmapSummary`, `RoadmapFlowchart` tier builder & bitmap memory budget, and `RoadmapRepository`.
- `app/src/main/java/com/theluckynd/roadmap/widget/` — `FlowchartBitmapRenderer` (`Canvas` -> `RGB_565` `Bitmap`), `RoadmapWidget` (Glance `LazyColumn`), `RoadmapWidgetReceiver`, and `RoadmapWidgetUpdater`.
- `app/src/main/java/com/theluckynd/roadmap/ui/` — Strict monochrome Material 3 theme, `RoadmapViewModel`, `RoadmapScreen`, and `AddEditMilestoneDialog`.
- `.github/workflows/android.yml` — GitHub Actions workflow building `app-debug.apk` on pushes to `main` and manual dispatch.

## Build & Install

Requires JDK 17+ and Android SDK 35:

```bash
./gradlew testDebugUnitTest assembleDebug
adb install -r app/build/outputs/apk/debug/app-debug.apk
```
