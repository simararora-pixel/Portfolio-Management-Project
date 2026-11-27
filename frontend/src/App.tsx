import type { ReactNode } from 'react'
import { Navigate, Route, Routes } from 'react-router-dom'
import type { Role } from './api/types'
import { homeFor, useAuth } from './auth/AuthContext'
import Layout from './components/Layout'
import { Loading } from './components/ui'
import Login from './pages/Login'
import AdminDashboardPage from './pages/admin/AdminDashboard'
import AuditLog from './pages/admin/AuditLog'
import MarketData from './pages/admin/MarketData'
import SettingsPage from './pages/admin/Settings'
import Users from './pages/admin/Users'
import ClientDashboardPage from './pages/client/ClientDashboard'
import Clients from './pages/manager/Clients'
import ManagerDashboardPage from './pages/manager/ManagerDashboard'
import Analytics from './pages/shared/Analytics'
import AssetsPage from './pages/shared/Assets'
import Notifications from './pages/shared/Notifications'
import PortfolioDetailPage from './pages/shared/PortfolioDetail'
import Portfolios from './pages/shared/Portfolios'
import Profile from './pages/shared/Profile'
import Reports from './pages/shared/Reports'
import Requests from './pages/shared/Requests'
import RiskCenter from './pages/shared/RiskCenter'

/** UI-level guard only. The backend enforces every permission again on each request. */
function RequireRole({ roles, children }: { roles?: Role[]; children: ReactNode }) {
  const { user } = useAuth()
  if (!user) return <Navigate to="/login" replace />
  if (roles && !roles.includes(user.role)) return <Navigate to={homeFor(user.role)} replace />
  return <>{children}</>
}

export default function App() {
  const { user, ready } = useAuth()
  if (!ready) return <Loading label="Starting FinVest…" />

  return (
    <Routes>
      <Route path="/login" element={user ? <Navigate to={homeFor(user.role)} replace /> : <Login />} />
      <Route element={<RequireRole><Layout /></RequireRole>}>
        <Route path="/admin" element={<RequireRole roles={['ADMIN']}><AdminDashboardPage /></RequireRole>} />
        <Route path="/admin/users" element={<RequireRole roles={['ADMIN']}><Users /></RequireRole>} />
        <Route path="/admin/audit" element={<RequireRole roles={['ADMIN']}><AuditLog /></RequireRole>} />
        <Route path="/admin/settings" element={<RequireRole roles={['ADMIN']}><SettingsPage /></RequireRole>} />
        <Route path="/admin/market-data" element={<RequireRole roles={['ADMIN']}><MarketData /></RequireRole>} />

        <Route path="/manager" element={<RequireRole roles={['MANAGER']}><ManagerDashboardPage /></RequireRole>} />
        <Route path="/clients" element={<RequireRole roles={['MANAGER', 'ADMIN']}><Clients /></RequireRole>} />
        <Route path="/assets" element={<RequireRole roles={['MANAGER', 'ADMIN']}><AssetsPage /></RequireRole>} />

        <Route path="/client" element={<RequireRole roles={['CLIENT']}><ClientDashboardPage /></RequireRole>} />

        <Route path="/portfolios" element={<Portfolios />} />
        <Route path="/portfolios/:id" element={<PortfolioDetailPage />} />
        <Route path="/requests" element={<Requests />} />
        <Route path="/analytics" element={<Analytics />} />
        <Route path="/risk" element={<RequireRole roles={['MANAGER', 'ADMIN']}><RiskCenter /></RequireRole>} />
        <Route path="/reports" element={<Reports />} />
        <Route path="/notifications" element={<Notifications />} />
        <Route path="/profile" element={<Profile />} />
      </Route>
      <Route path="*" element={<Navigate to={user ? homeFor(user.role) : '/login'} replace />} />
    </Routes>
  )
}
