# GalleryMVP - Toddler-Friendly Gallery App

A Kotlin Multiplatform gallery app designed specifically for toddlers to safely view photos and videos without accessing unwanted content or other apps.

## Features

- **Simple Folder Discovery**: 2-column grid showing folders with media
- **Asset Viewing**: Browse images and videos in full-screen
- **Parental Controls**: Math questions protect settings, folder hiding, and app exit
- **Video Controls**: Parent-set maximum volume, mute/unmute, play/pause
- **Shuffle**: In the parent settings, show folders in a random order without losing the saved order
- **Swipe Navigation**: Easy left/right swipe between media
- **Motion Photo Support**: View Google and Samsung motion photos
- **Offline**: No internet connection required
- **Lightweight**: Minimal resource usage

## Tech Stack

- **Kotlin Multiplatform**: Shared business logic for Android and iOS
- **Jetpack Compose**: Modern Android UI
- **ExoPlayer**: Video playback (to be integrated)
- **Coil**: Image loading
- **DataStore**: Settings persistence
- **MediaStore API**: Media scanning on Android

## Project Structure

```
GalleryMVP/
├── shared/              # Shared Kotlin code
│   ├── commonMain/      # Common business logic
│   ├── androidMain/     # Android-specific code
│   └── iosMain/         # iOS-specific code (future)
├── androidApp/          # Android application
└── iosApp/              # iOS application (future)
```

## Setup

### Prerequisites

- Android Studio Hedgehog or later
- JDK 11 or later
- Android SDK with API 29+

### Build and Run

1. Open project in Android Studio
2. Sync Gradle files
3. Run on Android device or emulator (API 29+)

```bash
./gradlew :androidApp:assembleDebug
```

## Current Status

✅ Project structure created
✅ Shared module with domain models and ViewModels
✅ Android data layer (MediaStore, DataStore)
✅ UI screens (Discovery, AssetList, Display)
✅ Navigation setup
✅ Permission handling
✅ Math question parental lock
✅ **ExoPlayer video playback integration**
✅ **Video timeline scrubber and controls**
✅ **Custom volume control**
✅ **Motion photo support (Google & Samsung)**
✅ **Video autoplay in asset list**

⚠️ **To Complete**:
- Settings menu UI (volume slider, folder hide/unhide)
- Orientation lock implementation
- Auto-hide controls in display screen
- Haptic feedback refinement
- iOS implementation

## Development Roadmap

### Phase 1: Android Core (Current)
- ✅ Project setup
- ⚠️ Complete video playback
- ⚠️ Complete motion photo support
- ⚠️ Complete settings UI

### Phase 2: Android Polish
- Testing with real media
- Performance optimization
- Bug fixes

### Phase 3: iOS Implementation
- iOS app module
- SwiftUI screens
- PhotoKit integration
- AVPlayer integration

## Requirements

- **Min SDK**: Android 10 (API 29)
- **Target SDK**: Android 14 (API 34)
- **Permissions**: READ_MEDIA_IMAGES, READ_MEDIA_VIDEO

## License

Private project for personal use.

## Notes

This is an MVP (Minimum Viable Product) focused on core functionality. The app prioritizes safety and simplicity for toddler use over advanced features.
