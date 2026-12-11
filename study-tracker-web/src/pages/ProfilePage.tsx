import { Link, useParams } from 'react-router-dom'
import { achievementIcon } from '../components/gamification/AchievementBadge'
import { ErrorState, LoadingState } from '../components/common/StateViews'
import { Page } from '../components/layout/PageContainer'
import { useApiData } from '../hooks'
import { socialService } from '../services/socialService'
import { formatDate, formatMinutes } from '../utils/formatters'

function Stat({ label, value, hint }: { label: string; value: string; hint?: string }) {
  return (
    <div className="card-lift rounded-2xl bg-surface p-5 shadow-sm ring-1 ring-slate-200">
      <p className="text-sm font-medium text-slate-500">{label}</p>
      <p className="mt-2 text-2xl font-bold tracking-tight text-slate-900 tabular-nums">{value}</p>
      {hint && <p className="mt-1 text-xs text-slate-500">{hint}</p>}
    </div>
  )
}

/** Perfil de um participante do ranking: números e conquistas, nunca o que a pessoa estudou. */
export default function ProfilePage() {
  const { userId } = useParams()
  const id = Number(userId)
  const { data, loading, error, reload } = useApiData(() => socialService.profile(id), [id], 'profile')

  const back = (
    <Link to="/ranking" className="rounded-xl px-3 py-2 text-sm font-medium text-brand-link ring-1 ring-slate-200 hover:bg-slate-100">
      ← Ranking
    </Link>
  )

  if (loading && !data) return <LoadingState label="Carregando perfil…" />
  if (error && !data) {
    return (
      <Page title="Perfil" actions={back}>
        <ErrorState message={error} onRetry={reload} />
      </Page>
    )
  }
  if (!data) return null

  const initials = data.name
    .split(/\s+/)
    .filter(Boolean)
    .slice(0, 2)
    .map((p) => p[0]!.toUpperCase())
    .join('')
  const reactions = Object.entries(data.reactionsThisWeek)

  return (
    <Page title={data.isCurrentUser ? 'Seu perfil' : data.name} subtitle="O que aparece para o grupo: números, nunca o que foi estudado." actions={back}>
      <div className="space-y-6">
        <section className="flex flex-wrap items-center gap-5 rounded-2xl bg-surface p-6 shadow-sm ring-1 ring-slate-200">
          <span className="rounded-full bg-ig-gradient p-[3px]">
            <span className="flex h-20 w-20 items-center justify-center rounded-full bg-surface text-2xl font-bold text-slate-900">
              {initials}
            </span>
          </span>
          <div className="min-w-0 flex-1">
            <p className="text-2xl font-bold text-slate-900">{data.name}</p>
            <div className="mt-2 flex flex-wrap gap-2 text-sm">
              {data.weekPosition && (
                <span className="rounded-full bg-brand-50 px-3 py-1 font-semibold text-brand-link">
                  {data.weekPosition}º de {data.participants} na semana
                </span>
              )}
              {data.currentTitle && (
                <span className="rounded-full bg-amber-100 px-3 py-1 font-semibold text-amber-800 dark:bg-amber-500/20 dark:text-[#fcd34d]">
                  {data.weekPosition === 1 ? '👑' : '🐢'} {data.currentTitle}
                </span>
              )}
              {reactions.map(([emoji, count]) => (
                <span key={emoji} className="rounded-full bg-slate-100 px-3 py-1" title={`${count} ${emoji} recebidos nesta semana`}>
                  {emoji} {count}
                </span>
              ))}
            </div>
          </div>
        </section>

        <div className="grid grid-cols-2 gap-4 lg:grid-cols-4">
          <Stat label="Ofensiva atual" value={`🔥 ${data.currentStreak} ${data.currentStreak === 1 ? 'dia' : 'dias'}`} hint={`Recorde: ${data.longestStreak} ${data.longestStreak === 1 ? 'dia' : 'dias'}`} />
          <Stat label="Nesta semana" value={formatMinutes(data.weekMinutes)} />
          <Stat label="Neste mês" value={formatMinutes(data.monthMinutes)} />
          <Stat label="Total" value={formatMinutes(data.totalMinutes)} />
        </div>

        <section className="rounded-2xl bg-surface p-6 shadow-sm ring-1 ring-slate-200">
          <h2 className="text-lg font-semibold text-slate-900">🏛️ No hall da fama</h2>
          <div className="mt-3 flex flex-wrap gap-3 text-sm">
            <span className="rounded-xl bg-slate-100 px-4 py-2">
              👑 {data.firstTitle ?? '1º lugar'}: <strong>{data.firsts}x</strong>
            </span>
            <span className="rounded-xl bg-slate-100 px-4 py-2">
              🐢 {data.lastTitle ?? 'Último lugar'}: <strong>{data.lasts}x</strong>
            </span>
            {data.firstStreak >= 2 && (
              <span className="rounded-xl bg-amber-100 px-4 py-2 font-semibold text-amber-800 dark:bg-amber-500/20 dark:text-[#fcd34d]">
                🔥 {data.firstStreak} semanas seguidas em 1º
              </span>
            )}
          </div>
        </section>

        <section className="rounded-2xl bg-surface p-6 shadow-sm ring-1 ring-slate-200">
          <h2 className="text-lg font-semibold text-slate-900">🏆 Conquistas ({data.achievements.length})</h2>
          {data.achievements.length === 0 ? (
            <p className="mt-2 text-sm text-slate-500">Nenhuma conquista ainda.</p>
          ) : (
            <ul className="mt-3 grid gap-3 sm:grid-cols-2 lg:grid-cols-3">
              {data.achievements.map((a) => (
                <li key={a.code} className="flex items-center gap-3 rounded-xl bg-amber-50 px-3 py-2 ring-1 ring-amber-200 dark:bg-amber-400/10 dark:ring-amber-400/30" title={a.description}>
                  <span className="text-2xl" aria-hidden>{achievementIcon(a.icon)}</span>
                  <div className="min-w-0">
                    <p className="truncate text-sm font-semibold text-amber-900 dark:text-amber-100">{a.title}</p>
                    <p className="truncate text-xs text-amber-700 dark:text-amber-300">em {formatDate(a.unlockedAt.slice(0, 10))}</p>
                  </div>
                </li>
              ))}
            </ul>
          )}
        </section>
      </div>
    </Page>
  )
}
