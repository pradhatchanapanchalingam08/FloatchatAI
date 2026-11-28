"""
Location resolution: free text (English / Hindi / Tamil) -> canonical `ocean_regions.name`.
Static aliases cover common place names; every region name present in the data source is also
matched directly, so regions added later through dataset imports work without code changes.
"""

REGION_ALIASES: dict[str, str] = {
    "chennai": "Near Chennai Coast", "madras": "Near Chennai Coast",
    "சென்னை": "Near Chennai Coast", "चेन्नई": "Near Chennai Coast",
    "bay of bengal": "Bay of Bengal", "bengal": "Bay of Bengal",
    "வங்காள விரிகுடா": "Bay of Bengal", "बंगाल की खाड़ी": "Bay of Bengal",
    "arabian sea": "Arabian Sea", "arabian": "Arabian Sea",
    "அரபிக்கடல்": "Arabian Sea", "அரபிக் கடல்": "Arabian Sea", "अरब सागर": "Arabian Sea",
    "equatorial": "Equatorial Indian Ocean", "equator": "Equatorial Indian Ocean",
    "भूमध्यरेखीय": "Equatorial Indian Ocean",
}


def resolve_region(text: str, known_regions: list[str] | None = None) -> str | None:
    """Longest-match-first so 'bay of bengal' wins over 'bengal' and exact names win over aliases."""
    lowered = text.lower()
    candidates: dict[str, str] = {k.lower(): v for k, v in REGION_ALIASES.items()}
    for name in known_regions or []:
        candidates[name.lower()] = name
    for alias in sorted(candidates, key=len, reverse=True):
        if alias in lowered:
            canonical = candidates[alias]
            # Only return regions that exist in the data source (when we know them).
            if not known_regions or canonical in known_regions:
                return canonical
    return None
