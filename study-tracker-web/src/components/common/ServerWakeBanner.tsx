import { useEffect, useState, useSyncExternalStore } from 'react'
import { getWakeStatus, getWakingSince, subscribeWakeStatus } from '../../api/serverWake'

function useElapsedSeconds(since: number | null): number {
  const [now, setNow] = useState(() => Date.now())
  useEffect(() => {
    if (since === null) return
    const id = window.setInterval(() => setNow(Date.now()), 1000)
    return () => window.clearInterval(id)
  }, [since])
  return since === null ? 0 : Math.max(0, Math.floor((now - since) / 1000))
}

function formatElapsed(seconds: number): string {
  const m = Math.floor(seconds / 60)
  const s = seconds % 60
  return m > 0 ? `${m}min ${String(s).padStart(2, '0')}s` : `${s}s`
}

/** Faixa no topo enquanto a API (que dorme no plano gratuito) está acordando. */
export default function ServerWakeBanner() {
  const status = useSyncExternalStore(subscribeWakeStatus, getWakeStatus)
  const since = useSyncExternalStore(subscribeWakeStatus, getWakingSince)
  const elapsed = useElapsedSeconds(status === 'waking' ? since : null)

  if (status === 'awake') return null

  if (status === 'failed') {
    return (
      <div
        role="alert"
        className="fixed inset-x-0 top-0 z-50 flex flex-wrap items-center justify-center gap-3 bg-red-600 px-4 py-2 text-center text-sm font-medium text-white"
      >
        Não foi possível conectar ao servidor. Verifique sua internet ou tente de novo em instantes.
        <button
          type="button"
          className="rounded-md bg-white/20 px-3 py-1 font-semibold hover:bg-white/30"
          onClick={() => window.location.reload()}
        >
          Tentar de novo
        </button>
      </div>
    )
  }

  return (
    <div
      role="status"
      className="fixed inset-x-0 top-0 z-50 flex items-center justify-center gap-3 bg-amber-500 px-4 py-2 text-center text-sm font-medium text-[#121212]"
    >
      <span className="h-4 w-4 shrink-0 animate-spin rounded-full border-2 border-[#121212]/30 border-t-[#121212]" aria-hidden />
      <span>
        O servidor está acordando (ele dorme quando fica sem uso). Isso pode levar até 4 minutos, seus dados aparecem
        sozinhos. <span className="whitespace-nowrap tabular-nums">({formatElapsed(elapsed)})</span>
      </span>
    </div>
  )
}
