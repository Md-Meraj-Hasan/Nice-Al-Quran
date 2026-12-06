# Qur'an content sources and licensing gate

This document records what may be bundled in Nice Al-Qur'an. The app's Arabic edition is Uthmani only. Do not ship a text edition until its exact source, version, redistribution permission, attribution and integrity have been checked.

## Arabic text: Tanzil Uthmani

- Source: Tanzil Project, https://tanzil.net/
- Official text licence: Creative Commons Attribution 3.0 as stated by Tanzil.
- Tanzil permits verbatim copying and distribution in applications. The text must not be changed.
- The original Tanzil copyright/licence notice must travel with every copy or substantial portion, the app must clearly identify Tanzil as the source, and it must link to https://tanzil.net/ so users can track updates.
- Official terms: https://tanzil.net/docs/Text_License
- Official download information: https://tanzil.net/docs/download

Implementation rule: preserve the source text byte-for-byte wherever possible. Do not normalize, rewrite, silently remove marks, or transform ayah text. Any indexing metadata must be stored separately from the original text.

## Translation candidates

### QuranEnc translations (Hindi, Urdu, English)

- Source: QuranEnc.com, https://quranenc.com/
- QuranEnc states that translations may be downloaded and republished subject to all of these conditions:
  1. Do not modify, add to, or delete content.
  2. Clearly identify the publisher and QuranEnc.com as the source.
  3. State the translation version.
  4. Keep transcript information inside the document.
  5. Notify QuranEnc of notes/corrections.
  6. Keep the translation updated to the latest version issued by the source.
  7. Do not display inappropriate advertisements alongside the meanings.
- Terms page: https://quranenc.com/en/home/about/usage
- API/download documentation: https://quranenc.com/en/home/api

The API may be used by a development-time import process only. The shipped reader must load translations from packaged local assets/database and must not call the API or require sync. Before import, record the exact translation key, translator/publisher, version, last-updated timestamp, source URL and transcript metadata. Verify all 6,236 ayah mappings and ensure the text is stored unchanged.

## Integrity checks required before release

- Exactly 114 Surahs and 6,236 ayahs for the complete Arabic edition.
- Per-Surah ayah counts must match the canonical sequence.
- Every translation must map one-to-one to the correct Surah/Ayah keys with no missing or duplicate entries.
- Preserve original text, diacritics, pause marks and footnotes as required by each publisher.
- Store source notices, attribution, edition/version, retrieval date and SHA-256 checksums with each dataset.
- Run automated offline tests proving the reader does not need network access for text or translations.

## Release decision

The Uthmani text and each Hindi, Urdu and English translation must pass source, licence, attribution, version and integrity checks before production release. The app must not claim the complete text package is ready until those checks pass.


## Additional Urdu translation: Fateh Muhammad Jalandhry

- Source: Tanzil Project translation repository, https://tanzil.net/trans/
- Build-time transport: AlQuran Cloud edition `ur.jalandhry`, https://api.alquran.cloud/v1/quran/ur.jalandhry
- The source edition is mapped to the app's existing Uthmani Arabic rows using the exact `surah.number + numberInSurah` key. The original translation string is stored unchanged.
- Tanzil translation terms: non-commercial use only. If used commercially, obtain permission from the translator or publisher. When more than three Tanzil translations are used in an application, link back to the Tanzil translations page. The app must keep a visible source credit and this link.
- Official terms and listing: https://tanzil.net/trans/ and https://tanzil.net/docs/faq

The import fails unless the edition returns exactly 6,236 unique ayat and every key matches the existing Arabic Quran dataset.


## Additional Urdu translation: Kanz-ul-Iman (Imam Ahmad Raza Khan)

- Source: Tanzil Project Urdu translation collection, https://tanzil.net/trans/ (Ahmed Raza Khan).
- Build-time transport candidate: AlQuran Cloud edition identifier `ur.ahmedraza`; the importer rejects the build unless the API edition is available and supplies all 6,236 correctly keyed ayat.
- The source text is stored unchanged and mapped to the existing Uthmani Arabic by exact Surah/Ayah numbers.
- Tanzil translation terms permit non-commercial use only; commercial use requires permission. Preserve the translator/source credit and link to the Tanzil translations page.


## Additional Urdu translation: Tafheem-ul-Quran (Abul Ala Maududi)

- Source: Tanzil Project Urdu translation collection, https://tanzil.net/trans/ (Abul A'ala Maududi).
- Build-time transport: AlQuran Cloud edition `ur.maududi`, https://api.alquran.cloud/v1/quran/ur.maududi.
- The original translation strings are stored unchanged and mapped to existing Uthmani Arabic using exact Surah/Ayah numbers; the build rejects missing, duplicate or mismatched ayat.
- Tanzil translation terms: non-commercial use only; do not modify the translation. Preserve the translator and Tanzil source credit and link to the Tanzil translations page.


## Additional Urdu translation: Ahmed Ali

- Source: Tanzil Project Urdu translation collection, https://tanzil.net/trans/ (Ahmed Ali).
- Build-time transport: AlQuran Cloud edition `ur.ahmedali`, https://api.alquran.cloud/v1/quran/ur.ahmedali.
- Preserve the original translation text unchanged and map it to the existing Uthmani Arabic by exact Surah/Ayah numbers. The build rejects an unavailable edition, missing/duplicate ayat or mismatched mappings.
- Tanzil translations are for non-commercial use only unless permission is obtained from the translator or publisher. Preserve translator/source credit and the Tanzil translations link.


## Additional Urdu translation: Tahir ul Qadri

- Source: Tanzil Project Urdu translation collection, https://tanzil.net/trans/ (Tahir ul Qadri).
- Build-time transport candidate: AlQuran Cloud edition identifier ur.qadri; the importer must confirm the edition is available and supplies all 6,236 correctly keyed ayat before it is included in a build.
- Preserve the original translation text unchanged and map it to the existing Uthmani Arabic by exact Surah/Ayah numbers. Tanzil translations are non-commercial only unless permission is obtained; retain translator/source credit and link to the Tanzil translations page.

## Additional Urdu translation: Syed Zeeshan Haider Jawadi
- Source: Tanzil Project Urdu translation collection, https://tanzil.net/trans/ (Allama Jawadi / Syed Zeeshan Haider Jawadi).
- Build-time transport: AlQuran Cloud edition `ur.jawadi`, https://api.alquran.cloud/v1/quran/ur.jawadi.
- Tanzil translations are for non-commercial use only unless permission is obtained from the translator or publisher. Preserve the original text, translator/source credit, and link to the Tanzil translations page.

## Additional Urdu translation: Muhammad Hussain Najafi
- Source: Tanzil Project Urdu translation collection, https://tanzil.net/trans/ (Muhammad Hussain Najafi).
- Build-time transport: AlQuran Cloud edition `ur.najafi`, https://api.alquran.cloud/v1/quran/ur.najafi.
- Tanzil translations are for non-commercial use only unless permission is obtained from the translator or publisher. Preserve the original text unchanged, translator/source credit, and link to the Tanzil translations page.


## Additional Urdu translation: Shaykh al-Hind Mahmud al-Hasan (Tafsir-e-Usmani)

- Source: Quranic Universal Library (QUL / Tarteel), resource 180: https://qul.tarteel.ai/resources/translation/shaykh-al-hind-mahmud-al-hasan-with-tafsir-e-usmani
- Build-time download: QUL `simple.json` export (nested Surah/Ayah arrays), version/update identifier `1715956066` (17 May 2024).
- The simple export contains plain translation text without footnotes. The app preserves each exported string unchanged and maps the nested arrays to the existing Uthmani Arabic using the canonical Surah/Ayah order.
- Use is non-commercial only under the verified QUL/Tarteel terms recorded by Rasikh; preserve the translator, QUL source credit and resource link, and do not modify the translation. Commercial use requires separate permission.
- Import validation requires 114 Surah arrays, the exact canonical ayah count for each Surah, 6,236 non-empty translation strings, and a one-to-one match to the existing Uthmani ayah keys.
