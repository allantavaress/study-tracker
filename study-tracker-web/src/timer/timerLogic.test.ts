import { describe, expect, it } from 'vitest'
import {
  DEFAULT_SETTINGS,
  displayMs,
  focusMinutesToLog,
  formatClock,
  initialTimerState,
  parseStoredSettings,
  parseStoredState,
  pause,
  skipBreak,
  start,
  tick,
  totalFocusMs,
} from './timerLogic'

const MIN = 60_000
const T0 = 1_700_000_000_000

describe('cronômetro livre', () => {
  it('conta o tempo, pausa sem contar e continua', () => {
    let s = start(initialTimerState('stopwatch'), T0)
    expect(displayMs(s, T0 + 10 * MIN, DEFAULT_SETTINGS)).toBe(10 * MIN)

    s = pause(s, T0 + 10 * MIN)
    // 1 hora parado nao conta
    expect(displayMs(s, T0 + 70 * MIN, DEFAULT_SETTINGS)).toBe(10 * MIN)

    s = start(s, T0 + 70 * MIN)
    expect(totalFocusMs(s, T0 + 75 * MIN)).toBe(15 * MIN)
    expect(focusMinutesToLog(s, T0 + 75 * MIN)).toBe(15)
  })

  it('nunca troca de fase sozinho', () => {
    const s = start(initialTimerState('stopwatch'), T0)
    const result = tick(s, T0 + 10 * 60 * MIN, DEFAULT_SETTINGS)
    expect(result.events).toEqual([])
    expect(result.state).toBe(s)
  })

  it('registra no mínimo 1 minuto e arredonda', () => {
    const s = start(initialTimerState('stopwatch'), T0)
    expect(focusMinutesToLog(s, T0 + 10_000)).toBe(1)
    expect(focusMinutesToLog(s, T0 + 29.6 * MIN)).toBe(30)
  })
})

describe('Pomodoro', () => {
  it('mostra o tempo restante do foco', () => {
    const s = start(initialTimerState('pomodoro'), T0)
    expect(displayMs(s, T0 + 5 * MIN, DEFAULT_SETTINGS)).toBe(20 * MIN)
  })

  it('ao fim do foco entra na pausa sozinho, e a pausa não conta como estudo', () => {
    const s = start(initialTimerState('pomodoro'), T0)
    const { state, events } = tick(s, T0 + 27 * MIN, DEFAULT_SETTINGS)

    expect(events).toEqual([{ type: 'focusEnded', nextPhase: 'shortBreak', completedPomodoros: 1 }])
    expect(state.phase).toBe('shortBreak')
    expect(state.running).toBe(true)
    // 2 min ja dentro da pausa de 5
    expect(displayMs(state, T0 + 27 * MIN, DEFAULT_SETTINGS)).toBe(3 * MIN)
    expect(totalFocusMs(state, T0 + 27 * MIN)).toBe(25 * MIN)
  })

  it('ao fim da pausa para e espera o próximo foco', () => {
    const s = start(initialTimerState('pomodoro'), T0)
    const { state, events } = tick(s, T0 + 40 * MIN, DEFAULT_SETTINGS)

    expect(events.map((e) => e.type)).toEqual(['focusEnded', 'breakEnded'])
    expect(state.phase).toBe('focus')
    expect(state.running).toBe(false)
    expect(state.awaitingNextFocus).toBe(true)
    expect(totalFocusMs(state, T0 + 90 * MIN)).toBe(25 * MIN)
  })

  it('a cada 4 focos a pausa é longa', () => {
    let s = initialTimerState('pomodoro')
    let now = T0
    for (let i = 1; i <= 4; i++) {
      s = start(s, now)
      now += 25 * MIN
      const result = tick(s, now, DEFAULT_SETTINGS)
      s = result.state
      expect(result.events[0]).toMatchObject({ type: 'focusEnded', nextPhase: i === 4 ? 'longBreak' : 'shortBreak' })
      s = skipBreak(s, now)
      s = pause(s, now)
    }
    expect(s.completedPomodoros).toBe(4)
    expect(totalFocusMs(s, now)).toBe(100 * MIN)
  })

  it('pular a pausa já começa o próximo foco', () => {
    const s = tick(start(initialTimerState('pomodoro'), T0), T0 + 25 * MIN, DEFAULT_SETTINGS).state
    const skipped = skipBreak(s, T0 + 26 * MIN)
    expect(skipped.phase).toBe('focus')
    expect(skipped.running).toBe(true)
    expect(totalFocusMs(skipped, T0 + 36 * MIN)).toBe(35 * MIN)
  })

  it('respeita os ajustes personalizados', () => {
    const settings = { ...DEFAULT_SETTINGS, focusMinutes: 50 }
    const s = start(initialTimerState('pomodoro'), T0)
    expect(tick(s, T0 + 30 * MIN, settings).events).toEqual([])
    expect(tick(s, T0 + 50 * MIN, settings).events).toHaveLength(1)
  })
})

describe('formatClock', () => {
  it.each([
    [0, '00:00'],
    [59_999, '00:59'],
    [125_000, '02:05'],
    [3_725_000, '1:02:05'],
    [-5, '00:00'],
  ])('%i ms -> %s', (ms, expected) => {
    expect(formatClock(ms)).toBe(expected)
  })
})

describe('estado salvo no navegador', () => {
  it('recupera um estado válido', () => {
    const s = start(initialTimerState('pomodoro', 7), T0)
    expect(parseStoredState(JSON.stringify(s))).toEqual(s)
  })

  it('descarta lixo e valores inválidos', () => {
    expect(parseStoredState(null)).toBeNull()
    expect(parseStoredState('{nao json')).toBeNull()
    expect(parseStoredState(JSON.stringify({ mode: 'outro', phase: 'focus' }))).toBeNull()
    const fixed = parseStoredState(JSON.stringify({ mode: 'stopwatch', phase: 'focus', running: true, phaseElapsedMs: -50 }))
    expect(fixed).toMatchObject({ running: false, phaseElapsedMs: 0 }) // "rodando" sem horario de inicio
  })

  it('ajustes fora do limite voltam ao padrão', () => {
    expect(parseStoredSettings(JSON.stringify({ focusMinutes: 0, shortBreakMinutes: 10, longBreakMinutes: 999 }))).toEqual({
      ...DEFAULT_SETTINGS,
      shortBreakMinutes: 10,
    })
    expect(parseStoredSettings('lixo')).toEqual(DEFAULT_SETTINGS)
  })
})
