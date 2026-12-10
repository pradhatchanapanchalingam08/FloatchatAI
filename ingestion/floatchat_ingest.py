
#!/usr/bin/env python3
"""
FloatChat ARGO data ingestion CLI.

Downloads real ARGO profiles from Argovis, converts them into
FloatChat CSV format, and uploads them to the backend.

CSV columns:
wmo_id,cycle,date,latitude,longitude,depth_m,
pressure_dbar,temperature_c,salinity_psu
"""

import os
import argparse
import csv
import io
import json
import sys
import urllib.error
import urllib.parse
import urllib.request
import uuid

from datetime import datetime, timedelta


DEFAULT_ARGOVIS = "https://argovis-api.colorado.edu"

STANDARD_LEVELS = [
    0, 10, 20, 50, 100, 150, 200,
    300, 400, 500, 750, 1000, 1500, 2000
]

CSV_HEADER = [
    "wmo_id",
    "cycle",
    "date",
    "latitude",
    "longitude",
    "depth_m",
    "pressure_dbar",
    "temperature_c",
    "salinity_psu"
]


# --------------------------------------------------
# DATA CONVERSION
# --------------------------------------------------

def pressure_to_depth(pressure_dbar: float) -> float:
    return round(pressure_dbar / 1.019, 1)


def _is_num(x):
    return (
        isinstance(x, (int, float))
        and x == x
        and abs(x) != float("inf")
    )


def profile_to_rows(doc: dict, fallback_cycle: int = 0) -> list:

    try:
        lon, lat = doc["geolocation"]["coordinates"][:2]

        date = str(doc["timestamp"])[:10]

        names = [
            str(n).lower()
            for n in doc["data_info"][0]
        ]

        table = doc["data"]

        col = {
            n: table[i]
            for i, n in enumerate(names)
            if i < len(table)
        }

        pres = col["pressure"]
        temp = col.get("temperature")
        sal = col.get("salinity")

        if sal is None:
            sal = col.get("psal")

    except (KeyError, IndexError, TypeError):
        return []

    if temp is None or sal is None:
        return []

    meta = doc.get("metadata")

    platform = (
        meta[0]
        if isinstance(meta, list) and meta
        else str(doc.get("_id", "")).split("_")[0]
    )

    platform = str(platform).split("_")[0]

    if "cycle_number" in doc and _is_num(doc["cycle_number"]):
        cycle = int(doc["cycle_number"])
    else:
        parts = str(doc.get("_id", "")).split("_")

        cycle = (
            int(parts[1])
            if len(parts) > 1 and parts[1].isdigit()
            else fallback_cycle
        )

    rows = []
    used = set()

    for level in STANDARD_LEVELS:

        best = None
        best_gap = None

        for i, p in enumerate(pres):

            if not (
                _is_num(p)
                and i < len(temp)
                and i < len(sal)
                and _is_num(temp[i])
                and _is_num(sal[i])
            ):
                continue

            gap = abs(p - level)
            tolerance = max(5.0, level * 0.1)

            if (
                gap <= tolerance
                and (best_gap is None or gap < best_gap)
            ):
                best = i
                best_gap = gap

        if best is not None and best not in used:

            used.add(best)

            rows.append([
                platform,
                cycle,
                date,
                round(lat, 4),
                round(lon, 4),
                pressure_to_depth(pres[best]),
                round(pres[best], 1),
                round(temp[best], 3),
                round(sal[best], 3)
            ])

    return rows


def profiles_to_csv(docs: list) -> tuple:

    buf = io.StringIO()

    writer = csv.writer(
        buf,
        lineterminator="\n"
    )

    writer.writerow(CSV_HEADER)

    converted = 0
    skipped = 0

    for n, doc in enumerate(docs):

        rows = profile_to_rows(
            doc,
            fallback_cycle=n
        )

        if rows:
            writer.writerows(rows)
            converted += 1
        else:
            skipped += 1

    return buf.getvalue(), converted, skipped


# --------------------------------------------------
# HTTP REQUEST
# --------------------------------------------------

def _http_get_json(url: str, headers: dict) -> list:

    req = urllib.request.Request(
        url,
        headers=headers
    )

    try:
        with urllib.request.urlopen(req, timeout=120) as response:
            return json.loads(
                response.read().decode("utf-8")
            )

    except urllib.error.HTTPError as e:
        details = e.read().decode(
            "utf-8",
            errors="replace"
        )

        raise SystemExit(
            f"Argovis HTTP error {e.code}: {details}"
        )

    except urllib.error.URLError as e:
        raise SystemExit(
            f"Could not connect to Argovis: {e}"
        )


# --------------------------------------------------
# ARGOVIS DATA FETCHING
# --------------------------------------------------

def fetch_argovis(
    base_url: str,
    api_key: str | None,
    start: str,
    end: str,
    bbox: tuple,
    fetch=_http_get_json
) -> list:

    headers = {
        "Accept": "application/json"
    }

    if api_key:
        headers["x-argokey"] = api_key

    lon_min, lon_max, lat_min, lat_max = bbox

    start_date = datetime.strptime(
        start, "%Y-%m-%d"
    ).date()

    end_date = datetime.strptime(
        end, "%Y-%m-%d"
    ).date()

    if start_date > end_date:
        raise SystemExit(
            "Error: start date must be before end date."
        )

    if not (-180 <= lon_min < lon_max <= 180):
        raise SystemExit(
            "Error: invalid longitude range."
        )

    if not (-90 <= lat_min < lat_max <= 90):
        raise SystemExit(
            "Error: invalid latitude range."
        )

    all_docs = {}

    def request_tile(s, e, west, east, south, north):

        polygon = [
            [west, south],
            [east, south],
            [east, north],
            [west, north],
            [west, south]
        ]

        params = {
            "startDate": f"{s}T00:00:00Z",
            "endDate": f"{e}T23:59:59Z",
            "polygon": json.dumps(polygon),
            "data": "pressure,temperature,salinity"
        }

        query = urllib.parse.urlencode(params)

        url = (
            f"{base_url.rstrip('/')}/argo?{query}"
        )

        docs = fetch(url, headers)

        if not isinstance(docs, list):
            raise SystemExit(
                "Unexpected Argovis response format."
            )

        for doc in docs:

            key = (
                doc.get("_id")
                or json.dumps(doc, sort_keys=True)
            )

            all_docs[key] = doc

    # One week at a time.
    # Only requested coordinates are downloaded.
    current = start_date

    while current <= end_date:

        week_end = min(
            current + timedelta(days=6),
            end_date
        )

        west = lon_min

        while west < lon_max:

            east = min(
                west + 60,
                lon_max
            )

            south = lat_min

            while south < lat_max:

                north = min(
                    south + 30,
                    lat_max
                )

                request_tile(
                    current.isoformat(),
                    week_end.isoformat(),
                    west,
                    east,
                    south,
                    north
                )

                print(
                    f"Fetched lon={west}:{east}, "
                    f"lat={south}:{north}, "
                    f"dates={current}:{week_end}, "
                    f"unique profiles={len(all_docs)}"
                )

                south = north

            west = east

        current = week_end + timedelta(days=1)

    return list(all_docs.values())


# --------------------------------------------------
# BACKEND UPLOAD
# --------------------------------------------------

def _post_json(url: str, payload: dict) -> dict:

    req = urllib.request.Request(
        url,
        data=json.dumps(payload).encode(),
        headers={
            "Content-Type": "application/json"
        }
    )

    with urllib.request.urlopen(
        req,
        timeout=30
    ) as response:

        return json.loads(
            response.read().decode()
        )


def build_multipart(fields, filename, file_bytes):

    boundary = "----floatchat" + uuid.uuid4().hex

    out = io.BytesIO()

    for key, value in fields.items():

        out.write(
            (
                f"--{boundary}\r\n"
                f'Content-Disposition: form-data; name="{key}"\r\n\r\n'
                f"{value}\r\n"
            ).encode()
        )

    out.write(
        (
            f"--{boundary}\r\n"
            f'Content-Disposition: form-data; name="file"; filename="{filename}"\r\n'
            f"Content-Type: text/csv\r\n\r\n"
        ).encode()
        + file_bytes
        + f"\r\n--{boundary}--\r\n".encode()
    )

    return out.getvalue(), (
        f"multipart/form-data; boundary={boundary}"
    )


def upload_csv(
    backend,
    email,
    password,
    path,
    name
):

    base = backend.rstrip("/")

    token_response = _post_json(
        f"{base}/auth/login",
        {
            "email": email,
            "password": password
        }
    )

    token = token_response["token"]

    with open(path, "rb") as file:
        body, content_type = build_multipart(
            {"name": name or path},
            os.path.basename(path),
            file.read()
        )

    req = urllib.request.Request(
        f"{base}/admin/datasets/upload",
        data=body,
        headers={
            "Content-Type": content_type,
            "Authorization": f"Bearer {token}"
        }
    )

    try:

        with urllib.request.urlopen(
            req,
            timeout=300
        ) as response:

            return json.loads(
                response.read().decode()
            )

    except urllib.error.HTTPError as e:

        raise SystemExit(
            f"Upload failed: HTTP {e.code} "
            f"{e.read().decode(errors='replace')}"
        )


# --------------------------------------------------
# COMMAND LINE
# --------------------------------------------------

def main(argv=None):

    parser = argparse.ArgumentParser(
        description=__doc__,
        formatter_class=argparse.RawDescriptionHelpFormatter
    )

    sub = parser.add_subparsers(
        dest="cmd",
        required=True
    )

    # ARGOVIS COMMAND

    a = sub.add_parser(
        "argovis",
        help="Download ARGO profiles"
    )

    a.add_argument("--start", required=True)
    a.add_argument("--end", required=True)

    for key in (
        "lon-min",
        "lon-max",
        "lat-min",
        "lat-max"
    ):
        a.add_argument(
            f"--{key}",
            type=float,
            required=True
        )

    a.add_argument("--out", required=True)

    a.add_argument(
        "--api-key",
        default=os.environ.get("ARGOVIS_API_KEY")
    )

    a.add_argument(
        "--base-url",
        default=DEFAULT_ARGOVIS
    )

    # UPLOAD COMMAND

    u = sub.add_parser(
        "upload",
        help="Upload CSV to FloatChat backend"
    )

    u.add_argument("csv")
    u.add_argument("--backend", required=True)
    u.add_argument("--email", required=True)
    u.add_argument("--password", required=True)
    u.add_argument("--name")

    args = parser.parse_args(argv)

    if args.cmd == "argovis":

        for date_value in (args.start, args.end):
            datetime.strptime(
                date_value,
                "%Y-%m-%d"
            )

        docs = fetch_argovis(
            args.base_url,
            args.api_key,
            args.start,
            args.end,
            (
                args.lon_min,
                args.lon_max,
                args.lat_min,
                args.lat_max
            )
        )

        csv_text, converted, skipped = profiles_to_csv(
            docs
        )

        with open(
            args.out,
            "w",
            encoding="utf-8",
            newline=""
        ) as file:

            file.write(csv_text)

        print("\nDownload completed.")
        print(f"Profiles fetched: {len(docs)}")
        print(f"Profiles converted: {converted}")
        print(f"Profiles skipped: {skipped}")
        print(f"CSV saved: {args.out}")

    elif args.cmd == "upload":

        result = upload_csv(
            args.backend,
            args.email,
            args.password,
            args.csv,
            args.name
        )

        print(
            f"Imported: {result.get('message')}"
        )

        for error in result.get("sampleErrors") or []:
            print("Rejected:", error)

    return 0


if __name__ == "__main__":
    sys.exit(main())
