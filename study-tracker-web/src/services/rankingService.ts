import { apiClient } from '../api/apiClient'
import type { HallOfFame, Ranking, RankingAdmin, RankingPeriod, TemporaryPassword } from '../types'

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

  /** Admin: gera uma senha provisória para quem esqueceu a sua */
  async resetPassword(userId: number): Promise<TemporaryPassword> {
    const { data } = await apiClient.post<TemporaryPassword>(`/admin/users/${userId}/reset-password`)
    return data
  },

  async getHallOfFame(): Promise<HallOfFame> {
    const { data } = await apiClient.get<HallOfFame>('/ranking/hall-of-fame')
    return data
  },

  /** Admin: meta semanal do grupo em minutos (null ou 0 = sem meta) */
  async setGroupGoal(minutes: number | null): Promise<RankingAdmin> {
    const { data } = await apiClient.put<RankingAdmin>('/admin/ranking/group-goal', { minutes })
    return data
  },
}
