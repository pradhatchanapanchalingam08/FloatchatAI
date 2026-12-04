
"""
Single seam between FloatChat and a real LLM.

If USE_LLM=true and OPENAI_API_KEY is set, computed insights can be
rephrased by an LLM. Otherwise deterministic templates are used.

Educational ARGO questions are answered directly without database lookup.
"""

import os

from app.i18n import t

LANG_NAMES = {
    "en": "English",
    "hi": "Hindi",
    "ta": "Tamil"
}


def _llm_enabled() -> bool:
    return (
        os.getenv("USE_LLM", "false").lower() == "true"
        and bool(os.getenv("OPENAI_API_KEY"))
    )


def knowledge_answer(lang: str = "en") -> str:
    answers = {
        "en": (
            "An ARGO float is an autonomous ocean robot. "
            "It drifts with ocean currents, moves down to depth, "
            "and rises while measuring temperature, salinity, and pressure. "
            "It then transmits the collected data via satellite."
        ),
        "ta": (
            "ARGO மிதவை என்பது தானாக இயங்கும் கடல் ரோபோ. "
            "இது கடல் நீரோட்டத்துடன் நகர்ந்து, ஆழத்திற்குச் சென்று, "
            "மேலே வரும்போது வெப்பநிலை, உப்புத்தன்மை மற்றும் அழுத்தத்தை அளவிடுகிறது. "
            "பின்னர் செயற்கைக்கோள் மூலம் தரவை அனுப்புகிறது."
        ),
        "hi": (
            "ARGO फ्लोट एक स्वचालित समुद्री रोबोट है। "
            "यह समुद्री धाराओं के साथ बहता है और ऊपर आते समय "
            "तापमान, लवणता और दबाव मापता है। "
            "फिर यह उपग्रह के माध्यम से डेटा भेजता है।"
        )
    }

    return answers.get(lang, answers["en"])


def generate_answer(
    question: str,
    intent: str,
    region_label: str,
    insight: str,
    lang: str = "en"
) -> str:

    # Handle educational ARGO questions directly
    if intent == "knowledge":
        return knowledge_answer(lang)

    # Use LLM only for computed data insights
    if intent != "help" and _llm_enabled():
        try:
            from langchain_openai import ChatOpenAI

            llm = ChatOpenAI(
                model=os.getenv("OPENAI_MODEL", "gpt-4o-mini"),
                api_key=os.environ["OPENAI_API_KEY"],
                base_url=os.getenv("OPENAI_BASE_URL") or None,
                temperature=0.2,
                max_tokens=220,
                timeout=15
            )

            prompt = (
                "You are FloatChat, an assistant explaining ARGO ocean float data. "
                "Rewrite the computed insight as a clear answer of at most two "
                f"sentences in {LANG_NAMES.get(lang, 'English')}. "
                "Use ONLY the numbers in the insight; do not add facts.\n\n"
                f"Question: {question}\n"
                f"Intent: {intent}\n"
                f"Region: {region_label}\n"
                f"Insight: {insight}\n\n"
                "Answer:"
            )

            response = llm.invoke(prompt).content.strip()

            if response:
                return response

        except Exception:
            # Keep chat working even if the LLM fails
            pass

    return template_answer(intent, region_label, insight, lang)


def template_answer(
    intent: str,
    region_label: str,
    insight: str,
    lang: str = "en"
) -> str:

    if intent == "help":
        return insight

    prefix_key = f"prefix_{intent}"

    if prefix_key in _prefix_keys():
        prefix = t(prefix_key, lang, region=region_label)
    else:
        prefix = f"Here's what the ARGO data shows for {region_label}:"

    return f"{prefix} {insight}"


def _prefix_keys():
    from app.i18n import _C
    return _C.keys()
