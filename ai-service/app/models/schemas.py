"""Pydantic contracts for the AI service REST API."""
from typing import Any, Literal, Optional
from pydantic import BaseModel, Field


class ChatQueryRequest(BaseModel):
    message: str = Field(..., min_length=1, max_length=500)
    language: Literal["en", "hi", "ta"] = "en"


class ChatQueryResponse(BaseModel):
    intent: str
    answer_text: str
    insight_text: str
    chart_series: list[dict[str, Any]] = []
    map_points: list[dict[str, Any]] = []
    anomaly: Optional[dict[str, Any]] = None
    prediction: Optional[dict[str, Any]] = None


class PredictionRequest(BaseModel):
    region_name: str
    variable: Literal["temperature", "salinity"] = "temperature"
    horizon_months: int = Field(default=6, ge=1, le=24)
    language: Literal["en", "hi", "ta"] = "en"


class AnomalyRequest(BaseModel):
    region_name: str
    variable: Literal["temperature", "salinity", "pressure"] = "temperature"
    language: Literal["en", "hi", "ta"] = "en"
