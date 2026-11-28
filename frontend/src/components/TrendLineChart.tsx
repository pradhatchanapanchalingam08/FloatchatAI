import { useRef } from 'react'
import { Line } from 'react-chartjs-2'
import {
  CategoryScale, Chart as ChartJS, Filler, Legend, LinearScale, LineElement, PointElement, Tooltip,
} from 'chart.js'
import { useChartTheme } from '@/hooks/useChartTheme'
import { downloadDataUrl } from '@/utils/download'
import ExportButton from './ExportButton'
import { axis, backgroundPlugin, baseOptions } from './chartUtils'

ChartJS.register(CategoryScale, LinearScale, PointElement, LineElement, Tooltip, Legend, Filler)

export interface LineDataset {
  label: string
  data: (number | null)[]
  color: string
  dashed?: boolean
  /** 'y1' draws against a second (right) axis - used for series with a different unit. */
  axis?: 'y' | 'y1'
}

interface Props {
  labels: string[]
  datasets: LineDataset[]
  yLabel?: string
  y1Label?: string
  height?: number
  exportName?: string
}

/** Theme-aware time-series chart with optional second axis and PNG export. */
export default function TrendLineChart({ labels, datasets, yLabel, y1Label, height = 280, exportName }: Props) {
  const theme = useChartTheme()
  const ref = useRef<any>(null)
  const hasY1 = datasets.some((d) => d.axis === 'y1')

  const data = {
    labels,
    datasets: datasets.map((d) => ({
      label: d.label, data: d.data, borderColor: d.color, backgroundColor: `${d.color}22`,
      pointRadius: labels.length > 40 ? 0 : 3, pointHoverRadius: 5, pointBackgroundColor: d.color,
      tension: 0.3, fill: !hasY1, borderDash: d.dashed ? [6, 4] : undefined, spanGaps: true, yAxisID: d.axis ?? 'y',
    })),
  }

  const options: any = {
    ...baseOptions(theme),
    scales: {
      x: axis(theme),
      y: axis(theme, yLabel, { position: 'left' }),
      ...(hasY1 ? { y1: axis(theme, y1Label, { position: 'right', grid: { drawOnChartArea: false } }) } : {}),
    },
  }

  return (
    <div>
      {exportName && (
        <div className="flex justify-end -mb-1">
          <ExportButton onClick={() => ref.current && downloadDataUrl(ref.current.toBase64Image('image/png', 1), `${exportName}.png`)} />
        </div>
      )}
      <div style={{ height }}>
        <Line ref={ref} data={data} options={options} plugins={[backgroundPlugin(theme.bg)]} />
      </div>
    </div>
  )
}
