import type { ReactNode } from 'react'
import { Link, Navigate, NavLink, Route, Routes, useLocation } from 'react-router-dom'
import { useAuth } from './auth'
import AdminPage from './pages/AdminPage'
import LoginPage from './pages/LoginPage'
import MyBookingsPage from './pages/MyBookingsPage'
import RegisterPage from './pages/RegisterPage'
import SpaceDetailPage from './pages/SpaceDetailPage'
import SpacesPage from './pages/SpacesPage'

function RequireAuth({ children, admin = false }: { children: ReactNode; admin?: boolean }) {
  const { user, loading } = useAuth()
  const location = useLocation()
  if (loading) return <div className="page"><p className="muted">Cargando…</p></div>
  if (!user) return <Navigate to="/login" replace state={{ from: location.pathname }} />
  if (admin && user.role !== 'ADMIN') return <Navigate to="/" replace />
  return <>{children}</>
}

function Header() {
  const { user, logout } = useAuth()
  return (
    <header className="header">
      <Link to="/" className="brand">
        <img src="/favicon.svg" alt="" width={28} height={28} />
        <span>Reserva<b>Hub</b></span>
      </Link>
      <nav className="nav">
        <NavLink to="/" end>Espacios</NavLink>
        {user && <NavLink to="/mis-reservas">Mis reservas</NavLink>}
        {user?.role === 'ADMIN' && <NavLink to="/admin">Panel</NavLink>}
      </nav>
      <div className="header-user">
        {user ? (
          <>
            <span className="avatar" title={user.email}>{user.fullName.charAt(0)}</span>
            <button className="btn ghost small" onClick={logout}>Salir</button>
          </>
        ) : (
          <Link to="/login" className="btn small">Entrar</Link>
        )}
      </div>
    </header>
  )
}

export default function App() {
  return (
    <>
      <Header />
      <main>
        <Routes>
          <Route path="/" element={<SpacesPage />} />
          <Route path="/espacios/:id" element={<SpaceDetailPage />} />
          <Route path="/login" element={<LoginPage />} />
          <Route path="/registro" element={<RegisterPage />} />
          <Route path="/mis-reservas" element={<RequireAuth><MyBookingsPage /></RequireAuth>} />
          <Route path="/admin" element={<RequireAuth admin><AdminPage /></RequireAuth>} />
          <Route path="*" element={<Navigate to="/" replace />} />
        </Routes>
      </main>
      <footer className="footer">ReservaHub · Spring Boot · MySQL · React · Docker</footer>
    </>
  )
}
