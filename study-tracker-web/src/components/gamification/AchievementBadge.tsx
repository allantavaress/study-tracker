import type { Achievement } from '../../types'
import { formatDate } from '../../utils/formatters'

const ICONS: Record<string, string> = {
  footprints: '👣',
  flame: '🔥',
  calendar: '📅',
  shield: '🛡️',
  timer: '⏱️',
  mountain: '🏔️',
  pencil: '✍️',
  trophy: '🏆',
}

export function achievementIcon(icon: string): string {
  return ICONS[icon] ?? '🏅'
}

interface Props {
  achievement: Achievement
  compact?: boolean
}

export default function AchievementBadge({ achievement, compact = false }: Props) {
  const { unlocked } = achievement

  if (compact) {
    return (
      <div
        className="flex items-center gap-3 rounded-xl bg-amber-50 px-3 py-2 ring-1 ring-amber-200 dark:bg-amber-400/10 dark:ring-amber-400/30"
        title={achievement.description}
      >
        <span className="text-2xl">{achievementIcon(achievement.icon)}</span>
        <div className="min-w-0">
          <p className="truncate text-sm font-semibold text-amber-900 dark:text-amber-100">{achievement.title}</p>
          <p className="truncate text-xs text-amber-700 dark:text-amber-300">{achievement.description}</p>
        </div>
      </div>
    )
  }

  return (
    <div
      className={`flex flex-col items-center rounded-2xl p-5 text-center ring-1 transition ${
        unlocked
          ? 'bg-surface shadow-sm ring-amber-200 dark:ring-amber-400/30'
          : 'bg-slate-100 opacity-70 ring-slate-200'
      }`}
    >
      {/* Conquista desbloqueada ganha o anel degradê, como um "story" do Instagram */}
      <span
        className={`flex h-[72px] w-[72px] items-center justify-center rounded-full p-[3px] ${
          unlocked ? 'animate-pop bg-ig-gradient' : 'bg-slate-200'
        }`}
      >
        <span
          className={`flex h-full w-full items-center justify-center rounded-full border-2 border-surface text-3xl ${
            unlocked ? 'bg-slate-50' : 'bg-slate-100 grayscale'
          }`}
        >
          {unlocked ? achievementIcon(achievement.icon) : '🔒'}
        </span>
      </span>
      <h3 className={`mt-3 font-semibold ${unlocked ? 'text-slate-900' : 'text-slate-500'}`}>
        {achievement.title}
      </h3>
      <p className="mt-1 text-sm text-slate-500">{achievement.description}</p>
      <p className={`mt-3 text-xs font-medium ${unlocked ? 'text-ig-pink' : 'text-slate-500'}`}>
        {unlocked ? `Desbloqueada em ${formatDate(achievement.unlockedAt)}` : 'Bloqueada'}
      </p>
    </div>
  )
}
