import { useEffect, useState } from 'react'
import { TOGGLE_TIMER_EVENT } from '../components/layout/KeyboardShortcuts'
import { goalService } from '../services/goalService'
import type { Goal } from '../types'
import { formatMinutes } from '../utils/formatters'
import { inputClass, labelClass, primaryButtonClass, secondaryButtonClass } from '../components/common/Modal'
import { useTimer } from './TimerContext'
import {
  displayMs,
  focusMinutesToLog,
  formatClock,
  hasProgress,
  phaseDurationMs,
  phaseElapsedMs,
  phaseLabels,
  totalFocusMs,
  type PomodoroSettings,
} from './timerLogic'

/** Botao flutuante + painel do cronometro/Pomodoro, disponivel em todas as paginas. */
export default function TimerWidget() {
  const timer = useTimer()
  const { state, now, settings } = timer
  const [open, setOpen] = useState(false)
  const active = hasProgress(state, now)
  const isBreak = state.phase !== 'focus'
  const clock = formatClock(displayMs(state, now, settings))

  // Atalho T (KeyboardShortcuts)
  useEffect(() => {
    const toggle = () => setOpen((v) => !v)
    window.addEventListener(TOGGLE_TIMER_EVENT, toggle)
    return () => window.removeEventListener(TOGGLE_TIMER_EVENT, toggle)
  }, [])

  useEffect(() => {
    if (!open) return
    const onKeyDown = (event: KeyboardEvent) => event.key === 'Escape' && setOpen(false)
    document.addEventListener('keydown', onKeyDown)
    return () => document.removeEventListener('keydown', onKeyDown)
  }, [open])

  return (
    <div className="fixed right-4 bottom-[calc(5rem+env(safe-area-inset-bottom))] z-40 flex flex-col items-end gap-3 md:bottom-6">
      {open && <TimerPanel onClose={() => setOpen(false)} />}

      <button
        type="button"
        onClick={() => setOpen((v) => !v)}
        aria-expanded={open}
        aria-label={open ? 'Fechar cronômetro' : active ? `Cronômetro: ${clock}` : 'Abrir cronômetro / Pomodoro'}
        className={`flex items-center gap-2 rounded-full px-4 py-3 text-sm font-semibold text-white shadow-lg transition hover:scale-105 ${
          isBreak && active ? 'bg-emerald-600' : 'bg-ig-gradient'
        }`}
      >
        <span aria-hidden>{state.mode === 'pomodoro' ? '🍅' : '⏱️'}</span>
        {active ? (
          <span className="font-mono tabular-nums">
            {!state.running && '⏸ '}
            {clock}
          </span>
        ) : (
          <span className="hidden sm:inline">Cronômetro</span>
        )}
      </button>
    </div>
  )
}

function TimerPanel({ onClose }: { onClose: () => void }) {
  const timer = useTimer()
  const { state, now, settings } = timer
  const [goals, setGoals] = useState<Goal[] | null>(null)
  const [showSettings, setShowSettings] = useState(false)
  const active = hasProgress(state, now)
  const focusMs = totalFocusMs(state, now)
  const isPomodoro = state.mode === 'pomodoro'

  useEffect(() => {
    let cancelled = false
    goalService
      .list()
      .then((all) => !cancelled && setGoals(all.filter((g) => g.status !== 'CONCLUIDA')))
      .catch(() => !cancelled && setGoals([]))
    return () => {
      cancelled = true
    }
  }, [])

  const duration = phaseDurationMs(state, settings)
  const progress = isPomodoro ? Math.min(1, phaseElapsedMs(state, now) / duration) : 0

  return (
    <section
      aria-label="Cronômetro de estudo"
      className="w-[min(22rem,calc(100vw-2rem))] rounded-2xl border border-slate-200 bg-surface p-5 shadow-2xl"
    >
      <div className="mb-4 flex items-center justify-between">
        <h2 className="font-semibold text-slate-900">Sessão de estudo</h2>
        <button type="button" onClick={onClose} className="rounded p-1 text-slate-400 hover:text-slate-700" aria-label="Fechar">
          ✕
        </button>
      </div>

      <div role="tablist" aria-label="Modo" className="mb-4 grid grid-cols-2 gap-1 rounded-lg bg-slate-100 p-1 text-sm">
        {(['pomodoro', 'stopwatch'] as const).map((mode) => (
          <button
            key={mode}
            type="button"
            role="tab"
            aria-selected={state.mode === mode}
            disabled={active && state.mode !== mode}
            title={active && state.mode !== mode ? 'Conclua ou descarte a sessão atual para trocar' : undefined}
            onClick={() => timer.setMode(mode)}
            className={`rounded-md px-3 py-1.5 font-medium transition disabled:cursor-not-allowed disabled:opacity-50 ${
              state.mode === mode ? 'bg-surface text-slate-900 shadow-sm' : 'text-slate-500'
            }`}
          >
            {mode === 'pomodoro' ? '🍅 Pomodoro' : '⏱️ Livre'}
          </button>
        ))}
      </div>

      <label className={labelClass} htmlFor="timer-goal">Meta (opcional)</label>
      <select
        id="timer-goal"
        className={inputClass}
        value={state.goalId ?? ''}
        onChange={(e) => timer.setGoalId(e.target.value ? Number(e.target.value) : null)}
      >
        <option value="">Escolher ao registrar</option>
        {goals?.map((g) => (
          <option key={g.id} value={g.id}>
            {g.title}
          </option>
        ))}
      </select>

      <div className="my-5 text-center">
        {isPomodoro && (
          <p className={`text-xs font-semibold tracking-wide uppercase ${state.phase === 'focus' ? 'text-ig-pink' : 'text-emerald-600 dark:text-emerald-400'}`}>
            {state.awaitingNextFocus ? 'Pausa encerrada' : phaseLabels[state.phase]}
          </p>
        )}
        <p className="font-mono text-5xl font-bold text-slate-900 tabular-nums" aria-live="off">
          {formatClock(displayMs(state, now, settings))}
        </p>
        {isPomodoro && (
          <div className="mx-auto mt-3 h-1.5 w-full overflow-hidden rounded-full bg-slate-100">
            <div
              className={`h-full rounded-full transition-[width] ${state.phase === 'focus' ? 'bg-ig-gradient' : 'bg-emerald-500'}`}
              style={{ width: `${progress * 100}%` }}
            />
          </div>
        )}
        <p className="mt-3 text-xs text-slate-500">
          Foco nesta sessão: <strong className="text-slate-700">{formatMinutes(Math.round(focusMs / 60000))}</strong>
          {isPomodoro && state.completedPomodoros > 0 && <> · {'🍅'.repeat(Math.min(state.completedPomodoros, 8))}</>}
        </p>
      </div>

      <div className="flex flex-wrap gap-2">
        {state.running ? (
          <button type="button" className={`${secondaryButtonClass} flex-1`} onClick={timer.pause}>
            ⏸ Pausar
          </button>
        ) : (
          <button type="button" className={`${primaryButtonClass} flex-1`} onClick={timer.start}>
            ▶ {state.awaitingNextFocus ? 'Próximo foco' : active ? 'Continuar' : 'Iniciar'}
          </button>
        )}
        {isPomodoro && state.phase !== 'focus' && (
          <button type="button" className={secondaryButtonClass} onClick={timer.skipBreak}>
            Pular pausa
          </button>
        )}
      </div>

      {active && (
        <div className="mt-2 flex gap-2">
          <button
            type="button"
            className={`${primaryButtonClass} flex-1`}
            onClick={() => {
              timer.finishAndLog()
              onClose()
            }}
            disabled={focusMs < 1000}
          >
            Concluir e registrar ({formatMinutes(Math.max(1, focusMinutesToLog(state, now) - timer.loggedMinutes))})
          </button>
          <button
            type="button"
            className="rounded-lg px-3 text-sm font-medium text-red-600 hover:bg-red-50 dark:text-red-400 dark:hover:bg-red-500/10"
            onClick={() => {
              if (window.confirm('Descartar o tempo desta sessão sem registrar?')) timer.discard()
            }}
          >
            Descartar
          </button>
        </div>
      )}

      {isPomodoro && (
        <div className="mt-4 border-t border-slate-200 pt-3">
          <button
            type="button"
            className="text-xs font-medium text-brand-link hover:underline"
            onClick={() => setShowSettings((v) => !v)}
            aria-expanded={showSettings}
          >
            {showSettings ? 'Ocultar ajustes' : `⚙️ Ajustes (${settings.focusMinutes}/${settings.shortBreakMinutes}/${settings.longBreakMinutes} min)`}
          </button>
          {showSettings && (
            <>
              <SettingsForm settings={settings} onSave={timer.updateSettings} />
              <label className="mt-3 flex items-center gap-2 text-xs text-slate-600">
                <input type="checkbox" checked={timer.autoLog} onChange={(e) => timer.setAutoLog(e.target.checked)} />
                Abrir o registro sozinho ao fim de cada foco
              </label>
            </>
          )}
        </div>
      )}
    </section>
  )
}

function SettingsForm({ settings, onSave }: { settings: PomodoroSettings; onSave: (s: PomodoroSettings) => void }) {
  const fields: { key: keyof PomodoroSettings; label: string; max: number }[] = [
    { key: 'focusMinutes', label: 'Foco (min)', max: 180 },
    { key: 'shortBreakMinutes', label: 'Pausa curta', max: 60 },
    { key: 'longBreakMinutes', label: 'Pausa longa', max: 120 },
    { key: 'cyclesBeforeLongBreak', label: 'Focos até a longa', max: 12 },
  ]

  return (
    <div className="mt-3 grid grid-cols-2 gap-3">
      {fields.map((field) => (
        <label key={field.key} className="text-xs font-medium text-slate-600">
          {field.label}
          <input
            type="number"
            min={1}
            max={field.max}
            className={inputClass}
            value={settings[field.key]}
            onChange={(e) => {
              const value = Math.round(Number(e.target.value))
              if (value >= 1 && value <= field.max) onSave({ ...settings, [field.key]: value })
            }}
          />
        </label>
      ))}
      <p className="col-span-2 text-xs text-slate-500">Só as pausas não contam como tempo de estudo.</p>
    </div>
  )
}
