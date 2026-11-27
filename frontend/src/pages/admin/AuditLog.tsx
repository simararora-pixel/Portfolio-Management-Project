import { useState } from 'react'
import { useApi } from '../../api/useApi'
import type { AuditView, Page } from '../../api/types'
import { ErrorBox, Loading, PageHeader } from '../../components/ui'
import { dateTime } from '../../utils/format'

const ACTIONS = ['LOGIN', 'LOGIN_FAILED', 'USER_CREATED', 'USER_UPDATED', 'USER_DEACTIVATED', 'USER_ACTIVATED', 'PASSWORD_RESET',
  'CLIENT_ASSIGNED', 'PORTFOLIO_CREATED', 'TRADE_BUY', 'TRADE_SELL', 'CASH_DEPOSIT', 'CASH_WITHDRAW', 'REQUEST_SUBMITTED',
  'REQUEST_APPROVED', 'REQUEST_REJECTED', 'PRICE_UPDATED', 'PRICES_IMPORTED', 'RISK_LIMIT_SET', 'SETTING_UPDATED',
  'REBALANCE_EXECUTED', 'SNAPSHOT_RECORDED', 'REPORT_EXPORTED']

export default function AuditLog() {
  const [action, setAction] = useState('')
  const [page, setPage] = useState(0)
  const { data, loading, error, reload } = useApi<Page<AuditView>>(`/api/admin/audit?page=${page}&size=25${action ? `&action=${action}` : ''}`)
  return (
    <div className="feature-page">
      <PageHeader eyebrow="ADMINISTRATION" title="Audit Log" description="Every sensitive action: who did it, when, and what changed. Entries cannot be edited from the app." />
      <div className="toolbar">
        <select value={action} onChange={(e) => { setAction(e.target.value); setPage(0) }} aria-label="Action filter">
          <option value="">All actions</option>{ACTIONS.map((a) => <option key={a} value={a}>{a.replace(/_/g, ' ').toLowerCase()}</option>)}
        </select>
      </div>
      {loading && !data ? <Loading /> : error ? <ErrorBox message={error} onRetry={reload} /> : (
        <section className="feature-card">
          <div className="client-table-wrapper">
            <table className="client-table">
              <thead><tr><th>When</th><th>Who</th><th>Action</th><th>Target</th><th>Details</th></tr></thead>
              <tbody>
                {data!.items.length === 0 && <tr><td colSpan={5} className="muted center">No entries.</td></tr>}
                {data!.items.map((a) => (
                  <tr key={a.id}>
                    <td className="nowrap">{dateTime(a.createdAt)}</td><td>{a.actorName ?? 'system'}</td>
                    <td><code>{a.action}</code></td><td className="muted">{a.entityType ? `${a.entityType} ${a.entityId ?? ''}` : ''}</td>
                    <td className="wrap">{a.details ?? ''}</td>
                  </tr>
                ))}
              </tbody>
            </table>
          </div>
          <div className="pager">
            <button className="text-button" disabled={page === 0} onClick={() => setPage(page - 1)}>← Newer</button>
            <span className="muted">Page {page + 1} of {Math.max(1, data!.totalPages)} · {data!.totalItems} entries</span>
            <button className="text-button" disabled={page >= data!.totalPages - 1} onClick={() => setPage(page + 1)}>Older →</button>
          </div>
        </section>
      )}
    </div>
  )
}
