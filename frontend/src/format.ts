const money = new Intl.NumberFormat('es-CR', { style: 'currency', currency: 'CRC', maximumFractionDigits: 0 })
export const formatMoney = (n: number) => money.format(n)

export const formatDate = (iso: string) =>
  new Date(iso).toLocaleDateString('es-CR', { weekday: 'short', day: 'numeric', month: 'short' })

export const formatTime = (iso: string) =>
  new Date(iso).toLocaleTimeString('es-CR', { hour: '2-digit', minute: '2-digit', hour12: false })

/** "2026-12-01" de hoy (+ offset de días), en hora local */
export const todayIso = (plusDays = 0) => {
  const d = new Date()
  d.setDate(d.getDate() + plusDays)
  d.setMinutes(d.getMinutes() - d.getTimezoneOffset())
  return d.toISOString().slice(0, 10)
}

/** minutos desde medianoche de un "2026-12-01T09:30:00" */
export const minutesOfDay = (iso: string) => {
  const d = new Date(iso)
  return d.getHours() * 60 + d.getMinutes()
}

export const toHHMM = (minutes: number) =>
  `${String(Math.floor(minutes / 60)).padStart(2, '0')}:${String(minutes % 60).padStart(2, '0')}`
