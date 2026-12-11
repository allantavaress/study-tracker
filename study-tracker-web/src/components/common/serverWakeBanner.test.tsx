import { act, render, screen } from '@testing-library/react'
import { AxiosError, type InternalAxiosRequestConfig } from 'axios'
import { afterEach, beforeEach, describe, expect, it, vi } from 'vitest'
import { pingClient, resetWakeState, waitUntilAwake } from '../../api/serverWake'
import ServerWakeBanner from './ServerWakeBanner'

beforeEach(() => {
  vi.useFakeTimers()
  resetWakeState()
})
afterEach(() => vi.useRealTimers())

describe('ServerWakeBanner', () => {
  it('aparece enquanto o servidor acorda, conta o tempo e some quando ele responde', async () => {
    let wake!: () => void
    pingClient.defaults.adapter = (config: InternalAxiosRequestConfig) =>
      new Promise((resolve, reject) => {
        wake = () => resolve({ data: {}, status: 200, statusText: 'OK', headers: {}, config })
        setTimeout(() => reject(new AxiosError('timeout', 'ECONNABORTED', config)), 60_000)
      })

    render(<ServerWakeBanner />)
    expect(screen.queryByRole('status')).not.toBeInTheDocument()

    act(() => void waitUntilAwake('/api'))
    expect(screen.getByRole('status')).toHaveTextContent('O servidor está acordando')

    await act(() => vi.advanceTimersByTimeAsync(5_000))
    expect(screen.getByRole('status')).toHaveTextContent('(5s)')

    await act(async () => wake())
    expect(screen.queryByRole('status')).not.toBeInTheDocument()
  })
})
