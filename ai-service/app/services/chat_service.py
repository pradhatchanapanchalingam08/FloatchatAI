
"""
Chat pipeline:
parse -> fetch from DataSource -> compute insight -> phrase.

Knowledge questions are answered directly without querying the database.
Data-related questions continue using the existing ARGO database pipeline.
"""

from app.i18n import LANGS, t
from app.nlu.intent_parser import ParsedQuery, parse_query
from app.services import insight_service, llm_adapter, prediction_service

EXAMPLES = (
    "Show sea temperature near Chennai",
    "Compare Bay of Bengal temperatures between 2023 and 2025"
)


def _empty(
    intent: str,
    text: str,
    lang: str,
    region_label: str,
    question: str
) -> dict:
    return {
        "intent": intent,
        "answer_text": llm_adapter.generate_answer(
            question, intent, region_label, text, lang
        ),
        "insight_text": text,
        "chart_series": [],
        "map_points": [],
        "anomaly": None,
        "prediction": None
    }


def answer(ds, message: str, language: str = "en") -> dict:

    lang = language if language in LANGS else "en"

    # First identify general educational questions.
    p: ParsedQuery = parse_query(message)

    # Knowledge questions must not access the ARGO database.
    if p.intent == "knowledge":
        return _empty(
            "knowledge",
            "",
            lang,
            t("all_regions", lang),
            message
        )

    # Parse again with known database regions for data queries.
    p = parse_query(message, ds.region_names())

    latest = ds.latest_year()

    # Resolve relative and missing years.
    years = list(p.years)

    if latest is not None:
        if p.relative == "latest" and not years:
            years = [latest]

        elif p.relative == "previous" and not years:
            years = [latest - 1]

        if p.intent == "compare_years" and len(years) < 2:
            years = (
                [latest - 1, latest]
                if not years
                else sorted({years[0], latest})
            )

    year_from, year_to = (
        (min(years), max(years)) if years else (None, None)
    )

    if p.intent != "compare_years" and len(years) == 1:
        year_from = year_to = years[0]

    region_label = (
        t("label_float", lang, fid=p.float_id)
        if p.float_id
        else p.region_name or t("all_regions", lang)
    )

    common = dict(
        region=p.region_name,
        year_from=year_from,
        year_to=year_to,
        min_depth=p.min_depth,
        max_depth=p.max_depth,
        float_id=p.float_id
    )

    chart: list[dict] = []
    points: list[dict] = []
    anomaly = None
    prediction = None

    if p.intent == "help":

        return _empty(
            "help",
            t("help", lang, ex1=EXAMPLES[0], ex2=EXAMPLES[1]),
            lang,
            region_label,
            message
        )

    elif p.intent == "float_lookup":

        floats = ds.get_floats(region=p.region_name)

        points = [
            {
                "wmoId": f["wmo_id"],
                "lat": f["lat"],
                "lon": f["lon"],
                "value": None,
                "date": (
                    str(f["last_report"])
                    if f.get("last_report")
                    else None
                ),
                "status": f["status"]
            }
            for f in floats
        ]

        active = sum(
            1 for f in floats if f["status"] == "ACTIVE"
        )

        insight = (
            t(
                "floats",
                lang,
                active=active,
                total=len(floats),
                region=region_label
            )
            if floats
            else t("floats_none", lang, region=region_label)
        )

    elif p.intent == "compare_years":

        rows = ds.get_measurements(**common)

        if years:
            insight, chart = insight_service.compare_years_insight(
                rows, p.variable, region_label, years, lang
            )
        else:
            insight = t("no_data", lang, region=region_label)

        points = insight_service.build_map_points(
            rows, p.variable
        )

    elif p.intent == "prediction":

        rows = ds.get_measurements(
            region=p.region_name,
            float_id=p.float_id
        )

        prediction = prediction_service.forecast(
            rows, p.variable, 6, lang
        )

        if prediction:

            insight = prediction["explanation"]

            chart = [
                {
                    "label": x["label"],
                    (
                        p.variable
                        if p.variable in ("temperature", "salinity")
                        else "temperature"
                    ): x["value"],
                    "type": x["type"]
                }
                for x in (
                    prediction["history"] + prediction["forecast"]
                )
            ]

        else:

            insight = t(
                "forecast_none",
                lang,
                var=t(f"var_{p.variable}", lang),
                region=region_label
            )

    elif p.intent == "anomaly_detection":

        rows = ds.get_measurements(
            region=p.region_name,
            float_id=p.float_id
        )

        anomaly = insight_service.detect_anomalies(
            rows, p.variable, lang=lang
        )

        chart = insight_service.build_chart_series(rows)

        points = insight_service.build_map_points(
            rows, p.variable
        )

        insight = (
            anomaly["explanation"]
            if anomaly
            else t(
                "anomaly_none",
                lang,
                var=t(f"var_{p.variable}", lang),
                region=region_label
            )
        )

    elif p.intent == "depth_profile":

        rows = ds.get_measurements(**common)

        chart = insight_service.build_depth_series(rows)

        points = insight_service.build_map_points(
            rows, p.variable
        )

        insight = insight_service.depth_profile_insight(
            chart, p.variable, region_label, lang
        )

    else:

        # Temperature, salinity and pressure lookups.
        rows = ds.get_measurements(**common)

        chart = insight_service.build_chart_series(rows)

        points = insight_service.build_map_points(
            rows, p.variable
        )

        insight = (
            t("float_unknown", lang, fid=p.float_id)
            if not rows and p.float_id
            else insight_service.trend_insight(
                rows, p.variable, region_label, lang
            )
        )

    return {
        "intent": p.intent,
        "answer_text": llm_adapter.generate_answer(
            message, p.intent, region_label, insight, lang
        ),
        "insight_text": insight,
        "chart_series": chart,
        "map_points": points,
        "anomaly": anomaly,
        "prediction": prediction
    }
