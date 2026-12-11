import { useEffect, useRef, useState } from 'react'
import { Link } from 'react-router-dom'
import { useAuth } from '../../context/AuthContext'

/** Avatar com as iniciais do usuario e menu com "Sair". */
export default function UserMenu() {
  const { user, logout } = useAuth()
  const [open, setOpen] = useState(false)
  const containerRef = useRef<HTMLDivElement>(null)

  useEffect(() => {
    if (!open) return
    const onPointerDown = (event: PointerEvent) => {
      if (!containerRef.current?.contains(event.target as Node)) setOpen(false)
    }
    const onKeyDown = (event: KeyboardEvent) => {
      if (event.key === 'Escape') setOpen(false)
    }
    document.addEventListener('pointerdown', onPointerDown)
    document.addEventListener('keydown', onKeyDown)
    return () => {
      document.removeEventListener('pointerdown', onPointerDown)
      document.removeEventListener('keydown', onKeyDown)
    }
  }, [open])

  if (!user) return null

  const initials =
    user.name
      .split(/\s+/)
      .filter(Boolean)
      .slice(0, 2)
      .map((part) => part[0]!.toUpperCase())
      .join('') || '?'

  return (
    <div ref={containerRef} className="relative">
      <button
        type="button"
        onClick={() => setOpen((v) => !v)}
        aria-haspopup="menu"
        aria-expanded={open}
        aria-label={`Conta de ${user.name}`}
        className="rounded-full bg-ig-gradient p-0.5 transition hover:opacity-90"
      >
        <span className="flex h-8 w-8 items-center justify-center rounded-full bg-surface text-xs font-bold text-slate-800">
          {initials}
        </span>
      </button>

      {open && (
        <div
          role="menu"
          className="absolute right-0 mt-2 w-60 overflow-hidden rounded-xl border border-slate-200 bg-surface shadow-lg"
        >
          <div className="border-b border-slate-200 px-4 py-3">
            <p className="truncate text-sm font-semibold text-slate-900">{user.name}</p>
            <p className="truncate text-xs text-slate-500">{user.email}</p>
          </div>
          <Link
            to="/conta"
            role="menuitem"
            onClick={() => setOpen(false)}
            className="block w-full px-4 py-3 text-left text-sm font-medium text-slate-700 hover:bg-slate-100"
          >
            Minha conta
          </Link>
          <Link
            to="/conquistas"
            role="menuitem"
            onClick={() => setOpen(false)}
            className="block w-full px-4 py-3 text-left text-sm font-medium text-slate-700 hover:bg-slate-100 md:hidden"
          >
            🏆 Conquistas
          </Link>
          <button
            type="button"
            role="menuitem"
            onClick={logout}
            className="block w-full border-t border-slate-200 px-4 py-3 text-left text-sm font-medium text-red-600 hover:bg-slate-100 dark:text-red-400"
          >
            Sair
          </button>
        </div>
      )}
    </div>
  )
}
