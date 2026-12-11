import { useEffect, useState, type ReactNode } from 'react'
import type { Goal, GoalStatus } from '../../types'
import {
  formatDate,
  formatGoalValue,
  formatPercentage,
  metricLabels,
  statusLabels,
} from '../../utils/formatters'

const statusStyles: Record<GoalStatus, string> = {
  EM_ANDAMENTO: 'bg-indigo-50 text-indigo-700 dark:bg-indigo-400/15 dark:text-indigo-300',
  CONCLUIDA: 'bg-emerald-50 text-emerald-700 dark:bg-emerald-400/15 dark:text-emerald-300',
  PAUSADA: 'bg-slate-100 text-slate-600',
}

interface Props {
  goal: Goal
  showDetails?: boolean
  actions?: ReactNode
}

/** Barra de progresso individual da meta (porcentagem calculada pela API). */
export default function GoalProgressCard({ goal, showDetails = false, actions }: Props) {
  // Anima a barra de 0 ate o valor real ao montar / ao mudar o progresso.
  const [width, setWidth] = useState(0)
  useEffect(() => {
    const frame = requestAnimationFrame(() => setWidth(goal.progressPercentage))
    return () => cancelAnimationFrame(frame)
  }, [goal.progressPercentage])

  const done = goal.status === 'CONCLUIDA'

  return (
    <article className="card-lift rounded-2xl bg-surface p-5 shadow-sm ring-1 ring-slate-200">
      <div className="flex items-start justify-between gap-3">
        <div className="min-w-0">
          <h3 className="truncate font-semibold text-slate-900" title={goal.title}>
            {goal.title}
          </h3>
          <p className="mt-0.5 text-xs text-slate-500">
            {goal.category} · {metricLabels[goal.metricType]}
            {goal.deadline && ` · prazo ${formatDate(goal.deadline)}`}
          </p>
        </div>
        <span className={`shrink-0 rounded-full px-2.5 py-1 text-xs font-medium ${statusStyles[goal.status]}`}>
          {statusLabels[goal.status]}
        </span>
      </div>

      <div className="mt-4">
        <div className="mb-1 flex justify-between text-sm">
          <span className="text-slate-600">
            {formatGoalValue(goal.currentValue, goal.metricType)} de{' '}
            {formatGoalValue(goal.targetValue, goal.metricType)}
          </span>
          <span className="font-semibold text-slate-800">{formatPercentage(goal.progressPercentage)}</span>
        </div>
        <div
          className="h-3 overflow-hidden rounded-full bg-slate-100"
          role="progressbar"
          aria-valuenow={goal.progressPercentage}
          aria-valuemin={0}
          aria-valuemax={100}
          aria-label={`Progresso da meta ${goal.title}`}
        >
          <div
            className={`h-full rounded-full transition-[width] duration-700 ease-out ${
              done ? 'bg-emerald-500' : 'bg-ig-gradient'
            }`}
            style={{ width: `${width}%` }}
          />
        </div>
      </div>

      {showDetails && actions && <div className="mt-4 flex flex-wrap gap-2 border-t border-slate-100 pt-3">{actions}</div>}
    </article>
  )
}
