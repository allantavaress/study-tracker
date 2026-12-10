import { apiClient } from '../api/apiClient'
import type { Heatmap } from '../types'

export const statsService = {
  async heatmap(days = 365): Promise<Heatmap> {
    const { data } = await apiClient.get<Heatmap>('/stats/heatmap', { params: { days } })
    return data
  },
}
