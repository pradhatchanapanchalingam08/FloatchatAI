import { useMemo, useState } from 'react'
import type { HeatCell } from '@/types'
import { heatColor, pivotHeatmap } from '@/utils/dataUtils'

/** Depth x month heat map (HTML grid: crisp, accessible via tooltips, scrolls horizontally on mobile). */
export default function HeatmapGrid({ cells }: { cells: HeatCell[] }) {
  const [metric, setMetric] = useState<'temperature' | 'salinity'>('temperature')
  const grid = useMemo(() => pivotHeatmap(cells, metric), [cells, metric])
  const unit = metric === 'temperature' ? '°C' : 'PSU'

  if (cells.length === 0) return <p className="text-sm text-foam-500">No data for the current filters.</p>

  return (
    <div>
      <div className="flex items-center justify-between mb-3 gap-3 flex-wrap">
        <div className="flex gap-1">
          {(['temperature', 'salinity'] as const).map((m) => (
            <button key={m} onClick={() => setMetric(m)}
              className={`px-3 py-1 rounded-lg text-xs capitalize ${metric === m ? 'bg-surge-500/20 text-surge-400' : 'text-foam-500 hover:bg-ink/10'}`}>{m}</button>
          ))}
        </div>
        <div className="flex items-center gap-2 text-[11px] text-foam-500">
          <span>{grid.min.toFixed(1)}{unit}</span>
          <div className="h-2 w-28 rounded" style={{ background: `linear-gradient(90deg, ${heatColor(grid.min, grid.min, grid.max)}, ${heatColor((grid.min + grid.max) / 2, grid.min, grid.max)}, ${heatColor(grid.max, grid.min, grid.max)})` }} />
          <span>{grid.max.toFixed(1)}{unit}</span>
        </div>
      </div>
      <div className="overflow-x-auto">
        <table className="border-separate border-spacing-[2px] text-[10px]" aria-label={`${metric} by depth and month`}>
          <thead>
            <tr>
              <th className="sticky left-0 pr-2 text-right font-normal text-foam-500">m \ month</th>
              {grid.months.map((m, i) => (
                <th key={m} className="font-normal text-foam-500 min-w-[22px]">{i % 3 === 0 ? m.slice(2) : ''}</th>
              ))}
            </tr>
          </thead>
          <tbody>
            {grid.depths.map((d, di) => (
              <tr key={d}>
                <th className="sticky left-0 pr-2 text-right font-mono font-normal text-foam-500">{d}</th>
                {grid.values[di].map((v, mi) => (
                  <td key={mi} title={v === null ? 'no data' : `${grid.months[mi]} · ${d} m · ${v} ${unit}`}
                    className="h-6 min-w-[22px] rounded-[3px]" style={{ background: heatColor(v, grid.min, grid.max) }} />
                ))}
              </tr>
            ))}
          </tbody>
        </table>
      </div>
    </div>
  )
}
