# database/

The schema is owned by Flyway: `backend/src/main/resources/db/migration` (`V1__schema.sql`).

`generate_seed.py` deterministically generates the **synthetic** demo dataset into
`backend/src/main/resources/db/sample/V2__sample_argo_data.sql`; it is only applied when the backend runs with
`FLYWAY_EXTRA_LOCATIONS=,classpath:db/sample` (see `docker/.env.demo`).

    python3 database/generate_seed.py
