import { useRef, useState, type FormEvent } from 'react'
import { useMutation, useQuery, useQueryClient } from '@tanstack/react-query'
import { Database, ScrollText, ShieldCheck, Trash2, Upload, UserPlus, Users, BarChart3 } from 'lucide-react'
import { format } from 'date-fns'
import {
  createUser, deleteDataset, fetchAnalytics, fetchAuditLogs, fetchDatasets, fetchUsers, updateUserRole, updateUserStatus, uploadDataset,
} from '@/api/adminApi'
import { useAuth } from '@/context/AuthContext'
import { useToast } from '@/context/ToastContext'
import type { DatasetRecord, Role } from '@/types'
import { errorMessage } from '@/utils/dataUtils'
import GlassCard from '@/components/GlassCard'
import StatCard from '@/components/StatCard'
import LoadingSpinner from '@/components/LoadingSpinner'
import RegionBarChart from '@/components/RegionBarChart'
import TrendLineChart from '@/components/TrendLineChart'

const TABS = [
  { id: 'users', label: 'Users', icon: Users }, { id: 'datasets', label: 'Datasets', icon: Database },
  { id: 'analytics', label: 'Analytics', icon: BarChart3 }, { id: 'logs', label: 'Audit log', icon: ScrollText },
] as const
type Tab = (typeof TABS)[number]['id']
const ROLES: Role[] = ['STUDENT', 'RESEARCHER', 'ADMIN']

export default function AdminPage() {
  const [tab, setTab] = useState<Tab>('users')
  return (
    <div className="flex flex-col gap-6">
      <div>
        <p className="label-eyebrow flex items-center gap-1.5"><ShieldCheck size={14} /> Administration</p>
        <h1 className="text-2xl md:text-3xl font-display font-semibold mt-1">Admin console</h1>
      </div>
      <div className="flex gap-2 flex-wrap" role="tablist">
        {TABS.map(({ id, label, icon: Icon }) => (
          <button key={id} role="tab" aria-selected={tab === id} onClick={() => setTab(id)}
            className={`px-4 py-2 rounded-xl text-sm flex items-center gap-2 transition-colors ${tab === id ? 'bg-surge-500/15 text-surge-400 font-medium' : 'text-foam-300 hover:bg-ink/10'}`}>
            <Icon size={15} />{label}
          </button>
        ))}
      </div>
      {tab === 'users' && <UsersTab />}
      {tab === 'datasets' && <DatasetsTab />}
      {tab === 'analytics' && <AnalyticsTab />}
      {tab === 'logs' && <LogsTab />}
    </div>
  )
}

function UsersTab() {
  const { user: me } = useAuth()
  const toast = useToast()
  const qc = useQueryClient()
  const users = useQuery({ queryKey: ['admin-users'], queryFn: fetchUsers })
  const refresh = () => qc.invalidateQueries({ queryKey: ['admin-users'] })
  const role = useMutation({ mutationFn: (a: { id: number; role: Role }) => updateUserRole(a.id, a.role), onSuccess: refresh, onError: (e) => toast.error(errorMessage(e)) })
  const status = useMutation({ mutationFn: (a: { id: number; active: boolean }) => updateUserStatus(a.id, a.active), onSuccess: refresh, onError: (e) => toast.error(errorMessage(e)) })

  const [form, setForm] = useState({ fullName: '', email: '', password: '', role: 'RESEARCHER' as Role })
  const create = useMutation({
    mutationFn: () => createUser(form),
    onSuccess: () => { toast.success('User created'); setForm({ fullName: '', email: '', password: '', role: 'RESEARCHER' }); refresh() },
    onError: (e) => toast.error(errorMessage(e, 'Could not create the user.')),
  })

  return (
    <div className="grid xl:grid-cols-[1fr_20rem] gap-6 items-start">
      <GlassCard>
        <h3 className="font-display font-semibold mb-4">All users</h3>
        {users.isLoading ? <LoadingSpinner /> : (
          <div className="overflow-x-auto">
            <table className="w-full text-sm">
              <thead><tr className="text-left text-foam-500 border-b border-ink/10"><th className="py-2 pr-4 font-normal">Name</th><th className="pr-4 font-normal">Email</th><th className="pr-4 font-normal">Role</th><th className="pr-4 font-normal">Status</th><th className="font-normal">Joined</th></tr></thead>
              <tbody>
                {users.data?.map((u) => (
                  <tr key={u.id} className="border-b border-ink/5">
                    <td className="py-2.5 pr-4">{u.fullName}{u.id === me?.userId && <span className="ml-2 text-[10px] text-foam-500">(you)</span>}</td>
                    <td className="pr-4 text-foam-500">{u.email}</td>
                    <td className="pr-4">
                      <select value={u.role} aria-label={`Role for ${u.email}`} onChange={(e) => role.mutate({ id: u.id, role: e.target.value as Role })} className="bg-ink/5 border border-ink/15 rounded-lg px-2 py-1 text-xs">
                        {ROLES.map((r) => <option key={r}>{r}</option>)}
                      </select>
                    </td>
                    <td className="pr-4">
                      <button onClick={() => status.mutate({ id: u.id, active: !u.active })} className={`text-xs px-2 py-1 rounded-full ${u.active ? 'bg-surge-500/15 text-surge-400' : 'bg-coral-500/15 text-coral-400'}`}>{u.active ? 'Active' : 'Deactivated'}</button>
                    </td>
                    <td className="text-foam-500">{format(new Date(u.createdAt), 'MMM d, yyyy')}</td>
                  </tr>
                ))}
              </tbody>
            </table>
          </div>
        )}
      </GlassCard>

      <GlassCard>
        <h3 className="font-display font-semibold mb-4 flex items-center gap-2"><UserPlus size={16} className="text-surge-400" /> Add user</h3>
        <form className="flex flex-col gap-3" onSubmit={(e: FormEvent) => { e.preventDefault(); create.mutate() }}>
          <div><label className="field-label" htmlFor="u-name">Full name</label><input id="u-name" required className="input-field" value={form.fullName} onChange={(e) => setForm({ ...form, fullName: e.target.value })} /></div>
          <div><label className="field-label" htmlFor="u-mail">Email</label><input id="u-mail" required type="email" className="input-field" value={form.email} onChange={(e) => setForm({ ...form, email: e.target.value })} /></div>
          <div><label className="field-label" htmlFor="u-pass">Temporary password</label><input id="u-pass" required minLength={8} type="password" className="input-field" value={form.password} onChange={(e) => setForm({ ...form, password: e.target.value })} /><p className="text-[11px] text-foam-500 mt-1">8+ characters with a letter and a digit.</p></div>
          <div><label className="field-label" htmlFor="u-role">Role</label><select id="u-role" className="input-field" value={form.role} onChange={(e) => setForm({ ...form, role: e.target.value as Role })}>{ROLES.map((r) => <option key={r}>{r}</option>)}</select></div>
          <button className="btn-primary" disabled={create.isPending}>Create user</button>
        </form>
      </GlassCard>
    </div>
  )
}

function DatasetsTab() {
  const toast = useToast()
  const qc = useQueryClient()
  const fileRef = useRef<HTMLInputElement>(null)
  const [name, setName] = useState('')
  const [file, setFile] = useState<File | null>(null)
  const [last, setLast] = useState<DatasetRecord | null>(null)
  const datasets = useQuery({ queryKey: ['admin-datasets'], queryFn: fetchDatasets })

  const refreshAll = () => { qc.invalidateQueries({ queryKey: ['admin-datasets'] }); qc.invalidateQueries({ queryKey: ['dashboard-stats'] }); qc.invalidateQueries({ queryKey: ['filter-options'] }); qc.invalidateQueries({ queryKey: ['explore'] }) }
  const upload = useMutation({
    mutationFn: () => uploadDataset(file as File, name),
    onSuccess: (d) => { setLast(d); setFile(null); setName(''); if (fileRef.current) fileRef.current.value = ''; toast.success(`Imported ${d.rowsImported.toLocaleString()} rows`); refreshAll() },
    onError: (e) => toast.error(errorMessage(e, 'Import failed.')),
  })
  const remove = useMutation({
    mutationFn: (id: number) => deleteDataset(id),
    onSuccess: () => { toast.success('Dataset deleted'); refreshAll() },
    onError: (e) => toast.error(errorMessage(e)),
  })

  return (
    <div className="grid xl:grid-cols-[20rem_1fr] gap-6 items-start">
      <GlassCard>
        <h3 className="font-display font-semibold mb-3 flex items-center gap-2"><Upload size={16} className="text-surge-400" /> Import CSV</h3>
        <form className="flex flex-col gap-3" onSubmit={(e: FormEvent) => { e.preventDefault(); if (file) upload.mutate() }}>
          <div><label className="field-label" htmlFor="d-name">Dataset name</label><input id="d-name" className="input-field" placeholder="e.g. Bay of Bengal Q1 2025" value={name} onChange={(e) => setName(e.target.value)} /></div>
          <div><label className="field-label" htmlFor="d-file">CSV file (max 25 MB)</label><input ref={fileRef} id="d-file" type="file" accept=".csv,text/csv" className="input-field file:mr-3 file:rounded-lg file:border-0 file:bg-surge-500/20 file:px-3 file:py-1 file:text-surge-400" onChange={(e) => setFile(e.target.files?.[0] ?? null)} /></div>
          <button className="btn-primary" disabled={!file || upload.isPending}>{upload.isPending ? 'Importing…' : 'Upload & import'}</button>
        </form>
        <p className="text-[11px] text-foam-500 mt-3 leading-relaxed font-mono">wmo_id,cycle,date,latitude,longitude,depth_m,pressure_dbar,temperature_c,salinity_psu</p>
        <p className="text-[11px] text-foam-500 mt-1">Rows are validated (physical ranges, ISO dates). Existing float/cycle pairs are skipped, so re-uploading is safe. The <code>ingestion/</code> tool can build this CSV from Argovis.</p>
        {last && (
          <div className="mt-4 rounded-xl border border-ink/10 p-3 text-xs">
            <p className="font-medium">{last.message}</p>
            {last.sampleErrors.length > 0 && <ul className="mt-2 text-coral-400 list-disc pl-4">{last.sampleErrors.map((e) => <li key={e}>{e}</li>)}</ul>}
          </div>
        )}
      </GlassCard>

      <GlassCard>
        <h3 className="font-display font-semibold mb-4">Imported datasets</h3>
        {datasets.isLoading ? <LoadingSpinner /> : !datasets.data?.length ? (
          <p className="text-sm text-foam-500">No imports yet. (Data bundled with the platform is not listed here.)</p>
        ) : (
          <ul className="divide-y divide-ink/10">
            {datasets.data.map((d) => (
              <li key={d.id} className="py-3 flex items-start justify-between gap-3">
                <div className="min-w-0">
                  <p className="text-sm font-medium truncate">{d.name}</p>
                  <p className="text-xs text-foam-500">{d.message}</p>
                  <p className="text-[11px] text-foam-500 mt-0.5">{d.uploadedBy} · {format(new Date(d.createdAt), 'MMM d, yyyy HH:mm')}</p>
                </div>
                <button className="btn-danger text-xs shrink-0" disabled={remove.isPending}
                  onClick={() => { if (window.confirm(`Delete "${d.name}" and all profiles it imported? This cannot be undone.`)) remove.mutate(d.id) }}>
                  <Trash2 size={13} /> Delete
                </button>
              </li>
            ))}
          </ul>
        )}
      </GlassCard>
    </div>
  )
}

function AnalyticsTab() {
  const { data, isLoading } = useQuery({ queryKey: ['admin-analytics'], queryFn: fetchAnalytics })
  if (isLoading || !data) return <LoadingSpinner />
  const days = Object.keys(data.queriesPerDay)
  return (
    <div className="flex flex-col gap-6">
      <div className="grid grid-cols-2 lg:grid-cols-4 gap-4">
        <StatCard label="Users" value={data.totalUsers} icon={Users} accent="surge" />
        <StatCard label="Floats" value={data.totalFloats} icon={Database} accent="amber" />
        <StatCard label="Imported datasets" value={data.totalDatasets} icon={Upload} accent="surge" />
        <StatCard label="Chat queries" value={data.totalQueries} icon={ScrollText} accent="coral" />
      </div>
      <div className="grid lg:grid-cols-3 gap-6">
        <GlassCard className="lg:col-span-2">
          <h3 className="font-display font-semibold mb-3">Chat queries — last 14 days</h3>
          <TrendLineChart height={240} labels={days.map((d) => d.slice(5))} datasets={[{ label: 'Queries', data: days.map((d) => data.queriesPerDay[d]), color: '#14B8A6' }]} />
        </GlassCard>
        <GlassCard>
          <h3 className="font-display font-semibold mb-3">Queries by intent</h3>
          {Object.keys(data.queriesByIntent).length ? <RegionBarChart data={data.queriesByIntent} height={240} label="Queries" /> : <p className="text-sm text-foam-500">No queries yet.</p>}
        </GlassCard>
      </div>
      <GlassCard>
        <h3 className="font-display font-semibold mb-3">Users by role</h3>
        <RegionBarChart data={data.usersByRole} height={140} label="Users" />
      </GlassCard>
    </div>
  )
}

function LogsTab() {
  const { data, isLoading } = useQuery({ queryKey: ['admin-logs'], queryFn: () => fetchAuditLogs(100) })
  return (
    <GlassCard>
      <h3 className="font-display font-semibold mb-4">Audit log (latest 100)</h3>
      {isLoading ? <LoadingSpinner /> : !data?.length ? <p className="text-sm text-foam-500">No activity recorded yet.</p> : (
        <div className="overflow-x-auto">
          <table className="w-full text-xs">
            <thead><tr className="text-left text-foam-500 border-b border-ink/10"><th className="py-2 pr-3 font-normal">Time</th><th className="pr-3 font-normal">Actor</th><th className="pr-3 font-normal">Action</th><th className="font-normal">Details</th></tr></thead>
            <tbody>
              {data.map((l) => (
                <tr key={l.id} className="border-b border-ink/5 align-top">
                  <td className="py-2 pr-3 whitespace-nowrap text-foam-500">{format(new Date(l.createdAt), 'MMM d HH:mm:ss')}</td>
                  <td className="pr-3">{l.actorEmail}</td>
                  <td className="pr-3 font-mono text-surge-400">{l.action}</td>
                  <td className="text-foam-300">{l.details}</td>
                </tr>
              ))}
            </tbody>
          </table>
        </div>
      )}
    </GlassCard>
  )
}
