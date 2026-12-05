# Offline Qur'an content package — source manifest

**Status: source editions identified; payload files not yet imported.** This directory is reserved for the verified offline datasets. The app must not show placeholder/sample strings as Quran content.

## Arabic text — Uthmani only
- Preferred source: Tanzil Project, Uthmani edition, https://tanzil.net/
- Official download and licence: https://tanzil.net/docs/download and https://tanzil.net/docs/Text_License
- Licence: CC BY 3.0; verbatim copying/distribution is permitted, but the text must not be changed.
- Include the full Tanzil copyright/licence notice and a visible attribution/link to https://tanzil.net/.
- Do not bundle IndoPak or Imla'ei script.
- Import the official Tanzil Uthmani file only after obtaining it from its official download route and verifying the original checksum.

## Translation editions — QuranEnc.com
QuranEnc's current index lists these editions and provides downloadable SQLite/CSV/XML resources. Translation content may be republished only under QuranEnc's usage conditions below.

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

## Import and release gate
1. Download official datasets from the source; record original URL, retrieval time, file size and SHA-256.
2. Preserve source text/translation strings and footnotes exactly. Keep attribution/version metadata with each asset.
3. Confirm Arabic has exactly 114 surahs and 6,236 ayahs; compare per-surah counts against the canonical sequence.
4. Confirm every translation has exactly one row for each expected (surah, ayah) key, with no missing or duplicate keys.
5. Bundle datasets in the APK (e.g. compressed SQLite asset). No runtime network calls for Quran text or translations.
6. Run airplane-mode tests for Surah-wise, Ayah-wise, Para-wise, Hindi/Urdu/English, translation hide/show and vertical-only reading.
7. Do not mark the reader complete until every check passes.
