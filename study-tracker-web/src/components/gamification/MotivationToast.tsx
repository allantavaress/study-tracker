import { useEffect } from 'react'
import type { Achievement } from '../../types'
import AchievementBadge from './AchievementBadge'

export interface ToastData {
  id: number
  variant: 'success' | 'celebrate' | 'error' | 'reminder'
  message: string
  achievements?: Achievement[]
}

interface ToastProps {
  toast: ToastData
  onDismiss: (id: number) => void
}

const variantStyles: Record<ToastData['variant'], string> = {
  success: 'bg-surface ring-emerald-200 dark:ring-emerald-500/40',
  celebrate: 'bg-linear-to-br from-amber-50 to-surface ring-amber-300 dark:from-amber-400/15 dark:ring-amber-400/40',
  error: 'bg-surface ring-red-300 dark:ring-red-500/50',
  reminder: 'bg-surface ring-brand-500/50',
}

const variantIcons: Record<ToastData['variant'], string> = {
  success: '✅',
  celebrate: '🎉',
  error: '⚠️',
  reminder: '📅',
}

function Toast({ toast, onDismiss }: ToastProps) {
  const duration =
    toast.variant === 'reminder' ? 10000 : toast.variant === 'error' ? 7000 : toast.achievements?.length ? 9000 : 6000

  useEffect(() => {
    const timer = setTimeout(() => onDismiss(toast.id), duration)
    return () => clearTimeout(timer)
  }, [toast.id, duration, onDismiss])

  return (
    <div
      role="status"
      className={`animate-toast-in pointer-events-auto w-full rounded-2xl p-4 shadow-lg ring-1 ${variantStyles[toast.variant]}`}
    >
      <div className="flex items-start gap-3">
        <span className="text-xl">{variantIcons[toast.variant]}</span>
        <p className="flex-1 text-sm font-medium text-slate-800">{toast.message}</p>
        <button
          type="button"
          onClick={() => onDismiss(toast.id)}
          className="text-slate-400 hover:text-slate-600"
          aria-label="Fechar notificação"
        >
          ✕
        </button>
      </div>
      {toast.achievements && toast.achievements.length > 0 && (
        <div className="mt-3 space-y-2">
          {toast.achievements.map((achievement) => (
            <AchievementBadge key={achievement.code} achievement={achievement} compact />
          ))}
        </div>
      )}
    </div>
  )
}

interface Props {
  toasts: ToastData[]
  onDismiss: (id: number) => void
}

/** Notificacao de incentivo / conquista desbloqueada ao salvar um estudo. */
export default function MotivationToast({ toasts, onDismiss }: Props) {
  return (
    <div className="pointer-events-none fixed inset-x-0 top-4 z-50 mx-auto flex w-full max-w-md flex-col gap-3 px-4">
      {toasts.map((toast) => (
        <Toast key={toast.id} toast={toast} onDismiss={onDismiss} />
      ))}
    </div>
  )
}
