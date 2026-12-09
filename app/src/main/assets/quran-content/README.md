# Offline Qur'an content package — source manifest

**Status: automated import and integrity checks are now part of the APK build.** The resulting SQLite asset is generated in CI from the official QuranEnc API. The Android app reads only this packaged database; it does not call QuranEnc at runtime.

## Arabic text — Uthmani Hafs
- Source: QuranEnc.com official Surah translation API, `arabic_text` field, cross-checked across all three selected translation feeds.
- QuranEnc API documentation describes its recommended Uthmanic Hafs text package as `Hafs_20.zip`, matching the Uthmanic Hafs v20 font from the King Fahd Glorious Quran Printing Complex (KFGQPC), with a 6,236-row `Quran_text.csv`.
- API documentation: https://quranenc.com/en/home/api
- The importer preserves each Arabic string unchanged and rejects differences between language feeds.
- Visible attribution in the app should identify QuranEnc.com and the King Fahd Glorious Quran Printing Complex (KFGQPC).
- Do not bundle IndoPak or Imla'ei script.
- Tanzil remains an alternative Uthmani source with explicit verbatim-copy terms at https://tanzil.net/docs/Text_License; it is not the active Arabic input in the current importer.

## Translation editions — QuranEnc.com
The importer pins the exact official editions and fails the build if a source version changes without deliberate review.

| Language | Official edition | Version / listing date | Translation key |
|---|---|---|---|
| Hindi | Hindi Translation — Azizul Haq Al-Omari | 1.1.5 / 2025-08-05 | hindi_omari |
| Urdu | Urdu Translation — Muhammad Junagarhi (Muhammad Ibrahim Junagarhi) | 1.1.3 / 2025-08-13 | urdu_junagarhi |
| English | English Translation — Rowwad Translation Center | 1.0.21 / 2026-11-09 | english_rwwad |

Official listings:
- Hindi: https://quranenc.com/en/browse/hindi_omari
- Urdu: https://quranenc.com/en/browse/urdu_junagarhi
- English: https://quranenc.com/en/browse/english_rwwad
- Current index: https://quranenc.com/en/home/index
- API/download specification: https://quranenc.com/en/home/api

## QuranEnc republishing conditions
- No modification, addition, or deletion of translation content.
- Clearly identify translator/publisher and QuranEnc.com as source.
- State the translation version.
- Retain transcript/footnote information included in the source.
- Notify QuranEnc of notes/corrections.
- Keep translations updated to the latest issued version.
- No inappropriate advertising alongside meanings.
Terms: https://quranenc.com/en/home/about/usage

## Build-time import and validation
`scripts/build_offline_quran_content.py` runs in GitHub Actions before Gradle assembles the APK. It fetches the pinned editions by Surah, stores the Arabic Uthmani text, translation strings and footnotes unchanged in `quran-content.sqlite`, and records source/version metadata.

The import fails the build unless:
1. Exactly 114 Surahs and 6,236 ayat are returned for each language.
2. Every Surah has its canonical ayah count, with no missing or duplicate (Surah, Ayah) keys.
3. Arabic text matches across the Hindi, Urdu and English API feeds for every ayah.
4. Each pinned translation key and version matches the official language listing.
5. SQLite integrity check passes and each language has exactly 6,236 rows.

The resulting database is bundled in the APK under `assets/quran-content/`. No Quran text or translation request is made by the installed app. Recitation audio remains a separate, user-initiated local download and is not included in this database.

## Remaining release checks
- Verify the Arabic source's exact redistribution notice and retain all required KFGQPC/QuranEnc attribution in the visible app credits.
- Run the packaged APK in airplane mode and test Surah-wise, Ayah-wise, Para-wise, Hindi/Urdu/English, translation hide/show and vertical-only scrolling.
- Do not mark the content release complete until the CI import passes and the installed APK is tested offline.


## Additional Urdu edition — Tanzil

| Language | Edition | Source key | App database key |
|---|---|---|---|
| Urdu | Fateh Muhammad Jalandhry | AlQuran Cloud `ur.jalandhry` (Tanzil source) | `ur_jalandhry` |

- Source listing and terms: https://tanzil.net/trans/
- Tanzil terms: non-commercial use only; do not modify the translation. Include the translator/source credit and a link to the Tanzil translations page.
- Importer validates exactly 6,236 unique `(Surah, Ayah)` keys and matches each translation to the existing Uthmani Arabic row.


## Additional Urdu edition — Kanz-ul-Iman

| Language | Edition | Source key | App database key |
|---|---|---|---|
| Urdu | Kanz-ul-Iman — Imam Ahmad Raza Khan | AlQuran Cloud `ur.ahmedraza` (Tanzil source) | `ur_ahmedraza` |

- Source listing and terms: https://tanzil.net/trans/
- Tanzil terms: non-commercial use only; preserve original translation text, translator credit and link to Tanzil translations.
- CI import validates exactly 6,236 ayat, all 114 Surah counts, unique keys and one-to-one mapping to the existing Uthmani Arabic.


## Additional Urdu edition — Tafheem-ul-Quran

| Language | Edition | Source key | App database key |
|---|---|---|---|
| Urdu | Tafheem-ul-Quran — Abul A'ala Maududi | AlQuran Cloud `ur.maududi` (Tanzil source) | `ur_maududi` |

- Source listing and terms: https://tanzil.net/trans/
- Tanzil terms: non-commercial use only; preserve the original translation unchanged and show translator/source credit with a link to Tanzil translations.
- CI import validates all 6,236 ayat and exact Surah/Ayah mapping against the existing Uthmani Arabic.


## Additional Urdu edition — Ahmed Ali

| Language | Edition | Source key | App database key |
|---|---|---|---|
| Urdu | Ahmed Ali | AlQuran Cloud `ur.ahmedali` (Tanzil source) | `ur_ahmedali` |

- Source listing and terms: https://tanzil.net/trans/
- Preserve the original translation unchanged and show translator/source attribution with a link to Tanzil translations.
- CI import validates all 6,236 ayat and exact Surah/Ayah mapping against the existing Uthmani Arabic.


## Additional Hindi-script edition — AlraTV Quran-e-Maknoon

| Language | Edition | App database key | Coverage |
|---|---|---|---|
| Hindi (Devanagari script) | AlraTV — Quran-e-Maknoon | `hi_alratv` | 91 source entries across 51 Surahs; 89 unique ayah keys after safe duplicate handling |

- Only the user-provided SQLite database (`quran_e_maknoon_urdu.db`) and SQL dump (`quran_e_maknoon_urdu.sql`) under `app/src/main/assets/quran-content/alratv/` are used.
- The SQLite database is the canonical import source. The build validates its integrity and requires the SQL dump to recreate the exact same schema and all records.
- No CSV file is read, imported, validated, or required by the build.
- The source's 12 combined-ayah references are retained in row footnotes and shown at the first ayah of each combined reference; translation text is not split or rewritten.
- The identical duplicate for 87:14 is deduplicated. The two different 33:33 source entries are both retained in source order in one displayed translation entry, with a note explaining the merge.
- This is Hindi in Devanagari script, not Urdu in Arabic script.
- Attribution identifies AlraTV and the Quran-e-Maknoon dataset. Confirm redistribution permission and any required credit with the source owner before public release; no licence statement was included in the supplied files.
