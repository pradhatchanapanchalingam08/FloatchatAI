"""POST /api/v1/chat/query - delegates to the framework-free chat pipeline."""
from fastapi import APIRouter, Depends

from app.api.deps import get_data_source
from app.models.schemas import ChatQueryRequest, ChatQueryResponse
from app.services import chat_service

router = APIRouter(prefix="/chat", tags=["chat"])


@router.post("/query", response_model=ChatQueryResponse)
def chat_query(request: ChatQueryRequest, ds=Depends(get_data_source)):
    return chat_service.answer(ds, request.message, request.language)
