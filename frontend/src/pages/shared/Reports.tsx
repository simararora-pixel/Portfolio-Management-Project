import { useState } from 'react'
import { api, download, errorMessage } from '../../api/client'
import { useApi } from '../../api/useApi'
import type { Page, PortfolioSummary, StatementData } from '../../api/types'
import { useAuth } from '../../auth/AuthContext'
import { Card, ErrorBox, Field, Loading, Notice, PageHeader } from '../../components/ui'
import { statementPdf } from '../../utils/pdf'

export default function Reports() {
  const { user } = useAuth()
  const { data, loading, error } = useApi<Page<PortfolioSummary>>('/api/portfolios?size=200')
  const [pid, setPid] = useState<number | ''>('')
  const [from, setFrom] = useState('')
  const [to, setTo] = useState('')
  const [msg, setMsg] = useState<string | null>(null)
  const selected = pid || data?.items[0]?.id
  const run = async (fn: () => Promise<void>) => { setMsg(null); try { await fn() } catch (e) { setMsg(errorMessage(e)) } }

  const pdf = () => run(async () => {
    const qs = new URLSearchParams()
    if (from) qs.set('from', from)
    if (to) qs.set('to', to)
    const r = await api.get<StatementData>(`/api/reports/portfolios/${selected}/statement${qs.toString() ? `?${qs}` : ''}`)
    statementPdf(r.data)
  })

  return (
    <div className="feature-page">
      <PageHeader eyebrow="REPORTS" title={user!.role === 'CLIENT' ? 'Statements' : 'Reports'} description="Download statements (PDF) and data exports (CSV, opens in Excel)." />
      {msg && <Notice tone="error">{msg}</Notice>}
      {loading ? <Loading /> : error ? <ErrorBox message={error} /> : (
        <div className="stack">
          <Card title="Portfolio reports">
            <div className="form-grid">
              <Field label="Portfolio">
                <select value={selected ?? ''} onChange={(e) => setPid(Number(e.target.value))}>
                  {data!.items.map((p) => <option key={p.id} value={p.id}>{p.name}{p.ownerName ? ` · ${p.ownerName}` : ''}</option>)}
                </select>
              </Field>
              <div />
              <Field label="Statement from (optional)"><input type="date" value={from} onChange={(e) => setFrom(e.target.value)} /></Field>
              <Field label="Statement to (optional)"><input type="date" value={to} onChange={(e) => setTo(e.target.value)} /></Field>
            </div>
            {data!.items.length === 0 ? <Notice>No portfolios available.</Notice> : (
              <div className="report-grid">
                <button className="report-tile" onClick={pdf}><strong>Portfolio statement</strong><span>PDF · summary, holdings, trades, performance, notes</span></button>
                <button className="report-tile" onClick={() => run(() => download(`/api/reports/portfolios/${selected}/holdings.csv`, 'holdings.csv'))}><strong>Holdings & valuation</strong><span>CSV · allocation, P&L per holding</span></button>
                <button className="report-tile" onClick={() => run(() => download(`/api/reports/portfolios/${selected}/transactions.csv`, 'transactions.csv'))}><strong>Transaction history</strong><span>CSV · all simulated trades</span></button>
                <button className="report-tile" onClick={() => run(() => download(`/api/reports/portfolios/${selected}/performance.csv`, 'performance.csv'))}><strong>Performance history</strong><span>CSV · value snapshots</span></button>
                <button className="report-tile" onClick={() => run(() => download(`/api/reports/portfolios/${selected}/risk.csv`, 'risk.csv'))}><strong>Risk assessment</strong><span>CSV · metrics vs limits</span></button>
              </div>
            )}
          </Card>
          {user!.role === 'ADMIN' && (
            <Card title="Administrative reports">
              <div className="report-grid">
                <button className="report-tile" onClick={() => run(() => download('/api/reports/admin/summary.csv', 'admin-summary.csv'))}><strong>Platform summary</strong><span>CSV · every portfolio, value, P&L, alerts, data checks</span></button>
              </div>
            </Card>
          )}
        </div>
      )}
    </div>
  )
}
