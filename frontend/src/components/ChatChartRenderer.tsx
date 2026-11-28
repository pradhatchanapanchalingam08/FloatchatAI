import type { ChartSeriesPoint } from '@/types'
import TrendLineChart from './TrendLineChart'

interface Props {
  series: ChartSeriesPoint[]
}

const VARIABLE_COLORS: Record<string, string> = {
  temperature: '#FF6B5B',
  salinity: '#2DD4BF',
  pressure: '#F2B84B',
  value: '#5EEAD4',
}

const VARIABLE_LABELS: Record<string, string> = {
  temperature: 'Temperature (°C)',
  salinity: 'Salinity (PSU)',
  pressure: 'Pressure (dbar)',
  value: 'Value',
}

/**
 * Renders whatever numeric series the AI service returned. Handles two shapes:
 *  1. Plain time series -> one dataset per present variable (temperature/salinity/pressure).
 *  2. Forecast series (has a `type: historical|forecast` on each point) -> splits
 *     into a solid "historical" line and a dashed "forecast" continuation.
 */
export default function ChatChartRenderer({ series }: Props) {
  if (!series || series.length === 0) return null

  const labels = series.map((p) => p.label)
  const hasForecastSplit = series.some((p) => p.type === 'forecast' || p.type === 'historical')

  if (hasForecastSplit) {
    // Find which variable key carries the numeric values in this forecast series.
    const variableKey = (['temperature', 'salinity', 'value'] as const).find((k) =>
      series.some((p) => p[k] !== undefined && p[k] !== null)
    ) || 'value'

    const lastHistoricalIdx = series.map((p) => p.type).lastIndexOf('historical')

    const historical = series.map((p) => (p.type === 'historical' ? (p[variableKey] as number) : null))
    const forecast = series.map((p, i) => {
      if (p.type === 'forecast') return p[variableKey] as number
      if (i === lastHistoricalIdx) return p[variableKey] as number // bridge the gap visually
      return null
    })

    return (
      <TrendLineChart
        labels={labels}
        datasets={[
          { label: `${VARIABLE_LABELS[variableKey]} (historical)`, data: historical, color: VARIABLE_COLORS[variableKey] },
          { label: `${VARIABLE_LABELS[variableKey]} (forecast)`, data: forecast, color: '#F2B84B', dashed: true },
        ]}
        height={260}
        exportName="forecast"
      />
    )
  }

  const presentKeys = (['temperature', 'salinity', 'pressure'] as const).filter((k) =>
    series.some((p) => p[k] !== undefined && p[k] !== null)
  )

  if (presentKeys.length === 0) return null

  return (
    <TrendLineChart
      labels={labels}
      datasets={presentKeys.map((k) => ({
        label: VARIABLE_LABELS[k],
        data: series.map((p) => (p[k] === undefined ? null : (p[k] as number | null))),
        color: VARIABLE_COLORS[k],
        // different units -> separate right-hand axis so neither line is flattened
        axis: k === 'temperature' ? ('y' as const) : ('y1' as const),
      }))}
      yLabel={presentKeys.includes('temperature') ? '°C' : undefined}
      y1Label={presentKeys.some((k) => k !== 'temperature') ? 'PSU / dbar' : undefined}
      height={260}
      exportName="floatchat-chart"
    />
  )
}
