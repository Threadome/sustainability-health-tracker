import { useState } from 'react'
import { Link, Navigate, useNavigate } from 'react-router-dom'
import { useAuth } from '../auth/authContext'

// Same limits as the backend (RegisterRequest.java)
const MIN_PASSWORD = 8
const MAX_PASSWORD = 72

// THREAD-26: create an account. The backend logs the new user in straight away.
export default function RegisterPage() {
  const { user, register } = useAuth()
  const navigate = useNavigate()
  const [email, setEmail] = useState('')
  const [password, setPassword] = useState('')
  const [confirm, setConfirm] = useState('')
  const [errors, setErrors] = useState([])
  const [submitting, setSubmitting] = useState(false)

  if (user && !submitting) {
    return <Navigate to="/" replace />
  }

  function checkForm() {
    const problems = []
    if (!/^\S+@\S+\.\S+$/.test(email.trim())) problems.push('Enter a valid email address.')
    if (password.length < MIN_PASSWORD || password.length > MAX_PASSWORD) {
      problems.push(`Password must be between ${MIN_PASSWORD} and ${MAX_PASSWORD} characters.`)
    }
    if (password !== confirm) problems.push('The two passwords do not match.')
    return problems
  }

  async function handleSubmit(event) {
    event.preventDefault()
    const problems = checkForm()
    setErrors(problems)
    if (problems.length > 0) return

    setSubmitting(true)
    try {
      await register(email.trim(), password)
      navigate('/')
    } catch (err) {
      setErrors([err.message, ...err.details])
      setSubmitting(false)
    }
  }

  return (
    <section className="auth-page">
      <h2>Create an account</h2>
      <form className="auth-form" onSubmit={handleSubmit} noValidate>
        <label htmlFor="register-email">Email</label>
        <input
          id="register-email"
          type="email"
          autoComplete="email"
          value={email}
          onChange={(e) => setEmail(e.target.value)}
          required
        />

        <label htmlFor="register-password">Password</label>
        <input
          id="register-password"
          type="password"
          autoComplete="new-password"
          aria-describedby="register-password-hint"
          value={password}
          onChange={(e) => setPassword(e.target.value)}
          required
        />
        <p id="register-password-hint" className="auth-hint">
          At least {MIN_PASSWORD} characters.
        </p>

        <label htmlFor="register-confirm">Confirm password</label>
        <input
          id="register-confirm"
          type="password"
          autoComplete="new-password"
          value={confirm}
          onChange={(e) => setConfirm(e.target.value)}
          required
        />

        {errors.length > 0 && (
          <ul className="auth-error" role="alert">
            {errors.map((message) => (
              <li key={message}>{message}</li>
            ))}
          </ul>
        )}

        <button type="submit" className="primary-button" disabled={submitting}>
          {submitting ? 'Creating account…' : 'Register'}
        </button>
      </form>
      <p className="auth-switch">
        Already have an account? <Link to="/login">Log in</Link>
      </p>
    </section>
  )
}