import axios from 'axios'
import { useEffect, useRef, useState, type FormEvent, type ReactNode } from 'react'
import { getErrorMessage } from '../api/apiClient'
import PasswordInput from '../components/auth/PasswordInput'
import { labelClass, primaryButtonClass, secondaryButtonClass } from '../components/common/Modal'
import { Page } from '../components/layout/PageContainer'
import { useApp } from '../context/AppContext'
import { useAuth } from '../context/AuthContext'
import {
  canPromptInstall,
  isRunningInstalled,
  promptInstall,
  subscribeInstallAvailability,
} from '../pwa/pwa'
import { authService } from '../services/authService'
import { studyLogService } from '../services/studyLogService'
import { currentSubscription, disablePush, enablePush, pushSupported } from '../pwa/push'
import { notificationService } from '../services/notificationService'
import { notificationsSupported } from '../timer/alerts'

const MIN_PASSWORD = 8

function Card({ title, description, children }: { title: string; description?: string; children: ReactNode }) {
  return (
    <section className="rounded-2xl bg-surface p-6 shadow-sm ring-1 ring-slate-200">
      <h2 className="text-lg font-semibold text-slate-900">{title}</h2>
      {description && <p className="mt-1 text-sm text-slate-500">{description}</p>}
      <div className="mt-4">{children}</div>
    </section>
  )
}

function Feedback({ kind, children }: { kind: 'error' | 'success'; children: ReactNode }) {
  const styles =
    kind === 'error'
      ? 'bg-red-50 text-red-700 ring-red-200 dark:bg-red-500/10 dark:text-red-300 dark:ring-red-500/30'
      : 'bg-emerald-50 text-emerald-800 ring-emerald-200 dark:bg-emerald-500/10 dark:text-emerald-300 dark:ring-emerald-500/30'
  return (
    <p role={kind === 'error' ? 'alert' : 'status'} className={`rounded-lg px-3 py-2 text-sm ring-1 ${styles}`}>
      {children}
    </p>
  )
}

function ChangePasswordCard() {
  const { markPasswordChanged } = useAuth()
  const [current, setCurrent] = useState('')
  const [next, setNext] = useState('')
  const [confirmation, setConfirmation] = useState('')
  const [saving, setSaving] = useState(false)
  const [error, setError] = useState<string | null>(null)
  const [done, setDone] = useState(false)

  const mismatch = confirmation.length > 0 && confirmation !== next
  const canSubmit = !saving && current && next.length >= MIN_PASSWORD && confirmation === next

  async function handleSubmit(event: FormEvent) {
    event.preventDefault()
    if (!canSubmit) return
    setSaving(true)
    setError(null)
    setDone(false)
    try {
      await authService.changePassword(current, next)
      markPasswordChanged()
      setDone(true)
      setCurrent('')
      setNext('')
      setConfirmation('')
    } catch (err) {
      setError(getErrorMessage(err))
    } finally {
      setSaving(false)
    }
  }

  return (
    <Card title="Alterar senha">
      <form onSubmit={handleSubmit} className="max-w-sm space-y-4" noValidate>
        {error && <Feedback kind="error">{error}</Feedback>}
        {done && <Feedback kind="success">Senha alterada com sucesso.</Feedback>}
        <div>
          <label htmlFor="pwd-current" className={labelClass}>Senha atual</label>
          <PasswordInput id="pwd-current" autoComplete="current-password" maxLength={72} value={current}
            onChange={(e) => setCurrent(e.target.value)} />
        </div>
        <div>
          <label htmlFor="pwd-new" className={labelClass}>Nova senha</label>
          <PasswordInput id="pwd-new" autoComplete="new-password" maxLength={72} value={next}
            onChange={(e) => setNext(e.target.value)} aria-describedby="pwd-new-hint" />
          <p id="pwd-new-hint" className={`mt-1 text-xs ${next && next.length < MIN_PASSWORD ? 'text-red-600 dark:text-red-400' : 'text-slate-500'}`}>
            Mínimo de {MIN_PASSWORD} caracteres.
          </p>
        </div>
        <div>
          <label htmlFor="pwd-confirm" className={labelClass}>Confirmar nova senha</label>
          <PasswordInput id="pwd-confirm" autoComplete="new-password" maxLength={72} value={confirmation}
            onChange={(e) => setConfirmation(e.target.value)} aria-invalid={mismatch} />
          {mismatch && <p className="mt-1 text-xs text-red-600 dark:text-red-400">As senhas não conferem.</p>}
        </div>
        <button type="submit" className={primaryButtonClass} disabled={!canSubmit}>
          {saving ? 'Salvando…' : 'Alterar senha'}
        </button>
      </form>
    </Card>
  )
}

function BackupCard() {
  const { notifyChange, showToast } = useApp()
  const fileInput = useRef<HTMLInputElement>(null)
  const [busy, setBusy] = useState<'export' | 'import' | null>(null)
  const [error, setError] = useState<string | null>(null)

  async function handleExport() {
    setBusy('export')
    setError(null)
    try {
      await studyLogService.exportData('json')
    } catch (err) {
      setError(getErrorMessage(err))
    } finally {
      setBusy(null)
    }
  }

  async function handleFile(file: File) {
    setError(null)
    let backup: unknown
    try {
      backup = JSON.parse(await file.text())
    } catch {
      setError('Este arquivo não é um backup JSON válido do Study Tracker.')
      return
    }

    setBusy('import')
    try {
      let result
      try {
        result = await studyLogService.importData(backup, false)
      } catch (err) {
        if (!(axios.isAxiosError(err) && err.response?.status === 409)) throw err
        const confirmed = window.confirm(
          'Sua conta já tem metas e registros.\n\nSubstituir TUDO pelos dados do backup? As metas e registros atuais serão apagados (as conquistas já obtidas ficam).',
        )
        if (!confirmed) return
        result = await studyLogService.importData(backup, true)
      }
      notifyChange()
      showToast({
        variant: 'celebrate',
        message: `Backup restaurado: ${result.goalsImported} metas e ${result.studyLogsImported} registros${
          result.scheduleImported ? ', além do cronograma' : ''
        }.`,
        achievements: result.newAchievements,
      })
    } catch (err) {
      setError(getErrorMessage(err))
    } finally {
      setBusy(null)
      if (fileInput.current) fileInput.current.value = ''
    }
  }

  return (
    <Card
      title="Backup dos seus dados"
      description="Baixe um arquivo com todas as metas, sessões e o cronograma, ou restaure um arquivo baixado antes (por exemplo, para mudar de servidor)."
    >
      {error && <div className="mb-4"><Feedback kind="error">{error}</Feedback></div>}
      <div className="flex flex-wrap gap-3">
        <button type="button" className={secondaryButtonClass} onClick={handleExport} disabled={busy !== null}>
          {busy === 'export' ? 'Gerando…' : '⬇️ Baixar backup (JSON)'}
        </button>
        <button type="button" className={secondaryButtonClass} onClick={() => fileInput.current?.click()} disabled={busy !== null}>
          {busy === 'import' ? 'Restaurando…' : '⬆️ Restaurar backup'}
        </button>
        <input
          ref={fileInput}
          type="file"
          accept="application/json,.json"
          className="hidden"
          aria-label="Arquivo de backup"
          onChange={(e) => {
            const file = e.target.files?.[0]
            if (file) void handleFile(file)
          }}
        />
      </div>
    </Card>
  )
}

/** Notificações push: chegam com o site fechado (avisos do ranking, matéria do dia, ofensiva em risco). */
function PushSection() {
  const [status, setStatus] = useState<'loading' | 'off' | 'on' | 'unavailable'>('loading')
  const [busy, setBusy] = useState(false)
  const [error, setError] = useState<string | null>(null)
  const [info, setInfo] = useState<string | null>(null)
  const [publicKey, setPublicKey] = useState<string | null>(null)

  useEffect(() => {
    let cancelled = false
    Promise.all([notificationService.pushStatus(), currentSubscription()])
      .then(([server, sub]) => {
        if (cancelled) return
        if (!server.enabled || !server.publicKey) {
          setStatus('unavailable')
          return
        }
        setPublicKey(server.publicKey)
        setStatus(sub ? 'on' : 'off')
      })
      .catch(() => !cancelled && setStatus('unavailable'))
    return () => {
      cancelled = true
    }
  }, [])

  async function run(action: () => Promise<void>) {
    setBusy(true)
    setError(null)
    setInfo(null)
    try {
      await action()
    } catch (err) {
      setError(err instanceof Error && !axios.isAxiosError(err) ? err.message : getErrorMessage(err))
    } finally {
      setBusy(false)
    }
  }

  const enable = () =>
    run(async () => {
      await enablePush(publicKey!)
      setStatus('on')
      const { devices } = await notificationService.sendTest()
      setInfo(`Pronto! Enviamos uma notificação de teste (${devices} ${devices === 1 ? 'aparelho' : 'aparelhos'}).`)
    })
  const disable = () =>
    run(async () => {
      await disablePush()
      setStatus('off')
    })
  const test = () =>
    run(async () => {
      const { devices } = await notificationService.sendTest()
      setInfo(`Notificação de teste enviada para ${devices} ${devices === 1 ? 'aparelho' : 'aparelhos'}.`)
    })

  return (
    <div className="space-y-3">
      <p>
        Com as notificações ativadas, você recebe no celular ou no computador, <strong>mesmo com o site fechado</strong>:
        quando alguém te ultrapassa no ranking, quando o grupo bate a meta, a matéria do dia no cronograma (8h) e um
        lembrete às 20h se a ofensiva estiver em risco. Também avisam quando um Pomodoro termina.
      </p>
      {error && <Feedback kind="error">{error}</Feedback>}
      {info && <Feedback kind="success">{info}</Feedback>}
      {status === 'loading' && <p className="text-slate-500">Verificando…</p>}
      {status === 'unavailable' && <p className="text-slate-500">As notificações não estão disponíveis no momento.</p>}
      {status === 'off' && (
        <button type="button" className={primaryButtonClass} onClick={enable} disabled={busy}>
          {busy ? 'Ativando…' : '🔔 Ativar notificações neste aparelho'}
        </button>
      )}
      {status === 'on' && (
        <div className="flex flex-wrap items-center gap-2">
          <span className="font-medium text-emerald-700 dark:text-[#34d399]">✅ Ativadas neste aparelho</span>
          <button type="button" className={secondaryButtonClass} onClick={test} disabled={busy}>
            Enviar teste
          </button>
          <button type="button" className={secondaryButtonClass} onClick={disable} disabled={busy}>
            Desativar
          </button>
        </div>
      )}
      <p className="text-xs text-slate-500">No iPhone, as notificações só funcionam com o app instalado na tela de início.</p>
    </div>
  )
}

function InstallCard() {
  const [installable, setInstallable] = useState(canPromptInstall)
  const [installed, setInstalled] = useState(isRunningInstalled)
  const [permission, setPermission] = useState<NotificationPermission | 'unsupported'>(() =>
    notificationsSupported() ? Notification.permission : 'unsupported',
  )

  useEffect(() => subscribeInstallAvailability(() => setInstallable(canPromptInstall())), [])

  async function handleInstall() {
    if (await promptInstall()) setInstalled(true)
  }

  async function enableNotifications() {
    if (!notificationsSupported()) return
    setPermission(await Notification.requestPermission())
  }

  return (
    <Card title="App e notificações" description="Instale o Study Tracker na tela inicial do celular ou do computador, como um app.">
      <div className="space-y-4 text-sm text-slate-600">
        {installed ? (
          <Feedback kind="success">Você está usando o app instalado. ✅</Feedback>
        ) : installable ? (
          <button type="button" className={primaryButtonClass} onClick={handleInstall}>
            📲 Instalar app
          </button>
        ) : (
          <ul className="list-disc space-y-1 pl-5">
            <li><strong>Android / Chrome / Edge:</strong> menu do navegador → “Instalar app” ou “Adicionar à tela inicial”.</li>
            <li><strong>iPhone / iPad (Safari):</strong> botão Compartilhar → “Adicionar à Tela de Início”.</li>
          </ul>
        )}

        <div className="border-t border-slate-200 pt-4">
          {pushSupported() ? (
            <PushSection />
          ) : (
            <>
              <p>
                Notificações avisam quando um Pomodoro termina e, a partir das 19h, se a ofensiva do dia ainda não estiver
                garantida (com o app aberto ou em segundo plano).
              </p>
              <div className="mt-3">
                {permission === 'granted' && <Feedback kind="success">Notificações ativadas.</Feedback>}
                {permission === 'default' && (
                  <button type="button" className={secondaryButtonClass} onClick={enableNotifications}>
                    🔔 Ativar notificações
                  </button>
                )}
                {permission === 'denied' && (
                  <p className="text-slate-500">As notificações estão bloqueadas. Libere nas configurações do site no navegador.</p>
                )}
                {permission === 'unsupported' && (
                  <p className="text-slate-500">
                    Este navegador não suporta notificações. No iPhone, instale o app na tela de início primeiro.
                  </p>
                )}
              </div>
            </>
          )}
        </div>
      </div>
    </Card>
  )
}

export default function AccountPage() {
  const { user, logout } = useAuth()
  if (!user) return null

  return (
    <Page title="Minha conta" subtitle="Seus dados, senha, backup e instalação do app.">
      <div className="grid grid-cols-1 gap-6 lg:grid-cols-2">
        <Card title="Perfil">
          <dl className="space-y-3 text-sm">
            <div>
              <dt className="text-slate-500">Nome</dt>
              <dd className="font-medium text-slate-900">{user.name}</dd>
            </div>
            <div>
              <dt className="text-slate-500">E-mail</dt>
              <dd className="font-medium text-slate-900">{user.email}</dd>
            </div>
          </dl>
          <button type="button" className={`${secondaryButtonClass} mt-5`} onClick={logout}>
            Sair da conta
          </button>
        </Card>
        <ChangePasswordCard />
        <BackupCard />
        <InstallCard />
      </div>
    </Page>
  )
}
