import { useEffect } from 'react'
import { useApp } from '../../context/AppContext'
import { useAuth } from '../../context/AuthContext'
import { dashboardService } from '../../services/dashboardService'
import { notify } from '../../timer/alerts'
import { todayIso } from '../../utils/formatters'

const REMINDER_HOUR = 19
const CHECK_EVERY_MS = 20 * 60_000

/**
 * Lembrete de fim de dia: a partir das 19h, se a ofensiva ainda nao foi garantida hoje, avisa uma vez
 * (notificacao do sistema com o app em segundo plano; aviso na tela se estiver aberto).
 * Funciona enquanto o app estiver aberto (aba ou app instalado); com ele fechado nao ha como avisar
 * sem um servidor de push.
 */
export default function StreakReminder() {
  const { user } = useAuth()
  const { showToast } = useApp()

  useEffect(() => {
    if (!user) return
    const flagKey = `studytracker.reminder.${user.id}`

    const check = async () => {
      if (new Date().getHours() < REMINDER_HOUR) return
      const today = todayIso()
      try {
        if (localStorage.getItem(flagKey) === today) return
      } catch {
        return
      }
      try {
        const dashboard = await dashboardService.get()
        if (!dashboard.streakAtRisk) return
        const message = `Sua ofensiva de ${dashboard.currentStreak} ${dashboard.currentStreak === 1 ? 'dia' : 'dias'} acaba hoje. Estude pelo menos ${dashboard.minStreakMinutes} min para mantê-la!`
        localStorage.setItem(flagKey, today)
        if (document.hidden) notify('🔥 Não perca sua ofensiva', message)
        else showToast({ variant: 'error', message })
      } catch {
        /* sem conexao: tenta de novo no proximo intervalo */
      }
    }

    void check()
    const id = window.setInterval(() => void check(), CHECK_EVERY_MS)
    return () => window.clearInterval(id)
  }, [user, showToast])

  return null
}
