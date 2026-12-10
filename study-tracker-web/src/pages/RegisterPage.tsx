import { useEffect, useState, type FormEvent } from 'react'
import { Link } from 'react-router-dom'
import { getErrorMessage } from '../api/apiClient'
import AuthLayout from '../components/auth/AuthLayout'
import PasswordInput from '../components/auth/PasswordInput'
import { LoadingState } from '../components/common/StateViews'
import { inputClass, labelClass, primaryButtonClass } from '../components/common/Modal'
import { useAuth } from '../context/AuthContext'
import { authService } from '../services/authService'

const MIN_PASSWORD = 8

export default function RegisterPage() {
  const { register } = useAuth()
  const [name, setName] = useState('')
  const [email, setEmail] = useState('')
  const [password, setPassword] = useState('')
  const [confirmation, setConfirmation] = useState('')
  const [error, setError] = useState<string | null>(null)
  const [submitting, setSubmitting] = useState(false)
  const [registrationEnabled, setRegistrationEnabled] = useState<boolean | null>(null)

  useEffect(() => {
    authService
      .getConfig()
      .then((config) => setRegistrationEnabled(config.registrationEnabled))
      // Se nao conseguir consultar, mostra o formulario; a API recusa se estiver fechado.
      .catch(() => setRegistrationEnabled(true))
  }, [])

  const passwordTooShort = password.length > 0 && password.length < MIN_PASSWORD
  const mismatch = confirmation.length > 0 && confirmation !== password
  const canSubmit =
    !submitting && name.trim() && email.trim() && password.length >= MIN_PASSWORD && confirmation === password

  async function handleSubmit(event: FormEvent) {
    event.preventDefault()
    if (!canSubmit) return
    setError(null)
    setSubmitting(true)
    try {
      await register(name.trim(), email.trim(), password)
    } catch (err) {
      setError(getErrorMessage(err))
      setSubmitting(false)
    }
  }

  const footer = (
    <>
      Já tem conta?{' '}
      <Link to="/login" className="font-semibold text-brand-link hover:underline">
        Entrar
      </Link>
    </>
  )

  if (registrationEnabled === null) {
    return (
      <AuthLayout title="Criar conta" subtitle="Carregando…" footer={footer}>
        <LoadingState />
      </AuthLayout>
    )
  }

  if (!registrationEnabled) {
    return (
      <AuthLayout title="Cadastro fechado" subtitle="Este Study Tracker não está aceitando novas contas." footer={footer}>
        <p className="text-sm text-slate-600">Se você já tem uma conta, entre com seu e-mail e senha.</p>
      </AuthLayout>
    )
  }

  return (
    <AuthLayout title="Criar conta" subtitle="Comece a registrar seus estudos e acompanhar suas metas." footer={footer}>
      <form onSubmit={handleSubmit} className="space-y-4" noValidate>
        {error && (
          <p role="alert" className="rounded-lg bg-red-50 px-3 py-2 text-sm text-red-700 ring-1 ring-red-200 dark:bg-red-500/10 dark:text-red-300 dark:ring-red-500/30">
            {error}
          </p>
        )}

        <div>
          <label htmlFor="register-name" className={labelClass}>Nome</label>
          <input
            id="register-name"
            className={inputClass}
            autoComplete="name"
            autoFocus
            required
            maxLength={100}
            value={name}
            onChange={(e) => setName(e.target.value)}
          />
        </div>

        <div>
          <label htmlFor="register-email" className={labelClass}>E-mail</label>
          <input
            id="register-email"
            type="email"
            className={inputClass}
            autoComplete="email"
            required
            maxLength={150}
            value={email}
            onChange={(e) => setEmail(e.target.value)}
          />
        </div>

        <div>
          <label htmlFor="register-password" className={labelClass}>Senha</label>
          <PasswordInput
            id="register-password"
            autoComplete="new-password"
            required
            minLength={MIN_PASSWORD}
            maxLength={72}
            value={password}
            onChange={(e) => setPassword(e.target.value)}
            aria-describedby="register-password-hint"
          />
          <p
            id="register-password-hint"
            className={`mt-1 text-xs ${passwordTooShort ? 'text-red-600 dark:text-red-400' : 'text-slate-500'}`}
          >
            Mínimo de {MIN_PASSWORD} caracteres.
          </p>
        </div>

        <div>
          <label htmlFor="register-confirmation" className={labelClass}>Confirmar senha</label>
          <PasswordInput
            id="register-confirmation"
            autoComplete="new-password"
            required
            maxLength={72}
            value={confirmation}
            onChange={(e) => setConfirmation(e.target.value)}
            aria-invalid={mismatch}
          />
          {mismatch && <p className="mt-1 text-xs text-red-600 dark:text-red-400">As senhas não conferem.</p>}
        </div>

        <button type="submit" className={`${primaryButtonClass} w-full`} disabled={!canSubmit}>
          {submitting ? 'Criando conta…' : 'Criar conta'}
        </button>
      </form>
    </AuthLayout>
  )
}
