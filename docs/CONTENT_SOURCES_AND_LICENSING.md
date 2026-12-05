# Qur'an content sources and licensing gate

This document records what may be bundled in Nice Al-Qur'an. The app must not ship a text edition until its exact source, version, redistribution permission, attribution and integrity have been checked.

## Confirmed source terms

### Tanzil Uthmani text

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

## IndoPak script — release blocker

Tanzil documents Uthmani and Simple/Imla'ei script types; Simple is not the same edition as IndoPak and must never be labelled IndoPak.

A licensing review of a public implementation reports that the commonly circulated IndoPak dataset (QUL resource 55 / Ayman Siddiqui) carries a “Sadaqa-e-Jaria, do not redistribute” notice without an open redistribution licence. Quran.com terms also restrict copying/distributing content without prior written consent. Therefore this repository must not copy IndoPak text from Quran.com, Tarteel, QUL mirrors, or third-party packages into the APK unless written redistribution permission for this exact dataset is obtained.

References:
- Tanzil text types: https://tanzil.net/docs/Quran_Text_Types
- Quran.com terms: https://quran.com/terms-and-conditions
- QUL/IndoPak licensing discussion (third-party project record; not a licence grant): https://github.com/UmmahLibrary/ummah-library/blob/main/docs/adr/0035-indopak-script.md

The requested offline IndoPak edition remains a product requirement, but is not cleared for bundling. Do not substitute Simple/Imla'ei and call it IndoPak. Obtain written permission or a separately licensed, independently verified IndoPak dataset before enabling that edition in a release.

## Integrity checks required before release

- Exactly 114 Surahs and 6,236 ayahs for each complete Arabic edition.
- Per-Surah ayah counts must match the canonical sequence.
- Every translation must map one-to-one to the correct Surah/Ayah keys with no missing or duplicate entries.
- Preserve original text, diacritics, pause marks and footnotes as required by each publisher.
- Store source notices, attribution, edition/version, retrieval date and SHA-256 checksums with each dataset.
- Run automated offline tests proving the reader does not need network access for text or translations.

## Release decision

Until the IndoPak redistribution permission and the exact translation editions are verified, do not claim the full requested text package is complete and do not publish a production release.
