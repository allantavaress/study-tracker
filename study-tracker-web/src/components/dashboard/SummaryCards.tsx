import type { Dashboard } from '../../types'
import { formatMinutes } from '../../utils/formatters'

interface StatProps {
  label: string
  value: string
  hint?: string
}

function Stat({ label, value, hint }: StatProps) {
  return (
    <div className="rounded-2xl bg-surface p-5 shadow-sm ring-1 ring-slate-200">
      <p className="text-sm font-medium text-slate-500">{label}</p>
      <p className="mt-2 text-3xl font-bold text-slate-900">{value}</p>
      {hint && <p className="mt-1 text-xs text-slate-400">{hint}</p>}
    </div>
  )
}

export default function SummaryCards({ data }: { data: Dashboard }) {
  return (
    <>
      <Stat
        label="Estudado hoje"
        value={formatMinutes(data.studiedMinutesToday)}
        hint={`${data.questionsToday} questões resolvidas`}
      />
      <Stat
        label="Estudado na semana"
        value={formatMinutes(data.studiedMinutesWeek)}
        hint={`${data.questionsWeek} questões resolvidas`}
      />
      <Stat
        label="Metas concluídas"
        value={String(data.completedGoals)}
        hint={`${data.activeGoals.length} em andamento`}
      />
    </>
  )
}
