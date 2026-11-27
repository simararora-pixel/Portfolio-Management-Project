import { useState } from 'react'
import { Link } from 'react-router-dom'
import { useApi } from '../../api/useApi'
import type { AlertView, LimitView } from '../../api/types'
import { useAuth } from '../../auth/AuthContext'
import { LimitModal } from '../../components/portfolio'
import { Badge, Card, DataTable, ErrorBox, Loading, PageHeader, Tabs } from '../../components/ui'
import { dateTime } from '../../utils/format'

export default function RiskCenter() {
  const { user } = useAuth()
  const [status, setStatus] = useState<'OPEN' | 'RESOLVED' | 'ALL'>('OPEN')
  const alerts = useApi<AlertView[]>(`/api/risk/alerts?status=${status}`)
  const limits = useApi<LimitView[]>('/api/risk/limits')
  const [editing, setEditing] = useState<LimitView | null>(null)
  const isAdmin = user!.role === 'ADMIN'
  const fmt = (m: string, v: number) => (m === 'MAX_HHI' ? Number(v).toFixed(3) : `${Number(v).toFixed(2)}%`)

  return (
    <div className="feature-page">
      <PageHeader eyebrow="RISK MANAGEMENT" title="Risk Center"
        description="Every portfolio is re-checked after each trade, price change and hourly. Only one alert stays open per portfolio and metric, and it closes itself when the breach is fixed." />
      <Card title="Risk alerts">
        <Tabs active={status} onChange={setStatus} tabs={[{ id: 'OPEN', label: 'Open' }, { id: 'RESOLVED', label: 'Resolved' }, { id: 'ALL', label: 'All' }]} />
        {alerts.loading ? <Loading /> : alerts.error ? <ErrorBox message={alerts.error} onRetry={alerts.reload} /> : (
          <DataTable rows={alerts.data!} rowKey={(a) => a.id} empty="No alerts." search={(a) => `${a.portfolioName} ${a.metricLabel}`} columns={[
            { key: 'p', header: 'Portfolio', render: (a) => <Link to={`/portfolios/${a.portfolioId}`}><strong>{a.portfolioName}</strong></Link>, sortValue: (a) => a.portfolioName },
            { key: 'm', header: 'Metric', render: (a) => a.metricLabel },
            { key: 'v', header: 'Observed', align: 'right', render: (a) => fmt(a.metric, a.observedValue) },
            { key: 't', header: 'Limit', align: 'right', render: (a) => fmt(a.metric, a.threshold) },
            { key: 's', header: 'Severity', render: (a) => <Badge value={a.severity} />, sortValue: (a) => ({ HIGH: 3, MEDIUM: 2, LOW: 1 })[a.severity] },
            { key: 'st', header: 'Status', render: (a) => <Badge value={a.status} /> },
            { key: 'c', header: 'Opened', render: (a) => dateTime(a.createdAt), sortValue: (a) => a.createdAt },
            { key: 'r', header: 'Last checked / resolved', render: (a) => dateTime(a.resolvedAt ?? a.lastCheckedAt) },
          ]} />
        )}
      </Card>
      <Card title="Platform default limits" subtitle={isAdmin ? 'Apply to every portfolio unless a portfolio override exists. Click a row to edit.' : 'Set by administrators. You can override them per portfolio from the portfolio Risk tab.'}>
        {limits.loading ? <Loading /> : (
          <DataTable rows={limits.data ?? []} rowKey={(l) => l.id} onRowClick={isAdmin ? setEditing : undefined} columns={[
            { key: 'm', header: 'Metric', render: (l) => <strong>{l.metricLabel}</strong> },
            { key: 't', header: 'Threshold', align: 'right', render: (l) => fmt(l.metric, l.threshold) },
            { key: 's', header: 'Severity', render: (l) => <Badge value={l.severity} /> },
            { key: 'a', header: 'Active', render: (l) => <Badge value={l.active ? 'Active' : 'Inactive'} /> },
          ]} />
        )}
      </Card>
      {editing && <LimitModal portfolioId={null} metric={editing.metric} existing={editing} onClose={() => setEditing(null)}
        onDone={() => { setEditing(null); limits.reload(); alerts.reload() }} />}
    </div>
  )
}
