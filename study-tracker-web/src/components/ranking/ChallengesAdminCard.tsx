import { useEffect, useState, type FormEvent } from 'react'
import { getErrorMessage } from '../../api/apiClient'
import { useApp } from '../../context/AppContext'
import { socialService } from '../../services/socialService'
import type { ChallengeMetric, ChallengeWeek } from '../../types'
import { formatDate } from '../../utils/formatters'
import { inputClass, labelClass, primaryButtonClass } from '../common/Modal'
import { challengeValue } from './Social'

/** Admin: cria e apaga desafios da semana atual ou da próxima. */
export default function ChallengesAdminCard() {
  const { showToast, notifyChange } = useApp()
  const [weeks, setWeeks] = useState<ChallengeWeek[] | null>(null)
  const [title, setTitle] = useState('')
  const [metric, setMetric] = useState<ChallengeMetric>('QUESTIONS')
  const [amount, setAmount] = useState('')
  const [nextWeek, setNextWeek] = useState(false)
  const [saving, setSaving] = useState(false)

  useEffect(() => {
    socialService
      .adminChallenges()
      .then(setWeeks)
      .catch(() => setWeeks([]))
  }, [])

  const parsed = Number(amount.replace(',', '.'))
  const target = metric === 'MINUTES' ? Math.round(parsed * 60) : Math.round(parsed)
  const valid = title.trim().length > 0 && Number.isFinite(parsed) && target > 0

  async function handleSubmit(event: FormEvent) {
    event.preventDefault()
    setSaving(true)
    try {
      setWeeks(await socialService.createChallenge({ title: title.trim(), metric, target, nextWeek }))
      setTitle('')
      setAmount('')
      notifyChange()
      showToast({ variant: 'success', message: 'Desafio criado.' })
    } catch (err) {
      showToast({ variant: 'error', message: getErrorMessage(err) })
    } finally {
      setSaving(false)
    }
  }

  async function remove(id: number, name: string) {
    if (!window.confirm(`Apagar o desafio "${name}"?`)) return
    try {
      setWeeks(await socialService.deleteChallenge(id))
      notifyChange()
    } catch (err) {
      showToast({ variant: 'error', message: getErrorMessage(err) })
    }
  }

  return (
    <section className="rounded-2xl bg-surface p-6 shadow-sm ring-1 ring-slate-200">
      <h2 className="text-lg font-semibold text-slate-900">Desafios da semana</h2>
      <p className="mt-1 text-sm text-slate-500">
        Ex.: "100 questões" ou "10h de estudo". Quem cumprir ganha um selo 🏅 no ranking e um aviso.
      </p>

      <form onSubmit={handleSubmit} className="mt-4 grid gap-3 sm:grid-cols-[1fr_auto_auto]">
        <div>
          <label htmlFor="challenge-title" className={labelClass}>Nome</label>
          <input
            id="challenge-title"
            className={inputClass}
            maxLength={120}
            placeholder="Ex.: Maratona de questões"
            value={title}
            onChange={(e) => setTitle(e.target.value)}
          />
        </div>
        <div>
          <label htmlFor="challenge-metric" className={labelClass}>Mede</label>
          <select
            id="challenge-metric"
            className={inputClass}
            value={metric}
            onChange={(e) => setMetric(e.target.value as ChallengeMetric)}
          >
            <option value="QUESTIONS">Questões</option>
            <option value="MINUTES">Horas</option>
          </select>
        </div>
        <div>
          <label htmlFor="challenge-amount" className={labelClass}>{metric === 'MINUTES' ? 'Horas' : 'Questões'}</label>
          <input
            id="challenge-amount"
            className={`${inputClass} sm:w-28`}
            inputMode="decimal"
            placeholder={metric === 'MINUTES' ? '10' : '100'}
            value={amount}
            onChange={(e) => setAmount(e.target.value)}
          />
        </div>
        <label className="flex items-center gap-2 text-sm text-slate-600 sm:col-span-2">
          <input type="checkbox" checked={nextWeek} onChange={(e) => setNextWeek(e.target.checked)} />
          Começar só na próxima semana
        </label>
        <button type="submit" className={primaryButtonClass} disabled={saving || !valid}>
          {saving ? 'Criando…' : 'Criar desafio'}
        </button>
      </form>

      {weeks && (
        <div className="mt-5 grid gap-4 md:grid-cols-2">
          {weeks.map((week, i) => (
            <div key={week.from}>
              <p className="text-sm font-semibold text-slate-700">
                {i === 0 ? 'Esta semana' : 'Próxima semana'} ({formatDate(week.from)} a {formatDate(week.to)})
              </p>
              {week.items.length === 0 ? (
                <p className="mt-1 text-sm text-slate-500">Nenhum desafio.</p>
              ) : (
                <ul className="mt-2 space-y-2">
                  {week.items.map((c) => (
                    <li key={c.id} className="flex items-center justify-between gap-2 rounded-xl bg-slate-50 px-3 py-2 text-sm ring-1 ring-slate-200 dark:bg-white/5">
                      <span className="min-w-0">
                        <span className="font-medium text-slate-900">{c.title}</span>
                        <span className="block text-xs text-slate-500">
                          Meta {challengeValue(c, c.target)}
                          {i === 0 && ` · ${c.completedCount} cumpriram`}
                        </span>
                      </span>
                      <button
                        type="button"
                        className="shrink-0 text-xs font-medium text-red-600 hover:underline"
                        onClick={() => remove(c.id, c.title)}
                      >
                        Apagar
                      </button>
                    </li>
                  ))}
                </ul>
              )}
            </div>
          ))}
        </div>
      )}
    </section>
  )
}
