import { render, screen, within } from '@testing-library/react'
import userEvent from '@testing-library/user-event'
import { MemoryRouter } from 'react-router-dom'
import { beforeEach, describe, expect, it, vi } from 'vitest'
import { AppProvider } from '../context/AppContext'
import { rankingService } from '../services/rankingService'
import { socialService } from '../services/socialService'
import type { HallOfFame, Ranking } from '../types'
import RankingPage from './RankingPage'

vi.mock('../services/rankingService', () => ({ rankingService: { getRanking: vi.fn(), getHallOfFame: vi.fn() } }))
const mocked = vi.mocked(rankingService)
vi.mock('../services/socialService', () => ({ socialService: { challenges: vi.fn(), reactions: vi.fn(), react: vi.fn() } }))
const social = vi.mocked(socialService)

let currentUser: { id: number; name: string; email: string; admin?: boolean } | null = null
vi.mock('../context/AuthContext', () => ({ useAuth: () => ({ user: currentUser }) }))

const ranking: Ranking = {
  period: 'WEEK',
  from: '2026-12-07',
  to: '2026-12-13',
  generatedAt: '2026-12-10T21:30:00-03:00',
  entries: [
    { position: 1, userId: 4, name: 'Jonas Emanuel', minutes: 410, currentStreak: 4, isCurrentUser: false, title: 'Rei dos Estudos', positionChange: 1 },
    { position: 2, userId: 2, name: 'Allan', minutes: 375, currentStreak: 9, isCurrentUser: true, title: null, positionChange: -1 },
    { position: 3, userId: 5, name: 'Pedro Henrique', minutes: 120, currentStreak: 1, isCurrentUser: false, title: null, positionChange: 0 },
    { position: 4, userId: 6, name: 'João Pedro', minutes: 0, currentStreak: 0, isCurrentUser: false, title: 'Lanterninha', positionChange: null },
  ],
  me: { position: 2, minutes: 375, gapToNext: 35, gapToLeader: 35 },
  groupGoal: null,
}

const hall: HallOfFame = {
  firstTitle: 'Gênio alfa',
  lastTitle: 'Lanterna',
  weeks: [
    {
      from: '2026-11-30',
      to: '2026-12-06',
      first: [{ userId: 4, name: 'Jonas Emanuel', minutes: 600 }],
      last: [{ userId: 6, name: 'João Pedro', minutes: 0 }],
    },
  ],
  standings: [
    { userId: 4, name: 'Jonas Emanuel', firsts: 3, lasts: 0, firstStreak: 2, isCurrentUser: false },
    { userId: 6, name: 'João Pedro', firsts: 0, lasts: 1, firstStreak: 0, isCurrentUser: false },
  ],
}

function renderPage() {
  return render(
    <MemoryRouter>
      <AppProvider>
        <RankingPage />
      </AppProvider>
    </MemoryRouter>,
  )
}

beforeEach(() => {
  vi.resetAllMocks()
  mocked.getHallOfFame.mockResolvedValue({ firstTitle: null, lastTitle: null, weeks: [], standings: [] })
  social.challenges.mockResolvedValue({ from: '2026-12-07', to: '2026-12-13', items: [] })
  social.reactions.mockResolvedValue({ from: '2026-12-07', to: '2026-12-13', emojis: ['🔥', '👏', '😂', '💪'], items: [] })
  currentUser = { id: 2, name: 'Allan', email: 'allan@example.com', admin: false }
})

describe('RankingPage', () => {
  it('mostra pódio e lista na ordem e destaca o usuário atual', async () => {
    mocked.getRanking.mockResolvedValue(ranking)
    renderPage()

    const podium = await screen.findAllByTestId('podium-entry')
    expect(podium.map((li) => within(li).getByText(/Jonas|Allan|Pedro/).textContent)).toEqual([
      'Jonas Emanuel',
      'Allan (você)',
      'Pedro Henrique',
    ])
    expect(podium[1]).toHaveAttribute('aria-current', 'true')
    expect(screen.getAllByTestId('list-entry')[0]).toHaveTextContent('João Pedro')
    expect(screen.getByText('Faltam 35min para ultrapassar Jonas Emanuel.')).toBeInTheDocument()
    expect(mocked.getRanking).toHaveBeenCalledWith('WEEK')
  })

  it('mostra o título do 1º e do último lugar', async () => {
    mocked.getRanking.mockResolvedValue(ranking)
    renderPage()
    const podium = await screen.findAllByTestId('podium-entry')
    expect(within(podium[0]).getByTestId('ranking-title')).toHaveTextContent('👑Rei dos Estudos')
    expect(within(screen.getAllByTestId('list-entry')[0]).getByTestId('ranking-title')).toHaveTextContent('🐢Lanterninha')
    expect(screen.getAllByTestId('ranking-title')).toHaveLength(2)
  })

  it('mostra setas de subiu/desceu, a meta do grupo e o hall da fama', async () => {
    mocked.getRanking.mockResolvedValue({
      ...ranking,
      groupGoal: { targetMinutes: 1800, totalMinutes: 905, from: '2026-12-07', to: '2026-12-13' },
    })
    mocked.getHallOfFame.mockResolvedValue(hall)
    renderPage()

    const podium = await screen.findAllByTestId('podium-entry')
    expect(within(podium[0]).getByTestId('position-change')).toHaveTextContent('▲1')
    expect(within(podium[0]).getByLabelText('Subiu 1 posição desde ontem')).toBeInTheDocument()
    expect(within(podium[1]).getByTestId('position-change')).toHaveTextContent('▼1')
    expect(within(podium[2]).getByTestId('position-change')).toHaveTextContent('–')
    expect(within(screen.getAllByTestId('list-entry')[0]).queryByTestId('position-change')).not.toBeInTheDocument()

    expect(screen.getByTestId('group-goal')).toHaveTextContent('15h 5m de 30h (50%) — faltam 14h 55m juntos.')

    expect(await screen.findAllByTestId('hall-week')).toHaveLength(1)
    expect(screen.getByTestId('hall-week')).toHaveTextContent('Gênio alfa: Jonas Emanuel (10h)')
    expect(screen.getByTestId('hall-week')).toHaveTextContent('Lanterna: João Pedro (0min)')
    const standings = screen.getAllByTestId('hall-standing')
    expect(standings[0]).toHaveTextContent('👑 3x')
    expect(standings[0]).toHaveTextContent('Gênio alfa 2 semanas seguidas')
    expect(standings[1]).toHaveTextContent('🐢 1x')
  })

  it('só o admin vê o botão Gerenciar', async () => {
    mocked.getRanking.mockResolvedValue(ranking)
    const { unmount } = renderPage()
    await screen.findAllByTestId('podium-entry')
    expect(screen.queryByRole('link', { name: /Gerenciar/ })).not.toBeInTheDocument()
    unmount()

    currentUser = { ...currentUser!, admin: true }
    renderPage()
    expect(await screen.findByRole('link', { name: /Gerenciar/ })).toHaveAttribute('href', '/ranking/gerenciar')
  })

  it('avisa quem não está participando', async () => {
    mocked.getRanking.mockResolvedValue({
      ...ranking,
      entries: ranking.entries.filter((e) => !e.isCurrentUser),
      me: null,
    })
    renderPage()
    expect(await screen.findByText('Você não está participando deste ranking no momento.')).toBeInTheDocument()
  })

  it('trocar de período faz nova consulta', async () => {
    mocked.getRanking.mockResolvedValue(ranking)
    renderPage()
    await screen.findAllByTestId('podium-entry')

    mocked.getRanking.mockResolvedValue({ ...ranking, period: 'MONTH', from: '2026-12-01', to: '2026-12-31' })
    await userEvent.click(screen.getByRole('button', { name: 'Mês' }))
    expect(mocked.getRanking).toHaveBeenLastCalledWith('MONTH')
    expect(await screen.findByText('De 01/12/2026 a 31/12/2026')).toBeInTheDocument()
  })

  it('mostra desafio, selo de quem cumpriu, reações e link para o perfil', async () => {
    mocked.getRanking.mockResolvedValue(ranking)
    social.challenges.mockResolvedValue({
      from: '2026-12-07',
      to: '2026-12-13',
      items: [
        {
          id: 1,
          title: '100 questões',
          metric: 'QUESTIONS',
          target: 100,
          myValue: 40,
          myDone: false,
          completedCount: 1,
          participants: [
            { userId: 4, name: 'Jonas Emanuel', value: 120, done: true, isCurrentUser: false },
            { userId: 2, name: 'Allan', value: 40, done: false, isCurrentUser: true },
          ],
        },
      ],
    })
    social.reactions.mockResolvedValue({
      from: '2026-12-07',
      to: '2026-12-13',
      emojis: ['🔥', '👏', '😂', '💪'],
      items: [{ userId: 4, counts: { '🔥': 2 }, mine: [] }],
    })
    social.react.mockResolvedValue({
      from: '2026-12-07',
      to: '2026-12-13',
      emojis: ['🔥', '👏', '😂', '💪'],
      items: [{ userId: 4, counts: { '🔥': 3 }, mine: ['🔥'] }],
    })
    renderPage()

    expect(await screen.findByText('🎯 100 questões')).toBeInTheDocument()
    expect(screen.getByText(/faltam 60 questões/)).toBeInTheDocument()
    const jonas = (await screen.findAllByTestId('podium-entry'))[0]!
    expect(within(jonas).getByTestId('challenge-seal')).toBeInTheDocument()
    expect(within(jonas).getByRole('link', { name: 'Jonas Emanuel' })).toHaveAttribute('href', '/ranking/pessoa/4')

    await userEvent.click(within(jonas).getByRole('button', { name: /Dar 🔥 para Jonas Emanuel/ }))
    expect(social.react).toHaveBeenCalledWith(4, '🔥')
    expect(await within(jonas).findByRole('button', { name: /Tirar 🔥/ })).toHaveAttribute('aria-pressed', 'true')

    // Ninguém reage a si mesmo
    const me = screen.getAllByTestId('podium-entry')[1]!
    expect(within(me).queryByRole('button', { name: /🔥/ })).not.toBeInTheDocument()
  })

  it('estado carregando', () => {
    mocked.getRanking.mockReturnValue(new Promise(() => {}))
    renderPage()
    expect(screen.getByRole('status')).toHaveTextContent('Carregando ranking…')
  })

  it('estado vazio', async () => {
    mocked.getRanking.mockResolvedValue({ ...ranking, entries: [], me: null })
    renderPage()
    expect(await screen.findByText('Ninguém no ranking ainda')).toBeInTheDocument()
  })

  it('estado de erro', async () => {
    mocked.getRanking.mockRejectedValue(new Error('falhou'))
    renderPage()
    expect(await screen.findByRole('alert')).toBeInTheDocument()
  })
})
