import { useEffect, useState } from 'react'
import { Link } from 'react-router-dom'
import { ApiError, api } from '../api'
import { formatDate, formatMoney, formatTime } from '../format'
import type { Booking, Page } from '../types'

export default function MyBookingsPage() {
  const [page, setPage] = useState(0)
  const [data, setData] = useState<Page<Booking> | null>(null)
  const [error, setError] = useState('')

  const load = () => api.myBookings(page).then(setData).catch(() => setError('No se pudieron cargar tus reservas'))
  // eslint-disable-next-line react-hooks/exhaustive-deps
  useEffect(() => { load() }, [page])

  const cancel = async (b: Booking) => {
    if (!window.confirm(`¿Cancelar la reserva de ${b.spaceName}?`)) return
    try {
      await api.cancelBooking(b.id)
      load()
    } catch (err) {
      setError(err instanceof ApiError ? err.message : 'Error de conexión')
    }
  }

  const now = Date.now()

  return (
    <div className="page narrow">
      <h1>Mis reservas</h1>
      {error && <p className="alert error">{error}</p>}
      {data?.content.length === 0 && (
        <div className="card empty">
          <p>Aún no tienes reservas.</p>
          <Link to="/" className="btn">Explorar espacios</Link>
        </div>
      )}
      <ul className="booking-list">
        {data?.content.map(b => {
          const past = new Date(b.startTime).getTime() < now
          return (
            <li key={b.id} className={`card booking-item ${b.status === 'CANCELLED' ? 'cancelled' : ''}`}>
              <div className="date-badge">
                <span>{formatDate(b.startTime)}</span>
              </div>
              <div className="booking-main">
                <Link to={`/espacios/${b.spaceId}`}><strong>{b.spaceName}</strong></Link>
                <span className="muted">{formatTime(b.startTime)} – {formatTime(b.endTime)}{b.notes ? ` · ${b.notes}` : ''}</span>
              </div>
              <div className="booking-side">
                <span className={`status ${b.status.toLowerCase()}`}>{b.status === 'CONFIRMED' ? (past ? 'Finalizada' : 'Confirmada') : 'Cancelada'}</span>
                <span>{formatMoney(b.totalPrice)}</span>
                {b.status === 'CONFIRMED' && !past && (
                  <button className="btn ghost small" onClick={() => cancel(b)}>Cancelar</button>
                )}
              </div>
            </li>
          )
        })}
      </ul>
      {data && data.page.totalPages > 1 && (
        <div className="pager">
          <button className="btn ghost small" disabled={page === 0} onClick={() => setPage(p => p - 1)}>← Anterior</button>
          <span className="muted">Página {page + 1} de {data.page.totalPages}</span>
          <button className="btn ghost small" disabled={page + 1 >= data.page.totalPages} onClick={() => setPage(p => p + 1)}>Siguiente →</button>
        </div>
      )}
    </div>
  )
}
