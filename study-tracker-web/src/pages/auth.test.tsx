import { render, screen, waitFor } from '@testing-library/react'
import userEvent from '@testing-library/user-event'
import { MemoryRouter, Route, Routes } from 'react-router-dom'
import { beforeEach, describe, expect, it, vi } from 'vitest'
import { GuestOnly, RequireAuth } from '../components/auth/RouteGuards'
import { AuthProvider } from '../context/AuthContext'
import { authService } from '../services/authService'
import LoginPage from './LoginPage'
import RegisterPage from './RegisterPage'

vi.mock('../services/authService', () => ({
  authService: {
    getConfig: vi.fn(),
    login: vi.fn(),
    register: vi.fn(),
    me: vi.fn(),
    changePassword: vi.fn(),
  },
}))

const mocked = vi.mocked(authService)

const session = {
  token: 'token-de-teste',
  tokenType: 'Bearer',
  expiresAt: '2030-01-01T00:00:00Z',
  user: { id: 1, name: 'Ana Souza', email: 'ana@example.com' },
}

function renderApp(path: string) {
  return render(
    <MemoryRouter initialEntries={[path]}>
      <AuthProvider>
        <Routes>
          <Route element={<GuestOnly />}>
            <Route path="/login" element={<LoginPage />} />
            <Route path="/cadastro" element={<RegisterPage />} />
          </Route>
          <Route element={<RequireAuth />}>
            <Route path="/" element={<p>Área logada</p>} />
            <Route path="/metas" element={<p>Página de metas</p>} />
          </Route>
        </Routes>
      </AuthProvider>
    </MemoryRouter>,
  )
}

beforeEach(() => {
  vi.resetAllMocks()
  mocked.getConfig.mockResolvedValue({ registrationEnabled: true })
})

describe('rotas protegidas', () => {
  it('sem login, manda para a tela de login', async () => {
    renderApp('/metas')
    expect(await screen.findByRole('heading', { name: 'Entrar' })).toBeInTheDocument()
    expect(screen.queryByText('Página de metas')).not.toBeInTheDocument()
  })

  it('com token salvo válido, entra direto', async () => {
    localStorage.setItem('studytracker.token', 'token-salvo')
    mocked.me.mockResolvedValue(session.user)
    renderApp('/metas')
    expect(await screen.findByText('Página de metas')).toBeInTheDocument()
  })
})

describe('login', () => {
  it('entra e volta para a página que a pessoa tentou abrir', async () => {
    mocked.login.mockResolvedValue(session)
    renderApp('/metas')
    const user = userEvent.setup()

    await user.type(await screen.findByLabelText('E-mail'), '  ana@example.com ')
    await user.type(screen.getByLabelText('Senha'), 'senha-forte-123')
    await user.click(screen.getByRole('button', { name: 'Entrar' }))

    expect(await screen.findByText('Página de metas')).toBeInTheDocument()
    expect(mocked.login).toHaveBeenCalledWith('ana@example.com', 'senha-forte-123')
    expect(localStorage.getItem('studytracker.token')).toBe('token-de-teste')
  })

  it('mostra o erro da API', async () => {
    mocked.login.mockRejectedValue(new Error('E-mail ou senha inválidos'))
    renderApp('/login')
    const user = userEvent.setup()

    await user.type(await screen.findByLabelText('E-mail'), 'ana@example.com')
    await user.type(screen.getByLabelText('Senha'), 'errada')
    await user.click(screen.getByRole('button', { name: 'Entrar' }))

    expect(await screen.findByRole('alert')).toHaveTextContent('E-mail ou senha inválidos')
    expect(localStorage.getItem('studytracker.token')).toBeNull()
  })

  it('esconde o link de cadastro quando o cadastro está fechado', async () => {
    mocked.getConfig.mockResolvedValue({ registrationEnabled: false })
    renderApp('/login')
    expect(await screen.findByText('O cadastro de novas contas está fechado.')).toBeInTheDocument()
    expect(screen.queryByRole('link', { name: 'Cadastre-se' })).not.toBeInTheDocument()
  })
})

describe('cadastro', () => {
  it('só libera o botão com senha de 8+ caracteres e confirmação igual', async () => {
    mocked.register.mockResolvedValue(session)
    renderApp('/cadastro')
    const user = userEvent.setup()
    const submit = await screen.findByRole('button', { name: 'Criar conta' })

    await user.type(screen.getByLabelText('Nome'), 'Ana Souza')
    await user.type(screen.getByLabelText('E-mail'), 'ana@example.com')
    await user.type(screen.getByLabelText('Senha'), 'curta')
    expect(submit).toBeDisabled()

    await user.clear(screen.getByLabelText('Senha'))
    await user.type(screen.getByLabelText('Senha'), 'senha-forte-123')
    await user.type(screen.getByLabelText('Confirmar senha'), 'senha-forte-12')
    expect(screen.getByText('As senhas não conferem.')).toBeInTheDocument()
    expect(submit).toBeDisabled()

    await user.type(screen.getByLabelText('Confirmar senha'), '3')
    expect(submit).toBeEnabled()
    await user.click(submit)

    await waitFor(() => expect(mocked.register).toHaveBeenCalledWith('Ana Souza', 'ana@example.com', 'senha-forte-123'))
    expect(await screen.findByText('Área logada')).toBeInTheDocument()
  })

  it('mostra aviso quando o cadastro está fechado', async () => {
    mocked.getConfig.mockResolvedValue({ registrationEnabled: false })
    renderApp('/cadastro')
    expect(await screen.findByRole('heading', { name: 'Cadastro fechado' })).toBeInTheDocument()
    expect(screen.queryByLabelText('Senha')).not.toBeInTheDocument()
  })
})
