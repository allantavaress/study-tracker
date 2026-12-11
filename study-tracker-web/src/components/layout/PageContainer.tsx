import { useEffect, type ReactNode } from 'react'
import { Link, Outlet, useLocation } from 'react-router-dom'
import { useAuth } from '../../context/AuthContext'
import TimerWidget from '../../timer/TimerWidget'
import StreakReminder from '../gamification/StreakReminder'
import NotificationWatcher from '../notifications/NotificationWatcher'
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
  const { user } = useAuth()
  const { pathname } = useLocation()

  // Cada tela nova começa do topo (o navegador manteria a rolagem da anterior)
  useEffect(() => {
    window.scrollTo({ top: 0 })
  }, [pathname])

  return (
    <div className="min-h-screen">
      <Navbar />
      {/* Espaco no fim para a barra inferior (celular) e o botao do cronometro nao cobrirem o conteudo */}
      <main className="mx-auto max-w-6xl px-4 py-6 pb-[calc(10rem+env(safe-area-inset-bottom))] md:pb-24">
        {user?.mustChangePassword && (
          <p
            role="alert"
            className="mb-6 rounded-xl bg-amber-100 px-4 py-3 text-sm text-[#78350f] ring-1 ring-amber-300 dark:bg-amber-500/15 dark:text-[#fcd34d] dark:ring-amber-500/40"
          >
            🔑 Você entrou com uma senha provisória.{' '}
            <Link to="/conta" className="font-semibold underline">
              Crie sua própria senha em Minha conta
            </Link>
            .
          </p>
        )}
        {/* key: a tela que entra aparece com um leve deslizar */}
        <div key={pathname} className="animate-page-in">
          <Outlet />
        </div>
      </main>
      <TimerWidget />
      <StreakReminder />
      <ScheduleReminder />
      <NotificationWatcher />
    </div>
  )
}
