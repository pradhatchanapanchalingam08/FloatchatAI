import { useQuery } from '@tanstack/react-query'
import { motion } from 'framer-motion'
import { Droplets, Globe2, MessageSquareText, Thermometer, Waves } from 'lucide-react'
import { format } from 'date-fns'
import { fetchDashboardStats } from '@/api/dashboardApi'
import { errorMessage } from '@/utils/dataUtils'
import StatCard from '@/components/StatCard'
import GlassCard from '@/components/GlassCard'
import LoadingSpinner from '@/components/LoadingSpinner'
import TrendLineChart from '@/components/TrendLineChart'
import RegionBarChart from '@/components/RegionBarChart'

export default function DashboardPage() {
  const { data, isLoading, isError, error } = useQuery({ queryKey: ['dashboard-stats'], queryFn: fetchDashboardStats })

  if (isLoading) return <LoadingSpinner label="Loading dashboard..." />
  if (isError || !data) {
    return <GlassCard><p className="text-coral-400 text-sm">{errorMessage(error, 'Could not load dashboard statistics. Please check the backend connection.')}</p></GlassCard>
  }

  const labels = data.monthlyTemperatureTrend.map((p) => p.label)
  const empty = data.totalMeasurements === 0

  return (
    <div className="flex flex-col gap-6">
      <div>
        <p className="label-eyebrow">Overview</p>
        <h1 className="text-2xl md:text-3xl font-display font-semibold mt-1">Ocean Data Dashboard</h1>
        <p className="text-foam-500 text-sm mt-1">
          {data.dataThrough ? `ARGO data through ${format(new Date(data.dataThrough), 'MMMM yyyy')} · ${data.totalMeasurements.toLocaleString()} measurements` : 'No ARGO data has been loaded yet.'}
        </p>
      </div>

      {empty && (
        <GlassCard>
          <p className="text-sm">The database has no measurements yet. An administrator can import data from <strong>Admin → Datasets</strong> (CSV upload), or start the stack with the sample dataset enabled.</p>
        </GlassCard>
      )}

      <div className="grid grid-cols-2 lg:grid-cols-5 gap-4">
        <StatCard label="Total floats" value={data.totalFloats} icon={Waves} accent="surge" delay={0} />
        <StatCard label="Active floats" value={data.activeFloats} icon={Waves} accent="surge" delay={0.04} />
        <StatCard label="Ocean regions" value={data.oceanRegions} icon={Globe2} accent="amber" delay={0.08} />
        <StatCard label="Avg temperature" value={`${data.avgTemperature}°C`} icon={Thermometer} accent="coral" delay={0.12} />
        <StatCard label="Avg salinity" value={`${data.avgSalinity} PSU`} icon={Droplets} accent="surge" delay={0.16} />
      </div>

      <div className="grid lg:grid-cols-3 gap-6">
        <motion.div initial={{ opacity: 0 }} animate={{ opacity: 1 }} transition={{ delay: 0.2 }} className="lg:col-span-2">
          <GlassCard>
            <h3 className="font-display font-semibold mb-4">Temperature &amp; salinity — latest 12 months of data</h3>
            <TrendLineChart exportName="dashboard-trend" labels={labels} yLabel="Temperature (°C)" y1Label="Salinity (PSU)"
              datasets={[
                { label: 'Temperature (°C)', data: data.monthlyTemperatureTrend.map((p) => p.value), color: '#FF6B5B' },
                { label: 'Salinity (PSU)', data: data.monthlySalinityTrend.map((p) => p.value), color: '#14B8A6', axis: 'y1' },
              ]} />
          </GlassCard>
        </motion.div>
        <motion.div initial={{ opacity: 0 }} animate={{ opacity: 1 }} transition={{ delay: 0.25 }}>
          <GlassCard>
            <h3 className="font-display font-semibold mb-4">Floats by region</h3>
            <RegionBarChart data={data.floatsByRegion} label="Floats" />
          </GlassCard>
        </motion.div>
      </div>

      <GlassCard>
        <h3 className="font-display font-semibold mb-4 flex items-center gap-2"><MessageSquareText size={18} className="text-surge-400" /> Recent AI chat queries</h3>
        {data.recentQueries.length === 0 ? (
          <p className="text-foam-500 text-sm">No queries yet — try the AI Chat page.</p>
        ) : (
          <ul className="divide-y divide-ink/10">
            {data.recentQueries.map((q, i) => (
              <li key={i} className="py-3 flex items-center justify-between gap-4">
                <div className="min-w-0">
                  <p className="text-sm truncate">{q.queryText}</p>
                  <p className="text-xs text-foam-500">{format(new Date(q.createdAt), 'MMM d, yyyy · HH:mm')}</p>
                </div>
                <span className="text-[11px] uppercase tracking-wide px-2 py-1 rounded-full bg-surge-500/10 text-surge-400 shrink-0">{q.detectedIntent?.replace(/_/g, ' ')}</span>
              </li>
            ))}
          </ul>
        )}
      </GlassCard>
    </div>
  )
}
