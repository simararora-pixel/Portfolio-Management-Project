import { useMemo, useState, type ReactNode } from 'react'

export function PageHeader({ eyebrow, title, description, actions }: {
  eyebrow?: string; title: string; description?: string; actions?: ReactNode
}) {
  return (
    <div className="feature-header">
      <div>
        {eyebrow && <p className="feature-eyebrow">{eyebrow}</p>}
        <h1>{title}</h1>
        {description && <p>{description}</p>}
      </div>
      {actions && <div className="header-actions">{actions}</div>}
    </div>
  )
}

export function StatCard({ title, value, sub, tone, icon = '₹' }: {
  title: string; value: ReactNode; sub?: ReactNode; tone?: string; icon?: string
}) {
  return (
    <div className="stat-card">
      <div className="stat-card-top">
        <span>{title}</span>
        <div className="stat-icon" aria-hidden>{icon}</div>
      </div>
      <div className="stat-value">{value}</div>
      {sub !== undefined && <div className={`stat-change ${tone ?? ''}`}>{sub}</div>}
    </div>
  )
}

export function Card({ title, subtitle, actions, children, className = '' }: {
  title?: string; subtitle?: string; actions?: ReactNode; children: ReactNode; className?: string
}) {
  return (
    <section className={`dashboard-card ${className}`}>
      {(title || actions) && (
        <div className="card-header">
          <div>
            {title && <h2>{title}</h2>}
            {subtitle && <p>{subtitle}</p>}
          </div>
          {actions}
        </div>
      )}
      <div className="card-body">{children}</div>
    </section>
  )
}

export const Loading = ({ label = 'Loading…' }: { label?: string }) => (
  <div className="state-box" role="status"><span className="spinner" aria-hidden /> {label}</div>
)

export const ErrorBox = ({ message, onRetry }: { message: string; onRetry?: () => void }) => (
  <div className="notice notice-error" role="alert">
    <span>{message}</span>
    {onRetry && <button className="text-button" onClick={onRetry}>Retry</button>}
  </div>
)

export const Empty = ({ children }: { children: ReactNode }) => <div className="state-box muted">{children}</div>

export const Notice = ({ tone = 'info', children }: { tone?: 'info' | 'warn' | 'error' | 'success'; children: ReactNode }) => (
  <div className={`notice notice-${tone}`}>{children}</div>
)

export function Notes({ notes, tone = 'info' }: { notes: string[] | null | undefined; tone?: 'info' | 'warn' }) {
  if (!notes || notes.length === 0) return null
  return (
    <div className={`notice notice-${tone}`}>
      <ul className="notes-list">{notes.map((n) => <li key={n}>{n}</li>)}</ul>
    </div>
  )
}

const badgeTone: Record<string, string> = {
  LOW: 'low', MEDIUM: 'moderate', HIGH: 'high',
  Low: 'low', Moderate: 'moderate', High: 'high',
  Conservative: 'low', Aggressive: 'high',
  OK: 'low', BREACH: 'high', NO_DATA: 'neutral', NO_LIMIT: 'neutral',
  PENDING: 'moderate', APPROVED: 'low', REJECTED: 'high', CANCELLED: 'neutral',
  OPEN: 'high', RESOLVED: 'low', PROPOSED: 'moderate', EXECUTED: 'low', DISCARDED: 'neutral',
  BUY: 'buy', SELL: 'sell', DEPOSIT: 'buy', WITHDRAW: 'sell',
  ADMIN: 'admin', MANAGER: 'manager', CLIENT: 'client',
  Active: 'low', Inactive: 'neutral',
}

export const Badge = ({ value, label }: { value: string | null | undefined; label?: string }) =>
  value ? <span className={`risk-badge ${badgeTone[value] ?? 'neutral'}`}>{label ?? value.replace('_', ' ')}</span> : <span className="muted">—</span>

export function Modal({ title, onClose, children, wide }: { title: string; onClose: () => void; children: ReactNode; wide?: boolean }) {
  return (
    <div className="modal-backdrop" onMouseDown={(e) => e.target === e.currentTarget && onClose()}>
      <div className={`modal ${wide ? 'modal-wide' : ''}`} role="dialog" aria-modal="true" aria-label={title}>
        <div className="modal-head">
          <h2>{title}</h2>
          <button className="icon-button" onClick={onClose} aria-label="Close">✕</button>
        </div>
        {children}
      </div>
    </div>
  )
}

export function Tabs<T extends string>({ tabs, active, onChange }: { tabs: { id: T; label: string }[]; active: T; onChange: (t: T) => void }) {
  return (
    <div className="tabs" role="tablist">
      {tabs.map((t) => (
        <button key={t.id} role="tab" aria-selected={active === t.id}
          className={`tab ${active === t.id ? 'active' : ''}`} onClick={() => onChange(t.id)}>
          {t.label}
        </button>
      ))}
    </div>
  )
}

export function Field({ label, error, children, hint }: { label: string; error?: string; hint?: string; children: ReactNode }) {
  return (
    <label className="input-group">
      <span className="field-label">{label}</span>
      {children}
      {hint && !error && <small className="muted">{hint}</small>}
      {error && <small className="field-error">{error}</small>}
    </label>
  )
}

// ----------------------------------------------------------------- DataTable

export interface Column<T> {
  key: string
  header: string
  render: (row: T) => ReactNode
  sortValue?: (row: T) => number | string | null
  align?: 'right' | 'left'
}

export function DataTable<T>({ rows, columns, rowKey, search, pageSize = 10, empty = 'Nothing to show yet.', initialSort, onRowClick }: {
  rows: T[]
  columns: Column<T>[]
  rowKey: (r: T) => string | number
  search?: (r: T) => string
  pageSize?: number
  empty?: ReactNode
  initialSort?: { key: string; dir: 'asc' | 'desc' }
  onRowClick?: (r: T) => void
}) {
  const [q, setQ] = useState('')
  const [sort, setSort] = useState(initialSort ?? null)
  const [page, setPage] = useState(0)

  const filtered = useMemo(() => {
    const needle = q.trim().toLowerCase()
    let out = search && needle ? rows.filter((r) => search(r).toLowerCase().includes(needle)) : rows
    if (sort) {
      const col = columns.find((c) => c.key === sort.key)
      if (col?.sortValue) {
        const sv = col.sortValue
        out = [...out].sort((a, b) => {
          const x = sv(a), y = sv(b)
          if (x === y) return 0
          if (x === null) return 1
          if (y === null) return -1
          const c = x < y ? -1 : 1
          return sort.dir === 'asc' ? c : -c
        })
      }
    }
    return out
  }, [rows, q, sort, columns, search])

  const pages = Math.max(1, Math.ceil(filtered.length / pageSize))
  const current = Math.min(page, pages - 1)
  const visible = filtered.slice(current * pageSize, current * pageSize + pageSize)

  const toggle = (c: Column<T>) => {
    if (!c.sortValue) return
    setSort((s) => (s?.key === c.key ? { key: c.key, dir: s.dir === 'asc' ? 'desc' : 'asc' } : { key: c.key, dir: 'desc' }))
  }

  return (
    <div className="table-block">
      {search && (
        <div className="table-tools">
          <input className="search-input" placeholder="Search…" value={q} aria-label="Search table"
            onChange={(e) => { setQ(e.target.value); setPage(0) }} />
          <span className="muted">{filtered.length} row{filtered.length === 1 ? '' : 's'}</span>
        </div>
      )}
      <div className="client-table-wrapper">
        <table className="client-table">
          <thead>
            <tr>
              {columns.map((c) => (
                <th key={c.key} className={`${c.align === 'right' ? 'num' : ''} ${c.sortValue ? 'sortable' : ''}`}
                  onClick={() => toggle(c)} aria-sort={sort?.key === c.key ? (sort.dir === 'asc' ? 'ascending' : 'descending') : undefined}>
                  {c.header}{sort?.key === c.key ? (sort.dir === 'asc' ? ' ▲' : ' ▼') : ''}
                </th>
              ))}
            </tr>
          </thead>
          <tbody>
            {visible.length === 0 ? (
              <tr><td colSpan={columns.length} className="muted center">{empty}</td></tr>
            ) : visible.map((r) => (
              <tr key={rowKey(r)} className={onRowClick ? 'clickable' : ''} onClick={onRowClick ? () => onRowClick(r) : undefined}>
                {columns.map((c) => <td key={c.key} className={c.align === 'right' ? 'num' : ''}>{c.render(r)}</td>)}
              </tr>
            ))}
          </tbody>
        </table>
      </div>
      {pages > 1 && (
        <div className="pager">
          <button className="text-button" disabled={current === 0} onClick={() => setPage(current - 1)}>← Prev</button>
          <span className="muted">Page {current + 1} of {pages}</span>
          <button className="text-button" disabled={current >= pages - 1} onClick={() => setPage(current + 1)}>Next →</button>
        </div>
      )}
    </div>
  )
}
