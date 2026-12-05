# Nice Al-Qur'an

An ad-free Android Qur'an reader designed around **offline-first reading**.

## Product requirements
- Complete Arabic Qur'an text bundled in the APK (Uthmani and IndoPak editions).
- Hindi, Urdu and English translations bundled in the APK.
- No ads, subscriptions, login, or mandatory network access for reading.
- Reading entry points: Surah-wise, Ayah-wise, and Para/Juz-wise.
- Translation show/hide, with language selection.
- Optional recitation downloads only; downloaded audio is played from local app storage.
- Ayah-level playback, Surah playback, repeat, bookmarks, last-read position, and dark mode.

## Important content-integrity gate
This initial commit contains the Android application foundation and UI shell, **not a complete Qur'an text or translations**. Do not publish a release APK until the complete Arabic text, both script editions, and all three translations have been imported from verified sources, their redistribution licences/attributions have been checked, and automated integrity checks pass. Never fabricate, paraphrase, or manually reconstruct Qur'anic text.

Reading content must be packaged as local assets/database. The reader must not require API calls, account login, periodic sync, or a network connection. Audio is separate and opt-in: only user-requested audio downloads are stored locally and playback must resolve to those local files.

## Build
Open this repository in Android Studio (recent stable version) and sync Gradle, or run:

```bash
gradle assembleDebug
```

The GitHub Actions workflow builds a debug APK on pushes and pull requests.

## Current implementation status
- [x] Android Gradle project foundation
- [x] Home screen and reading navigation shell
- [x] Surah / Ayah / Para reading mode selector
- [x] Uthmani / IndoPak script selector
- [x] Translation show/hide and Hindi / Urdu / English selector
- [x] CI debug APK build workflow
- [ ] Import and verify complete bundled Qur'an datasets
- [ ] Local audio download manager and local-file playback
- [ ] Bookmarks, last-read persistence, search, and full reader
- [ ] Release signing and device QA

## Content data format
Use versioned, provenance-tracked source files under `app/src/main/assets/quran/`. Keep Arabic text and translations in separate fields keyed by canonical Surah and Ayah numbers. Add source URL, edition name, licence, attribution, version/date, expected Surah/Ayah counts, and checksums in a manifest. The import must validate 114 Surahs and 6,236 Ayahs, plus each Surah's expected Ayah count, before packaging.
