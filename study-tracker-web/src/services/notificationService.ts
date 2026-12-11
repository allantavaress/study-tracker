import { apiClient } from '../api/apiClient'
import type { AppNotification, PushStatus } from '../types'

export const notificationService = {
  async unread(): Promise<AppNotification[]> {
    const { data } = await apiClient.get<AppNotification[]>('/notifications/unread')
    return data
  },

  async markRead(upToId: number): Promise<void> {
    await apiClient.post('/notifications/read', { upToId })
  },

  async pushStatus(): Promise<PushStatus> {
    const { data } = await apiClient.get<PushStatus>('/push/public-key')
    return data
  },

  async subscribe(subscription: PushSubscriptionJSON): Promise<void> {
    await apiClient.post('/push/subscribe', subscription)
  },

  async unsubscribe(endpoint: string): Promise<void> {
    await apiClient.post('/push/unsubscribe', { endpoint })
  },

  async sendTest(): Promise<{ devices: number }> {
    const { data } = await apiClient.post<{ devices: number }>('/push/test')
    return data
  },
}
