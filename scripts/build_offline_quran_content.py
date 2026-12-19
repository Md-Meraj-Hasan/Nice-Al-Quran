#!/usr/bin/env python3
"""Build a fully offline Quran content database from the official QuranEnc API.

This runs in GitHub Actions at build time only. The Android app never calls the API.
All source strings and footnotes are stored unchanged.
"""
from __future__ import annotations

import hashlib
import json
import os
import re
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
    "en": ("en", "english_rwwad", "1.0.22", "English Translation — Rowwad Translation Center"),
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
            ("ur_ahmedraza", "ur.kanzuliman", "Urdu Translation — Imam Ahmad Raza Khan (Kanz-ul-Iman)"),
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
            edition_meta = tanzil_data.get("edition") or {}
            if edition_meta.get("identifier") != tanzil_edition or edition_meta.get("language") != "ur" or edition_meta.get("type") != "translation":
                raise RuntimeError(
                    f"{tanzil_edition}: unexpected edition metadata: "
                    f"identifier={edition_meta.get('identifier')}, language={edition_meta.get('language')}, type={edition_meta.get('type')}"
                )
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

        # User-provided Zia-ul-Quran dataset (SQLite + reproducible SQL dump).
        # Both files are checked for integrity and exact verse-key/text parity.
        karamsh_db_path = ROOT / "sources" / "karamsh" / "zia_ul_quran.db"
        karamsh_sql_path = ROOT / "sources" / "karamsh" / "zia_ul_quran.sql"
        if not karamsh_db_path.is_file() or not karamsh_sql_path.is_file():
            raise RuntimeError("Zia-ul-Quran source DB and SQL dump must both exist under sources/karamsh/")

        source_db = sqlite3.connect(f"file:{karamsh_db_path}?mode=ro", uri=True)
        sql_db = sqlite3.connect(":memory:")
        try:
            source_integrity = source_db.execute("PRAGMA integrity_check").fetchone()[0]
            if source_integrity != "ok":
                raise RuntimeError(f"Zia-ul-Quran SQLite integrity_check failed: {source_integrity}")
            source_rows = source_db.execute(
                "SELECT surah, ayah, translation_ur FROM quran_karam_shah ORDER BY surah, ayah"
            ).fetchall()
            sql_db.executescript(karamsh_sql_path.read_text(encoding="utf-8"))
            sql_integrity = sql_db.execute("PRAGMA integrity_check").fetchone()[0]
            if sql_integrity != "ok":
                raise RuntimeError(f"Zia-ul-Quran SQL dump integrity_check failed: {sql_integrity}")
            sql_rows = sql_db.execute(
                "SELECT surah, ayah, translation_ur FROM quran_karam_shah ORDER BY surah, ayah"
            ).fetchall()
        finally:
            source_db.close()
            sql_db.close()

        expected_keys = {
            (sura, aya)
            for sura, count in enumerate(AYAH_COUNTS, start=1)
            for aya in range(1, count + 1)
        }
        source_keys = [(int(s), int(a)) for s, a, _ in source_rows]
        if len(source_rows) != 6236 or len(set(source_keys)) != 6236 or set(source_keys) != expected_keys:
            raise RuntimeError(
                f"Zia-ul-Quran DB ayah coverage invalid: rows={len(source_rows)}, "
                f"unique={len(set(source_keys))}, expected=6236"
            )
        if len(sql_rows) != 6236 or sql_rows != source_rows:
            raise RuntimeError("Zia-ul-Quran SQL dump does not exactly match the SQLite database")
        for sura, aya, translation in source_rows:
            if not isinstance(translation, str) or not translation.strip():
                raise RuntimeError(f"Zia-ul-Quran has empty translation at {sura}:{aya}")
            db.execute(
                "INSERT INTO ayah_content VALUES (?, ?, ?, ?, ?, ?, ?, ?)",
                (sura, aya, expected_arabic[(sura, aya)], "ur_karamsh",
                 "zia-ul-quran", "repository-supplied dataset", translation, "")
            )
        db.execute(
            "INSERT INTO source_metadata VALUES (?, ?, ?, ?, ?, ?, ?)",
            ("ur_karamsh", "Repository-supplied SQLite dataset", "zia-ul-quran",
             "repository-supplied dataset", datetime.now(timezone.utc).isoformat(),
             "Urdu Translation — Peer Muhammad Karam Shah Al-Azhari (Zia-ul-Quran)",
             "https://github.com/Md-Meraj-Hasan/Nice-Al-Quran/tree/main/sources/karamsh")
        )
        inserted += 6236
        print("Validated Zia-ul-Quran: 6236 ayat; DB and SQL dump match exactly")


        # User-provided AlraTV Quran-e-Maknoon Hindi-script translation.
        # SQLite is the canonical source; the SQL dump must reproduce it exactly.
        alratv_dir = ROOT / "app" / "src" / "main" / "assets" / "quran-content" / "alratv"
        alratv_db_path = alratv_dir / "quran_e_maknoon_urdu.db"
        alratv_sql_path = alratv_dir / "quran_e_maknoon_urdu.sql"
        for source_path in (alratv_db_path, alratv_sql_path):
            if not source_path.is_file():
                raise RuntimeError(f"AlraTV source file is missing: {source_path.relative_to(ROOT)}")

        expected_columns = [
            "id", "narrator", "surah_name_en", "surah_name_hi",
            "surah_number", "ayat_number", "reference", "tarjuma"
        ]
        source_db = sqlite3.connect(f"file:{alratv_db_path}?mode=ro", uri=True)
        sql_db = sqlite3.connect(":memory:")
        try:
            db_integrity = source_db.execute("PRAGMA integrity_check").fetchone()[0]
            if db_integrity != "ok":
                raise RuntimeError(f"AlraTV SQLite integrity_check failed: {db_integrity}")
            db_columns = [
                row[1] for row in source_db.execute("PRAGMA table_info(quran_verses)")
            ]
            if db_columns != expected_columns:
                raise RuntimeError(f"AlraTV SQLite schema mismatch: {db_columns}")
            db_rows = source_db.execute(
                "SELECT id, narrator, surah_name_en, surah_name_hi, surah_number, "
                "ayat_number, reference, tarjuma FROM quran_verses ORDER BY id"
            ).fetchall()

            sql_db.executescript(alratv_sql_path.read_text(encoding="utf-8-sig"))
            sql_integrity = sql_db.execute("PRAGMA integrity_check").fetchone()[0]
            if sql_integrity != "ok":
                raise RuntimeError(f"AlraTV SQL dump integrity_check failed: {sql_integrity}")
            sql_columns = [
                row[1] for row in sql_db.execute("PRAGMA table_info(quran_verses)")
            ]
            if sql_columns != expected_columns:
                raise RuntimeError(f"AlraTV SQL schema mismatch: {sql_columns}")
            sql_rows = sql_db.execute(
                "SELECT id, narrator, surah_name_en, surah_name_hi, surah_number, "
                "ayat_number, reference, tarjuma FROM quran_verses ORDER BY id"
            ).fetchall()
        finally:
            source_db.close()
            sql_db.close()

        if len(db_rows) != 90:
            raise RuntimeError(f"AlraTV SQLite database expected 90 source entries, got {len(db_rows)}")
        unique_source_ids = {int(row[0]) for row in db_rows}
        if len(unique_source_ids) != len(db_rows):
            raise RuntimeError(
                f"AlraTV SQLite database contains duplicate source IDs "
                f"({len(db_rows)} rows, {len(unique_source_ids)} unique IDs)"
            )
        if sql_rows != db_rows:
            raise RuntimeError("AlraTV SQL dump does not exactly match the SQLite database")

        alratv_rows = [
            {
                "id": int(row[0]), "narrator": row[1],
                "surah_name_en": row[2], "surah_name_hi": row[3],
                "surah_number": int(row[4]), "ayat_number": str(row[5]),
                "reference": row[6], "tarjuma": row[7]
            }
            for row in db_rows
        ]

        # Keep combined-ayah references at their starting ayah.
        # Deduplicate identical repeats; preserve both distinct 33:33 entries.
        alratv_grouped = {}
        for row in alratv_rows:
            sura = int(row["surah_number"])
            ayah_ref = row["ayat_number"].strip()
            match = re.fullmatch(r"([0-9]+)(?:-([0-9]+))?", ayah_ref)
            if not match:
                raise RuntimeError(f"AlraTV invalid ayah reference: {sura}:{ayah_ref}")
            first_ayah = int(match.group(1))
            last_ayah = int(match.group(2) or first_ayah)
            if not 1 <= sura <= 114 or not 1 <= first_ayah <= last_ayah <= AYAH_COUNTS[sura - 1]:
                raise RuntimeError(f"AlraTV ayah reference outside Quran: {sura}:{ayah_ref}")
            if (sura, first_ayah) not in expected_arabic:
                raise RuntimeError(f"AlraTV reference has no Arabic key: {sura}:{first_ayah}")

            translation = row["tarjuma"].strip()
            if not translation:
                raise RuntimeError(f"AlraTV empty translation at {sura}:{ayah_ref}")
            key = (sura, first_ayah)
            entry = alratv_grouped.setdefault(key, {
                "translations": [], "references": [], "ids": []
            })
            if translation not in entry["translations"]:
                entry["translations"].append(translation)
            entry["references"].append(row["reference"].strip())
            entry["ids"].append(int(row["id"]))

        alratv_inserted = 0
        for (sura, aya), entry in sorted(alratv_grouped.items()):
            translation = "\n\n".join(entry["translations"])
            range_refs = [
                row["reference"].strip()
                for row in alratv_rows
                if int(row["surah_number"]) == sura
                and int(row["ayat_number"].split("-")[0]) == aya
                and "-" in row["ayat_number"]
            ]
            notes = []
            if range_refs:
                notes.append(
                    "Original AlraTV combined-ayah reference: " +
                    "; ".join(dict.fromkeys(range_refs)) +
                    ". This combined translation is displayed at its starting ayah."
                )
            if len(entry["translations"]) > 1:
                notes.append(
                    "The source contains two different entries for this same ayah; "
                    "both original texts are preserved below, in source order."
                )
            elif len(entry["ids"]) > 1:
                notes.append(
                    "The source repeats this ayah with identical text; the duplicate "
                    "was deduplicated to avoid showing the same translation twice."
                )
            db.execute(
                "INSERT INTO ayah_content VALUES (?, ?, ?, ?, ?, ?, ?, ?)",
                (sura, aya, expected_arabic[(sura, aya)], "hi_alratv",
                 "alratv_quran_e_maknoon", "repository-supplied dataset (90 source entries)",
                 translation, "\n".join(notes))
            )
            alratv_inserted += 1

        db.execute(
            "INSERT INTO source_metadata VALUES (?, ?, ?, ?, ?, ?, ?)",
            ("hi_alratv", "AlraTV (repository-supplied Quran-e-Maknoon dataset)",
             "alratv_quran_e_maknoon", "repository-supplied dataset (90 source entries)",
             datetime.now(timezone.utc).isoformat(),
             "Hindi Translation — AlraTV (Quran-e-Maknoon)",
             "https://github.com/Md-Meraj-Hasan/Nice-Al-Quran/tree/main/app/src/main/assets/quran-content/alratv")
        )
        inserted += alratv_inserted
        print(
            f"Validated AlraTV Hindi: {len(alratv_rows)} source entries, "
            f"{alratv_inserted} unique ayah keys, {len(set(int(r['surah_number']) for r in alratv_rows))} Surahs; "
            "SQLite database and SQL dump match exactly"
        )

        # Import user-provided Arabic Tafsir al-Jalalayn as tafsir, not translation.
        jalalayn_path = ROOT / "sources" / "jalalayn" / "Jalalayn_Full_Quran.json"
        if not jalalayn_path.is_file():
            raise RuntimeError("Jalalayn JSON missing under sources/jalalayn/")
        jalalayn_payload = json.loads(jalalayn_path.read_text(encoding="utf-8"))
        jalalayn_surahs = (jalalayn_payload.get("data") or {}).get("surahs")
        if not isinstance(jalalayn_surahs, list) or len(jalalayn_surahs) != 114:
            raise RuntimeError("Jalalayn must contain exactly 114 Surahs")
        jalalayn_seen = set()
        for surah_data in jalalayn_surahs:
            sura = int(surah_data.get("number", 0))
            rows = surah_data.get("ayahs")
            if sura < 1 or sura > 114 or not isinstance(rows, list):
                raise RuntimeError(f"Jalalayn has invalid Surah record: {sura}")
            if len(rows) != AYAH_COUNTS[sura - 1]:
                raise RuntimeError(f"Jalalayn Surah {sura}: wrong Ayah count {len(rows)}")
            for row in rows:
                aya = int(row.get("numberInSurah", 0))
                tafsir = row.get("text")
                key = (sura, aya)
                if key in jalalayn_seen or key not in expected_arabic or not isinstance(tafsir, str) or not tafsir.strip():
                    raise RuntimeError(f"Jalalayn invalid/duplicate/empty tafsir at {sura}:{aya}")
                jalalayn_seen.add(key)
                db.execute(
                    "INSERT INTO ayah_content VALUES (?, ?, ?, ?, ?, ?, ?, ?)",
                    (sura, aya, expected_arabic[key], "tafsir_jalalayn",
                     "tafsir_al_jalalayn", "repository-supplied full-Quran JSON", "", tafsir.strip())
                )
        if len(jalalayn_seen) != 6236:
            raise RuntimeError(f"Jalalayn coverage incomplete: {len(jalalayn_seen)}/6236")
        db.execute(
            "INSERT INTO source_metadata VALUES (?, ?, ?, ?, ?, ?, ?)",
            ("tafsir_jalalayn", "Repository-supplied Arabic Tafsir al-Jalalayn",
             "tafsir_al_jalalayn", "repository-supplied full-Quran JSON",
             datetime.now(timezone.utc).isoformat(), "Tafsir al-Jalalayn (Arabic)",
             "https://github.com/Md-Meraj-Hasan/Nice-Al-Quran/tree/main/sources/jalalayn")
        )
        inserted += 6236
        print("Validated Tafsir al-Jalalayn: 114 Surahs, 6236 Ayat; tafsir/details only")

        if len(expected_arabic) != 6236:
            raise RuntimeError(f"Arabic Uthmani set incomplete: {len(expected_arabic)}")
        db.execute("CREATE INDEX idx_ayah_sura ON ayah_content(sura, aya)")
        db.execute("CREATE INDEX idx_ayah_language ON ayah_content(language, sura, aya)")
        db.execute("PRAGMA user_version=3")
        db.commit()
        integrity = db.execute("PRAGMA integrity_check").fetchone()[0]
        if integrity != "ok":
            raise RuntimeError(f"SQLite integrity_check failed: {integrity}")
        counts = db.execute("SELECT language, COUNT(*) FROM ayah_content GROUP BY language ORDER BY language").fetchall()
        expected_counts = [
            ("en", 6236), ("en_hilali", 6236), ("en_sahih", 6236),
            ("hi", 6236), ("hi_alratv", 89), ("ur", 6236),
            ("ur_ahmedali", 6236), ("ur_ahmedraza", 6236),
            ("ur_jalandhry", 6236), ("ur_jawadi", 6236),
            ("ur_karamsh", 6236), ("ur_maududi", 6236),
            ("ur_najafi", 6236), ("ur_qadri", 6236),
            ("tafsir_jalalayn", 6236)
        ]
        if counts != expected_counts:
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
