"""Direct analytics endpoints: regions, forecast, anomalies, and data-driven question suggestions."""
from fastapi import APIRouter, Depends, HTTPException

from app.api.deps import get_data_source
from app.models.schemas import AnomalyRequest, PredictionRequest
from app.services import insight_service, prediction_service, recommendation_service

router = APIRouter(prefix="/analytics", tags=["analytics"])


@router.get("/regions")
def list_regions(ds=Depends(get_data_source)):
    return ds.region_details()


@router.get("/recommendations")
def recommendations(ds=Depends(get_data_source)):
    return {"suggestions": recommendation_service.recommendations(ds)}


@router.post("/predict")
def predict(req: PredictionRequest, ds=Depends(get_data_source)):
    result = prediction_service.forecast(ds.get_measurements(region=req.region_name), req.variable,
                                         req.horizon_months, req.language)
    if result is None:
        raise HTTPException(status_code=422, detail="Not enough historical data to generate a forecast.")
    return result


@router.post("/anomaly")
def anomaly(req: AnomalyRequest, ds=Depends(get_data_source)):
    result = insight_service.detect_anomalies(ds.get_measurements(region=req.region_name), req.variable, lang=req.language)
    return result or {"detected": False, "message": f"No significant {req.variable} anomalies detected."}
