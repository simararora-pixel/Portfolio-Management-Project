import { Link } from 'react-router-dom'
import { useApi } from '../../api/useApi'
import type { ClientDashboard } from '../../api/types'
import { useAuth } from '../../auth/AuthContext'
import { AllocationChart } from '../../components/charts'
import { HoldingsTable } from '../../components/portfolio'
import { Badge, Card, Empty, ErrorBox, Loading, Notice, StatCard } from '../../components/ui'
import { date, money, moneyShort, pct, signedMoney, toneOf } from '../../utils/format'

export default function ClientDashboardPage() {
  const { user } = useAuth()
  const { data, loading, error, reload } = useApi<ClientDashboard>('/api/dashboard/client')
  if (loading) return <div className="dashboard-page"><Loading /></div>
  if (error) return <div className="dashboard-page"><ErrorBox message={error} onRetry={reload} /></div>
  const d = data!
  return (
    <div className="dashboard-page">
      <div className="dashboard-header">
        <div>
          <p className="dashboard-eyebrow">MY INVESTMENTS</p>
          <h1>Hello, {user!.name.split(' ')[0]}</h1>
          <p className="dashboard-description">{d.managerName ? `Your portfolio manager is ${d.managerName}.` : 'A portfolio manager has not been assigned to you yet.'}</p>
        </div>
        <div className="dashboard-date"><span>Today</span><strong>{date(new Date().toISOString())}</strong></div>
      </div>
      {d.portfolios.length === 0 && <Notice>You don't have a portfolio yet. Your manager or an administrator will open one for you.</Notice>}
      <div className="stats-grid">
        <StatCard title="Total portfolio value" value={moneyShort(d.totalValue)} sub={<span>{money(d.totalValue)}</span>} />
        <StatCard title="Invested capital" value={moneyShort(d.costBasis)} sub={<span>cost of current holdings</span>} />
        <StatCard title="Profit / loss (unrealized)" value={signedMoney(d.unrealizedPnl)} tone={toneOf(d.unrealizedPnl)} sub={<>{pct(d.unrealizedPnlPct, 2, true)}<span>since purchase</span></>} />
        <StatCard title="Cash balance" value={moneyShort(d.cash)} sub={<span>available to invest</span>} />
      </div>
      {d.alerts.length > 0 && (
        <Notice tone="warn">
          <strong>Your manager is reviewing {d.alerts.length} risk item{d.alerts.length > 1 ? 's' : ''}:</strong>
          <ul className="notes-list">{d.alerts.map((a) => <li key={a.id}>{a.portfolioName}: {a.message}</li>)}</ul>
          <small>These are checks against agreed limits, not predictions. They don't mean you have lost money.</small>
        </Notice>
      )}
      <Card title="Holdings" subtitle="Valued at current prices" actions={<Link className="text-button" to="/analytics">Performance</Link>}>
        <HoldingsTable holdings={d.holdings} />
      </Card>
      <div className="dashboard-bottom-grid">
        <Card title="Asset allocation"><AllocationChart slices={d.allocationByType} /></Card>
        <Card title="Where your money is">
          <ul className="activity-list kv">
            <li><strong>Invested in holdings</strong>{money(d.totalValue - d.cash)}</li>
            <li><strong>Cash</strong>{money(d.cash)}</li>
            <li><strong>Cost of holdings</strong>{money(d.costBasis)}</li>
          </ul>
        </Card>
      </div>
      <div className="dashboard-bottom-grid">
        <Card title="My portfolios">
          {d.portfolios.length === 0 ? <Empty>None yet.</Empty> : (
            <div className="portfolio-table">
              {d.portfolios.map((p) => (
                <Link className="portfolio-row" key={p.id} to={`/portfolios/${p.id}`}>
                  <div><strong>{p.name}</strong><span>{p.holdingsCount} holdings</span></div>
                  <span>{money(p.totalValue)}</span>
                  <strong className={toneOf(p.unrealizedPnlPct)}>{pct(p.unrealizedPnlPct, 2, true)}</strong>
                </Link>
              ))}
            </div>
          )}
        </Card>
        <Card title="My requests" actions={<Link className="text-button" to="/requests">View all / new</Link>}>
          {d.requests.length === 0 ? <Empty>No requests yet.</Empty> : (
            <div className="request-list">
              {d.requests.map((r) => (
                <div className="request-row" key={r.id}>
                  <div className="request-info"><strong>{r.type} {r.ticker ? `${r.quantity} × ${r.ticker}` : money(r.amount)}</strong><span>{r.portfolioName} · {date(r.createdAt)}{r.decisionReason ? ` · “${r.decisionReason}”` : ''}</span></div>
                  <div className="request-right"><Badge value={r.status} /></div>
                </div>
              ))}
            </div>
          )}
        </Card>
      </div>
      <Card title="Recent transactions">
        {d.recentTrades.length === 0 ? <Empty>No transactions yet.</Empty> : (
          <div className="client-table-wrapper"><table className="client-table">
            <thead><tr><th>Date</th><th>Type</th><th>Asset</th><th className="num">Qty</th><th className="num">Price</th><th className="num">Amount</th></tr></thead>
            <tbody>{d.recentTrades.map((t) => <tr key={t.id}><td>{date(t.date)}</td><td><Badge value={t.type} /></td><td>{t.ticker}</td><td className="num">{t.quantity}</td><td className="num">{money(t.price)}</td><td className="num">{money(t.amount)}</td></tr>)}</tbody>
          </table></div>
        )}
      </Card>
    </div>
  )
}
