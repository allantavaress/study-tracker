import { useState } from 'react'

const STORAGE_KEY = 'theme'

function isDark(): boolean {
  return document.documentElement.classList.contains('dark')
}

/**
 * Alterna entre modo claro e escuro. A classe "dark" no <html> e aplicada antes do React
 * carregar (script no index.html), para nao piscar o tema errado; aqui so alternamos e salvamos.
 */
export default function ThemeToggle() {
  const [dark, setDark] = useState(isDark)

  function toggle() {
    const next = !dark
    document.documentElement.classList.toggle('dark', next)
    try {
      localStorage.setItem(STORAGE_KEY, next ? 'dark' : 'light')
    } catch {
      /* armazenamento indisponivel: a escolha vale so ate recarregar */
    }
    setDark(next)
  }

  return (
    <button
      type="button"
      onClick={toggle}
      aria-pressed={dark}
      aria-label={dark ? 'Mudar para modo claro' : 'Mudar para modo escuro'}
      title={dark ? 'Modo claro' : 'Modo escuro'}
      className="flex h-9 w-9 items-center justify-center rounded-full text-lg ring-1 ring-slate-200 transition hover:bg-slate-100"
    >
      <span aria-hidden>{dark ? '☀️' : '🌙'}</span>
    </button>
  )
}
