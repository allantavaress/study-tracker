import axios from 'axios'
import { createContext, useCallback, useContext, useEffect, useMemo, useState, type ReactNode } from 'react'
import { SESSION_EXPIRED_EVENT, tokenStorage } from '../api/apiClient'
import { clearApiCache } from '../api/responseCache'
import { authService } from '../services/authService'
import type { AuthResponse, User } from '../types'

type AuthStatus = 'loading' | 'authenticated' | 'anonymous'

interface AuthContextValue {
  status: AuthStatus
  user: User | null
  /** true quando a sessao caiu sozinha (token expirado), para avisar na tela de login */
  sessionExpired: boolean
  login: (email: string, password: string) => Promise<void>
  register: (name: string, email: string, password: string) => Promise<void>
  logout: () => void
  /** Depois de trocar a senha: some o aviso de senha provisoria */
  markPasswordChanged: () => void
}

const AuthContext = createContext<AuthContextValue | null>(null)

// eslint-disable-next-line react-refresh/only-export-components
export function useAuth(): AuthContextValue {
  const context = useContext(AuthContext)
  if (!context) throw new Error('useAuth deve ser usado dentro de <AuthProvider>')
  return context
}

export function AuthProvider({ children }: { children: ReactNode }) {
  const [user, setUser] = useState<User | null>(null)
  const [status, setStatus] = useState<AuthStatus>(() => (tokenStorage.get() ? 'loading' : 'anonymous'))
  const [sessionExpired, setSessionExpired] = useState(false)

  // Ao abrir o app com um token salvo, confirma com a API que ele ainda vale.
  useEffect(() => {
    if (!tokenStorage.get()) return
    let cancelled = false
    authService
      .me()
      .then((me) => {
        if (cancelled) return
        setUser(me)
        setStatus('authenticated')
      })
      .catch((error) => {
        if (cancelled) return
        // So descarta o token se a API o recusou; se a API estiver fora do ar, mantem para tentar depois.
        if (axios.isAxiosError(error) && error.response?.status === 401) {
          tokenStorage.clear()
        }
        setStatus('anonymous')
      })
    return () => {
      cancelled = true
    }
  }, [])

  useEffect(() => {
    const onExpired = () => {
      setUser(null)
      setStatus('anonymous')
      setSessionExpired(true)
    }
    window.addEventListener(SESSION_EXPIRED_EVENT, onExpired)
    return () => window.removeEventListener(SESSION_EXPIRED_EVENT, onExpired)
  }, [])

  const applySession = useCallback((auth: AuthResponse) => {
    clearApiCache()
    tokenStorage.set(auth.token)
    setUser(auth.user)
    setStatus('authenticated')
    setSessionExpired(false)
  }, [])

  const login = useCallback(
    async (email: string, password: string) => applySession(await authService.login(email, password)),
    [applySession],
  )

  const register = useCallback(
    async (name: string, email: string, password: string) =>
      applySession(await authService.register(name, email, password)),
    [applySession],
  )

  const logout = useCallback(() => {
    clearApiCache()
    tokenStorage.clear()
    setUser(null)
    setStatus('anonymous')
    setSessionExpired(false)
  }, [])

  const markPasswordChanged = useCallback(() => {
    setUser((current) => (current ? { ...current, mustChangePassword: false } : current))
  }, [])

  const value = useMemo<AuthContextValue>(
    () => ({ status, user, sessionExpired, login, register, logout, markPasswordChanged }),
    [status, user, sessionExpired, login, register, logout, markPasswordChanged],
  )

  return <AuthContext.Provider value={value}>{children}</AuthContext.Provider>
}
