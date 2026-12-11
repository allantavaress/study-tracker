import { afterEach, beforeEach, describe, expect, it, vi } from 'vitest'
import { notificationService } from '../services/notificationService'
import { disablePush, enablePush, pushSupported } from './push'

vi.mock('../services/notificationService', () => ({
  notificationService: { subscribe: vi.fn(), unsubscribe: vi.fn() },
}))
const mocked = vi.mocked(notificationService)

const subscriptionJson = { endpoint: 'https://fcm.googleapis.com/fcm/send/x', keys: { p256dh: 'p', auth: 'a' } }
const fakeSub = { endpoint: subscriptionJson.endpoint, toJSON: () => subscriptionJson, unsubscribe: vi.fn() }
const pushManager = { getSubscription: vi.fn(), subscribe: vi.fn() }
const registration = { pushManager }

beforeEach(() => {
  vi.resetAllMocks()
  vi.stubGlobal('PushManager', function PushManager() {})
  vi.stubGlobal('Notification', { requestPermission: vi.fn().mockResolvedValue('granted'), permission: 'default' })
  Object.defineProperty(navigator, 'serviceWorker', {
    configurable: true,
    value: {
      getRegistration: vi.fn().mockResolvedValue(registration),
      register: vi.fn().mockResolvedValue(registration),
      ready: Promise.resolve(registration),
    },
  })
})
afterEach(() => vi.unstubAllGlobals())

describe('push', () => {
  it('inscreve o navegador com a chave do servidor e registra na API', async () => {
    expect(pushSupported()).toBe(true)
    pushManager.getSubscription.mockResolvedValue(null)
    pushManager.subscribe.mockResolvedValue(fakeSub)

    await enablePush('BAEC') // base64url de [4, 1, 2]
    const options = pushManager.subscribe.mock.calls[0][0]
    expect(options.userVisibleOnly).toBe(true)
    expect(Array.from(options.applicationServerKey as Uint8Array)).toEqual([4, 1, 2])
    expect(mocked.subscribe).toHaveBeenCalledWith(subscriptionJson)
  })

  it('permissão negada vira erro explicativo', async () => {
    vi.stubGlobal('Notification', { requestPermission: vi.fn().mockResolvedValue('denied') })
    await expect(enablePush('BAEC')).rejects.toThrow(/Permissão negada/)
    expect(mocked.subscribe).not.toHaveBeenCalled()
  })

  it('desativar cancela na API e no navegador', async () => {
    pushManager.getSubscription.mockResolvedValue(fakeSub)
    await disablePush()
    expect(mocked.unsubscribe).toHaveBeenCalledWith(subscriptionJson.endpoint)
    expect(fakeSub.unsubscribe).toHaveBeenCalled()
  })
})
