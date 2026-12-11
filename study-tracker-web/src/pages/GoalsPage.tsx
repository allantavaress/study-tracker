import { useState } from 'react'
import { getErrorMessage } from '../api/apiClient'
import { EmptyState, ErrorState, LoadingState } from '../components/common/StateViews'
import { primaryButtonClass, secondaryButtonClass } from '../components/common/Modal'
import GoalProgressCard from '../components/dashboard/GoalProgressCard'
import { Page } from '../components/layout/PageContainer'
import { useApp } from '../context/AppContext'
import { useApiData } from '../hooks'
import { goalService } from '../services/goalService'
import type { Goal, GoalStatus } from '../types'
import { statusLabels } from '../utils/formatters'

type Filter = 'TODAS' | GoalStatus

const filters: Filter[] = ['TODAS', 'EM_ANDAMENTO', 'PAUSADA', 'CONCLUIDA']

export default function GoalsPage() {
  const { openGoalForm, openStudyLogForm, notifyChange, showToast } = useApp()
  const [filter, setFilter] = useState<Filter>('TODAS')
  const { data: goals, loading, error, reload } = useApiData(
    () => goalService.list(filter === 'TODAS' ? undefined : filter),
    [filter],
    'goals',
  )

  async function changeStatus(goal: Goal, status: GoalStatus) {
    try {
      await goalService.updateStatus(goal.id, status)
      showToast({
        variant: status === 'CONCLUIDA' ? 'celebrate' : 'success',
        message:
          status === 'CONCLUIDA'
            ? `Meta "${goal.title}" marcada como concluída!`
            : `Meta "${goal.title}" agora está ${statusLabels[status].toLowerCase()}.`,
      })
      notifyChange()
    } catch (e) {
      showToast({ variant: 'error', message: getErrorMessage(e) })
    }
  }

  async function remove(goal: Goal) {
    const confirmed = window.confirm(
      `Excluir a meta "${goal.title}"?\n\nTodos os registros de estudo vinculados também serão excluídos. Esta ação não pode ser desfeita.`,
    )
    if (!confirmed) return
    try {
      await goalService.remove(goal.id)
      showToast({ variant: 'success', message: `Meta "${goal.title}" excluída.` })
      notifyChange()
    } catch (e) {
      showToast({ variant: 'error', message: getErrorMessage(e) })
    }
  }

  return (
    <Page
      title="Metas"
      subtitle="Defina alvos mensuráveis e acompanhe o avanço de cada um."
      actions={
        <button type="button" className={primaryButtonClass} onClick={() => openGoalForm()}>
          + Nova meta
        </button>
      }
    >
      <div className="mb-5 flex flex-wrap gap-2" role="tablist" aria-label="Filtrar por status">
        {filters.map((f) => (
          <button
            key={f}
            type="button"
            role="tab"
            aria-selected={filter === f}
            onClick={() => setFilter(f)}
            className={`rounded-full px-4 py-1.5 text-sm font-medium transition ${
              filter === f ? 'bg-brand-600 text-white' : 'bg-surface text-slate-600 ring-1 ring-slate-200 hover:bg-slate-50'
            }`}
          >
            {f === 'TODAS' ? 'Todas' : statusLabels[f]}
          </button>
        ))}
      </div>

      {loading && !goals ? (
        <LoadingState />
      ) : error && !goals ? (
        <ErrorState message={error} onRetry={reload} />
      ) : goals && goals.length === 0 ? (
        <EmptyState
          title="Nenhuma meta encontrada"
          description="Crie sua primeira meta para começar a registrar seus estudos."
          action={
            <button type="button" className={primaryButtonClass} onClick={() => openGoalForm()}>
              Criar meta
            </button>
          }
        />
      ) : (
        <div className="grid grid-cols-1 gap-4 md:grid-cols-2">
          {goals?.map((goal) => (
            <GoalProgressCard
              key={goal.id}
              goal={goal}
              showDetails
              actions={
                <>
                  {goal.status !== 'CONCLUIDA' && (
                    <button type="button" className={secondaryButtonClass} onClick={() => openStudyLogForm(goal.id)}>
                      Registrar estudo
                    </button>
                  )}
                  <button type="button" className={secondaryButtonClass} onClick={() => openGoalForm(goal)}>
                    Editar
                  </button>
                  {goal.status === 'EM_ANDAMENTO' && (
                    <>
                      <button type="button" className={secondaryButtonClass} onClick={() => changeStatus(goal, 'PAUSADA')}>
                        Pausar
                      </button>
                      <button type="button" className={secondaryButtonClass} onClick={() => changeStatus(goal, 'CONCLUIDA')}>
                        Concluir
                      </button>
                    </>
                  )}
                  {goal.status === 'PAUSADA' && (
                    <button type="button" className={secondaryButtonClass} onClick={() => changeStatus(goal, 'EM_ANDAMENTO')}>
                      Retomar
                    </button>
                  )}
                  {goal.status === 'CONCLUIDA' && (
                    <button type="button" className={secondaryButtonClass} onClick={() => changeStatus(goal, 'EM_ANDAMENTO')}>
                      Reabrir
                    </button>
                  )}
                  <button
                    type="button"
                    className="ml-auto rounded-lg px-3 py-2 text-sm font-semibold text-red-600 dark:text-red-400 hover:bg-red-50 dark:hover:bg-red-500/10"
                    onClick={() => remove(goal)}
                  >
                    Excluir
                  </button>
                </>
              }
            />
          ))}
        </div>
      )}
    </Page>
  )
}
