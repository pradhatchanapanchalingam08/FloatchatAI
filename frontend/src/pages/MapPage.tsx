import { useState } from 'react'
import { useQuery } from '@tanstack/react-query'
import { Search } from 'lucide-react'
import { fetchFloatDetail, fetchFloats } from '@/api/floatApi'
import { fetchFilterOptions } from '@/api/analyticsApi'
import { useDebounced } from '@/hooks/useDebounced'
import { errorMessage } from '@/utils/dataUtils'
import GlassCard from '@/components/GlassCard'
import LoadingSpinner from '@/components/LoadingSpinner'
import FloatMapView from '@/components/FloatMapView'
import TrendLineChart from '@/components/TrendLineChart'

const LEGEND = [['ACTIVE', '#14B8A6'], ['INACTIVE', '#92A9B8'], ['RETRIEVED', '#F2B84B']]

export default function MapPage() {
  const [region, setRegion] = useState('')
  const [ocean, setOcean] = useState('')
  const [status, setStatus] = useState('')
  const [query, setQuery] = useState('')
  const [selected, setSelected] = useState<string | null>(null)
  const q = useDebounced(query)

  const options = useQuery({ queryKey: ['filter-options'], queryFn: fetchFilterOptions, staleTime: 5 * 60_000 })
  const floats = useQuery({
    queryKey: ['floats', region, ocean, status, q],
    queryFn: () => fetchFloats({ region: region || undefined, ocean: ocean || undefined, status: status || undefined, q: q || undefined }),
  })
  const detail = useQuery({ queryKey: ['float-detail', selected], queryFn: () => fetchFloatDetail(selected as string), enabled: !!selected })

  return (
    <div className="flex flex-col gap-4">
      <div className="flex flex-wrap items-end justify-between gap-4">
        <div>
          <p className="label-eyebrow">Interactive GIS</p>
          <h1 className="text-2xl md:text-3xl font-display font-semibold mt-1">Float Map</h1>
          <p className="text-foam-500 text-sm mt-1">{floats.data ? `${floats.data.length} floats` : ' '} · click a marker for its latest readings</p>
        </div>
        <div className="flex flex-wrap gap-2">
          <div className="relative">
            <Search size={14} className="absolute left-3 top-1/2 -translate-y-1/2 text-foam-500" />
            <input className="input-field !pl-8 !w-40 font-mono" placeholder="Float ID" value={query} onChange={(e) => setQuery(e.target.value)} aria-label="Search float ID" />
          </div>
          <select className="input-field !w-44" value={region} onChange={(e) => setRegion(e.target.value)} aria-label="Region">
            <option value="">All regions</option>{options.data?.regions.map((r) => <option key={r}>{r}</option>)}
          </select>
          <select className="input-field !w-36" value={ocean} onChange={(e) => setOcean(e.target.value)} aria-label="Ocean">
            <option value="">All oceans</option>{options.data?.oceans.map((o) => <option key={o}>{o}</option>)}
          </select>
          <select className="input-field !w-36" value={status} onChange={(e) => setStatus(e.target.value)} aria-label="Status">
            <option value="">All statuses</option><option value="ACTIVE">Active</option><option value="INACTIVE">Inactive</option><option value="RETRIEVED">Retrieved</option>
          </select>
        </div>
      </div>

      <div className="grid lg:grid-cols-3 gap-4">
        <div className="lg:col-span-2 flex flex-col gap-2">
          {floats.isLoading ? <LoadingSpinner label="Loading floats..." /> : floats.isError ? (
            <GlassCard><p className="text-coral-400 text-sm">{errorMessage(floats.error)}</p></GlassCard>
          ) : (
            <FloatMapView height="min(65vh, 560px)" selectedId={selected} onSelect={setSelected}
              markers={(floats.data ?? []).map((f) => ({ id: f.wmoId, lat: f.lastLat, lon: f.lastLon, status: f.status,
                popup: <div className="text-xs"><p className="font-semibold">Float {f.wmoId}</p><p>{f.regionName}</p><p>{f.status}</p></div> }))} />
          )}
          <div className="flex gap-4 text-xs text-foam-500">
            {LEGEND.map(([n, c]) => <span key={n} className="flex items-center gap-1.5"><i className="h-2.5 w-2.5 rounded-full inline-block" style={{ background: c }} />{n.charAt(0) + n.slice(1).toLowerCase()}</span>)}
          </div>
        </div>

        <GlassCard className="overflow-y-auto max-h-[70vh]">
          {!selected && <p className="text-foam-500 text-sm">Select a float to see its temperature, salinity, pressure and depth readings, plus its history.</p>}
          {selected && detail.isLoading && <LoadingSpinner label="Loading float..." />}
          {selected && detail.isError && <p className="text-coral-400 text-sm">{errorMessage(detail.error)}</p>}
          {detail.data && selected && (
            <div className="flex flex-col gap-4">
              <div>
                <h3 className="font-display font-semibold text-lg font-mono">{detail.data.floatInfo.wmoId}</h3>
                <p className="text-sm text-foam-500">{detail.data.floatInfo.regionName} · {detail.data.floatInfo.status}</p>
                <p className="text-xs text-foam-500 mt-1">Deployed {detail.data.floatInfo.deployDate} · {detail.data.floatInfo.projectName}</p>
              </div>

              <div>
                <p className="field-label">Latest profile{detail.data.recentMeasurements[0] ? ` — ${detail.data.recentMeasurements[0].profileDate}` : ''}</p>
                <div className="overflow-x-auto">
                  <table className="w-full text-xs font-mono">
                    <thead><tr className="text-foam-500 text-left"><th className="pb-1 font-normal">Depth m</th><th className="font-normal">Temp °C</th><th className="font-normal">Sal PSU</th><th className="font-normal">Press dbar</th></tr></thead>
                    <tbody>
                      {detail.data.recentMeasurements.map((m, i) => (
                        <tr key={i} className="border-t border-ink/10"><td className="py-1">{m.depthM}</td><td>{m.temperatureC}</td><td>{m.salinityPsu}</td><td>{m.pressureDbar}</td></tr>
                      ))}
                    </tbody>
                  </table>
                </div>
              </div>

              {detail.data.history.length > 1 && (
                <div>
                  <p className="field-label">History (monthly mean)</p>
                  <TrendLineChart height={200} labels={detail.data.history.map((h) => h.label)} yLabel="°C" y1Label="PSU"
                    datasets={[
                      { label: 'Temp', data: detail.data.history.map((h) => h.temperature), color: '#FF6B5B' },
                      { label: 'Sal', data: detail.data.history.map((h) => h.salinity), color: '#14B8A6', axis: 'y1' },
                    ]} />
                </div>
              )}
            </div>
          )}
        </GlassCard>
      </div>
    </div>
  )
}
