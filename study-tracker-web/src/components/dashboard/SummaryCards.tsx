import type { Dashboard } from '../../types'
import { formatMinutes } from '../../utils/formatters'

type Tone = 'blue' | 'violet' | 'emerald'

const tones: Record<Tone, string> = {
  blue: 'bg-sky-100 text-sky-700 dark:bg-sky-400/15 dark:text-[#7dd3fc]',
  violet: 'bg-violet-100 text-violet-700 dark:bg-violet-400/15 dark:text-[#c4b5fd]',
  emerald: 'bg-emerald-100 text-emerald-700 dark:bg-emerald-400/15 dark:text-[#6ee7b7]',
}

interface StatProps {
  label: string
  value: string
  hint?: string
  icon: string
  tone: Tone
}

function Stat({ label, value, hint, icon, tone }: StatProps) {
  return (
    <div className="card-lift flex flex-col rounded-2xl bg-surface p-5 shadow-sm ring-1 ring-slate-200">
      <div className="flex items-center justify-between gap-2">
        <p className="text-sm font-medium text-slate-500">{label}</p>
        <span aria-hidden className={`flex h-9 w-9 items-center justify-center rounded-xl text-lg ${tones[tone]}`}>
          {icon}
        </span>
      </div>
      <p className="mt-3 text-3xl font-bold tracking-tight text-slate-900 tabular-nums">{value}</p>
      {hint && <p className="mt-auto pt-1 text-xs text-slate-500">{hint}</p>}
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
        icon="⏱️"
        tone="blue"
      />
      <Stat
        label="Estudado na semana"
        value={formatMinutes(data.studiedMinutesWeek)}
        hint={`${data.questionsWeek} questões resolvidas`}
        icon="📈"
        tone="violet"
      />
      <Stat
        label="Metas concluídas"
        value={String(data.completedGoals)}
        hint={`${data.activeGoals.length} em andamento`}
        icon="🎯"
        tone="emerald"
      />
    </>
  )
}
