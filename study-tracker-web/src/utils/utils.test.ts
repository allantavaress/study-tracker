import { describe, expect, it } from 'vitest'
import type { HeatmapDay } from '../types'
import { formatDate, formatGoalValue, formatMinutes, formatPercentage } from './formatters'
import { buildHeatmapWeeks, weekdayOf } from './heatmap'

function day(date: string, level: HeatmapDay['level'] = 0): HeatmapDay {
  return { date, minutes: level * 30, questions: 0, level, countsForStreak: level >= 2 }
}

function range(start: string, count: number): HeatmapDay[] {
  const [y, m, d] = start.split('-').map(Number)
  return Array.from({ length: count }, (_, i) => day(new Date(Date.UTC(y!, m! - 1, d! + i)).toISOString().slice(0, 10)))
}

describe('formatters', () => {
  it('formata minutos', () => {
    expect(formatMinutes(0)).toBe('0min')
    expect(formatMinutes(45)).toBe('45min')
    expect(formatMinutes(60)).toBe('1h')
    expect(formatMinutes(130)).toBe('2h 10m')
  })

  it('formata datas sem deslocar o fuso', () => {
    expect(formatDate('2026-01-01')).toBe('01/01/2026')
    expect(formatDate(null)).toBe('—')
  })

  it('formata valores de meta e porcentagem', () => {
    expect(formatGoalValue(2.5, 'HORAS')).toBe('2.5h')
    expect(formatGoalValue(120, 'QUESTOES')).toBe('120 questões')
    expect(formatPercentage(36.666)).toBe('36.7%')
    expect(formatPercentage(100)).toBe('100%')
  })
})

describe('mapa de calor', () => {
  it('calcula o dia da semana em UTC', () => {
    expect(weekdayOf('2026-12-10')).toBe(4) // quinta
    expect(weekdayOf('2026-12-13')).toBe(0) // domingo
  })

  it('organiza em semanas de domingo a sábado, com vazios no começo', () => {
    // 10/12/2026 e quinta: 4 vazios (dom-qua) antes
    const { weeks } = buildHeatmapWeeks(range('2026-12-10', 10))
    expect(weeks).toHaveLength(2)
    expect(weeks[0]!.slice(0, 4)).toEqual([null, null, null, null])
    expect(weeks[0]![4]!.date).toBe('2026-12-10')
    expect(weeks[1]![0]!.date).toBe('2026-12-13')
    expect(weeks.flat().filter(Boolean)).toHaveLength(10)
  })

  it('um ano inteiro cabe em 53 colunas e cada mês tem um rótulo', () => {
    const { weeks, monthLabels } = buildHeatmapWeeks(range('2025-12-11', 365))
    expect(weeks.length).toBeLessThanOrEqual(53)
    expect(monthLabels.map((m) => m.label)).toEqual([
      'dez', 'jan', 'fev', 'mar', 'abr', 'mai', 'jun', 'jul', 'ago', 'set', 'out', 'nov', 'dez',
    ])
    // rotulos em ordem crescente de coluna
    const columns = monthLabels.map((m) => m.weekIndex)
    expect([...columns].sort((a, b) => a - b)).toEqual(columns)
  })

  it('não põe rótulo espremido quando o mês já está acabando na 1ª coluna', () => {
    const { monthLabels } = buildHeatmapWeeks(range('2026-01-28', 30))
    expect(monthLabels[0]!.label).toBe('fev')
  })

  it('lista vazia', () => {
    expect(buildHeatmapWeeks([])).toEqual({ weeks: [], monthLabels: [] })
  })
})
