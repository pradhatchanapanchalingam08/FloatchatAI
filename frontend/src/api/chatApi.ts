import { apiClient } from './client'
import type { ChatHistoryItem, ChatResponse } from '@/types'

export async function sendChatQuery(message: string, language: string): Promise<ChatResponse> {
  const { data } = await apiClient.post<ChatResponse>('/chat/query', { message, language })
  return data
}
export async function fetchSuggestions(): Promise<string[]> {
  const { data } = await apiClient.get<string[]>('/chat/suggestions')
  return data
}
export async function fetchChatHistory(limit = 15): Promise<ChatHistoryItem[]> {
  const { data } = await apiClient.get<ChatHistoryItem[]>('/chat/history', { params: { limit } })
  return data
}
