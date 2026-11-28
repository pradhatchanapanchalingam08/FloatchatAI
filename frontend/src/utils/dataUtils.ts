// Pure helpers (no DOM, no React) so they can be unit-tested in isolation.

export interface HeatInput { month: string; depth: number; temperature: number; salinity: number }
export interface HeatGrid {
  months: string[]
  depths: number[]
  values: (number | null)[][]   // values[depthIndex][monthIndex]
  min: number
  max: number
}

/** Pivot flat (month, depth, value) cells into a depth x month grid. */
export function pivotHeatmap(cells: HeatInput[], metric: 'temperature' | 'salinity'): HeatGrid {
  const months = [...new Set(cells.map((c) => c.month))].sort()
  const depths = [...new Set(cells.map((c) => c.depth))].sort((a, b) => a - b)
  const mIdx = new Map(months.map((m, i) => [m, i]))
  const dIdx = new Map(depths.map((d, i) => [d, i]))
  const values: (number | null)[][] = depths.map(() => months.map(() => null))
  let min = Infinity
  let max = -Infinity
  for (const c of cells) {
    const v = c[metric]
    values[dIdx.get(c.depth)!][mIdx.get(c.month)!] = v
    if (v < min) min = v
    if (v > max) max = v
  }
  if (!isFinite(min)) { min = 0; max = 1 }
  return { months, depths, values, min, max }
}

const STOPS: [number, number, number][] = [
  [37, 99, 235],   // cold  - blue
  [20, 184, 166],  // teal
  [245, 200, 70],  // amber
  [229, 80, 63],   // warm  - coral
]

/** Maps value in [min,max] to a blue -> teal -> amber -> coral colour. */
export function heatColor(value: number | null, min: number, max: number): string {
  if (value === null || Number.isNaN(value)) return 'transparent'
  const t = max === min ? 0.5 : Math.min(1, Math.max(0, (value - min) / (max - min)))
  const scaled = t * (STOPS.length - 1)
  const i = Math.min(STOPS.length - 2, Math.floor(scaled))
  const f = scaled - i
  const [a, b] = [STOPS[i], STOPS[i + 1]]
  const mix = (k: number) => Math.round(a[k] + (b[k] - a[k]) * f)
  return `rgb(${mix(0)}, ${mix(1)}, ${mix(2)})`
}

/** RFC-4180-style CSV with quoting for commas, quotes and newlines. */
export function toCsv(rows: Record<string, unknown>[]): string {
  if (rows.length === 0) return ''
  const cols = Object.keys(rows[0])
  const esc = (v: unknown) => {
    const s = v === null || v === undefined ? '' : String(v)
    return /[",\n\r]/.test(s) ? `"${s.replace(/"/g, '""')}"` : s
  }
  return [cols.join(','), ...rows.map((r) => cols.map((c) => esc(r[c])).join(','))].join('\n')
}

/** Drop empty filter values and serialise to URL search params. */
export function filtersToParams<T extends object>(filters: T): URLSearchParams {
  const p = new URLSearchParams()
  Object.entries(filters as Record<string, unknown>).forEach(([k, v]) => {
    if (v !== undefined && v !== null && String(v).trim() !== '') p.set(k, String(v))
  })
  return p
}

const FILTER_KEYS = ['region', 'ocean', 'floatId', 'from', 'to', 'minDepth', 'maxDepth'] as const

/** Read only known filter keys from URL params (ignores anything else). */
export function paramsToFilters(params: URLSearchParams): Record<string, string> {
  const out: Record<string, string> = {}
  for (const k of FILTER_KEYS) {
    const v = params.get(k)
    if (v) out[k] = v
  }
  return out
}

/** Safe parse of a saved-dashboard config; returns {} for corrupt JSON. */
export function parseSavedFilters(json: string): Record<string, string> {
  try {
    const raw = JSON.parse(json)
    if (!raw || typeof raw !== 'object') return {}
    const out: Record<string, string> = {}
    for (const k of FILTER_KEYS) if (typeof raw[k] === 'string' && raw[k]) out[k] = raw[k]
    return out
  } catch {
    return {}
  }
}

/** Best-effort human message from an Axios-style error. */
export function errorMessage(err: unknown, fallback = 'Something went wrong. Please try again.'): string {
  const e = err as { response?: { data?: { message?: string } }; message?: string }
  return e?.response?.data?.message || fallback
}
