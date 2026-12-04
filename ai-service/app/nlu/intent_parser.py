
"""
Deterministic intent/entity parser for ARGO questions.
Supports English, Hindi and Tamil keywords.

Extracts:
- Intent
- Region
- Variable
- Years
- Float WMO ID
- Depth band
"""

import re
from dataclasses import dataclass, field

from app.nlu.regions import resolve_region


VARIABLE_KEYWORDS = {
    "temperature": [
        "temperature", "temp", "warm", "cooling", "heat",
        "வெப்பநிலை", "तापमान"
    ],
    "salinity": [
        "salinity", "salt", "saline",
        "உப்புத்தன்மை", "உப்பு", "लवणता", "नमक"
    ],
    "pressure": [
        "pressure", "அழுத்தம்", "दबाव"
    ],
}

COMPARE_KW = [
    "compare", "comparison", "versus", " vs ",
    "difference", "change", "between",
    "ஒப்பிடு", "तुलना"
]

FLOAT_KW = [
    "float", "floats", "buoy", "instrument",
    "active", "மிதவை", "फ्लोट"
]

LISTING_KW = [
    "which", "list", "how many",
    "show floats", "all floats"
]

KNOWLEDGE_KW = [
    "what is", "what are",
    "how does", "how do",
    "explain", "define",
    "meaning of", "describe",
    "how it works", "how does it work",
    "என்றால் என்ன", "எப்படி செயல்படுகிறது",
    "क्या है", "कैसे काम करता है"
]

PREDICT_KW = [
    "predict", "forecast", "projection",
    "will be", "next year", "future",
    "கணிப்பு", "भविष्यवाणी", "पूर्वानुमान"
]

ANOMALY_KW = [
    "anomaly", "anomalies", "unusual",
    "abnormal", "spike", "outlier",
    "முரண்பாடு", "विसंगति"
]

PROFILE_KW = [
    "profile", "vertical", "by depth",
    "with depth", "thermocline", "depth profile",
    "ஆழ", "गहराई"
]

YEAR_RE = re.compile(r"\b((?:19|20)\d{2})\b")
FLOAT_ID_RE = re.compile(r"\b(\d{7})\b")

DEPTH_RE = re.compile(
    r"(?:(at|near|around|about|within|upto|up to|above|under|below|deeper than)\s*)?"
    r"(\d{2,4})\s*(?:m|meters|metres)\b",
    re.I
)


@dataclass
class ParsedQuery:
    intent: str
    region_name: str | None
    variable: str
    variable_explicit: bool = False
    years: list[int] = field(default_factory=list)
    relative: str | None = None
    float_id: str | None = None
    min_depth: float | None = None
    max_depth: float | None = None
    raw_text: str = ""


def _has(text: str, words: list[str]) -> bool:
    return any(word in text for word in words)


def _variable(lowered: str) -> tuple[str, bool]:
    for variable, keywords in VARIABLE_KEYWORDS.items():
        if _has(lowered, keywords):
            return variable, True

    return "temperature", False


def _depth_band(text: str) -> tuple[float | None, float | None]:

    if re.search(r"\bsurface\b", text, re.I):
        return 0.0, 10.0

    match = DEPTH_RE.search(text)

    if not match:
        return None, None

    qualifier = (match.group(1) or "").lower()
    value = float(match.group(2))

    if qualifier in ("within", "upto", "up to", "above"):
        return None, value

    if qualifier in ("under", "below", "deeper than"):
        return value, None

    return max(0.0, value - 50.0), value + 50.0


def parse_query(
    text: str,
    known_regions: list[str] | None = None
) -> ParsedQuery:

    lowered = " " + text.lower() + " "

    region = resolve_region(text, known_regions)
    variable, explicit = _variable(lowered)

    years = sorted({
        int(year) for year in YEAR_RE.findall(text)
    })

    fid = FLOAT_ID_RE.search(text)

    min_d, max_d = _depth_band(text)

    relative = None

    if (
        re.search(r"\b(last|latest|recent|this)\s+year\b", lowered)
        or "latest" in lowered
    ):
        relative = "latest"

    elif re.search(r"\bprevious\s+year\b", lowered):
        relative = "previous"

    wants_float = _has(lowered, FLOAT_KW)
    wants_listing = _has(lowered, LISTING_KW)

    # Educational questions must be identified before data queries.
    asks_knowledge = _has(lowered, KNOWLEDGE_KW)

    has_argo_context = (
        "argo" in lowered
        or wants_float
        or "ocean" in lowered
        or "மிதவை" in lowered
        or "फ्लोट" in lowered
    )

    if asks_knowledge and has_argo_context:
        intent = "knowledge"

    elif _has(lowered, PREDICT_KW):
        intent = "prediction"

    elif _has(lowered, ANOMALY_KW):
        intent = "anomaly_detection"

    elif len(years) >= 2 or (
        _has(lowered, COMPARE_KW)
        and "between" not in lowered
        and (explicit or region)
    ):
        intent = "compare_years"

    elif wants_float and (
        not explicit or (wants_listing and not fid)
    ):
        intent = "float_lookup"

    elif _has(lowered, PROFILE_KW):
        intent = "depth_profile"

    elif variable == "salinity":
        intent = "salinity_lookup"

    elif variable == "pressure":
        intent = "pressure_lookup"

    elif explicit or region or fid or years or relative:
        intent = "temperature_lookup"

    else:
        intent = "help"

    return ParsedQuery(
        intent=intent,
        region_name=region,
        variable=variable,
        variable_explicit=explicit,
        years=years,
        relative=relative,
        float_id=fid.group(1) if fid else None,
        min_depth=min_d,
        max_depth=max_d,
        raw_text=text
    )
