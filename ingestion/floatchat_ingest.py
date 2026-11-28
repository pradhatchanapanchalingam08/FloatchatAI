#!/usr/bin/env python3
"""
FloatChat data ingestion CLI - pure standard library (no pip install needed).

Real ARGO data enters FloatChat through ONE write path: the backend's validated CSV import
(POST /api/admin/datasets/upload). This tool produces that CSV from public sources and uploads it.

  # 1) Pull profiles from the Argovis API for a box + date range, save as CSV, review it
  python floatchat_ingest.py argovis --start 2025-01-01 --end 2025-03-01 \
        --lon-min 78 --lon-max 90 --lat-min 5 --lat-max 20 --out bob.csv --api-key $ARGOVIS_KEY

  # 2) Upload any CSV in FloatChat format to a running backend (admin credentials required)
  python floatchat_ingest.py upload bob.csv --backend http://localhost:8080/api \
        --email admin@example.org --password '***' --name "Bay of Bengal Q1 2025"

CSV columns: wmo_id,cycle,date,latitude,longitude,depth_m,pressure_dbar,temperature_c,salinity_psu

NOTE on the Argovis connector: the response parsing follows the documented Argovis v2 `/argo` profile
shape (geolocation, timestamp, data + data_info) and is unit-tested against a fixture of that shape.
It has NOT been run against the live service from the development sandbox (no network), so do a small
first run, inspect the CSV, then upload. Always check Argovis' current API docs and usage terms.
"""
import argparse
import csv
import io
import json
import sys
import urllib.error
import urllib.parse
import urllib.request
import uuid
from datetime import datetime

DEFAULT_ARGOVIS = "https://argovis-api.colorado.edu"
# Standard reporting levels (dbar). Native Argo profiles have hundreds of levels; keeping the standard
# levels keeps the database compact while preserving the vertical structure.
STANDARD_LEVELS = [0, 10, 20, 50, 100, 150, 200, 300, 400, 500, 750, 1000, 1500, 2000]
CSV_HEADER = ["wmo_id", "cycle", "date", "latitude", "longitude", "depth_m", "pressure_dbar", "temperature_c", "salinity_psu"]


# ------------------------------------------------------------------ conversion (pure, tested)

def pressure_to_depth(pressure_dbar: float) -> float:
    """Approximate depth in metres (1 dbar ~ 0.981 m near the surface). Adequate for visualisation."""
    return round(pressure_dbar / 1.019, 1)


def _is_num(x) -> bool:
    return isinstance(x, (int, float)) and x == x and abs(x) != float("inf")


def profile_to_rows(doc: dict, fallback_cycle: int = 0) -> list[list]:
    """Convert ONE Argovis profile document into CSV rows at the standard pressure levels."""
    try:
        lon, lat = doc["geolocation"]["coordinates"][:2]
        date = str(doc["timestamp"])[:10]
        names = [str(n).lower() for n in doc["data_info"][0]]
        table = doc["data"]
        col = {n: table[i] for i, n in enumerate(names) if i < len(table)}
        pres, temp = col["pressure"], col.get("temperature")
        sal = col.get("salinity") or col.get("psal")
    except (KeyError, IndexError, TypeError):
        return []
    if temp is None or sal is None:
        return []

    meta = doc.get("metadata")
    platform = meta[0] if isinstance(meta, list) and meta else str(doc.get("_id", "")).split("_")[0]
    platform = str(platform).split("_")[0]
    if "cycle_number" in doc and _is_num(doc["cycle_number"]):
        cycle = int(doc["cycle_number"])
    else:
        parts = str(doc.get("_id", "")).split("_")
        cycle = int(parts[1]) if len(parts) > 1 and parts[1].isdigit() else fallback_cycle

    rows, used = [], set()
    for level in STANDARD_LEVELS:
        best, best_gap = None, None
        for i, p in enumerate(pres):
            if not (_is_num(p) and i < len(temp) and i < len(sal) and _is_num(temp[i]) and _is_num(sal[i])):
                continue
            gap = abs(p - level)
            tolerance = max(5.0, level * 0.1)             # nearest sample within 10% (min 5 dbar)
            if gap <= tolerance and (best_gap is None or gap < best_gap):
                best, best_gap = i, gap
        if best is not None and best not in used:
            used.add(best)
            rows.append([platform, cycle, date, round(lat, 4), round(lon, 4), pressure_to_depth(pres[best]),
                         round(pres[best], 1), round(temp[best], 3), round(sal[best], 3)])
    return rows


def profiles_to_csv(docs: list[dict]) -> tuple[str, int, int]:
    """-> (csv_text, profiles_converted, profiles_skipped)"""
    buf = io.StringIO()
    w = csv.writer(buf, lineterminator="\n")
    w.writerow(CSV_HEADER)
    ok = skipped = 0
    for n, doc in enumerate(docs):
        rows = profile_to_rows(doc, fallback_cycle=n)
        if rows:
            w.writerows(rows)
            ok += 1
        else:
            skipped += 1
    return buf.getvalue(), ok, skipped


# ------------------------------------------------------------------ network (thin, injectable)

def _http_get_json(url: str, headers: dict) -> list:
    req = urllib.request.Request(url, headers=headers)
    with urllib.request.urlopen(req, timeout=120) as r:      # noqa: S310 - operator-supplied https URL
        return json.loads(r.read().decode("utf-8"))


def fetch_argovis(base_url: str, api_key: str | None, start: str, end: str, bbox: tuple, fetch=_http_get_json) -> list[dict]:
    lon_min, lon_max, lat_min, lat_max = bbox
    polygon = [[lon_min, lat_min], [lon_max, lat_min], [lon_max, lat_max], [lon_min, lat_max], [lon_min, lat_min]]
    qs = urllib.parse.urlencode({
        "startDate": f"{start}T00:00:00Z", "endDate": f"{end}T00:00:00Z",
        "polygon": json.dumps(polygon), "data": "pressure,temperature,salinity",
    })
    headers = {"Accept": "application/json"}
    if api_key:
        headers["x-argokey"] = api_key
    return fetch(f"{base_url.rstrip('/')}/argo?{qs}", headers)


def _post_json(url: str, payload: dict) -> dict:
    req = urllib.request.Request(url, data=json.dumps(payload).encode(), headers={"Content-Type": "application/json"})
    with urllib.request.urlopen(req, timeout=30) as r:       # noqa: S310
        return json.loads(r.read().decode())


def build_multipart(fields: dict, filename: str, file_bytes: bytes) -> tuple[bytes, str]:
    boundary = "----floatchat" + uuid.uuid4().hex
    out = io.BytesIO()
    for k, v in fields.items():
        out.write(f'--{boundary}\r\nContent-Disposition: form-data; name="{k}"\r\n\r\n{v}\r\n'.encode())
    out.write(f'--{boundary}\r\nContent-Disposition: form-data; name="file"; filename="{filename}"\r\n'
              f"Content-Type: text/csv\r\n\r\n".encode() + file_bytes + f"\r\n--{boundary}--\r\n".encode())
    return out.getvalue(), f"multipart/form-data; boundary={boundary}"


def upload_csv(backend: str, email: str, password: str, path: str, name: str | None) -> dict:
    base = backend.rstrip("/")
    token = _post_json(f"{base}/auth/login", {"email": email, "password": password})["token"]
    with open(path, "rb") as fh:
        body, ctype = build_multipart({"name": name or path}, path.split("/")[-1], fh.read())
    req = urllib.request.Request(f"{base}/admin/datasets/upload", data=body,
                                 headers={"Content-Type": ctype, "Authorization": f"Bearer {token}"})
    try:
        with urllib.request.urlopen(req, timeout=300) as r:  # noqa: S310
            return json.loads(r.read().decode())
    except urllib.error.HTTPError as e:
        raise SystemExit(f"Upload failed: HTTP {e.code} {e.read().decode(errors='replace')}")


# ------------------------------------------------------------------ CLI

def main(argv=None) -> int:
    ap = argparse.ArgumentParser(description=__doc__, formatter_class=argparse.RawDescriptionHelpFormatter)
    sub = ap.add_subparsers(dest="cmd", required=True)

    a = sub.add_parser("argovis", help="download profiles from Argovis and write a FloatChat CSV")
    a.add_argument("--start", required=True); a.add_argument("--end", required=True)
    for k in ("lon-min", "lon-max", "lat-min", "lat-max"):
        a.add_argument(f"--{k}", type=float, required=True)
    a.add_argument("--out", required=True); a.add_argument("--api-key"); a.add_argument("--base-url", default=DEFAULT_ARGOVIS)

    u = sub.add_parser("upload", help="upload a FloatChat CSV to the backend (admin)")
    u.add_argument("csv"); u.add_argument("--backend", required=True); u.add_argument("--email", required=True)
    u.add_argument("--password", required=True); u.add_argument("--name")

    args = ap.parse_args(argv)
    if args.cmd == "argovis":
        for d in (args.start, args.end):
            datetime.strptime(d, "%Y-%m-%d")
        docs = fetch_argovis(args.base_url, args.api_key, args.start, args.end,
                             (args.lon_min, args.lon_max, args.lat_min, args.lat_max))
        text, ok, skipped = profiles_to_csv(docs)
        with open(args.out, "w", encoding="utf-8", newline="") as fh:
            fh.write(text)
        print(f"{len(docs)} profiles fetched: {ok} converted, {skipped} skipped (missing T/S/pressure). Wrote {args.out}")
    else:
        res = upload_csv(args.backend, args.email, args.password, args.csv, args.name)
        print(f"Imported: {res.get('message')}")
        for e in res.get("sampleErrors") or []:
            print("  rejected:", e)
    return 0


if __name__ == "__main__":
    sys.exit(main())
