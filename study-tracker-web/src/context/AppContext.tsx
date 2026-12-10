import { createContext, useCallback, useContext, useMemo, useRef, useState, type ReactNode } from 'react'
import GoalFormModal from '../components/forms/GoalFormModal'
import StudyLogFormModal from '../components/forms/StudyLogFormModal'
import MotivationToast, { type ToastData } from '../components/gamification/MotivationToast'
import type { Goal, StudyLogCreated } from '../types'

interface AppContextValue {
  /** Muda a cada gravacao; as paginas o usam como dependencia para recarregar os dados. */
  refreshKey: number
  openStudyLogForm: (goalId?: number, prefill?: StudyLogPrefill) => void
  openGoalForm: (goal?: Goal) => void
  showToast: (toast: Omit<ToastData, 'id'>) => void
  notifyChange: () => void
}

/** Valores iniciais do formulario de registro (ex.: duracao medida pelo cronometro). */
export interface StudyLogPrefill {
  durationMinutes?: number
  /** Chamado depois que o registro foi salvo com sucesso */
  onSaved?: () => void
}

const AppContext = createContext<AppContextValue | null>(null)

// eslint-disable-next-line react-refresh/only-export-components
export function useApp(): AppContextValue {
  const context = useContext(AppContext)
  if (!context) throw new Error('useApp deve ser usado dentro de <AppProvider>')
  return context
}

type GoalModalState = { open: false } | { open: true; goal?: Goal }
type LogModalState = { open: false } | { open: true; goalId?: number; prefill?: StudyLogPrefill }

export function AppProvider({ children }: { children: ReactNode }) {
  const [refreshKey, setRefreshKey] = useState(0)
  const [toasts, setToasts] = useState<ToastData[]>([])
  const [goalModal, setGoalModal] = useState<GoalModalState>({ open: false })
  const [logModal, setLogModal] = useState<LogModalState>({ open: false })
  const nextToastId = useRef(1)

  const notifyChange = useCallback(() => setRefreshKey((key) => key + 1), [])

  const dismissToast = useCallback((id: number) => {
    setToasts((current) => current.filter((t) => t.id !== id))
  }, [])

  const showToast = useCallback((toast: Omit<ToastData, 'id'>) => {
    const id = nextToastId.current++
    setToasts((current) => [...current.slice(-2), { ...toast, id }])
  }, [])

  const openStudyLogForm = useCallback(
    (goalId?: number, prefill?: StudyLogPrefill) => setLogModal({ open: true, goalId, prefill }),
    [],
  )
  const openGoalForm = useCallback((goal?: Goal) => setGoalModal({ open: true, goal }), [])

  const handleGoalSaved = useCallback(
    (goal: Goal) => {
      setGoalModal({ open: false })
      showToast({ variant: 'success', message: `Meta "${goal.title}" salva com sucesso.` })
      notifyChange()
    },
    [notifyChange, showToast],
  )

  const handleLogSaved = useCallback(
    (result: StudyLogCreated, prefill?: StudyLogPrefill) => {
      setLogModal({ open: false })
      prefill?.onSaved?.()
      const hasAchievements = result.newAchievements.length > 0
      showToast({
        variant: result.goalCompleted || hasAchievements ? 'celebrate' : 'success',
        message: result.encouragementMessage,
        achievements: result.newAchievements,
      })
      notifyChange()
    },
    [notifyChange, showToast],
  )

  const value = useMemo<AppContextValue>(
    () => ({ refreshKey, openStudyLogForm, openGoalForm, showToast, notifyChange }),
    [refreshKey, openStudyLogForm, openGoalForm, showToast, notifyChange],
  )

  return (
    <AppContext.Provider value={value}>
      {children}
      {goalModal.open && (
        <GoalFormModal
          goal={goalModal.goal}
          onClose={() => setGoalModal({ open: false })}
          onSaved={handleGoalSaved}
        />
      )}
      {logModal.open && (
        <StudyLogFormModal
          initialGoalId={logModal.goalId}
          initialDurationMinutes={logModal.prefill?.durationMinutes}
          onClose={() => setLogModal({ open: false })}
          onSaved={(result) => handleLogSaved(result, logModal.prefill)}
        />
      )}
      <MotivationToast toasts={toasts} onDismiss={dismissToast} />
    </AppContext.Provider>
  )
}
