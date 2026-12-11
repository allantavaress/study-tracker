import { useEffect, useState } from 'react'
import { Link } from 'react-router-dom'
import { inputClass, labelClass, primaryButtonClass } from '../components/common/Modal'
import { ErrorState, LoadingState } from '../components/common/StateViews'
import { Page } from '../components/layout/PageContainer'
import { useAuth } from '../context/AuthContext'
import { useApiData } from '../hooks'
import { progressService } from '../services/progressService'
import { studyLogService } from '../services/studyLogService'
import type { StudyLog } from '../types'
import { formatDate, formatMinutes, todayIso } from '../utils/formatters'

const MAX_PAGES = 20 // até 2.000 sessões no relatório

function shiftDays(iso: string, days: number): string {
  const d = new Date(`${iso}T12:00:00`)
  d.setDate(d.getDate() + days)
  return d.toISOString().slice(0, 10)
}

async function loadLogs(startDate: string, endDate: string): Promise<StudyLog[]> {
  const all: StudyLog[] = []
  for (let page = 0; page < MAX_PAGES; page++) {
    const result = await studyLogService.list({ startDate, endDate, page, size: 100 })
    all.push(...result.content)
    if (page + 1 >= result.totalPages) break
  }
  return all.sort((a, b) => a.studyDate.localeCompare(b.studyDate) || a.id - b.id)
}

/** Relatório do período para imprimir ou salvar em PDF (pelo "Imprimir" do navegador). */
export default function ReportPage() {
  const { user } = useAuth()
  const [end, setEnd] = useState(() => todayIso())
  const [start, setStart] = useState(() => shiftDays(todayIso(), -29))
  const valid = start <= end

  // O papel é branco: no modo escuro, imprime com as cores claras e volta depois
  useEffect(() => {
    const root = document.documentElement
    let wasDark = false
    const before = () => {
      wasDark = root.classList.contains('dark')
      root.classList.remove('dark')
    }
    const after = () => {
      if (wasDark) root.classList.add('dark')
    }
    window.addEventListener('beforeprint', before)
    window.addEventListener('afterprint', after)
    return () => {
      window.removeEventListener('beforeprint', before)
      window.removeEventListener('afterprint', after)
    }
  }, [])

  const logs = useApiData(() => (valid ? loadLogs(start, end) : Promise.resolve([])), [start, end])
  const exams = useApiData(() => progressService.mockExams(), [], 'mock-exams')

  const list = logs.data ?? []
  const totalMinutes = list.reduce((s, l) => s + l.durationMinutes, 0)
  const questions = list.reduce((s, l) => s + l.questionsDone, 0)
  const right = list.reduce((s, l) => s + l.questionsRight, 0)
  const days = new Set(list.map((l) => l.studyDate)).size
  const byCategory = [...list.reduce((m, l) => {
    const c = m.get(l.goalCategory) ?? { minutes: 0, questions: 0, right: 0, sessions: 0 }
    m.set(l.goalCategory, {
      minutes: c.minutes + l.durationMinutes,
      questions: c.questions + l.questionsDone,
      right: c.right + l.questionsRight,
      sessions: c.sessions + 1,
    })
    return m
  }, new Map<string, { minutes: number; questions: number; right: number; sessions: number }>())].sort((a, b) => b[1].minutes - a[1].minutes)
  const periodExams = (exams.data ?? []).filter((e) => e.examDate >= start && e.examDate <= end)
  const pct = (r: number, q: number) => (q ? `${Math.round((r / q) * 1000) / 10}%` : '—')

  const presets = [
    { label: '7 dias', days: 7 },
    { label: '30 dias', days: 30 },
    { label: '90 dias', days: 90 },
  ]

  return (
    <Page
      title="Relatório de estudos"
      subtitle={`${user?.name ?? ''} · ${formatDate(start)} a ${formatDate(end)}`}
      actions={
        <div className="flex gap-2 print:hidden">
          <Link to="/historico" className="rounded-xl px-3 py-2 text-sm font-medium text-brand-link ring-1 ring-slate-200 hover:bg-slate-100">
            ← Histórico
          </Link>
          <button type="button" className={primaryButtonClass} onClick={() => window.print()} disabled={!logs.data}>
            🖨️ Imprimir / salvar PDF
          </button>
        </div>
      }
    >
      <div className="mb-6 flex flex-wrap items-end gap-3 rounded-2xl bg-surface p-4 shadow-sm ring-1 ring-slate-200 print:hidden">
        <div>
          <label className={labelClass} htmlFor="r-start">De</label>
          <input id="r-start" type="date" className={inputClass} value={start} max={end} onChange={(e) => e.target.value && setStart(e.target.value)} />
        </div>
        <div>
          <label className={labelClass} htmlFor="r-end">Até</label>
          <input id="r-end" type="date" className={inputClass} value={end} min={start} onChange={(e) => e.target.value && setEnd(e.target.value)} />
        </div>
        <div className="flex gap-1">
          {presets.map((p) => (
            <button
              key={p.days}
              type="button"
              className="rounded-lg px-3 py-2 text-sm font-medium text-slate-600 ring-1 ring-slate-200 hover:bg-slate-100"
              onClick={() => {
                const today = todayIso()
                setEnd(today)
                setStart(shiftDays(today, -(p.days - 1)))
              }}
            >
              {p.label}
            </button>
          ))}
        </div>
        <p className="w-full text-xs text-slate-500">
          Dica: no "Imprimir", escolha <strong>Salvar como PDF</strong> como destino.
        </p>
      </div>

      {logs.loading && !logs.data ? (
        <LoadingState label="Montando o relatório…" />
      ) : logs.error && !logs.data ? (
        <ErrorState message={logs.error} onRetry={logs.reload} />
      ) : (
        <div className="space-y-6 text-slate-800 print:space-y-4 print:text-black">
          <section className="grid grid-cols-2 gap-3 sm:grid-cols-4 print:grid-cols-4">
            {[
              ['Tempo estudado', formatMinutes(totalMinutes)],
              ['Dias com estudo', String(days)],
              ['Sessões', String(list.length)],
              ['Questões (acerto)', questions ? `${questions} (${pct(right, questions)})` : '—'],
            ].map(([label, value]) => (
              <div key={label} className="rounded-xl bg-surface p-4 ring-1 ring-slate-200 print:rounded-none print:p-2 print:ring-black/30">
                <p className="text-xs text-slate-500 print:text-black/60">{label}</p>
                <p className="mt-1 text-xl font-bold tabular-nums">{value}</p>
              </div>
            ))}
          </section>

          {byCategory.length > 0 && (
            <section className="break-inside-avoid">
              <h2 className="mb-2 text-lg font-semibold">Por matéria</h2>
              <table className="w-full text-sm">
                <thead>
                  <tr className="border-b border-slate-300 text-left text-xs text-slate-500 print:text-black/60">
                    <th className="py-1.5 font-medium">Matéria</th>
                    <th className="py-1.5 text-right font-medium">Tempo</th>
                    <th className="py-1.5 text-right font-medium">Sessões</th>
                    <th className="py-1.5 text-right font-medium">Questões</th>
                    <th className="py-1.5 text-right font-medium">Acerto</th>
                  </tr>
                </thead>
                <tbody>
                  {byCategory.map(([cat, c]) => (
                    <tr key={cat} className="border-b border-slate-100 print:border-black/10">
                      <td className="py-1.5">{cat}</td>
                      <td className="py-1.5 text-right tabular-nums">{formatMinutes(c.minutes)}</td>
                      <td className="py-1.5 text-right tabular-nums">{c.sessions}</td>
                      <td className="py-1.5 text-right tabular-nums">{c.questions || '—'}</td>
                      <td className="py-1.5 text-right tabular-nums">{pct(c.right, c.questions)}</td>
                    </tr>
                  ))}
                </tbody>
              </table>
            </section>
          )}

          {periodExams.length > 0 && (
            <section className="break-inside-avoid">
              <h2 className="mb-2 text-lg font-semibold">Simulados</h2>
              <table className="w-full text-sm">
                <tbody>
                  {periodExams.map((e) => (
                    <tr key={e.id} className="border-b border-slate-100 print:border-black/10">
                      <td className="py-1.5 whitespace-nowrap tabular-nums">{formatDate(e.examDate)}</td>
                      <td className="py-1.5">{e.title}</td>
                      <td className="py-1.5 text-right tabular-nums">{e.correctAnswers}/{e.totalQuestions}</td>
                      <td className="py-1.5 text-right font-semibold tabular-nums">{e.percentage}%</td>
                    </tr>
                  ))}
                </tbody>
              </table>
            </section>
          )}

          <section>
            <h2 className="mb-2 text-lg font-semibold">Sessões ({list.length})</h2>
            {list.length === 0 ? (
              <p className="text-sm text-slate-500">Nenhuma sessão no período.</p>
            ) : (
              <table className="w-full text-sm">
                <thead>
                  <tr className="border-b border-slate-300 text-left text-xs text-slate-500 print:text-black/60">
                    <th className="py-1.5 font-medium">Data</th>
                    <th className="py-1.5 font-medium">Meta · tópico</th>
                    <th className="py-1.5 text-right font-medium">Tempo</th>
                    <th className="py-1.5 text-right font-medium">Questões</th>
                  </tr>
                </thead>
                <tbody>
                  {list.map((l) => (
                    <tr key={l.id} className="break-inside-avoid border-b border-slate-100 align-top print:border-black/10">
                      <td className="py-1.5 pr-3 whitespace-nowrap tabular-nums">{formatDate(l.studyDate)}</td>
                      <td className="py-1.5">
                        <span className="text-slate-500 print:text-black/60">{l.goalTitle} · </span>
                        {l.topic}
                      </td>
                      <td className="py-1.5 pl-3 text-right whitespace-nowrap tabular-nums">{formatMinutes(l.durationMinutes)}</td>
                      <td className="py-1.5 pl-3 text-right whitespace-nowrap tabular-nums">
                        {l.questionsDone ? `${l.questionsRight}/${l.questionsDone}` : '—'}
                      </td>
                    </tr>
                  ))}
                </tbody>
              </table>
            )}
          </section>

          <p className="hidden text-xs text-black/60 print:block">Gerado pelo Study Tracker em {formatDate(todayIso())}.</p>
        </div>
      )}
    </Page>
  )
}
