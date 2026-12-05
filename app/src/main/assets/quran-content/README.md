# Offline Qur'an content package — source manifest

This directory is the reserved location for the verified offline text package. **No Qur'an ayah text or translation payload is included yet.** The reader must remain clearly marked as unavailable until all three datasets and the Arabic source are imported and pass the validation gate below.

## Selected sources (checked 2026-12-05)

### Arabic — Uthmani only
- Source: Tanzil Project, Uthmani text, Version 1.1.
- Source page: https://tanzil.net/docs/download
- Licence: Creative Commons Attribution 3.0.
- Rule: copy verbatim only; changing the text is prohibited.
- Preserve the full Tanzil copyright/licence notice in the app and link to https://tanzil.net/.
- No IndoPak or Imla'ei edition is to be bundled.

### Hindi
- Source: QuranEnc.com.
- Translation: Hindi translation by Azizul Haq Omari (हिंदी अनुवाद - अज़ीज़ुल हक़ उमरी).
- Version: 1.1.5; source listing date: 2025-08-05.
- Language: hi.
- Official source listing: https://quranenc.com/hi/home
- Translation contents must remain unchanged. Attribute the translator/publisher and QuranEnc.com, retain transcript/footnote information, and display the version.

### Urdu
- Source: QuranEnc.com.
- Translation: Urdu translation by Muhammad Ibrahim Junagadhi (محمد ابراہیم جونگڑھی).
- Version: 1.1.3; source listing date: 2025-08-13.
- Language: ur.
- Official source listing: https://quranenc.com/ur/home
- Translation contents must remain unchanged. Attribute the translator/publisher and QuranEnc.com, retain transcript/footnote information, and display the version.

### English
- Source: QuranEnc.com.
- Translation: English Translation — Translation Pioneers Center (Rwwad Translation Center).
- Version: 1.0.21; source listing date: 2026-11-09.
- Language: en.
- Official source listing: https://quranenc.com/en/home
- Translation contents must remain unchanged. Attribute the publisher and QuranEnc.com, retain transcript/footnote information, and display the version.

## Required import and release checks

1. Acquire the official downloadable files directly from the sources above; record retrieval timestamp, original download URL, file size and SHA-256.
2. Keep the Arabic Uthmani text byte-for-byte unchanged and include the exact source copyright block.
3. Confirm 114 surahs and 6,236 ayat. Check each surah against the canonical ayah-count sequence.
4. For each translation, verify every (surah, ayah) key exists exactly once, with no gaps or duplicates. Do not edit translation strings or discard footnotes.
5. Keep source/publisher, translator, version, update date, licence/usage terms and transcript metadata in the shipped assets.
6. Package data into the APK (for example, a compressed SQLite asset); the reader must never fetch text or translations at runtime.
7. Test the reader in airplane mode and verify Surah-wise, Ayah-wise, Para-wise, translation hide/show, all three languages, and vertical-only scrolling.
8. Do not mark the content package complete or enable a fake/sample reader before all checks pass.

## Usage conditions
QuranEnc's terms require no modification/addition/deletion of translation content, clear publisher and QuranEnc attribution, version identification, retention of transcript information, reporting corrections to the source, keeping translations current, and no inappropriate advertising alongside the meanings. See https://quranenc.com/en/home/about/usage and https://quranenc.com/en/home/api.

Tanzil's Uthmani text terms require verbatim distribution, no text changes, clear attribution, a link to Tanzil, and preservation of the copyright/licence notice. See https://tanzil.net/docs/Text_License.
