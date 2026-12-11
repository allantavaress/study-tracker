import { useApiData } from '../../hooks'
import { rankingService } from '../../services/rankingService'
import type { HallOfFamePerson } from '../../types'
import { formatDate, formatMinutes } from '../../utils/formatters'

const names = (people: HallOfFamePerson[]) => people.map((p) => p.name).join(', ')

/** Semanas já fechadas: quem terminou em 1º e em último, e quantas vezes cada um. */
export default function HallOfFame() {
  const { data, error } = useApiData(() => rankingService.getHallOfFame(), [], 'hall-of-fame')
  if (error || !data) return null
  if (data.weeks.length === 0) {
    return (
      <section aria-label="Hall da fama" className="rounded-2xl bg-surface p-6 shadow-sm ring-1 ring-slate-200">
        <h2 className="text-lg font-semibold text-slate-900">🏛️ Hall da fama</h2>
        <p className="mt-1 text-sm text-slate-500">
          Quando a primeira semana fechar com disputa, o campeão e o lanterna aparecem aqui.
        </p>
      </section>
    )
  }
  const first = data.firstTitle ?? '1º lugar'
  const last = data.lastTitle ?? 'Último lugar'
  return (
    <section aria-label="Hall da fama" className="rounded-2xl bg-surface p-6 shadow-sm ring-1 ring-slate-200">
      <h2 className="text-lg font-semibold text-slate-900">🏛️ Hall da fama</h2>
      <p className="mt-1 text-sm text-slate-500">Semanas já fechadas (segunda a domingo).</p>

      {data.standings.length > 0 && (
        <ul className="mt-4 grid gap-2 sm:grid-cols-2" aria-label="Contagem por pessoa">
          {data.standings.map((s) => (
            <li
              key={s.userId}
              data-testid="hall-standing"
              className={`flex flex-wrap items-center gap-x-3 gap-y-1 rounded-xl px-3 py-2 ring-1 ${
                s.isCurrentUser ? 'ring-brand-link' : 'ring-slate-200'
              }`}
            >
              <span className="flex-1 font-medium text-slate-900">
                {s.name}
                {s.isCurrentUser && ' (você)'}
              </span>
              {s.firsts > 0 && (
                <span className="text-sm" title={`${first}: ${s.firsts}x`}>
                  👑 {s.firsts}x
                </span>
              )}
              {s.lasts > 0 && (
                <span className="text-sm" title={`${last}: ${s.lasts}x`}>
                  🐢 {s.lasts}x
                </span>
              )}
              {s.firstStreak >= 2 && (
                <span className="w-full text-xs font-semibold text-amber-700 dark:text-[#fbbf24]">
                  🔥 {first} {s.firstStreak} semanas seguidas
                </span>
              )}
            </li>
          ))}
        </ul>
      )}

      <ol className="mt-4 space-y-2" aria-label="Semanas">
        {data.weeks.map((w) => (
          <li key={w.from} data-testid="hall-week" className="rounded-xl bg-slate-100 px-3 py-2 text-sm text-slate-700">
            <span className="font-medium text-slate-900">
              {formatDate(w.from)} a {formatDate(w.to)}
            </span>
            <span className="block">
              👑 {first}: <strong>{names(w.first)}</strong> ({formatMinutes(w.first[0].minutes)})
            </span>
            <span className="block">
              🐢 {last}: <strong>{names(w.last)}</strong> ({formatMinutes(w.last[0].minutes)})
            </span>
          </li>
        ))}
      </ol>
    </section>
  )
}
