"""
Smart recommendations: data-driven suggested questions. Looks at each region's data and proposes the
follow-ups most likely to be interesting (largest warming, salinity extremes, anomalies, inactive floats).
Every suggestion is phrased so the chat parser can answer it.
"""
from collections import defaultdict

import pandas as pd

from app.services import insight_service


def recommendations(ds, limit: int = 6) -> list[str]:
    out: list[str] = []
    latest = ds.latest_year()
    regions = ds.region_names()
    if latest is None or not regions:
        return ["Show sea temperature near Chennai", "Show salinity in Arabian Sea"]

    warming: list[tuple[float, str]] = []
    salinity: list[tuple[float, str]] = []
    anomalous: list[str] = []
    for region in regions:
        rows = ds.get_measurements(region=region, year_from=latest - 1)
        if not rows:
            continue
        df = pd.DataFrame(rows)
        df["year"] = pd.to_datetime(df["profile_date"]).dt.year
        yearly = df.groupby("year")["temperature_c"].mean()
        if len(yearly) >= 2:
            warming.append((float(yearly.iloc[-1] - yearly.iloc[-2]), region))
        salinity.append((float(df["salinity_psu"].mean()), region))
        if insight_service.detect_anomalies(ds.get_measurements(region=region), "temperature"):
            anomalous.append(region)

    if warming:
        delta, region = max(warming)
        out.append(f"Compare {region} temperatures between {latest - 1} and {latest}")
        out.append(f"Predict temperature for {region}")
    if salinity:
        out.append(f"Show salinity in {max(salinity)[1]}")
    for region in anomalous[:1]:
        out.append(f"Any temperature anomalies in {region}?")
    inactive = [f for f in ds.get_floats() if f["status"] != "ACTIVE" and f.get("region")]
    if inactive:
        region = pd.Series([f["region"] for f in inactive]).mode().iloc[0]
        out.append(f"Which ARGO floats were active near {region}?")
    out.append(f"Show temperature depth profile for {regions[0]}")

    seen, unique = set(), []
    for s in out:
        if s not in seen:
            seen.add(s)
            unique.append(s)
    return unique[:limit]
