import type { ChartTheme } from '@/hooks/useChartTheme'

/** Chart.js plugin: paints an opaque background so exported PNGs are readable outside the app. */
export const backgroundPlugin = (bg: string) => ({
  id: 'floatchatBg',
  beforeDraw(chart: any) {
    const { ctx, width, height } = chart
    ctx.save()
    ctx.globalCompositeOperation = 'destination-over'
    ctx.fillStyle = bg
    ctx.fillRect(0, 0, width, height)
    ctx.restore()
  },
})

export const baseOptions = (theme: ChartTheme) => ({
  responsive: true,
  maintainAspectRatio: false,
  interaction: { mode: 'index' as const, intersect: false },
  plugins: {
    legend: { labels: { color: theme.text, font: { family: 'Inter' }, boxWidth: 12 } },
    tooltip: { backgroundColor: '#0F2A47', titleColor: '#fff', bodyColor: '#E8F1F2', borderColor: '#2DD4BF', borderWidth: 1 },
  },
})

export const axis = (theme: ChartTheme, title?: string, extra: Record<string, unknown> = {}) => ({
  ticks: { color: theme.text, maxTicksLimit: 10 },
  grid: { color: theme.grid },
  title: title ? { display: true, text: title, color: theme.text } : { display: false },
  ...extra,
})
