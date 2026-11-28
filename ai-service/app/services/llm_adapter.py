"""
Single seam between FloatChat and a real LLM.

If USE_LLM=true and OPENAI_API_KEY is set, the computed insight is re-phrased by an LLM through LangChain
(`ChatOpenAI`; point it at a local model via OPENAI_BASE_URL for Ollama/vLLM-compatible servers).
Otherwise - or on ANY LLM error - a deterministic template is used, so chat never breaks and the system
runs fully offline. The LLM only rewords numbers that were already computed; it never sees raw data
and is instructed not to add facts.
"""
import os

from app.i18n import t

LANG_NAMES = {"en": "English", "hi": "Hindi", "ta": "Tamil"}


def _llm_enabled() -> bool:
    return os.getenv("USE_LLM", "false").lower() == "true" and bool(os.getenv("OPENAI_API_KEY"))


def generate_answer(question: str, intent: str, region_label: str, insight: str, lang: str = "en") -> str:
    if intent != "help" and _llm_enabled():
        try:
            from langchain_openai import ChatOpenAI
            llm = ChatOpenAI(model=os.getenv("OPENAI_MODEL", "gpt-4o-mini"), api_key=os.environ["OPENAI_API_KEY"],
                             base_url=os.getenv("OPENAI_BASE_URL") or None, temperature=0.2, max_tokens=220, timeout=15)
            prompt = (
                "You are FloatChat, an assistant explaining ARGO ocean float data. Rewrite the computed insight as a clear "
                f"answer of at most two sentences in {LANG_NAMES.get(lang, 'English')}. Use ONLY the numbers in the insight; "
                "do not add facts.\n\n"
                f"Question: {question}\nIntent: {intent}\nRegion: {region_label}\nInsight: {insight}\n\nAnswer:")
            text = llm.invoke(prompt).content.strip()
            if text:
                return text
        except Exception:      # noqa: BLE001 - degrade gracefully, never fail the chat
            pass
    return template_answer(intent, region_label, insight, lang)


def template_answer(intent: str, region_label: str, insight: str, lang: str = "en") -> str:
    if intent == "help":
        return insight
    prefix_key = f"prefix_{intent}"
    prefix = t(prefix_key, lang, region=region_label) if prefix_key in _prefix_keys() else \
        f"Here's what the ARGO data shows for {region_label}:"
    return f"{prefix} {insight}"


def _prefix_keys():
    from app.i18n import _C
    return _C.keys()
