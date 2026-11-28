"""
Short-horizon forecasting: ordinary least-squares trend through monthly means (numpy.polyfit), extrapolated.
Deliberately simple and explainable; swap `forecast` for SARIMA/Prophet behind the same signature if needed.
Ocean series are strongly seasonal, so a linear trend is a trend indicator, not a weather forecast.
"""
import numpy as np
import pandas as pd

from app.i18n import t, var_name

COLUMN = {"temperature": "temperature_c", "salinity": "salinity_psu"}
UNIT = {"temperature": "°C", "salinity": "PSU"}


def forecast(rows: list[dict], variable: str, horizon_months: int = 6, lang: str = "en") -> dict | None:
    if variable not in COLUMN:
        variable = "temperature"
    col = COLUMN[variable]
    if len(rows) < 6:
        return None
    df = pd.DataFrame(rows)
    df["profile_date"] = pd.to_datetime(df["profile_date"])
    monthly = df.groupby(df["profile_date"].dt.to_period("M"))[col].mean().sort_index()
    if len(monthly) < 4:
        return None

    x = np.arange(len(monthly))
    slope, intercept = np.polyfit(x, monthly.values, 1)
    last = monthly.index[-1]
    future_x = np.arange(len(monthly), len(monthly) + horizon_months)

    history = [{"label": str(p), "value": round(float(v), 2), "type": "historical"} for p, v in monthly.items()]
    fc = [{"label": str(last + i + 1), "value": round(float(slope * fx + intercept), 2), "type": "forecast"}
          for i, fx in enumerate(future_x)]
    per_year = round(float(slope * 12), 3)
    if variable == "temperature":
        dir_key = "dir_warming" if slope > 0 else "dir_cooling"
    else:
        dir_key = "dir_increasing" if slope > 0 else "dir_decreasing"
    return {
        "variable": variable, "history": history, "forecast": fc, "trend_per_year": per_year,
        "explanation": t("forecast", lang, n=len(monthly), var=var_name(variable, lang), dir=t(dir_key, lang),
                         rate=abs(per_year), unit=UNIT[variable], h=horizon_months),
    }
