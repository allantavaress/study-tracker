import { useEffect, useState, type FormEvent } from 'react'
import { Link } from 'react-router-dom'
import { getErrorMessage } from '../api/apiClient'
import { inputClass, labelClass, primaryButtonClass } from '../components/common/Modal'
import { EmptyState, ErrorState, LoadingState } from '../components/common/StateViews'
import { Page } from '../components/layout/PageContainer'
import { useApp } from '../context/AppContext'
import { useAuth } from '../context/AuthContext'
import { useApiData } from '../hooks'
import { rankingService } from '../services/rankingService'
import type { RankingAdmin, RankingMember } from '../types'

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

function MembersCard({ data, onSaved }: { data: RankingAdmin; onSaved: (next: RankingAdmin) => void }) {
  const { showToast } = useApp()
  const [busyId, setBusyId] = useState<number | null>(null)
  const participating = data.members.filter((m) => m.inRanking).length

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
        normalmente: só deixa de aparecer no placar, e você pode colocar de volta quando quiser.
      </p>
      <ul className="mt-4 divide-y divide-slate-200">
        {data.members.map((member) => (
          <li key={member.id} data-testid="ranking-member" className="flex items-center gap-3 py-3">
            <div className="min-w-0 flex-1">
              <p className={`font-medium ${member.inRanking ? 'text-slate-900' : 'text-slate-400 line-through'}`}>
                {member.name}
              </p>
              <p className="truncate text-sm text-slate-500">{member.email}</p>
            </div>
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
        <MembersCard data={current} onSaved={setCurrent} />
      </div>
    )
  }

  return (
    <Page title="Gerenciar ranking" subtitle="Títulos e participantes" actions={backLink}>
      {content}
    </Page>
  )
}
