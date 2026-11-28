import csv
import io
import os
import sys
import unittest

sys.path.insert(0, os.path.join(os.path.dirname(__file__), ".."))
import floatchat_ingest as fi  # noqa: E402

# Fixture shaped like an Argovis v2 /argo profile.
DOC = {
    "_id": "2902746_012", "metadata": ["2902746_m0"], "cycle_number": 12,
    "geolocation": {"type": "Point", "coordinates": [88.5, 13.25]}, "timestamp": "2025-02-14T03:10:00.000Z",
    "data": [[2.1, 10.4, 20.2, 50.3, 99.8, 151.0, 500.0, 1001.0],
             [29.1, 29.0, 28.7, 27.9, 25.0, 21.5, 9.0, 5.0],
             [33.5, 33.5, 33.6, 33.9, 34.2, 34.6, 35.0, 34.8]],
    "data_info": [["pressure", "temperature", "salinity"], ["units"], [["dbar"], ["degree_Celsius"], ["psu"]]],
}


class IngestTests(unittest.TestCase):
    def test_profile_rows_standard_levels_and_fields(self):
        rows = fi.profile_to_rows(DOC)
        self.assertEqual(rows[0][:5], ["2902746", 12, "2025-02-14", 13.25, 88.5])
        depths = [r[5] for r in rows]
        self.assertEqual(depths, sorted(depths))
        self.assertTrue(all(len(r) == 9 for r in rows))
        self.assertIn(500.0, [r[6] for r in rows])               # 500 dbar level retained
        self.assertEqual(len({r[6] for r in rows}), len(rows))   # no duplicate samples

    def test_profile_with_missing_salinity_or_garbage_is_skipped_not_fatal(self):
        bad = dict(DOC, data=DOC["data"][:2], data_info=[["pressure", "temperature"]])
        self.assertEqual(fi.profile_to_rows(bad), [])
        self.assertEqual(fi.profile_to_rows({"nonsense": 1}), [])
        nan = {**DOC, "data": [DOC["data"][0], [float("nan")] * 8, DOC["data"][2]]}
        self.assertEqual(fi.profile_to_rows(nan), [])

    def test_cycle_falls_back_to_id_suffix(self):
        d = {k: v for k, v in DOC.items() if k != "cycle_number"}
        self.assertEqual(fi.profile_to_rows(d)[0][1], 12)

    def test_csv_matches_backend_import_header_exactly(self):
        text, ok, skipped = fi.profiles_to_csv([DOC, {"x": 1}])
        self.assertEqual((ok, skipped), (1, 1))
        reader = csv.reader(io.StringIO(text))
        self.assertEqual(next(reader), ["wmo_id", "cycle", "date", "latitude", "longitude", "depth_m",
                                        "pressure_dbar", "temperature_c", "salinity_psu"])

    def test_fetch_builds_request_with_key_and_polygon(self):
        seen = {}
        def fake(url, headers):
            seen["url"], seen["h"] = url, headers
            return [DOC]
        docs = fi.fetch_argovis("https://example.org/", "KEY", "2025-01-01", "2025-02-01", (78, 90, 5, 20), fetch=fake)
        self.assertEqual(docs, [DOC])
        self.assertTrue(seen["url"].startswith("https://example.org/argo?"))
        self.assertIn("startDate=2025-01-01T00%3A00%3A00Z", seen["url"])
        self.assertEqual(seen["h"]["x-argokey"], "KEY")

    def test_multipart_body_is_well_formed(self):
        body, ctype = fi.build_multipart({"name": "x"}, "a.csv", b"h1,h2\n1,2\n")
        boundary = ctype.split("boundary=")[1]
        self.assertTrue(body.endswith(f"--{boundary}--\r\n".encode()))
        self.assertIn(b'name="file"; filename="a.csv"', body)
        self.assertIn(b"h1,h2\n1,2\n", body)


if __name__ == "__main__":
    unittest.main()
