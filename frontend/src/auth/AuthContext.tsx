import { createContext, useCallback, useContext, useEffect, useMemo, useState, type ReactNode } from 'react'
import { api, setUnauthorizedHandler, tokenStore } from '../api/client'
import type { LoginResponse, Role, UserView } from '../api/types'

interface AuthState {
  user: UserView | null
  ready: boolean
  login: (email: string, password: string) => Promise<UserView>
  logout: () => void
  refresh: () => Promise<void>
}

const AuthContext = createContext<AuthState | null>(null)

export function AuthProvider({ children }: { children: ReactNode }) {
  const [user, setUser] = useState<UserView | null>(null)
  // With no saved token there is nothing to restore, so we're ready immediately.
  const [ready, setReady] = useState(() => !tokenStore.get())

  const logout = useCallback(() => {
    tokenStore.clear()
    setUser(null)
  }, [])

  const refresh = useCallback(async () => {
    const r = await api.get<UserView>('/api/auth/me')
    setUser(r.data)
  }, [])

  useEffect(() => {
    setUnauthorizedHandler(logout)
    if (!tokenStore.get()) return
    // Restore the session from a saved token (e.g. after a page refresh).
    api.get<UserView>('/api/auth/me')
      .then((r) => setUser(r.data))
      .catch(() => logout())
      .finally(() => setReady(true))
  }, [logout])

  const login = useCallback(async (email: string, password: string) => {
    const r = await api.post<LoginResponse>('/api/auth/login', { email, password })
    tokenStore.set(r.data.token)
    setUser(r.data.user)
    return r.data.user
  }, [])

  const value = useMemo(() => ({ user, ready, login, logout, refresh }), [user, ready, login, logout, refresh])
  return <AuthContext.Provider value={value}>{children}</AuthContext.Provider>
}

// eslint-disable-next-line react-refresh/only-export-components
export function useAuth() {
  const ctx = useContext(AuthContext)
  if (!ctx) throw new Error('useAuth must be used inside AuthProvider')
  return ctx
}

// eslint-disable-next-line react-refresh/only-export-components
export const homeFor = (role: Role) => (role === 'ADMIN' ? '/admin' : role === 'MANAGER' ? '/manager' : '/client')
