import { useState } from 'react'
import { Link } from 'react-router-dom'
import AchievementBadge from '../components/gamification/AchievementBadge'
import { EmptyState, ErrorState, LoadingState } from '../components/common/StateViews'
import { primaryButtonClass } from '../components/common/Modal'
import GoalProgressCard from '../components/dashboard/GoalProgressCard'
import StreakCard from '../components/dashboard/StreakCard'
import StudyHeatmap from '../components/dashboard/StudyHeatmap'
import SummaryCards from '../components/dashboard/SummaryCards'
import ReviewsCard from '../components/reviews/ReviewsCard'
import TodayScheduleCard from '../components/schedule/TodayScheduleCard'
import { Page } from '../components/layout/PageContainer'
import { useApp } from '../context/AppContext'
import { useAuth } from '../context/AuthContext'
import { useApiData } from '../hooks'
import { dashboardService } from '../services/dashboardService'
import { formatDate, formatMinutes } from '../utils/formatters'

/** "Bom dia" / "Boa tarde" / "Boa noite" pela hora local. */
function greeting(hour: number): string {
  if (hour >= 5 && hour < 12) return 'Bom dia'
  if (hour >= 12 && hour < 18) return 'Boa tarde'
  return 'Boa noite'
}

function SectionTitle({ icon, children }: { icon: string; children: string }) {
  return (
    <h2 className="flex items-center gap-2 text-lg font-semibold text-slate-900">
      <span aria-hidden className="text-base">{icon}</span>
      {children}
    </h2>
  )
}

export default function DashboardPage() {
  const { openGoalForm, openStudyLogForm } = useApp()
  const { user } = useAuth()
  const { data, loading, error, reload } = useApiData(() => dashboardService.get(), [], 'dashboard')
  // Hora da abertura da tela (saudação e data do cabeçalho)
  const [now] = useState(() => new Date())

  if (loading && !data) return <LoadingState />
  if (error && !data) return <ErrorState message={error} onRetry={reload} />
  if (!data) return null

  return (
    <Page
      title={user ? `${greeting(now.getHours())}, ${user.name.split(/\s+/)[0]}! 👋` : 'Dashboard'}
      subtitle={now.toLocaleDateString('pt-BR', { weekday: 'long', day: 'numeric', month: 'long' }).replace(/^./, (c) => c.toUpperCase()) + ' · seu progresso em um só lugar.'}
    >
      {data.streakAtRisk && (
        <div
          role="status"
          className="mb-6 flex flex-wrap items-center justify-between gap-3 rounded-2xl bg-amber-50 px-5 py-4 ring-1 ring-amber-200 dark:bg-amber-400/10 dark:ring-amber-400/30"
        >
          <p className="text-sm text-amber-900 dark:text-amber-100">
            <span aria-hidden>🔥 </span>
            <strong>
              Sua ofensiva de {data.currentStreak} {data.currentStreak === 1 ? 'dia' : 'dias'} acaba hoje.
            </strong>{' '}
            Estude pelo menos {data.minStreakMinutes} min para mantê-la.
          </p>
          <button type="button" className={primaryButtonClass} onClick={() => openStudyLogForm()}>
            Registrar estudo
          </button>
        </div>
      )}

      <TodayScheduleCard />
      <ReviewsCard />

      <div className="grid grid-cols-1 gap-4 sm:grid-cols-2 lg:grid-cols-4">
        <StreakCard currentStreak={data.currentStreak} longestStreak={data.longestStreak} />
        <SummaryCards data={data} />
      </div>

      <div className="mt-8">
        <StudyHeatmap />
      </div>

      <div className="mt-8 grid grid-cols-1 gap-8 lg:grid-cols-3">
        <section className="lg:col-span-2">
          <div className="mb-3 flex items-center justify-between">
            <SectionTitle icon="🎯">Metas ativas</SectionTitle>
            <Link to="/metas" className="text-sm font-medium text-brand-link hover:underline">
              Gerenciar metas
            </Link>
          </div>
          {data.activeGoals.length === 0 ? (
            <EmptyState
              icon="🎯"
              title="Nenhuma meta em andamento"
              description="Crie uma meta mensurável (horas ou questões) para acompanhar seu avanço."
              action={
                <button type="button" className={primaryButtonClass} onClick={() => openGoalForm()}>
                  Criar meta
                </button>
              }
            />
          ) : (
            <div className="grid grid-cols-1 gap-4 md:grid-cols-2">
              {data.activeGoals.map((goal) => (
                <div key={goal.id} className="flex flex-col gap-2">
                  <GoalProgressCard goal={goal} />
                  <button
                    type="button"
                    onClick={() => openStudyLogForm(goal.id)}
                    className="self-start text-sm font-medium text-brand-link hover:underline"
                  >
                    + Registrar estudo nesta meta
                  </button>
                </div>
              ))}
            </div>
          )}
        </section>

        <aside className="space-y-8">
          <section>
            <div className="mb-3">
              <SectionTitle icon="🕒">Últimas sessões</SectionTitle>
            </div>
            {data.recentLogs.length === 0 ? (
              <EmptyState icon="📖" title="Nenhum estudo registrado ainda" description="Use “+ Registrar estudo” no topo." />
            ) : (
              <ul className="divide-y divide-slate-100 overflow-hidden rounded-2xl bg-surface shadow-sm ring-1 ring-slate-200">
                {data.recentLogs.map((log) => (
                  <li key={log.id} className="p-4 transition-colors hover:bg-slate-50">
                    <div className="flex items-baseline justify-between gap-2">
                      <p className="truncate text-sm font-semibold text-slate-800">{log.topic}</p>
                      <span className="shrink-0 text-xs font-medium text-brand-link">
                        {formatMinutes(log.durationMinutes)}
                      </span>
                    </div>
                    <p className="mt-0.5 truncate text-xs text-slate-500">
                      {log.goalTitle} · {formatDate(log.studyDate)}
                    </p>
                  </li>
                ))}
              </ul>
            )}
          </section>

          {data.recentAchievements.length > 0 && (
            <section>
              <div className="mb-3 flex items-center justify-between">
                <SectionTitle icon="🏆">Conquistas recentes</SectionTitle>
                <Link to="/conquistas" className="text-sm font-medium text-brand-link hover:underline">
                  Ver todas
                </Link>
              </div>
              <div className="space-y-2">
                {data.recentAchievements.slice(0, 3).map((achievement) => (
                  <AchievementBadge key={achievement.code} achievement={achievement} compact />
                ))}
              </div>
            </section>
          )}
        </aside>
      </div>
    </Page>
  )
}
