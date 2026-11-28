import { apiClient } from './client'
import type { AdminAnalytics, AuditLogEntry, DatasetRecord, Role, UserSummary } from '@/types'

export const fetchUsers = async () => (await apiClient.get<UserSummary[]>('/admin/users')).data
export const createUser = async (u: { fullName: string; email: string; password: string; role: Role }) =>
  (await apiClient.post<UserSummary>('/admin/users', u)).data
export const updateUserRole = async (id: number, role: Role) =>
  (await apiClient.patch<UserSummary>(`/admin/users/${id}/role`, null, { params: { role } })).data
export const updateUserStatus = async (id: number, active: boolean) =>
  (await apiClient.patch<UserSummary>(`/admin/users/${id}/status`, null, { params: { active } })).data
export const fetchAnalytics = async () => (await apiClient.get<AdminAnalytics>('/admin/analytics')).data
export const fetchAuditLogs = async (limit = 100) => (await apiClient.get<AuditLogEntry[]>('/admin/logs', { params: { limit } })).data
export const fetchDatasets = async () => (await apiClient.get<DatasetRecord[]>('/admin/datasets')).data
export const deleteDataset = async (id: number) => { await apiClient.delete(`/admin/datasets/${id}`) }
export async function uploadDataset(file: File, name: string): Promise<DatasetRecord> {
  const form = new FormData()
  form.append('file', file)
  if (name.trim()) form.append('name', name.trim())
  const { data } = await apiClient.post<DatasetRecord>('/admin/datasets/upload', form, {
    headers: { 'Content-Type': 'multipart/form-data' },
    timeout: 300_000,
  })
  return data
}
