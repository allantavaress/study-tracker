import type { HeatmapDay } from '../types'

const MONTHS = ['jan', 'fev', 'mar', 'abr', 'mai', 'jun', 'jul', 'ago', 'set', 'out', 'nov', 'dez']

/** Dia da semana (0 = domingo) de uma data "yyyy-MM-dd", sem depender do fuso do navegador. */
export function weekdayOf(isoDate: string): number {
  const [year, month, day] = isoDate.split('-').map(Number)
  return new Date(Date.UTC(year!, month! - 1, day!)).getUTCDay()
}

/**
 * Organiza os dias em colunas de semanas (domingo a sabado), como no GitHub. A primeira semana e
 * completada com vazios antes do primeiro dia. So layout: niveis e totais vem prontos da API.
 */
export function buildHeatmapWeeks(days: HeatmapDay[]): {
  weeks: (HeatmapDay | null)[][]
  monthLabels: { weekIndex: number; label: string }[]
} {
  if (days.length === 0) return { weeks: [], monthLabels: [] }

  const cells: (HeatmapDay | null)[] = [...Array<null>(weekdayOf(days[0]!.date)).fill(null), ...days]
  const weeks: (HeatmapDay | null)[][] = []
  for (let i = 0; i < cells.length; i += 7) {
    weeks.push(cells.slice(i, i + 7))
  }

  const monthLabels: { weekIndex: number; label: string }[] = []
  let lastMonth = -1
  weeks.forEach((week, weekIndex) => {
    const firstDay = week.find((d): d is HeatmapDay => d !== null)
    if (!firstDay) return
    const month = Number(firstDay.date.slice(5, 7)) - 1
    if (month !== lastMonth) {
      // Evita rotulo espremido na primeira coluna quando o mes ja esta acabando
      const dayOfMonth = Number(firstDay.date.slice(8, 10))
      if (!(weekIndex === 0 && dayOfMonth > 20)) {
        monthLabels.push({ weekIndex, label: MONTHS[month]! })
      }
      lastMonth = month
    }
  })
  return { weeks, monthLabels }
}
