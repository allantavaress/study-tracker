import { apiClient } from '../api/apiClient'
import type { Achievement, Dashboard } from '../types'

export const dashboardService = {
  async get(): Promise<Dashboard> {
    const { data } = await apiClient.get<Dashboard>('/dashboard')
    return data
  },

  async listAchievements(): Promise<Achievement[]> {
    const { data } = await apiClient.get<Achievement[]>('/achievements')
    return data
  },
}
