import { apiClient } from './client'
import type { ExploreFilters, ExploreResponse, FilterOptions } from '@/types'

export async function fetchFilterOptions() {
  const { data } = await apiClient.get<FilterOptions>('/analytics/options')
  return data
}
export async function fetchExplore(filters: ExploreFilters) {
  const params = Object.fromEntries(Object.entries(filters).filter(([, v]) => v !== undefined && v !== ''))
  const { data } = await apiClient.get<ExploreResponse>('/analytics/explore', { params })
  return data
}
