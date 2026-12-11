import { createContext, useCallback, useContext, useEffect, useMemo, useRef, useState, type ReactNode } from 'react'
import { useApp } from '../context/AppContext'
import { useAuth } from '../context/AuthContext'
import { notify, playChime, requestNotificationPermission } from './alerts'
import {
  displayMs,
  focusMinutesToLog,
  formatClock,
  hasProgress,
  initialTimerState,
  parseStoredSettings,
  parseStoredState,
  pause as pauseTimer,
  phaseLabels,
  skipBreak as skipTimerBreak,
  start as startTimer,
  tick,
  totalFocusMs,
  type PomodoroSettings,
  type TimerMode,
  type TimerState,
} from './timerLogic'

interface TimerContextValue {
  state: TimerState
  now: number
  settings: PomodoroSettings
  start: () => void
  pause: () => void
  skipBreak: () => void
  setMode: (mode: TimerMode) => void
  setGoalId: (goalId: number | null) => void
  updateSettings: (settings: PomodoroSettings) => void
  /** Abre o formulario de registro com o tempo de foco medido; zera o timer quando o registro e salvo. */
  finishAndLog: () => void
  /** Minutos desta sessão que já viraram registro (o resto ainda falta registrar) */
  loggedMinutes: number
  /** Abrir o registro sozinho ao fim de cada foco do Pomodoro */
  autoLog: boolean
  setAutoLog: (on: boolean) => void
  discard: () => void
}

const TimerContext = createContext<TimerContextValue | null>(null)

// eslint-disable-next-line react-refresh/only-export-components
export function useTimer(): TimerContextValue {
  const context = useContext(TimerContext)
  if (!context) throw new Error('useTimer deve ser usado dentro de <TimerProvider>')
  return context
}

function readStorage(key: string): string | null {
  try {
    return localStorage.getItem(key)
  } catch {
    return null
  }
}

function writeStorage(key: string, value: string | null): void {
  try {
    if (value === null) localStorage.removeItem(key)
    else localStorage.setItem(key, value)
  } catch {
    /* armazenamento indisponivel */
  }
}

export function TimerProvider({ children }: { children: ReactNode }) {
  const { user } = useAuth()
  const { openStudyLogForm, showToast } = useApp()
  // Cada conta tem o proprio timer salvo no navegador
  const stateKey = `studytracker.timer.${user?.id ?? 'anon'}`
  const settingsKey = 'studytracker.pomodoro-settings'

  const [settings, setSettings] = useState<PomodoroSettings>(() => parseStoredSettings(readStorage(settingsKey)))
  const [now, setNow] = useState(() => Date.now())
  const [state, setState] = useState<TimerState>(
    () => tick(parseStoredState(readStorage(stateKey)) ?? initialTimerState(), Date.now(), settings).state,
  )

  const settingsRef = useRef(settings)
  settingsRef.current = settings

  // Minutos já registrados nesta sessão (ao fim de cada foco), para não registrar duas vezes
  const loggedKey = `${stateKey}.logged`
  const [loggedMinutes, setLoggedMinutes] = useState(() => Number(readStorage(loggedKey)) || 0)
  useEffect(() => {
    writeStorage(loggedKey, String(loggedMinutes))
  }, [loggedKey, loggedMinutes])

  const autoLogKey = 'studytracker.timer.autolog'
  const [autoLog, setAutoLogState] = useState(() => readStorage(autoLogKey) !== 'off')
  const setAutoLog = useCallback((on: boolean) => {
    setAutoLogState(on)
    writeStorage(autoLogKey, on ? 'on' : 'off')
  }, [])

  // Persiste a cada mudanca (sobrevive a recarregar a pagina ou fechar a aba)
  useEffect(() => {
    writeStorage(stateKey, JSON.stringify(state))
  }, [state, stateKey])

  // Relogio: 4x por segundo enquanto roda, para o display nao "pular" segundos
  useEffect(() => {
    if (!state.running) return
    const id = window.setInterval(() => setNow(Date.now()), 250)
    return () => window.clearInterval(id)
  }, [state.running])

  // Troca de fase do Pomodoro + avisos
  useEffect(() => {
    if (!state.running || state.mode !== 'pomodoro') return
    const result = tick(state, now, settingsRef.current)
    if (result.events.length === 0) return
    setState(result.state)
    const last = result.events[result.events.length - 1]!
    playChime()
    if (last.type === 'focusEnded') {
      const isLong = last.nextPhase === 'longBreak'
      const message = `Pomodoro ${last.completedPomodoros} concluído! Hora de uma ${isLong ? 'pausa longa' : 'pausa'}.`
      showToast({ variant: 'celebrate', message })
      notify('Foco concluído 🍅', message)
      // Já abre o registro com o tempo do foco (a pausa segue correndo)
      const total = Math.round(totalFocusMs(result.state, now) / 60_000)
      const minutes = total - loggedMinutes
      if (autoLog && minutes >= 1) {
        openStudyLogForm(result.state.goalId ?? undefined, {
          durationMinutes: minutes,
          onSaved: () => setLoggedMinutes(total),
        })
      }
    } else {
      showToast({ variant: 'success', message: 'Pausa encerrada. Bora para o próximo foco?' })
      notify('Pausa encerrada', 'Bora para o próximo foco?')
    }
  }, [now, state, showToast, openStudyLogForm, loggedMinutes, autoLog])

  // Tempo restante no titulo da aba
  useEffect(() => {
    const base = 'Study Tracker'
    if (!hasProgress(state, now)) {
      document.title = base
      return
    }
    const label = state.mode === 'pomodoro' ? phaseLabels[state.phase] : 'Estudando'
    const prefix = state.running ? '▶' : '⏸'
    document.title = `${prefix} ${formatClock(displayMs(state, now, settings))} · ${label} — ${base}`
    return () => {
      document.title = base
    }
  }, [state, now, settings])

  const start = useCallback(() => {
    const at = Date.now()
    if (state.mode === 'pomodoro') requestNotificationPermission()
    setNow(at)
    setState((current) => startTimer(current, at))
  }, [state.mode])

  const pause = useCallback(() => {
    const at = Date.now()
    setNow(at)
    setState((current) => pauseTimer(current, at))
  }, [])

  const skipBreak = useCallback(() => {
    const at = Date.now()
    setNow(at)
    setState((current) => skipTimerBreak(current, at))
  }, [])

  const setMode = useCallback((mode: TimerMode) => {
    setState((current) => {
      if (current.mode === mode) return current
      setLoggedMinutes(0)
      return initialTimerState(mode, current.goalId)
    })
  }, [])

  const setGoalId = useCallback((goalId: number | null) => {
    setState((current) => ({ ...current, goalId }))
  }, [])

  const updateSettings = useCallback(
    (next: PomodoroSettings) => {
      setSettings(next)
      writeStorage(settingsKey, JSON.stringify(next))
    },
    [settingsKey],
  )

  const discard = useCallback(() => {
    setLoggedMinutes(0)
    setState((current) => initialTimerState(current.mode, current.goalId))
  }, [])

  const finishAndLog = useCallback(() => {
    const at = Date.now()
    const paused = pauseTimer(state, at)
    setNow(at)
    setState(paused)
    openStudyLogForm(paused.goalId ?? undefined, {
      durationMinutes: Math.max(1, focusMinutesToLog(paused, at) - loggedMinutes),
      onSaved: () => {
        setLoggedMinutes(0)
        setState((current) => initialTimerState(current.mode, current.goalId))
      },
    })
  }, [state, openStudyLogForm, loggedMinutes])

  const value = useMemo<TimerContextValue>(
    () => ({ state, now, settings, start, pause, skipBreak, setMode, setGoalId, updateSettings, finishAndLog, discard, loggedMinutes, autoLog, setAutoLog }),
    [state, now, settings, start, pause, skipBreak, setMode, setGoalId, updateSettings, finishAndLog, discard, loggedMinutes, autoLog, setAutoLog],
  )

  return <TimerContext.Provider value={value}>{children}</TimerContext.Provider>
}
