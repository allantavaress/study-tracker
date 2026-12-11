import { render, screen, within } from '@testing-library/react'
import userEvent from '@testing-library/user-event'
import { MemoryRouter } from 'react-router-dom'
import { beforeEach, describe, expect, it, vi } from 'vitest'
import { AppProvider } from '../context/AppContext'
import { rankingService } from '../services/rankingService'
import type { RankingAdmin } from '../types'
import RankingAdminPage from './RankingAdminPage'

vi.mock('../services/rankingService', () => ({
  rankingService: { getAdmin: vi.fn(), setTitles: vi.fn(), setMember: vi.fn(), resetPassword: vi.fn(), setGroupGoal: vi.fn() },
}))
const mocked = vi.mocked(rankingService)

let currentUser: { id: number; name: string; email: string; admin?: boolean } | null = null
vi.mock('../context/AuthContext', () => ({ useAuth: () => ({ user: currentUser }) }))

const panel: RankingAdmin = {
  firstTitle: null,
  lastTitle: null,
  groupWeeklyGoalMinutes: null,
  members: [
    { id: 1, name: 'Allan', email: 'allan@example.com', inRanking: true },
    { id: 2, name: 'Jonas', email: 'jonas@example.com', inRanking: true },
    { id: 3, name: 'Pedro', email: 'pedro@example.com', inRanking: false },
  ],
}

function renderPage() {
  return render(
    <MemoryRouter>
      <AppProvider>
        <RankingAdminPage />
      </AppProvider>
    </MemoryRouter>,
  )
}

beforeEach(() => {
  vi.resetAllMocks()
  currentUser = { id: 1, name: 'Allan', email: 'allan@example.com', admin: true }
})

describe('RankingAdminPage', () => {
  it('quem não é admin não vê o painel nem chama a API', () => {
    currentUser = { ...currentUser!, admin: false }
    renderPage()
    expect(screen.getByText('Só o administrador pode gerenciar o ranking.')).toBeInTheDocument()
    expect(mocked.getAdmin).not.toHaveBeenCalled()
  })

  it('salva os títulos', async () => {
    mocked.getAdmin.mockResolvedValue(panel)
    mocked.setTitles.mockResolvedValue({ ...panel, firstTitle: 'Rei dos Estudos', lastTitle: 'Lanterninha' })
    renderPage()

    const save = await screen.findByRole('button', { name: 'Salvar títulos' })
    expect(save).toBeDisabled()
    await userEvent.type(screen.getByLabelText(/Título do 1º lugar/), 'Rei dos Estudos')
    await userEvent.type(screen.getByLabelText(/Título do último lugar/), 'Lanterninha')
    await userEvent.click(save)

    expect(mocked.setTitles).toHaveBeenCalledWith('Rei dos Estudos', 'Lanterninha')
    expect(await screen.findByText('Títulos do ranking salvos.')).toBeInTheDocument()
  })

  it('tira e coloca pessoas no ranking', async () => {
    mocked.getAdmin.mockResolvedValue(panel)
    mocked.setMember.mockResolvedValue({
      ...panel,
      members: panel.members.map((m) => (m.id === 2 ? { ...m, inRanking: false } : m)),
    })
    renderPage()

    expect(await screen.findByText(/2 de 3 contas/)).toBeInTheDocument()
    const jonas = screen.getByRole('switch', { name: 'Jonas no ranking' })
    expect(jonas).toHaveAttribute('aria-checked', 'true')
    expect(screen.getByRole('switch', { name: 'Pedro no ranking' })).toHaveAttribute('aria-checked', 'false')

    await userEvent.click(jonas)
    expect(mocked.setMember).toHaveBeenCalledWith(2, false)
    expect(await screen.findByText('Jonas saiu do ranking.')).toBeInTheDocument()
    const row = screen.getAllByTestId('ranking-member')[1]
    expect(within(row).getByRole('switch')).toHaveAttribute('aria-checked', 'false')
    expect(screen.getByText(/1 de 3 contas/)).toBeInTheDocument()
  })

  it('gera senha provisória para outra pessoa (não para si mesmo)', async () => {
    mocked.getAdmin.mockResolvedValue(panel)
    mocked.resetPassword.mockResolvedValue({ userId: 2, name: 'Jonas', email: 'jonas@example.com', temporaryPassword: 'Ab3dEf7hJk' })
    vi.spyOn(window, 'confirm').mockReturnValue(true)
    renderPage()

    await screen.findByRole('button', { name: 'Nova senha para Jonas' })
    expect(screen.queryByRole('button', { name: 'Nova senha para Allan' })).not.toBeInTheDocument()

    await userEvent.click(screen.getByRole('button', { name: 'Nova senha para Jonas' }))
    expect(mocked.resetPassword).toHaveBeenCalledWith(2)
    expect(await screen.findByTestId('temporary-password')).toHaveTextContent('Ab3dEf7hJk')

    await userEvent.click(screen.getByRole('button', { name: 'Fechar' }))
    expect(screen.queryByTestId('temporary-password')).not.toBeInTheDocument()
  })

  it('salva a meta do grupo em horas', async () => {
    mocked.getAdmin.mockResolvedValue(panel)
    mocked.setGroupGoal.mockResolvedValue({ ...panel, groupWeeklyGoalMinutes: 1650 })
    renderPage()

    const input = await screen.findByLabelText(/Horas por semana/)
    await userEvent.type(input, '27,5')
    await userEvent.click(screen.getByRole('button', { name: 'Salvar meta' }))
    expect(mocked.setGroupGoal).toHaveBeenCalledWith(1650)
    expect(await screen.findByText('Meta do grupo salva.')).toBeInTheDocument()
    expect(screen.getByLabelText(/Horas por semana/)).toHaveValue('27.5')
  })
})
