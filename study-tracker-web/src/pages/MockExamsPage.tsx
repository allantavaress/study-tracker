import { useState, type FormEvent } from 'react'
import { getErrorMessage } from '../api/apiClient'
import { ChartCard, LineChart, type Point } from '../components/charts/Charts'
import Modal, { inputClass, labelClass, primaryButtonClass, secondaryButtonClass } from '../components/common/Modal'
import { EmptyState, ErrorState, LoadingState } from '../components/common/StateViews'
import { Page } from '../components/layout/PageContainer'
import { useApp } from '../context/AppContext'
import { useApiData } from '../hooks'
import { progressService } from '../services/progressService'
import type { MockExam, MockExamPayload } from '../types'
import { formatDate, formatMinutes, todayIso } from '../utils/formatters'

function MockExamForm({ exam, onClose, onSaved }: { exam: MockExam | null; onClose: () => void; onSaved: () => void }) {
  const [title, setTitle] = useState(exam?.title ?? '')
  const [examDate, setExamDate] = useState(exam?.examDate ?? todayIso())
  const [total, setTotal] = useState(exam ? String(exam.totalQuestions) : '')
  const [correct, setCorrect] = useState(exam ? String(exam.correctAnswers) : '')
  const [duration, setDuration] = useState(exam?.durationMinutes ? String(exam.durationMinutes) : '')
  const [notes, setNotes] = useState(exam?.notes ?? '')
  const [error, setError] = useState<string | null>(null)
  const [saving, setSaving] = useState(false)

  const totalN = Number(total)
  const correctN = Number(correct)
  const tooMany = total !== '' && correct !== '' && correctN > totalN
  const valid = title.trim() && totalN > 0 && correct !== '' && correctN >= 0 && !tooMany

  async function handleSubmit(event: FormEvent) {
    event.preventDefault()
    setError(null)
    setSaving(true)
    const payload: MockExamPayload = {
      title: title.trim(),
      examDate,
      totalQuestions: totalN,
      correctAnswers: correctN,
      durationMinutes: duration ? Number(duration) : null,
      notes: notes.trim() || null,
    }
    try {
      if (exam) await progressService.updateMockExam(exam.id, payload)
      else await progressService.createMockExam(payload)
      onSaved()
    } catch (err) {
      setError(getErrorMessage(err))
      setSaving(false)
    }
  }

  return (
    <Modal title={exam ? 'Editar simulado' : 'Novo simulado'} onClose={onClose}>
      <form onSubmit={handleSubmit} className="space-y-4">
        <div>
          <label className={labelClass} htmlFor="mock-title">Nome</label>
          <input id="mock-title" className={inputClass} maxLength={150} required autoFocus placeholder="Ex.: Simulado ENEM 1º dia" value={title} onChange={(e) => setTitle(e.target.value)} />
        </div>
        <div className="grid grid-cols-2 gap-4">
          <div>
            <label className={labelClass} htmlFor="mock-date">Data</label>
            <input id="mock-date" type="date" className={inputClass} max={todayIso()} required value={examDate} onChange={(e) => setExamDate(e.target.value)} />
          </div>
          <div>
            <label className={labelClass} htmlFor="mock-duration">Duração (min)</label>
            <input id="mock-duration" type="number" min={1} max={1440} className={inputClass} placeholder="opcional" value={duration} onChange={(e) => setDuration(e.target.value)} />
          </div>
          <div>
            <label className={labelClass} htmlFor="mock-total">Questões</label>
            <input id="mock-total" type="number" min={1} max={1000} required className={inputClass} value={total} onChange={(e) => setTotal(e.target.value)} />
          </div>
          <div>
            <label className={labelClass} htmlFor="mock-correct">Acertos</label>
            <input id="mock-correct" type="number" min={0} max={1000} required className={inputClass} value={correct} onChange={(e) => setCorrect(e.target.value)} />
          </div>
        </div>
        {tooMany && <p className="text-xs text-red-600">Acertos não podem passar do número de questões.</p>}
        {valid && (
          <p className="text-sm text-slate-600">
            Aproveitamento: <strong className="text-slate-900">{Math.round((correctN / totalN) * 1000) / 10}%</strong>
          </p>
        )}
        <div>
          <label className={labelClass} htmlFor="mock-notes">Observações</label>
          <textarea id="mock-notes" rows={2} maxLength={2000} className={inputClass} placeholder="Ex.: errei mais em geometria" value={notes} onChange={(e) => setNotes(e.target.value)} />
        </div>
        {error && (
          <p role="alert" className="rounded-lg bg-red-50 px-3 py-2 text-sm text-red-700 dark:bg-red-500/10 dark:text-red-300">
            {error}
          </p>
        )}
        <div className="flex justify-end gap-3 pt-2">
          <button type="button" className={secondaryButtonClass} onClick={onClose}>Cancelar</button>
          <button type="submit" className={primaryButtonClass} disabled={saving || !valid}>
            {saving ? 'Salvando…' : 'Salvar'}
          </button>
        </div>
      </form>
    </Modal>
  )
}

/** Simulados: registro de cada prova e a evolução do aproveitamento. */
export default function MockExamsPage() {
  const { showToast, notifyChange } = useApp()
  const { data, loading, error, reload } = useApiData(() => progressService.mockExams(), [], 'mock-exams')
  const [editing, setEditing] = useState<MockExam | null | undefined>(undefined)

  async function remove(exam: MockExam) {
    if (!window.confirm(`Apagar o simulado "${exam.title}"?`)) return
    try {
      await progressService.deleteMockExam(exam.id)
      notifyChange()
    } catch (err) {
      showToast({ variant: 'error', message: getErrorMessage(err) })
    }
  }

  // Lista do mais recente para o mais antigo; gráfico em ordem cronológica
  const chronological = [...(data ?? [])].sort((a, b) => a.examDate.localeCompare(b.examDate) || a.id - b.id)
  const exams = [...chronological].reverse()
  const points: Point[] = chronological.map((e) => {
    const [, m, d] = e.examDate.split('-')
    return {
      label: `${d}/${m}`,
      fullLabel: `${e.title} (${formatDate(e.examDate)})`,
      value: e.percentage,
      display: `${e.percentage}%`,
      detail: `${e.correctAnswers} de ${e.totalQuestions} questões`,
    }
  })
  const best = exams.reduce<MockExam | null>((b, e) => (!b || e.percentage > b.percentage ? e : b), null)
  const avg = exams.length ? Math.round((exams.reduce((s, e) => s + e.percentage, 0) / exams.length) * 10) / 10 : 0
  const last = exams[0]
  const prev = exams[1]
  const delta = last && prev ? Math.round((last.percentage - prev.percentage) * 10) / 10 : null

  return (
    <Page
      title="Simulados"
      subtitle="Registre cada simulado e acompanhe seu aproveitamento."
      actions={
        <button type="button" className={primaryButtonClass} onClick={() => setEditing(null)}>
          + Novo simulado
        </button>
      }
    >
      {loading && !data ? (
        <LoadingState label="Carregando simulados…" />
      ) : error && !data ? (
        <ErrorState message={error} onRetry={reload} />
      ) : exams.length === 0 ? (
        <EmptyState
          icon="📝"
          title="Nenhum simulado ainda"
          description="Fez uma prova de treino? Registre questões e acertos para ver sua evolução."
          action={
            <button type="button" className={primaryButtonClass} onClick={() => setEditing(null)}>
              Registrar o primeiro
            </button>
          }
        />
      ) : (
        <div className="space-y-6">
          <div className="grid grid-cols-2 gap-4 lg:grid-cols-4">
            <div className="rounded-2xl bg-surface p-5 shadow-sm ring-1 ring-slate-200">
              <p className="text-sm font-medium text-slate-500">Último</p>
              <p className="mt-2 text-2xl font-bold text-slate-900 tabular-nums">{last!.percentage}%</p>
              {delta !== null && (
                <p className="mt-1 text-xs text-slate-500">
                  {delta > 0 ? '▲' : delta < 0 ? '▼' : '='} {Math.abs(delta)} pontos vs. o anterior
                </p>
              )}
            </div>
            <div className="rounded-2xl bg-surface p-5 shadow-sm ring-1 ring-slate-200">
              <p className="text-sm font-medium text-slate-500">Melhor</p>
              <p className="mt-2 text-2xl font-bold text-slate-900 tabular-nums">{best!.percentage}%</p>
              <p className="mt-1 truncate text-xs text-slate-500">{best!.title}</p>
            </div>
            <div className="rounded-2xl bg-surface p-5 shadow-sm ring-1 ring-slate-200">
              <p className="text-sm font-medium text-slate-500">Média</p>
              <p className="mt-2 text-2xl font-bold text-slate-900 tabular-nums">{avg}%</p>
            </div>
            <div className="rounded-2xl bg-surface p-5 shadow-sm ring-1 ring-slate-200">
              <p className="text-sm font-medium text-slate-500">Simulados</p>
              <p className="mt-2 text-2xl font-bold text-slate-900 tabular-nums">{exams.length}</p>
            </div>
          </div>

          {points.length >= 2 && (
            <ChartCard title="Aproveitamento por simulado" subtitle="% de acertos, do mais antigo ao mais recente" points={points} valueHeader="Acertos">
              <LineChart points={points} />
            </ChartCard>
          )}

          <ul className="space-y-3">
            {exams.map((e) => (
              <li key={e.id} className="flex flex-wrap items-center gap-4 rounded-2xl bg-surface p-4 shadow-sm ring-1 ring-slate-200">
                <span className="flex h-14 w-14 shrink-0 items-center justify-center rounded-xl bg-brand-50 text-lg font-bold text-brand-link tabular-nums">
                  {Math.round(e.percentage)}%
                </span>
                <div className="min-w-0 flex-1">
                  <p className="font-semibold text-slate-900">{e.title}</p>
                  <p className="text-sm text-slate-500">
                    {formatDate(e.examDate)} · {e.correctAnswers}/{e.totalQuestions} acertos
                    {e.durationMinutes ? ` · ${formatMinutes(e.durationMinutes)}` : ''}
                  </p>
                  {e.notes && <p className="mt-1 text-sm text-slate-600">{e.notes}</p>}
                </div>
                <div className="flex gap-2">
                  <button type="button" className="rounded-lg px-3 py-1.5 text-sm font-medium text-brand-link hover:bg-slate-100" onClick={() => setEditing(e)}>
                    Editar
                  </button>
                  <button type="button" className="rounded-lg px-3 py-1.5 text-sm font-medium text-red-600 hover:bg-red-50 dark:hover:bg-red-500/10" onClick={() => remove(e)}>
                    Apagar
                  </button>
                </div>
              </li>
            ))}
          </ul>
        </div>
      )}

      {editing !== undefined && (
        <MockExamForm
          exam={editing}
          onClose={() => setEditing(undefined)}
          onSaved={() => {
            setEditing(undefined)
            showToast({ variant: 'success', message: 'Simulado salvo.' })
            notifyChange()
          }}
        />
      )}
    </Page>
  )
}
