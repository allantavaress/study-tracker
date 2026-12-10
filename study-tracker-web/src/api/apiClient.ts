import axios, { AxiosError } from 'axios'

export const apiClient = axios.create({
  baseURL: import.meta.env.VITE_API_URL ?? 'http://localhost:8080/api',
  headers: { 'Content-Type': 'application/json' },
  timeout: 15000,
})

const TOKEN_KEY = 'studytracker.token'
/** Evento disparado quando a API recusa o token (expirado/invalido): o AuthContext faz logout. */
export const SESSION_EXPIRED_EVENT = 'studytracker:session-expired'

export const tokenStorage = {
  get: (): string | null => localStorage.getItem(TOKEN_KEY),
  set: (token: string) => localStorage.setItem(TOKEN_KEY, token),
  clear: () => localStorage.removeItem(TOKEN_KEY),
}

apiClient.interceptors.request.use((config) => {
  const token = tokenStorage.get()
  if (token) {
    config.headers.Authorization = `Bearer ${token}`
  }
  return config
})

apiClient.interceptors.response.use(
  (response) => response,
  (error) => {
    // 401 no login e "senha errada", nao sessao expirada
    const url = axios.isAxiosError(error) ? (error.config?.url ?? '') : ''
    const isCredentialCall = url === '/auth/login' || url === '/auth/register'
    if (axios.isAxiosError(error) && error.response?.status === 401 && !isCredentialCall && tokenStorage.get()) {
      tokenStorage.clear()
      window.dispatchEvent(new Event(SESSION_EXPIRED_EVENT))
    }
    return Promise.reject(error)
  },
)

interface ErrorBody {
  message?: string
  fieldErrors?: Record<string, string>
}

/** Extrai uma mensagem legivel de um erro da API (formato padronizado do GlobalExceptionHandler). */
export function getErrorMessage(error: unknown): string {
  if (axios.isAxiosError(error)) {
    const err = error as AxiosError<ErrorBody>
    if (!err.response) {
      return 'Não foi possível conectar à API. Verifique se o backend está rodando.'
    }
    const { message, fieldErrors } = err.response.data ?? {}
    if (fieldErrors && Object.keys(fieldErrors).length > 0) {
      return Object.values(fieldErrors).join(' · ')
    }
    return message ?? `Erro ${err.response.status}`
  }
  return error instanceof Error ? error.message : 'Erro inesperado'
}
