import { apiClient } from '../api/apiClient'
import type { Ranking, RankingAdmin, RankingPeriod } from '../types'

export const rankingService = {
  async getRanking(period: RankingPeriod = 'WEEK'): Promise<Ranking> {
    const { data } = await apiClient.get<Ranking>('/ranking', { params: { period } })
    return data
  },

  async getAdmin(): Promise<RankingAdmin> {
    const { data } = await apiClient.get<RankingAdmin>('/admin/ranking')
    return data
  },

  async setTitles(firstTitle: string, lastTitle: string): Promise<RankingAdmin> {
    const { data } = await apiClient.put<RankingAdmin>('/admin/ranking/titles', { firstTitle, lastTitle })
    return data
  },

  async setMember(userId: number, inRanking: boolean): Promise<RankingAdmin> {
    const { data } = await apiClient.put<RankingAdmin>(`/admin/ranking/members/${userId}`, { inRanking })
    return data
  },
}
