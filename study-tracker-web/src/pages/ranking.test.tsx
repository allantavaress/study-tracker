import { render, screen, within } from '@testing-library/react'
import userEvent from '@testing-library/user-event'
import { MemoryRouter } from 'react-router-dom'
import { beforeEach, describe, expect, it, vi } from 'vitest'
import { AppProvider } from '../context/AppContext'
import { rankingService } from '../services/rankingService'
import type { Ranking } from '../types'
import RankingPage from './RankingPage'

vi.mock('../services/rankingService', () => ({ rankingService: { getRanking: vi.fn() } }))
const mocked = vi.mocked(rankingService)

let currentUser: { id: number; name: string; email: string; admin?: boolean } | null = null
vi.mock('../context/AuthContext', () => ({ useAuth: () => ({ user: currentUser }) }))

const ranking: Ranking = {
  period: 'WEEK',
  from: '2026-12-07',
  to: '2026-12-13',
  generatedAt: '2026-12-10T21:30:00-03:00',
  entries: [
    { position: 1, userId: 4, name: 'Jonas Emanuel', minutes: 410, currentStreak: 4, isCurrentUser: false, title: 'Rei dos Estudos' },
    { position: 2, userId: 2, name: 'Allan', minutes: 375, currentStreak: 9, isCurrentUser: true, title: null },
    { position: 3, userId: 5, name: 'Pedro Henrique', minutes: 120, currentStreak: 1, isCurrentUser: false, title: null },
    { position: 4, userId: 6, name: 'João Pedro', minutes: 0, currentStreak: 0, isCurrentUser: false, title: 'Lanterninha' },
  ],
  me: { position: 2, minutes: 375, gapToNext: 35, gapToLeader: 35 },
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
