import { apiClient } from '../api/apiClient'
import type { ImportResult, Page, StudyLog, StudyLogCreated, StudyLogFilters, StudyLogRequest } from '../types'

export type ExportFormat = 'json' | 'csv-logs' | 'csv-goals'

export const studyLogService = {
  async list(filters: StudyLogFilters = {}): Promise<Page<StudyLog>> {
    // Remove filtros vazios para nao enviar "?goalId=&category=".
    const params = Object.fromEntries(
      Object.entries(filters).filter(([, value]) => value !== undefined && value !== ''),
    )
    const { data } = await apiClient.get<Page<StudyLog>>('/study-logs', { params })
    return data
  },

  async create(request: StudyLogRequest): Promise<StudyLogCreated> {
    const { data } = await apiClient.post<StudyLogCreated>('/study-logs', request)
    return data
  },

  async remove(id: number): Promise<void> {
    await apiClient.delete(`/study-logs/${id}`)
  },

  /** Restaura um backup JSON. replace=true apaga as metas e registros atuais antes. */
  async importData(backup: unknown, replace: boolean): Promise<ImportResult> {
    const { data } = await apiClient.post<ImportResult>('/import', backup, { params: { replace }, timeout: 120000 })
    return data
  },

  /** Baixa o backup do historico (RF08). */
  async exportData(format: ExportFormat): Promise<void> {
    const params =
      format === 'json'
        ? { format: 'json' }
        : { format: 'csv', type: format === 'csv-goals' ? 'goals' : 'logs' }
    const response = await apiClient.get<Blob>('/export', { params, responseType: 'blob' })

    const extension = format === 'json' ? 'json' : 'csv'
    const suffix = format === 'csv-goals' ? '-metas' : format === 'csv-logs' ? '-sessoes' : ''
    const filename = `study-tracker${suffix}-${new Date().toISOString().slice(0, 10)}.${extension}`

    const url = URL.createObjectURL(response.data)
    const link = document.createElement('a')
    link.href = url
    link.download = filename
    document.body.appendChild(link)
    link.click()
    link.remove()
    URL.revokeObjectURL(url)
  },
}
