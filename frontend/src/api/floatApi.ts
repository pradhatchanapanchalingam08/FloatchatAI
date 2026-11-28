import { apiClient } from './client'
import type { ArgoFloatDTO, FloatDetailDTO } from '@/types'

export async function fetchFloats(params?: { region?: string; ocean?: string; status?: string; q?: string }) {
  const { data } = await apiClient.get<ArgoFloatDTO[]>('/floats', { params })
  return data
}
export async function fetchFloatDetail(wmoId: string) {
  const { data } = await apiClient.get<FloatDetailDTO>(`/floats/${encodeURIComponent(wmoId)}`)
  return data
}
