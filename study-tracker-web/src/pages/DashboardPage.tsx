import { Link } from 'react-router-dom'
import AchievementBadge from '../components/gamification/AchievementBadge'
import { EmptyState, ErrorState, LoadingState } from '../components/common/StateViews'
import { primaryButtonClass } from '../components/common/Modal'
import GoalProgressCard from '../components/dashboard/GoalProgressCard'
import StreakCard from '../components/dashboard/StreakCard'
import StudyHeatmap from '../components/dashboard/StudyHeatmap'
import SummaryCards from '../components/dashboard/SummaryCards'
import TodayScheduleCard from '../components/schedule/TodayScheduleCard'
import { Page } from '../components/layout/PageContainer'
import { useApp } from '../context/AppContext'
import { useApiData } from '../hooks'
import { dashboardService } from '../services/dashboardService'
import { formatDate, formatMinutes } from '../utils/formatters'

export default function DashboardPage() {
  const { openGoalForm, openStudyLogForm } = useApp()
  const { data, loading, error, reload } = useApiData(() => dashboardService.get(), [], 'dashboard')

  if (loading && !data) return <LoadingState />
  if (error && !data) return <ErrorState message={error} onRetry={reload} />
  if (!data) return null

  return (
    <Page title="Dashboard" subtitle="Seu progresso de estudos em um só lugar.">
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
            <h2 className="text-lg font-semibold text-slate-900">Metas ativas</h2>
            <Link to="/metas" className="text-sm font-medium text-brand-link hover:underline">
              Gerenciar metas
            </Link>
          </div>
          {data.activeGoals.length === 0 ? (
            <EmptyState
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
            <h2 className="mb-3 text-lg font-semibold text-slate-900">Últimas sessões</h2>
            {data.recentLogs.length === 0 ? (
              <EmptyState title="Nenhum estudo registrado ainda" />
            ) : (
              <ul className="divide-y divide-slate-100 rounded-2xl bg-surface shadow-sm ring-1 ring-slate-200">
                {data.recentLogs.map((log) => (
                  <li key={log.id} className="p-4">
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
                <h2 className="text-lg font-semibold text-slate-900">Conquistas recentes</h2>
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
