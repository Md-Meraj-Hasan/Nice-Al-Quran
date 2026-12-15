# ALRATV HTML library

This folder contains offline HTML reading content for Nice Al-Qur'an.

- Supported reading files: `.html` and `.htm`.
- Keep the folder name exactly `ALRATV` (uppercase).
- HTML files can be placed in subfolders; the app scans this folder recursively.
- Keep original filenames; the app displays each HTML filename in the library.
- Database files remain under `app/src/main/assets/quran-content/`.
- Every committed asset is packaged into the next APK by the Android CI build.

After adding or updating HTML/database files, commit the changes to `main` and wait for the **Android CI** workflow to finish.
