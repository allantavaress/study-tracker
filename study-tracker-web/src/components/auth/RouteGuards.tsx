import { Navigate, Outlet, useLocation } from 'react-router-dom'
import { useAuth } from '../../context/AuthContext'
import { LoadingState } from '../common/StateViews'

/** Rotas internas: sem login, manda para /login (e volta para a pagina pedida depois). */
export function RequireAuth() {
  const { status } = useAuth()
  const location = useLocation()

  if (status === 'loading') return <LoadingState label="Verificando sessão…" />
  if (status === 'anonymous') {
    return <Navigate to="/login" replace state={{ from: location.pathname }} />
  }
  return <Outlet />
}

/** Login/cadastro: quem ja esta logado vai direto para o app. */
export function GuestOnly() {
  const { status } = useAuth()
  const location = useLocation()
  const from = (location.state as { from?: string } | null)?.from ?? '/'

  if (status === 'loading') return <LoadingState label="Verificando sessão…" />
  if (status === 'authenticated') return <Navigate to={from} replace />
  return <Outlet />
}
