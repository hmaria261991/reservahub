import type { SpaceType } from '../types'

/** Iconos SVG propios por tipo de espacio (sin dependencias externas). */
export default function SpaceIcon({ type }: { type: SpaceType }) {
  const common = { width: 26, height: 26, viewBox: '0 0 24 24', fill: 'none', stroke: 'currentColor', strokeWidth: 1.8, strokeLinecap: 'round' as const, strokeLinejoin: 'round' as const }
  switch (type) {
    case 'DESK':
      return <svg {...common}><path d="M3 10h18M5 10v9M19 10v9M8 6h8v4H8z" /></svg>
    case 'MEETING_ROOM':
      return <svg {...common}><rect x="6" y="9" width="12" height="6" rx="1.5" /><circle cx="4" cy="12" r="1.5" /><circle cx="20" cy="12" r="1.5" /><circle cx="9" cy="5.5" r="1.5" /><circle cx="15" cy="5.5" r="1.5" /><circle cx="9" cy="18.5" r="1.5" /><circle cx="15" cy="18.5" r="1.5" /></svg>
    case 'PRIVATE_OFFICE':
      return <svg {...common}><path d="M5 21V4h10v17M15 8h4v13M3 21h18" /><circle cx="12" cy="13" r=".8" fill="currentColor" /></svg>
    case 'EVENT_HALL':
      return <svg {...common}><path d="M3 20h18M5 20V9l7-5 7 5v11" /><path d="M9 20v-5h6v5" /></svg>
  }
}
