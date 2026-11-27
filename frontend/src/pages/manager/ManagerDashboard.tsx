import { Link, useNavigate } from 'react-router-dom'
import { useApi } from '../../api/useApi'
import type { ManagerDashboard } from '../../api/types'
import { useAuth } from '../../auth/AuthContext'
import { AllocationChart } from '../../components/charts'
import { Badge, Card, Empty, ErrorBox, Loading, StatCard } from '../../components/ui'
import { date, money, moneyShort, number, pct, signedMoney, toneOf } from '../../utils/format'

export default function ManagerDashboardPage() {
  const { user } = useAuth()
  const navigate = useNavigate()
  const { data, loading, error, reload } = useApi<ManagerDashboard>('/api/dashboard/manager')
  if (loading) return <div className="dashboard-page"><Loading /></div>
  if (error) return <div className="dashboard-page"><ErrorBox message={error} onRetry={reload} /></div>
  const d = data!
  return (
    <div className="dashboard-page">
      <div className="dashboard-header">
        <div>
          <p className="dashboard-eyebrow">PORTFOLIO MANAGEMENT</p>
          <h1>Welcome, {user!.name.split(' ')[0]}</h1>
          <p className="dashboard-description">Monitor your clients, portfolios, performance and investment requests.</p>
        </div>
        <div className="dashboard-date"><span>Today</span><strong>{date(new Date().toISOString())}</strong></div>
      </div>
      {d.clients === 0 && <Empty>No clients are assigned to you yet. An administrator can assign clients from Users &amp; Access.</Empty>}
      <div className="stats-grid">
        <StatCard title="Assigned clients" icon="♙" value={number(d.clients)} sub={<span>{d.portfolios} portfolios</span>} />
        <StatCard title="Assets under management" value={moneyShort(d.aum)} sub={<span>{money(d.aum)}</span>} />
        <StatCard title="Unrealized P&L" value={signedMoney(d.unrealizedPnl)} tone={toneOf(d.unrealizedPnl)} sub={<span>across all managed portfolios</span>} />
        <StatCard title="Needs attention" icon="!" value={`${d.pendingRequests} / ${d.openAlerts}`} tone={d.pendingRequests + d.openAlerts > 0 ? 'negative' : 'positive'} sub={<span>pending requests / open risk alerts</span>} />
      </div>
      <div className="dashboard-main-grid">
        <Card title="Top portfolios" subtitle="By unrealized return since purchase" actions={<Link className="text-button" to="/analytics">Analytics</Link>}>
          {d.topPortfolios.length === 0 ? <Empty>No portfolios yet.</Empty> : (
            <div className="portfolio-table">
              {d.topPortfolios.map((p) => (
                <div className="portfolio-row clickable" key={p.portfolioId} onClick={() => navigate(`/portfolios/${p.portfolioId}`)}>
                  <div><strong>{p.portfolioName}</strong><span>{p.ownerName}</span></div>
                  <span>{moneyShort(p.totalValue)}</span>
                  <strong className={toneOf(p.unrealizedPnlPct)}>{pct(p.unrealizedPnlPct, 2, true)}</strong>
                </div>
              ))}
            </div>
          )}
        </Card>
        <Card title="Asset allocation" subtitle="All managed portfolios"><AllocationChart slices={d.allocationByType} /></Card>
      </div>
      <div className="dashboard-bottom-grid">
        <Card title="Pending investment requests" subtitle="Awaiting your review" actions={<Link className="text-button" to="/requests">View all</Link>}>
          {d.pending.length === 0 ? <Empty>Nothing waiting for you.</Empty> : (
            <div className="request-list">
              {d.pending.map((r) => (
                <div className="request-row" key={r.id}>
                  <div className="request-info"><strong>{r.clientName}</strong><span>{r.type} · {r.ticker ? `${r.quantity} × ${r.ticker}` : money(r.amount)}</span></div>
                  <div className="request-right"><strong>{money(r.estimatedValue)}</strong><span className="pending-badge">Pending</span></div>
                </div>
              ))}
            </div>
          )}
        </Card>
        <Card title="Risk alerts" actions={<Link className="text-button" to="/risk">Risk center</Link>}>
          {d.alerts.length === 0 ? <Empty>No open alerts.</Empty> : (
            <div className="request-list">
              {d.alerts.map((a) => (
                <div className="request-row clickable" key={a.id} onClick={() => navigate(`/portfolios/${a.portfolioId}`)}>
                  <div className="request-info"><strong>{a.portfolioName}</strong><span>{a.message}</span></div>
                  <div className="request-right"><Badge value={a.severity} /></div>
                </div>
              ))}
            </div>
          )}
        </Card>
      </div>
      <Card title="Recent transactions">
        {d.recentTrades.length === 0 ? <Empty>No trades yet.</Empty> : (
          <div className="client-table-wrapper"><table className="client-table">
            <thead><tr><th>Date</th><th>Portfolio</th><th>Type</th><th>Asset</th><th className="num">Qty</th><th className="num">Amount</th></tr></thead>
            <tbody>{d.recentTrades.map((t) => <tr key={t.id}><td>{date(t.date)}</td><td>{t.portfolioName}</td><td><Badge value={t.type} /></td><td>{t.ticker}</td><td className="num">{t.quantity}</td><td className="num">{money(t.amount)}</td></tr>)}</tbody>
          </table></div>
        )}
      </Card>
    </div>
  )
}
