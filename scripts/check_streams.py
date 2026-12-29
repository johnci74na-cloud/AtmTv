#!/usr/bin/env python3
"""Best-effort reachability check for configured HLS stream URLs."""
import concurrent.futures
import re
import urllib.error
import urllib.request
from pathlib import Path

source = Path("app/src/main/java/com/banglaworld/tv/MainActivity.kt").read_text(encoding="utf-8")
pattern = re.compile(r'TvChannel\\("([^"]+)",\\s*"([^"]+)",\\s*"([^"]+)",\\s*"([^"]+)"', re.S)
items = []
seen = set()
for name, country, category, url in pattern.findall(source):
    if url not in seen:
        seen.add(url)
        items.append((name, country, category, url))

def check(item):
    name, country, category, url = item
    req = urllib.request.Request(url, headers={
        "User-Agent": "Mozilla/5.0 BanglaWorldTV-StreamCheck/1.0",
        "Range": "bytes=0-4095",
        "Accept": "*/*",
    })
    try:
        with urllib.request.urlopen(req, timeout=12) as response:
            body = response.read(4096)
            status = response.status
            ctype = response.headers.get("Content-Type", "")
            text = body.lstrip().decode("utf-8", "ignore")
            valid_hls = "#EXTM3U" in text[:512]
            ok = 200 <= status < 300 and valid_hls
            return (name, status, "HLS playlist" if ok else "HTTP reachable, not confirmed HLS", url)
    except urllib.error.HTTPError as exc:
        return (name, exc.code, "HTTP error", url)
    except Exception as exc:
        return (name, "ERR", type(exc).__name__, url)

results = []
with concurrent.futures.ThreadPoolExecutor(max_workers=12) as pool:
    results = list(pool.map(check, items))

good = [r for r in results if isinstance(r[1], int) and 200 <= r[1] < 300 and r[2] == "HLS playlist"]
lines = ["## Stream URL reachability check", "", f"Checked {len(results)} unique configured URLs. This tests HTTP/HLS playlist access from GitHub Actions, not playback in Bangladesh or authorization.", "", "| Channel | Result | Detail |", "|---|---:|---|"]
for name, status, detail, url in results:
    lines.append(f"| {name} | {status} | {detail} |")
lines += ["", f"**HLS playlist responses: {len(good)} / {len(results)}**", "", "A reachable playlist may still fail during playback because of geo-blocking, expired tokens, CORS/referrer requirements, codecs, or downstream segment failures."]
Path("stream-check-summary.md").write_text("\\n".join(lines), encoding="utf-8")
print("\\n".join(lines))
