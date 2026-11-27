import { useState, type FormEvent } from 'react'
import { api, errorMessage, fieldErrors } from '../../api/client'
import { useApi } from '../../api/useApi'
import type { Page, Role, UserView } from '../../api/types'
import { useAuth } from '../../auth/AuthContext'
import { Badge, ErrorBox, Field, Loading, Modal, Notice, PageHeader } from '../../components/ui'
import { dateTime } from '../../utils/format'

export default function Users() {
  const { user: me } = useAuth()
  const [role, setRole] = useState<Role | ''>('')
  const [active, setActive] = useState<'' | 'true' | 'false'>('')
  const [q, setQ] = useState('')
  const [page, setPage] = useState(0)
  const qs = new URLSearchParams({ page: String(page), size: '15' })
  if (role) qs.set('role', role)
  if (active) qs.set('active', active)
  if (q.trim()) qs.set('q', q.trim())
  const { data, loading, error, reload } = useApi<Page<UserView>>(`/api/admin/users?${qs}`)
  const managers = useApi<Page<UserView>>('/api/admin/users?role=MANAGER&active=true&size=100')
  const [editing, setEditing] = useState<UserView | 'new' | null>(null)
  const [resetFor, setResetFor] = useState<UserView | null>(null)
  const [msg, setMsg] = useState<{ tone: 'success' | 'error'; text: string } | null>(null)

  const act = async (fn: () => Promise<unknown>, ok: string) => {
    setMsg(null)
    try { await fn(); setMsg({ tone: 'success', text: ok }); reload(); managers.reload() }
    catch (e) { setMsg({ tone: 'error', text: errorMessage(e) }) }
  }

  return (
    <div className="feature-page">
      <PageHeader eyebrow="ADMINISTRATION" title="Users & Access" description="Create accounts, assign roles, link clients to portfolio managers, and deactivate access."
        actions={<button className="primary-button" onClick={() => setEditing('new')}>+ New user</button>} />
      {msg && <Notice tone={msg.tone}>{msg.text}</Notice>}
      <div className="toolbar">
        <input className="search-input" placeholder="Search name or email…" value={q} onChange={(e) => { setQ(e.target.value); setPage(0) }} aria-label="Search users" />
        <select value={role} onChange={(e) => { setRole(e.target.value as Role | ''); setPage(0) }} aria-label="Role filter">
          <option value="">All roles</option><option value="ADMIN">Administrators</option><option value="MANAGER">Portfolio managers</option><option value="CLIENT">Clients</option>
        </select>
        <select value={active} onChange={(e) => { setActive(e.target.value as '' | 'true' | 'false'); setPage(0) }} aria-label="Status filter">
          <option value="">Any status</option><option value="true">Active</option><option value="false">Deactivated</option>
        </select>
      </div>
      {loading && !data ? <Loading /> : error ? <ErrorBox message={error} onRetry={reload} /> : (
        <section className="feature-card">
          <div className="client-table-wrapper">
            <table className="client-table">
              <thead><tr><th>User</th><th>Role</th><th>Manager</th><th>Status</th><th>Last sign-in</th><th /></tr></thead>
              <tbody>
                {data!.items.length === 0 && <tr><td colSpan={6} className="muted center">No users match.</td></tr>}
                {data!.items.map((u) => (
                  <tr key={u.id}>
                    <td><strong>{u.name}</strong><br /><span className="muted small">{u.email}</span>{!u.passwordSet && <span className="tag warn">no password</span>}</td>
                    <td><Badge value={u.role} label={u.roleLabel} /></td>
                    <td>{u.role === 'CLIENT' ? (
                      <select className="inline-select" value={u.managerId ?? ''} aria-label={`Manager for ${u.name}`}
                        onChange={(e) => act(() => e.target.value ? api.put(`/api/admin/users/${u.id}/manager`, { managerId: Number(e.target.value) }) : api.delete(`/api/admin/users/${u.id}/manager`),
                          e.target.value ? `${u.name} assigned.` : `${u.name} unassigned.`)}>
                        <option value="">Unassigned</option>
                        {managers.data?.items.map((m) => <option key={m.id} value={m.id}>{m.name}</option>)}
                      </select>) : <span className="muted">—</span>}</td>
                    <td><Badge value={u.active ? 'Active' : 'Inactive'} /></td>
                    <td className="muted small">{dateTime(u.lastLoginAt)}</td>
                    <td><span className="row-actions">
                      <button className="text-button" onClick={() => setEditing(u)}>Edit</button>
                      <button className="text-button" onClick={() => setResetFor(u)}>Reset password</button>
                      {u.id !== me!.id && (u.active
                        ? <button className="text-button negative" onClick={() => act(() => api.post(`/api/admin/users/${u.id}/deactivate`), `${u.name} deactivated.`)}>Deactivate</button>
                        : <button className="text-button positive" onClick={() => act(() => api.post(`/api/admin/users/${u.id}/activate`), `${u.name} activated.`)}>Activate</button>)}
                    </span></td>
                  </tr>
                ))}
              </tbody>
            </table>
          </div>
          {data!.totalPages > 1 && (
            <div className="pager">
              <button className="text-button" disabled={page === 0} onClick={() => setPage(page - 1)}>← Prev</button>
              <span className="muted">Page {page + 1} of {data!.totalPages} · {data!.totalItems} users</span>
              <button className="text-button" disabled={page >= data!.totalPages - 1} onClick={() => setPage(page + 1)}>Next →</button>
            </div>
          )}
        </section>
      )}
      {editing && <UserModal user={editing === 'new' ? null : editing} managers={managers.data?.items ?? []} onClose={() => setEditing(null)}
        onDone={(t) => { setEditing(null); setMsg({ tone: 'success', text: t }); reload(); managers.reload() }} />}
      {resetFor && <ResetModal user={resetFor} onClose={() => setResetFor(null)} onDone={() => { setResetFor(null); setMsg({ tone: 'success', text: `Password reset for ${resetFor.name}. Share it with them securely.` }); reload() }} />}
    </div>
  )
}

function UserModal({ user, managers, onClose, onDone }: { user: UserView | null; managers: UserView[]; onClose: () => void; onDone: (msg: string) => void }) {
  const [name, setName] = useState(user?.name ?? '')
  const [email, setEmail] = useState(user?.email ?? '')
  const [role, setRole] = useState<Role>(user?.role ?? 'CLIENT')
  const [phone, setPhone] = useState(user?.phone ?? '')
  const [password, setPassword] = useState('')
  const [managerId, setManagerId] = useState<number | ''>('')
  const [err, setErr] = useState<string | null>(null)
  const [fe, setFe] = useState<Record<string, string>>({})
  const submit = async (e: FormEvent) => {
    e.preventDefault(); setErr(null); setFe({})
    try {
      if (user) await api.put(`/api/admin/users/${user.id}`, { name, email, role, phone: phone || null })
      else await api.post('/api/admin/users', { name, email, role, phone: phone || null, password, managerId: role === 'CLIENT' && managerId ? managerId : null })
      onDone(user ? 'User updated.' : `${name} created. Share the temporary password with them securely.`)
    } catch (ex) { setErr(errorMessage(ex)); setFe(fieldErrors(ex)) }
  }
  return (
    <Modal title={user ? `Edit ${user.name}` : 'New user'} onClose={onClose}>
      <form className="form-grid" onSubmit={submit}>
        <Field label="Full name" error={fe.name}><input value={name} maxLength={100} onChange={(e) => setName(e.target.value)} required /></Field>
        <Field label="Email" error={fe.email}><input type="email" value={email} maxLength={150} onChange={(e) => setEmail(e.target.value)} required /></Field>
        <Field label="Role" error={fe.role}>
          <select value={role} onChange={(e) => setRole(e.target.value as Role)}>
            <option value="CLIENT">Client</option><option value="MANAGER">Portfolio Manager</option><option value="ADMIN">Administrator</option>
          </select>
        </Field>
        <Field label="Phone" error={fe.phone}><input value={phone} maxLength={20} onChange={(e) => setPhone(e.target.value)} /></Field>
        {!user && <Field label="Temporary password" error={fe.password} hint="8+ characters; they can change it from Profile"><input type="text" value={password} minLength={8} onChange={(e) => setPassword(e.target.value)} required /></Field>}
        {!user && role === 'CLIENT' && (
          <Field label="Portfolio manager">
            <select value={managerId} onChange={(e) => setManagerId(e.target.value ? Number(e.target.value) : '')}>
              <option value="">Assign later</option>{managers.map((m) => <option key={m.id} value={m.id}>{m.name}</option>)}
            </select>
          </Field>
        )}
        {err && <div className="span-2"><Notice tone="error">{err}</Notice></div>}
        <div className="form-actions span-2">
          <button type="button" className="secondary-button" onClick={onClose}>Cancel</button>
          <button className="primary-button">{user ? 'Save' : 'Create user'}</button>
        </div>
      </form>
    </Modal>
  )
}

function ResetModal({ user, onClose, onDone }: { user: UserView; onClose: () => void; onDone: () => void }) {
  const [pw, setPw] = useState('')
  const [err, setErr] = useState<string | null>(null)
  const submit = async (e: FormEvent) => {
    e.preventDefault(); setErr(null)
    try { await api.post(`/api/admin/users/${user.id}/reset-password`, { newPassword: pw }); onDone() } catch (ex) { setErr(errorMessage(ex)) }
  }
  return (
    <Modal title={`Reset password · ${user.name}`} onClose={onClose}>
      <form className="form-grid single" onSubmit={submit}>
        <Field label="New temporary password" hint="At least 8 characters. The user is notified."><input type="text" minLength={8} value={pw} onChange={(e) => setPw(e.target.value)} required /></Field>
        {err && <Notice tone="error">{err}</Notice>}
        <div className="form-actions"><button type="button" className="secondary-button" onClick={onClose}>Cancel</button><button className="primary-button">Reset</button></div>
      </form>
    </Modal>
  )
}
