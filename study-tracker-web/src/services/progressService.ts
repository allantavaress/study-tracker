import { apiClient } from '../api/apiClient'
import type { MockExam, MockExamPayload, Reviews, StatsOverview } from '../types'

/** Revisões espaçadas, simulados e gráficos de evolução. */
export const progressService = {
  async reviews(): Promise<Reviews> {
    const { data } = await apiClient.get<Reviews>('/reviews')
    return data
  },

  async scheduleReviews(studyLogId: number): Promise<Reviews> {
    const { data } = await apiClient.post<Reviews>(`/reviews/from-log/${studyLogId}`)
    return data
  },

  async reviewDone(id: number): Promise<Reviews> {
    const { data } = await apiClient.post<Reviews>(`/reviews/${id}/done`)
    return data
  },

  async mockExams(): Promise<MockExam[]> {
    const { data } = await apiClient.get<MockExam[]>('/mock-exams')
    return data
  },

  async createMockExam(payload: MockExamPayload): Promise<MockExam> {
    const { data } = await apiClient.post<MockExam>('/mock-exams', payload)
    return data
  },

  async updateMockExam(id: number, payload: MockExamPayload): Promise<MockExam> {
    const { data } = await apiClient.put<MockExam>(`/mock-exams/${id}`, payload)
    return data
  },

  async deleteMockExam(id: number): Promise<void> {
    await apiClient.delete(`/mock-exams/${id}`)
  },

  async overview(weeks = 12): Promise<StatsOverview> {
    const { data } = await apiClient.get<StatsOverview>('/stats/overview', { params: { weeks } })
    return data
  },
}
