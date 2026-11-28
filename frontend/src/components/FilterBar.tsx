import { RotateCcw } from 'lucide-react'
import type { ExploreFilters, FilterOptions } from '@/types'

interface Props {
  options: FilterOptions | undefined
  value: ExploreFilters
  onChange: (next: ExploreFilters) => void
  /** Compact = single column (sidebar) */
  compact?: boolean
}

/** Region / Ocean / Float ID / Date range / Depth range - shared by Explorer and Reports. */
export default function FilterBar({ options, value, onChange, compact = true }: Props) {
  const set = (patch: Partial<ExploreFilters>) => onChange({ ...value, ...patch })
  const grid = compact ? 'grid grid-cols-1 gap-3' : 'grid sm:grid-cols-2 lg:grid-cols-4 gap-3'

  return (
    <div className={grid}>
      <div>
        <label className="field-label" htmlFor="f-region">Region</label>
        <select id="f-region" className="input-field" value={value.region ?? ''} onChange={(e) => set({ region: e.target.value })}>
          <option value="">All regions</option>
          {options?.regions.map((r) => <option key={r}>{r}</option>)}
        </select>
      </div>
      <div>
        <label className="field-label" htmlFor="f-ocean">Ocean</label>
        <select id="f-ocean" className="input-field" value={value.ocean ?? ''} onChange={(e) => set({ ocean: e.target.value })}>
          <option value="">All oceans</option>
          {options?.oceans.map((o) => <option key={o}>{o}</option>)}
        </select>
      </div>
      <div>
        <label className="field-label" htmlFor="f-float">Float ID</label>
        <input id="f-float" list="float-ids" className="input-field font-mono" placeholder="e.g. 2900007" value={value.floatId ?? ''}
          onChange={(e) => set({ floatId: e.target.value.trim() })} />
        <datalist id="float-ids">{options?.floatIds.map((f) => <option key={f} value={f} />)}</datalist>
      </div>
      <div className="grid grid-cols-2 gap-2">
        <div>
          <label className="field-label" htmlFor="f-from">From</label>
          <input id="f-from" type="date" className="input-field" min={options?.minDate ?? undefined} max={options?.maxDate ?? undefined}
            value={value.from ?? ''} onChange={(e) => set({ from: e.target.value })} />
        </div>
        <div>
          <label className="field-label" htmlFor="f-to">To</label>
          <input id="f-to" type="date" className="input-field" min={options?.minDate ?? undefined} max={options?.maxDate ?? undefined}
            value={value.to ?? ''} onChange={(e) => set({ to: e.target.value })} />
        </div>
      </div>
      <div className="grid grid-cols-2 gap-2">
        <div>
          <label className="field-label" htmlFor="f-min">Min depth (m)</label>
          <input id="f-min" type="number" min={0} className="input-field" value={value.minDepth ?? ''} onChange={(e) => set({ minDepth: e.target.value })} />
        </div>
        <div>
          <label className="field-label" htmlFor="f-max">Max depth (m)</label>
          <input id="f-max" type="number" min={0} className="input-field" placeholder={options ? String(options.maxDepth) : ''} value={value.maxDepth ?? ''} onChange={(e) => set({ maxDepth: e.target.value })} />
        </div>
      </div>
      <button type="button" className="btn-ghost text-sm" onClick={() => onChange({})}><RotateCcw size={14} /> Reset filters</button>
    </div>
  )
}
