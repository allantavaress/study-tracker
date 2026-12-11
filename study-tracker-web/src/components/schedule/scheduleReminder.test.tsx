import { render, screen } from '@testing-library/react'
import { MemoryRouter } from 'react-router-dom'
import { afterEach, beforeEach, describe, expect, it, vi } from 'vitest'
import { AppProvider } from '../../context/AppContext'
import { scheduleService } from '../../services/scheduleService'
import type { Schedule } from '../../types'
import { buildScheduleReminder, isoDayOfWeek, joinNames } from '../../utils/scheduleReminder'
import ScheduleReminder from './ScheduleReminder'

vi.mock('../../context/AuthContext', () => ({ useAuth: () => ({ user: { id: 42, name: 'Ana', email: 'a@b.c' } }) }))
vi.mock('../../services/scheduleService', async (importOriginal) => ({
  ...(await importOriginal<typeof import('../../services/scheduleService')>()),
  scheduleService: { get: vi.fn() },
}))
const mocked = vi.mocked(scheduleService)

// 07/12/2026 é uma segunda-feira
const monday: Schedule = {
  mode: 'SEMANAL',
  today: '2026-12-07',
  items: [],
  todayItems: [{ itemId: 1, subject: 'Matemática', goalId: null, done: false }],
  week: [],
  currentPosition: null,
  completedCycles: null,
}

describe('buildScheduleReminder', () => {
  it('semanal: diz o dia da semana e a matéria', () => {
    expect(buildScheduleReminder(monday)?.message).toBe('Hoje é segunda: dia de estudar Matemática.')
  })

  it('junta várias matérias e ignora as já feitas', () => {
    const schedule: Schedule = {
      ...monday,
      today: '2026-12-12',
      todayItems: [
        { itemId: 1, subject: 'Física', goalId: null, done: false },
        { itemId: 2, subject: 'Química', goalId: null, done: true },
        { itemId: 3, subject: 'Redação', goalId: null, done: false },
      ],
    }
    expect(buildScheduleReminder(schedule)?.message).toBe('Hoje é sábado: dia de estudar Física e Redação.')
  })

  it('sem nada pendente não avisa', () => {
    expect(buildScheduleReminder({ ...monday, todayItems: [] })).toBeNull()
    expect(buildScheduleReminder({ ...monday, todayItems: [{ ...monday.todayItems[0], done: true }] })).toBeNull()
  })

  it('sequencial: avisa a matéria da vez', () => {
    const schedule: Schedule = { ...monday, mode: 'SEQUENCIAL', currentPosition: 0, completedCycles: 0 }
    expect(buildScheduleReminder(schedule)?.message).toBe(
      'Hoje é dia de estudar Matemática, a matéria da vez no seu cronograma.',
    )
    expect(buildScheduleReminder(schedule, true)?.message).toMatch(/^Ainda dá tempo! /)
  })

  it('auxiliares', () => {
    expect(joinNames(['A', 'B', 'C'])).toBe('A, B e C')
    expect(isoDayOfWeek('2026-12-07')).toBe(1)
    expect(isoDayOfWeek('2026-12-13')).toBe(7)
  })
})

function renderReminder() {
  return render(
    <MemoryRouter>
      <AppProvider>
        <ScheduleReminder />
      </AppProvider>
    </MemoryRouter>,
  )
}

describe('ScheduleReminder', () => {
  beforeEach(() => {
    vi.resetAllMocks()
    localStorage.clear()
    vi.useFakeTimers({ shouldAdvanceTime: true })
  })
  afterEach(() => vi.useRealTimers())

  it('ao abrir o portal avisa uma vez por dia', async () => {
    vi.setSystemTime(new Date(2026, 11, 7, 9, 0))
    mocked.get.mockResolvedValue(monday)
    const first = renderReminder()
    expect(await screen.findByText('Hoje é segunda: dia de estudar Matemática.')).toBeInTheDocument()
    first.unmount()

    renderReminder()
    await vi.advanceTimersByTimeAsync(50)
    expect(mocked.get).toHaveBeenCalledTimes(1)
    expect(screen.queryByText(/dia de estudar/)).not.toBeInTheDocument()
  })

  it('às 19h, se ainda está pendente, avisa de novo', async () => {
    localStorage.setItem('studytracker.schedule-reminder.42', '2026-12-07:open')
    vi.setSystemTime(new Date(2026, 11, 7, 19, 30))
    mocked.get.mockResolvedValue(monday)
    renderReminder()
    expect(await screen.findByText('Ainda dá tempo! Hoje é segunda: dia de estudar Matemática.')).toBeInTheDocument()
  })

  it('duas verificações ao mesmo tempo avisam uma vez só', async () => {
    vi.setSystemTime(new Date(2026, 11, 7, 9, 0))
    mocked.get.mockResolvedValue(monday)
    render(
      <MemoryRouter>
        <AppProvider>
          <ScheduleReminder />
          <ScheduleReminder />
        </AppProvider>
      </MemoryRouter>,
    )
    expect(await screen.findAllByText('Hoje é segunda: dia de estudar Matemática.')).toHaveLength(1)
    expect(mocked.get).toHaveBeenCalledTimes(1)
  })

  it('se a API falha, tenta de novo depois', async () => {
    vi.setSystemTime(new Date(2026, 11, 7, 9, 0))
    mocked.get.mockRejectedValueOnce(new Error('offline')).mockResolvedValue(monday)
    renderReminder()
    await vi.advanceTimersByTimeAsync(50)
    expect(localStorage.getItem('studytracker.schedule-reminder.42')).toBeNull()
    await vi.advanceTimersByTimeAsync(20 * 60_000)
    expect(await screen.findByText('Hoje é segunda: dia de estudar Matemática.')).toBeInTheDocument()
  })

  it('sem cronograma não avisa nada', async () => {
    vi.setSystemTime(new Date(2026, 11, 7, 9, 0))
    mocked.get.mockResolvedValue(null)
    renderReminder()
    await vi.advanceTimersByTimeAsync(50)
    expect(mocked.get).toHaveBeenCalled()
    expect(screen.queryByRole('status')).not.toBeInTheDocument()
  })
})
