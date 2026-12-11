import { useState, type FormEvent } from 'react'
import { Link } from 'react-router-dom'
import { getErrorMessage } from '../api/apiClient'
import AuthLayout from '../components/auth/AuthLayout'
import { inputClass, labelClass, primaryButtonClass } from '../components/common/Modal'
import { authService } from '../services/authService'

/** Pede o link de nova senha por e-mail (a resposta é a mesma exista ou não a conta). */
export default function ForgotPasswordPage() {
  const [email, setEmail] = useState('')
  const [sent, setSent] = useState(false)
  const [error, setError] = useState<string | null>(null)
  const [submitting, setSubmitting] = useState(false)

  async function handleSubmit(event: FormEvent) {
    event.preventDefault()
    setError(null)
    setSubmitting(true)
    try {
      await authService.forgotPassword(email.trim())
      setSent(true)
    } catch (err) {
      setError(getErrorMessage(err))
    } finally {
      setSubmitting(false)
    }
  }

  return (
    <AuthLayout
      title="Esqueci minha senha"
      subtitle="Enviamos um link para você criar uma senha nova."
      footer={
        <Link to="/login" className="font-semibold text-brand-link hover:underline">
          ← Voltar para o login
        </Link>
      }
    >
      {sent ? (
        <div role="status" className="space-y-3 text-sm text-slate-600">
          <p className="rounded-lg bg-emerald-50 px-3 py-3 text-emerald-800 ring-1 ring-emerald-200 dark:bg-emerald-500/10 dark:text-[#6ee7b7] dark:ring-emerald-500/30">
            📬 Se existir uma conta com <strong>{email.trim()}</strong>, o link chega em alguns minutos.
          </p>
          <p>O link vale por 30 minutos. Não achou? Olhe a caixa de spam ou peça de novo daqui a pouco.</p>
        </div>
      ) : (
        <form onSubmit={handleSubmit} className="space-y-4" noValidate>
          {error && (
            <p role="alert" className="rounded-lg bg-red-50 px-3 py-2 text-sm text-red-700 ring-1 ring-red-200 dark:bg-red-500/10 dark:text-red-300 dark:ring-red-500/30">
              {error}
            </p>
          )}
          <div>
            <label htmlFor="forgot-email" className={labelClass}>E-mail da sua conta</label>
            <input
              id="forgot-email"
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
          <button type="submit" className={`${primaryButtonClass} w-full`} disabled={submitting || !email.trim()}>
            {submitting ? 'Enviando…' : 'Enviar link'}
          </button>
        </form>
      )}
    </AuthLayout>
  )
}
