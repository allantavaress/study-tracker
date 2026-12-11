import type { ReactNode } from 'react'
import { secondaryButtonClass } from './Modal'

/**
 * Enquanto os dados chegam: blocos "fantasma" no formato de cards, em vez de um spinner sozinho.
 * O texto continua lá para leitores de tela.
 */
export function LoadingState({ label = 'Carregando…' }: { label?: string }) {
  return (
    <div role="status" aria-live="polite" className="animate-fade-in space-y-4">
      <span className="sr-only">{label}</span>
      <div className="grid grid-cols-1 gap-4 sm:grid-cols-3" aria-hidden>
        <div className="skeleton h-28" />
        <div className="skeleton h-28" />
        <div className="skeleton h-28" />
      </div>
      <div className="skeleton h-40" aria-hidden />
      <div className="skeleton h-16" aria-hidden />
    </div>
  )
}

/** Spinner pequeno, para quando ainda não há tela (ex.: verificando a sessão). */
export function Spinner({ label = 'Carregando…' }: { label?: string }) {
  return (
    <div className="flex items-center justify-center gap-3 py-16 text-slate-500" role="status">
      <span className="h-5 w-5 animate-spin rounded-full border-2 border-slate-300 border-t-brand-600" />
      {label}
    </div>
  )
}

export function ErrorState({ message, onRetry }: { message: string; onRetry?: () => void }) {
  return (
    <div role="alert" className="rounded-2xl bg-red-50 dark:bg-red-500/10 p-6 text-center ring-1 ring-red-200 dark:ring-red-500/30">
      <p className="text-sm font-medium text-red-700 dark:text-red-300">{message}</p>
      {onRetry && (
        <button type="button" className={`${secondaryButtonClass} mt-4`} onClick={onRetry}>
          Tentar novamente
        </button>
      )}
    </div>
  )
}

export function EmptyState({
  title,
  description,
  action,
  icon = '✨',
}: {
  title: string
  description?: string
  action?: ReactNode
  icon?: string
}) {
  return (
    <div className="rounded-2xl border-2 border-dashed border-slate-200 bg-surface/60 p-10 text-center">
      <span aria-hidden className="mx-auto mb-3 flex h-12 w-12 items-center justify-center rounded-2xl bg-slate-100 text-2xl">
        {icon}
      </span>
      <p className="font-semibold text-slate-700">{title}</p>
      {description && <p className="mt-1 text-sm text-slate-500">{description}</p>}
      {action && <div className="mt-4 flex justify-center">{action}</div>}
    </div>
  )
}
