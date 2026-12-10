import { useCallback, useEffect, useState } from 'react'
import { getErrorMessage } from './api/apiClient'
import { useApp } from './context/AppContext'

interface AsyncState<T> {
  data: T | null
  loading: boolean
  error: string | null
  reload: () => void
}

/**
 * Carrega dados da API e recarrega quando algo e gravado em qualquer lugar do app
 * (refreshKey) ou quando as dependencias mudam.
 */
export function useApiData<T>(loader: () => Promise<T>, deps: unknown[] = []): AsyncState<T> {
  const { refreshKey } = useApp()
  const [data, setData] = useState<T | null>(null)
  const [loading, setLoading] = useState(true)
  const [error, setError] = useState<string | null>(null)
  const [manualKey, setManualKey] = useState(0)

  useEffect(() => {
    let cancelled = false
    setLoading(true)
    setError(null)
    loader()
      .then((result) => {
        if (!cancelled) setData(result)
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
  }, [refreshKey, manualKey, ...deps])

  const reload = useCallback(() => setManualKey((key) => key + 1), [])
  return { data, loading, error, reload }
}
