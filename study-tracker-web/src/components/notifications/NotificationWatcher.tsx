import { useEffect, useRef } from 'react'
import { useApp } from '../../context/AppContext'
import { notificationService } from '../../services/notificationService'

const CHECK_EVERY_MS = 2 * 60 * 1000

/**
 * Busca os avisos não lidos (ex.: "Jonas te ultrapassou") e mostra cada um como toast. Com o site
 * fechado, quem ativou as notificações push recebe os mesmos avisos pelo sistema.
 */
export default function NotificationWatcher() {
  const { showToast, notifyChange } = useApp()
  const running = useRef(false)

  useEffect(() => {
    let cancelled = false
    async function check() {
      if (running.current || document.visibilityState === 'hidden') return
      running.current = true
      try {
        const unread = await notificationService.unread()
        if (cancelled || unread.length === 0) return
        await notificationService.markRead(unread[unread.length - 1].id)
        unread.forEach((n) => showToast({ variant: 'reminder', message: n.message }))
        notifyChange() // o ranking na tela se atualiza com quem passou quem
      } catch {
        // Sem conexão: tenta na próxima
      } finally {
        running.current = false
      }
    }
    void check()
    const id = window.setInterval(check, CHECK_EVERY_MS)
    const onVisible = () => {
      if (document.visibilityState === 'visible') void check()
    }
    document.addEventListener('visibilitychange', onVisible)
    return () => {
      cancelled = true
      window.clearInterval(id)
      document.removeEventListener('visibilitychange', onVisible)
    }
  }, [showToast, notifyChange])

  return null
}
