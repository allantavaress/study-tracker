import { useEffect, useState } from 'react'
import { getErrorMessage } from '../../api/apiClient'
import { useApp } from '../../context/AppContext'
import { useApiData } from '../../hooks'
import { progressService } from '../../services/progressService'
import type { Reviews } from '../../types'
import { formatDate } from '../../utils/formatters'

const intervalLabel = (days: number) => (days === 1 ? '1 dia depois' : `${days} dias depois`)

/** Card do painel: revisões espaçadas que vencem hoje (ou atrasadas) e as próximas. */
export default function ReviewsCard() {
  const { showToast } = useApp()
  const { data } = useApiData(() => progressService.reviews(), [], 'reviews')
  const [reviews, setReviews] = useState<Reviews | null>(null)
  const [showUpcoming, setShowUpcoming] = useState(false)
  useEffect(() => setReviews(data), [data])

  if (!reviews || (reviews.due.length === 0 && reviews.upcoming.length === 0)) return null

  async function done(id: number) {
    try {
      setReviews(await progressService.reviewDone(id))
      showToast({ variant: 'success', message: 'Revisão feita! 🔁' })
    } catch (err) {
      showToast({ variant: 'error', message: getErrorMessage(err) })
    }
  }

  return (
    <section aria-label="Revisões" className="mb-6 rounded-2xl bg-surface p-5 shadow-sm ring-1 ring-slate-200">
      <div className="flex flex-wrap items-baseline justify-between gap-2">
        <h2 className="text-lg font-semibold text-slate-900">
          <span aria-hidden>🔁 </span>
          {reviews.due.length > 0 ? `Revisões para hoje (${reviews.due.length})` : 'Revisões'}
        </h2>
        {reviews.upcoming.length > 0 && (
          <button type="button" className="text-sm font-medium text-brand-link hover:underline" onClick={() => setShowUpcoming((v) => !v)}>
            {showUpcoming ? 'Esconder próximas' : `Próximas (${reviews.upcoming.length})`}
          </button>
        )}
      </div>

      {reviews.due.length === 0 ? (
        <p className="mt-2 text-sm text-slate-500">Nada para revisar hoje. 🎉</p>
      ) : (
        <ul className="mt-3 space-y-2">
          {reviews.due.map((r) => (
            <li key={r.id} className="flex items-center justify-between gap-3 rounded-xl bg-slate-50 px-3 py-2 ring-1 ring-slate-200 dark:bg-white/5">
              <div className="min-w-0">
                <p className="truncate font-medium text-slate-900">{r.topic}</p>
                <p className="text-xs text-slate-500">
                  Revisão de {intervalLabel(r.intervalDays)} · {formatDate(r.dueDate)}
                </p>
              </div>
              <button
                type="button"
                className="shrink-0 rounded-lg bg-emerald-600 px-3 py-1.5 text-sm font-semibold text-white hover:bg-emerald-700"
                onClick={() => done(r.id)}
                aria-label={`Marcar revisão de ${r.topic} como feita`}
              >
                ✓ Revisei
              </button>
            </li>
          ))}
        </ul>
      )}

      {showUpcoming && (
        <ul className="mt-3 space-y-1 border-t border-slate-200 pt-3 text-sm">
          {reviews.upcoming.map((r) => (
            <li key={r.id} className="flex justify-between gap-3">
              <span className="truncate text-slate-700">{r.topic}</span>
              <span className="shrink-0 text-slate-500 tabular-nums">{formatDate(r.dueDate)}</span>
            </li>
          ))}
        </ul>
      )}
    </section>
  )
}
