/**
 * Logica pura do cronometro/Pomodoro (sem React), baseada em horarios absolutos: o tempo continua
 * certo mesmo com a aba em segundo plano ou recarregada. So mede o tempo; o registro do estudo
 * continua sendo validado e processado pela API.
 */

export type TimerMode = 'stopwatch' | 'pomodoro'
export type Phase = 'focus' | 'shortBreak' | 'longBreak'

export interface PomodoroSettings {
  focusMinutes: number
  shortBreakMinutes: number
  longBreakMinutes: number
  /** Pomodoros de foco antes da pausa longa */
  cyclesBeforeLongBreak: number
}

export const DEFAULT_SETTINGS: PomodoroSettings = {
  focusMinutes: 25,
  shortBreakMinutes: 5,
  longBreakMinutes: 15,
  cyclesBeforeLongBreak: 4,
}

export interface TimerState {
  mode: TimerMode
  goalId: number | null
  phase: Phase
  running: boolean
  /** Inicio (epoch ms) do trecho em andamento da fase atual; null se parado */
  segmentStartedAt: number | null
  /** Tempo da fase atual acumulado antes do trecho em andamento */
  phaseElapsedMs: number
  /** Tempo de foco de fases ja encerradas */
  bankedFocusMs: number
  completedPomodoros: number
  /** Pausa do Pomodoro acabou: esperando a pessoa iniciar o proximo foco */
  awaitingNextFocus: boolean
}

export type TimerEvent =
  | { type: 'focusEnded'; nextPhase: 'shortBreak' | 'longBreak'; completedPomodoros: number }
  | { type: 'breakEnded' }

export function initialTimerState(mode: TimerMode = 'pomodoro', goalId: number | null = null): TimerState {
  return {
    mode,
    goalId,
    phase: 'focus',
    running: false,
    segmentStartedAt: null,
    phaseElapsedMs: 0,
    bankedFocusMs: 0,
    completedPomodoros: 0,
    awaitingNextFocus: false,
  }
}

export function phaseElapsedMs(state: TimerState, now: number): number {
  const running = state.running && state.segmentStartedAt !== null ? Math.max(0, now - state.segmentStartedAt) : 0
  return state.phaseElapsedMs + running
}

export function phaseDurationMs(state: TimerState, settings: PomodoroSettings): number {
  if (state.mode === 'stopwatch') return Number.POSITIVE_INFINITY
  const minutes =
    state.phase === 'focus'
      ? settings.focusMinutes
      : state.phase === 'shortBreak'
        ? settings.shortBreakMinutes
        : settings.longBreakMinutes
  return minutes * 60_000
}

/** Tempo restante da fase (Pomodoro) ou decorrido (cronometro livre), para exibir. */
export function displayMs(state: TimerState, now: number, settings: PomodoroSettings): number {
  const elapsed = phaseElapsedMs(state, now)
  if (state.mode === 'stopwatch') return elapsed
  return Math.max(0, phaseDurationMs(state, settings) - elapsed)
}

/** Todo o tempo de foco da sessao (pausas do Pomodoro nao contam). */
export function totalFocusMs(state: TimerState, now: number): number {
  return state.bankedFocusMs + (state.phase === 'focus' ? phaseElapsedMs(state, now) : 0)
}

/** Minutos a registrar (minimo 1, arredondado). */
export function focusMinutesToLog(state: TimerState, now: number): number {
  return Math.max(1, Math.round(totalFocusMs(state, now) / 60_000))
}

export function hasProgress(state: TimerState, now: number): boolean {
  return state.running || totalFocusMs(state, now) > 0 || state.completedPomodoros > 0
}

export function start(state: TimerState, now: number): TimerState {
  if (state.running) return state
  return { ...state, running: true, segmentStartedAt: now, awaitingNextFocus: false }
}

export function pause(state: TimerState, now: number): TimerState {
  if (!state.running) return state
  return { ...state, running: false, segmentStartedAt: null, phaseElapsedMs: phaseElapsedMs(state, now) }
}

/** Pula a pausa do Pomodoro e ja comeca o proximo foco. */
export function skipBreak(state: TimerState, now: number): TimerState {
  if (state.phase === 'focus') return state
  return { ...state, phase: 'focus', running: true, segmentStartedAt: now, phaseElapsedMs: 0, awaitingNextFocus: false }
}

/**
 * Avanca as fases do Pomodoro que ja terminaram. Pode avancar mais de uma (ex.: aba fechada por muito
 * tempo): foco -> pausa continua sozinha; ao fim da pausa o timer para e espera a pessoa.
 */
export function tick(
  state: TimerState,
  now: number,
  settings: PomodoroSettings,
): { state: TimerState; events: TimerEvent[] } {
  const events: TimerEvent[] = []
  let current = state

  while (current.mode === 'pomodoro' && current.running) {
    const duration = phaseDurationMs(current, settings)
    const elapsed = phaseElapsedMs(current, now)
    if (elapsed < duration) break

    const overflow = elapsed - duration
    if (current.phase === 'focus') {
      const completedPomodoros = current.completedPomodoros + 1
      const nextPhase =
        completedPomodoros % Math.max(1, settings.cyclesBeforeLongBreak) === 0 ? 'longBreak' : 'shortBreak'
      current = {
        ...current,
        phase: nextPhase,
        bankedFocusMs: current.bankedFocusMs + duration,
        completedPomodoros,
        phaseElapsedMs: 0,
        segmentStartedAt: now - overflow,
      }
      events.push({ type: 'focusEnded', nextPhase, completedPomodoros })
    } else {
      current = {
        ...current,
        phase: 'focus',
        running: false,
        segmentStartedAt: null,
        phaseElapsedMs: 0,
        awaitingNextFocus: true,
      }
      events.push({ type: 'breakEnded' })
    }
  }
  return { state: current, events }
}

/** 125000 -> "02:05"; com horas: "1:02:05". */
export function formatClock(ms: number): string {
  const totalSeconds = Math.floor(Math.max(0, ms) / 1000)
  const hours = Math.floor(totalSeconds / 3600)
  const minutes = Math.floor((totalSeconds % 3600) / 60)
  const seconds = totalSeconds % 60
  const mm = String(minutes).padStart(2, '0')
  const ss = String(seconds).padStart(2, '0')
  return hours > 0 ? `${hours}:${mm}:${ss}` : `${mm}:${ss}`
}

export const phaseLabels: Record<Phase, string> = {
  focus: 'Foco',
  shortBreak: 'Pausa curta',
  longBreak: 'Pausa longa',
}

/** Le um estado salvo, descartando o que estiver corrompido. */
export function parseStoredState(raw: string | null): TimerState | null {
  if (!raw) return null
  try {
    const value = JSON.parse(raw) as Partial<TimerState>
    if (value.mode !== 'stopwatch' && value.mode !== 'pomodoro') return null
    if (value.phase !== 'focus' && value.phase !== 'shortBreak' && value.phase !== 'longBreak') return null
    const base = initialTimerState(value.mode)
    return {
      ...base,
      goalId: typeof value.goalId === 'number' ? value.goalId : null,
      phase: value.phase,
      running: value.running === true && typeof value.segmentStartedAt === 'number',
      segmentStartedAt: typeof value.segmentStartedAt === 'number' ? value.segmentStartedAt : null,
      phaseElapsedMs: Math.max(0, Number(value.phaseElapsedMs) || 0),
      bankedFocusMs: Math.max(0, Number(value.bankedFocusMs) || 0),
      completedPomodoros: Math.max(0, Math.floor(Number(value.completedPomodoros) || 0)),
      awaitingNextFocus: value.awaitingNextFocus === true,
    }
  } catch {
    return null
  }
}

export function parseStoredSettings(raw: string | null): PomodoroSettings {
  if (!raw) return DEFAULT_SETTINGS
  try {
    const value = JSON.parse(raw) as Partial<PomodoroSettings>
    const clamp = (n: unknown, min: number, max: number, fallback: number) => {
      const num = Math.round(Number(n))
      return Number.isFinite(num) && num >= min && num <= max ? num : fallback
    }
    return {
      focusMinutes: clamp(value.focusMinutes, 1, 180, DEFAULT_SETTINGS.focusMinutes),
      shortBreakMinutes: clamp(value.shortBreakMinutes, 1, 60, DEFAULT_SETTINGS.shortBreakMinutes),
      longBreakMinutes: clamp(value.longBreakMinutes, 1, 120, DEFAULT_SETTINGS.longBreakMinutes),
      cyclesBeforeLongBreak: clamp(value.cyclesBeforeLongBreak, 1, 12, DEFAULT_SETTINGS.cyclesBeforeLongBreak),
    }
  } catch {
    return DEFAULT_SETTINGS
  }
}
