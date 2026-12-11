import { useState } from 'react'
import { Link } from 'react-router-dom'
import { useApp } from '../../context/AppContext'
import { useApiData } from '../../hooks'
import { scheduleService } from '../../services/scheduleService'
import { notificationsSupported } from '../../timer/alerts'
import { isoDayOfWeek } from '../../utils/scheduleReminder'

const weekdayLabels = ['segunda-feira', 'terça-feira', 'quarta-feira', 'quinta-feira', 'sexta-feira', 'sábado', 'domingo']

function todayLabel(today: string): string {
  return `Hoje é ${weekdayLabels[isoDayOfWeek(today) - 1]}.`
}

/** Card do dashboard: o que o cronograma pede hoje. Não aparece para quem não tem cronograma. */
export default function TodayScheduleCard() {
  const { openStudyLogForm } = useApp()
  const { data: schedule } = useApiData(() => scheduleService.get(), [], 'schedule')
  const [permission, setPermission] = useState<NotificationPermission | 'unsupported'>(() =>
    notificationsSupported() ? Notification.permission : 'unsupported',
  )

  if (!schedule) return null

  const sequential = schedule.mode === 'SEQUENCIAL'
  const entries = schedule.todayItems

  return (
    <section
      aria-label="Cronograma de hoje"
      className="mb-6 rounded-2xl bg-surface p-5 shadow-sm ring-1 ring-slate-200"
    >
      <div className="flex flex-wrap items-baseline justify-between gap-2">
        <h2 className="text-lg font-semibold text-slate-900">
          <span aria-hidden>{sequential ? '🔁 ' : '📅 '}</span>
          {sequential ? 'Matéria da vez' : 'Cronograma de hoje'}
        </h2>
        <Link to="/cronograma" className="text-sm font-medium text-brand-link hover:underline">
          Ver cronograma
        </Link>
      </div>

      {sequential ? null : (
        <p className="mt-1 text-sm text-slate-500">{todayLabel(schedule.today)}</p>
      )}

      {entries.length === 0 ? (
        <p className="mt-2 text-sm text-slate-500">Nada programado para hoje. Dia livre! 🎉</p>
      ) : (
        <ul className="mt-3 flex flex-wrap gap-2">
          {entries.map((entry) => (
            <li
              key={entry.itemId}
              className={`flex items-center gap-3 rounded-xl px-4 py-2 text-sm ring-1 ${
                entry.done
                  ? 'bg-emerald-50 text-emerald-800 ring-emerald-200 dark:bg-emerald-500/10 dark:text-emerald-200 dark:ring-emerald-500/30'
                  : 'bg-brand-50 text-slate-800 ring-brand-500/30'
              }`}
            >
              <span className="font-semibold">
                {entry.done && <span aria-label="feito">✓ </span>}
                {entry.subject}
              </span>
              {!entry.done && (
                <button
                  type="button"
                  className="text-xs font-semibold text-brand-link hover:underline"
                  onClick={() => openStudyLogForm(entry.goalId ?? undefined)}
                >
                  Registrar estudo
                </button>
              )}
            </li>
          ))}
        </ul>
      )}

      {permission === 'default' && (
        <button
          type="button"
          className="mt-3 text-xs font-semibold text-brand-link hover:underline"
          onClick={() => {
            if (!notificationsSupported()) return
            void Notification.requestPermission()
              .then(setPermission)
              .catch(() => undefined)
          }}
        >
          🔔 Avisar também por notificação quando o portal estiver em segundo plano
        </button>
      )}
    </section>
  )
}
