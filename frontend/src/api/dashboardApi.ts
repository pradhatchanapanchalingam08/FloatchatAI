import { apiClient } from './client'
import type { DashboardStats } from '@/types'

export async function fetchDashboardStats() {
  const { data } = await apiClient.get<DashboardStats>('/dashboard/stats')
  return data
}
