import { Link, useNavigate } from 'react-router-dom'
import { useApi } from '../../api/useApi'
import type { AdminDashboard } from '../../api/types'
import { Badge, Card, Empty, ErrorBox, Loading, Notice, StatCard } from '../../components/ui'
import { date, dateTime, money, moneyShort, number } from '../../utils/format'

export default function AdminDashboardPage() {
  const navigate = useNavigate()
  const { data, loading, error, reload } = useApi<AdminDashboard>('/api/dashboard/admin')
  if (loading) return <div className="dashboard-page"><Loading /></div>
  if (error) return <div className="dashboard-page"><ErrorBox message={error} onRetry={reload} /></div>
  const d = data!
  return (
    <div className="dashboard-page">
      <div className="dashboard-header">
        <div>
          <p className="dashboard-eyebrow">ADMINISTRATION</p>
          <h1>System Overview</h1>
          <p className="dashboard-description">Users, portfolios, assets under management, alerts and recent activity across FinVest.</p>
        </div>
        <div className="dashboard-date"><span>Today</span><strong>{date(new Date().toISOString())}</strong></div>
      </div>
      <div className="stats-grid">
        <StatCard title="Users" icon="♙" value={number(d.totalUsers)} sub={<span>{d.admins} admin · {d.managers} managers · {d.clients} clients · {d.activeUsers} active</span>} />
        <StatCard title="Assets under management" value={moneyShort(d.aum)} sub={<span>{money(d.aum)} recomputed live</span>} />
        <StatCard title="Portfolios / assets" icon="▤" value={`${d.portfolios} / ${d.assets}`} sub={<span>portfolios / listed assets</span>} />
        <StatCard title="Pending / alerts" icon="!" value={`${d.pendingRequests} / ${d.openAlerts}`} tone={d.openAlerts ? 'negative' : 'positive'} sub={<span>pending requests / open risk alerts</span>} />
      </div>
      {d.dataQuality.length > 0 && (
        <Notice tone="warn">
          <strong>Data checks ({d.dataQuality.length})</strong>
          <ul className="notes-list">{d.dataQuality.map((q) => <li key={q}>{q}</li>)}</ul>
        </Notice>
      )}
      <div className="dashboard-bottom-grid">
        <Card title="Portfolios requiring review" subtitle="Open alerts, data mismatches or no assigned manager" actions={<Link className="text-button" to="/portfolios">All portfolios</Link>}>
          {d.portfoliosNeedingReview.length === 0 ? <Empty>Everything looks fine.</Empty> : (
            <div className="request-list">
              {d.portfoliosNeedingReview.map((p) => (
                <div className="request-row clickable" key={p.id} onClick={() => navigate(`/portfolios/${p.id}`)}>
                  <div className="request-info"><strong>{p.name}</strong>
                    <span>{p.ownerName ?? 'no owner'} · {p.managerName ?? 'no manager'}{p.storedValueMismatch ? ' · stored value mismatch' : ''}</span></div>
                  <div className="request-right"><strong>{moneyShort(p.totalValue)}</strong>{p.openAlerts > 0 && <span className="risk-badge high">{p.openAlerts} alert{p.openAlerts > 1 ? 's' : ''}</span>}</div>
                </div>
              ))}
            </div>
          )}
        </Card>
        <Card title="Open risk alerts" actions={<Link className="text-button" to="/risk">Risk center</Link>}>
          {d.alerts.length === 0 ? <Empty>No open alerts.</Empty> : (
            <div className="request-list">
              {d.alerts.map((a) => (
                <div className="request-row" key={a.id}>
                  <div className="request-info"><strong>{a.portfolioName}</strong><span>{a.message}</span></div>
                  <div className="request-right"><Badge value={a.severity} /></div>
                </div>
              ))}
            </div>
          )}
        </Card>
      </div>
      <div className="dashboard-bottom-grid">
        <Card title="Recent activity" subtitle="Audit trail" actions={<Link className="text-button" to="/admin/audit">Full log</Link>}>
          {d.recentActivity.length === 0 ? <Empty>No activity yet.</Empty> : (
            <ul className="activity-list">
              {d.recentActivity.map((a) => <li key={a.id}><strong>{a.action.replace(/_/g, ' ').toLowerCase()}</strong> by {a.actorName ?? 'system'}{a.details ? ` · ${a.details}` : ''}<small className="muted">{dateTime(a.createdAt)}</small></li>)}
            </ul>
          )}
        </Card>
        <Card title="Recent transactions">
          {d.recentTrades.length === 0 ? <Empty>No trades yet.</Empty> : (
            <div className="client-table-wrapper"><table className="client-table">
              <thead><tr><th>Date</th><th>Portfolio</th><th>Type</th><th>Asset</th><th className="num">Amount</th></tr></thead>
              <tbody>{d.recentTrades.map((t) => <tr key={t.id}><td>{date(t.date)}</td><td>{t.portfolioName}</td><td><Badge value={t.type} /></td><td>{t.quantity} × {t.ticker}</td><td className="num">{money(t.amount)}</td></tr>)}</tbody>
            </table></div>
          )}
        </Card>
      </div>
    </div>
  )
}
