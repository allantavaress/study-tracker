import { apiClient } from '../api/apiClient'
import type { Ranking, RankingPeriod } from '../types'

export const rankingService = {
  async getRanking(period: RankingPeriod = 'WEEK'): Promise<Ranking> {
    const { data } = await apiClient.get<Ranking>('/ranking', { params: { period } })
    return data
  },
}
