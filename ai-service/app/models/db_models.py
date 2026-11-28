"""
Read-side SQLAlchemy models mirroring the schema created by
backend/src/main/resources/db/migration. The AI service treats these as read-only views over
data owned by the Spring Boot backend.
"""
from sqlalchemy import Column, BigInteger, String, Float, Date, DateTime, ForeignKey, Integer
from sqlalchemy.orm import declarative_base, relationship

Base = declarative_base()


class OceanRegion(Base):
    __tablename__ = "ocean_regions"

    id = Column(BigInteger, primary_key=True)
    name = Column(String)
    ocean_basin = Column(String)
    min_lat = Column(Float)
    max_lat = Column(Float)
    min_lon = Column(Float)
    max_lon = Column(Float)
    center_lat = Column(Float)
    center_lon = Column(Float)

    floats = relationship("ArgoFloat", back_populates="region")


class ArgoFloat(Base):
    __tablename__ = "argo_floats"

    id = Column(BigInteger, primary_key=True)
    wmo_id = Column(String)
    region_id = Column(BigInteger, ForeignKey("ocean_regions.id"))
    status = Column(String)
    deploy_date = Column(Date)
    last_lat = Column(Float)
    last_lon = Column(Float)
    last_report_at = Column(DateTime)
    project_name = Column(String)

    region = relationship("OceanRegion", back_populates="floats")
    profiles = relationship("ArgoProfile", back_populates="argo_float")


class ArgoProfile(Base):
    __tablename__ = "argo_profiles"

    id = Column(BigInteger, primary_key=True)
    float_id = Column(BigInteger, ForeignKey("argo_floats.id"))
    cycle_number = Column(Integer)
    profile_date = Column(Date)
    latitude = Column(Float)
    longitude = Column(Float)

    argo_float = relationship("ArgoFloat", back_populates="profiles")
    measurements = relationship("Measurement", back_populates="profile")


class Measurement(Base):
    __tablename__ = "measurements"

    id = Column(BigInteger, primary_key=True)
    profile_id = Column(BigInteger, ForeignKey("argo_profiles.id"))
    depth_m = Column(Float)
    pressure_dbar = Column(Float)
    temperature_c = Column(Float)
    salinity_psu = Column(Float)

    profile = relationship("ArgoProfile", back_populates="measurements")
