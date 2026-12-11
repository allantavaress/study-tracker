import { useState, type FormEvent } from 'react'
import { Link, useSearchParams } from 'react-router-dom'
import { getErrorMessage } from '../api/apiClient'
import AuthLayout from '../components/auth/AuthLayout'
import PasswordInput from '../components/auth/PasswordInput'
import { labelClass, primaryButtonClass } from '../components/common/Modal'
import { authService } from '../services/authService'

/** Tela do link do e-mail: cria a senha nova. */
export default function ResetPasswordPage() {
  const [params] = useSearchParams()
  const token = params.get('token') ?? ''
  const [password, setPassword] = useState('')
  const [confirm, setConfirm] = useState('')
  const [done, setDone] = useState(false)
  const [error, setError] = useState<string | null>(null)
  const [submitting, setSubmitting] = useState(false)

  const mismatch = confirm.length > 0 && password !== confirm
  const tooShort = password.length > 0 && password.length < 8

  async function handleSubmit(event: FormEvent) {
    event.preventDefault()
    setError(null)
    setSubmitting(true)
    try {
      await authService.resetPassword(token, password)
      setDone(true)
    } catch (err) {
      setError(getErrorMessage(err))
    } finally {
      setSubmitting(false)
    }
  }

  const back = (
    <Link to="/login" className="font-semibold text-brand-link hover:underline">
      {done ? 'Entrar com a senha nova →' : '← Voltar para o login'}
    </Link>
  )

  if (!token) {
    return (
      <AuthLayout title="Link incompleto" subtitle="Abra o link exatamente como chegou no e-mail." footer={back}>
        <Link to="/esqueci-senha" className={`${primaryButtonClass} w-full`}>
          Pedir um link novo
        </Link>
      </AuthLayout>
    )
  }

  return (
    <AuthLayout title="Criar nova senha" subtitle="Escolha uma senha com pelo menos 8 caracteres." footer={back}>
      {done ? (
        <p role="status" className="rounded-lg bg-emerald-50 px-3 py-3 text-sm text-emerald-800 ring-1 ring-emerald-200 dark:bg-emerald-500/10 dark:text-[#6ee7b7] dark:ring-emerald-500/30">
          ✅ Senha alterada! Agora é só entrar com ela.
        </p>
      ) : (
        <form onSubmit={handleSubmit} className="space-y-4" noValidate>
          {error && (
            <p role="alert" className="rounded-lg bg-red-50 px-3 py-2 text-sm text-red-700 ring-1 ring-red-200 dark:bg-red-500/10 dark:text-red-300 dark:ring-red-500/30">
              {error}{' '}
              <Link to="/esqueci-senha" className="font-semibold underline">Pedir outro link</Link>
            </p>
          )}
          <div>
            <label htmlFor="reset-password" className={labelClass}>Nova senha</label>
            <PasswordInput
              id="reset-password"
              autoComplete="new-password"
              autoFocus
              required
              maxLength={72}
              value={password}
              onChange={(e) => setPassword(e.target.value)}
            />
            {tooShort && <p className="mt-1 text-xs text-red-600">Use pelo menos 8 caracteres.</p>}
          </div>
          <div>
            <label htmlFor="reset-confirm" className={labelClass}>Repita a nova senha</label>
            <PasswordInput
              id="reset-confirm"
              autoComplete="new-password"
              required
              maxLength={72}
              value={confirm}
              onChange={(e) => setConfirm(e.target.value)}
            />
            {mismatch && <p className="mt-1 text-xs text-red-600">As senhas não são iguais.</p>}
          </div>
          <button
            type="submit"
            className={`${primaryButtonClass} w-full`}
            disabled={submitting || password.length < 8 || password !== confirm}
          >
            {submitting ? 'Salvando…' : 'Salvar nova senha'}
          </button>
        </form>
      )}
    </AuthLayout>
  )
}
