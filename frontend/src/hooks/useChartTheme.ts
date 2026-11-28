import { useMemo } from 'react'
import { useTheme } from '@/context/ThemeContext'

export interface ChartTheme { text: string; grid: string; bg: string }

/** Reads the active theme's chart colours from CSS variables (re-evaluated when the theme toggles). */
export function useChartTheme(): ChartTheme {
  const { theme } = useTheme()
  return useMemo(() => {
    const s = getComputedStyle(document.documentElement)
    const get = (n: string, d: string) => s.getPropertyValue(n).trim() || d
    return { text: get('--chart-text', '#C7D8DE'), grid: get('--chart-grid', 'rgba(255,255,255,0.08)'), bg: get('--chart-bg', '#0F2A47') }
    // eslint-disable-next-line react-hooks/exhaustive-deps
  }, [theme])
}
