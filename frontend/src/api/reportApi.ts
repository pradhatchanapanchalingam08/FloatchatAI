import { apiClient } from './client'
import type { ReportRecord, ReportRequest } from '@/types'

export async function generateReport(req: ReportRequest): Promise<ReportRecord> {
  const { data } = await apiClient.post<ReportRecord>('/reports/generate', req)
  return data
}
export async function fetchMyReports(): Promise<ReportRecord[]> {
  const { data } = await apiClient.get<ReportRecord[]>('/reports')
  return data
}
/** Authenticated download: a plain <a href> cannot send the JWT, so fetch the PDF as a blob. */
export async function fetchReportBlob(id: number): Promise<Blob> {
  const { data } = await apiClient.get<Blob>(`/reports/${id}/download`, { responseType: 'blob' })
  return data
}
