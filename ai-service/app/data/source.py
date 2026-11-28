"""
Data access abstraction.

`DataSource` is the ONLY interface the AI pipeline uses to read ARGO data. `SqlDataSource` reads the
PostgreSQL schema owned by the Spring Boot backend; `InMemoryDataSource` (app/data/memory.py) is used by
tests and demos. A future live ARGO client (Argovis / INCOIS) would be another implementation of this
protocol - no NLU, insight or API code changes.

Measurement rows are plain dicts:
  temperature_c, salinity_psu, pressure_dbar, depth_m, profile_date (date), latitude, longitude, wmo_id
Float rows:
  wmo_id, status, lat, lon, last_report (date|None), region
"""
from datetime import date
from typing import Protocol

from sqlalchemy import func
from sqlalchemy.orm import Session

from app.models.db_models import ArgoFloat, ArgoProfile, Measurement, OceanRegion


class DataSource(Protocol):
    def region_names(self) -> list[str]: ...
    def region_details(self) -> list[dict]: ...
    def latest_year(self) -> int | None: ...
    def get_measurements(self, region: str | None = None, year_from: int | None = None, year_to: int | None = None,
                         min_depth: float | None = None, max_depth: float | None = None,
                         float_id: str | None = None) -> list[dict]: ...
    def get_floats(self, region: str | None = None, status: str | None = None) -> list[dict]: ...


class SqlDataSource:
    """SQLAlchemy implementation over the shared PostgreSQL database (read-only usage)."""

    def __init__(self, db: Session):
        self.db = db

    def region_names(self) -> list[str]:
        return [r.name for r in self.db.query(OceanRegion.name).order_by(OceanRegion.name)]

    def region_details(self) -> list[dict]:
        return [
            {"name": r.name, "oceanBasin": r.ocean_basin, "centerLat": r.center_lat, "centerLon": r.center_lon,
             "bounds": {"minLat": r.min_lat, "maxLat": r.max_lat, "minLon": r.min_lon, "maxLon": r.max_lon}}
            for r in self.db.query(OceanRegion).order_by(OceanRegion.name)
        ]

    def latest_year(self) -> int | None:
        latest = self.db.query(func.max(ArgoProfile.profile_date)).scalar()
        return latest.year if latest else None

    def get_measurements(self, region=None, year_from=None, year_to=None, min_depth=None, max_depth=None,
                         float_id=None) -> list[dict]:
        q = (
            self.db.query(Measurement.temperature_c, Measurement.salinity_psu, Measurement.pressure_dbar,
                          Measurement.depth_m, ArgoProfile.profile_date, ArgoProfile.latitude,
                          ArgoProfile.longitude, ArgoFloat.wmo_id)
            .join(ArgoProfile, Measurement.profile_id == ArgoProfile.id)
            .join(ArgoFloat, ArgoProfile.float_id == ArgoFloat.id)
        )
        if region:
            q = q.join(OceanRegion, ArgoFloat.region_id == OceanRegion.id).filter(OceanRegion.name == region)
        if float_id:
            q = q.filter(ArgoFloat.wmo_id == float_id)
        if year_from:
            q = q.filter(ArgoProfile.profile_date >= date(year_from, 1, 1))
        if year_to:
            q = q.filter(ArgoProfile.profile_date <= date(year_to, 12, 31))
        if min_depth is not None:
            q = q.filter(Measurement.depth_m >= min_depth)
        if max_depth is not None:
            q = q.filter(Measurement.depth_m <= max_depth)
        return [
            {"temperature_c": r[0], "salinity_psu": r[1], "pressure_dbar": r[2], "depth_m": r[3],
             "profile_date": r[4], "latitude": r[5], "longitude": r[6], "wmo_id": r[7]}
            for r in q.order_by(ArgoProfile.profile_date.asc())
        ]

    def get_floats(self, region=None, status=None) -> list[dict]:
        q = self.db.query(ArgoFloat, OceanRegion.name).outerjoin(OceanRegion, ArgoFloat.region_id == OceanRegion.id)
        if region:
            q = q.filter(OceanRegion.name == region)
        if status:
            q = q.filter(ArgoFloat.status == status.upper())
        return [
            {"wmo_id": f.wmo_id, "status": f.status, "lat": f.last_lat, "lon": f.last_lon,
             "last_report": f.last_report_at.date() if f.last_report_at else None, "region": name}
            for f, name in q.all()
        ]
