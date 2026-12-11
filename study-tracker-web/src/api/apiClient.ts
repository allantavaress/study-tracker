import axios, { AxiosError, type InternalAxiosRequestConfig } from 'axios'
import { getWakeStatus, isWakeError, markAwake, waitUntilAwake } from './serverWake'

export const apiClient = axios.create({
  baseURL: import.meta.env.VITE_API_URL ?? '/api',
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

const baseURL = () => apiClient.defaults.baseURL ?? '/api'

/** Marca de requisições: já foi repetida depois de o servidor acordar (não repete de novo). */
type WakeAwareConfig = InternalAxiosRequestConfig & { _afterWake?: boolean }

apiClient.interceptors.request.use(async (config) => {
  // Servidor acordando: espera em vez de mandar (e falhar) agora
  if (getWakeStatus() === 'waking') {
    await waitUntilAwake(baseURL())
  }
  const token = tokenStorage.get()
  if (token) {
    config.headers.Authorization = `Bearer ${token}`
  }
  return config
})

apiClient.interceptors.response.use(
  (response) => {
    markAwake()
    return response
  },
  async (error) => {
    if (axios.isAxiosError(error) && error.response && !isWakeError(error)) markAwake()
    const config = axios.isAxiosError(error) ? (error.config as WakeAwareConfig | undefined) : undefined
    if (config && !config._afterWake && isWakeError(error)) {
      const awake = await waitUntilAwake(baseURL())
      if (awake) {
        const method = (config.method ?? 'get').toLowerCase()
        // Leituras são repetidas sozinhas; gravações não (podem ter chegado ao servidor): a pessoa confirma
        if (method === 'get' || method === 'head') {
          return apiClient.request({ ...config, _afterWake: true } as WakeAwareConfig)
        }
        ;(error as AxiosError & { serverWoke?: boolean }).serverWoke = true
      }
      return Promise.reject(error)
    }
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
    const err = error as AxiosError<ErrorBody> & { serverWoke?: boolean }
    if (err.serverWoke) {
      return 'O servidor estava acordando e a operação pode não ter sido concluída. Confira e tente de novo.'
    }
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
