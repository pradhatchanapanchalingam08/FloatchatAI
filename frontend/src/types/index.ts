// ---------------------------------------------------------------- Auth
export type Role = 'ADMIN' | 'RESEARCHER' | 'STUDENT'

export interface AuthUser {
  userId: number
  fullName: string
  email: string
  role: Role
  preferredLang: string
  token: string
}
export interface LoginPayload { email: string; password: string }
export interface RegisterPayload { fullName: string; email: string; password: string; role: Role }

// ---------------------------------------------------------------- Floats / Map
export interface ArgoFloatDTO {
  id: number
  wmoId: string
  regionName: string
  status: 'ACTIVE' | 'INACTIVE' | 'RETRIEVED'
  deployDate: string
  lastLat: number
  lastLon: number
  lastReportAt: string
  projectName: string
}
export interface MeasurementDTO {
  wmoId: string
  profileDate: string
  latitude: number
  longitude: number
  depthM: number
  pressureDbar: number
  temperatureC: number
  salinityPsu: number
}
export interface FloatDetailDTO {
  floatInfo: ArgoFloatDTO
  recentMeasurements: MeasurementDTO[]
  history: MonthlyPoint[]
}

// ---------------------------------------------------------------- Explorer / analytics
export interface ExploreFilters {
  region?: string
  ocean?: string
  floatId?: string
  from?: string
  to?: string
  minDepth?: string
  maxDepth?: string
}
export interface FilterOptions {
  regions: string[]
  oceans: string[]
  floatIds: string[]
  minDate: string | null
  maxDate: string | null
  maxDepth: number
}
export interface Summary {
  measurementCount: number
  floatCount: number
  avgTemperature: number | null
  avgSalinity: number | null
  minTemperature: number | null
  maxTemperature: number | null
  avgPressure: number | null
  firstDate: string | null
  lastDate: string | null
}
export interface MonthlyPoint { label: string; temperature: number; salinity: number; pressure: number; samples: number }
export interface DepthPoint { depth: number; temperature: number; salinity: number; pressure: number }
export interface HeatCell { month: string; depth: number; temperature: number; salinity: number }
export interface TsPoint { temperature: number; salinity: number; depth: number }
export interface FloatPoint {
  wmoId: string
  region: string
  lat: number
  lon: number
  date: string
  temperature: number
  salinity: number
  status: string
}
export interface ExploreResponse {
  summary: Summary
  monthly: MonthlyPoint[]
  depthProfile: DepthPoint[]
  heatmap: HeatCell[]
  tsScatter: TsPoint[]
  floats: FloatPoint[]
  insights: string[]
}

// ---------------------------------------------------------------- Dashboard
export interface MonthlyTrendPoint { label: string; value: number }
export interface RecentQuery { queryText: string; detectedIntent: string; createdAt: string }
export interface DashboardStats {
  dataThrough: string | null
  totalMeasurements: number
  totalFloats: number
  activeFloats: number
  oceanRegions: number
  avgTemperature: number
  avgSalinity: number
  recentQueries: RecentQuery[]
  floatsByRegion: Record<string, number>
  monthlyTemperatureTrend: MonthlyTrendPoint[]
  monthlySalinityTrend: MonthlyTrendPoint[]
}

// ---------------------------------------------------------------- Chat
export interface ChartSeriesPoint {
  label: string
  temperature?: number | null
  salinity?: number | null
  pressure?: number | null
  value?: number | null
  type?: 'historical' | 'forecast'
}
export interface MapPoint { wmoId: string; lat: number; lon: number; value: number | null; date: string | null; status?: string }
export interface AnomalyPayload { detected: boolean; count: number; points: { month: string; value: number; z_score: number }[]; explanation: string }
export interface PredictionPayload {
  variable: string
  history: { label: string; value: number; type: string }[]
  forecast: { label: string; value: number; type: string }[]
  trend_per_year: number
  explanation: string
}
export interface ChatResponse {
  intent: string
  answerText: string
  insightText: string
  chartSeries: ChartSeriesPoint[]
  mapPoints: MapPoint[]
  anomaly: AnomalyPayload | null
  prediction: PredictionPayload | null
}
export interface ChatMessage { id: string; role: 'user' | 'assistant'; text: string; response?: ChatResponse; timestamp: string }
export interface ChatHistoryItem { id: number; queryText: string; detectedIntent: string; responseSummary: string; createdAt: string }

// ---------------------------------------------------------------- Reports
export interface ReportRequest {
  title: string
  regionName?: string
  ocean?: string
  floatId?: string
  fromDate?: string
  toDate?: string
  minDepth?: number
  maxDepth?: number
}
export interface ReportRecord { id: number; title: string; filtersJson: string; createdAt: string }

// ---------------------------------------------------------------- Admin
export interface UserSummary { id: number; fullName: string; email: string; role: Role; active: boolean; createdAt: string }
export interface AuditLogEntry { id: number; actorEmail: string; action: string; details: string; createdAt: string }
export interface DatasetRecord {
  id: number
  name: string
  source: string
  status: string
  rowsImported: number
  rowsRejected: number
  message: string | null
  uploadedBy: string
  createdAt: string
  sampleErrors: string[]
}
export interface AdminAnalytics {
  totalUsers: number
  totalFloats: number
  totalDatasets: number
  totalQueries: number
  usersByRole: Record<string, number>
  queriesByIntent: Record<string, number>
  queriesPerDay: Record<string, number>
}

// ---------------------------------------------------------------- Saved dashboards
export interface SavedDashboard { id: number; name: string; configJson: string }
