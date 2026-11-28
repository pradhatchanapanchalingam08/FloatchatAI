package com.floatchat.backend.model;

/**
 * Application roles.
 * ADMIN        - manage users, datasets, logs, analytics
 * RESEARCHER   - full data access, reports, saved dashboards
 * STUDENT      - read-only exploration, chat, dashboard, maps
 */
public enum Role {
    ADMIN,
    RESEARCHER,
    STUDENT
}
