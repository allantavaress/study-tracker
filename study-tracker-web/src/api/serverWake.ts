import axios, { type AxiosError } from 'axios'

/**
 * A API no plano gratuito do Render "dorme" depois de um tempo sem uso e leva alguns minutos para acordar.
 * Quando uma chamada falha por isso, o app passa a esperar o servidor (consultando um endpoint leve)
 * e mostra um aviso; ao acordar, as chamadas seguem normalmente.
 */

export type WakeStatus = 'awake' | 'waking' | 'failed'

/** Endpoint público e leve usado para saber se a API já responde. */
const PING_PATH = '/auth/config'
const PING_TIMEOUT_MS = 10_000
const PING_INTERVAL_MS = 3_000
/** Desiste depois disso (a API costuma levar ~3,5 min para subir). */
export const MAX_WAIT_MS = 6 * 60_000

/** Cliente separado (sem os interceptors do apiClient) só para o ping. */
export const pingClient = axios.create()

let status: WakeStatus = 'awake'
let since: number | null = null
let pending: Promise<boolean> | null = null
const listeners = new Set<() => void>()

function setStatus(next: WakeStatus) {
  status = next
  since = next === 'waking' ? Date.now() : since
  listeners.forEach((listener) => listener())
}

export function getWakeStatus(): WakeStatus {
  return status
}

/** Quando começou a espera atual (ms desde a época), ou null. */
export function getWakingSince(): number | null {
  return status === 'waking' ? since : null
}

export function subscribeWakeStatus(listener: () => void): () => void {
  listeners.add(listener)
  return () => listeners.delete(listener)
}

/**
 * Falha típica de servidor dormindo: sem resposta (tempo esgotado ou conexão recusada) ou
 * 502/503/504 do proxy enquanto a aplicação sobe. Cancelamentos não contam.
 */
export function isWakeError(error: unknown): boolean {
  if (!axios.isAxiosError(error) || axios.isCancel(error)) return false
  const err = error as AxiosError
  if (!err.response) return err.code !== 'ERR_CANCELED'
  return [502, 503, 504].includes(err.response.status)
}

const sleep = (ms: number) => new Promise((resolve) => setTimeout(resolve, ms))

/**
 * Espera a API responder. Várias chamadas ao mesmo tempo compartilham a mesma espera.
 * @returns true quando a API respondeu; false se desistiu depois de MAX_WAIT_MS
 */
export function waitUntilAwake(baseURL: string): Promise<boolean> {
  if (pending) return pending
  setStatus('waking')
  const startedAt = Date.now()
  pending = (async () => {
    while (Date.now() - startedAt < MAX_WAIT_MS) {
      try {
        await pingClient.get(`${baseURL}${PING_PATH}`, { timeout: PING_TIMEOUT_MS })
        setStatus('awake')
        return true
      } catch (error) {
        // Respondeu com outro erro (401, 404...): o servidor está de pé
        if (axios.isAxiosError(error) && error.response && !isWakeError(error)) {
          setStatus('awake')
          return true
        }
        await sleep(PING_INTERVAL_MS)
      }
    }
    setStatus('failed')
    return false
  })().finally(() => {
    pending = null
  })
  return pending
}

/** Uma resposta chegou: se o app tinha desistido de esperar, volta ao normal. */
export function markAwake(): void {
  if (status === 'failed') setStatus('awake')
}

/** Só para testes. */
export function resetWakeState(): void {
  status = 'awake'
  since = null
  pending = null
  listeners.forEach((listener) => listener())
}
