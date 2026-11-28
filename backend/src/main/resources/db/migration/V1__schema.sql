-- FloatChat schema (owned by Flyway). Mirrors the ARGO model: float -> profile -> level measurements.

CREATE TABLE users (
    id              BIGSERIAL PRIMARY KEY,
    full_name       VARCHAR(120)  NOT NULL,
    email           VARCHAR(160)  NOT NULL UNIQUE,
    password_hash   VARCHAR(255)  NOT NULL,
    role            VARCHAR(20)   NOT NULL DEFAULT 'STUDENT' CHECK (role IN ('ADMIN','RESEARCHER','STUDENT')),
    preferred_lang  VARCHAR(5)    NOT NULL DEFAULT 'en',
    is_active       BOOLEAN       NOT NULL DEFAULT TRUE,
    created_at      TIMESTAMP     NOT NULL DEFAULT NOW(),
    updated_at      TIMESTAMP     NOT NULL DEFAULT NOW()
);

CREATE TABLE ocean_regions (
    id          BIGSERIAL PRIMARY KEY,
    name        VARCHAR(80) NOT NULL UNIQUE,
    ocean_basin VARCHAR(40) NOT NULL,
    min_lat     DOUBLE PRECISION NOT NULL,
    max_lat     DOUBLE PRECISION NOT NULL,
    min_lon     DOUBLE PRECISION NOT NULL,
    max_lon     DOUBLE PRECISION NOT NULL,
    center_lat  DOUBLE PRECISION NOT NULL,
    center_lon  DOUBLE PRECISION NOT NULL
);

CREATE TABLE datasets (
    id              BIGSERIAL PRIMARY KEY,
    name            VARCHAR(160) NOT NULL,
    source          VARCHAR(40)  NOT NULL DEFAULT 'CSV_UPLOAD',
    status          VARCHAR(20)  NOT NULL DEFAULT 'COMPLETED' CHECK (status IN ('COMPLETED','FAILED')),
    rows_imported   INT NOT NULL DEFAULT 0,
    rows_rejected   INT NOT NULL DEFAULT 0,
    message         TEXT,
    uploaded_by     VARCHAR(160),
    created_at      TIMESTAMP NOT NULL DEFAULT NOW()
);

CREATE TABLE argo_floats (
    id              BIGSERIAL PRIMARY KEY,
    wmo_id          VARCHAR(20) NOT NULL UNIQUE,
    region_id       BIGINT REFERENCES ocean_regions(id),
    status          VARCHAR(20) NOT NULL DEFAULT 'ACTIVE' CHECK (status IN ('ACTIVE','INACTIVE','RETRIEVED')),
    deploy_date     DATE NOT NULL,
    last_lat        DOUBLE PRECISION NOT NULL,
    last_lon        DOUBLE PRECISION NOT NULL,
    last_report_at  TIMESTAMP NOT NULL,
    project_name    VARCHAR(120) DEFAULT 'INCOIS ARGO India',
    created_at      TIMESTAMP NOT NULL DEFAULT NOW()
);
CREATE INDEX idx_floats_region ON argo_floats(region_id);
CREATE INDEX idx_floats_status ON argo_floats(status);

CREATE TABLE argo_profiles (
    id              BIGSERIAL PRIMARY KEY,
    float_id        BIGINT NOT NULL REFERENCES argo_floats(id) ON DELETE CASCADE,
    dataset_id      BIGINT REFERENCES datasets(id) ON DELETE CASCADE,
    cycle_number    INT NOT NULL,
    profile_date    DATE NOT NULL,
    latitude        DOUBLE PRECISION NOT NULL,
    longitude       DOUBLE PRECISION NOT NULL,
    created_at      TIMESTAMP NOT NULL DEFAULT NOW(),
    UNIQUE (float_id, cycle_number)
);
CREATE INDEX idx_profiles_float ON argo_profiles(float_id);
CREATE INDEX idx_profiles_date ON argo_profiles(profile_date);
CREATE INDEX idx_profiles_dataset ON argo_profiles(dataset_id);

CREATE TABLE measurements (
    id              BIGSERIAL PRIMARY KEY,
    profile_id      BIGINT NOT NULL REFERENCES argo_profiles(id) ON DELETE CASCADE,
    depth_m         DOUBLE PRECISION NOT NULL,
    pressure_dbar   DOUBLE PRECISION NOT NULL,
    temperature_c   DOUBLE PRECISION NOT NULL,
    salinity_psu    DOUBLE PRECISION NOT NULL,
    created_at      TIMESTAMP NOT NULL DEFAULT NOW()
);
CREATE INDEX idx_measurements_profile ON measurements(profile_id);
CREATE INDEX idx_measurements_depth ON measurements(depth_m);

CREATE TABLE query_logs (
    id               BIGSERIAL PRIMARY KEY,
    user_id          BIGINT REFERENCES users(id) ON DELETE SET NULL,
    query_text       TEXT NOT NULL,
    detected_intent  VARCHAR(60),
    response_summary TEXT,
    language         VARCHAR(5) DEFAULT 'en',
    created_at       TIMESTAMP NOT NULL DEFAULT NOW()
);
CREATE INDEX idx_query_logs_user ON query_logs(user_id);
CREATE INDEX idx_query_logs_created ON query_logs(created_at);

CREATE TABLE saved_dashboards (
    id          BIGSERIAL PRIMARY KEY,
    user_id     BIGINT NOT NULL REFERENCES users(id) ON DELETE CASCADE,
    name        VARCHAR(120) NOT NULL,
    config_json TEXT NOT NULL,
    created_at  TIMESTAMP NOT NULL DEFAULT NOW()
);

CREATE TABLE reports (
    id           BIGSERIAL PRIMARY KEY,
    user_id      BIGINT REFERENCES users(id) ON DELETE SET NULL,
    title        VARCHAR(160) NOT NULL,
    filters_json TEXT,
    file_path    VARCHAR(255) NOT NULL,
    created_at   TIMESTAMP NOT NULL DEFAULT NOW()
);

CREATE TABLE audit_logs (
    id          BIGSERIAL PRIMARY KEY,
    actor_email VARCHAR(160),
    action      VARCHAR(120) NOT NULL,
    details     TEXT,
    created_at  TIMESTAMP NOT NULL DEFAULT NOW()
);
CREATE INDEX idx_audit_created ON audit_logs(created_at);
