"""
Generates backend/src/main/resources/db/sample/V2__sample_argo_data.sql with realistic-looking sample ARGO data
for the FloatChat SIH25040 prototype.

Regions covered (as required by the sample queries in the problem statement):
 - Near Chennai (Bay of Bengal, west coast strip)
 - Bay of Bengal (broader basin) for 2023 vs 2025 comparison
 - Arabian Sea
 - Indian Ocean (Equatorial belt)

Design: each float gets ~1 profile per month across 2023 and 2025 (skipping 2024
intentionally is NOT done -- we generate 2023, 2024, 2025 monthly profiles so a
"last year" style AI insight always has data). Each profile has 6 depth levels
(0m,50m,100m,200m,500m,1000m) with physically plausible temperature/salinity
that decreases with depth, plus a small warming trend for 2025 vs 2023 to make
the "AI insight" (e.g. "average temperature increased by 1.2C") meaningful.
"""
import random
import datetime

random.seed(42)

REGIONS = [
    # name, basin, min_lat, max_lat, min_lon, max_lon, center_lat, center_lon
    ("Near Chennai Coast", "Indian Ocean", 12.0, 14.5, 79.5, 82.0, 13.08, 80.27),
    ("Bay of Bengal", "Indian Ocean", 5.0, 22.0, 80.0, 95.0, 13.0, 88.0),
    ("Arabian Sea", "Indian Ocean", 5.0, 25.0, 50.0, 75.0, 15.0, 65.0),
    ("Equatorial Indian Ocean", "Indian Ocean", -5.0, 5.0, 60.0, 95.0, 0.0, 77.0),
]

DEPTH_LEVELS = [0, 50, 100, 200, 500, 1000]

# Base surface temperature per region (deg C) and how fast it falls off with depth
REGION_BASE_TEMP = {
    "Near Chennai Coast": 29.5,
    "Bay of Bengal": 28.8,
    "Arabian Sea": 27.5,
    "Equatorial Indian Ocean": 29.0,
}
REGION_BASE_SAL = {
    "Near Chennai Coast": 33.8,
    "Bay of Bengal": 33.5,   # lower salinity due to river runoff
    "Arabian Sea": 36.2,     # higher salinity, less rainfall/high evaporation
    "Equatorial Indian Ocean": 34.9,
}

FLOATS_PER_REGION = 6
YEARS = [2023, 2024, 2025]

sql = []
sql.append("-- =====================================================================================")
sql.append("-- FloatChat :: Seed Data (auto-generated sample ARGO dataset)")
sql.append("-- =====================================================================================\n")

sql.append("INSERT INTO ocean_regions (name, ocean_basin, min_lat, max_lat, min_lon, max_lon, center_lat, center_lon) VALUES")
region_rows = []
for r in REGIONS:
    region_rows.append(f"('{r[0]}', '{r[1]}', {r[2]}, {r[3]}, {r[4]}, {r[5]}, {r[6]}, {r[7]})")
sql.append(",\n".join(region_rows) + "\nON CONFLICT (name) DO NOTHING;\n")

float_counter = 2900000  # fake WMO-like id base
profile_id_tracker = []  # (region_idx, float_wmo)

float_rows = []
float_meta = []  # store (wmo, region_name, base_lat, base_lon) for profile generation

for ridx, r in enumerate(REGIONS):
    name, basin, min_lat, max_lat, min_lon, max_lon, clat, clon = r
    for i in range(FLOATS_PER_REGION):
        float_counter += 7
        wmo = str(float_counter)
        lat = round(random.uniform(min_lat, max_lat), 3)
        lon = round(random.uniform(min_lon, max_lon), 3)
        deploy_date = datetime.date(2022, random.randint(1, 12), random.randint(1, 28))
        last_report = datetime.date(2025, random.randint(9, 12), random.randint(1, 28))
        status = "ACTIVE" if i < FLOATS_PER_REGION - 1 else "INACTIVE"
        float_rows.append(
            f"('{wmo}', (SELECT id FROM ocean_regions WHERE name='{name}'), '{status}', "
            f"'{deploy_date.isoformat()}', {lat}, {lon}, '{last_report.isoformat()}', 'INCOIS ARGO India')"
        )
        float_meta.append((wmo, name, lat, lon))

sql.append("INSERT INTO argo_floats (wmo_id, region_id, status, deploy_date, last_lat, last_lon, last_report_at, project_name) VALUES")
sql.append(",\n".join(float_rows) + "\nON CONFLICT (wmo_id) DO NOTHING;\n")

# Now generate profiles + measurements per float, per year, monthly
profile_rows = []
measurement_rows = []
cycle_counter = 1

for wmo, region_name, base_lat, base_lon in float_meta:
    base_temp = REGION_BASE_TEMP[region_name]
    base_sal = REGION_BASE_SAL[region_name]
    cycle = 1
    for year in YEARS:
        # Warming trend: 2025 slightly warmer than 2023 (~+1.1 to 1.3C) to power AI insights
        year_offset = {2023: 0.0, 2024: 0.55, 2025: 1.15}[year]
        for month in range(1, 13):
            day = random.randint(1, 27)
            profile_date = datetime.date(year, month, day)
            lat = round(base_lat + random.uniform(-0.3, 0.3), 3)
            lon = round(base_lon + random.uniform(-0.3, 0.3), 3)
            profile_key = f"(SELECT id FROM argo_floats WHERE wmo_id='{wmo}')"
            profile_rows.append(
                f"({profile_key}, {cycle}, '{profile_date.isoformat()}', {lat}, {lon})"
            )
            # seasonal wobble: warmer in Apr-Jun, cooler in Dec-Feb (northern Indian ocean pattern)
            seasonal = 1.2 * (1 if month in (4, 5, 6) else (-0.8 if month in (12, 1, 2) else 0))
            for depth in DEPTH_LEVELS:
                depth_temp_fall = depth * 0.018  # deg C lost per meter (approx thermocline)
                temp = round(base_temp + year_offset + seasonal - depth_temp_fall + random.uniform(-0.25, 0.25), 2)
                temp = max(temp, 1.5)
                sal = round(base_sal + (depth * 0.0007) + random.uniform(-0.15, 0.15), 2)
                pressure = round(depth * 1.019, 1)  # dbar approx from depth in meters
                measurement_rows.append(
                    f"((SELECT id FROM argo_profiles WHERE float_id={profile_key} AND cycle_number={cycle}), "
                    f"{depth}, {pressure}, {temp}, {sal})"
                )
            cycle += 1

# Because measurement subqueries referencing argo_profiles need profiles inserted first,
# we chunk the SQL: insert ALL profiles first, then ALL measurements.
CHUNK = 500

def chunk_insert(header, rows, chunk_size=CHUNK):
    out = []
    for i in range(0, len(rows), chunk_size):
        out.append(header + ",\n".join(rows[i:i+chunk_size]) + ";\n")
    return out

sql.extend(chunk_insert(
    "INSERT INTO argo_profiles (float_id, cycle_number, profile_date, latitude, longitude) VALUES\n",
    profile_rows
))

sql.extend(chunk_insert(
    "INSERT INTO measurements (profile_id, depth_m, pressure_dbar, temperature_c, salinity_psu) VALUES\n",
    measurement_rows
))

with open("/home/claude/floatchat/backend/src/main/resources/db/sample/V2__sample_argo_data.sql", "w") as f:
    f.write("\n".join(sql))

print(f"Generated {len(float_rows)} floats, {len(profile_rows)} profiles, {len(measurement_rows)} measurements")
