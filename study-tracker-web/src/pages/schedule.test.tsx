import { render, screen, within } from '@testing-library/react'
import userEvent from '@testing-library/user-event'
import { MemoryRouter } from 'react-router-dom'
import { beforeEach, describe, expect, it, vi } from 'vitest'
import { AppProvider } from '../context/AppContext'
import { goalService } from '../services/goalService'
import { scheduleService } from '../services/scheduleService'
import type { Goal, Schedule } from '../types'
import SchedulePage from './SchedulePage'

vi.mock('../services/scheduleService', async (importOriginal) => ({
  ...(await importOriginal<typeof import('../services/scheduleService')>()),
  scheduleService: { get: vi.fn(), save: vi.fn(), remove: vi.fn(), advance: vi.fn(), back: vi.fn() },
}))
vi.mock('../services/goalService', () => ({ goalService: { list: vi.fn() } }))
const schedule = vi.mocked(scheduleService)
const goals = vi.mocked(goalService)

const matematica: Goal = {
  id: 7,
  title: 'Funções',
  category: 'Matemática',
  metricType: 'HORAS',
  targetValue: 10,
  currentValue: 1,
  progressPercentage: 10,
  deadline: null,
  status: 'EM_ANDAMENTO',
  createdAt: '2026-12-01T10:00:00',
}

const sequential: Schedule = {
  mode: 'SEQUENCIAL',
  today: '2026-12-11',
  items: [
    { id: 1, position: 0, subject: 'Matemática', goalId: 7, goalTitle: 'Funções', dayOfWeek: null },
    { id: 2, position: 1, subject: 'Português', goalId: null, goalTitle: null, dayOfWeek: null },
    { id: 3, position: 2, subject: 'Física', goalId: null, goalTitle: null, dayOfWeek: null },
  ],
  todayItems: [{ itemId: 2, subject: 'Português', goalId: null, done: false }],
  week: [],
  currentPosition: 1,
  completedCycles: 0,
}

// Semana de 07/12 (segunda) a 13/12; hoje = sexta 11/12
const weekly: Schedule = {
  mode: 'SEMANAL',
  today: '2026-12-11',
  items: [
    { id: 1, position: 0, subject: 'Matemática', goalId: 7, goalTitle: 'Funções', dayOfWeek: 1 },
    { id: 2, position: 1, subject: 'Português', goalId: null, goalTitle: null, dayOfWeek: 2 },
    { id: 3, position: 2, subject: 'Redação', goalId: null, goalTitle: null, dayOfWeek: 5 },
  ],
  todayItems: [{ itemId: 3, subject: 'Redação', goalId: null, done: false }],
  week: Array.from({ length: 7 }, (_, i) => ({
    date: `2026-12-${String(7 + i).padStart(2, '0')}`,
    dayOfWeek: i + 1,
    entries:
      i === 0
        ? [{ itemId: 1, subject: 'Matemática', goalId: 7, done: true }]
        : i === 1
          ? [{ itemId: 2, subject: 'Português', goalId: null, done: false }]
          : i === 4
            ? [{ itemId: 3, subject: 'Redação', goalId: null, done: false }]
            : [],
  })),
  currentPosition: null,
  completedCycles: null,
}

function renderPage() {
  return render(
    <MemoryRouter>
      <AppProvider>
        <SchedulePage />
      </AppProvider>
    </MemoryRouter>,
  )
}

beforeEach(() => {
  vi.resetAllMocks()
  goals.list.mockResolvedValue([matematica])
})

describe('SchedulePage', () => {
  it('sem cronograma: é opcional e cria no modo dias fixos', async () => {
    schedule.get.mockResolvedValue(null)
    schedule.save.mockResolvedValue(weekly)
    renderPage()

    await userEvent.click(await screen.findByRole('button', { name: 'Criar cronograma' }))
    await userEvent.type(screen.getByLabelText('Matéria 1'), 'Matemática')
    await userEvent.click(screen.getByRole('button', { name: '+ Adicionar matéria' }))
    await userEvent.type(screen.getByLabelText('Matéria 2'), 'Português')
    // a nova linha já vem no dia seguinte (terça)
    expect(screen.getByLabelText('Dia da matéria 2')).toHaveValue('2')
    await userEvent.selectOptions(screen.getByLabelText('Dia da matéria 2'), '3')
    await userEvent.click(screen.getByRole('button', { name: 'Salvar cronograma' }))

    expect(schedule.save).toHaveBeenCalledWith({
      mode: 'SEMANAL',
      items: [
        { subject: 'Matemática', goalId: null, dayOfWeek: 1 },
        { subject: 'Português', goalId: null, dayOfWeek: 3 },
      ],
    })
  })

  it('cria no modo sequencial com a ordem escolhida e meta ligada', async () => {
    schedule.get.mockResolvedValue(null)
    schedule.save.mockResolvedValue(sequential)
    renderPage()

    await userEvent.click(await screen.findByRole('button', { name: 'Criar cronograma' }))
    await userEvent.click(screen.getByLabelText(/Sequencial/))
    expect(screen.queryByLabelText('Dia da matéria 1')).not.toBeInTheDocument()

    await userEvent.type(screen.getByLabelText('Matéria 1'), 'Português')
    await userEvent.click(screen.getByRole('button', { name: '+ Adicionar matéria' }))
    // escolher a meta preenche a matéria com a categoria
    await screen.findAllByRole('option', { name: 'Funções (Matemática)' })
    await userEvent.selectOptions(screen.getByLabelText('Meta da matéria 2'), '7')
    expect(screen.getByLabelText('Matéria 2')).toHaveValue('Matemática')
    await userEvent.click(screen.getByRole('button', { name: 'Subir matéria 2' }))
    await userEvent.click(screen.getByRole('button', { name: 'Salvar cronograma' }))

    expect(schedule.save).toHaveBeenCalledWith({
      mode: 'SEQUENCIAL',
      items: [
        { subject: 'Matemática', goalId: 7, dayOfWeek: null },
        { subject: 'Português', goalId: null, dayOfWeek: null },
      ],
    })
  })

  it('não salva matéria sem nome', async () => {
    schedule.get.mockResolvedValue(null)
    renderPage()
    await userEvent.click(await screen.findByRole('button', { name: 'Criar cronograma' }))
    await userEvent.click(screen.getByRole('button', { name: 'Salvar cronograma' }))
    expect(screen.getByRole('alert')).toHaveTextContent('Preencha o nome de todas as matérias.')
    expect(schedule.save).not.toHaveBeenCalled()
  })

  it('sequencial: mostra a matéria da vez e pular avança a fila', async () => {
    schedule.get.mockResolvedValue(sequential)
    schedule.advance.mockResolvedValue({ ...sequential, currentPosition: 2 })
    renderPage()

    expect(await screen.findByTestId('current-subject')).toHaveTextContent('Português')
    expect(screen.getByText('Depois vem', { exact: false })).toHaveTextContent('Depois vem Física.')
    const queue = screen.getAllByTestId('queue-item')
    expect(queue[0]).toHaveTextContent('✓')
    expect(queue[1]).toHaveAttribute('aria-current', 'step')

    await userEvent.click(screen.getByRole('button', { name: 'Concluir / pular' }))
    expect(schedule.advance).toHaveBeenCalled()
    expect(await screen.findByTestId('current-subject')).toHaveTextContent('Física')
  })

  it('semanal: mostra a semana com feito, não feito e hoje', async () => {
    schedule.get.mockResolvedValue(weekly)
    renderPage()

    const days = await screen.findAllByTestId('schedule-day')
    expect(days).toHaveLength(7)
    expect(within(days[0]).getByLabelText('feito')).toBeInTheDocument()
    expect(within(days[1]).getByLabelText('não feito')).toBeInTheDocument()
    expect(days[4]).toHaveAttribute('aria-current', 'date')
    expect(within(days[4]).getByLabelText('a fazer')).toBeInTheDocument()
    expect(within(days[4]).getByRole('button', { name: 'Registrar estudo' })).toBeInTheDocument()
    expect(within(days[2]).getByText('Livre')).toBeInTheDocument()
  })

  it('editar abre o formulário com o cronograma atual', async () => {
    schedule.get.mockResolvedValue(weekly)
    renderPage()
    await userEvent.click(await screen.findByRole('button', { name: 'Editar' }))
    expect(screen.getAllByTestId('schedule-row')).toHaveLength(3)
    expect(screen.getByLabelText('Matéria 3')).toHaveValue('Redação')
    expect(screen.getByLabelText('Dia da matéria 3')).toHaveValue('5')
  })
})
