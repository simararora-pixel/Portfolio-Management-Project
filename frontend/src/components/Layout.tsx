import { useEffect, useRef, useState } from 'react'
import { NavLink, Outlet, useLocation, useNavigate } from 'react-router-dom'
import { api } from '../api/client'
import type { NotificationView, Page, Role } from '../api/types'
import { useAuth } from '../auth/AuthContext'
import { dateTime } from '../utils/format'

interface MenuItem { to: string; label: string; icon: string; end?: boolean }

const MENUS: Record<Role, MenuItem[]> = {
  ADMIN: [
    { to: '/admin', label: 'Overview', icon: '▦', end: true },
    { to: '/admin/users', label: 'Users & Access', icon: '♙' },
    { to: '/portfolios', label: 'Portfolios', icon: '▤' },
    { to: '/analytics', label: 'Analytics', icon: '◒' },
    { to: '/risk', label: 'Risk Center', icon: '⚠' },
    { to: '/requests', label: 'Requests', icon: '✉' },
    { to: '/admin/market-data', label: 'Assets & Prices', icon: '◆' },
    { to: '/admin/audit', label: 'Audit Log', icon: '☰' },
    { to: '/admin/settings', label: 'Settings', icon: '⚙' },
    { to: '/reports', label: 'Reports', icon: '▧' },
  ],
  MANAGER: [
    { to: '/manager', label: 'Dashboard', icon: '▦', end: true },
    { to: '/clients', label: 'Clients', icon: '♙' },
    { to: '/portfolios', label: 'Portfolios', icon: '▤' },
    { to: '/requests', label: 'Requests', icon: '✉' },
    { to: '/analytics', label: 'Analytics', icon: '◒' },
    { to: '/risk', label: 'Risk Analysis', icon: '⚠' },
    { to: '/assets', label: 'Assets', icon: '◆' },
    { to: '/reports', label: 'Reports', icon: '▧' },
  ],
  CLIENT: [
    { to: '/client', label: 'My Dashboard', icon: '▦', end: true },
    { to: '/portfolios', label: 'My Portfolios', icon: '▤' },
    { to: '/requests', label: 'My Requests', icon: '✉' },
    { to: '/analytics', label: 'Performance', icon: '◒' },
    { to: '/reports', label: 'Statements', icon: '▧' },
  ],
}

function Sidebar({ role, onLogout }: { role: Role; onLogout: () => void }) {
  return (
    <aside className="sidebar">
      <div className="sidebar-brand">
        <div className="brand-mark">F</div>
        <div>
          <h2>FinVest</h2>
          <span>{role === 'ADMIN' ? 'Admin Portal' : role === 'MANAGER' ? 'Manager Portal' : 'Client Portal'}</span>
        </div>
      </div>
      <div className="sidebar-section-title">MAIN MENU</div>
      <nav className="sidebar-nav" aria-label="Main">
        {MENUS[role].map((m) => (
          <NavLink key={m.to} to={m.to} end={m.end} className={({ isActive }) => `sidebar-item ${isActive ? 'active' : ''}`}>
            <span className="sidebar-icon" aria-hidden>{m.icon}</span>
            <span>{m.label}</span>
          </NavLink>
        ))}
      </nav>
      <div className="sidebar-bottom">
        <NavLink to="/notifications" className={({ isActive }) => `sidebar-item ${isActive ? 'active' : ''}`}>
          <span className="sidebar-icon" aria-hidden>🔔</span><span>Notifications</span>
        </NavLink>
        <NavLink to="/profile" className={({ isActive }) => `sidebar-item ${isActive ? 'active' : ''}`}>
          <span className="sidebar-icon" aria-hidden>◯</span><span>Profile</span>
        </NavLink>
        <button className="sidebar-item logout-item" onClick={onLogout}>
          <span className="sidebar-icon" aria-hidden>↪</span><span>Logout</span>
        </button>
      </div>
    </aside>
  )
}

function NotificationBell() {
  const [count, setCount] = useState(0)
  const [open, setOpen] = useState(false)
  const [items, setItems] = useState<NotificationView[]>([])
  const navigate = useNavigate()
  const location = useLocation()
  const ref = useRef<HTMLDivElement>(null)

  useEffect(() => {
    let alive = true
    const load = () => api.get<{ count: number }>('/api/notifications/unread-count')
      .then((r) => alive && setCount(r.data.count)).catch(() => undefined)
    load()
    const t = window.setInterval(load, 30000)
    return () => { alive = false; window.clearInterval(t) }
  }, [location.pathname])

  useEffect(() => {
    const close = (e: MouseEvent) => { if (ref.current && !ref.current.contains(e.target as Node)) setOpen(false) }
    document.addEventListener('mousedown', close)
    return () => document.removeEventListener('mousedown', close)
  }, [])

  const toggle = async () => {
    if (!open) {
      const r = await api.get<Page<NotificationView>>('/api/notifications?size=6')
      setItems(r.data.items)
    }
    setOpen(!open)
  }

  const openItem = async (n: NotificationView) => {
    if (!n.read) {
      await api.post(`/api/notifications/${n.id}/read`)
      setCount((c) => Math.max(0, c - 1))
    }
    setOpen(false)
    if (n.link) navigate(n.link)
  }

  return (
    <div className="bell-wrap" ref={ref}>
      <button className="notification-button" title="Notifications" aria-label={`Notifications, ${count} unread`} onClick={toggle}>
        🔔{count > 0 && <span className="notification-count">{count > 9 ? '9+' : count}</span>}
      </button>
      {open && (
        <div className="bell-menu">
          {items.length === 0 ? <div className="state-box muted">No notifications.</div> : items.map((n) => (
            <button key={n.id} className={`bell-item ${n.read ? '' : 'unread'}`} onClick={() => openItem(n)}>
              <span>{n.message}</span>
              <small className="muted">{dateTime(n.createdAt)}</small>
            </button>
          ))}
          <button className="text-button bell-all" onClick={() => { setOpen(false); navigate('/notifications') }}>View all</button>
        </div>
      )}
    </div>
  )
}

export default function Layout() {
  const { user, logout } = useAuth()
  const navigate = useNavigate()
  if (!user) return null
  const doLogout = () => { logout(); navigate('/login') }
  return (
    <div className="manager-layout">
      <Sidebar role={user.role} onLogout={doLogout} />
      <div className="manager-content">
        <header className="app-header">
          <div className="header-left">
            <h2>FinVest</h2>
            <span>Enterprise Portfolio Management · all trading is simulated</span>
          </div>
          <div className="header-right">
            <NotificationBell />
            <div className="header-profile" onClick={() => navigate('/profile')} role="button" tabIndex={0}>
              <div className="profile-avatar">{user.name.charAt(0).toUpperCase()}</div>
              <div className="profile-info">
                <strong>{user.name}</strong>
                <span>{user.roleLabel}</span>
              </div>
            </div>
          </div>
        </header>
        <main className="manager-main">
          <Outlet />
        </main>
      </div>
    </div>
  )
}
