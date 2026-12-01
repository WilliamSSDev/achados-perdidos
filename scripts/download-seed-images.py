"""Download the object photos selected through image search, keeping source URLs."""

import json
from pathlib import Path
from urllib.request import Request, urlopen

RESOURCE_DIR = Path(__file__).resolve().parents[1] / "src/main/resources/seed-data"
MAX_IMAGE_BYTES = 1_000_000


def image_extension(data):
    if data.startswith(b"\xff\xd8\xff"):
        return "jpg"
    if data.startswith(b"\x89PNG\r\n\x1a\n"):
        return "png"
    if data.startswith(b"RIFF") and data[8:12] == b"WEBP":
        return "webp"
    raise ValueError("The response is not a JPEG, PNG or WebP image.")


def main():
    sources = json.loads((RESOURCE_DIR / "image-sources.json").read_text(encoding="utf-8"))
    image_dir = RESOURCE_DIR / "images"
    image_dir.mkdir(parents=True, exist_ok=True)
    downloaded = []

    for source in sources:
        for candidate in source["candidates"]:
            try:
                request = Request(candidate["url"], headers={"User-Agent": "LostAndFoundSampleData/1.0"})
                with urlopen(request, timeout=25) as response:
                    data = response.read(MAX_IMAGE_BYTES + 1)
                if len(data) > MAX_IMAGE_BYTES:
                    raise ValueError("Image exceeds the one-megabyte app limit.")
                filename = source["key"] + "." + image_extension(data)
                (image_dir / filename).write_bytes(data)
                downloaded.append({"key": source["key"], "filename": filename, **candidate})
                print(f"Downloaded {filename}: {len(data)} bytes", flush=True)
                break
            except Exception as error:
                print(f"Could not download {source['key']}: {error}", flush=True)
        else:
            raise RuntimeError(f"No image could be downloaded for {source['key']}.")

    (RESOURCE_DIR / "downloaded-images.json").write_text(
        json.dumps(downloaded, ensure_ascii=False, indent=2) + "\n", encoding="utf-8"
    )


if __name__ == "__main__":
    main()
