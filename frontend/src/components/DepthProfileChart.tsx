import { useRef } from 'react'
import { Scatter } from 'react-chartjs-2'
import { Chart as ChartJS, Legend, LinearScale, LineElement, PointElement, Tooltip } from 'chart.js'
import type { DepthPoint } from '@/types'
import { useChartTheme } from '@/hooks/useChartTheme'
import { downloadDataUrl } from '@/utils/download'
import ExportButton from './ExportButton'
import { axis, backgroundPlugin, baseOptions } from './chartUtils'

ChartJS.register(LinearScale, PointElement, LineElement, Tooltip, Legend)

/** Vertical profile: temperature (bottom axis) and salinity (top axis) against depth (increasing downward). */
export default function DepthProfileChart({ points, height = 320 }: { points: DepthPoint[]; height?: number }) {
  const theme = useChartTheme()
  const ref = useRef<any>(null)

  const data = {
    datasets: [
      { label: 'Temperature (°C)', data: points.map((p) => ({ x: p.temperature, y: p.depth })), borderColor: '#FF6B5B', backgroundColor: '#FF6B5B', showLine: true, tension: 0.25, xAxisID: 'x', pointRadius: 3 },
      { label: 'Salinity (PSU)', data: points.map((p) => ({ x: p.salinity, y: p.depth })), borderColor: '#2DD4BF', backgroundColor: '#2DD4BF', showLine: true, tension: 0.25, xAxisID: 'x1', pointRadius: 3 },
    ],
  }
  const options: any = {
    ...baseOptions(theme),
    interaction: { mode: 'nearest', intersect: true },
    scales: {
      x: axis(theme, 'Temperature (°C)', { position: 'bottom' }),
      x1: axis(theme, 'Salinity (PSU)', { position: 'top', grid: { drawOnChartArea: false } }),
      y: axis(theme, 'Depth (m)', { reverse: true }),
    },
  }
  return (
    <div>
      <div className="flex justify-end -mb-1"><ExportButton onClick={() => ref.current && downloadDataUrl(ref.current.toBase64Image('image/png', 1), 'depth-profile.png')} /></div>
      <div style={{ height }}><Scatter ref={ref} data={data} options={options} plugins={[backgroundPlugin(theme.bg)]} /></div>
    </div>
  )
}
