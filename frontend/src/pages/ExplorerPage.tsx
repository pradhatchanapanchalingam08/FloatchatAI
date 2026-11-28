import { useMemo, useState } from 'react'
import { useNavigate, useSearchParams } from 'react-router-dom'
import { useMutation, useQuery, useQueryClient } from '@tanstack/react-query'
import { motion } from 'framer-motion'
import { Activity, Bookmark, Droplets, FileText, Layers, Sparkles, Table2, Thermometer, Trash2, Waves } from 'lucide-react'
import { fetchExplore, fetchFilterOptions } from '@/api/analyticsApi'
import { deleteSavedDashboard, fetchSavedDashboards, saveDashboard } from '@/api/savedDashboardApi'
import { useToast } from '@/context/ToastContext'
import { useDebounced } from '@/hooks/useDebounced'
import type { ExploreFilters } from '@/types'
import { errorMessage, filtersToParams, paramsToFilters, parseSavedFilters, toCsv } from '@/utils/dataUtils'
import { downloadText } from '@/utils/download'
import FilterBar from '@/components/FilterBar'
import GlassCard from '@/components/GlassCard'
import StatCard from '@/components/StatCard'
import LoadingSpinner from '@/components/LoadingSpinner'
import TrendLineChart from '@/components/TrendLineChart'
import DepthProfileChart from '@/components/DepthProfileChart'
import TsDiagram from '@/components/TsDiagram'
import HeatmapGrid from '@/components/HeatmapGrid'
import FloatMapView from '@/components/FloatMapView'

const f2 = (v: number | null | undefined, unit = '') => (v === null || v === undefined ? '—' : `${v.toFixed(2)}${unit}`)

export default function ExplorerPage() {
  const [params, setParams] = useSearchParams()
  const navigate = useNavigate()
  const toast = useToast()
  const qc = useQueryClient()
  const [saveName, setSaveName] = useState('')

  // Filters live in the URL: refresh-safe and shareable as a link.
  const filters = useMemo(() => paramsToFilters(params) as ExploreFilters, [params])
  const setFilters = (next: ExploreFilters) => setParams(filtersToParams(next), { replace: true })
  const debounced = useDebounced(filters)

  const options = useQuery({ queryKey: ['filter-options'], queryFn: fetchFilterOptions, staleTime: 5 * 60_000 })
  const explore = useQuery({ queryKey: ['explore', debounced], queryFn: () => fetchExplore(debounced), placeholderData: (prev) => prev })
  const saved = useQuery({ queryKey: ['saved-dashboards'], queryFn: fetchSavedDashboards })

  const saveMut = useMutation({
    mutationFn: () => saveDashboard(saveName.trim(), JSON.stringify(filters)),
    onSuccess: () => { setSaveName(''); qc.invalidateQueries({ queryKey: ['saved-dashboards'] }); toast.success('Dashboard saved') },
    onError: (e) => toast.error(errorMessage(e, 'Could not save the dashboard.')),
  })
  const delMut = useMutation({
    mutationFn: (id: number) => deleteSavedDashboard(id),
    onSuccess: () => qc.invalidateQueries({ queryKey: ['saved-dashboards'] }),
    onError: (e) => toast.error(errorMessage(e)),
  })

  const data = explore.data
  const hasData = !!data && data.summary.measurementCount > 0

  function exportCsv() {
    if (!data) return
    downloadText(toCsv(data.monthly.map((m) => ({ month: m.label, temperature_c: m.temperature, salinity_psu: m.salinity, pressure_dbar: m.pressure, samples: m.samples }))), 'floatchat-monthly.csv')
  }

  return (
    <div className="flex flex-col gap-6">
      <div className="flex flex-wrap items-end justify-between gap-3">
        <div>
          <p className="label-eyebrow">Visualization</p>
          <h1 className="text-2xl md:text-3xl font-display font-semibold mt-1">Data Explorer</h1>
          <p className="text-foam-500 text-sm mt-1">Filter the ARGO network and explore trends, vertical structure, water masses and float positions.</p>
        </div>
        <div className="flex gap-2">
          <button className="btn-ghost text-sm" disabled={!hasData} onClick={exportCsv}><Table2 size={15} /> CSV</button>
          <button className="btn-primary text-sm" disabled={!hasData} onClick={() => navigate(`/reports?${filtersToParams(filters).toString()}`)}>
            <FileText size={15} /> Create report
          </button>
        </div>
      </div>

      <div className="grid xl:grid-cols-[18rem_1fr] gap-6 items-start">
        {/* ---------------- Sidebar: filters + saved dashboards ---------------- */}
        <div className="flex flex-col gap-4 xl:sticky xl:top-4">
          <GlassCard>
            <h3 className="font-display font-semibold mb-3 flex items-center gap-2"><Layers size={16} className="text-surge-400" /> Filters</h3>
            <FilterBar options={options.data} value={filters} onChange={setFilters} />
          </GlassCard>

          <GlassCard>
            <h3 className="font-display font-semibold mb-3 flex items-center gap-2"><Bookmark size={16} className="text-surge-400" /> Saved dashboards</h3>
            <form className="flex gap-2 mb-3" onSubmit={(e) => { e.preventDefault(); if (saveName.trim()) saveMut.mutate() }}>
              <input className="input-field" placeholder="Name this view" maxLength={120} value={saveName} onChange={(e) => setSaveName(e.target.value)} aria-label="Dashboard name" />
              <button className="btn-primary !px-3" disabled={!saveName.trim() || saveMut.isPending}>Save</button>
            </form>
            {saved.data?.length === 0 && <p className="text-xs text-foam-500">Save the current filters to return to them in one click.</p>}
            <ul className="flex flex-col gap-1">
              {saved.data?.map((d) => (
                <li key={d.id} className="flex items-center gap-1">
                  <button className="flex-1 text-left text-sm px-2.5 py-1.5 rounded-lg hover:bg-ink/10 truncate" onClick={() => setFilters(parseSavedFilters(d.configJson) as ExploreFilters)}>{d.name}</button>
                  <button aria-label={`Delete ${d.name}`} className="p-1.5 text-foam-500 hover:text-coral-400" onClick={() => delMut.mutate(d.id)}><Trash2 size={14} /></button>
                </li>
              ))}
            </ul>
          </GlassCard>
        </div>

        {/* ---------------- Results ---------------- */}
        <div className="flex flex-col gap-6 min-w-0">
          {explore.isLoading && <LoadingSpinner label="Querying the ARGO network..." />}
          {explore.isError && <GlassCard><p className="text-coral-400 text-sm">{errorMessage(explore.error, 'Could not load data. Check that the backend is running.')}</p></GlassCard>}

          {data && !hasData && (
            <GlassCard><p className="text-sm text-foam-300">No measurements match these filters. Try widening the date range, removing the depth limits, or resetting the filters.</p></GlassCard>
          )}

          {hasData && data && (
            <motion.div initial={{ opacity: 0 }} animate={{ opacity: 1 }} className="flex flex-col gap-6">
              <div className="grid grid-cols-2 lg:grid-cols-4 gap-4">
                <StatCard label="Floats" value={data.summary.floatCount} icon={Waves} accent="surge" />
                <StatCard label="Avg temperature" value={f2(data.summary.avgTemperature, '°C')} icon={Thermometer} accent="coral" />
                <StatCard label="Avg salinity" value={f2(data.summary.avgSalinity, ' PSU')} icon={Droplets} accent="amber" />
                <StatCard label="Measurements" value={data.summary.measurementCount.toLocaleString()} icon={Activity} accent="surge" />
              </div>

              <GlassCard>
                <h3 className="font-display font-semibold mb-3 flex items-center gap-2"><Sparkles size={16} className="text-amber-400" /> AI insights</h3>
                <ul className="flex flex-col gap-2">
                  {data.insights.map((t, i) => <li key={i} className="text-sm leading-relaxed text-foam-100 flex gap-2"><span className="text-surge-400">•</span>{t}</li>)}
                </ul>
              </GlassCard>

              <GlassCard>
                <h3 className="font-display font-semibold mb-3">Temperature &amp; salinity over time</h3>
                <TrendLineChart exportName="time-series" labels={data.monthly.map((m) => m.label)} yLabel="Temperature (°C)" y1Label="Salinity (PSU)"
                  datasets={[
                    { label: 'Temperature (°C)', data: data.monthly.map((m) => m.temperature), color: '#FF6B5B' },
                    { label: 'Salinity (PSU)', data: data.monthly.map((m) => m.salinity), color: '#14B8A6', axis: 'y1' },
                  ]} />
              </GlassCard>

              <div className="grid lg:grid-cols-2 gap-6">
                <GlassCard><h3 className="font-display font-semibold mb-3">Depth profile</h3><DepthProfileChart points={data.depthProfile} /></GlassCard>
                <GlassCard><h3 className="font-display font-semibold mb-3">T–S diagram</h3><TsDiagram points={data.tsScatter} /></GlassCard>
              </div>

              <GlassCard>
                <h3 className="font-display font-semibold mb-3">Heat map — depth × month</h3>
                <HeatmapGrid cells={data.heatmap} />
              </GlassCard>

              <GlassCard>
                <h3 className="font-display font-semibold mb-3">Floats in selection</h3>
                <FloatMapView height={320} markers={data.floats.map((f) => ({
                  id: f.wmoId, lat: f.lat, lon: f.lon, status: f.status,
                  popup: <div className="text-xs"><p className="font-semibold">Float {f.wmoId}</p><p>{f.region}</p><p>{f.date}</p><p>{f.temperature}°C · {f.salinity} PSU</p></div>,
                }))} />
              </GlassCard>
            </motion.div>
          )}
        </div>
      </div>
    </div>
  )
}
