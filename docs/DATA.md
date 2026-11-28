# Loading real ARGO data

## Import CSV format (one measurement level per row)
```
wmo_id,cycle,date,latitude,longitude,depth_m,pressure_dbar,temperature_c,salinity_psu
2902746,12,2025-02-14,13.25,88.5,10.2,10.4,29.0,33.5
```
- `pressure_dbar` is optional (derived from depth when absent). Dates are ISO `yyyy-MM-dd`.
- Rows outside physical ranges (T −3…45 °C, S 0…45 PSU, depth 0…7000 m, valid lat/lon) are **rejected and reported**, not imported.
- Rows are grouped into float → profile (`wmo_id`,`cycle`). A (float, cycle) that already exists is skipped, so re-uploading is safe.
- New floats get their **region assigned automatically** from the profile position (smallest matching bounding box in `ocean_regions`). To add regions, insert rows into `ocean_regions` (new Flyway migration).
- Each upload is recorded as a *dataset*; deleting it removes exactly the profiles it created (and floats left without profiles).

## From the Argovis API
```bash
cd ingestion
python floatchat_ingest.py argovis --start 2025-01-01 --end 2025-03-01 \
   --lon-min 78 --lon-max 90 --lat-min 5 --lat-max 20 --out bob.csv --api-key "$ARGOVIS_KEY"
head bob.csv                                   # inspect first
python floatchat_ingest.py upload bob.csv --backend http://localhost/api \
   --email admin@your-org.example --password '…' --name "Bay of Bengal Q1 2025"
```
Pure standard library — nothing to install. Profiles are reduced to standard pressure levels (0, 10, 20, 50, 100 … 2000 dbar).

> **Status:** the Argovis response parsing follows the documented v2 profile structure and is unit-tested against a fixture of that shape,
> but it has **not been run against the live service** (no network in the development sandbox). Do a small first run and review the CSV.
> Check Argovis' current API documentation and usage terms; INCOIS/Argo GDAC NetCDF files can be converted to the same CSV with a similar
> adapter (`profile_to_rows`-style function) without touching the backend.

## Bundled synthetic dataset
`database/generate_seed.py` regenerates `db/sample/V2__sample_argo_data.sql` (deterministic seed). It is for demos and tests only.
