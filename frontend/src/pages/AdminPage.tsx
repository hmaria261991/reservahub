import { useEffect, useState, type FormEvent } from 'react'
import { ApiError, api } from '../api'
import { formatDate, formatMoney, formatTime } from '../format'
import { SPACE_TYPE_LABEL, type Booking, type Page, type Space, type SpaceType, type Stats } from '../types'

const EMPTY = { name: '', description: '', type: 'DESK' as SpaceType, capacity: 1, hourlyPrice: 2500 }

export default function AdminPage() {
  const [stats, setStats] = useState<Stats | null>(null)
  const [spaces, setSpaces] = useState<Space[]>([])
  const [bookings, setBookings] = useState<Page<Booking> | null>(null)
  const [form, setForm] = useState(EMPTY)
  const [errors, setErrors] = useState<Record<string, string>>({})
  const [msg, setMsg] = useState('')

  const reload = () => {
    api.stats().then(setStats)
    api.spaces().then(setSpaces)
    api.allBookings().then(setBookings)
  }
  useEffect(reload, [])

  const create = async (e: FormEvent) => {
    e.preventDefault()
    setErrors({})
    setMsg('')
    try {
      await api.createSpace({ ...form, description: form.description || null })
      setForm(EMPTY)
      setMsg('Espacio creado')
      reload()
    } catch (err) {
      if (err instanceof ApiError) { setErrors(err.fieldErrors); setMsg(err.message) }
    }
  }

  const deactivate = async (s: Space) => {
    if (!window.confirm(`¿Desactivar "${s.name}"? Sus reservas pasadas se conservan.`)) return
    await api.deactivateSpace(s.id)
    reload()
  }

  const max = Math.max(1, ...(stats?.usageBySpace.map(u => u.bookings) ?? [1]))

  return (
    <div className="page">
      <h1>Panel de administración</h1>

      <div className="kpis">
        <div className="card kpi"><span>Espacios activos</span><strong>{stats?.activeSpaces ?? '—'}</strong></div>
        <div className="card kpi"><span>Usuarios</span><strong>{stats?.users ?? '—'}</strong></div>
        <div className="card kpi"><span>Reservas confirmadas</span><strong>{stats?.confirmedBookings ?? '—'}</strong></div>
        <div className="card kpi accent"><span>Próximas</span><strong>{stats?.upcomingBookings ?? '—'}</strong></div>
      </div>

      <div className="admin-grid">
        <section className="card">
          <h2>Reservas por espacio</h2>
          {stats?.usageBySpace.length === 0 && <p className="muted">Sin datos todavía.</p>}
          <div className="bars">
            {stats?.usageBySpace.map(u => (
              <div key={u.spaceName} className="bar-row">
                <span className="bar-label">{u.spaceName}</span>
                <div className="bar"><div style={{ width: `${(u.bookings / max) * 100}%` }} /></div>
                <span className="bar-value">{u.bookings}</span>
              </div>
            ))}
          </div>
        </section>

        <section className="card">
          <h2>Nuevo espacio</h2>
          <form onSubmit={create} className="stack" noValidate>
            <label>Nombre<input value={form.name} onChange={e => setForm({ ...form, name: e.target.value })} />
              {errors.name && <small className="field-error">{errors.name}</small>}</label>
            <label>Descripción<input value={form.description} onChange={e => setForm({ ...form, description: e.target.value })} /></label>
            <div className="form-row">
              <label>Tipo
                <select value={form.type} onChange={e => setForm({ ...form, type: e.target.value as SpaceType })}>
                  {Object.entries(SPACE_TYPE_LABEL).map(([k, v]) => <option key={k} value={k}>{v}</option>)}
                </select>
              </label>
              <label>Capacidad<input type="number" min={1} value={form.capacity} onChange={e => setForm({ ...form, capacity: Number(e.target.value) })} />
                {errors.capacity && <small className="field-error">{errors.capacity}</small>}</label>
              <label>Precio/hora (₡)<input type="number" min={0} value={form.hourlyPrice} onChange={e => setForm({ ...form, hourlyPrice: Number(e.target.value) })} /></label>
            </div>
            {msg && <p className={`alert ${Object.keys(errors).length ? 'error' : 'success'}`}>{msg}</p>}
            <button className="btn">Crear espacio</button>
          </form>
        </section>
      </div>

      <section className="card">
        <h2>Espacios</h2>
        <table className="table">
          <thead><tr><th>Nombre</th><th>Tipo</th><th>Capacidad</th><th>Precio/h</th><th /></tr></thead>
          <tbody>
            {spaces.map(s => (
              <tr key={s.id}>
                <td>{s.name}</td><td>{SPACE_TYPE_LABEL[s.type]}</td><td>{s.capacity}</td><td>{formatMoney(s.hourlyPrice)}</td>
                <td className="right"><button className="btn ghost small" onClick={() => deactivate(s)}>Desactivar</button></td>
              </tr>
            ))}
          </tbody>
        </table>
      </section>

      <section className="card">
        <h2>Últimas reservas</h2>
        <table className="table">
          <thead><tr><th>Fecha</th><th>Horario</th><th>Espacio</th><th>Usuario</th><th>Estado</th><th className="right">Total</th></tr></thead>
          <tbody>
            {bookings?.content.map(b => (
              <tr key={b.id}>
                <td>{formatDate(b.startTime)}</td>
                <td>{formatTime(b.startTime)}–{formatTime(b.endTime)}</td>
                <td>{b.spaceName}</td>
                <td>{b.userName}</td>
                <td><span className={`status ${b.status.toLowerCase()}`}>{b.status === 'CONFIRMED' ? 'Confirmada' : 'Cancelada'}</span></td>
                <td className="right">{formatMoney(b.totalPrice)}</td>
              </tr>
            ))}
          </tbody>
        </table>
      </section>
    </div>
  )
}
