/** Avisos de fim de fase do Pomodoro: um "plim" curto e, com a aba em segundo plano, uma notificacao. */

let audioContext: AudioContext | null = null

export function playChime(): void {
  try {
    audioContext ??= new AudioContext()
    const ctx = audioContext
    const notes = [880, 1318.5] // La5, Mi6
    notes.forEach((frequency, index) => {
      const oscillator = ctx.createOscillator()
      const gain = ctx.createGain()
      const startAt = ctx.currentTime + index * 0.18
      oscillator.type = 'sine'
      oscillator.frequency.value = frequency
      gain.gain.setValueAtTime(0.0001, startAt)
      gain.gain.exponentialRampToValueAtTime(0.25, startAt + 0.02)
      gain.gain.exponentialRampToValueAtTime(0.0001, startAt + 0.5)
      oscillator.connect(gain).connect(ctx.destination)
      oscillator.start(startAt)
      oscillator.stop(startAt + 0.55)
    })
  } catch {
    /* sem audio disponivel */
  }
}

export function notificationsSupported(): boolean {
  return typeof window !== 'undefined' && 'Notification' in window
}

/** Pede permissao uma unica vez (so quando a pessoa inicia um Pomodoro). */
export function requestNotificationPermission(): void {
  if (notificationsSupported() && Notification.permission === 'default') {
    void Notification.requestPermission().catch(() => undefined)
  }
}

export function notify(title: string, body: string, tag = 'study-tracker-timer'): void {
  if (!notificationsSupported() || Notification.permission !== 'granted' || !document.hidden) return
  const options: NotificationOptions = { body, icon: '/icons/icon-192.png', tag }
  // No celular (PWA) so o service worker consegue mostrar notificacoes
  const fallback = () => {
    try {
      new Notification(title, options)
    } catch {
      /* ignore */
    }
  }
  if (!navigator.serviceWorker) {
    fallback()
    return
  }
  navigator.serviceWorker
    .getRegistration()
    .then(async (registration) => {
      if (registration) await registration.showNotification(title, options)
      else fallback()
    })
    .catch(fallback)
}
