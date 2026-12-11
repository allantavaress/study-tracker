import { useState } from 'react'
import { useApiData } from '../../hooks'
import { progressService } from '../../services/progressService'
import type { StatsOverview } from '../../types'
import { formatDate, formatMinutes } from '../../utils/formatters'
import { BarList, ChartCard, ColumnChart, LineChart, type Point } from './Charts'

const ranges = [
  { weeks: 4, label: '4 semanas' },
  { weeks: 12, label: '12 semanas' },
  { weeks: 26, label: '6 meses' },
]

const shortDate = (iso: string) => {
  const [, m, d] = iso.split('-')
  return `${d}/${m}`
}

export function weekPoints(data: StatsOverview): { hours: Point[]; accuracy: Point[] } {
  const hours = data.weeks.map((w) => ({
    label: shortDate(w.from),
    fullLabel: `Semana de ${formatDate(w.from)}`,
    value: w.minutes,
    display: formatMinutes(w.minutes),
  }))
  const accuracy = data.weeks.map((w) => ({
    label: shortDate(w.from),
    fullLabel: `Semana de ${formatDate(w.from)}`,
    value: w.accuracy,
    display: w.accuracy === null ? 'Sem questões' : `${w.accuracy}%`,
    detail: w.questions ? `${w.right} de ${w.questions} questões` : undefined,
  }))
  return { hours, accuracy }
}

/** Gráficos de evolução no Histórico: horas por semana, % de acerto e matérias. */
export default function EvolutionSection() {
  const [weeks, setWeeks] = useState(12)
  const { data, loading } = useApiData(() => progressService.overview(weeks), [weeks], 'overview')

  if (!data) {
    return loading ? <div className="mb-6 h-64 animate-pulse rounded-2xl bg-slate-100" aria-label="Carregando gráficos" /> : null
  }
  const { hours, accuracy } = weekPoints(data)
  const categories = data.categories.slice(0, 8).map((c) => ({
    label: c.category,
    fullLabel: c.category,
    value: c.minutes,
    display: formatMinutes(c.minutes),
    detail: c.questions ? `${c.questions} questões` : undefined,
  }))
  const hasQuestions = data.totalQuestions > 0

  return (
    <section aria-label="Sua evolução" className={`mb-6 space-y-4 transition-opacity ${loading ? 'opacity-60' : ''}`}>
      <div className="flex flex-wrap items-center justify-between gap-3">
        <h2 className="text-lg font-semibold text-slate-900">📈 Sua evolução</h2>
        <div className="flex gap-1 rounded-xl bg-slate-100 p-1 print:hidden" role="group" aria-label="Período dos gráficos">
          {ranges.map((r) => (
            <button
              key={r.weeks}
              type="button"
              aria-pressed={weeks === r.weeks}
              onClick={() => setWeeks(r.weeks)}
              className={`rounded-lg px-3 py-1 text-sm font-medium ${weeks === r.weeks ? 'bg-surface text-slate-900 shadow-sm' : 'text-slate-500 hover:text-slate-900'}`}
            >
              {r.label}
            </button>
          ))}
        </div>
      </div>

      <div className="grid gap-4 lg:grid-cols-2">
        <ChartCard
          title="Horas estudadas por semana"
          subtitle={`Total: ${formatMinutes(data.totalMinutes)}`}
          points={hours}
          valueHeader="Horas"
        >
          <ColumnChart points={hours} unit={60} tick={(v) => `${Math.round((v / 60) * 10) / 10}h`} />
        </ChartCard>
        <ChartCard
          title="Acerto nas questões por semana"
          subtitle={hasQuestions ? `No período: ${data.accuracy}% (${data.totalRight} de ${data.totalQuestions})` : 'Registre questões feitas e certas para ver aqui.'}
          points={accuracy}
          valueHeader="Acerto"
        >
          {hasQuestions ? (
            <LineChart points={accuracy} />
          ) : (
            <p className="py-16 text-center text-sm text-slate-500">Nenhuma questão registrada no período.</p>
          )}
        </ChartCard>
      </div>

      {categories.length > 0 && (
        <ChartCard title="Tempo por matéria" subtitle="Categorias das suas metas, no período" points={categories} valueHeader="Tempo">
          <BarList points={categories} />
        </ChartCard>
      )}
    </section>
  )
}
