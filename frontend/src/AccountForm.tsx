import { useState } from 'react'
import type { FormEvent } from 'react'
import { ApiError, send } from './api'

export type Session = {
  accessToken: string
  expiresAt: string
}

type Props = { onSignIn: (session: Session) => void }

export function AccountForm({ onSignIn }: Props) {
  const [registering, setRegistering] = useState(false)
  const [error, setError] = useState('')
  const [busy, setBusy] = useState(false)

  async function submit(event: FormEvent<HTMLFormElement>) {
    event.preventDefault()
    if (busy) return
    const fields = new FormData(event.currentTarget)
    setBusy(true)
    setError('')

    try {
      const response = await send(registering ? '/api/auth/register' : '/api/auth/login', {
        method: 'POST',
        headers: { 'Content-Type': 'application/json' },
        body: JSON.stringify({
          email: String(fields.get('email')).trim(),
          password: String(fields.get('password')),
        }),
      })
      onSignIn(await response.json())
    } catch (failure) {
      setError(failure instanceof ApiError && failure.status === 401
        ? 'Email or password is incorrect.'
        : failure instanceof Error ? failure.message : 'Try again.')
      setBusy(false)
    }
  }

  return (
    <main className="account-shell">
      <section className="account-card" aria-labelledby="account-heading">
        <div className="brand account-brand">
          <span className="brand-icon" aria-hidden="true"><span /></span>
          <span>Return &amp; Warranty Inbox</span>
        </div>
        <h1 id="account-heading">{registering ? 'Create an account' : 'Sign in'}</h1>
        <form onSubmit={submit}>
          <label>Email
            <input name="email" type="email" autoComplete="username" required maxLength={254} />
          </label>
          <label>Password
            <input key={String(registering)} name="password" type="password" required
              autoComplete={registering ? 'new-password' : 'current-password'} minLength={8} maxLength={128}
              aria-describedby={registering ? 'password-hint' : undefined} />
          </label>
          {registering && <p className="hint" id="password-hint">Use at least 8 characters.</p>}
          {error && <p className="error" role="alert">{error}</p>}
          <button className="button primary" type="submit" disabled={busy}>
            {busy ? 'Please wait…' : registering ? 'Create account' : 'Sign in'}
          </button>
        </form>
        <button className="button secondary account-switch" type="button" disabled={busy}
          onClick={() => { setRegistering(!registering); setError('') }}>
          {registering ? 'Back to sign in' : 'Create an account'}
        </button>
      </section>
    </main>
  )
}
