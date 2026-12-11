import { apiClient } from '../api/apiClient'
import type { ChallengeMetric, ChallengeWeek, Profile, Reactions } from '../types'

/** Desafios da semana, reações no ranking e perfil dos participantes. */
export const socialService = {
  async challenges(): Promise<ChallengeWeek> {
    const { data } = await apiClient.get<ChallengeWeek>('/challenges')
    return data
  },

  /** Admin: [semana atual, próxima semana] */
  async adminChallenges(): Promise<ChallengeWeek[]> {
    const { data } = await apiClient.get<ChallengeWeek[]>('/admin/challenges')
    return data
  },

  async createChallenge(payload: { title: string; metric: ChallengeMetric; target: number; nextWeek: boolean }): Promise<ChallengeWeek[]> {
    const { data } = await apiClient.post<ChallengeWeek[]>('/admin/challenges', payload)
    return data
  },

  async deleteChallenge(id: number): Promise<ChallengeWeek[]> {
    const { data } = await apiClient.delete<ChallengeWeek[]>(`/admin/challenges/${id}`)
    return data
  },

  async reactions(): Promise<Reactions> {
    const { data } = await apiClient.get<Reactions>('/ranking/reactions')
    return data
  },

  /** Dá a reação, ou tira se já tinha dado hoje */
  async react(toUserId: number, emoji: string): Promise<Reactions> {
    const { data } = await apiClient.post<Reactions>('/ranking/reactions', { toUserId, emoji })
    return data
  },

  async profile(userId: number): Promise<Profile> {
    const { data } = await apiClient.get<Profile>(`/ranking/users/${userId}/profile`)
    return data
  },
}
