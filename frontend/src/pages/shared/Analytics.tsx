import { useState } from 'react'
import { Link } from 'react-router-dom'
import { useApi } from '../../api/useApi'
import type { AssetAnalytics, CategoryView, Page, PortfolioSummary, Rankings } from '../../api/types'
import { useAuth } from '../../auth/AuthContext'
import { AnalyticsPanel, RangePicker } from '../../components/portfolio'
import { Badge, Card, DataTable, ErrorBox, Loading, Notes, PageHeader, StatCard, Tabs } from '../../components/ui'
import { money, pct, signedMoney, toneOf } from '../../utils/format'

type View = 'rankings' | 'assets' | 'portfolio'

export default function Analytics() {
  const { user } = useAuth()
  const isClient = user!.role === 'CLIENT'
  const [view, setView] = useState<View>(isClient ? 'portfolio' : 'rankings')
  const [range, setRange] = useState('ALL')
  const [from, setFrom] = useState<string | null>(null)
  const [assetType, setAssetType] = useState('')
  const portfolios = useApi<Page<PortfolioSummary>>('/api/portfolios?size=200')
  const categories = useApi<CategoryView[]>('/api/categories')
  const [pid, setPid] = useState<number | ''>('')
  const params = new URLSearchParams()
  if (from) params.set('from', from)
  if (assetType) params.set('assetType', assetType)
  const qs = params.toString() ? `?${params}` : ''
  const selected = pid || portfolios.data?.items[0]?.id

  return (
    <div className="feature-page">
      <PageHeader eyebrow="ANALYTICS" title={isClient ? 'Performance' : 'Performance & Asset Analytics'}
        description="Rankings use only recorded data. Percentage return and rupee contribution are shown separately because they rank differently." />
      <div className="toolbar">
        <Tabs<View> active={view} onChange={setView} tabs={[
          ...(!isClient ? [{ id: 'rankings' as View, label: 'Portfolio rankings' }] : []),
          { id: 'assets', label: 'Asset performance' }, { id: 'portfolio', label: 'Single portfolio' },
        ]} />
      </div>
      <div className="toolbar">
        {view !== 'portfolio' && <RangePicker value={range} onChange={(id, f) => { setRange(id); setFrom(f) }} />}
        {view !== 'portfolio' && (
          <select value={assetType} onChange={(e) => setAssetType(e.target.value)} aria-label="Asset class filter">
            <option value="">All asset classes</option>
            {categories.data?.map((c) => <option key={c.name} value={c.name}>{c.name}</option>)}
          </select>
        )}
        {view === 'portfolio' && (
          <select value={selected ?? ''} onChange={(e) => setPid(Number(e.target.value))} aria-label="Portfolio">
            {portfolios.data?.items.map((p) => <option key={p.id} value={p.id}>{p.name}{p.ownerName && !isClient ? ` · ${p.ownerName}` : ''}</option>)}
          </select>
        )}
      </div>
      {view === 'rankings' && <RankingsView qs={qs} />}
      {view === 'assets' && <AssetsView qs={qs} />}
      {view === 'portfolio' && (selected ? <AnalyticsPanel portfolioId={selected} /> : <Loading />)}
    </div>
  )
}

function RankingsView({ qs }: { qs: string }) {
  const { data, loading, error, reload } = useApi<Rankings>(`/api/analytics/rankings${qs}`)
  if (loading && !data) return <Loading />
  if (error) return <ErrorBox message={error} onRetry={reload} />
  if (!data) return null
  return (
    <div className="stack">
      <div className="stats-grid">
        <StatCard title="Best portfolio (period return)" icon="▲" value={data.bestByReturn ? data.bestByReturn.portfolioName : '—'} tone="positive"
          sub={data.bestByReturn ? <>{pct(data.bestByReturn.periodReturnPct, 2, true)}<span>{data.bestByReturn.ownerName}</span></> : <span>not enough history</span>} />
        <StatCard title="Weakest portfolio" icon="▼" value={data.worstByReturn ? data.worstByReturn.portfolioName : '—'} tone={toneOf(data.worstByReturn?.periodReturnPct)}
          sub={data.worstByReturn ? <>{pct(data.worstByReturn.periodReturnPct, 2, true)}</> : <span>not enough history</span>} />
        <StatCard title={`Best risk-adjusted (${data.riskAdjustedMetric})`} icon="◎" value={data.bestRiskAdjusted ? data.bestRiskAdjusted.portfolioName : '—'}
          sub={data.bestRiskAdjusted ? <span>{(data.bestRiskAdjusted.sharpeRatio ?? data.bestRiskAdjusted.returnPerVolatility)?.toFixed(2)}</span> : <span>needs 3+ returns</span>} />
        <StatCard title="Most concentrated" icon="◔" value={data.mostConcentrated ? data.mostConcentrated.portfolioName : '—'}
          sub={data.mostConcentrated ? <span>HHI {data.mostConcentrated.hhi?.toFixed(3)}</span> : <span>—</span>} />
      </div>
      <Notes notes={data.notes} />
      <Card title="Portfolio ranking" subtitle={data.from ? `From ${data.from}` : 'All recorded history'}>
        <DataTable rows={data.rows} rowKey={(r) => r.portfolioId} initialSort={{ key: 'ret', dir: 'desc' }} columns={[
          { key: 'n', header: 'Portfolio', render: (r) => <Link to={`/portfolios/${r.portfolioId}`}><strong>{r.portfolioName}</strong></Link>, sortValue: (r) => r.portfolioName },
          { key: 'o', header: 'Client', render: (r) => r.ownerName ?? '—' },
          { key: 'v', header: 'Value', align: 'right', render: (r) => money(r.totalValue), sortValue: (r) => r.totalValue },
          { key: 'ret', header: 'Period return', align: 'right', render: (r) => <span className={toneOf(r.periodReturnPct)}>{pct(r.periodReturnPct, 2, true)}</span>, sortValue: (r) => r.periodReturnPct },
          { key: 'pnl', header: 'Unrealized ₹', align: 'right', render: (r) => <span className={toneOf(r.unrealizedPnl)}>{signedMoney(r.unrealizedPnl)}</span>, sortValue: (r) => r.unrealizedPnl },
          { key: 'vol', header: 'Volatility', align: 'right', render: (r) => pct(r.annualizedVolatilityPct), sortValue: (r) => r.annualizedVolatilityPct },
          { key: 'sh', header: 'Sharpe', align: 'right', render: (r) => r.sharpeRatio?.toFixed(2) ?? '—', sortValue: (r) => r.sharpeRatio },
          { key: 'dd', header: 'Max DD', align: 'right', render: (r) => r.maxDrawdownPct === null ? '—' : `-${r.maxDrawdownPct.toFixed(2)}%`, sortValue: (r) => r.maxDrawdownPct },
          { key: 'h', header: 'HHI', align: 'right', render: (r) => r.hhi?.toFixed(3) ?? '—', sortValue: (r) => r.hhi },
          { key: 'obs', header: 'Snapshots', align: 'right', render: (r) => r.observations, sortValue: (r) => r.observations },
          { key: 'a', header: 'Alerts', align: 'right', render: (r) => r.openAlerts || '0', sortValue: (r) => r.openAlerts },
        ]} />
      </Card>
      <Card title="Limit breaches" subtitle="Open risk alerts">
        <DataTable rows={data.breaches} rowKey={(a) => a.id} empty="No portfolio is breaching its limits." columns={[
          { key: 'p', header: 'Portfolio', render: (a) => <Link to={`/portfolios/${a.portfolioId}`}>{a.portfolioName}</Link> },
          { key: 'm', header: 'Metric', render: (a) => a.metricLabel },
          { key: 's', header: 'Severity', render: (a) => <Badge value={a.severity} /> },
          { key: 'msg', header: 'Detail', render: (a) => <span className="wrap">{a.message}</span> },
        ]} />
      </Card>
    </div>
  )
}

function AssetsView({ qs }: { qs: string }) {
  const { data, loading, error, reload } = useApi<AssetAnalytics>(`/api/analytics/assets${qs}`)
  if (loading && !data) return <Loading />
  if (error) return <ErrorBox message={error} onRetry={reload} />
  if (!data) return null
  return (
    <div className="stack">
      <div className="stats-grid">
        <StatCard title="Best asset (period)" icon="▲" tone="positive" value={data.bestByReturn?.ticker ?? '—'} sub={data.bestByReturn ? <>{pct(data.bestByReturn.returnPct, 2, true)}<span>{data.bestByReturn.from} → {data.bestByReturn.to}</span></> : <span>no price history</span>} />
        <StatCard title="Worst asset (period)" icon="▼" tone={toneOf(data.worstByReturn?.returnPct)} value={data.worstByReturn?.ticker ?? '—'} sub={data.worstByReturn ? <>{pct(data.worstByReturn.returnPct, 2, true)}</> : <span>no price history</span>} />
        <StatCard title="Highest volatility" icon="σ" value={data.highestVolatility?.ticker ?? '—'} sub={data.highestVolatility ? <span>{pct(data.highestVolatility.annualizedVolatilityPct)} annualised</span> : <span>needs more prices</span>} />
        <StatCard title="Largest exposure" icon="◔" value={data.largestExposure?.ticker ?? '—'} sub={data.largestExposure ? <span>{money(data.largestExposure.exposureValue)} · {pct(data.largestExposure.exposureWeightPct, 1)} of holdings</span> : <span>—</span>} />
      </div>
      <Notes notes={data.notes} />
      <Card title="Assets" subtitle="Period return from imported closing prices. Exposure = value held across the portfolios you can see.">
        <DataTable rows={data.rows} rowKey={(r) => r.assetId} search={(r) => `${r.ticker} ${r.assetName} ${r.assetType}`} initialSort={{ key: 'ret', dir: 'desc' }} columns={[
          { key: 't', header: 'Asset', render: (r) => <><strong>{r.ticker}</strong><br /><span className="muted small">{r.assetName}</span></>, sortValue: (r) => r.ticker },
          { key: 'ty', header: 'Type', render: (r) => r.assetType },
          { key: 'px', header: 'Current price', align: 'right', render: (r) => money(r.currentPrice), sortValue: (r) => r.currentPrice },
          { key: 'ret', header: 'Period return', align: 'right', render: (r) => <span className={toneOf(r.returnPct)}>{pct(r.returnPct, 2, true)}</span>, sortValue: (r) => r.returnPct },
          { key: 'vol', header: 'Volatility', align: 'right', render: (r) => pct(r.annualizedVolatilityPct), sortValue: (r) => r.annualizedVolatilityPct },
          { key: 'dd', header: 'Max DD', align: 'right', render: (r) => r.maxDrawdownPct === null ? '—' : `-${r.maxDrawdownPct.toFixed(2)}%`, sortValue: (r) => r.maxDrawdownPct },
          { key: 'obs', header: 'Prices', align: 'right', render: (r) => r.observations, sortValue: (r) => r.observations },
          { key: 'exp', header: 'Exposure', align: 'right', render: (r) => money(r.exposureValue), sortValue: (r) => r.exposureValue },
          { key: 'w', header: 'Exposure %', align: 'right', render: (r) => pct(r.exposureWeightPct, 1), sortValue: (r) => r.exposureWeightPct },
          { key: 'st', header: 'Status', render: (r) => <span className="muted small">{r.status}</span> },
        ]} />
      </Card>
    </div>
  )
}
