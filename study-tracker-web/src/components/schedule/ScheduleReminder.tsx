import { useEffect } from 'react'
import { useApp } from '../../context/AppContext'
import { useAuth } from '../../context/AuthContext'
import { scheduleService } from '../../services/scheduleService'
import { notify } from '../../timer/alerts'
import { todayIso } from '../../utils/formatters'
import { buildScheduleReminder } from '../../utils/scheduleReminder'

/** A partir desta hora, se a matéria do dia ainda não foi estudada, avisa de novo. */
export const LATE_REMINDER_HOUR = 19
const CHECK_EVERY_MS = 20 * 60_000

type Slot = 'open' | 'late'

/**
 * Aviso do cronograma: ao abrir o portal no dia, avisa uma vez o que estudar hoje
 * ("Hoje é segunda: dia de estudar Matemática"); a partir das 19h, se ainda estiver pendente, avisa de novo.
 * Com o app aberto aparece na tela; em segundo plano vira notificação do sistema (se permitida).
 * Sem cronograma, ou com tudo feito, não avisa nada.
 */
export default function ScheduleReminder() {
  const { user } = useAuth()
  const { showToast } = useApp()

  useEffect(() => {
    if (!user) return
    const flagKey = `studytracker.schedule-reminder.${user.id}`
    let running = false

    const check = async () => {
      if (running) return
      const today = todayIso()
      const slot: Slot = new Date().getHours() >= LATE_REMINDER_HOUR ? 'late' : 'open'
      let shown: string | null
      try {
        shown = localStorage.getItem(flagKey)
      } catch {
        return
      }
      // Já avisou neste período (ou já avisou o do fim do dia, que vale pelos dois)
      if (shown === `${today}:${slot}` || shown === `${today}:late`) return

      // Marca antes de consultar: duas verificações ao mesmo tempo (outra aba, montagem dupla) não repetem o aviso
      running = true
      localStorage.setItem(flagKey, `${today}:${slot}`)
      try {
        const schedule = await scheduleService.get()
        if (!schedule) return
        // O lembrete das 19h só sai se o da abertura já foi dado: senão, este é o primeiro do dia
        const reminder = buildScheduleReminder(schedule, slot === 'late' && shown === `${today}:open`)
        if (!reminder) return
        if (document.hidden) notify(reminder.title, reminder.message, 'study-tracker-schedule')
        else showToast({ variant: 'reminder', message: reminder.message })
      } catch {
        // Sem conexão: desfaz a marca para tentar de novo no próximo intervalo
        if (shown === null) localStorage.removeItem(flagKey)
        else localStorage.setItem(flagKey, shown)
      } finally {
        running = false
      }
    }

    void check()
    const id = window.setInterval(() => void check(), CHECK_EVERY_MS)
    const onVisible = () => {
      if (!document.hidden) void check()
    }
    document.addEventListener('visibilitychange', onVisible)
    return () => {
      window.clearInterval(id)
      document.removeEventListener('visibilitychange', onVisible)
    }
  }, [user, showToast])

  return null
}
