import { useEffect, useState } from 'react'
import { getErrorMessage } from '../api/apiClient'
import { primaryButtonClass, secondaryButtonClass } from '../components/common/Modal'
import { EmptyState, ErrorState, LoadingState } from '../components/common/StateViews'
import { Page } from '../components/layout/PageContainer'
import ScheduleEditor from '../components/schedule/ScheduleEditor'
import { useApp } from '../context/AppContext'
import { useApiData } from '../hooks'
import { dayNames, dayShortNames, scheduleService } from '../services/scheduleService'
import type { Schedule, ScheduleEntry } from '../types'
import { formatDate } from '../utils/formatters'

type EntryState = 'done' | 'missed' | 'pending'

function entryState(entry: ScheduleEntry, date: string, today: string): EntryState {
  if (entry.done) return 'done'
  return date < today ? 'missed' : 'pending'
}

const stateStyles: Record<EntryState, string> = {
  done: 'bg-emerald-50 text-emerald-800 ring-emerald-200 dark:bg-emerald-500/10 dark:text-emerald-200 dark:ring-emerald-500/30',
  missed: 'bg-red-50 text-red-700 ring-red-200 dark:bg-red-500/10 dark:text-red-300 dark:ring-red-500/30',
  pending: 'bg-surface text-slate-700 ring-slate-200',
}

const stateLabels: Record<EntryState, string> = { done: 'feito', missed: 'não feito', pending: 'a fazer' }
const stateIcons: Record<EntryState, string> = { done: '✓', missed: '✕', pending: '•' }

/** Modo SEMANAL: a semana atual, dia a dia. */
function WeekView({ schedule }: { schedule: Schedule }) {
  const { openStudyLogForm } = useApp()
  return (
    <ol className="grid grid-cols-1 gap-3 sm:grid-cols-2 lg:grid-cols-7" aria-label="Semana">
      {schedule.week.map((day) => {
        const isToday = day.date === schedule.today
        return (
          <li
            key={day.date}
            data-testid="schedule-day"
            aria-current={isToday ? 'date' : undefined}
            className={`rounded-2xl p-3 ring-1 ${isToday ? 'bg-brand-50 ring-2 ring-brand-500' : 'bg-surface ring-slate-200'}`}
          >
            <p className="text-sm font-semibold text-slate-900">
              <span className="lg:hidden">{dayNames[day.dayOfWeek - 1]}</span>
              <span className="hidden lg:inline">{dayShortNames[day.dayOfWeek - 1]}</span>
              {isToday && <span className="ml-1 text-xs font-bold text-brand-link">hoje</span>}
            </p>
            <p className="text-xs text-slate-500">{formatDate(day.date).slice(0, 5)}</p>
            {day.entries.length === 0 ? (
              <p className="mt-3 text-xs text-slate-400">Livre</p>
            ) : (
              <ul className="mt-3 space-y-2">
                {day.entries.map((entry) => {
                  const state = entryState(entry, day.date, schedule.today)
                  return (
                    <li key={entry.itemId} className={`rounded-lg px-2 py-1.5 text-sm ring-1 ${stateStyles[state]}`}>
                      <span className="flex items-start justify-between gap-1">
                        <span className="font-medium">{entry.subject}</span>
                        <span aria-label={stateLabels[state]} title={stateLabels[state]}>
                          {stateIcons[state]}
                        </span>
                      </span>
                      {isToday && !entry.done && (
                        <button
                          type="button"
                          className="mt-1 text-xs font-semibold text-brand-link hover:underline"
                          onClick={() => openStudyLogForm(entry.goalId ?? undefined)}
                        >
                          Registrar estudo
                        </button>
                      )}
                    </li>
                  )
                })}
              </ul>
            )}
          </li>
        )
      })}
    </ol>
  )
}

/** Modo SEQUENCIAL: matéria da vez + fila. */
function QueueView({ schedule, onChange }: { schedule: Schedule; onChange: (s: Schedule) => void }) {
  const { openStudyLogForm, showToast } = useApp()
  const [busy, setBusy] = useState(false)
  const position = schedule.currentPosition ?? 0
  const current = schedule.items[position]
  const next = schedule.items[(position + 1) % schedule.items.length]

  async function run(action: () => Promise<Schedule>) {
    setBusy(true)
    try {
      onChange(await action())
    } catch (e) {
      showToast({ variant: 'error', message: getErrorMessage(e) })
    } finally {
      setBusy(false)
    }
  }

  return (
    <div className="grid grid-cols-1 gap-6 lg:grid-cols-3">
      <section className="rounded-2xl bg-ig-gradient p-6 text-white shadow-sm lg:col-span-2">
        <p className="text-sm font-medium text-white/90">Matéria da vez</p>
        <p className="mt-1 text-3xl font-extrabold" data-testid="current-subject">
          {current.subject}
        </p>
        {current.goalTitle && <p className="mt-1 text-sm text-white/90">Meta: {current.goalTitle}</p>}
        <p className="mt-3 text-sm text-white/90">
          Estude quando puder: ela só sai da vez quando você registrar um estudo dela.
          {schedule.items.length > 1 && <> Depois vem <strong>{next.subject}</strong>.</>}
        </p>
        <div className="mt-5 flex flex-wrap gap-2">
          <button
            type="button"
            className="rounded-lg bg-white px-4 py-2 text-sm font-semibold text-[#121212] shadow-sm hover:bg-white/90"
            onClick={() => openStudyLogForm(current.goalId ?? undefined)}
          >
            Registrar estudo
          </button>
          <button
            type="button"
            className="rounded-lg bg-white/20 px-4 py-2 text-sm font-semibold text-white ring-1 ring-white/50 hover:bg-white/30 disabled:opacity-60"
            disabled={busy}
            onClick={() => run(scheduleService.advance)}
          >
            Concluir / pular
          </button>
          <button
            type="button"
            className="rounded-lg px-4 py-2 text-sm font-semibold text-white/90 hover:bg-white/10 disabled:opacity-60"
            disabled={busy || (position === 0 && !schedule.completedCycles)}
            onClick={() => run(scheduleService.back)}
          >
            ← Voltar uma
          </button>
        </div>
      </section>

      <section>
        <div className="mb-3 flex items-baseline justify-between">
          <h2 className="text-lg font-semibold text-slate-900">Fila</h2>
          <span className="text-xs text-slate-500">
            {schedule.completedCycles ?? 0} {schedule.completedCycles === 1 ? 'volta completa' : 'voltas completas'}
          </span>
        </div>
        <ol className="space-y-2" aria-label="Fila de matérias">
          {schedule.items.map((item, index) => {
            const isCurrent = index === position
            const done = index < position
            return (
              <li
                key={item.id}
                data-testid="queue-item"
                aria-current={isCurrent ? 'step' : undefined}
                className={`flex items-center gap-3 rounded-xl px-4 py-2.5 text-sm ring-1 ${
                  isCurrent ? 'bg-brand-50 font-semibold text-brand-link ring-2 ring-brand-500' : 'bg-surface ring-slate-200'
                } ${done ? 'text-slate-400' : ''}`}
              >
                <span className="w-6 text-center">{done ? '✓' : `${index + 1}º`}</span>
                <span className="flex-1">{item.subject}</span>
                {isCurrent && <span className="text-xs">agora</span>}
              </li>
            )
          })}
        </ol>
      </section>
    </div>
  )
}

export default function SchedulePage() {
  const { notifyChange, showToast } = useApp()
  const { data, loading, error, reload } = useApiData(() => scheduleService.get(), [], 'schedule')
  const [editing, setEditing] = useState(false)
  const [local, setLocal] = useState<Schedule | null>(null)

  // Ações do sequencial devolvem o cronograma atualizado: mostra na hora, sem esperar recarregar.
  // Quando a API é consultada de novo (ex.: depois de registrar estudo), vale o dado novo.
  useEffect(() => setLocal(null), [data])
  const schedule = local ?? data

  function handleSaved() {
    setEditing(false)
    setLocal(null)
    showToast({ variant: 'success', message: 'Cronograma salvo.' })
    notifyChange()
  }

  async function handleDelete() {
    if (!window.confirm('Excluir o cronograma? Suas metas e sessões não são apagadas.')) return
    try {
      await scheduleService.remove()
      setLocal(null)
      showToast({ variant: 'success', message: 'Cronograma excluído.' })
      notifyChange()
    } catch (e) {
      showToast({ variant: 'error', message: getErrorMessage(e) })
    }
  }

  if (loading && !data) return <LoadingState label="Carregando cronograma…" />
  if (error && !data) return <ErrorState message={error} onRetry={reload} />

  if (editing || !schedule) {
    return (
      <Page title="Cronograma" subtitle="Opcional: organize o que estudar em cada dia ou em sequência.">
        {editing ? (
          <ScheduleEditor initial={schedule} onSaved={handleSaved} onCancel={() => setEditing(false)} />
        ) : (
          <EmptyState
            title="Você ainda não tem um cronograma"
            description="Escolha dias fixos para cada matéria ou uma sequência flexível que espera por você quando um dia não dá."
            action={
              <button type="button" className={primaryButtonClass} onClick={() => setEditing(true)}>
                Criar cronograma
              </button>
            }
          />
        )}
      </Page>
    )
  }

  const actions = (
    <>
      <button type="button" className={secondaryButtonClass} onClick={() => setEditing(true)}>
        Editar
      </button>
      <button type="button" className={`${secondaryButtonClass} text-red-600`} onClick={handleDelete}>
        Excluir
      </button>
    </>
  )

  return (
    <Page
      title="Cronograma"
      subtitle={schedule.mode === 'SEMANAL' ? 'Dias fixos: cada matéria no seu dia.' : 'Sequencial: uma matéria de cada vez, no seu ritmo.'}
      actions={actions}
    >
      {schedule.mode === 'SEMANAL' ? <WeekView schedule={schedule} /> : <QueueView schedule={schedule} onChange={setLocal} />}
    </Page>
  )
}
