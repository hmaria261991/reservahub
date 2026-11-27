import { useState, type FormEvent } from 'react'
import { Link, useNavigate } from 'react-router-dom'
import { ApiError } from '../api'
import { useAuth } from '../auth'

export default function RegisterPage() {
  const { register } = useAuth()
  const navigate = useNavigate()
  const [form, setForm] = useState({ fullName: '', email: '', password: '' })
  const [errors, setErrors] = useState<Record<string, string>>({})
  const [error, setError] = useState('')
  const [busy, setBusy] = useState(false)

  const set = (k: keyof typeof form) => (e: React.ChangeEvent<HTMLInputElement>) =>
    setForm({ ...form, [k]: e.target.value })

  const submit = async (e: FormEvent) => {
    e.preventDefault()
    setBusy(true)
    setError('')
    setErrors({})
    try {
      await register(form.fullName, form.email, form.password)
      navigate('/')
    } catch (err) {
      if (err instanceof ApiError) {
        setErrors(err.fieldErrors)
        setError(err.message)
      } else setError('No se pudo conectar con el servidor')
    } finally {
      setBusy(false)
    }
  }

  return (
    <div className="auth-wrap">
      <form className="card auth-card" onSubmit={submit} noValidate>
        <h1>Crea tu cuenta</h1>
        <p className="muted">Reserva escritorios y salas en segundos.</p>
        <label>Nombre completo<input value={form.fullName} onChange={set('fullName')} />
          {errors.fullName && <small className="field-error">{errors.fullName}</small>}</label>
        <label>Email<input type="email" value={form.email} onChange={set('email')} />
          {errors.email && <small className="field-error">{errors.email}</small>}</label>
        <label>Contraseña<input type="password" value={form.password} onChange={set('password')} />
          {errors.password && <small className="field-error">{errors.password}</small>}</label>
        {error && <p className="alert error">{error}</p>}
        <button className="btn full" disabled={busy}>{busy ? 'Creando…' : 'Crear cuenta'}</button>
        <p className="muted center">¿Ya tienes cuenta? <Link to="/login">Entra</Link></p>
      </form>
    </div>
  )
}
