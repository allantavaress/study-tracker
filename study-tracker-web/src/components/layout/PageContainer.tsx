import type { ReactNode } from 'react'
import { Outlet } from 'react-router-dom'
import TimerWidget from '../../timer/TimerWidget'
import StreakReminder from '../gamification/StreakReminder'
import ScheduleReminder from '../schedule/ScheduleReminder'
import Navbar from './Navbar'

interface PageProps {
  title: string
  subtitle?: string
  actions?: ReactNode
  children: ReactNode
}

/** Moldura de cada pagina: titulo, acoes e conteudo. */
export function Page({ title, subtitle, actions, children }: PageProps) {
  return (
    <section>
      <div className="mb-6 flex flex-wrap items-end justify-between gap-3">
        <div>
          <h1 className="text-2xl font-bold text-slate-900">{title}</h1>
          {subtitle && <p className="mt-1 text-sm text-slate-500">{subtitle}</p>}
        </div>
        {actions && <div className="flex flex-wrap gap-2">{actions}</div>}
      </div>
      {children}
    </section>
  )
}

/** Layout compartilhado (navbar + area de conteudo). */
export default function PageContainer() {
  return (
    <div className="min-h-screen">
      <Navbar />
      {/* Espaco no fim para a barra inferior (celular) e o botao do cronometro nao cobrirem o conteudo */}
      <main className="mx-auto max-w-6xl px-4 py-6 pb-40 md:pb-24">
        <Outlet />
      </main>
      <TimerWidget />
      <StreakReminder />
      <ScheduleReminder />
    </div>
  )
}
