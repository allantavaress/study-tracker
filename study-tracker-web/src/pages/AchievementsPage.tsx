import { ErrorState, LoadingState } from '../components/common/StateViews'
import AchievementBadge from '../components/gamification/AchievementBadge'
import { Page } from '../components/layout/PageContainer'
import { useApiData } from '../hooks'
import { dashboardService } from '../services/dashboardService'

export default function AchievementsPage() {
  const { data, loading, error, reload } = useApiData(() => dashboardService.listAchievements(), [], 'achievements')

  if (loading && !data) return <LoadingState />
  if (error && !data) return <ErrorState message={error} onRetry={reload} />
  if (!data) return null

  const unlocked = data.filter((a) => a.unlocked).length

  return (
    <Page title="Conquistas" subtitle={`${unlocked} de ${data.length} medalhas desbloqueadas.`}>
      <div className="grid grid-cols-1 gap-4 sm:grid-cols-2 lg:grid-cols-4">
        {data.map((achievement) => (
          <AchievementBadge key={achievement.code} achievement={achievement} />
        ))}
      </div>
    </Page>
  )
}
