import { apiClient } from './client'
import type { SavedDashboard } from '@/types'

export const fetchSavedDashboards = async () => (await apiClient.get<SavedDashboard[]>('/dashboards/saved')).data
export const saveDashboard = async (name: string, configJson: string) =>
  (await apiClient.post<SavedDashboard>('/dashboards/saved', { name, configJson })).data
export const deleteSavedDashboard = async (id: number) => { await apiClient.delete(`/dashboards/saved/${id}`) }
