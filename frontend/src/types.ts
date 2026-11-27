export type Role = 'USER' | 'ADMIN'
export type SpaceType = 'DESK' | 'MEETING_ROOM' | 'PRIVATE_OFFICE' | 'EVENT_HALL'
export type BookingStatus = 'CONFIRMED' | 'CANCELLED'

export interface UserInfo {
  id: number
  fullName: string
  email: string
  role: Role
}

export interface AuthResponse {
  token: string
  expiresAt: string
  user: UserInfo
}

export interface Space {
  id: number
  name: string
  description: string | null
  type: SpaceType
  capacity: number
  hourlyPrice: number
  active: boolean
}

export interface BusySlot {
  start: string
  end: string
}

export interface Booking {
  id: number
  spaceId: number
  spaceName: string
  userName: string
  startTime: string
  endTime: string
  status: BookingStatus
  totalPrice: number
  notes: string | null
}

/** Forma de Page<T> serializada con PageSerializationMode.VIA_DTO */
export interface Page<T> {
  content: T[]
  page: { size: number; number: number; totalElements: number; totalPages: number }
}

export interface Stats {
  activeSpaces: number
  users: number
  confirmedBookings: number
  upcomingBookings: number
  usageBySpace: { spaceName: string; bookings: number }[]
}

export const SPACE_TYPE_LABEL: Record<SpaceType, string> = {
  DESK: 'Escritorio',
  MEETING_ROOM: 'Sala de reuniones',
  PRIVATE_OFFICE: 'Oficina privada',
  EVENT_HALL: 'Salón de eventos',
}
