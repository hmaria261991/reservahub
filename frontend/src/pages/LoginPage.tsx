import { useState, type FormEvent } from 'react'
import { Link, useLocation, useNavigate } from 'react-router-dom'
import { ApiError } from '../api'
import { useAuth } from '../auth'

export default function LoginPage() {
  const { login } = useAuth()
  const navigate = useNavigate()
  const from = (useLocation().state as { from?: string } | null)?.from ?? '/'
  const [email, setEmail] = useState('')
  const [password, setPassword] = useState('')
  const [error, setError] = useState('')
  const [busy, setBusy] = useState(false)

  const submit = async (e: FormEvent) => {
    e.preventDefault()
    setBusy(true)
    setError('')
    try {
      await login(email, password)
      navigate(from, { replace: true })
    } catch (err) {
      setError(err instanceof ApiError ? err.message : 'No se pudo conectar con el servidor')
    } finally {
      setBusy(false)
    }
  }

  const fillDemo = (kind: 'user' | 'admin') => {
    setEmail(kind === 'admin' ? 'admin@reservahub.dev' : 'demo@reservahub.dev')
    setPassword(kind === 'admin' ? 'Admin123!' : 'Demo123!')
  }

  return (
    <div className="auth-wrap">
      <form className="card auth-card" onSubmit={submit}>
        <h1>Bienvenida de vuelta</h1>
        <p className="muted">Entra para reservar tu espacio.</p>
        <label>Email<input type="email" value={email} onChange={e => setEmail(e.target.value)} required autoFocus /></label>
        <label>Contraseña<input type="password" value={password} onChange={e => setPassword(e.target.value)} required /></label>
        {error && <p className="alert error">{error}</p>}
        <button className="btn full" disabled={busy}>{busy ? 'Entrando…' : 'Entrar'}</button>
        <div className="demo-row">
          <span className="muted">Probar con:</span>
          <button type="button" className="chip" onClick={() => fillDemo('user')}>Usuaria demo</button>
          <button type="button" className="chip" onClick={() => fillDemo('admin')}>Admin</button>
        </div>
        <p className="muted center">¿No tienes cuenta? <Link to="/registro">Regístrate</Link></p>
      </form>
    </div>
  )
}
