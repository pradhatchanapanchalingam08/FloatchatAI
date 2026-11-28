import { Bar } from 'react-chartjs-2'
import { BarElement, CategoryScale, Chart as ChartJS, LinearScale, Tooltip } from 'chart.js'
import { useChartTheme } from '@/hooks/useChartTheme'
import { axis } from './chartUtils'

ChartJS.register(CategoryScale, LinearScale, BarElement, Tooltip)

const PALETTE = ['#14B8A6', '#F2B84B', '#FF6B5B', '#5EEAD4', '#0F9C8E']

/** Horizontal bars (counts); reused for floats-per-region and queries-per-intent. */
export default function RegionBarChart({ data, height = 240, label = 'Count' }: { data: Record<string, number>; height?: number; label?: string }) {
  const theme = useChartTheme()
  const labels = Object.keys(data)
  const chartData = { labels, datasets: [{ label, data: Object.values(data), backgroundColor: labels.map((_, i) => PALETTE[i % PALETTE.length]), borderRadius: 8 }] }
  const options: any = {
    indexAxis: 'y', responsive: true, maintainAspectRatio: false,
    plugins: { legend: { display: false } },
    scales: { x: axis(theme, undefined, { beginAtZero: true }), y: axis(theme, undefined, { grid: { display: false } }) },
  }
  return <div style={{ height }}><Bar data={chartData} options={options} /></div>
}
