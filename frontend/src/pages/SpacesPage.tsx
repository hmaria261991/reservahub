import { useEffect, useState } from 'react'
import { Link } from 'react-router-dom'
import { api } from '../api'
import SpaceIcon from '../components/SpaceIcon'
import { formatMoney } from '../format'
import { SPACE_TYPE_LABEL, type Space, type SpaceType } from '../types'

const FILTERS: (SpaceType | '')[] = ['', 'DESK', 'MEETING_ROOM', 'PRIVATE_OFFICE', 'EVENT_HALL']

export default function SpacesPage() {
  const [type, setType] = useState<SpaceType | ''>('')
  const [spaces, setSpaces] = useState<Space[] | null>(null)
  const [error, setError] = useState('')

  useEffect(() => {
    setSpaces(null)
    api.spaces(type || undefined).then(setSpaces).catch(() => setError('No se pudieron cargar los espacios'))
  }, [type])

  return (
    <div className="page">
      <section className="hero">
        <p className="eyebrow">Coworking · San José</p>
        <h1>Tu próximo gran día de trabajo<br />empieza con <em>un buen espacio.</em></h1>
        <p className="muted lead">Elige un escritorio, una sala o un salón, mira la disponibilidad en tiempo real y reserva sin choques de horario.</p>
      </section>

      <div className="filters">
        {FILTERS.map(f => (
          <button key={f || 'all'} className={`chip ${type === f ? 'active' : ''}`} onClick={() => setType(f)}>
            {f ? SPACE_TYPE_LABEL[f] : 'Todos'}
          </button>
        ))}
      </div>

      {error && <p className="alert error">{error}</p>}

      <div className="grid">
        {spaces === null && !error && [1, 2, 3].map(i => <div key={i} className="card skeleton" />)}
        {spaces?.map(s => (
          <Link key={s.id} to={`/espacios/${s.id}`} className={`card space-card type-${s.type.toLowerCase()}`}>
            <div className="space-icon"><SpaceIcon type={s.type} /></div>
            <span className="tag">{SPACE_TYPE_LABEL[s.type]}</span>
            <h3>{s.name}</h3>
            <p className="muted">{s.description}</p>
            <div className="space-meta">
              <span>👥 {s.capacity} {s.capacity === 1 ? 'persona' : 'personas'}</span>
              <strong>{formatMoney(s.hourlyPrice)}<small>/hora</small></strong>
            </div>
          </Link>
        ))}
        {spaces?.length === 0 && <p className="muted">No hay espacios de este tipo todavía.</p>}
      </div>
    </div>
  )
}
