# CS Roadmap

A minimal offline-first Android app in Kotlin, Jetpack Compose, Room, and Jetpack Glance that keeps your personal Computer Science roadmap on your home screen as a resizable dark-glass widget.

## Features

- **Offline Room storage**: Stores milestones (`title`, `category`, `status`: Todo / In Progress / Done, and `orderIndex`) locally in SQLite via Room. Pre-seeded on first creation with a 12-item CS roadmap.
- **Interactive app UI**: Add milestones with category presets, check off milestones, tap status pills to cycle `Todo -> In Progress -> Done`, and filter by status.
- **Edit Roadmap mode**: Dedicated **Edit Roadmap** toggle (also reachable straight from the widget) with long-press drag handles, up/down reorder buttons, edit/delete actions with undo snackbar, and a **Pin Widget** shortcut.
- **Resizable Jetpack Glance widget**:
  - Semi-transparent dark glass rounded background with a tinted highlight card for the active topic.
  - Responsive layouts (`compact`, `medium`, `large`) supporting horizontal and vertical resizing (`minResizeWidth=140dp`, `minResizeHeight=90dp`).
  - Displays the current **In Progress** topic, the **next 2 upcoming** milestones, a progress bar, and an **Edit Roadmap** action.
  - Check-off buttons directly on the widget refresh both Room and every widget instance immediately.
- **Instant widget refresh**: Every checkbox toggle, status change, edit, reorder, or deletion in the app triggers `RoadmapWidget().updateAll(context)`.

## Project Structure

- `app/src/main/java/com/theluckynd/roadmap/data/` — Room entity, `RoadmapStatus`, DAO, seeded database, `RoadmapSummary` calculator, and `RoadmapRepository`.
- `app/src/main/java/com/theluckynd/roadmap/widget/` — `RoadmapWidget` (Jetpack Glance), `RoadmapWidgetReceiver`, `RoadmapWidgetUpdater`, and `ToggleMilestoneAction`.
- `app/src/main/java/com/theluckynd/roadmap/ui/` — Material 3 dark theme, `RoadmapViewModel`, `RoadmapScreen`, and `AddEditMilestoneDialog`.
- `app/src/main/res/` — Dark glass XML drawables, adaptive launcher icons, `roadmap_widget_info.xml`, and static widget picker preview.

## Build & Run

Requires JDK 17+ and Android SDK 35 (`ANDROID_HOME` or `local.properties` pointing to your SDK).

```bash
./gradlew testDebugUnitTest assembleDebug
```

Install the debug APK on a connected device or emulator:

```bash
adb install -r app/build/outputs/apk/debug/app-debug.apk
```

Then either tap **Edit Roadmap -> Pin Widget** inside the app, or long-press your home screen -> **Widgets** -> **CS Roadmap**, and drag the edges to resize.
