#!/usr/bin/env python3
"""Best-effort HLS playlist and first-segment reachability check."""
import concurrent.futures
import re
import urllib.error
import urllib.parse
import urllib.request
from pathlib import Path

source = Path("app/src/main/java/com/banglaworld/tv/MainActivity.kt").read_text(encoding="utf-8")
pattern = re.compile(r'TvChannel\("([^"]+)",\s*"([^"]+)",\s*"([^"]+)",\s*"([^"]+)"', re.S)
items, seen = [], set()
for name, country, category, url in pattern.findall(source):
    if url not in seen:
        seen.add(url)
        items.append((name, country, category, url))

def get(url):
    req = urllib.request.Request(url, headers={
        "User-Agent": "Mozilla/5.0 BanglaWorldTV-StreamCheck/1.0",
        "Range": "bytes=0-2047",
        "Accept": "*/*",
    })
    with urllib.request.urlopen(req, timeout=12) as response:
        return response.status, response.read(2048)

def check_hls(url, depth=0):
    status, body = get(url)
    text = body.lstrip().decode("utf-8", "ignore")
    if "#EXTM3U" not in text[:512]:
        return False, f"HTTP {status}; response is not an HLS playlist"
    next_uri = next((line.strip() for line in text.splitlines() if line.strip() and not line.lstrip().startswith("#")), None)
    if not next_uri:
        return True, f"HTTP {status}; playlist reachable, no segment listed in sample"
    child = urllib.parse.urljoin(url, next_uri)
    if depth < 2 and (".m3u8" in urllib.parse.urlparse(child).path.lower() or next_uri.endswith(".m3u8")):
        return check_hls(child, depth + 1)
    try:
        seg_status, seg_body = get(child)
        if 200 <= seg_status < 300 and seg_body:
            return True, f"playlist HTTP {status}; first segment HTTP {seg_status}"
        return False, f"playlist HTTP {status}; segment HTTP {seg_status}"
    except Exception as exc:
        return False, f"playlist HTTP {status}; segment {type(exc).__name__}"

def check(item):
    name, country, category, url = item
    try:
        ok, detail = check_hls(url)
        return (name, "PASS" if ok else "FAIL", detail, url)
    except urllib.error.HTTPError as exc:
        return (name, "FAIL", f"HTTP {exc.code}", url)
    except Exception as exc:
        return (name, "FAIL", type(exc).__name__, url)

with concurrent.futures.ThreadPoolExecutor(max_workers=10) as pool:
    results = list(pool.map(check, items))

passed = [r for r in results if r[1] == "PASS"]
lines = [
    "## Stream URL check report",
    "",
    f"Checked {len(results)} unique configured URLs from GitHub Actions. PASS means the HLS playlist and a sample first segment were reachable from the runner; it does not guarantee playback in Bangladesh or confirm distribution rights.",
    "",
    "| Channel | Status | Test detail |",
    "|---|---|---|",
]
for name, status, detail, url in results:
    lines.append(f"| {name} | {status} | {detail} |")
lines += [
    "",
    f"**Passed: {len(passed)} / {len(results)}**",
    "",
    "Regional blocking, expiring tokens, request headers, codecs, and later segment failures may still prevent playback on a user's device.",
]
Path("stream-check-summary.md").write_text("\n".join(lines), encoding="utf-8")
print("\n".join(lines))
