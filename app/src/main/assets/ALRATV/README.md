# All Documents — offline PDF and DOCX library

Upload PDF and DOCX files into this folder:

`app/src/main/assets/ALRATV/`

You may also create subfolders under `ALRATV`; the app scans this folder recursively.

Rules:
- Keep the folder name exactly `ALRATV` (uppercase).
- Supported extensions: `.pdf` and `.docx`.
- Keep the original filename. The app displays the exact filename, including its extension, in **All Documents**.
- Every file committed here is packaged into the next APK by the Android CI build.
- After uploading files, push/commit the changes to `main` and wait for the **Android CI** workflow to finish. Download the APK from its workflow artifact.
- Files open offline from the APK; no separate server upload is required.

Do not put files in `src/main/res`; use this assets folder.
