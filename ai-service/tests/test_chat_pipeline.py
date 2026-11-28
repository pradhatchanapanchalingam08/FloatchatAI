import json
import os
import sys
import unittest

sys.path.insert(0, os.path.join(os.path.dirname(__file__), ".."))
from tests.fixtures import build  # noqa: E402
from app.services import chat_service  # noqa: E402


class ChatPipelineTests(unittest.TestCase):
    @classmethod
    def setUpClass(cls):
        cls.ds = build()

    def ask(self, q, lang="en"):
        r = chat_service.answer(self.ds, q, lang)
        json.dumps(r, allow_nan=False)           # response must be strict-JSON serialisable (no NaN)
        return r

    # --- the four queries from the SIH25040 brief -------------------------------------------
    def test_temperature_near_chennai(self):
        r = self.ask("Show sea temperature near Chennai")
        self.assertEqual(r["intent"], "temperature_lookup")
        self.assertGreater(len(r["chart_series"]), 30)
        self.assertEqual({p["wmoId"] for p in r["map_points"]}, {"2900007", "2900014", "2900021"})
        self.assertIn("Near Chennai Coast", r["answer_text"])
        self.assertIn("increased by 0.6", r["insight_text"])        # 2025 vs 2024 = +0.6

    def test_compare_bay_of_bengal_2023_2025(self):
        r = self.ask("Compare Bay of Bengal temperatures between 2023 and 2025")
        self.assertEqual(r["intent"], "compare_years")
        self.assertEqual([c["label"] for c in r["chart_series"]], ["2023", "2025"])
        a, b = (c["temperature"] for c in r["chart_series"])
        self.assertAlmostEqual(b - a, 1.2, delta=0.1)
        self.assertIn("increased", r["insight_text"])

    def test_salinity_arabian_sea(self):
        r = self.ask("Show salinity in Arabian Sea")
        self.assertEqual(r["intent"], "salinity_lookup")
        self.assertTrue(all(34 < c["salinity"] < 38 for c in r["chart_series"]))

    def test_active_floats_near_chennai(self):
        r = self.ask("Which ARGO floats were active near Chennai?")
        self.assertEqual(r["intent"], "float_lookup")
        self.assertIn("2 of 3 ARGO floats are active", r["insight_text"])
        self.assertEqual(len(r["map_points"]), 3)

    # --- extended behaviour -----------------------------------------------------------------
    def test_compare_without_years_uses_latest_two_years_in_data(self):
        r = self.ask("compare Bay of Bengal temperature")
        self.assertEqual([c["label"] for c in r["chart_series"]], ["2024", "2025"])

    def test_single_year_filter(self):
        r = self.ask("salinity in Arabian Sea in 2024")
        self.assertTrue(all(c["label"].startswith("2024") for c in r["chart_series"]))

    def test_depth_band_and_float_id(self):
        deep = self.ask("temperature at 500m in Arabian Sea")
        shallow = self.ask("temperature at surface in Arabian Sea")
        self.assertLess(deep["chart_series"][0]["temperature"], shallow["chart_series"][0]["temperature"] - 5)
        one = self.ask("show temperature of float 2900007")
        self.assertEqual([p["wmoId"] for p in one["map_points"]], ["2900007"])
        self.assertIn("float 2900007", one["answer_text"])
        self.assertIn("No data was found for float 1234567", self.ask("temperature of float 1234567")["insight_text"])

    def test_depth_profile(self):
        r = self.ask("temperature depth profile near Chennai")
        self.assertEqual(r["intent"], "depth_profile")
        self.assertEqual([c["depth"] for c in r["chart_series"]], [0.0, 50.0, 100.0, 200.0, 500.0])
        self.assertGreater(r["chart_series"][0]["temperature"], r["chart_series"][-1]["temperature"])

    def test_prediction_returns_historical_and_forecast(self):
        r = self.ask("Predict temperature for Arabian Sea")
        self.assertEqual(r["intent"], "prediction")
        self.assertGreater(r["prediction"]["trend_per_year"], 0.3)
        types = [c["type"] for c in r["chart_series"]]
        self.assertEqual(types.count("forecast"), 6)
        self.assertEqual(types[0], "historical")

    def test_anomaly_detected_only_where_injected(self):
        ds = build(anomaly_region="Bay of Bengal")
        hit = chat_service.answer(ds, "Any temperature anomalies in Bay of Bengal?")
        self.assertTrue(hit["anomaly"] and hit["anomaly"]["detected"])
        self.assertIn("2024-06", [p["month"] for p in hit["anomaly"]["points"]])
        # The seasonal-free fixture + a 9 C spike elsewhere must NOT flag Arabian Sea.
        miss = chat_service.answer(ds, "Any temperature anomalies in Arabian Sea?")
        self.assertIsNone(miss["anomaly"])

    def test_unrecognised_question_gets_help_not_garbage(self):
        r = self.ask("hello there")
        self.assertEqual(r["intent"], "help")
        self.assertIn("Show sea temperature near Chennai", r["answer_text"])
        self.assertEqual(r["chart_series"], [])

    def test_unknown_region_reports_no_data_instead_of_crashing(self):
        r = chat_service.answer(build(), "Show temperature near Antarctica in 1999")
        self.assertIn("No ARGO measurements", r["insight_text"])

    # --- languages ----------------------------------------------------------------------------
    def test_hindi_and_tamil_answers_are_fully_localised(self):
        hi = self.ask("चेन्नई के पास समुद्री तापमान दिखाओ", "hi")
        ta = self.ask("சென்னை அருகே உப்புத்தன்மை", "ta")
        self.assertIn("तापमान", hi["insight_text"])
        self.assertIn("बढ़ा", hi["insight_text"])
        self.assertNotIn("increased", hi["answer_text"])
        self.assertIn("உப்புத்தன்மை", ta["insight_text"])
        self.assertNotIn("Average", ta["insight_text"])

    def test_unsupported_language_falls_back_to_english(self):
        self.assertIn("Average", self.ask("Show sea temperature near Chennai", "fr")["insight_text"])


if __name__ == "__main__":
    unittest.main()
