import type { ReactNode } from 'react'
import ThemeToggle from '../layout/ThemeToggle'

interface AuthLayoutProps {
  title: string
  subtitle: string
  children: ReactNode
  footer?: ReactNode
}

const highlights = [
  { icon: '🔥', title: 'Ofensiva diária', text: 'Estude um pouco todo dia e não deixe a chama apagar.' },
  { icon: '🏆', title: 'Ranking do grupo', text: 'Desafios da semana, hall da fama e reações dos amigos.' },
  { icon: '⏱️', title: 'Pomodoro e cronograma', text: 'Foco no tempo certo e a matéria do dia na mão.' },
  { icon: '📈', title: 'Sua evolução', text: 'Gráficos, simulados e revisões no momento certo.' },
]

/** Moldura das telas de entrada: no computador, painel da marca à esquerda; no celular, só o cartão. */
export default function AuthLayout({ title, subtitle, children, footer }: AuthLayoutProps) {
  return (
    <div className="flex min-h-screen">
      {/* Painel da marca (computador) */}
      <aside className="relative hidden w-[46%] max-w-2xl overflow-hidden bg-ig-gradient p-12 text-white lg:flex lg:flex-col lg:justify-between">
        <div aria-hidden className="pointer-events-none absolute -top-24 -right-24 h-80 w-80 rounded-full bg-white/15 blur-2xl" />
        <div aria-hidden className="pointer-events-none absolute -bottom-32 -left-20 h-96 w-96 rounded-full bg-black/10 blur-3xl" />

        <div className="relative flex items-center gap-3 text-xl font-bold">
          <span className="flex h-11 w-11 items-center justify-center rounded-2xl bg-white/20 text-2xl backdrop-blur" aria-hidden>
            📚
          </span>
          Study Tracker
        </div>

        <div className="relative">
          <h2 className="max-w-md text-4xl leading-tight font-extrabold tracking-tight">
            Estudar fica mais fácil quando dá para ver o progresso.
          </h2>
          <ul className="mt-10 grid max-w-lg gap-4 sm:grid-cols-2">
            {highlights.map((h) => (
              <li key={h.title} className="rounded-2xl bg-white/15 p-4 ring-1 ring-white/25 backdrop-blur-sm">
                <span className="text-2xl" aria-hidden>{h.icon}</span>
                <p className="mt-2 font-semibold">{h.title}</p>
                <p className="mt-1 text-sm text-white/85">{h.text}</p>
              </li>
            ))}
          </ul>
        </div>

        <p className="relative text-sm text-white/75">Metas, ofensiva e Pomodoro para seus estudos.</p>
      </aside>

      {/* Formulário */}
      <div className="flex flex-1 flex-col">
        <div className="flex justify-end p-4">
          <ThemeToggle />
        </div>
        <main className="flex flex-1 items-start justify-center px-4 pb-16 sm:items-center">
          <div className="animate-page-in w-full max-w-sm">
            <div className="mb-6 text-center lg:hidden">
              <div className="mx-auto mb-3 flex h-16 w-16 items-center justify-center rounded-2xl bg-ig-gradient text-3xl shadow-lg">
                <span aria-hidden>📚</span>
              </div>
              <p className="text-2xl font-bold">
                <span className="text-ig-gradient">Study Tracker</span>
              </p>
            </div>

            <section className="rounded-2xl border border-slate-200 bg-surface p-6 shadow-sm sm:p-8 lg:border-0 lg:bg-transparent lg:p-0 lg:shadow-none">
              <h1 className="text-xl font-semibold text-slate-900 lg:text-3xl lg:font-bold lg:tracking-tight">{title}</h1>
              <p className="mt-1 text-sm text-slate-500 lg:text-base">{subtitle}</p>
              <div className="mt-6">{children}</div>
            </section>

            {footer && (
              <div className="mt-4 rounded-2xl border border-slate-200 bg-surface p-4 text-center text-sm text-slate-600 lg:mt-8 lg:border-0 lg:bg-transparent lg:p-0 lg:text-left">
                {footer}
              </div>
            )}
          </div>
        </main>
      </div>
    </div>
  )
}
