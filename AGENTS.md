# Project Guidelines

## Overview

Readily is an Android speed-reading application using RSVP (Rapid Serial Visual Presentation) technology. Users can read at speeds up to 1200 WPM by displaying one word at a time with optimized emphasis positioning.

**Project Plan**: See [PLAN.md](PLAN.md) for high-level goals, current status, and roadmap.

## Code Style

- **Language**: Java 17 (not Kotlin)
- **Formatting**: Standard Java conventions with tab indentation
- **Naming**: 
  - Activities end with `Activity` (e.g., [MainActivity.java](ui/src/main/java/com/infmme/readilyapp/MainActivity.java))
  - Fragments end with `Fragment` (e.g., [FileListFragment.java](ui/src/main/java/com/infmme/readilyapp/FileListFragment.java))
  - Services end with `Service` (e.g., [LastReadService.java](ui/src/main/java/com/infmme/readilyapp/service/LastReadService.java))
- **Package Structure**: Organized by feature/layer (essential, readable, service, util, database, settings)
- **Legacy Migration**: Project is migrating from old Android Support Library to AndroidX - use AndroidX imports for all new code

## Architecture

**Fragment-Based UI Pattern**:
- Main screens are Fragments ([FileListFragment](ui/src/main/java/com/infmme/readilyapp/FileListFragment.java), [ReaderFragment](ui/src/main/java/com/infmme/readilyapp/ReaderFragment.java))
- Activities ([MainActivity](ui/src/main/java/com/infmme/readilyapp/MainActivity.java), [ReceiverActivity](ui/src/main/java/com/infmme/readilyapp/ReceiverActivity.java)) host fragments and extend [BaseActivity](ui/src/main/java/com/infmme/readilyapp/util/BaseActivity.java)

**Data Abstraction Layer** (`readable/` package):
- Abstract base class [Readable](ui/src/main/java/com/infmme/readilyapp/readable/Readable.java) with type constants (TYPE_RAW, TYPE_CLIPBOARD, TYPE_FILE, etc.)
- Implementations: `ClipboardReadable`, `TxtFileStorable`, `EpubFileStorable`, `FB2FileStorable`, `NetStorable`
- `Storable` interface for file-based sources
- Each Readable handles source-specific text extraction and parsing

**Core Text Processing** ([TextParser](ui/src/main/java/com/infmme/readilyapp/essential/TextParser.java)):
- Normalizes text (fixes punctuation, splits long words)
- Calculates emphasis position (red letter) using language-specific character priority maps
- Sets delays for punctuation, digits, and long words
- Supports English, Russian, Ukrainian with character-priority tables

**Data Persistence**:
- SQLite database via ContentProvider ([LastReadContentProvider](ui/src/main/java/com/infmme/readilyapp/database/LastReadContentProvider.java))
- CursorLoader pattern for async data loading in fragments
- SharedPreferences for user settings via [SettingsBundle](ui/src/main/java/com/infmme/readilyapp/settings/SettingsBundle.java)

## Build and Test

```bash
# Build debug APK
./gradlew assembleDebug

# Build release APK
./gradlew assembleRelease

# Install on connected device
./gradlew installDebug

# Run all tests (when test suite exists)
./gradlew test
./gradlew connectedAndroidTest  # Requires connected device

# Run lint checks (allows build with errors, see ui/build.gradle)
./gradlew lint
```

**Build Configuration**:
- Multi-module Gradle setup: root project + `ui` module + `aFileChooser` library module
- Target SDK 34, Min SDK 21, Java 17
- **Current Status**: No test suite exists yet - when tests are added, always run full suite after changes

## Agent Workflow

**Testing Protocol**:
1. After making code changes, **always run the full test suite** before proposing commits
2. Current commands (when tests exist):
   ```bash
   ./gradlew test            # Unit tests
   ./gradlew lint            # Static analysis
   ./gradlew assembleDebug   # Verify build succeeds
   ```
3. If tests don't exist yet, verify the build compiles and passes lint
4. For UI changes, consider manual testing on device via ADB

**Commit Protocol**:
1. After completing a **non-trivial task or work session**, propose a commit
2. Before committing:
   - Run full test suite (or build + lint if no tests)
   - Check for compilation errors: `./gradlew build`
   - Ensure PLAN.md, README.md and any other documentation is up to date
   - Consider any revisions to AGENTS.md that may have avoided any corrections you recieved
   - Review changed files: `git status` and `git diff`
3. Commit message format:
   - First line: Brief summary (50 chars max)
   - Blank line
   - Bullet points detailing changes
   - Use `WIP:` prefix if work is incomplete but needs to be saved
4. Simple changes (typos, docs, comments) can be committed without full test runs

## ADB Debugging (Containerized Environment)

**Connection Setup** (required in dev container):
```bash
export ANDROID_ADB_SERVER_ADDRESS=host.docker.internal
export ANDROID_ADB_SERVER_PORT=5037
```

**Device Discovery**:
```bash
# List connected devices
adb devices -l

# Always target specific device when multiple are connected
adb -s <SERIAL> <command>
```

**App Installation**:
```bash
# Install debug APK (replaces existing, grants permissions)
adb install -r -g ./ui/build/outputs/apk/debug/ui-debug.apk

# Uninstall app
adb uninstall com.infmme.readilyapp
```

**Logs and Debugging**:
```bash
# Stream live logs
adb logcat

# Dump all logs to file
adb logcat -d > logcat.txt

# Filter by priority (W=warning, E=error)
adb logcat "*:W"

# Filter by app tag
adb logcat "Readily:D *:S"

# Include timestamps
adb logcat -v time

# Capture crash logs
adb logcat -b main,system,crash -d > crash.txt
```

**Screenshots and Recording**:
```bash
# Capture screenshot (CORRECT method - exec-out can produce corrupted images)
adb shell screencap -p /sdcard/screenshot.png
adb pull /sdcard/screenshot.png ./screenshot.png

# Alternative one-liner (but slower)
adb shell screencap -p /sdcard/temp.png && adb pull /sdcard/temp.png screenshot.png

# AVOID: This method often produces black/corrupted screenshots
# adb exec-out screencap -p > screenshot.png  # DON'T USE

# Record screen video (Ctrl+C to stop, max ~3 min)
adb shell screenrecord /storage/emulated/0/Download/demo.mp4
adb pull /storage/emulated/0/Download/demo.mp4 .
```

**App Control**:
```bash
# Start main activity
adb shell am start -n com.infmme.readilyapp/.MainActivity

# Clear app data
adb shell pm clear com.infmme.readilyapp

# List installed packages
adb shell pm list packages | grep readily
```

**File Transfer**:
```bash
# Push files to device
adb push <local> /storage/emulated/0/Download/<remote>

# Pull files from device
adb pull /storage/emulated/0/Download/<remote> <local>
```

**Process Control**
Avoid `pkill` as it requires user approval. Instead, use `timeout` to automatically terminate long-running commands:

```bash
# Wrap commands that might hang or run too long
timeout -k 45s 15s adb logcat > logfile.txt

# Syntax: timeout -k KILL_TIME TERM_TIME COMMAND
# TERM_TIME: Send SIGTERM after this duration
# KILL_TIME: Force SIGKILL if process still running
# Extend durations based on expected command runtime

**Storage Paths**:
- Use `/storage/emulated/0/Download/` for reliable access to user-accessible storage
- `/sdcard/` may be a symlink or may not exist on all devices
- `/storage/emulated/0/` is the primary shared/external storage on modern Android

**Troubleshooting**:
- If no devices appear, ensure host ADB server is running: `adb -a nodaemon server start` (on host)
- Always use environment variables for host connection in containers
- Use `-s <SERIAL>` when multiple devices are connected
- Check device authorization on device screen if "unauthorized" appears
- For storage access errors, verify path with `adb shell ls -la /storage/emulated/0/`

## Project Conventions

**File Organization**:
- `temp/` folder - Temporary debugging artifacts (screenshots, logs, APKs for testing)
- This folder is gitignored and safe for agent-generated files
- Use `temp/` for: logcat dumps, screenshots, screen recordings, test APKs, debugging reports
- Clean up periodically to avoid clutter

**Intent Extras & Constants**:
- All constants defined in [Constants.java](ui/src/main/java/com/infmme/readilyapp/Constants.java)
- Use `Constants.Preferences.*` for SharedPreferences keys
- Use `Constants.*` for Intent extras and other app-wide constants

**Resource Management**:
- Custom views like [ReaderTextView](ui/src/main/java/com/infmme/readilyapp/ReaderTextView.java) handle their own drawing/measurement
- findViewById pattern used (not ViewBinding) - views found in onCreate/onCreateView

**Fragment Communication**:
- Interfaces defined in Fragments for activity callbacks (e.g., `ReaderFragment.ReaderListener`)
- Activities implement listener interfaces to handle fragment events

**Background Work**:
- Long-running operations use Services ([StorageCheckerService](ui/src/main/java/com/infmme/readilyapp/service/StorageCheckerService.java))
- Database operations use AsyncTask or CursorLoader patterns

## Integration Points

**External Libraries**:
- `aFileChooser` - file selection (included as module in [aFileChooser/](aFileChooser/))
- `jsoup` - HTML parsing for web content
- `epublib` - EPUB file reading
- `juniversalchardet` - character encoding detection
- `daimajia/AndroidViewAnimations` - UI animations

**File Format Support**:
- `.txt` files via [TxtFileStorable](ui/src/main/java/com/infmme/readilyapp/readable/TxtFileStorable.java)
- `.epub` files via [EpubFileStorable](ui/src/main/java/com/infmme/readilyapp/readable/EpubFileStorable.java)
- `.fb2` files via [FB2FileStorable](ui/src/main/java/com/infmme/readilyapp/readable/FB2FileStorable.java)
- Web URLs via [NetStorable](ui/src/main/java/com/infmme/readilyapp/readable/NetStorable.java) (uses jsoup)

**Android System Integrations**:
- Share target for text sharing from other apps ([ReceiverActivity](ui/src/main/java/com/infmme/readilyapp/ReceiverActivity.java))
- Clipboard access for paste functionality
- File picker integration via aFileChooser
- Loader framework for async database queries

## Security

**No Authentication**: App is offline-first with local data only

**Sensitive Areas**:
- File access permissions required for reading user documents
- Network access for fetching web content (NetStorable)

**ProGuard**: Currently disabled in release builds (see [ui/build.gradle](ui/build.gradle))
