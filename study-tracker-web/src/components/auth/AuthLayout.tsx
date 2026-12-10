import type { ReactNode } from 'react'
import ThemeToggle from '../layout/ThemeToggle'

interface AuthLayoutProps {
  title: string
  subtitle: string
  children: ReactNode
  footer: ReactNode
}

/** Moldura das telas de login e cadastro. */
export default function AuthLayout({ title, subtitle, children, footer }: AuthLayoutProps) {
  return (
    <div className="flex min-h-screen flex-col">
      <div className="flex justify-end p-4">
        <ThemeToggle />
      </div>
      <main className="flex flex-1 items-start justify-center px-4 pb-16 sm:items-center">
        <div className="w-full max-w-sm">
          <div className="mb-6 text-center">
            <div className="mx-auto mb-3 flex h-16 w-16 items-center justify-center rounded-2xl bg-ig-gradient text-3xl shadow-lg">
              <span aria-hidden>📚</span>
            </div>
            <p className="text-2xl font-bold">
              <span className="text-ig-gradient">Study Tracker</span>
            </p>
          </div>

          <section className="rounded-2xl border border-slate-200 bg-surface p-6 shadow-sm sm:p-8">
            <h1 className="text-xl font-semibold text-slate-900">{title}</h1>
            <p className="mt-1 text-sm text-slate-500">{subtitle}</p>
            <div className="mt-6">{children}</div>
          </section>

          <div className="mt-4 rounded-2xl border border-slate-200 bg-surface p-4 text-center text-sm text-slate-600">
            {footer}
          </div>
        </div>
      </main>
    </div>
  )
}
