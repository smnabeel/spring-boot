# Urdu PDF to Audio (`urdu-pdf-to-audio`)

Spring Boot 4 (Java 25) Maven REST API that extracts text page-by-page from a **Pakistan Urdu (`ur-PK`)** PDF document using Apache PDFBox and converts each page into an **individual audio file** (`page-001.mp3`, `page-002.mp3`, ...).

## Features

- **Per-page audio output:** Every PDF page is written to its own audio file (`page-001.mp3`, `page-002.mp3`, ...). Blank pages (or image-only scanned pages without extractable text) are safely marked `SKIPPED_EMPTY`.
- **Pakistan Urdu (`ur-PK`) neural voices:**
  - `ur-PK-UzmaNeural` (Female — default)
  - `ur-PK-AsadNeural` (Male)
- **Pluggable TTS providers:**
  - `azure` — Azure AI Speech REST API (SSML with `xml:lang="ur-PK"`). No heavy SDK needed.
  - `edge-cli` — Free local CLI wrapper for Python `edge-tts` (uses a UTF-8 temp file via `--file` to preserve Urdu script on Windows).
  - `mock` — Offline test provider that generates a valid minimal PCM WAV file per page without credentials.
- **Unicode normalization:** Normalizes extracted Urdu/Perso-Arabic text (`NFC`), strips control characters, collapses excess whitespace, and preserves zero-width non-joiner (`U+200C`).
- **Convenient downloads:** Download any single page audio file or all generated page files as a ZIP archive.

## Configuration

Set via environment variables or `src/main/resources/application.yml`:

| Variable | Default | Description |
| --- | --- | --- |
| `OUTPUT_DIR` | `./output` | Directory where per-job audio folders are written |
| `TTS_PROVIDER` | `azure` | `azure`, `edge-cli`, or `mock` |
| `TTS_VOICE` | `ur-PK-UzmaNeural` | `ur-PK-UzmaNeural` or `ur-PK-AsadNeural` |
| `TTS_FORMAT` | `mp3` | `mp3` or `wav` |
| `AZURE_SPEECH_REGION` | `centralus` | Azure Speech resource region |
| `AZURE_SPEECH_KEY` | *(empty)* | Azure Speech subscription key |
| `EDGE_TTS_COMMAND` | `edge-tts` | Executable name/path for `edge-tts` |

### Run with Azure AI Speech

```powershell
$env:TTS_PROVIDER="azure"
$env:AZURE_SPEECH_REGION="centralus"
$env:AZURE_SPEECH_KEY="your-key-here"
mvn spring-boot:run
```

### Run with free local `edge-tts` CLI

```powershell
pip install edge-tts
$env:TTS_PROVIDER="edge-cli"
mvn spring-boot:run
```

### Run offline with `mock` provider

```powershell
$env:TTS_PROVIDER="mock"
$env:TTS_FORMAT="wav"
mvn spring-boot:run
```

## API Endpoints

Base URL: `http://localhost:8081/api/pdf-audio`

- `GET /providers` — List available TTS providers and recommended `ur-PK` voices.
- `POST /convert` — Upload a PDF (`multipart/form-data`) and convert each page to audio.
  - `file` (required): PDF file
  - `voice` (optional): e.g. `ur-PK-AsadNeural`
  - `format` (optional): `mp3` or `wav`
  - `provider` (optional): `azure`, `edge-cli`, or `mock`
  - `startPage` (optional): 1-indexed start page
  - `endPage` (optional): 1-indexed end page
- `GET /jobs/{jobId}` — Get job conversion manifest and per-page results.
- `GET /jobs/{jobId}/pages/{pageNumber}` — Download the audio file for a specific PDF page.
- `GET /jobs/{jobId}/zip` — Download all generated page audio files as a ZIP archive.

### Example `curl`

```bash
curl -X POST http://localhost:8081/api/pdf-audio/convert \
  -F "file=@sample-urdu.pdf" \
  -F "voice=ur-PK-UzmaNeural" \
  -F "format=mp3"
```

## Note on Scanned Urdu PDFs

Apache PDFBox extracts embedded Unicode text. If an Urdu PDF consists of scanned images (no text layer), those pages are reported as `SKIPPED_EMPTY`. For scanned Nastaliq PDFs, add an OCR preprocessing step (such as Tesseract with `urd` traineddata) before passing the text to `UrduTtsProvider`.
