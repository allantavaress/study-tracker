import { fireEvent, render, screen } from '@testing-library/react'
import { MemoryRouter, Route, Routes } from 'react-router-dom'
import { describe, expect, it, vi } from 'vitest'
import KeyboardShortcuts, { TOGGLE_TIMER_EVENT } from './KeyboardShortcuts'

const openStudyLogForm = vi.fn()
vi.mock('../../context/AppContext', () => ({ useApp: () => ({ openStudyLogForm }) }))

function renderAt(path = '/') {
  return render(
    <MemoryRouter initialEntries={[path]}>
      <KeyboardShortcuts />
      <input aria-label="campo" />
      <Routes>
        <Route path="/" element={<p>pagina inicio</p>} />
        <Route path="/historico" element={<p>pagina historico</p>} />
      </Routes>
    </MemoryRouter>,
  )
}

describe('KeyboardShortcuts', () => {
  it('N abre o registro, T o cronômetro, 4 vai ao Histórico e ? mostra a ajuda', () => {
    renderAt()
    const timer = vi.fn()
    window.addEventListener(TOGGLE_TIMER_EVENT, timer)

    fireEvent.keyDown(document.body, { key: 'n' })
    expect(openStudyLogForm).toHaveBeenCalledTimes(1)
    fireEvent.keyDown(document.body, { key: 't' })
    expect(timer).toHaveBeenCalledTimes(1)
    fireEvent.keyDown(document.body, { key: '4' })
    expect(screen.getByText('pagina historico')).toBeInTheDocument()
    fireEvent.keyDown(document.body, { key: '?' })
    expect(screen.getByRole('dialog', { name: 'Atalhos do teclado' })).toBeInTheDocument()

    window.removeEventListener(TOGGLE_TIMER_EVENT, timer)
  })

  it('ignora teclas digitadas em campos e com Ctrl', () => {
    openStudyLogForm.mockClear()
    renderAt()
    fireEvent.keyDown(screen.getByLabelText('campo'), { key: 'n' })
    fireEvent.keyDown(document.body, { key: 'n', ctrlKey: true })
    expect(openStudyLogForm).not.toHaveBeenCalled()
  })
})
