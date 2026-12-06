#!/usr/bin/env python3
"""Build a fully offline Quran content database from the official QuranEnc API.

This runs in GitHub Actions at build time only. The Android app never calls the API.
All source strings and footnotes are stored unchanged.
"""
from __future__ import annotations

import hashlib
import json
import os
import sqlite3
import sys
import time
import urllib.error
import urllib.request
from datetime import datetime, timezone
from pathlib import Path

ROOT = Path(__file__).resolve().parents[1]
OUT = ROOT / "app" / "src" / "main" / "assets" / "quran-content" / "quran-content.sqlite"
API = "https://quranenc.com/api/v1"
EXPECTED = {
    # Existing Hindi-language source is retained in the dataset but is not exposed as Urdu.
    "hi": ("hi", "hindi_omari", "1.1.5", "Hindi Translation — Azizul Haq Al-Omari"),
    # Each edition has its own database key for offline switching.
    "ur": ("ur", "urdu_junagarhi", "1.1.3", "Urdu Translation — Muhammad Junagarhi"),
    "en": ("en", "english_rwwad", "1.0.21", "English Translation — Rowwad Translation Center"),
    "en_sahih": ("en", "english_saheeh", "1.1.2", "English Translation — Saheeh International / Noor International Center"),
    "en_hilali": ("en", "english_hilali_khan", "1.1.3", "English Translation — Taqi-ud-Din al-Hilali and Muhammad Muhsin Khan"),
}
AYAH_COUNTS = [
    7,286,200,176,120,165,206,75,129,109,123,111,43,52,99,128,111,110,98,135,
    112,78,118,64,77,227,93,88,69,60,34,30,73,54,45,83,182,88,75,85,
    54,53,89,59,37,35,38,29,18,45,60,49,62,55,78,96,29,22,24,13,
    14,11,11,18,12,12,30,52,52,44,28,28,20,56,40,31,50,40,46,42,
    29,19,36,25,22,17,19,26,30,20,15,21,11,8,8,19,5,8,8,11,
    11,8,3,9,5,4,7,3,6,3,5,4,5,6
]
assert len(AYAH_COUNTS) == 114 and sum(AYAH_COUNTS) == 6236

def get_json(url: str):
    last = None
    for attempt in range(6):
        try:
            req = urllib.request.Request(url, headers={"User-Agent": "Nice-Al-Quran-offline-builder/1.0", "Accept": "application/json"})
            with urllib.request.urlopen(req, timeout=40) as response:
                if response.status != 200:
                    raise RuntimeError(f"HTTP {response.status}: {url}")
                return json.loads(response.read().decode("utf-8"))
        except Exception as exc:
            last = exc
            if attempt == 5:
                break
            time.sleep(min(2 ** attempt, 16))
    raise RuntimeError(f"Could not fetch {url}: {last}")

def sha256(path: Path) -> str:
    digest = hashlib.sha256()
    with path.open("rb") as stream:
        for chunk in iter(lambda: stream.read(1024 * 1024), b""):
            digest.update(chunk)
    return digest.hexdigest()

def main():
    OUT.parent.mkdir(parents=True, exist_ok=True)
    temp = OUT.with_suffix(".tmp")
    if temp.exists():
        temp.unlink()

    db = sqlite3.connect(temp)
    try:
        db.executescript("""
            PRAGMA journal_mode=DELETE;
            PRAGMA synchronous=FULL;
            CREATE TABLE ayah_content (
                sura INTEGER NOT NULL,
                aya INTEGER NOT NULL,
                arabic_uthmani TEXT NOT NULL,
                language TEXT NOT NULL,
                translation_key TEXT NOT NULL,
                translation_version TEXT NOT NULL,
                translation TEXT NOT NULL,
                footnotes TEXT NOT NULL,
                PRIMARY KEY (language, sura, aya)
            );
            CREATE TABLE source_metadata (
                language TEXT PRIMARY KEY,
                source TEXT NOT NULL,
                translation_key TEXT NOT NULL,
                version TEXT NOT NULL,
                last_update_utc TEXT NOT NULL,
                title TEXT NOT NULL,
                source_url TEXT NOT NULL
            );
        """)
        expected_arabic = {}
        inserted = 0
        for lang, (api_language, key, pinned_version, title) in EXPECTED.items():
            listing = get_json(f"{API}/translations/list/{api_language}?localization=en")
            matches = [x for x in listing.get("translations", []) if x.get("key") == key]
            if len(matches) != 1:
                raise RuntimeError(f"Expected exactly one official listing for {key}; got {len(matches)}")
            item = matches[0]
            actual_version = str(item.get("version", ""))
            if actual_version != pinned_version:
                raise RuntimeError(
                    f"{key} source version changed: expected {pinned_version}, got {actual_version}. "
                    "Review the new edition and update the pinned version deliberately."
                )
            last_update = datetime.fromtimestamp(int(item["last_update"]), tz=timezone.utc).isoformat()
            db.execute(
                "INSERT INTO source_metadata VALUES (?, ?, ?, ?, ?, ?, ?)",
                (lang, "QuranEnc.com", key, actual_version, last_update,
                 item.get("title") or title, f"https://quranenc.com/en/browse/{key}")
            )

            language_rows = 0
            for sura, count in enumerate(AYAH_COUNTS, start=1):
                payload = get_json(f"{API}/translation/sura/{key}/{sura}")
                rows = payload.get("result")
                if not isinstance(rows, list) or len(rows) != count:
                    raise RuntimeError(f"{key} Surah {sura}: expected {count} ayat, received {len(rows) if isinstance(rows, list) else 'no result'}")
                seen = set()
                for row in rows:
                    s, a = int(row["sura"]), int(row["aya"])
                    if s != sura or a < 1 or a > count or a in seen:
                        raise RuntimeError(f"{key}: invalid/duplicate ayah key {s}:{a}")
                    seen.add(a)
                    arabic = row.get("arabic_text")
                    translation = row.get("translation")
                    if not arabic or not translation:
                        raise RuntimeError(f"{key}: empty Arabic or translation at {s}:{a}")
                    previous = expected_arabic.get((s, a))
                    if previous is not None and previous != arabic:
                        raise RuntimeError(f"Arabic text differs between language feeds at {s}:{a}")
                    expected_arabic[(s, a)] = arabic
                    db.execute(
                        "INSERT INTO ayah_content VALUES (?, ?, ?, ?, ?, ?, ?, ?)",
                        (s, a, arabic, lang, key, actual_version, translation, row.get("footnotes") or "")
                    )
                    language_rows += 1
                if seen != set(range(1, count + 1)):
                    raise RuntimeError(f"{key}: missing ayat in Surah {sura}")
                time.sleep(0.08)
            if language_rows != 6236:
                raise RuntimeError(f"{key}: expected 6236 rows, got {language_rows}")
            inserted += language_rows
            print(f"Validated {key} {actual_version}: {language_rows} ayat")

        # Tanzil Urdu editions. AlQuran Cloud is used only as a build-time
        # transport; the Android reader remains fully offline. Tanzil terms
        # permit non-commercial use under their stated conditions.
        tanzil_editions = [
            ("ur_jalandhry", "ur.jalandhry", "Urdu Translation — Fateh Muhammad Jalandhry"),
            ("ur_ahmedraza", "ur.ahmedraza", "Urdu Translation — Imam Ahmad Raza Khan (Kanz-ul-Iman)"),
            ("ur_maududi", "ur.maududi", "Urdu Translation — Abul Ala Maududi (Tafheem-ul-Quran)"),
            ("ur_ahmedali", "ur.ahmedali", "Urdu Translation — Ahmed Ali"),
            ("ur_qadri", "ur.qadri", "Urdu Translation — Tahir ul Qadri"),
            ("ur_jawadi", "ur.jawadi", "Urdu Translation — Syed Zeeshan Haider Jawadi"),
            ("ur_najafi", "ur.najafi", "Urdu Translation — Muhammad Hussain Najafi"),
        ]
        for tanzil_key, tanzil_edition, tanzil_title in tanzil_editions:
            tanzil_payload = get_json(f"https://api.alquran.cloud/v1/quran/{tanzil_edition}")
            if tanzil_payload.get("code") != 200:
                raise RuntimeError(f"{tanzil_edition}: API returned {tanzil_payload.get('code')} {tanzil_payload.get('status')}")
            tanzil_data = tanzil_payload.get("data") or {}
            # Full-Quran endpoint nests verses under data.surahs[].ayahs.
            tanzil_surahs = tanzil_data.get("surahs")
            if not isinstance(tanzil_surahs, list) or len(tanzil_surahs) != 114:
                raise RuntimeError(f"{tanzil_edition}: expected 114 surahs, got {len(tanzil_surahs) if isinstance(tanzil_surahs, list) else 'no surahs'}")
            tanzil_seen = set()
            for surah_data in tanzil_surahs:
                sura = int(surah_data.get("number", 0))
                surah_ayahs = surah_data.get("ayahs")
                if not isinstance(surah_ayahs, list) or sura < 1 or sura > 114:
                    raise RuntimeError(f"{tanzil_edition}: invalid ayah list for Surah {sura}")
                if len(surah_ayahs) != AYAH_COUNTS[sura - 1]:
                    raise RuntimeError(f"{tanzil_edition}: Surah {sura} expected {AYAH_COUNTS[sura - 1]} ayat, got {len(surah_ayahs)}")
                for row in surah_ayahs:
                    aya = int(row.get("numberInSurah", 0))
                    translation = row.get("text")
                    key = (sura, aya)
                    if key in tanzil_seen or key not in expected_arabic or not translation:
                        raise RuntimeError(f"{tanzil_edition}: invalid, duplicate or empty ayah {sura}:{aya}")
                    tanzil_seen.add(key)
                    db.execute(
                        "INSERT INTO ayah_content VALUES (?, ?, ?, ?, ?, ?, ?, ?)",
                        (sura, aya, expected_arabic[key], tanzil_key, tanzil_edition,
                         "Tanzil translation dataset", translation, "")
                    )
            if len(tanzil_seen) != 6236:
                raise RuntimeError(f"{tanzil_edition}: incomplete mapping ({len(tanzil_seen)}/6236)")
            db.execute(
                "INSERT INTO source_metadata VALUES (?, ?, ?, ?, ?, ?, ?)",
                (tanzil_key, "Tanzil Project (served by AlQuran Cloud)", tanzil_edition,
                 "Tanzil translation dataset", datetime.now(timezone.utc).isoformat(),
                 tanzil_title, "https://tanzil.net/trans/")
            )
            inserted += 6236
            print(f"Validated {tanzil_edition}: {len(tanzil_seen)} ayat matched to existing Uthmani keys")

        # QUL Urdu translation: Shaykh al-Hind Mahmud al-Hasan (Tafsir-e-Usmani).
        # Use QUL's simple.json export: nested arrays, original wording, no footnotes.
        qul_key = "ur_mahmud_al_hasan"
        qul_version = "1715956066"  # QUL resource version / update identifier (17 May 2024)
        qul_url = "https://qul.tarteel.ai/resources/translation/shaykh-al-hind-mahmud-al-hasan-with-tafsir-e-usmani/download/419"
        qul_data = get_json(qul_url)
        if not isinstance(qul_data, list) or len(qul_data) != 114:
            raise RuntimeError(f"QUL Mahmud al-Hasan: expected 114 Surah arrays, got {len(qul_data) if isinstance(qul_data, list) else type(qul_data).__name__}")
        qul_rows = 0
        for sura, (surah_rows, count) in enumerate(zip(qul_data, AYAH_COUNTS), start=1):
            if not isinstance(surah_rows, list) or len(surah_rows) != count:
                raise RuntimeError(f"QUL Mahmud al-Hasan Surah {sura}: expected {count} ayat, got {len(surah_rows) if isinstance(surah_rows, list) else 'invalid data'}")
            for aya, translation in enumerate(surah_rows, start=1):
                key = (sura, aya)
                if key not in expected_arabic or not isinstance(translation, str) or not translation.strip():
                    raise RuntimeError(f"QUL Mahmud al-Hasan: invalid or empty translation at {sura}:{aya}")
                db.execute(
                    "INSERT INTO ayah_content VALUES (?, ?, ?, ?, ?, ?, ?, ?)",
                    (sura, aya, expected_arabic[key], qul_key, "QUL-180", qul_version, translation, "")
                )
                qul_rows += 1
        if qul_rows != 6236:
            raise RuntimeError(f"QUL Mahmud al-Hasan: expected 6236 rows, got {qul_rows}")
        db.execute(
            "INSERT INTO source_metadata VALUES (?, ?, ?, ?, ?, ?, ?)",
            (qul_key, "Quranic Universal Library (Tarteel)", "QUL 180", qul_version,
             datetime.fromtimestamp(int(qul_version), tz=timezone.utc).isoformat(),
             "Urdu Translation — Shaykh al-Hind Mahmud al-Hasan (Tafsir-e-Usmani)",
             "https://qul.tarteel.ai/resources/translation/shaykh-al-hind-mahmud-al-hasan-with-tafsir-e-usmani")
        )
        inserted += qul_rows
        print(f"Validated QUL 180 (Mahmud al-Hasan): {qul_rows} ayat matched to existing Uthmani keys")

        if len(expected_arabic) != 6236:
            raise RuntimeError(f"Arabic Uthmani set incomplete: {len(expected_arabic)}")
        db.execute("CREATE INDEX idx_ayah_sura ON ayah_content(sura, aya)")
        db.execute("CREATE INDEX idx_ayah_language ON ayah_content(language, sura, aya)")
        db.execute("PRAGMA user_version=1")
        db.commit()
        integrity = db.execute("PRAGMA integrity_check").fetchone()[0]
        if integrity != "ok":
            raise RuntimeError(f"SQLite integrity_check failed: {integrity}")
        counts = db.execute("SELECT language, COUNT(*) FROM ayah_content GROUP BY language ORDER BY language").fetchall()
        if counts != [("en", 6236), ("en_hilali", 6236), ("en_sahih", 6236), ("hi", 6236), ("ur", 6236), ("ur_ahmedali", 6236), ("ur_ahmedraza", 6236), ("ur_jalandhry", 6236), ("ur_jawadi", 6236), ("ur_mahmud_al_hasan", 6236), ("ur_maududi", 6236), ("ur_najafi", 6236), ("ur_qadri", 6236)]:
            raise RuntimeError(f"Final language row counts incorrect: {counts}")
    finally:
        db.close()

    os.replace(temp, OUT)
    print(f"Created {OUT} ({OUT.stat().st_size} bytes), SHA-256 {sha256(OUT)}")
    print(f"Total translation rows: {inserted}; unique Uthmani ayat: 6236")

if __name__ == "__main__":
    try:
        main()
    except Exception as error:
        print(f"CONTENT IMPORT FAILED: {error}", file=sys.stderr)
        raise
