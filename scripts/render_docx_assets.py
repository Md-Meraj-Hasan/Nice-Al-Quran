#!/usr/bin/env python3
"""Render ALRATV DOCX assets to PDF so Android can display Word page layout faithfully."""
from pathlib import Path
import shutil
import subprocess
import tempfile

ROOT = Path(__file__).resolve().parents[1]
SOURCE_DIR = ROOT / "app" / "src" / "main" / "assets" / "ALRATV"
OUTPUT_ROOT = ROOT / "app" / "build" / "generated" / "docxAssets" / "ALRATV_RENDERED"


def main() -> None:
    office = shutil.which("soffice") or shutil.which("libreoffice")
    if not office:
        raise SystemExit("LibreOffice is required to render DOCX assets.")

    documents = sorted(p for p in SOURCE_DIR.rglob("*") if p.is_file() and p.suffix.lower() == ".docx")
    if not documents:
        raise SystemExit(f"No DOCX files found under {SOURCE_DIR}")

    shutil.rmtree(OUTPUT_ROOT, ignore_errors=True)
    OUTPUT_ROOT.mkdir(parents=True, exist_ok=True)

    for source in documents:
        relative_pdf = source.relative_to(SOURCE_DIR).with_suffix(".pdf")
        destination = OUTPUT_ROOT / relative_pdf
        destination.parent.mkdir(parents=True, exist_ok=True)

        with tempfile.TemporaryDirectory(prefix="alratv-docx-") as temp_name:
            temp_dir = Path(temp_name)
            profile = temp_dir / "lo-profile"
            command = [
                office,
                f"-env:UserInstallation={profile.as_uri()}",
                "--headless",
                "--convert-to", "pdf:writer_pdf_Export",
                "--outdir", str(temp_dir),
                str(source),
            ]
            completed = subprocess.run(
                command,
                stdout=subprocess.PIPE,
                stderr=subprocess.STDOUT,
                text=True,
                timeout=300,
            )
            rendered = temp_dir / f"{source.stem}.pdf"
            if completed.returncode != 0 or not rendered.is_file():
                raise RuntimeError(
                    f"DOCX to PDF conversion failed for {source.name}: {completed.stdout}"
                )
            if rendered.stat().st_size < 1024 or rendered.read_bytes()[:5] != b"%PDF-":
                raise RuntimeError(f"Generated PDF is invalid or empty: {source.name}")
            shutil.copy2(rendered, destination)
            print(f"Rendered {source.relative_to(SOURCE_DIR)} -> "
                  f"{relative_pdf} ({destination.stat().st_size:,} bytes)")

    print(f"Successfully rendered {len(documents)} DOCX file(s).")


if __name__ == "__main__":
    main()
