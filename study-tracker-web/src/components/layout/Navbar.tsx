import { NavLink } from 'react-router-dom'
import { useApp } from '../../context/AppContext'
import { primaryButtonClass } from '../common/Modal'
import { navIcons } from './NavIcons'
import ThemeToggle from './ThemeToggle'
import UserMenu from './UserMenu'

const links = [
  { to: '/', label: 'Dashboard', mobileLabel: 'Início', end: true, icon: navIcons.home },
  { to: '/metas', label: 'Metas', icon: navIcons.goals },
  { to: '/cronograma', label: 'Cronograma', icon: navIcons.schedule },
  { to: '/historico', label: 'Histórico', icon: navIcons.history },
  { to: '/simulados', label: 'Simulados', icon: navIcons.exams },
  // No celular, Conquistas fica no menu da conta (a barra de baixo tem espaço para 6)
  { to: '/conquistas', label: 'Conquistas', icon: navIcons.achievements, desktopOnly: true },
  { to: '/ranking', label: 'Ranking', icon: navIcons.ranking },
]

export default function Navbar() {
  const { openStudyLogForm } = useApp()

  return (
    <>
      <header className="sticky top-0 z-30 border-b border-slate-200 bg-surface/85 backdrop-blur-md">
        <div className="mx-auto flex max-w-7xl items-center justify-between gap-2 px-4 py-3 sm:gap-4">
          <NavLink to="/" className="flex items-center gap-2 whitespace-nowrap text-lg font-bold" aria-label="Study Tracker, início">
            <span aria-hidden>📚</span>
            <span className="text-ig-gradient">Study Tracker</span>
          </NavLink>

          <nav className="hidden items-center gap-1 md:flex" aria-label="Principal">
            {links.map((link) => (
              <NavLink
                key={link.to}
                to={link.to}
                end={link.end}
                className={({ isActive }) =>
                  `rounded-lg px-2.5 py-2 text-sm font-medium lg:px-3 transition-colors duration-150 ${
                    isActive ? 'bg-brand-50 text-brand-link' : 'text-slate-600 hover:bg-slate-100 hover:text-slate-900'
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
      {/* Navegacao inferior no mobile (RNF04), acima da barra de gestos do iPhone */}
      <nav
        className="fixed inset-x-0 bottom-0 z-30 flex border-t border-slate-200 bg-surface/90 pb-[env(safe-area-inset-bottom)] backdrop-blur-md md:hidden"
        aria-label="Principal (mobile)"
      >
        {links.filter((link) => !link.desktopOnly).map((link) => (
          <NavLink
            key={link.to}
            to={link.to}
            end={link.end}
            className={({ isActive }) =>
              `group flex min-w-0 flex-1 flex-col items-center gap-0.5 px-0.5 pt-2 pb-1.5 text-[10.5px] font-medium tracking-tight transition-colors duration-150 ${
                isActive ? 'text-brand-link' : 'text-slate-500'
              }`
            }
          >
            {({ isActive }) => (
              <>
                <span
                  className={`flex h-7 w-11 items-center justify-center rounded-full transition-all duration-200 group-active:scale-90 ${
                    isActive ? 'bg-brand-50' : ''
                  }`}
                >
                  {link.icon}
                </span>
                <span className="max-w-full truncate">{link.mobileLabel ?? link.label}</span>
              </>
            )}
          </NavLink>
        ))}
      </nav>
    </>
  )
}
