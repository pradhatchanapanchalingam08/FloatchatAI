import { useMemo, useRef } from 'react'
import { Scatter } from 'react-chartjs-2'
import { Chart as ChartJS, LinearScale, PointElement, Tooltip } from 'chart.js'
import type { TsPoint } from '@/types'
import { useChartTheme } from '@/hooks/useChartTheme'
import { downloadDataUrl } from '@/utils/download'
import { heatColor } from '@/utils/dataUtils'
import ExportButton from './ExportButton'
import { axis, backgroundPlugin, baseOptions } from './chartUtils'

ChartJS.register(LinearScale, PointElement, Tooltip)

/** Temperature-Salinity diagram, points coloured by depth - the classic oceanographic water-mass view. */
export default function TsDiagram({ points, height = 320 }: { points: TsPoint[]; height?: number }) {
  const theme = useChartTheme()
  const ref = useRef<any>(null)
  const maxDepth = useMemo(() => Math.max(1, ...points.map((p) => p.depth)), [points])

  const data = {
    datasets: [{
      label: 'Samples',
      data: points.map((p) => ({ x: p.salinity, y: p.temperature, depth: p.depth })),
      // shallow = warm colours, deep = cold colours (matches intuition)
      backgroundColor: points.map((p) => heatColor(maxDepth - p.depth, 0, maxDepth)),
      pointRadius: 3,
    }],
  }
  const options: any = {
    ...baseOptions(theme),
    plugins: {
      legend: { display: false },
      tooltip: { callbacks: { label: (c: any) => `S ${c.raw.x} PSU · T ${c.raw.y} °C · ${c.raw.depth} m` } },
    },
    scales: { x: axis(theme, 'Salinity (PSU)'), y: axis(theme, 'Temperature (°C)') },
  }
  return (
    <div>
      <div className="flex justify-between items-center -mb-1">
        <span className="text-[11px] text-foam-500">Colour = depth (warm = shallow, cold = deep)</span>
        <ExportButton onClick={() => ref.current && downloadDataUrl(ref.current.toBase64Image('image/png', 1), 'ts-diagram.png')} />
      </div>
      <div style={{ height }}><Scatter ref={ref} data={data} options={options} plugins={[backgroundPlugin(theme.bg)]} /></div>
    </div>
  )
}
