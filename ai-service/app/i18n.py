"""
Message catalog for chat answers in English (en), Hindi (hi) and Tamil (ta).

Whole sentences are templated per language (instead of substituting words into English sentences),
so grammar and word order are correct. Region names, WMO IDs and numbers are data and stay as-is.
Hindi/Tamil strings should be reviewed by a native speaker before a public launch.
"""

LANGS = ("en", "hi", "ta")

_C: dict[str, dict[str, str]] = {
    "all_regions": {"en": "the Indian Ocean region", "hi": "हिंद महासागर क्षेत्र", "ta": "இந்தியப் பெருங்கடல் பகுதி"},
    "label_float": {"en": "float {fid}", "hi": "फ्लोट {fid}", "ta": "மிதவை {fid}"},

    "var_temperature": {"en": "temperature", "hi": "तापमान", "ta": "வெப்பநிலை"},
    "var_salinity": {"en": "salinity", "hi": "लवणता", "ta": "உப்புத்தன்மை"},
    "var_pressure": {"en": "pressure", "hi": "दबाव", "ta": "அழுத்தம்"},

    "dir_up": {"en": "increased", "hi": "बढ़ा", "ta": "அதிகரித்தது"},
    "dir_down": {"en": "decreased", "hi": "घटा", "ta": "குறைந்தது"},
    "dir_warming": {"en": "warming", "hi": "गर्म हो रहा है", "ta": "வெப்பமடைகிறது"},
    "dir_cooling": {"en": "cooling", "hi": "ठंडा हो रहा है", "ta": "குளிர்கிறது"},
    "dir_increasing": {"en": "increasing", "hi": "बढ़ रहा है", "ta": "அதிகரிக்கிறது"},
    "dir_decreasing": {"en": "decreasing", "hi": "घट रहा है", "ta": "குறைகிறது"},

    "no_data": {
        "en": "No ARGO measurements were found for {region}. Try a different region or time range.",
        "hi": "{region} के लिए कोई ARGO माप नहीं मिला। कोई अन्य क्षेत्र या समय सीमा आज़माएँ।",
        "ta": "{region} பகுதிக்கு ARGO அளவீடுகள் எதுவும் கிடைக்கவில்லை. வேறு பகுதி அல்லது கால வரம்பை முயற்சிக்கவும்."},
    "trend": {
        "en": "Average {var} in {region} was {overall}{unit} overall. It {dir} by {delta}{unit} in {year} compared to {prev} ({pv}{unit} -> {cv}{unit}).",
        "hi": "{region} में औसत {var} कुल मिलाकर {overall}{unit} रहा। {prev} की तुलना में {year} में यह {delta}{unit} {dir} ({pv}{unit} → {cv}{unit})।",
        "ta": "{region} பகுதியில் சராசரி {var} மொத்தத்தில் {overall}{unit}. {prev} உடன் ஒப்பிடும்போது {year} இல் இது {delta}{unit} {dir} ({pv}{unit} → {cv}{unit})."},
    "trend_single": {
        "en": "Average {var} in {region} was {avg}{unit} across the available records.",
        "hi": "उपलब्ध रिकॉर्ड में {region} का औसत {var} {avg}{unit} रहा।",
        "ta": "கிடைக்கும் பதிவுகளில் {region} பகுதியின் சராசரி {var} {avg}{unit}."},
    "compare": {
        "en": "In {region}, average {var} {dir} from {a1}{unit} in {y1} to {a2}{unit} in {y2} - a change of {delta}{unit} ({pct}%).",
        "hi": "{region} में औसत {var} {y1} में {a1}{unit} से {y2} में {a2}{unit} तक {dir} — {delta}{unit} ({pct}%) का बदलाव।",
        "ta": "{region} பகுதியில் சராசரி {var} {y1} இல் {a1}{unit} இலிருந்து {y2} இல் {a2}{unit} ஆக {dir} — {delta}{unit} ({pct}%) மாற்றம்."},
    "compare_missing": {
        "en": "Data for one of the requested years ({y1} or {y2}) was not found in {region}.",
        "hi": "{region} में अनुरोधित वर्षों ({y1} या {y2}) में से किसी एक का डेटा नहीं मिला।",
        "ta": "{region} பகுதியில் கோரப்பட்ட ஆண்டுகளில் ({y1} அல்லது {y2}) ஒன்றிற்கான தரவு கிடைக்கவில்லை."},
    "depth_profile": {
        "en": "In {region}, {var} falls from {top}{unit} at {top_d} m to {bottom}{unit} at {bottom_d} m; the steepest change is between {s1} m and {s2} m.",
        "hi": "{region} में {var} {top_d} मी पर {top}{unit} से घटकर {bottom_d} मी पर {bottom}{unit} हो जाता है; सबसे तेज़ बदलाव {s1} मी और {s2} मी के बीच है।",
        "ta": "{region} பகுதியில் {var} {top_d} மீ ஆழத்தில் {top}{unit} இலிருந்து {bottom_d} மீ ஆழத்தில் {bottom}{unit} ஆகக் குறைகிறது; மிகக் கூர்மையான மாற்றம் {s1} மீ – {s2} மீ இடையே."},
    "floats": {
        "en": "{active} of {total} ARGO floats are active near {region}.",
        "hi": "{region} के पास {total} में से {active} ARGO फ्लोट सक्रिय हैं।",
        "ta": "{region} அருகே {total} ARGO மிதவைகளில் {active} செயலில் உள்ளன."},
    "floats_none": {
        "en": "No ARGO floats were found near {region}.",
        "hi": "{region} के पास कोई ARGO फ्लोट नहीं मिला।",
        "ta": "{region} அருகே ARGO மிதவைகள் எதுவும் கிடைக்கவில்லை."},
    "float_unknown": {
        "en": "No data was found for float {fid}.",
        "hi": "फ्लोट {fid} के लिए कोई डेटा नहीं मिला।",
        "ta": "மிதவை {fid} க்கான தரவு எதுவும் கிடைக்கவில்லை."},
    "anomaly": {
        "en": "{count} month(s) showed {var} readings more than {thr} standard deviations from the regional average, which may indicate an eddy, seasonal extreme, or sensor issue.",
        "hi": "{count} महीनों में {var} रीडिंग क्षेत्रीय औसत से {thr} मानक विचलन से अधिक रही, जो भँवर, मौसमी चरम या सेंसर समस्या का संकेत हो सकती है।",
        "ta": "{count} மாதங்களில் {var} அளவீடுகள் பிராந்திய சராசரியிலிருந்து {thr} திட்ட விலக்கத்திற்கும் அதிகமாக இருந்தன; இது சுழல், பருவகால உச்சம் அல்லது உணரி கோளாறைக் குறிக்கலாம்."},
    "anomaly_none": {
        "en": "No significant {var} anomalies were detected in {region}.",
        "hi": "{region} में {var} की कोई उल्लेखनीय विसंगति नहीं मिली।",
        "ta": "{region} பகுதியில் {var} குறித்த குறிப்பிடத்தக்க முரண்பாடுகள் எதுவும் கண்டறியப்படவில்லை."},
    "forecast": {
        "en": "Based on a linear trend fitted to {n} months of historical averages, {var} is {dir} at about {rate} {unit} per year. Projected values for the next {h} months are shown as a dashed line.",
        "hi": "{n} महीनों के ऐतिहासिक औसत पर रैखिक प्रवृत्ति के आधार पर {var} लगभग {rate} {unit} प्रति वर्ष की दर से {dir}। अगले {h} महीनों के अनुमानित मान बिंदीदार रेखा में दिखाए गए हैं।",
        "ta": "{n} மாத வரலாற்றுச் சராசரிகளுக்குப் பொருத்தப்பட்ட நேரியல் போக்கின்படி, {var} ஆண்டுக்கு சுமார் {rate} {unit} வீதம் {dir}. அடுத்த {h} மாதங்களுக்கான கணிப்பு மதிப்புகள் புள்ளிக்கோட்டில் காட்டப்பட்டுள்ளன."},
    "forecast_none": {
        "en": "Not enough historical data was found to forecast {var} for {region}.",
        "hi": "{region} के लिए {var} का पूर्वानुमान लगाने हेतु पर्याप्त ऐतिहासिक डेटा नहीं मिला।",
        "ta": "{region} பகுதிக்கு {var} கணிக்கப் போதுமான வரலாற்றுத் தரவு இல்லை."},
    "help": {
        "en": "I couldn't work out what to look up. Ask about temperature, salinity or floats in a region, for example: \"{ex1}\" or \"{ex2}\".",
        "hi": "मैं समझ नहीं पाया कि क्या खोजना है। किसी क्षेत्र के तापमान, लवणता या फ्लोट के बारे में पूछें, जैसे: \"{ex1}\" या \"{ex2}\"।",
        "ta": "எதைத் தேட வேண்டும் என்பதைப் புரிந்துகொள்ள முடியவில்லை. ஒரு பகுதியின் வெப்பநிலை, உப்புத்தன்மை அல்லது மிதவைகள் பற்றிக் கேளுங்கள், எ.கா: \"{ex1}\" அல்லது \"{ex2}\"."},

    "prefix_temperature_lookup": {"en": "Here's the sea temperature picture for {region}:", "hi": "{region} के लिए समुद्री तापमान की स्थिति:", "ta": "{region} பகுதிக்கான கடல் வெப்பநிலை நிலவரம்:"},
    "prefix_salinity_lookup": {"en": "Here's the salinity picture for {region}:", "hi": "{region} के लिए लवणता की स्थिति:", "ta": "{region} பகுதிக்கான உப்புத்தன்மை நிலவரம்:"},
    "prefix_pressure_lookup": {"en": "Here's the pressure picture for {region}:", "hi": "{region} के लिए दबाव की स्थिति:", "ta": "{region} பகுதிக்கான அழுத்த நிலவரம்:"},
    "prefix_depth_profile": {"en": "Here's the vertical profile for {region}:", "hi": "{region} के लिए ऊर्ध्वाधर प्रोफ़ाइल:", "ta": "{region} பகுதிக்கான செங்குத்து விவரம்:"},
    "prefix_compare_years": {"en": "Here's how conditions in {region} compare across years:", "hi": "{region} में वर्षों के बीच तुलना:", "ta": "{region} பகுதியில் ஆண்டுகளுக்கிடையிலான ஒப்பீடு:"},
    "prefix_float_lookup": {"en": "Here are the ARGO floats reporting from {region}:", "hi": "{region} से रिपोर्ट करने वाले ARGO फ्लोट:", "ta": "{region} பகுதியிலிருந்து அறிக்கை அளிக்கும் ARGO மிதவைகள்:"},
    "prefix_prediction": {"en": "Here's a short-term forecast for {region}:", "hi": "{region} के लिए अल्पकालिक पूर्वानुमान:", "ta": "{region} பகுதிக்கான குறுகிய கால கணிப்பு:"},
    "prefix_anomaly_detection": {"en": "Here's the anomaly scan for {region}:", "hi": "{region} के लिए विसंगति जाँच:", "ta": "{region} பகுதிக்கான முரண்பாட்டு ஆய்வு:"},
}


def t(key: str, lang: str = "en", **params) -> str:
    """Render a catalog message; falls back to English, then to the key itself."""
    entry = _C.get(key, {})
    template = entry.get(lang) or entry.get("en") or key
    return template.format(**params)


def var_name(variable: str, lang: str) -> str:
    return t(f"var_{variable}", lang) if f"var_{variable}" in _C else variable
