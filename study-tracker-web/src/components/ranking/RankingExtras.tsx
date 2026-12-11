import type { GroupGoal, RankingEntry } from '../../types'
import { formatDate, formatMinutes } from '../../utils/formatters'

/** Seta de subiu/desceu desde ontem (nada quando não há com o que comparar). */
export function PositionChange({ entry, onGradient = false }: { entry: RankingEntry; onGradient?: boolean }) {
  const change = entry.positionChange
  if (change === null || change === undefined) return null
  const n = Math.abs(change)
  const label =
    change > 0
      ? `Subiu ${n} ${n === 1 ? 'posição' : 'posições'} desde ontem`
      : change < 0
        ? `Desceu ${n} ${n === 1 ? 'posição' : 'posições'} desde ontem`
        : 'Mesma posição de ontem'
  const color = onGradient
    ? 'text-white'
    : change > 0
      ? 'text-emerald-600 dark:text-[#34d399]'
      : change < 0
        ? 'text-red-600 dark:text-[#f87171]'
        : 'text-slate-400'
  return (
    <span data-testid="position-change" title={label} aria-label={label} className={`text-xs font-bold ${color}`}>
      {change > 0 ? `▲${n}` : change < 0 ? `▼${n}` : '–'}
    </span>
  )
}

/** Barra da meta semanal do grupo. */
export function GroupGoalBar({ goal }: { goal: GroupGoal }) {
  const percent = Math.min(100, Math.round((goal.totalMinutes / goal.targetMinutes) * 100))
  const done = goal.totalMinutes >= goal.targetMinutes
  const missing = goal.targetMinutes - goal.totalMinutes
  return (
    <section
      data-testid="group-goal"
      aria-label="Meta do grupo"
      className="rounded-2xl bg-surface p-4 shadow-sm ring-1 ring-slate-200"
    >
      <div className="flex flex-wrap items-baseline justify-between gap-2">
        <h2 className="font-semibold text-slate-900">🤝 Meta do grupo nesta semana</h2>
        <span className="text-sm text-slate-500">
          {formatDate(goal.from)} a {formatDate(goal.to)}
        </span>
      </div>
      <div
        className="mt-3 h-3 overflow-hidden rounded-full bg-slate-200"
        role="progressbar"
        aria-valuemin={0}
        aria-valuemax={100}
        aria-valuenow={percent}
        aria-label={`Meta do grupo: ${percent}%`}
      >
        <div className={`h-full rounded-full ${done ? 'bg-emerald-500' : 'bg-ig-gradient'}`} style={{ width: `${percent}%` }} />
      </div>
      <p className="mt-2 text-sm text-slate-600">
        {formatMinutes(goal.totalMinutes)} de {formatMinutes(goal.targetMinutes)} ({percent}%)
        {done ? ' — meta batida! 🎉' : ` — faltam ${formatMinutes(missing)} juntos.`}
      </p>
    </section>
  )
}
