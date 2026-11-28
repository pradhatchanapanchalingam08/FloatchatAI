"""In-memory DataSource used by tests and offline demos; mirrors SqlDataSource semantics."""
from datetime import date


class InMemoryDataSource:
    def __init__(self, regions: list[dict], floats: list[dict], measurements: list[dict]):
        """regions: {name, oceanBasin, centerLat, centerLon, bounds}; floats/measurements carry a 'region' key."""
        self._regions, self._floats, self._m = regions, floats, measurements

    def region_names(self) -> list[str]:
        return sorted(r["name"] for r in self._regions)

    def region_details(self) -> list[dict]:
        return list(self._regions)

    def latest_year(self) -> int | None:
        return max((m["profile_date"].year for m in self._m), default=None)

    def get_measurements(self, region=None, year_from=None, year_to=None, min_depth=None, max_depth=None, float_id=None):
        out = []
        for m in self._m:
            d: date = m["profile_date"]
            if region and m["region"] != region: continue
            if float_id and m["wmo_id"] != float_id: continue
            if year_from and d.year < year_from: continue
            if year_to and d.year > year_to: continue
            if min_depth is not None and m["depth_m"] < min_depth: continue
            if max_depth is not None and m["depth_m"] > max_depth: continue
            out.append(m)
        return sorted(out, key=lambda m: m["profile_date"])

    def get_floats(self, region=None, status=None):
        return [f for f in self._floats
                if (not region or f["region"] == region) and (not status or f["status"] == status.upper())]
