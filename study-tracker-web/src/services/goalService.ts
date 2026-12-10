import { apiClient } from '../api/apiClient'
import type { Goal, GoalRequest, GoalStatus, GoalUpdateRequest } from '../types'

export const goalService = {
  async list(status?: GoalStatus): Promise<Goal[]> {
    const { data } = await apiClient.get<Goal[]>('/goals', { params: status ? { status } : undefined })
    return data
  },

  async create(request: GoalRequest): Promise<Goal> {
    const { data } = await apiClient.post<Goal>('/goals', request)
    return data
  },

  async update(id: number, request: GoalUpdateRequest): Promise<Goal> {
    const { data } = await apiClient.put<Goal>(`/goals/${id}`, request)
    return data
  },

  async updateStatus(id: number, status: GoalStatus): Promise<Goal> {
    const { data } = await apiClient.patch<Goal>(`/goals/${id}/status`, { status })
    return data
  },

  async remove(id: number): Promise<void> {
    await apiClient.delete(`/goals/${id}`)
  },
}
