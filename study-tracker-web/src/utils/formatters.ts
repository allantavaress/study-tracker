import type { GoalStatus, MetricType } from '../types'

/** Formata minutos como "Xh Ym" (somente apresentacao, sem regra de negocio). */
export function formatMinutes(totalMinutes: number): string {
  if (totalMinutes <= 0) return '0min'
  const hours = Math.floor(totalMinutes / 60)
  const minutes = totalMinutes % 60
  if (hours === 0) return `${minutes}min`
  if (minutes === 0) return `${hours}h`
  return `${hours}h ${minutes}m`
}

/** "2026-12-08" -> "08/12/2026" sem passar por Date (evita deslocamento de fuso). */
export function formatDate(isoDate: string | null | undefined): string {
  if (!isoDate) return '—'
  const [year, month, day] = isoDate.slice(0, 10).split('-')
  return `${day}/${month}/${year}`
}

export function formatDateTime(isoDateTime: string | null | undefined): string {
  if (!isoDateTime) return '—'
  const [date, time] = isoDateTime.split('T')
  return `${formatDate(date)} ${time?.slice(0, 5) ?? ''}`.trim()
}

/** Data local de hoje no formato yyyy-MM-dd (valor padrao do campo de data). */
export function todayIso(): string {
  const now = new Date()
  const month = String(now.getMonth() + 1).padStart(2, '0')
  const day = String(now.getDate()).padStart(2, '0')
  return `${now.getFullYear()}-${month}-${day}`
}

export function formatGoalValue(value: number, metricType: MetricType): string {
  const rounded = Number.isInteger(value) ? String(value) : value.toFixed(2).replace(/\.?0+$/, '')
  return metricType === 'HORAS' ? `${rounded}h` : `${rounded} questões`
}

export function formatPercentage(value: number): string {
  return `${Number.isInteger(value) ? value : value.toFixed(1)}%`
}

export const statusLabels: Record<GoalStatus, string> = {
  EM_ANDAMENTO: 'Em andamento',
  CONCLUIDA: 'Concluída',
  PAUSADA: 'Pausada',
}

export const metricLabels: Record<MetricType, string> = {
  HORAS: 'Horas',
  QUESTOES: 'Questões',
}
