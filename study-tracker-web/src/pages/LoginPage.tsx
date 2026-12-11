import { useEffect, useState, type FormEvent } from 'react'
import { Link } from 'react-router-dom'
import { getErrorMessage } from '../api/apiClient'
import AuthLayout from '../components/auth/AuthLayout'
import PasswordInput from '../components/auth/PasswordInput'
import { inputClass, labelClass, primaryButtonClass } from '../components/common/Modal'
import { useAuth } from '../context/AuthContext'
import { authService } from '../services/authService'

export default function LoginPage() {
  const { login, sessionExpired } = useAuth()
  const [email, setEmail] = useState('')
  const [password, setPassword] = useState('')
  const [error, setError] = useState<string | null>(null)
  const [submitting, setSubmitting] = useState(false)
  const [registrationEnabled, setRegistrationEnabled] = useState(true)
  const [resetEnabled, setResetEnabled] = useState(false)

  useEffect(() => {
    authService
      .getConfig()
      .then((config) => {
        setRegistrationEnabled(config.registrationEnabled)
        setResetEnabled(Boolean(config.passwordResetEnabled))
      })
      .catch(() => undefined)
  }, [])

  async function handleSubmit(event: FormEvent) {
    event.preventDefault()
    setError(null)
    setSubmitting(true)
    try {
      await login(email.trim(), password)
      // O GuestOnly redireciona para o app assim que o status vira "authenticated".
    } catch (err) {
      setError(getErrorMessage(err))
      setSubmitting(false)
    }
  }

  return (
    <AuthLayout
      title="Entrar"
      subtitle="Acesse sua conta para continuar sua ofensiva."
      footer={
        registrationEnabled ? (
          <>
            Não tem conta?{' '}
            <Link to="/cadastro" className="font-semibold text-brand-link hover:underline">
              Cadastre-se
            </Link>
          </>
        ) : (
          'O cadastro de novas contas está fechado.'
        )
      }
    >
      <form onSubmit={handleSubmit} className="space-y-4" noValidate>
        {sessionExpired && !error && (
          <p role="status" className="rounded-lg bg-amber-50 px-3 py-2 text-sm text-amber-800 ring-1 ring-amber-200 dark:bg-amber-500/10 dark:text-amber-200 dark:ring-amber-500/30">
            Sua sessão expirou. Entre novamente.
          </p>
        )}
        {error && (
          <p role="alert" className="rounded-lg bg-red-50 px-3 py-2 text-sm text-red-700 ring-1 ring-red-200 dark:bg-red-500/10 dark:text-red-300 dark:ring-red-500/30">
            {error}
          </p>
        )}

        <div>
          <label htmlFor="login-email" className={labelClass}>E-mail</label>
          <input
            id="login-email"
            type="email"
            className={inputClass}
            autoComplete="email"
            autoFocus
            required
            maxLength={150}
            value={email}
            onChange={(e) => setEmail(e.target.value)}
          />
        </div>

        <div>
          <div className="flex items-baseline justify-between gap-2">
            <label htmlFor="login-password" className={labelClass}>Senha</label>
            {resetEnabled && (
              <Link to="/esqueci-senha" className="text-xs font-medium text-brand-link hover:underline">
                Esqueci minha senha
              </Link>
            )}
          </div>
          <PasswordInput
            id="login-password"
            autoComplete="current-password"
            required
            maxLength={72}
            value={password}
            onChange={(e) => setPassword(e.target.value)}
          />
        </div>

        <button
          type="submit"
          className={`${primaryButtonClass} w-full`}
          disabled={submitting || !email.trim() || !password}
        >
          {submitting ? 'Entrando…' : 'Entrar'}
        </button>
      </form>
    </AuthLayout>
  )
}
