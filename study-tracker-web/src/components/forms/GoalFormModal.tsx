import { useState, type FormEvent } from 'react'
import { getErrorMessage } from '../../api/apiClient'
import { goalService } from '../../services/goalService'
import type { Goal, MetricType } from '../../types'
import Modal, { inputClass, labelClass, primaryButtonClass, secondaryButtonClass } from '../common/Modal'

interface Props {
  /** Meta em edicao; ausente = criar nova. */
  goal?: Goal
  onClose: () => void
  onSaved: (goal: Goal) => void
}

const CATEGORY_SUGGESTIONS = ['Programação', 'Concurso', 'Idiomas']

export default function GoalFormModal({ goal, onClose, onSaved }: Props) {
  const isEditing = goal !== undefined
  const [title, setTitle] = useState(goal?.title ?? '')
  const [category, setCategory] = useState(goal?.category ?? '')
  const [metricType, setMetricType] = useState<MetricType>(goal?.metricType ?? 'HORAS')
  const [targetValue, setTargetValue] = useState(goal ? String(goal.targetValue) : '')
  const [deadline, setDeadline] = useState(goal?.deadline ?? '')
  const [error, setError] = useState<string | null>(null)
  const [saving, setSaving] = useState(false)

  async function handleSubmit(event: FormEvent) {
    event.preventDefault()
    setError(null)
    setSaving(true)
    try {
      const target = Number(targetValue)
      const saved = isEditing
        ? await goalService.update(goal.id, {
            title,
            category,
            targetValue: target,
            deadline: deadline || null,
          })
        : await goalService.create({
            title,
            category,
            metricType,
            targetValue: target,
            deadline: deadline || null,
          })
      onSaved(saved)
    } catch (e) {
      setError(getErrorMessage(e))
    } finally {
      setSaving(false)
    }
  }

  return (
    <Modal title={isEditing ? 'Editar meta' : 'Nova meta'} onClose={onClose}>
      <form onSubmit={handleSubmit} className="space-y-4">
        <div>
          <label className={labelClass} htmlFor="goal-title">Título</label>
          <input
            id="goal-title"
            className={inputClass}
            value={title}
            onChange={(e) => setTitle(e.target.value)}
            maxLength={150}
            required
            autoFocus
            placeholder="Ex.: Dominar Spring Boot e APIs REST"
          />
        </div>

        <div>
          <label className={labelClass} htmlFor="goal-category">Categoria</label>
          <input
            id="goal-category"
            className={inputClass}
            list="goal-categories"
            value={category}
            onChange={(e) => setCategory(e.target.value)}
            maxLength={80}
            required
            placeholder="Programação, Concurso, Idiomas…"
          />
          <datalist id="goal-categories">
            {CATEGORY_SUGGESTIONS.map((c) => (
              <option key={c} value={c} />
            ))}
          </datalist>
        </div>

        <div className="grid grid-cols-2 gap-4">
          <div>
            <label className={labelClass} htmlFor="goal-metric">Tipo de métrica</label>
            <select
              id="goal-metric"
              className={inputClass}
              value={metricType}
              onChange={(e) => setMetricType(e.target.value as MetricType)}
              disabled={isEditing}
            >
              <option value="HORAS">Horas</option>
              <option value="QUESTOES">Questões</option>
            </select>
          </div>
          <div>
            <label className={labelClass} htmlFor="goal-target">
              Valor alvo ({metricType === 'HORAS' ? 'horas' : 'questões'})
            </label>
            <input
              id="goal-target"
              className={inputClass}
              type="number"
              min="0.01"
              step="0.01"
              value={targetValue}
              onChange={(e) => setTargetValue(e.target.value)}
              required
            />
          </div>
        </div>

        <div>
          <label className={labelClass} htmlFor="goal-deadline">Prazo (opcional)</label>
          <input
            id="goal-deadline"
            className={inputClass}
            type="date"
            value={deadline}
            onChange={(e) => setDeadline(e.target.value)}
          />
        </div>

        {error && (
          <p role="alert" className="rounded-lg bg-red-50 dark:bg-red-500/10 px-3 py-2 text-sm text-red-700 dark:text-red-300">
            {error}
          </p>
        )}

        <div className="flex justify-end gap-3 pt-2">
          <button type="button" className={secondaryButtonClass} onClick={onClose}>
            Cancelar
          </button>
          <button type="submit" className={primaryButtonClass} disabled={saving}>
            {saving ? 'Salvando…' : isEditing ? 'Salvar alterações' : 'Criar meta'}
          </button>
        </div>
      </form>
    </Modal>
  )
}
