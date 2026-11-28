import { describe, expect, it } from 'vitest'
import { errorMessage, filtersToParams, heatColor, paramsToFilters, parseSavedFilters, pivotHeatmap, toCsv } from './dataUtils'

describe('pivotHeatmap', () => {
  const cells = [
    { month: '2025-02', depth: 100, temperature: 20, salinity: 34 },
    { month: '2025-01', depth: 0, temperature: 29, salinity: 33.5 },
    { month: '2025-01', depth: 100, temperature: 22, salinity: 34.1 },
  ]
  it('builds sorted axes and places values', () => {
    const g = pivotHeatmap(cells, 'temperature')
    expect(g.months).toEqual(['2025-01', '2025-02'])
    expect(g.depths).toEqual([0, 100])
    expect(g.values[0][0]).toBe(29)
    expect(g.values[1][1]).toBe(20)
    expect(g.values[0][1]).toBeNull()
    expect([g.min, g.max]).toEqual([20, 29])
  })
  it('handles empty input', () => {
    expect(pivotHeatmap([], 'salinity')).toMatchObject({ months: [], depths: [], min: 0, max: 1 })
  })
})

describe('heatColor', () => {
  it('is blue when cold, coral when warm, transparent when missing', () => {
    expect(heatColor(0, 0, 10)).toBe('rgb(37, 99, 235)')
    expect(heatColor(10, 0, 10)).toBe('rgb(229, 80, 63)')
    expect(heatColor(null, 0, 10)).toBe('transparent')
    expect(heatColor(5, 5, 5)).toMatch(/^rgb/)
  })
  it('clamps out-of-range values', () => {
    expect(heatColor(-50, 0, 10)).toBe(heatColor(0, 0, 10))
    expect(heatColor(50, 0, 10)).toBe(heatColor(10, 0, 10))
  })
})

describe('toCsv', () => {
  it('quotes commas, quotes and newlines', () => {
    expect(toCsv([{ a: 'x,y', b: 'he said "hi"', c: 1 }])).toBe('a,b,c\n"x,y","he said ""hi""",1')
    expect(toCsv([])).toBe('')
  })
})

describe('filters <-> URL', () => {
  it('drops empties and round-trips only known keys', () => {
    const p = filtersToParams({ region: 'Arabian Sea', ocean: '', from: '2024-01-01' })
    expect(p.toString()).toBe('region=Arabian+Sea&from=2024-01-01')
    expect(paramsToFilters(new URLSearchParams('region=X&evil=1&maxDepth=500'))).toEqual({ region: 'X', maxDepth: '500' })
  })
  it('parses saved configs defensively', () => {
    expect(parseSavedFilters('{"region":"A","junk":1,"from":5}')).toEqual({ region: 'A' })
    expect(parseSavedFilters('not json')).toEqual({})
    expect(parseSavedFilters('null')).toEqual({})
  })
})

describe('errorMessage', () => {
  it('prefers the server message', () => {
    expect(errorMessage({ response: { data: { message: 'Nope' } } })).toBe('Nope')
    expect(errorMessage(new Error('x'), 'fallback')).toBe('fallback')
  })
})
