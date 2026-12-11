import { useEffect, useMemo, useRef, useState, type FormEvent } from 'react'
import { getErrorMessage } from '../../api/apiClient'
import { goalService } from '../../services/goalService'
import { dayNames, scheduleService } from '../../services/scheduleService'
import type { Goal, Schedule, ScheduleMode } from '../../types'
import { inputClass, labelClass, primaryButtonClass, secondaryButtonClass } from '../common/Modal'

interface Row {
  key: number
  subject: string
  goalId: string
  dayOfWeek: string
}

interface Props {
  /** Cronograma atual (edição) ou undefined (criação). */
  initial?: Schedule | null
  onSaved: (schedule: Schedule) => void
  onCancel: () => void
}

const modes: { value: ScheduleMode; title: string; description: string; icon: string }[] = [
  {
    value: 'SEMANAL',
    title: 'Dias fixos',
    icon: '📅',
    description: 'Cada matéria tem o seu dia: segunda Matemática, terça Português… Para seguir à risca.',
  },
  {
    value: 'SEQUENCIAL',
    title: 'Sequencial (flexível)',
    icon: '🔁',
    description:
      'Uma fila de matérias, sem dia marcado. Não deu para estudar hoje? A mesma matéria fica para o próximo dia.',
  },
]

/** Formulário de criação/edição do cronograma (os dois modos). */
export default function ScheduleEditor({ initial, onSaved, onCancel }: Props) {
  const nextKey = useRef(1)
  const newRow = (subject = '', goalId = '', dayOfWeek = '1'): Row => ({
    key: nextKey.current++,
    subject,
    goalId,
    dayOfWeek,
  })

  const [mode, setMode] = useState<ScheduleMode>(initial?.mode ?? 'SEMANAL')
  const [rows, setRows] = useState<Row[]>(() =>
    initial && initial.items.length > 0
      ? initial.items.map((item, index) =>
          newRow(item.subject, item.goalId ? String(item.goalId) : '', String(item.dayOfWeek ?? (index % 7) + 1)),
        )
      : [newRow()],
  )
  const [goals, setGoals] = useState<Goal[]>([])
  const [error, setError] = useState<string | null>(null)
  const [saving, setSaving] = useState(false)

  useEffect(() => {
    goalService
      .list()
      .then(setGoals)
      .catch(() => setGoals([]))
  }, [])

  // Sugestões para o nome da matéria: categorias e títulos das metas
  const suggestions = useMemo(
    () => [...new Set(goals.flatMap((g) => [g.category, g.title]))].sort((a, b) => a.localeCompare(b, 'pt-BR')),
    [goals],
  )

  function update(key: number, patch: Partial<Row>) {
    setRows((current) => current.map((row) => (row.key === key ? { ...row, ...patch } : row)))
  }

  function chooseGoal(row: Row, goalId: string) {
    const goal = goals.find((g) => String(g.id) === goalId)
    update(row.key, { goalId, subject: row.subject.trim() === '' && goal ? goal.category : row.subject })
  }

  function addRow() {
    setRows((current) => {
      const last = current[current.length - 1]
      const day = last ? (Number(last.dayOfWeek) % 7) + 1 : 1
      return [...current, newRow('', '', String(day))]
    })
  }

  function move(index: number, delta: number) {
    setRows((current) => {
      const target = index + delta
      if (target < 0 || target >= current.length) return current
      const copy = [...current]
      ;[copy[index], copy[target]] = [copy[target], copy[index]]
      return copy
    })
  }

  async function handleSubmit(event: FormEvent) {
    event.preventDefault()
    setError(null)
    if (rows.length === 0) {
      setError('Adicione pelo menos uma matéria.')
      return
    }
    if (rows.some((row) => row.subject.trim() === '')) {
      setError('Preencha o nome de todas as matérias.')
      return
    }
    setSaving(true)
    try {
      const saved = await scheduleService.save({
        mode,
        items: rows.map((row) => ({
          subject: row.subject.trim(),
          goalId: row.goalId ? Number(row.goalId) : null,
          dayOfWeek: mode === 'SEMANAL' ? Number(row.dayOfWeek) : null,
        })),
      })
      onSaved(saved)
    } catch (e) {
      setError(getErrorMessage(e))
    } finally {
      setSaving(false)
    }
  }

  return (
    <form onSubmit={handleSubmit} className="space-y-6 rounded-2xl bg-surface p-5 shadow-sm ring-1 ring-slate-200">
      <fieldset>
        <legend className={labelClass}>Como você quer seguir o cronograma?</legend>
        <div className="mt-2 grid grid-cols-1 gap-3 sm:grid-cols-2">
          {modes.map((m) => (
            <label
              key={m.value}
              className={`flex cursor-pointer gap-3 rounded-xl p-4 ring-1 transition ${
                mode === m.value ? 'bg-brand-50 ring-2 ring-brand-500' : 'ring-slate-200 hover:bg-slate-50'
              }`}
            >
              <input
                type="radio"
                name="mode"
                value={m.value}
                checked={mode === m.value}
                onChange={() => setMode(m.value)}
                className="mt-1"
              />
              <span>
                <span className="block font-semibold text-slate-900">
                  <span aria-hidden>{m.icon} </span>
                  {m.title}
                </span>
                <span className="mt-1 block text-sm text-slate-500">{m.description}</span>
              </span>
            </label>
          ))}
        </div>
      </fieldset>

      <div>
        <p className={labelClass}>{mode === 'SEMANAL' ? 'Matérias e dias' : 'Ordem das matérias'}</p>
        <p className="mt-1 text-xs text-slate-500">
          Ligue a matéria a uma meta para o app reconhecer quando você a estudou. Sem meta, vale a sessão de uma meta
          cuja categoria ou título tenha o mesmo nome.
        </p>
        <datalist id="schedule-subjects">
          {suggestions.map((s) => (
            <option key={s} value={s} />
          ))}
        </datalist>

        <ol className="mt-3 space-y-3">
          {rows.map((row, index) => (
            <li
              key={row.key}
              data-testid="schedule-row"
              className="grid grid-cols-1 gap-2 rounded-xl p-3 ring-1 ring-slate-200 sm:grid-cols-[auto_1fr_1fr_auto_auto] sm:items-end"
            >
              {mode === 'SEMANAL' ? (
                <label className="text-sm">
                  <span className="sr-only">Dia da matéria {index + 1}</span>
                  <select
                    aria-label={`Dia da matéria ${index + 1}`}
                    className={inputClass}
                    value={row.dayOfWeek}
                    onChange={(e) => update(row.key, { dayOfWeek: e.target.value })}
                  >
                    {dayNames.map((name, i) => (
                      <option key={name} value={String(i + 1)}>
                        {name}
                      </option>
                    ))}
                  </select>
                </label>
              ) : (
                <span className="self-center text-sm font-bold text-slate-400 sm:w-8 sm:text-center">{index + 1}º</span>
              )}
              <input
                aria-label={`Matéria ${index + 1}`}
                className={inputClass}
                list="schedule-subjects"
                maxLength={80}
                placeholder="Ex.: Matemática"
                value={row.subject}
                onChange={(e) => update(row.key, { subject: e.target.value })}
              />
              <select
                aria-label={`Meta da matéria ${index + 1}`}
                className={inputClass}
                value={row.goalId}
                onChange={(e) => chooseGoal(row, e.target.value)}
              >
                <option value="">Sem meta ligada</option>
                {goals.map((g) => (
                  <option key={g.id} value={String(g.id)}>
                    {g.title} ({g.category})
                  </option>
                ))}
              </select>
              {mode === 'SEQUENCIAL' ? (
                <div className="flex gap-1">
                  <button
                    type="button"
                    className={secondaryButtonClass}
                    onClick={() => move(index, -1)}
                    disabled={index === 0}
                    aria-label={`Subir matéria ${index + 1}`}
                  >
                    ↑
                  </button>
                  <button
                    type="button"
                    className={secondaryButtonClass}
                    onClick={() => move(index, 1)}
                    disabled={index === rows.length - 1}
                    aria-label={`Descer matéria ${index + 1}`}
                  >
                    ↓
                  </button>
                </div>
              ) : (
                <span className="hidden sm:block" />
              )}
              <button
                type="button"
                className={`${secondaryButtonClass} text-red-600`}
                onClick={() => setRows((current) => current.filter((r) => r.key !== row.key))}
                aria-label={`Remover matéria ${index + 1}`}
              >
                Remover
              </button>
            </li>
          ))}
        </ol>
        <button type="button" className={`${secondaryButtonClass} mt-3`} onClick={addRow}>
          + Adicionar matéria
        </button>
        {mode === 'SEMANAL' && (
          <p className="mt-2 text-xs text-slate-500">Pode repetir o dia para estudar mais de uma matéria nele.</p>
        )}
      </div>

      {error && (
        <p role="alert" className="text-sm font-medium text-red-600">
          {error}
        </p>
      )}

      <div className="flex justify-end gap-2">
        <button type="button" className={secondaryButtonClass} onClick={onCancel}>
          Cancelar
        </button>
        <button type="submit" className={primaryButtonClass} disabled={saving}>
          {saving ? 'Salvando…' : 'Salvar cronograma'}
        </button>
      </div>
    </form>
  )
}
