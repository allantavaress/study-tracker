import { useState } from 'react'
import { Link } from 'react-router-dom'
import { EmptyState, ErrorState, LoadingState } from '../components/common/StateViews'
import { Page } from '../components/layout/PageContainer'
import HallOfFame from '../components/ranking/HallOfFame'
import { GroupGoalBar, PositionChange } from '../components/ranking/RankingExtras'
import { useAuth } from '../context/AuthContext'
import { useApiData } from '../hooks'
import { rankingService } from '../services/rankingService'
import type { Ranking, RankingEntry, RankingPeriod } from '../types'
import { formatDate, formatMinutes } from '../utils/formatters'

const periods: { value: RankingPeriod; label: string }[] = [
  { value: 'WEEK', label: 'Semana' },
  { value: 'MONTH', label: 'Mês' },
  { value: 'ALL', label: 'Total' },
]

const periodNames: Record<RankingPeriod, string> = { WEEK: 'a semana', MONTH: 'o mês', ALL: 'o ranking geral' }

const medals = ['🥇', '🥈', '🥉']
const podiumStyles = [
  'bg-amber-50 ring-amber-300 dark:bg-amber-500/10 dark:ring-amber-500/40',
  'bg-slate-100 ring-slate-300 dark:bg-slate-400/10 dark:ring-slate-400/40',
  'bg-orange-50 ring-orange-300 dark:bg-orange-500/10 dark:ring-orange-500/40',
]

/** Frase motivacional a partir do campo "me" (apresentacao; os numeros vem da API). */
export function motivation(ranking: Ranking): string | null {
  const { me, entries, period } = ranking
  if (!me) return null
  if (me.gapToLeader === 0) return `Você lidera ${periodNames[period]}! 🏆`
  const above = [...entries].reverse().find((e) => e.position < me.position)
  if (!above) return null
  if (me.gapToNext === 0) return `Você está empatado com ${above.name} em minutos. A ofensiva desempata!`
  return `Faltam ${formatMinutes(me.gapToNext)} para ultrapassar ${above.name}.`
}

/** Título do 1º (coroa) ou do último lugar, escolhido pelo admin. */
export function TitleBadge({ entry, onGradient = false }: { entry: RankingEntry; onGradient?: boolean }) {
  if (!entry.title) return null
  const first = entry.position === 1
  const style = onGradient
    ? 'bg-white/20 text-white'
    : first
      ? 'bg-amber-100 text-amber-800 dark:bg-amber-500/20 dark:text-amber-300'
      : 'bg-[#e5e7eb] text-[#374151] dark:bg-white/10 dark:text-[#e5e5e5]'
  return (
    <span
      data-testid="ranking-title"
      className={`inline-flex items-center gap-1 rounded-full px-2.5 py-0.5 text-xs font-semibold ${style}`}
      title={first ? 'Título do 1º lugar' : 'Título do último lugar'}
    >
      <span aria-hidden>{first ? '👑' : '🐢'}</span>
      {entry.title}
    </span>
  )
}

function Streak({ value }: { value: number }) {
  return (
    <span className="whitespace-nowrap text-sm text-slate-500" title="Ofensiva atual">
      <span aria-hidden>{value > 0 ? '🔥' : '💤'} </span>
      {value} {value === 1 ? 'dia' : 'dias'}
    </span>
  )
}

function PodiumCard({ entry }: { entry: RankingEntry }) {
  const index = Math.min(entry.position, 3) - 1
  return (
    <li
      data-testid="podium-entry"
      className={`flex flex-col items-center gap-1 rounded-2xl p-5 text-center ring-1 ${
        entry.isCurrentUser ? 'bg-ig-gradient text-white ring-transparent' : podiumStyles[index]
      }`}
      aria-current={entry.isCurrentUser ? 'true' : undefined}
    >
      <span className="flex items-center gap-1">
        <span className="text-4xl" aria-label={`${entry.position}º lugar`}>{medals[index]}</span>
        <PositionChange entry={entry} onGradient={entry.isCurrentUser} />
      </span>
      <span className="font-semibold">{entry.name}{entry.isCurrentUser && ' (você)'}</span>
      <TitleBadge entry={entry} onGradient={entry.isCurrentUser} />
      <span className="text-2xl font-bold">{formatMinutes(entry.minutes)}</span>
      <span className={entry.isCurrentUser ? 'text-sm text-white/90' : ''}>
        {entry.isCurrentUser ? `🔥 ${entry.currentStreak} dias` : <Streak value={entry.currentStreak} />}
      </span>
    </li>
  )
}

function ListRow({ entry }: { entry: RankingEntry }) {
  return (
    <li
      data-testid="list-entry"
      className={`flex items-center gap-4 rounded-xl px-4 py-3 ${
        entry.isCurrentUser ? 'bg-ig-gradient text-white' : 'bg-surface ring-1 ring-slate-200'
      }`}
      aria-current={entry.isCurrentUser ? 'true' : undefined}
    >
      <span className="flex w-12 flex-col items-center leading-tight">
        <span className="font-bold">{entry.position}º</span>
        <PositionChange entry={entry} onGradient={entry.isCurrentUser} />
      </span>
      <span className="flex flex-1 flex-wrap items-center gap-2 font-medium">
        <span>{entry.name}{entry.isCurrentUser && ' (você)'}</span>
        <TitleBadge entry={entry} onGradient={entry.isCurrentUser} />
      </span>
      <span className="font-semibold">{formatMinutes(entry.minutes)}</span>
      {entry.isCurrentUser ? <span className="text-sm">🔥 {entry.currentStreak}</span> : <Streak value={entry.currentStreak} />}
    </li>
  )
}

export default function RankingPage() {
  const { user } = useAuth()
  const [period, setPeriod] = useState<RankingPeriod>('WEEK')
  // Servidor dormindo: o aviso global (ServerWakeBanner) cuida disso
  const { data, loading, error, reload } = useApiData(() => rankingService.getRanking(period), [period], 'ranking')

  const selector = (
    <div role="group" aria-label="Período" className="inline-flex rounded-xl bg-slate-100 p-1">
      {periods.map((p) => (
        <button
          key={p.value}
          type="button"
          aria-pressed={period === p.value}
          onClick={() => setPeriod(p.value)}
          className={`rounded-lg px-4 py-1.5 text-sm font-medium transition ${
            period === p.value ? 'bg-surface text-brand-link shadow-sm' : 'text-slate-600'
          }`}
        >
          {p.label}
        </button>
      ))}
    </div>
  )

  const actions = (
    <div className="flex flex-wrap items-center gap-2">
      {selector}
      {user?.admin && (
        <Link
          to="/ranking/gerenciar"
          className="rounded-xl px-3 py-2 text-sm font-medium text-brand-link ring-1 ring-slate-200 hover:bg-slate-100"
        >
          ⚙️ Gerenciar
        </Link>
      )}
    </div>
  )

  const subtitle =
    data && data.period === period && data.from && data.to
      ? `De ${formatDate(data.from)} a ${formatDate(data.to)}`
      : 'Quanto cada um estudou — nunca o quê.'

  let content
  if (loading && (!data || data.period !== period)) {
    content = <LoadingState label="Carregando ranking…" />
  } else if (error && !data) {
    content = <ErrorState message={error} onRetry={reload} />
  } else if (!data || data.entries.length === 0) {
    content = (
      <div className="space-y-6">
        <EmptyState title="Ninguém no ranking ainda" description="Assim que alguém registrar estudo, o placar aparece aqui." />
        <HallOfFame />
      </div>
    )
  } else {
    const podium = data.entries.slice(0, 3)
    const rest = data.entries.slice(3)
    const message = motivation(data)
    content = (
      <div className="space-y-6">
        {!data.me && (
          <p className="rounded-xl bg-slate-100 px-4 py-3 text-center text-sm text-slate-600">
            Você não está participando deste ranking no momento.
          </p>
        )}
        {data.groupGoal && <GroupGoalBar goal={data.groupGoal} />}
        {message && (
          <p className="rounded-xl bg-brand-50 px-4 py-3 text-center font-medium text-brand-link">{message}</p>
        )}
        <ol className="grid grid-cols-1 gap-4 sm:grid-cols-3" aria-label="Pódio">
          {podium.map((entry) => <PodiumCard key={entry.userId} entry={entry} />)}
        </ol>
        {rest.length > 0 && (
          <ol className="space-y-2" aria-label="Demais posições">
            {rest.map((entry) => <ListRow key={entry.userId} entry={entry} />)}
          </ol>
        )}
        <HallOfFame />
      </div>
    )
  }

  return (
    <Page title="Ranking" subtitle={subtitle} actions={actions}>
      {content}
    </Page>
  )
}
