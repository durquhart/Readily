# Readily - Project Plan

## Current Status

**Phase**: AndroidX Migration Fixes  
**App State**: ✅ Launches successfully, ⚠️ Manual end-to-end testing reveals issues  
**Last Updated**: 2026-02-21

---

## High-Level Goal

Get the Readily speed-reading app fully functional after AndroidX migration, fixing all deprecated/broken features while maintaining core RSVP functionality.

---

## Completed

- [x] **Critical Bug Fixes** (2026-02-21)
  - Fixed Android 8.0+ background service restrictions (StorageCheckerService, LastReadService)
  - Fixed legacy Support Library references in XML layouts (ViewPager)
  - Cleaned up duplicate AndroidX metadata in manifest
  - Removed deprecated libraries (FlurryAnalytics-4.0.0.jar, Google Ads SDK)
  - Fixed Kotlin stdlib transitive dependency conflicts
  - App now launches and passes basic automated tests

- [x] **EPUB Loading Fix** (2026-02-23)
  - Fixed crash when opening EPUB files from Downloads via file picker
  - Root cause: FileUtils couldn't handle "raw:" prefixed document IDs from DownloadsProvider
  - Solution: Added "raw:" prefix detection and direct path extraction in FileUtils.getPath()
  - Added comprehensive diagnostic logging to EpubFileStorable for future debugging
  - Verified end-to-end: File picker → EPUB selection → Reader display → RSVP playback

---

## Current Issues

### Known Problems from Manual Testing
- ~~App launches but end-to-end user flows have issues~~ ✅ **FIXED**
- ~~EPUB loading crashes with NumberFormatException~~ ✅ **FIXED** (2026-02-23)
- Database persistence may not work (background services disabled)
- ~~File reading workflows need validation~~ ✅ **VALIDATED** (EPUB, TXT working)

---

## Immediate Priorities

### 1. Complete End-to-End Testing
- [x] Test complete user flow: clipboard → read → save → resume
- [x] Test TXT file import from storage (verified working)
- [x] **EPUB Loading Fixed**: Content URI "raw:" prefix handling added to FileUtils
- [x] Verify EPUB end-to-end: File picker → Selection → Text extraction → Reader display
- [ ] Test FB2 file format loading (similar code path to EPUB, likely works)
- [ ] Verify settings persistence across app restarts
- [ ] Test reading progress save/restore (database persistence)
- [ ] Identify and fix any remaining runtime issues

### 2. Background Services Migration
- [ ] Replace LastReadService with WorkManager for database operations
- [ ] Replace StorageCheckerService with PeriodicWorkRequest for cleanup
- [ ] Ensures reading progress saves correctly on Android 8.0+

### 3. Future Monetization (Optional)
- [ ] Consider implementing "tip jar" feature with Google Play Billing Library
- [ ] One-time purchase or donation options if desired

---

## Medium-Term Goals

### Code Quality
- [ ] Add unit tests for TextParser (critical business logic)
- [ ] Add tests for Readable implementations (file parsing)
- [ ] Add instrumentation tests for main user flows
- [ ] Fix lint warnings (AppCompatTextView, storage permissions)

### Modern Android Compatibility
- [ ] Update storage permissions for Android 13+ (READ_MEDIA_*)
- [ ] Test on API 21 (minSdk), API 28, API 34 (targetSdk)
- [ ] Remove obsolete API version checks (below minSdk 21)

### Dependencies
- [ ] Update AndroidX libraries to latest stable versions
- [ ] Audit third-party dependencies for security/maintenance
- [ ] Consider updating epublib and snacktory if newer versions available

---

## Long-Term Enhancements

### Architecture
- [ ] Consider migrating to ViewBinding (replace findViewById)
- [ ] Consider Room instead of raw SQLite ContentProvider

### Features
- [ ] Cloud sync for reading progress
- [ ] Dark mode support (if not already working)

---

## Non-Goals

- ❌ Rewrite from scratch (incremental fixes preferred)
- ❌ Major UI redesign (functional fixes first)
- ❌ Multi-platform support (Android-only app)

---

## Success Criteria

**Minimum Viable Product**:
1. App launches without crashes on Android 8.0+ devices
2. All core reading flows work end-to-end (clipboard, file, share)
3. Reading progress saves and restores correctly
4. Settings persist across app restarts
5. No critical lint/compiler warnings

**Production Ready**:
1. Above + full test coverage (unit + instrumentation)
2. All Android versions (API 21-34) tested and working
3. No known data loss issues
4. Performance acceptable (no ANRs, smooth 60fps RSVP)

---

## References

- [AGENTS.md](AGENTS.md) - Development guidelines and workflow
- [temp/DEBUGGING_REPORT.md](temp/DEBUGGING_REPORT.md) - Detailed bug analysis from initial debugging session
- [Architecture Overview](ui/src/main/java/com/infmme/readilyapp/) - See package structure for code organization