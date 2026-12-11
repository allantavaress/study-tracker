import { apiClient } from '../api/apiClient'
import type { Schedule, ScheduleRequest } from '../types'

export const scheduleService = {
  /** null quando o usuário ainda não criou um cronograma (a API responde 204). */
  async get(): Promise<Schedule | null> {
    const response = await apiClient.get<Schedule | ''>('/schedule')
    return response.status === 204 || !response.data ? null : response.data
  },

  async save(request: ScheduleRequest): Promise<Schedule> {
    const { data } = await apiClient.put<Schedule>('/schedule', request)
    return data
  },

  async remove(): Promise<void> {
    await apiClient.delete('/schedule')
  },

  /** Sequencial: conclui ou pula a matéria da vez. */
  async advance(): Promise<Schedule> {
    const { data } = await apiClient.post<Schedule>('/schedule/advance')
    return data
  },

  /** Sequencial: volta para a matéria anterior. */
  async back(): Promise<Schedule> {
    const { data } = await apiClient.post<Schedule>('/schedule/back')
    return data
  },
}

export const dayNames = ['Segunda', 'Terça', 'Quarta', 'Quinta', 'Sexta', 'Sábado', 'Domingo']
export const dayShortNames = ['Seg', 'Ter', 'Qua', 'Qui', 'Sex', 'Sáb', 'Dom']
