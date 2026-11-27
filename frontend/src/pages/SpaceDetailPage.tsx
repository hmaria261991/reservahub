import { useEffect, useMemo, useState } from 'react'
import { Link, useNavigate, useParams } from 'react-router-dom'
import { ApiError, api } from '../api'
import { useAuth } from '../auth'
import DayTimeline, { CLOSE, OPEN, type Range } from '../components/DayTimeline'
import SpaceIcon from '../components/SpaceIcon'
import { formatMoney, toHHMM, todayIso } from '../format'
import { SPACE_TYPE_LABEL, type BusySlot, type Space } from '../types'

const DURATIONS = [30, 60, 90, 120, 180, 240, 360, 480]

/** Convierte las franjas ocupadas a minutos dentro del día elegido (recortando las que cruzan la medianoche). */
function toRanges(busy: BusySlot[], date: string): Range[] {
  const dayStart = new Date(`${date}T00:00:00`).getTime()
  return busy.map(b => ({
    start: Math.max(0, (new Date(b.start).getTime() - dayStart) / 60000),
    end: Math.min(24 * 60, (new Date(b.end).getTime() - dayStart) / 60000),
  }))
}

export default function SpaceDetailPage() {
  const id = Number(useParams().id)
  const { user } = useAuth()
  const navigate = useNavigate()

  const [space, setSpace] = useState<Space | null>(null)
  const [date, setDate] = useState(todayIso(1))
  const [busy, setBusy] = useState<Range[]>([])
  const [start, setStart] = useState(9 * 60)
  const [duration, setDuration] = useState(60)
  const [notes, setNotes] = useState('')
  const [message, setMessage] = useState<{ kind: 'ok' | 'error'; text: string } | null>(null)
  const [sending, setSending] = useState(false)

  useEffect(() => { api.space(id).then(setSpace).catch(() => navigate('/')) }, [id, navigate])

  const loadAvailability = () => api.availability(id, date).then(b => setBusy(toRanges(b, date)))
  // eslint-disable-next-line react-hooks/exhaustive-deps
  useEffect(() => { loadAvailability() }, [id, date])
    // Si la persona cambia la selección, el mensaje anterior ya no aplica
  useEffect(() => { setMessage(null) }, [date, start, duration])

  const end = start + duration
  const now = new Date()
  const inPast = date === todayIso() && start <= now.getHours() * 60 + now.getMinutes()
  const conflict = useMemo(() => busy.some(b => start < b.end && b.start < end), [busy, start, end])
  const justBooked = message?.kind === 'ok'
  const startOptions = useMemo(() => {
    const opts: number[] = []
    for (let m = OPEN; m < CLOSE; m += 30) opts.push(m)
    return opts
  }, [])

  if (!space) return <div className="page"><p className="muted">Cargando…</p></div>

  const total = (space.hourlyPrice * duration) / 60

  const book = async () => {
    if (!user) {
      navigate('/login', { state: { from: `/espacios/${id}` } })
      return
    }
    setSending(true)
    setMessage(null)
    try {
      await api.createBooking(id, `${date}T${toHHMM(start)}:00`, `${date}T${toHHMM(end)}:00`, notes)
      setMessage({ kind: 'ok', text: '¡Reserva confirmada! La verás en "Mis reservas".' })
      setNotes('')
      loadAvailability()
    } catch (err) {
      setMessage({ kind: 'error', text: err instanceof ApiError ? err.message : 'Error de conexión' })
      loadAvailability() // si alguien nos ganó la franja, la mostramos ocupada
    } finally {
      setSending(false)
    }
  }

  return (
    <div className="page">
      <Link to="/" className="back">← Todos los espacios</Link>
      <div className="detail">
        <section className="card detail-info">
          <div className={`space-icon big type-${space.type.toLowerCase()}`}><SpaceIcon type={space.type} /></div>
          <span className="tag">{SPACE_TYPE_LABEL[space.type]}</span>
          <h1>{space.name}</h1>
          <p className="muted">{space.description}</p>
          <dl className="facts">
            <div><dt>Capacidad</dt><dd>{space.capacity}</dd></div>
            <div><dt>Precio</dt><dd>{formatMoney(space.hourlyPrice)}/h</dd></div>
            <div><dt>Horario</dt><dd>{toHHMM(OPEN)}–{toHHMM(CLOSE)}</dd></div>
          </dl>
        </section>

        <section className="card booking-panel">
          <h2>Reservar</h2>
          <div className="form-row">
            <label>Fecha<input type="date" value={date} min={todayIso()} onChange={e => setDate(e.target.value)} /></label>
            <label>Inicio
              <select value={start} onChange={e => setStart(Number(e.target.value))}>
                {startOptions.map(m => <option key={m} value={m}>{toHHMM(m)}</option>)}
              </select>
            </label>
            <label>Duración
              <select value={duration} onChange={e => setDuration(Number(e.target.value))}>
                {DURATIONS.map(d => <option key={d} value={d}>{d < 60 ? `${d} min` : `${d / 60} h`}</option>)}
              </select>
            </label>
          </div>

          <DayTimeline busy={busy} selection={{ start, end }} conflict={conflict && !justBooked} />

          <label>Nota (opcional)<input value={notes} maxLength={255} onChange={e => setNotes(e.target.value)} placeholder="Ej.: reunión con cliente" /></label>

          <div className="summary">
            <div>
              <span className="muted">{toHHMM(start)} – {toHHMM(Math.min(end, 24 * 60))}</span>
              <strong>{formatMoney(total)}</strong>
            </div>
            <button className="btn" onClick={book} disabled={sending || conflict || inPast || end > CLOSE}>
              {sending ? 'Reservando…' : user ? 'Confirmar reserva' : 'Entra para reservar'}
            </button>
          </div>
          {inPast && <p className="alert warn">Esa hora ya pasó. Elige una hora posterior.</p>}
          {conflict && !justBooked && <p className="alert warn">Esa franja se cruza con una reserva existente.</p>}
          {end > CLOSE && <p className="alert warn">La reserva termina después del cierre ({toHHMM(CLOSE)}).</p>}
          {message && <p className={`alert ${message.kind === 'ok' ? 'success' : 'error'}`}>{message.text}</p>}
        </section>
      </div>
    </div>
  )
}
