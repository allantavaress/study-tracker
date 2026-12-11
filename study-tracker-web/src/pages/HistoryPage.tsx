import { useMemo, useState } from 'react'
import { getErrorMessage } from '../api/apiClient'
import { EmptyState, ErrorState, LoadingState } from '../components/common/StateViews'
import { inputClass, labelClass, secondaryButtonClass } from '../components/common/Modal'
import { Link } from 'react-router-dom'
import EvolutionSection from '../components/charts/EvolutionSection'
import { Page } from '../components/layout/PageContainer'
import { useApp } from '../context/AppContext'
import { useApiData } from '../hooks'
import { goalService } from '../services/goalService'
import { studyLogService, type ExportFormat } from '../services/studyLogService'
import type { StudyLog } from '../types'
import { formatDate, formatMinutes } from '../utils/formatters'

const PAGE_SIZE = 10

export default function HistoryPage() {
  const { notifyChange, showToast } = useApp()
  const [goalId, setGoalId] = useState('')
  const [category, setCategory] = useState('')
  const [startDate, setStartDate] = useState('')
  const [endDate, setEndDate] = useState('')
  const [page, setPage] = useState(0)
  const [exporting, setExporting] = useState(false)

  const goals = useApiData(() => goalService.list(), [], 'goals')
  const categories = useMemo(
    () => [...new Set((goals.data ?? []).map((g) => g.category))].sort((a, b) => a.localeCompare(b)),
    [goals.data],
  )

  const logs = useApiData(
    () =>
      studyLogService.list({
        goalId: goalId ? Number(goalId) : undefined,
        category,
        startDate,
        endDate,
        page,
        size: PAGE_SIZE,
      }),
    [goalId, category, startDate, endDate, page],
    'history',
  )

  function changeFilter(setter: (value: string) => void) {
    return (value: string) => {
      setter(value)
      setPage(0)
    }
  }

  function clearFilters() {
    setGoalId('')
    setCategory('')
    setStartDate('')
    setEndDate('')
    setPage(0)
  }

  const hasFilters = Boolean(goalId || category || startDate || endDate)

  async function remove(log: StudyLog) {
    const confirmed = window.confirm(
      `Excluir o registro "${log.topic}" (${formatDate(log.studyDate)}, ${formatMinutes(log.durationMinutes)})?\n\nO progresso da meta e a ofensiva serão recalculados.`,
    )
    if (!confirmed) return
    try {
      await studyLogService.remove(log.id)
      showToast({ variant: 'success', message: 'Registro excluído e progresso recalculado.' })
      notifyChange()
    } catch (e) {
      showToast({ variant: 'error', message: getErrorMessage(e) })
    }
  }

  async function exportData(format: ExportFormat) {
    setExporting(true)
    try {
      await studyLogService.exportData(format)
    } catch (e) {
      showToast({ variant: 'error', message: getErrorMessage(e) })
    } finally {
      setExporting(false)
    }
  }

  const result = logs.data

  return (
    <Page
      title="Histórico"
      subtitle="Consulte, filtre e exporte suas sessões de estudo."
      actions={
        <>
          <Link to="/relatorio" className={secondaryButtonClass}>
            🖨️ Relatório (PDF)
          </Link>
          <button type="button" className={secondaryButtonClass} disabled={exporting} onClick={() => exportData('json')}>
            Exportar JSON
          </button>
          <button type="button" className={secondaryButtonClass} disabled={exporting} onClick={() => exportData('csv-logs')}>
            CSV (sessões)
          </button>
          <button type="button" className={secondaryButtonClass} disabled={exporting} onClick={() => exportData('csv-goals')}>
            CSV (metas)
          </button>
        </>
      }
    >
      <EvolutionSection />

      <div className="mb-6 grid grid-cols-1 gap-4 rounded-2xl bg-surface p-4 shadow-sm ring-1 ring-slate-200 sm:grid-cols-2 lg:grid-cols-5">
        <div>
          <label className={labelClass} htmlFor="f-goal">Meta</label>
          <select id="f-goal" className={inputClass} value={goalId} onChange={(e) => changeFilter(setGoalId)(e.target.value)}>
            <option value="">Todas</option>
            {goals.data?.map((g) => (
              <option key={g.id} value={g.id}>{g.title}</option>
            ))}
          </select>
        </div>
        <div>
          <label className={labelClass} htmlFor="f-category">Categoria</label>
          <select id="f-category" className={inputClass} value={category} onChange={(e) => changeFilter(setCategory)(e.target.value)}>
            <option value="">Todas</option>
            {categories.map((c) => (
              <option key={c} value={c}>{c}</option>
            ))}
          </select>
        </div>
        <div>
          <label className={labelClass} htmlFor="f-start">De</label>
          <input id="f-start" type="date" className={inputClass} value={startDate} onChange={(e) => changeFilter(setStartDate)(e.target.value)} />
        </div>
        <div>
          <label className={labelClass} htmlFor="f-end">Até</label>
          <input id="f-end" type="date" className={inputClass} value={endDate} onChange={(e) => changeFilter(setEndDate)(e.target.value)} />
        </div>
        <div className="flex items-end">
          <button type="button" className={`${secondaryButtonClass} w-full`} onClick={clearFilters} disabled={!hasFilters}>
            Limpar filtros
          </button>
        </div>
      </div>

      {logs.loading && !result ? (
        <LoadingState />
      ) : logs.error && !result ? (
        <ErrorState message={logs.error} onRetry={logs.reload} />
      ) : result && result.content.length === 0 ? (
        <EmptyState
          title="Nenhum registro encontrado"
          description={hasFilters ? 'Tente ajustar ou limpar os filtros.' : 'Registre seu primeiro estudo para vê-lo aqui.'}
        />
      ) : result ? (
        <>
          <ul className="divide-y divide-slate-100 overflow-hidden rounded-2xl bg-surface shadow-sm ring-1 ring-slate-200">
            {result.content.map((log) => (
              <li key={log.id} className="flex flex-col gap-2 p-4 sm:flex-row sm:items-start sm:justify-between">
                <div className="min-w-0">
                  <p className="font-semibold text-slate-900">{log.topic}</p>
                  <p className="mt-0.5 text-xs text-slate-500">
                    {formatDate(log.studyDate)} · {log.goalTitle} · {log.goalCategory}
                  </p>
                  {log.questionsDone > 0 && (
                    <p className="mt-1 text-xs text-slate-500">
                      {log.questionsRight}/{log.questionsDone} questões acertadas
                    </p>
                  )}
                  {log.notes && <p className="mt-2 whitespace-pre-line text-sm text-slate-600">{log.notes}</p>}
                </div>
                <div className="flex shrink-0 items-center gap-3 sm:flex-col sm:items-end">
                  <span className="rounded-full bg-brand-50 px-3 py-1 text-sm font-semibold text-brand-link">
                    {formatMinutes(log.durationMinutes)}
                  </span>
                  <button
                    type="button"
                    onClick={() => remove(log)}
                    className="rounded-lg px-2 py-1 text-xs font-semibold text-red-600 dark:text-red-400 hover:bg-red-50 dark:hover:bg-red-500/10"
                  >
                    Excluir
                  </button>
                </div>
              </li>
            ))}
          </ul>

          <div className="mt-4 flex items-center justify-between text-sm text-slate-600">
            <span>
              {result.totalElements} {result.totalElements === 1 ? 'registro' : 'registros'}
            </span>
            {result.totalPages > 1 && (
              <div className="flex items-center gap-3">
                <button type="button" className={secondaryButtonClass} disabled={page === 0} onClick={() => setPage(page - 1)}>
                  ← Anterior
                </button>
                <span>
                  Página {result.page + 1} de {result.totalPages}
                </span>
                <button
                  type="button"
                  className={secondaryButtonClass}
                  disabled={page + 1 >= result.totalPages}
                  onClick={() => setPage(page + 1)}
                >
                  Próxima →
                </button>
              </div>
            )}
          </div>
        </>
      ) : null}
    </Page>
  )
}
