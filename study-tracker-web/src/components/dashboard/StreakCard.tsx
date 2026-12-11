interface Props {
  currentStreak: number
  longestStreak: number
}

/** Card de ofensiva atual e recorde. Valores vindos prontos da API (RNF01). */
export default function StreakCard({ currentStreak, longestStreak }: Props) {
  const active = currentStreak > 0

  return (
    <div
      className={`card-lift rounded-2xl p-5 shadow-sm ring-1 ${
        active
          ? 'bg-ig-gradient text-white ring-ig-pink/40'
          : 'bg-surface text-slate-700 ring-slate-200'
      }`}
    >
      <div className="flex items-center justify-between">
        <p className={`text-sm font-medium ${active ? 'text-white' : 'text-slate-500'}`}>Ofensiva atual</p>
        <span className="text-3xl" aria-hidden>{active ? '🔥' : '💤'}</span>
      </div>
      <p className="mt-2 text-4xl font-extrabold">
        {currentStreak}
        <span className="ml-2 text-base font-semibold">{currentStreak === 1 ? 'dia' : 'dias'}</span>
      </p>
      <p className={`mt-2 text-sm ${active ? 'text-white' : 'text-slate-500'}`}>
        {active ? 'Continue assim — estude hoje para manter a sequência!' : 'Registre um estudo hoje para começar uma ofensiva.'}
      </p>
      <p className={`mt-3 text-xs font-semibold uppercase tracking-wide ${active ? 'text-white/90' : 'text-slate-400'}`}>
        Recorde: {longestStreak} {longestStreak === 1 ? 'dia' : 'dias'}
      </p>
    </div>
  )
}
