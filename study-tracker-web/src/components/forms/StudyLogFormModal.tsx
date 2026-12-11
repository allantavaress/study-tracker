import { useEffect, useState, type FormEvent } from 'react'
import { Link } from 'react-router-dom'
import { getErrorMessage } from '../../api/apiClient'
import { goalService } from '../../services/goalService'
import { studyLogService } from '../../services/studyLogService'
import { progressService } from '../../services/progressService'
import type { Goal, StudyLogCreated } from '../../types'
import { todayIso } from '../../utils/formatters'
import Modal, { inputClass, labelClass, primaryButtonClass, secondaryButtonClass } from '../common/Modal'

const REVIEWS_KEY = 'studytracker.reviews.default'

interface Props {
  /** Meta pre-selecionada (ex.: ao registrar a partir do card da meta). */
  initialGoalId?: number
  /** Duracao pre-preenchida (ex.: medida pelo cronometro) */
  initialDurationMinutes?: number
  onClose: () => void
  onSaved: (result: StudyLogCreated) => void
}

export default function StudyLogFormModal({ initialGoalId, initialDurationMinutes, onClose, onSaved }: Props) {
  const [goals, setGoals] = useState<Goal[] | null>(null)
  const [goalId, setGoalId] = useState<string>(initialGoalId ? String(initialGoalId) : '')
  const [studyDate, setStudyDate] = useState(todayIso())
  const [durationMinutes, setDurationMinutes] = useState(String(initialDurationMinutes ?? 60))
  const [topic, setTopic] = useState('')
  const [notes, setNotes] = useState('')
  const [questionsDone, setQuestionsDone] = useState('0')
  const [questionsRight, setQuestionsRight] = useState('0')
  const [error, setError] = useState<string | null>(null)
  const [saving, setSaving] = useState(false)
  // Revisão espaçada: lembra a escolha da última vez (padrão: ligado)
  const [scheduleReviews, setScheduleReviews] = useState(() => {
    try {
      return localStorage.getItem(REVIEWS_KEY) !== 'off'
    } catch {
      return true
    }
  })

  useEffect(() => {
    let cancelled = false
    goalService
      .list()
      .then((all) => {
        if (cancelled) return
        // Registros so fazem sentido em metas ainda abertas.
        const open = all.filter((g) => g.status !== 'CONCLUIDA')
        setGoals(open)
        setGoalId((current) => current || (open[0] ? String(open[0].id) : ''))
      })
      .catch((e) => !cancelled && setError(getErrorMessage(e)))
    return () => {
      cancelled = true
    }
  }, [])

  const selectedGoal = goals?.find((g) => String(g.id) === goalId)

  async function handleSubmit(event: FormEvent) {
    event.preventDefault()
    setError(null)
    setSaving(true)
    try {
      const result = await studyLogService.create({
        goalId: Number(goalId),
        studyDate,
        durationMinutes: Number(durationMinutes),
        questionsDone: Number(questionsDone) || 0,
        questionsRight: Number(questionsRight) || 0,
        topic,
        notes: notes.trim() || null,
      })
      try {
        localStorage.setItem(REVIEWS_KEY, scheduleReviews ? 'on' : 'off')
      } catch {
        /* armazenamento indisponivel */
      }
      if (scheduleReviews) {
        // Se falhar, o registro já está salvo; só a revisão fica de fora
        await progressService.scheduleReviews(result.studyLog.id).catch(() => undefined)
      }
      onSaved(result)
    } catch (e) {
      setError(getErrorMessage(e))
    } finally {
      setSaving(false)
    }
  }

  return (
    <Modal title="Registrar estudo" onClose={onClose}>
      {goals !== null && goals.length === 0 ? (
        <div className="space-y-4 text-sm text-slate-600">
          <p>Você precisa de uma meta aberta para registrar um estudo.</p>
          <Link to="/metas" onClick={onClose} className={primaryButtonClass}>
            Criar uma meta
          </Link>
        </div>
      ) : (
        <form onSubmit={handleSubmit} className="space-y-4">
          <div>
            <label className={labelClass} htmlFor="log-goal">Meta</label>
            <select
              id="log-goal"
              className={inputClass}
              value={goalId}
              onChange={(e) => setGoalId(e.target.value)}
              required
              disabled={goals === null}
            >
              {goals === null && <option value="">Carregando…</option>}
              {goals?.map((g) => (
                <option key={g.id} value={g.id}>
                  {g.title} ({g.category})
                </option>
              ))}
            </select>
          </div>

          <div className="grid grid-cols-2 gap-4">
            <div>
              <label className={labelClass} htmlFor="log-date">Data</label>
              <input
                id="log-date"
                className={inputClass}
                type="date"
                value={studyDate}
                max={todayIso()}
                onChange={(e) => setStudyDate(e.target.value)}
                required
              />
            </div>
            <div>
              <label className={labelClass} htmlFor="log-duration">Duração (minutos)</label>
              <input
                id="log-duration"
                className={inputClass}
                type="number"
                min="1"
                step="1"
                value={durationMinutes}
                onChange={(e) => setDurationMinutes(e.target.value)}
                required
              />
            </div>
          </div>

          <div>
            <label className={labelClass} htmlFor="log-topic">Tópico estudado</label>
            <input
              id="log-topic"
              className={inputClass}
              value={topic}
              onChange={(e) => setTopic(e.target.value)}
              maxLength={150}
              required
              placeholder="Ex.: Relacionamentos JPA e Flyway"
            />
          </div>

          <div className="grid grid-cols-2 gap-4">
            <div>
              <label className={labelClass} htmlFor="log-qdone">
                Questões resolvidas{selectedGoal?.metricType === 'QUESTOES' ? '' : ' (opcional)'}
              </label>
              <input
                id="log-qdone"
                className={inputClass}
                type="number"
                min="0"
                step="1"
                value={questionsDone}
                onChange={(e) => setQuestionsDone(e.target.value)}
              />
            </div>
            <div>
              <label className={labelClass} htmlFor="log-qright">Questões acertadas</label>
              <input
                id="log-qright"
                className={inputClass}
                type="number"
                min="0"
                step="1"
                value={questionsRight}
                onChange={(e) => setQuestionsRight(e.target.value)}
              />
            </div>
          </div>

          <div>
            <label className={labelClass} htmlFor="log-notes">Anotações / resumo (opcional)</label>
            <textarea
              id="log-notes"
              className={inputClass}
              rows={3}
              value={notes}
              onChange={(e) => setNotes(e.target.value)}
              maxLength={5000}
            />
          </div>

          <label className="flex items-start gap-2 rounded-lg bg-slate-50 px-3 py-2 text-sm text-slate-700 ring-1 ring-slate-200 dark:bg-white/5">
            <input
              type="checkbox"
              className="mt-0.5"
              checked={scheduleReviews}
              onChange={(e) => setScheduleReviews(e.target.checked)}
            />
            <span>
              🔁 Agendar revisões deste tópico
              <span className="block text-xs text-slate-500">Lembrete para revisar em 1, 7 e 30 dias.</span>
            </span>
          </label>

          {error && (
            <p role="alert" className="rounded-lg bg-red-50 dark:bg-red-500/10 px-3 py-2 text-sm text-red-700 dark:text-red-300">
              {error}
            </p>
          )}

          <div className="flex justify-end gap-3 pt-2">
            <button type="button" className={secondaryButtonClass} onClick={onClose}>
              Cancelar
            </button>
            <button type="submit" className={primaryButtonClass} disabled={saving || goals === null}>
              {saving ? 'Salvando…' : 'Registrar'}
            </button>
          </div>
        </form>
      )}
    </Modal>
  )
}
