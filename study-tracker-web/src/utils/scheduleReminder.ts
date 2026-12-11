import type { Schedule } from '../types'

const weekdayNames = ['segunda', 'terça', 'quarta', 'quinta', 'sexta', 'sábado', 'domingo']

/** "A", "A e B", "A, B e C" */
export function joinNames(names: string[]): string {
  if (names.length <= 1) return names[0] ?? ''
  return `${names.slice(0, -1).join(', ')} e ${names[names.length - 1]}`
}

/** Dia da semana de uma data yyyy-MM-dd (1 = segunda ... 7 = domingo), sem depender do fuso. */
export function isoDayOfWeek(isoDate: string): number {
  const [year, month, day] = isoDate.split('-').map(Number)
  const sundayBased = new Date(Date.UTC(year, month - 1, day)).getUTCDay()
  return sundayBased === 0 ? 7 : sundayBased
}

export interface ScheduleReminder {
  title: string
  message: string
}

/**
 * Texto do aviso do dia a partir do cronograma (null se não há nada pendente hoje).
 * @param late lembrete do fim do dia: a matéria ainda não foi estudada
 */
export function buildScheduleReminder(schedule: Schedule, late = false): ScheduleReminder | null {
  const pending = schedule.todayItems.filter((entry) => !entry.done).map((entry) => entry.subject)
  if (pending.length === 0) return null
  const names = joinNames(pending)
  const prefix = late ? 'Ainda dá tempo! ' : ''

  if (schedule.mode === 'SEMANAL') {
    const weekday = weekdayNames[isoDayOfWeek(schedule.today) - 1]
    return {
      title: `📅 Hoje é dia de ${names}`,
      message: `${prefix}Hoje é ${weekday}: dia de estudar ${names}.`,
    }
  }
  return {
    title: `🔁 Hoje é dia de ${names}`,
    message: `${prefix}Hoje é dia de estudar ${names}, a matéria da vez no seu cronograma.`,
  }
}
