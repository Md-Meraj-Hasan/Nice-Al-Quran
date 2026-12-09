#!/usr/bin/env python3
"""Export ALRATV DOCX files as continuous, responsive HTML assets for Android WebView."""
from pathlib import Path
import re
import shutil
import subprocess
import tempfile

ROOT = Path(__file__).resolve().parents[1]
SOURCE_DIR = ROOT / "app" / "src" / "main" / "assets" / "ALRATV"
OUTPUT_ROOT = ROOT / "app" / "build" / "generated" / "docxAssets" / "ALRATV_RENDERED"

RESPONSIVE_HEAD = """
<meta name="viewport" content="width=device-width, initial-scale=1, maximum-scale=3">
<style id="alratv-responsive-document">
  html, body {
    width: 100% !important; max-width: 100% !important; min-width: 0 !important;
    margin: 0 !important; padding: 0 !important; overflow-x: hidden !important;
    box-sizing: border-box !important;
  }
  *, *::before, *::after { box-sizing: border-box !important; }
  @font-face {
    font-family: "Noto Nastaliq Urdu";
    src: url("NotoNastaliqUrdu.ttf") format("truetype");
    font-weight: 100 900;
  }
  @font-face {
    font-family: "Amiri";
    src: url("Amiri-Regular.ttf") format("truetype");
    font-weight: 400;
  }
  @font-face {
    font-family: "Noto Sans Devanagari";
    src: url("NotoSansDevanagari[wdth,wght].ttf") format("truetype");
    font-weight: 100 900;
  }
  body {
    padding: 12px !important;
    -webkit-text-size-adjust: 100%;
    text-size-adjust: 100%;
  }
  :lang(ur), [lang^="ur"] {
    font-family: "Noto Nastaliq Urdu", serif;
    direction: rtl;
    unicode-bidi: isolate;
  }
  :lang(ar), [lang^="ar"] {
    font-family: "Amiri", serif;
    direction: rtl;
    unicode-bidi: isolate;
  }
  :lang(hi), [lang^="hi"] {
    font-family: "Noto Sans Devanagari", sans-serif;
  }
  table { max-width: 100% !important; width: 100% !important; box-sizing: border-box !important; }
  td, th { max-width: 100% !important; overflow-wrap: break-word; word-break: normal; }
  img, svg, video, object { max-width: 100% !important; height: auto !important; }
  p, div, span { max-width: 100%; word-break: normal; overflow-wrap: break-word; }
  pre { white-space: pre-wrap !important; max-width: 100% !important; }
</style>
"""


def inject_responsive_head(html: str) -> str:
    if 'id="alratv-responsive-document"' in html.lower():
        return html
    if re.search(r"<head(?:\s[^>]*)?>", html, re.IGNORECASE):
        return re.sub(r"(<head(?:\s[^>]*)?>)", r"\1" + RESPONSIVE_HEAD,
                      html, count=1, flags=re.IGNORECASE)
    return RESPONSIVE_HEAD + html

def main() -> None:
    office = shutil.which("soffice") or shutil.which("libreoffice")
    if not office:
        raise SystemExit("LibreOffice is required to export DOCX files to HTML.")
    documents = sorted(p for p in SOURCE_DIR.rglob("*") if p.is_file() and p.suffix.lower() == ".docx")
    if not documents:
        raise SystemExit(f"No DOCX files found under {SOURCE_DIR}")

    shutil.rmtree(OUTPUT_ROOT, ignore_errors=True)
    OUTPUT_ROOT.mkdir(parents=True, exist_ok=True)

    for source in documents:
        relative_html = source.relative_to(SOURCE_DIR).with_suffix(".html")
        destination = OUTPUT_ROOT / relative_html
        destination.parent.mkdir(parents=True, exist_ok=True)
        with tempfile.TemporaryDirectory(prefix="alratv-docx-html-") as temp_name:
            temp_dir = Path(temp_name)
            profile = temp_dir / "lo-profile"
            command = [
                office, f"-env:UserInstallation={profile.as_uri()}", "--headless",
                "--convert-to", "html", "--outdir", str(temp_dir), str(source),
            ]
            completed = subprocess.run(command, stdout=subprocess.PIPE,
                stderr=subprocess.STDOUT, text=True, timeout=300)
            rendered = temp_dir / f"{source.stem}.html"
            if completed.returncode != 0 or not rendered.is_file():
                raise RuntimeError(f"DOCX to HTML conversion failed for {source.name}: {completed.stdout}")

            html = rendered.read_text(encoding="utf-8", errors="replace")
            if len(html.strip()) < 100 or "<html" not in html.lower():
                raise RuntimeError(f"Generated HTML is invalid or empty: {source.name}")
            # Keep preview fonts separate by script: Urdu Nastaliq, Arabic Naskh,
            # and Hindi Devanagari. These affect only generated HTML, never DOCX files.
            font_dir = Path.home() / ".local" / "share" / "fonts"
            required_fonts = {
                "NotoNastaliqUrdu.ttf": "Noto Nastaliq Urdu",
                "Amiri-Regular.ttf": "Amiri",
                "NotoSansDevanagari[wdth,wght].ttf": "Noto Sans Devanagari",
            }
            for filename, family in required_fonts.items():
                font_path = font_dir / filename
                if not font_path.is_file():
                    raise RuntimeError(f"Required preview font is missing: {family} ({filename})")
                shutil.copy2(font_path, destination.parent / filename)

            # LibreOffice may emit Word's font names in inline styles. Map only
            # those named families to their dedicated Web Preview equivalents.
            html = re.sub(r"Jameel\\s+Noori\\s+Nastaleeq", "Noto Nastaliq Urdu",
                          html, flags=re.IGNORECASE)
            html = re.sub(r"Traditional\\s+Arabic", "Amiri", html, flags=re.IGNORECASE)
            html = re.sub(r"Nirmala\\s+UI", "Noto Sans Devanagari", html, flags=re.IGNORECASE)
            destination.write_text(inject_responsive_head(html), encoding="utf-8")

            # Keep LibreOffice sidecar folders/files beside the HTML so embedded
            # images and linked resources retain their original relative URLs.
            for sidecar in temp_dir.iterdir():
                if sidecar == rendered or sidecar == profile:
                    continue
                target = destination.parent / sidecar.name
                if sidecar.is_dir():
                    shutil.copytree(sidecar, target, dirs_exist_ok=True)
                elif sidecar.is_file():
                    shutil.copy2(sidecar, target)
            print(f"Rendered {source.relative_to(SOURCE_DIR)} -> {relative_html} ({destination.stat().st_size:,} bytes)")

    print(f"Successfully exported {len(documents)} DOCX file(s) to responsive HTML.")


if __name__ == "__main__":
    main()
