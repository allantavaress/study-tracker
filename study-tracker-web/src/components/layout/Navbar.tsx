import { NavLink } from 'react-router-dom'
import { useApp } from '../../context/AppContext'
import { primaryButtonClass } from '../common/Modal'
import ThemeToggle from './ThemeToggle'
import UserMenu from './UserMenu'

const links = [
  { to: '/', label: 'Dashboard', mobileLabel: 'Início', end: true },
  { to: '/metas', label: 'Metas' },
  { to: '/cronograma', label: 'Cronograma' },
  { to: '/historico', label: 'Histórico' },
  { to: '/conquistas', label: 'Conquistas' },
  { to: '/ranking', label: 'Ranking' },
]

export default function Navbar() {
  const { openStudyLogForm } = useApp()

  return (
    <>
    <header className="sticky top-0 z-30 border-b border-slate-200 bg-surface/90 backdrop-blur">
      <div className="mx-auto flex max-w-6xl items-center justify-between gap-2 px-4 py-3 sm:gap-4">
        <span className="flex items-center gap-2 whitespace-nowrap text-lg font-bold">
          <span aria-hidden>📚</span>
          <span className="text-ig-gradient">Study Tracker</span>
        </span>

        <nav className="hidden items-center gap-1 md:flex" aria-label="Principal">
          {links.map((link) => (
            <NavLink
              key={link.to}
              to={link.to}
              end={link.end}
              className={({ isActive }) =>
                `rounded-lg px-3 py-2 text-sm font-medium transition ${
                  isActive ? 'bg-brand-50 text-brand-link' : 'text-slate-600 hover:bg-slate-100'
                }`
              }
            >
              {link.label}
            </NavLink>
          ))}
        </nav>

        <div className="flex shrink-0 items-center gap-2 sm:gap-3">
          <ThemeToggle />
          <button
            type="button"
            className={primaryButtonClass}
            onClick={() => openStudyLogForm()}
            aria-label="Registrar estudo"
          >
            <span className="sm:hidden">+ Estudo</span>
            <span className="hidden sm:inline">+ Registrar estudo</span>
          </button>
          <UserMenu />
        </div>
      </div>
    </header>

    {/* Fora do header: o backdrop-blur dele prenderia este "fixed" ao proprio header. */}

      {/* Navegacao inferior no mobile (RNF04) */}
      <nav
        className="fixed inset-x-0 bottom-0 z-30 flex border-t border-slate-200 bg-surface md:hidden"
        aria-label="Principal (mobile)"
      >
        {links.map((link) => (
          <NavLink
            key={link.to}
            to={link.to}
            end={link.end}
            className={({ isActive }) =>
              `min-w-0 flex-1 px-0.5 py-3 text-center text-[11px] font-medium tracking-tight ${
                isActive ? 'text-brand-link' : 'text-slate-500'
              }`
            }
          >
            {link.mobileLabel ?? link.label}
          </NavLink>
        ))}
      </nav>
    </>
  )
}
