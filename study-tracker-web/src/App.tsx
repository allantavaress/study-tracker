import { BrowserRouter, Navigate, Route, Routes } from 'react-router-dom'
import { GuestOnly, RequireAuth } from './components/auth/RouteGuards'
import ServerWakeBanner from './components/common/ServerWakeBanner'
import PageContainer from './components/layout/PageContainer'
import { AppProvider } from './context/AppContext'
import { AuthProvider } from './context/AuthContext'
import AccountPage from './pages/AccountPage'
import AchievementsPage from './pages/AchievementsPage'
import DashboardPage from './pages/DashboardPage'
import GoalsPage from './pages/GoalsPage'
import HistoryPage from './pages/HistoryPage'
import LoginPage from './pages/LoginPage'
import RankingPage from './pages/RankingPage'
import RegisterPage from './pages/RegisterPage'
import RankingAdminPage from './pages/RankingAdminPage'
import SchedulePage from './pages/SchedulePage'
import { TimerProvider } from './timer/TimerContext'

/** Rotas da aplicacao: login/cadastro publicos, o resto exige usuario autenticado. */
export default function App() {
  return (
    <BrowserRouter>
      <ServerWakeBanner />
      <AuthProvider>
        <Routes>
          <Route element={<GuestOnly />}>
            <Route path="login" element={<LoginPage />} />
            <Route path="cadastro" element={<RegisterPage />} />
          </Route>

          <Route element={<RequireAuth />}>
            <Route
              element={
                <AppProvider>
                  <TimerProvider>
                    <PageContainer />
                  </TimerProvider>
                </AppProvider>
              }
            >
              <Route index element={<DashboardPage />} />
              <Route path="metas" element={<GoalsPage />} />
              <Route path="cronograma" element={<SchedulePage />} />
              <Route path="historico" element={<HistoryPage />} />
              <Route path="conquistas" element={<AchievementsPage />} />
              <Route path="ranking" element={<RankingPage />} />
              <Route path="ranking/gerenciar" element={<RankingAdminPage />} />
              <Route path="conta" element={<AccountPage />} />
            </Route>
          </Route>

          <Route path="*" element={<Navigate to="/" replace />} />
        </Routes>
      </AuthProvider>
    </BrowserRouter>
  )
}
