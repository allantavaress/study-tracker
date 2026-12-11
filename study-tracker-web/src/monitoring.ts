/**
 * Avisos de erro (Sentry), só quando VITE_SENTRY_DSN está definido na Vercel. Carregado sob demanda:
 * sem o DSN, nada do Sentry entra no carregamento do site.
 */
export function initMonitoring(): void {
  const dsn = import.meta.env.VITE_SENTRY_DSN as string | undefined
  if (!dsn || !import.meta.env.PROD) return
  void import('@sentry/react').then((Sentry) => {
    Sentry.init({
      dsn,
      environment: 'production',
      tracesSampleRate: 0,
      // Servidor dormindo e quedas de rede já têm aviso na tela; não viram alerta
      ignoreErrors: ['Network Error', 'timeout of', 'Failed to fetch', 'Load failed'],
    })
  })
}
