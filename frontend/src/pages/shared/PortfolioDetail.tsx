import { useState } from 'react'
import { Link, useParams } from 'react-router-dom'
import { api, download, errorMessage } from '../../api/client'
import { useApi } from '../../api/useApi'
import type { PortfolioDetail, StatementData } from '../../api/types'
import { useAuth } from '../../auth/AuthContext'
import { AllocationChart } from '../../components/charts'
import {
  AnalyticsPanel, CashModal, HoldingsTable, RebalancePanel, RequestModal, RiskPanel, TradeModal, TransactionsPanel,
} from '../../components/portfolio'
import { Card, ErrorBox, Loading, Notes, Notice, PageHeader, StatCard, Tabs } from '../../components/ui'
import { money, moneyShort, pct, signedMoney, toneOf } from '../../utils/format'
import { statementPdf } from '../../utils/pdf'

type Tab = 'overview' | 'transactions' | 'analytics' | 'risk' | 'rebalance'

export default function PortfolioDetailPage() {
  const { id } = useParams()
  const pid = Number(id)
  const { user } = useAuth()
  const [version, setVersion] = useState(0)
  const { data, loading, error, reload } = useApi<PortfolioDetail>(`/api/portfolios/${pid}?v=${version}`)
  const [tab, setTab] = useState<Tab>('overview')
  const [modal, setModal] = useState<'trade' | 'cash' | 'request' | null>(null)
  const [msg, setMsg] = useState<{ tone: 'success' | 'error'; text: string } | null>(null)
  const canManage = user!.role === 'ADMIN' || (user!.role === 'MANAGER' && data?.summary.managerId === user!.id)
  const bump = () => { setVersion((v) => v + 1) }

  if (loading && !data) return <div className="feature-page"><Loading /></div>
  if (error) return <div className="feature-page"><ErrorBox message={error} onRetry={reload} /></div>
  if (!data) return null
  const s = data.summary

  const done = (text: string) => { setModal(null); setMsg({ tone: 'success', text }); bump() }
  const snapshot = async (force = false) => {
    setMsg(null)
    try {
      await api.post(`/api/portfolios/${pid}/snapshots${force ? '?force=true' : ''}`)
      setMsg({ tone: 'success', text: "Today's value was added to the performance history." }); bump()
    } catch (e) {
      const text = errorMessage(e)
      if (!force && text.includes('record anyway') && window.confirm(`${text}\n\nRecord the snapshot anyway?`)) return snapshot(true)
      setMsg({ tone: 'error', text })
    }
  }
  const pdf = async () => {
    try { const r = await api.get<StatementData>(`/api/reports/portfolios/${pid}/statement`); statementPdf(r.data) }
    catch (e) { setMsg({ tone: 'error', text: errorMessage(e) }) }
  }

  const tabs: { id: Tab; label: string }[] = [
    { id: 'overview', label: 'Overview & holdings' }, { id: 'transactions', label: 'Transactions' },
    { id: 'analytics', label: 'Performance & analytics' }, { id: 'risk', label: 'Risk' },
    ...(canManage ? [{ id: 'rebalance' as Tab, label: 'Rebalancing' }] : []),
  ]

  return (
    <div className="feature-page">
      <p className="crumbs"><Link to="/portfolios">Portfolios</Link> / {s.name}</p>
      <PageHeader eyebrow={`PORTFOLIO #${s.id}`} title={s.name}
        description={`Client: ${s.ownerName ?? '—'} · Manager: ${s.managerName ?? 'unassigned'}`}
        actions={<>
          {canManage && <button className="primary-button" onClick={() => setModal('trade')}>Buy / Sell</button>}
          {canManage && <button className="secondary-button" onClick={() => setModal('cash')}>Cash</button>}
          {canManage && <button className="secondary-button" onClick={() => snapshot()}>Record snapshot</button>}
          {user!.role === 'CLIENT' && <button className="primary-button" onClick={() => setModal('request')}>New request</button>}
          <button className="secondary-button" onClick={pdf}>Statement PDF</button>
        </>} />
      {msg && <Notice tone={msg.tone}>{msg.text}</Notice>}
      <Notes notes={data.dataNotes} tone="warn" />

      <div className="stats-grid">
        <StatCard title="Total value" value={moneyShort(s.totalValue)} sub={<span>{money(s.totalValue)}</span>} />
        <StatCard title="Invested (cost basis)" value={moneyShort(s.costBasis)} sub={<span>holdings {moneyShort(s.holdingsValue)}</span>} />
        <StatCard title="Unrealized P&L" value={signedMoney(s.unrealizedPnl)} tone={toneOf(s.unrealizedPnl)} sub={<>{pct(s.unrealizedPnlPct, 2, true)}<span>realized {signedMoney(data.realizedPnl)}</span></>} />
        <StatCard title="Available cash" value={moneyShort(s.cash)} sub={<span>{pct(s.totalValue ? (s.cash / s.totalValue) * 100 : null, 1)} of portfolio</span>} />
      </div>

      <Tabs tabs={tabs} active={tab} onChange={setTab} />

      {tab === 'overview' && (
        <div className="stack">
          <Card title="Holdings" subtitle="Valued live at current prices">
            <HoldingsTable holdings={data.holdings} />
          </Card>
          <div className="dashboard-bottom-grid">
            <Card title="Allocation" subtitle="By asset, including cash">
              <AllocationChart slices={data.allocationByAsset} />
            </Card>
            <Card title="Allocation by asset class">
              <AllocationChart slices={data.allocationByType} />
            </Card>
          </div>
          <Card title="Exports">
            <div className="toolbar">
              <button className="secondary-button" onClick={() => download(`/api/reports/portfolios/${pid}/holdings.csv`, 'holdings.csv')}>Holdings CSV</button>
              <button className="secondary-button" onClick={() => download(`/api/reports/portfolios/${pid}/transactions.csv`, 'transactions.csv')}>Transactions CSV</button>
              <button className="secondary-button" onClick={() => download(`/api/reports/portfolios/${pid}/performance.csv`, 'performance.csv')}>Performance CSV</button>
              <button className="secondary-button" onClick={() => download(`/api/reports/portfolios/${pid}/risk.csv`, 'risk.csv')}>Risk CSV</button>
            </div>
          </Card>
        </div>
      )}
      {tab === 'transactions' && <TransactionsPanel portfolioId={pid} version={version} />}
      {tab === 'analytics' && <AnalyticsPanel portfolioId={pid} version={version} />}
      {tab === 'risk' && <RiskPanel portfolioId={pid} canManage={canManage} version={version} onChange={bump} />}
      {tab === 'rebalance' && canManage && <RebalancePanel portfolioId={pid} version={version} onExecuted={bump} />}

      {modal === 'trade' && <TradeModal portfolioId={pid} cash={s.cash} holdings={data.holdings} onClose={() => setModal(null)} onDone={() => done('Trade executed.')} />}
      {modal === 'cash' && <CashModal portfolioId={pid} cash={s.cash} onClose={() => setModal(null)} onDone={() => done('Cash updated.')} />}
      {modal === 'request' && <RequestModal portfolioId={pid} holdings={data.holdings} onClose={() => setModal(null)} onDone={() => done('Request sent to your manager.')} />}
    </div>
  )
}
