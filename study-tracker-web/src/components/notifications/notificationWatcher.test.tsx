import { render, screen, waitFor } from '@testing-library/react'
import { beforeEach, describe, expect, it, vi } from 'vitest'
import { AppProvider } from '../../context/AppContext'
import { notificationService } from '../../services/notificationService'
import NotificationWatcher from './NotificationWatcher'

vi.mock('../../services/notificationService', () => ({
  notificationService: { unread: vi.fn(), markRead: vi.fn() },
}))
const mocked = vi.mocked(notificationService)

beforeEach(() => vi.resetAllMocks())

describe('NotificationWatcher', () => {
  it('mostra os avisos não lidos e marca como lidos', async () => {
    mocked.unread.mockResolvedValue([
      { id: 7, message: 'Jonas te ultrapassou no ranking da semana! Agora está 15min à sua frente.', createdAt: '' },
      { id: 9, message: '🎉 O grupo bateu a meta da semana: 30h!', createdAt: '' },
    ])
    mocked.markRead.mockResolvedValue()
    render(
      <AppProvider>
        <NotificationWatcher />
      </AppProvider>,
    )
    expect(await screen.findByText(/Jonas te ultrapassou/)).toBeInTheDocument()
    expect(screen.getByText(/O grupo bateu a meta/)).toBeInTheDocument()
    expect(mocked.markRead).toHaveBeenCalledWith(9)
  })

  it('sem avisos, não marca nada', async () => {
    mocked.unread.mockResolvedValue([])
    render(
      <AppProvider>
        <NotificationWatcher />
      </AppProvider>,
    )
    await waitFor(() => expect(mocked.unread).toHaveBeenCalled())
    expect(mocked.markRead).not.toHaveBeenCalled()
  })
})
