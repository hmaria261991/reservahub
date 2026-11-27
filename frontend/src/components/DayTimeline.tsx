import { toHHMM } from '../format'

export const OPEN = 7 * 60   // 07:00
export const CLOSE = 21 * 60 // 21:00
const SPAN = CLOSE - OPEN

export interface Range { start: number; end: number } // minutos desde medianoche

interface Props {
  busy: Range[]
  selection?: Range | null
  conflict?: boolean
}

/** Línea de tiempo del día: franjas ocupadas + la franja que la persona está eligiendo. */
export default function DayTimeline({ busy, selection, conflict }: Props) {
  const pct = (m: number) => `${((Math.min(Math.max(m, OPEN), CLOSE) - OPEN) / SPAN) * 100}%`
  const width = (a: number, b: number) =>
    `${((Math.min(b, CLOSE) - Math.max(a, OPEN)) / SPAN) * 100}%`

  const hours = []
  for (let h = OPEN; h <= CLOSE; h += 120) hours.push(h)

  return (
    <div className="timeline" aria-label="Disponibilidad del día">
      <div className="timeline-track">
        {busy.map((b, i) => (
          <div key={i} className="slot busy" style={{ left: pct(b.start), width: width(b.start, b.end) }}
               title={`Ocupado ${toHHMM(b.start)}–${toHHMM(b.end)}`} />
        ))}
        {selection && (
          <div className={`slot selection ${conflict ? 'conflict' : ''}`}
               style={{ left: pct(selection.start), width: width(selection.start, selection.end) }} />
        )}
      </div>
      <div className="timeline-labels">
        {hours.map(h => <span key={h} style={{ left: pct(h) }}>{toHHMM(h)}</span>)}
      </div>
      <div className="legend">
        <span><i className="dot busy" /> Ocupado</span>
        <span><i className="dot selection" /> Tu selección</span>
      </div>
    </div>
  )
}
