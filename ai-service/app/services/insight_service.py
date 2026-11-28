"""
Statistics -> chart series, map points and plain-language insights (en/hi/ta).
Everything is transparent arithmetic (means, z-scores) so any sentence can be traced to numbers.
"""
import numpy as np
import pandas as pd

from app.i18n import t, var_name

COLUMN = {"temperature": "temperature_c", "salinity": "salinity_psu", "pressure": "pressure_dbar"}
UNIT = {"temperature": "°C", "salinity": " PSU", "pressure": " dbar"}


def _f(x, nd=2):
    """float for JSON: None for NaN/None."""
    if x is None or (isinstance(x, float) and np.isnan(x)):
        return None
    return round(float(x), nd)


def _frame(rows: list[dict]) -> pd.DataFrame:
    df = pd.DataFrame(rows)
    df["profile_date"] = pd.to_datetime(df["profile_date"])
    return df


def build_chart_series(rows: list[dict]) -> list[dict]:
    """Monthly means of temperature/salinity/pressure, ready for Chart.js."""
    if not rows:
        return []
    df = _frame(rows)
    df["month"] = df["profile_date"].dt.strftime("%Y-%m")
    g = df.groupby("month").agg(temperature=("temperature_c", "mean"), salinity=("salinity_psu", "mean"),
                                pressure=("pressure_dbar", "mean")).reset_index().sort_values("month")
    return [{"label": r.month, "temperature": _f(r.temperature), "salinity": _f(r.salinity), "pressure": _f(r.pressure)}
            for r in g.itertuples()]


def build_depth_series(rows: list[dict]) -> list[dict]:
    """Mean temperature/salinity per depth level (label is the depth in metres)."""
    if not rows:
        return []
    df = pd.DataFrame(rows)
    g = df.groupby("depth_m").agg(temperature=("temperature_c", "mean"), salinity=("salinity_psu", "mean")).reset_index().sort_values("depth_m")
    return [{"label": f"{r.depth_m:g} m", "depth": _f(r.depth_m, 1), "temperature": _f(r.temperature), "salinity": _f(r.salinity)}
            for r in g.itertuples()]


def build_map_points(rows: list[dict], variable: str) -> list[dict]:
    """One point per float: its most recent profile in the selection."""
    col = COLUMN.get(variable, "temperature_c")
    best: dict[str, dict] = {}
    for m in rows:
        cur = best.get(m["wmo_id"])
        if cur is None or m["profile_date"] > cur["profile_date"]:
            best[m["wmo_id"]] = m
    return [{"wmoId": w, "lat": float(d["latitude"]), "lon": float(d["longitude"]),
             "value": _f(d[col]), "date": str(d["profile_date"])} for w, d in best.items()]


def trend_insight(rows: list[dict], variable: str, region_label: str, lang: str = "en") -> str:
    col, unit = COLUMN.get(variable, "temperature_c"), UNIT.get(variable, "")
    if not rows:
        return t("no_data", lang, region=region_label)
    df = _frame(rows)
    df["year"] = df["profile_date"].dt.year
    yearly = df.groupby("year")[col].mean().sort_index()
    overall = round(float(df[col].mean()), 2)
    v = var_name(variable, lang)
    if len(yearly) >= 2:
        delta = float(yearly.iloc[-1] - yearly.iloc[-2])
        return t("trend", lang, var=v, region=region_label, overall=overall, unit=unit,
                 dir=t("dir_up" if delta >= 0 else "dir_down", lang), delta=abs(round(delta, 2)),
                 year=int(yearly.index[-1]), prev=int(yearly.index[-2]),
                 pv=round(float(yearly.iloc[-2]), 2), cv=round(float(yearly.iloc[-1]), 2))
    return t("trend_single", lang, var=v, region=region_label, avg=overall, unit=unit)


def compare_years_insight(rows: list[dict], variable: str, region_label: str, years: list[int], lang: str = "en"):
    """Returns (sentence, chart_series) comparing the first and last requested years."""
    col, unit = COLUMN.get(variable, "temperature_c"), UNIT.get(variable, "")
    y1, y2 = years[0], years[-1]
    if not rows:
        return t("no_data", lang, region=region_label), []
    df = _frame(rows)
    df["year"] = df["profile_date"].dt.year
    a1, a2 = df.loc[df["year"] == y1, col].mean(), df.loc[df["year"] == y2, col].mean()
    chart = [{"label": str(y1), variable: _f(a1)}, {"label": str(y2), variable: _f(a2)}]
    if pd.isna(a1) or pd.isna(a2):
        return t("compare_missing", lang, region=region_label, y1=y1, y2=y2), chart
    delta = float(a2 - a1)
    pct = abs(delta) / abs(a1) * 100 if a1 else 0.0
    return t("compare", lang, region=region_label, var=var_name(variable, lang),
             dir=t("dir_up" if delta >= 0 else "dir_down", lang), a1=round(float(a1), 2), a2=round(float(a2), 2),
             y1=y1, y2=y2, delta=abs(round(delta, 2)), pct=round(pct, 1), unit=unit), chart


def depth_profile_insight(series: list[dict], variable: str, region_label: str, lang: str = "en") -> str:
    key = "salinity" if variable == "salinity" else "temperature"
    pts = [p for p in series if p.get(key) is not None]
    if len(pts) < 2:
        return t("no_data", lang, region=region_label)
    steepest, best = (pts[0], pts[1]), 0.0
    for a, b in zip(pts, pts[1:]):
        dz = b["depth"] - a["depth"]
        if dz > 0 and abs(b[key] - a[key]) / dz > best:
            best, steepest = abs(b[key] - a[key]) / dz, (a, b)
    return t("depth_profile", lang, region=region_label, var=var_name(key, lang), unit=UNIT[key],
             top=pts[0][key], top_d=f"{pts[0]['depth']:g}", bottom=pts[-1][key], bottom_d=f"{pts[-1]['depth']:g}",
             s1=f"{steepest[0]['depth']:g}", s2=f"{steepest[1]['depth']:g}")


def detect_anomalies(rows: list[dict], variable: str, z_threshold: float = 2.0, lang: str = "en") -> dict | None:
    """Flags months whose mean deviates >= z_threshold standard deviations from the mean of monthly means."""
    col = COLUMN.get(variable, "temperature_c")
    if len(rows) < 6:
        return None
    df = _frame(rows)
    monthly = df.groupby(df["profile_date"].dt.strftime("%Y-%m"))[col].mean()
    if len(monthly) < 3:
        return None
    mu, sigma = monthly.mean(), monthly.std(ddof=0)
    if not sigma or np.isnan(sigma):
        return None
    z = (monthly - mu) / sigma
    flagged = z[z.abs() >= z_threshold]
    if flagged.empty:
        return None
    pts = [{"month": m, "value": _f(monthly[m]), "z_score": _f(zv)} for m, zv in flagged.items()]
    return {"detected": True, "count": len(pts), "points": pts,
            "explanation": t("anomaly", lang, count=len(pts), var=var_name(variable, lang), thr=z_threshold)}
