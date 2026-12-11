import { useCallback, useEffect, useState } from 'react'
import { getErrorMessage } from './api/apiClient'
import { responseCache as cache } from './api/responseCache'
import { useApp } from './context/AppContext'

interface AsyncState<T> {
  data: T | null
  loading: boolean
  error: string | null
  reload: () => void
}

/**
 * Carrega dados da API e recarrega quando algo e gravado em qualquer lugar do app
 * (refreshKey) ou quando as dependencias mudam. Com `cacheKey`, reaproveita a última
 * resposta para as mesmas dependências enquanto busca a nova.
 */
export function useApiData<T>(loader: () => Promise<T>, deps: unknown[] = [], cacheKey?: string): AsyncState<T> {
  const { refreshKey } = useApp()
  const key = cacheKey ? `${cacheKey}:${JSON.stringify(deps)}` : null
  const [data, setData] = useState<T | null>(() => (key && cache.has(key) ? (cache.get(key) as T) : null))
  const [loading, setLoading] = useState(true)
  const [error, setError] = useState<string | null>(null)
  const [manualKey, setManualKey] = useState(0)

  useEffect(() => {
    let cancelled = false
    if (key && cache.has(key)) setData(cache.get(key) as T)
    setLoading(true)
    setError(null)
    loader()
      .then((result) => {
        if (cancelled) return
        if (key) cache.set(key, result)
        setData(result)
      })
      .catch((e) => {
        if (!cancelled) setError(getErrorMessage(e))
      })
      .finally(() => {
        if (!cancelled) setLoading(false)
      })
    return () => {
      cancelled = true
    }
    // eslint-disable-next-line react-hooks/exhaustive-deps
  }, [refreshKey, manualKey, key, ...deps])

  const reload = useCallback(() => setManualKey((k) => k + 1), [])
  return { data, loading, error, reload }
}
