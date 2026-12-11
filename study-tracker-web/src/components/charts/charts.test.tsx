import { describe, expect, it } from 'vitest'
import type { StatsOverview } from '../../types'
import { weekPoints } from './EvolutionSection'

describe('weekPoints', () => {
  it('transforma as semanas em pontos de horas e de acerto (buraco sem questões)', () => {
    const data: StatsOverview = {
      from: '2026-11-30',
      to: '2026-12-13',
      weeks: [
        { from: '2026-11-30', minutes: 90, questions: 0, right: 0, accuracy: null },
        { from: '2026-12-07', minutes: 150, questions: 20, right: 15, accuracy: 75 },
      ],
      categories: [],
      totalMinutes: 240,
      totalQuestions: 20,
      totalRight: 15,
      accuracy: 75,
    }
    const { hours, accuracy } = weekPoints(data)
    expect(hours.map((p) => [p.label, p.value, p.display])).toEqual([
      ['30/11', 90, '1h 30m'],
      ['07/12', 150, '2h 30m'],
    ])
    expect(accuracy[0]).toMatchObject({ value: null, display: 'Sem questões' })
    expect(accuracy[1]).toMatchObject({ value: 75, display: '75%', detail: '15 de 20 questões' })
  })
})
