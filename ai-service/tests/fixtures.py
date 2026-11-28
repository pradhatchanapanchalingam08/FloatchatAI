"""Synthetic ARGO dataset with a KNOWN warming signal: 2023 -> 2025 is exactly +1.2 C everywhere."""
import random
import sys
import os
from datetime import date

sys.path.insert(0, os.path.join(os.path.dirname(__file__), ".."))
from app.data.memory import InMemoryDataSource  # noqa: E402

REGIONS = {"Near Chennai Coast": (13.0, 80.3, 29.5, 33.8), "Bay of Bengal": (13.0, 88.0, 28.8, 33.5),
           "Arabian Sea": (15.0, 65.0, 27.5, 36.2)}
OFFSET = {2023: 0.0, 2024: 0.6, 2025: 1.2}


def build(anomaly_region: str | None = None) -> InMemoryDataSource:
    rnd = random.Random(7)
    regions = [{"name": n, "oceanBasin": "Indian Ocean", "centerLat": v[0], "centerLon": v[1],
                "bounds": {"minLat": v[0] - 5, "maxLat": v[0] + 5, "minLon": v[1] - 5, "maxLon": v[1] + 5}}
               for n, v in REGIONS.items()]
    floats, meas = [], []
    wmo = 2900000
    for name, (lat, lon, t0, s0) in REGIONS.items():
        for i in range(3):
            wmo += 7
            status = "INACTIVE" if i == 2 else "ACTIVE"
            floats.append({"wmo_id": str(wmo), "status": status, "lat": lat + i * 0.1, "lon": lon, "last_report": date(2025, 12, 5), "region": name})
            for year, off in OFFSET.items():
                for month in range(1, 13):
                    spike = 9.0 if (anomaly_region == name and year == 2024 and month == 6) else 0.0
                    for depth in (0, 50, 100, 200, 500):
                        meas.append({"wmo_id": str(wmo), "region": name, "profile_date": date(year, month, 15),
                                     "latitude": lat + i * 0.1, "longitude": lon, "depth_m": float(depth),
                                     "pressure_dbar": depth * 1.019,
                                     "temperature_c": t0 + off + spike - depth * 0.018 + rnd.uniform(-0.05, 0.05),
                                     "salinity_psu": s0 + depth * 0.0007 + rnd.uniform(-0.02, 0.02)})
    return InMemoryDataSource(regions, floats, meas)
