import { AxiosError, type AxiosResponse, type InternalAxiosRequestConfig } from 'axios'
import { afterEach, beforeEach, describe, expect, it, vi } from 'vitest'
import { apiClient, getErrorMessage } from './apiClient'
import { MAX_WAIT_MS, getWakeStatus, isWakeError, pingClient, resetWakeState } from './serverWake'

type Handler = (config: InternalAxiosRequestConfig) => Promise<AxiosResponse>

const ok = (config: InternalAxiosRequestConfig, data: unknown = {}): AxiosResponse => ({
  data,
  status: 200,
  statusText: 'OK',
  headers: {},
  config,
})
const timeout = (config: InternalAxiosRequestConfig) =>
  Promise.reject(new AxiosError('timeout of 15000ms exceeded', 'ECONNABORTED', config))
const httpError = (config: InternalAxiosRequestConfig, status: number) =>
  Promise.reject(
    new AxiosError('erro', 'ERR_BAD_RESPONSE', config, null, { ...ok(config), status, data: { message: `erro ${status}` } }),
  )

let api: ReturnType<typeof vi.fn<Handler>>
let ping: ReturnType<typeof vi.fn<Handler>>

beforeEach(() => {
  vi.useFakeTimers()
  resetWakeState()
  localStorage.clear()
  api = vi.fn<Handler>()
  ping = vi.fn<Handler>()
  apiClient.defaults.adapter = api
  pingClient.defaults.adapter = ping
})
afterEach(() => vi.useRealTimers())

describe('servidor dormindo', () => {
  it('leitura: espera o servidor acordar e repete sozinha', async () => {
    api.mockImplementationOnce(timeout).mockImplementation(async (c) => ok(c, { goals: 2 }))
    ping.mockImplementationOnce(timeout).mockImplementationOnce((c) => httpError(c, 503)).mockImplementation(async (c) => ok(c))

    const request = apiClient.get('/goals')
    await vi.advanceTimersByTimeAsync(0)
    expect(getWakeStatus()).toBe('waking')

    await vi.advanceTimersByTimeAsync(10_000)
    await expect(request).resolves.toMatchObject({ data: { goals: 2 } })
    expect(getWakeStatus()).toBe('awake')
    expect(api).toHaveBeenCalledTimes(2)
    expect(ping).toHaveBeenCalledTimes(3)
    expect(ping.mock.calls[0][0].url).toBe('/api/auth/config')
  })

  it('gravação: não repete sozinha e avisa para conferir', async () => {
    api.mockImplementation(timeout)
    ping.mockImplementation(async (c) => ok(c))

    const request = apiClient.post('/study-logs', { topic: 'x' }).catch((e: unknown) => e)
    await vi.advanceTimersByTimeAsync(0)
    const error = await request
    expect(api).toHaveBeenCalledTimes(1)
    expect(getErrorMessage(error)).toMatch(/servidor estava acordando/)
  })

  it('com o servidor acordando, novas chamadas esperam antes de sair', async () => {
    api.mockImplementationOnce(timeout).mockImplementation(async (c) => ok(c))
    let wake!: () => void
    ping.mockImplementation((c) => new Promise((resolve) => (wake = () => resolve(ok(c)))))

    const first = apiClient.get('/dashboard')
    await vi.advanceTimersByTimeAsync(0)
    const second = apiClient.post('/study-logs', {})
    await vi.advanceTimersByTimeAsync(0)
    expect(api).toHaveBeenCalledTimes(1) // a gravação ainda não saiu

    wake()
    await expect(second).resolves.toBeDefined()
    await expect(first).resolves.toBeDefined()
    expect(api).toHaveBeenCalledTimes(3)
  })

  it('erros normais da API não contam como servidor dormindo', async () => {
    api.mockImplementation((c) => httpError(c, 400))
    await expect(apiClient.get('/goals')).rejects.toBeInstanceOf(AxiosError)
    expect(ping).not.toHaveBeenCalled()
    expect(getWakeStatus()).toBe('awake')
    expect(isWakeError(new AxiosError('x', 'ERR_CANCELED'))).toBe(false)
  })

  it('desiste depois do limite e volta ao normal quando algo responde', async () => {
    api.mockImplementationOnce(timeout)
    ping.mockImplementation(timeout)

    const request = apiClient.get('/goals').catch((e: unknown) => e)
    await vi.advanceTimersByTimeAsync(MAX_WAIT_MS + 5_000)
    expect(getErrorMessage(await request)).toMatch(/Não foi possível conectar/)
    expect(getWakeStatus()).toBe('failed')

    api.mockImplementation(async (c) => ok(c))
    await apiClient.get('/goals')
    expect(getWakeStatus()).toBe('awake')
  })
})
