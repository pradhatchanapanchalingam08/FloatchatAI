import os
import string
import sys
import unittest

sys.path.insert(0, os.path.join(os.path.dirname(__file__), ".."))
from tests.fixtures import build  # noqa: E402
from app import i18n  # noqa: E402
from app.services import chat_service, recommendation_service  # noqa: E402


def fields(template: str) -> set[str]:
    return {f[1] for f in string.Formatter().parse(template) if f[1]}


class CatalogTests(unittest.TestCase):
    def test_every_message_exists_in_all_languages_with_identical_placeholders(self):
        for key, per_lang in i18n._C.items():
            self.assertEqual(set(per_lang), set(i18n.LANGS), f"{key}: missing language")
            ref = fields(per_lang["en"])
            for lang in ("hi", "ta"):
                self.assertEqual(fields(per_lang[lang]), ref, f"{key}/{lang}: placeholder mismatch")


class RecommendationTests(unittest.TestCase):
    def test_suggestions_are_data_driven_and_all_answerable(self):
        ds = build(anomaly_region="Bay of Bengal")
        recs = recommendation_service.recommendations(ds)
        self.assertTrue(3 <= len(recs) <= 6)
        self.assertIn("Any temperature anomalies in Bay of Bengal?", recs)
        for q in recs:                                  # every suggestion must produce a real answer
            self.assertNotEqual(chat_service.answer(ds, q)["intent"], "help", q)


if __name__ == "__main__":
    unittest.main()
