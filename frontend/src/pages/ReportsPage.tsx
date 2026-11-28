import { useState, type FormEvent } from 'react'
import { useSearchParams } from 'react-router-dom'
import { useMutation, useQuery, useQueryClient } from '@tanstack/react-query'
import { motion } from 'framer-motion'
import { Download, FileText, Sparkles } from 'lucide-react'
import { format } from 'date-fns'
import { fetchFilterOptions } from '@/api/analyticsApi'
import { fetchMyReports, fetchReportBlob, generateReport } from '@/api/reportApi'
import { useAuth } from '@/context/AuthContext'
import { useToast } from '@/context/ToastContext'
import type { ExploreFilters, ReportRecord } from '@/types'
import { errorMessage, paramsToFilters } from '@/utils/dataUtils'
import { downloadBlob } from '@/utils/download'
import FilterBar from '@/components/FilterBar'
import GlassCard from '@/components/GlassCard'
import LoadingSpinner from '@/components/LoadingSpinner'

export default function ReportsPage() {
  const { user } = useAuth()
  const toast = useToast()
  const qc = useQueryClient()
  const [params] = useSearchParams()
  const [title, setTitle] = useState('Ocean Insight Report')
  const [filters, setFilters] = useState<ExploreFilters>(() => paramsToFilters(params) as ExploreFilters)
  const [busyId, setBusyId] = useState<number | null>(null)

  const canCreate = user?.role === 'ADMIN' || user?.role === 'RESEARCHER'
  const options = useQuery({ queryKey: ['filter-options'], queryFn: fetchFilterOptions, staleTime: 5 * 60_000 })
  const reports = useQuery({ queryKey: ['reports'], queryFn: fetchMyReports })

  const num = (v?: string) => (v && v.trim() !== '' ? Number(v) : undefined)
  const create = useMutation({
    mutationFn: () => generateReport({
      title, regionName: filters.region || undefined, ocean: filters.ocean || undefined, floatId: filters.floatId || undefined,
      fromDate: filters.from || undefined, toDate: filters.to || undefined, minDepth: num(filters.minDepth), maxDepth: num(filters.maxDepth),
    }),
    onSuccess: async (r) => {
      qc.invalidateQueries({ queryKey: ['reports'] })
      toast.success('Report generated')
      await download(r)
    },
    onError: (e) => toast.error(errorMessage(e, 'Could not generate the report.')),
  })

  async function download(r: ReportRecord) {
    setBusyId(r.id)
    try {
      downloadBlob(await fetchReportBlob(r.id), `${r.title.replace(/[^A-Za-z0-9._-]+/g, '_')}.pdf`)
    } catch (e) {
      toast.error(errorMessage(e, 'Download failed.'))
    } finally {
      setBusyId(null)
    }
  }

  return (
    <div className="flex flex-col gap-6">
      <div>
        <p className="label-eyebrow">One-click reporting</p>
        <h1 className="text-2xl md:text-3xl font-display font-semibold mt-1">Reports</h1>
        <p className="text-foam-500 text-sm mt-1">A PDF with statistics, AI-written insights, trend and depth charts, and a float location map for your selection.</p>
      </div>

      <div className="grid lg:grid-cols-3 gap-6 items-start">
        <motion.div initial={{ opacity: 0, y: 10 }} animate={{ opacity: 1, y: 0 }} className="lg:col-span-1">
          <GlassCard>
            <h3 className="font-display font-semibold mb-4">New report</h3>
            {!canCreate ? (
              <p className="text-sm text-foam-500">Report generation is available to Researcher and Admin accounts. You can still download reports shared with you.</p>
            ) : (
              <form onSubmit={(e: FormEvent) => { e.preventDefault(); create.mutate() }} className="flex flex-col gap-4">
                <div>
                  <label className="field-label" htmlFor="r-title">Title</label>
                  <input id="r-title" className="input-field" value={title} maxLength={160} required onChange={(e) => setTitle(e.target.value)} />
                </div>
                <FilterBar options={options.data} value={filters} onChange={setFilters} />
                <button type="submit" disabled={create.isPending || !title.trim()} className="btn-primary"><Sparkles size={16} />{create.isPending ? 'Generating…' : 'Generate PDF'}</button>
              </form>
            )}
          </GlassCard>
        </motion.div>

        <motion.div initial={{ opacity: 0, y: 10 }} animate={{ opacity: 1, y: 0 }} transition={{ delay: 0.08 }} className="lg:col-span-2">
          <GlassCard>
            <h3 className="font-display font-semibold mb-4">Your reports</h3>
            {reports.isLoading ? <LoadingSpinner /> : !reports.data?.length ? (
              <p className="text-foam-500 text-sm">No reports yet.</p>
            ) : (
              <ul className="divide-y divide-ink/10">
                {reports.data.map((r) => (
                  <li key={r.id} className="py-3 flex items-center justify-between gap-4">
                    <div className="flex items-center gap-3 min-w-0">
                      <div className="rounded-lg bg-surge-500/10 text-surge-400 p-2 shrink-0"><FileText size={18} /></div>
                      <div className="min-w-0">
                        <p className="text-sm truncate">{r.title}</p>
                        <p className="text-xs text-foam-500">{format(new Date(r.createdAt), 'MMM d, yyyy · HH:mm')}</p>
                      </div>
                    </div>
                    <button className="btn-ghost !px-3 !py-2 text-xs shrink-0" disabled={busyId === r.id} onClick={() => download(r)}>
                      <Download size={14} />{busyId === r.id ? '…' : 'Download'}
                    </button>
                  </li>
                ))}
              </ul>
            )}
          </GlassCard>
        </motion.div>
      </div>
    </div>
  )
}
