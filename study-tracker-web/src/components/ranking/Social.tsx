import { useState } from 'react'
import type { Challenge, ChallengeWeek, ReactionItem } from '../../types'
import { formatDate, formatMinutes } from '../../utils/formatters'

export const challengeValue = (c: Pick<Challenge, 'metric'>, value: number) =>
  c.metric === 'MINUTES' ? formatMinutes(value) : `${value} ${value === 1 ? 'questão' : 'questões'}`

/** Reações recebidas na semana; quem não é a própria pessoa pode tocar para dar/tirar. */
export function ReactionBar({
  emojis,
  item,
  canReact,
  onReact,
  onGradient = false,
  name,
}: {
  emojis: string[]
  item: ReactionItem | undefined
  canReact: boolean
  onReact: (emoji: string) => void
  onGradient?: boolean
  name: string
}) {
  const counts = item?.counts ?? {}
  const mine = item?.mine ?? []
  const visible = canReact ? emojis : emojis.filter((e) => counts[e])
  if (visible.length === 0) return null
  return (
    <div className="flex flex-wrap items-center justify-center gap-1" data-testid="reaction-bar">
      {visible.map((emoji) => {
        const given = mine.includes(emoji)
        const count = counts[emoji] ?? 0
        const base = onGradient
          ? given
            ? 'bg-white/35 ring-white/60'
            : 'bg-white/15 ring-white/25 hover:bg-white/25'
          : given
            ? 'bg-brand-50 ring-brand-500/50'
            : 'bg-slate-100/70 ring-slate-200 hover:bg-slate-100'
        const label = canReact
          ? `${given ? 'Tirar' : 'Dar'} ${emoji} para ${name}${count ? ` (${count} na semana)` : ''}`
          : `${count} ${emoji} na semana`
        return canReact ? (
          <button
            key={emoji}
            type="button"
            aria-pressed={given}
            aria-label={label}
            title={label}
            onClick={() => onReact(emoji)}
            className={`inline-flex items-center gap-1 rounded-full px-2 py-0.5 text-xs ring-1 ${base}`}
          >
            <span aria-hidden>{emoji}</span>
            {count > 0 && <span className="font-semibold tabular-nums">{count}</span>}
          </button>
        ) : (
          <span key={emoji} title={label} className={`inline-flex items-center gap-1 rounded-full px-2 py-0.5 text-xs ring-1 ${base}`}>
            <span aria-hidden>{emoji}</span>
            <span className="font-semibold tabular-nums">{count}</span>
          </span>
        )
      })}
    </div>
  )
}

/** Selo de quem cumpriu desafios da semana. */
export function ChallengeSeal({ titles, onGradient = false }: { titles: string[]; onGradient?: boolean }) {
  if (titles.length === 0) return null
  const label = `Cumpriu ${titles.length === 1 ? 'o desafio' : 'os desafios'}: ${titles.join(', ')}`
  return (
    <span
      data-testid="challenge-seal"
      title={label}
      aria-label={label}
      className={`inline-flex items-center rounded-full px-1.5 text-sm ${onGradient ? 'bg-white/20' : 'bg-violet-100 dark:bg-violet-500/20'}`}
    >
      🏅{titles.length > 1 && <span className="ml-0.5 text-xs font-bold">{titles.length}</span>}
    </span>
  )
}

function ChallengeRow({ challenge }: { challenge: Challenge }) {
  const [open, setOpen] = useState(false)
  const percent = Math.min(100, Math.round((challenge.myValue / challenge.target) * 100))
  const completers = challenge.participants.filter((p) => p.done)
  return (
    <li className="rounded-xl bg-slate-50 p-4 ring-1 ring-slate-200 dark:bg-white/5" data-testid="challenge">
      <div className="flex flex-wrap items-baseline justify-between gap-2">
        <p className="font-semibold text-slate-900">
          {challenge.myDone ? '🏅 ' : '🎯 '}
          {challenge.title}
        </p>
        <span className="text-sm text-slate-500">Meta: {challengeValue(challenge, challenge.target)}</span>
      </div>
      <div
        className="mt-2 h-2.5 overflow-hidden rounded-full bg-slate-200"
        role="progressbar"
        aria-valuemin={0}
        aria-valuemax={100}
        aria-valuenow={percent}
        aria-label={`Seu progresso no desafio ${challenge.title}`}
      >
        <div
          className={`h-full rounded-full transition-[width] duration-700 ${challenge.myDone ? 'bg-emerald-500' : 'bg-ig-gradient'}`}
          style={{ width: `${percent}%` }}
        />
      </div>
      <p className="mt-1.5 text-sm text-slate-600">
        Você: {challengeValue(challenge, challenge.myValue)}
        {challenge.myDone ? ' — cumprido! 🎉' : ` — faltam ${challengeValue(challenge, challenge.target - challenge.myValue)}`}
      </p>
      <div className="mt-2 flex flex-wrap items-center gap-2 text-sm">
        <span className="text-slate-500">
          {completers.length === 0
            ? 'Ninguém cumpriu ainda.'
            : `🏅 ${completers.map((p) => (p.isCurrentUser ? 'você' : p.name.split(' ')[0])).join(', ')}`}
        </span>
        <button type="button" className="text-xs font-medium text-brand-link hover:underline" onClick={() => setOpen((v) => !v)}>
          {open ? 'Esconder' : 'Ver todos'}
        </button>
      </div>
      {open && (
        <ul className="mt-2 space-y-1 text-sm">
          {challenge.participants.map((p) => (
            <li key={p.userId} className="flex justify-between gap-2">
              <span className={p.isCurrentUser ? 'font-semibold text-slate-900' : 'text-slate-700'}>
                {p.done ? '🏅 ' : ''}
                {p.name}
                {p.isCurrentUser && ' (você)'}
              </span>
              <span className="tabular-nums text-slate-500">{challengeValue(challenge, p.value)}</span>
            </li>
          ))}
        </ul>
      )}
    </li>
  )
}

export function ChallengesCard({ week }: { week: ChallengeWeek }) {
  if (week.items.length === 0) return null
  return (
    <section aria-label="Desafios da semana" className="rounded-2xl bg-surface p-4 shadow-sm ring-1 ring-slate-200 sm:p-5">
      <div className="flex flex-wrap items-baseline justify-between gap-2">
        <h2 className="font-semibold text-slate-900">🏁 Desafios da semana</h2>
        <span className="text-sm text-slate-500">
          {formatDate(week.from)} a {formatDate(week.to)}
        </span>
      </div>
      <ul className="mt-3 grid gap-3 md:grid-cols-2">
        {week.items.map((c) => (
          <ChallengeRow key={c.id} challenge={c} />
        ))}
      </ul>
    </section>
  )
}
