import { useEffect, useState, type FormEvent } from 'react'
import { Link } from 'react-router-dom'
import { getErrorMessage } from '../api/apiClient'
import { inputClass, labelClass, primaryButtonClass } from '../components/common/Modal'
import { EmptyState, ErrorState, LoadingState } from '../components/common/StateViews'
import { Page } from '../components/layout/PageContainer'
import ChallengesAdminCard from '../components/ranking/ChallengesAdminCard'
import { useApp } from '../context/AppContext'
import { useAuth } from '../context/AuthContext'
import { useApiData } from '../hooks'
import { rankingService } from '../services/rankingService'
import type { RankingAdmin, RankingMember, TemporaryPassword } from '../types'

const MAX_TITLE = 40

const backLink = (
  <Link to="/ranking" className="text-sm font-medium text-brand-link hover:underline">
    ← Voltar ao ranking
  </Link>
)

function TitlesCard({ data, onSaved }: { data: RankingAdmin; onSaved: (next: RankingAdmin) => void }) {
  const { showToast } = useApp()
  const [first, setFirst] = useState(data.firstTitle ?? '')
  const [last, setLast] = useState(data.lastTitle ?? '')
  const [saving, setSaving] = useState(false)

  useEffect(() => {
    setFirst(data.firstTitle ?? '')
    setLast(data.lastTitle ?? '')
  }, [data.firstTitle, data.lastTitle])

  const changed = first.trim() !== (data.firstTitle ?? '') || last.trim() !== (data.lastTitle ?? '')

  async function handleSubmit(event: FormEvent) {
    event.preventDefault()
    setSaving(true)
    try {
      onSaved(await rankingService.setTitles(first, last))
      showToast({ variant: 'success', message: 'Títulos do ranking salvos.' })
    } catch (err) {
      showToast({ variant: 'error', message: getErrorMessage(err) })
    } finally {
      setSaving(false)
    }
  }

  return (
    <section className="rounded-2xl bg-surface p-6 shadow-sm ring-1 ring-slate-200">
      <h2 className="text-lg font-semibold text-slate-900">Títulos</h2>
      <p className="mt-1 text-sm text-slate-500">
        Aparecem ao lado do nome de quem está em 1º e de quem está em último no período que a pessoa estiver vendo
        (semana, mês ou total). Deixe em branco para não usar.
      </p>
      <form onSubmit={handleSubmit} className="mt-4 grid gap-4 sm:grid-cols-2">
        <div>
          <label htmlFor="title-first" className={labelClass}>👑 Título do 1º lugar</label>
          <input
            id="title-first"
            className={inputClass}
            maxLength={MAX_TITLE}
            placeholder="Ex.: Rei dos Estudos"
            value={first}
            onChange={(e) => setFirst(e.target.value)}
          />
        </div>
        <div>
          <label htmlFor="title-last" className={labelClass}>🐢 Título do último lugar</label>
          <input
            id="title-last"
            className={inputClass}
            maxLength={MAX_TITLE}
            placeholder="Ex.: Lanterninha"
            value={last}
            onChange={(e) => setLast(e.target.value)}
          />
        </div>
        <div className="sm:col-span-2">
          <button type="submit" className={primaryButtonClass} disabled={saving || !changed}>
            {saving ? 'Salvando…' : 'Salvar títulos'}
          </button>
        </div>
      </form>
    </section>
  )
}

/** Meta semanal do grupo, em horas (a API guarda em minutos). */
function GroupGoalCard({ data, onSaved }: { data: RankingAdmin; onSaved: (next: RankingAdmin) => void }) {
  const { showToast } = useApp()
  const toHours = (minutes: number | null) => (minutes ? String(Math.round((minutes / 60) * 10) / 10) : '')
  const [hours, setHours] = useState(toHours(data.groupWeeklyGoalMinutes))
  const [saving, setSaving] = useState(false)

  useEffect(() => setHours(toHours(data.groupWeeklyGoalMinutes)), [data.groupWeeklyGoalMinutes])

  const parsed = hours.trim() === '' ? 0 : Number(hours.replace(',', '.'))
  const valid = Number.isFinite(parsed) && parsed >= 0 && parsed <= 8400
  const minutes = valid ? Math.round(parsed * 60) : 0
  const changed = valid && minutes !== (data.groupWeeklyGoalMinutes ?? 0)

  async function handleSubmit(event: FormEvent) {
    event.preventDefault()
    setSaving(true)
    try {
      onSaved(await rankingService.setGroupGoal(minutes > 0 ? minutes : null))
      showToast({ variant: 'success', message: minutes > 0 ? 'Meta do grupo salva.' : 'Meta do grupo removida.' })
    } catch (err) {
      showToast({ variant: 'error', message: getErrorMessage(err) })
    } finally {
      setSaving(false)
    }
  }

  return (
    <section className="rounded-2xl bg-surface p-6 shadow-sm ring-1 ring-slate-200">
      <h2 className="text-lg font-semibold text-slate-900">Meta do grupo</h2>
      <p className="mt-1 text-sm text-slate-500">
        Horas que todos os participantes, somados, devem estudar por semana. Aparece como uma barra no ranking, e todos
        recebem um aviso quando o grupo bate a meta. Deixe em branco para não usar.
      </p>
      <form onSubmit={handleSubmit} className="mt-4 flex flex-wrap items-end gap-3">
        <div>
          <label htmlFor="group-goal" className={labelClass}>🤝 Horas por semana</label>
          <input
            id="group-goal"
            className={`${inputClass} w-40`}
            inputMode="decimal"
            placeholder="Ex.: 30"
            value={hours}
            onChange={(e) => setHours(e.target.value)}
          />
        </div>
        <button type="submit" className={primaryButtonClass} disabled={saving || !changed}>
          {saving ? 'Salvando…' : 'Salvar meta'}
        </button>
        {!valid && <p className="w-full text-sm text-red-600">Informe um número de horas válido.</p>}
      </form>
    </section>
  )
}

/** Senha provisória recém-gerada: aparece uma vez para o admin passar ao amigo. */
function TemporaryPasswordBox({ result, onClose }: { result: TemporaryPassword; onClose: () => void }) {
  const [copied, setCopied] = useState(false)
  async function copy() {
    try {
      await navigator.clipboard.writeText(result.temporaryPassword)
      setCopied(true)
    } catch {
      setCopied(false)
    }
  }
  return (
    <div
      role="alert"
      className="mt-4 rounded-xl bg-emerald-50 p-4 text-sm text-[#064e3b] ring-1 ring-emerald-200 dark:bg-emerald-500/10 dark:text-[#a7f3d0] dark:ring-emerald-500/30"
    >
      <p>
        Senha provisória de <strong>{result.name}</strong> ({result.email}). Passe para a pessoa: ao entrar, o app pede
        para ela criar a própria senha. Ela não aparece de novo depois que você fechar este aviso.
      </p>
      <div className="mt-3 flex flex-wrap items-center gap-2">
        <code data-testid="temporary-password" className="rounded-lg bg-white px-3 py-1.5 font-mono text-base tracking-wider text-[#121212]">
          {result.temporaryPassword}
        </code>
        <button type="button" onClick={copy} className="rounded-lg px-3 py-1.5 font-medium ring-1 ring-current">
          {copied ? 'Copiada ✓' : 'Copiar'}
        </button>
        <button type="button" onClick={onClose} className="rounded-lg px-3 py-1.5 font-medium underline">
          Fechar
        </button>
      </div>
    </div>
  )
}

function MembersCard({ data, onSaved }: { data: RankingAdmin; onSaved: (next: RankingAdmin) => void }) {
  const { showToast } = useApp()
  const { user } = useAuth()
  const [busyId, setBusyId] = useState<number | null>(null)
  const [tempPassword, setTempPassword] = useState<TemporaryPassword | null>(null)
  const participating = data.members.filter((m) => m.inRanking).length

  async function resetPassword(member: RankingMember) {
    if (!window.confirm(`Gerar uma senha provisória para ${member.name}? A senha atual dela deixa de funcionar.`)) return
    setBusyId(member.id)
    try {
      setTempPassword(await rankingService.resetPassword(member.id))
    } catch (err) {
      showToast({ variant: 'error', message: getErrorMessage(err) })
    } finally {
      setBusyId(null)
    }
  }

  async function toggle(member: RankingMember) {
    setBusyId(member.id)
    try {
      onSaved(await rankingService.setMember(member.id, !member.inRanking))
      showToast({
        variant: 'success',
        message: member.inRanking ? `${member.name} saiu do ranking.` : `${member.name} voltou para o ranking.`,
      })
    } catch (err) {
      showToast({ variant: 'error', message: getErrorMessage(err) })
    } finally {
      setBusyId(null)
    }
  }

  return (
    <section className="rounded-2xl bg-surface p-6 shadow-sm ring-1 ring-slate-200">
      <h2 className="text-lg font-semibold text-slate-900">Participantes</h2>
      <p className="mt-1 text-sm text-slate-500">
        {participating} de {data.members.length} contas aparecem no ranking. Quem sai continua usando o app
        normalmente: só deixa de aparecer no placar, e você pode colocar de volta quando quiser. Se alguém esquecer a
        senha, use "Nova senha".
      </p>
      {tempPassword && <TemporaryPasswordBox result={tempPassword} onClose={() => setTempPassword(null)} />}
      <ul className="mt-4 divide-y divide-slate-200">
        {data.members.map((member) => (
          <li key={member.id} data-testid="ranking-member" className="flex items-center gap-3 py-3">
            <div className="min-w-0 flex-1">
              <p className={`font-medium ${member.inRanking ? 'text-slate-900' : 'text-slate-400 line-through'}`}>
                {member.name}
              </p>
              <p className="truncate text-sm text-slate-500">{member.email}</p>
            </div>
            {member.id !== user?.id && (
              <button
                type="button"
                disabled={busyId === member.id}
                onClick={() => resetPassword(member)}
                aria-label={`Nova senha para ${member.name}`}
                className="shrink-0 rounded-lg px-2.5 py-1 text-xs font-medium text-slate-600 ring-1 ring-slate-200 hover:bg-slate-100 disabled:opacity-50"
              >
                🔑 Nova senha
              </button>
            )}
            <button
              type="button"
              role="switch"
              aria-checked={member.inRanking}
              aria-label={`${member.name} no ranking`}
              disabled={busyId === member.id}
              onClick={() => toggle(member)}
              className={`relative h-6 w-11 shrink-0 rounded-full transition disabled:opacity-50 ${
                member.inRanking ? 'bg-emerald-500' : 'bg-slate-300'
              }`}
            >
              <span
                className={`absolute top-0.5 h-5 w-5 rounded-full bg-white shadow transition-all ${
                  member.inRanking ? 'left-[22px]' : 'left-0.5'
                }`}
              />
            </button>
          </li>
        ))}
      </ul>
    </section>
  )
}

/** Gestão do ranking (só admin): títulos do 1º e do último e quem participa. */
export default function RankingAdminPage() {
  const { user } = useAuth()
  const isAdmin = Boolean(user?.admin)
  const { data, loading, error, reload } = useApiData(
    () => (isAdmin ? rankingService.getAdmin() : Promise.resolve(null)),
    [isAdmin],
  )
  const [current, setCurrent] = useState<RankingAdmin | null>(null)
  useEffect(() => setCurrent(data), [data])

  let content
  if (!isAdmin) {
    content = <EmptyState title="Área do administrador" description="Só o administrador pode gerenciar o ranking." action={backLink} />
  } else if (loading && !current) {
    content = <LoadingState label="Carregando…" />
  } else if (error && !current) {
    content = <ErrorState message={error} onRetry={reload} />
  } else if (current) {
    content = (
      <div className="space-y-6">
        <TitlesCard data={current} onSaved={setCurrent} />
        <GroupGoalCard data={current} onSaved={setCurrent} />
        <ChallengesAdminCard />
        <MembersCard data={current} onSaved={setCurrent} />
      </div>
    )
  }

  return (
    <Page title="Gerenciar ranking" subtitle="Títulos, meta do grupo, desafios e participantes" actions={backLink}>
      {content}
    </Page>
  )
}
