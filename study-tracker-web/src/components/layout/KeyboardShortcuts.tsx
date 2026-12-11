import { useEffect, useState } from 'react'
import { useNavigate } from 'react-router-dom'
import { useApp } from '../../context/AppContext'
import Modal from '../common/Modal'

export const TOGGLE_TIMER_EVENT = 'studytracker:toggle-timer'

const pages = [
  { key: '1', to: '/', label: 'Dashboard' },
  { key: '2', to: '/metas', label: 'Metas' },
  { key: '3', to: '/cronograma', label: 'Cronograma' },
  { key: '4', to: '/historico', label: 'Histórico' },
  { key: '5', to: '/simulados', label: 'Simulados' },
  { key: '6', to: '/conquistas', label: 'Conquistas' },
  { key: '7', to: '/ranking', label: 'Ranking' },
]

/** Teclas em campo de texto, com Ctrl/Alt/Cmd ou com janela aberta não são atalhos. */
function ignore(event: KeyboardEvent): boolean {
  if (event.ctrlKey || event.metaKey || event.altKey || event.defaultPrevented || event.repeat) return true
  const el = event.target as HTMLElement | null
  if (el && (el.isContentEditable || ['INPUT', 'TEXTAREA', 'SELECT'].includes(el.tagName))) return true
  return document.querySelector('[role="dialog"]') !== null
}

/** Atalhos no computador: N registra, T cronômetro, 1–7 páginas, ? ajuda. */
export default function KeyboardShortcuts() {
  const navigate = useNavigate()
  const { openStudyLogForm } = useApp()
  const [help, setHelp] = useState(false)

  useEffect(() => {
    function onKeyDown(event: KeyboardEvent) {
      if (ignore(event)) return
      const key = event.key.toLowerCase()
      const page = pages.find((p) => p.key === key)
      if (key === 'n') openStudyLogForm()
      else if (key === 't') window.dispatchEvent(new Event(TOGGLE_TIMER_EVENT))
      // '?' (em qualquer teclado) ou Shift + a tecla da barra
      else if (key === '?' || (event.shiftKey && event.code === 'Slash')) setHelp(true)
      else if (page) navigate(page.to)
      else return
      event.preventDefault()
    }
    document.addEventListener('keydown', onKeyDown)
    return () => document.removeEventListener('keydown', onKeyDown)
  }, [navigate, openStudyLogForm])

  if (!help) return null
  const rows: [string, string][] = [
    ['N', 'Registrar estudo'],
    ['T', 'Abrir/fechar o cronômetro'],
    ...pages.map((p): [string, string] => [p.key, p.label]),
    ['?', 'Esta ajuda'],
    ['Esc', 'Fechar janelas'],
  ]
  return (
    <Modal title="Atalhos do teclado" onClose={() => setHelp(false)}>
      <ul className="grid gap-2 sm:grid-cols-2">
        {rows.map(([k, label]) => (
          <li key={k} className="flex items-center gap-3 text-sm text-slate-700">
            <kbd className="min-w-9 rounded-md bg-slate-100 px-2 py-1 text-center font-mono text-xs font-semibold text-slate-900 ring-1 ring-slate-300">
              {k}
            </kbd>
            {label}
          </li>
        ))}
      </ul>
    </Modal>
  )
}
