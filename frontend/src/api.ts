import type { AuthResponse, Booking, BusySlot, Page, Space, Stats, UserInfo } from './types'

const TOKEN_KEY = 'reservahub.token'

export const tokenStore = {
  get: () => localStorage.getItem(TOKEN_KEY),
  set: (t: string) => localStorage.setItem(TOKEN_KEY, t),
  clear: () => localStorage.removeItem(TOKEN_KEY),
}

/** Error con el formato ProblemDetail que devuelve el backend. */
export class ApiError extends Error {
  status: number
  fieldErrors: Record<string, string>

  constructor(status: number, message: string, fieldErrors: Record<string, string> = {}) {
    super(message)
    this.status = status
    this.fieldErrors = fieldErrors
  }
}

let onUnauthorized: () => void = () => {}
export const setUnauthorizedHandler = (fn: () => void) => { onUnauthorized = fn }

async function request<T>(path: string, options: RequestInit = {}): Promise<T> {
  const headers = new Headers(options.headers)
  if (options.body) headers.set('Content-Type', 'application/json')
  const token = tokenStore.get()
  if (token) headers.set('Authorization', `Bearer ${token}`)

  const res = await fetch(`/api${path}`, { ...options, headers })

  if (res.status === 401 && token) {
    // token expirado o inválido: cerramos sesión
    tokenStore.clear()
    onUnauthorized()
  }
  if (!res.ok) {
    const body = await res.json().catch(() => ({}))
    throw new ApiError(res.status, body.detail ?? 'Algo salió mal', body.errors ?? {})
  }
  return res.status === 204 ? (undefined as T) : res.json()
}

const json = (data: unknown) => JSON.stringify(data)

export const api = {
  register: (fullName: string, email: string, password: string) =>
    request<AuthResponse>('/auth/register', { method: 'POST', body: json({ fullName, email, password }) }),
  login: (email: string, password: string) =>
    request<AuthResponse>('/auth/login', { method: 'POST', body: json({ email, password }) }),
  me: () => request<UserInfo>('/me'),

  spaces: (type?: string) => request<Space[]>(`/spaces${type ? `?type=${type}` : ''}`),
  space: (id: number) => request<Space>(`/spaces/${id}`),
  availability: (id: number, date: string) => request<BusySlot[]>(`/spaces/${id}/availability?date=${date}`),

  createBooking: (spaceId: number, startTime: string, endTime: string, notes: string) =>
    request<Booking>('/bookings', { method: 'POST', body: json({ spaceId, startTime, endTime, notes: notes || null }) }),
  myBookings: (page = 0) => request<Page<Booking>>(`/bookings/me?page=${page}`),
  cancelBooking: (id: number) => request<Booking>(`/bookings/${id}/cancel`, { method: 'PATCH' }),

  stats: () => request<Stats>('/admin/stats'),
  allBookings: (page = 0) => request<Page<Booking>>(`/admin/bookings?page=${page}`),
  createSpace: (data: Omit<Space, 'id' | 'active'>) =>
    request<Space>('/admin/spaces', { method: 'POST', body: json(data) }),
  deactivateSpace: (id: number) => request<void>(`/admin/spaces/${id}`, { method: 'DELETE' }),
}
