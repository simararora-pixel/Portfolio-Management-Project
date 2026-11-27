import { useMemo, useState, type FormEvent } from 'react'
import { api, errorMessage, fieldErrors } from '../api/client'
import { useApi } from '../api/useApi'
import type {
  AssessmentView, AssetView, CashMovementView, HoldingView, LimitView, Page, PortfolioAnalytics, ProposalView,
  RiskEvaluation, Severity, TargetView, TradeView,
} from '../api/types'
import { date, dateTime, isoDaysAgo, money, number, pct, signedMoney, toneOf } from '../utils/format'
import { AllocationChart, ContributionBars, ValueChart } from './charts'
import { Badge, Card, DataTable, Empty, ErrorBox, Field, Loading, Modal, Notes, Notice, StatCard, type Column } from './ui'

// ================================================================= holdings

export function HoldingsTable({ holdings }: { holdings: HoldingView[] }) {
  const cols: Column<HoldingView>[] = [
    { key: 'ticker', header: 'Asset', render: (h) => <><strong>{h.ticker}</strong><br /><span className="muted small">{h.assetName}</span></>, sortValue: (h) => h.ticker },
    { key: 'type', header: 'Type', render: (h) => h.assetType, sortValue: (h) => h.assetType },
    { key: 'qty', header: 'Qty', align: 'right', render: (h) => number(h.quantity), sortValue: (h) => h.quantity },
    { key: 'avg', header: 'Avg cost', align: 'right', render: (h) => money(h.averagePrice), sortValue: (h) => h.averagePrice },
    { key: 'px', header: 'Price', align: 'right', render: (h) => money(h.currentPrice), sortValue: (h) => h.currentPrice },
    { key: 'mv', header: 'Market value', align: 'right', render: (h) => money(h.marketValue), sortValue: (h) => h.marketValue },
    { key: 'pnl', header: 'Unrealized P&L', align: 'right', render: (h) => <span className={toneOf(h.unrealizedPnl)}>{signedMoney(h.unrealizedPnl)}</span>, sortValue: (h) => h.unrealizedPnl },
    { key: 'ret', header: 'Return', align: 'right', render: (h) => <span className={toneOf(h.returnPct)}>{pct(h.returnPct, 2, true)}</span>, sortValue: (h) => h.returnPct },
    { key: 'w', header: 'Weight', align: 'right', render: (h) => pct(h.weightPct, 1), sortValue: (h) => h.weightPct },
  ]
  return <DataTable rows={holdings} columns={cols} rowKey={(h) => h.holdingId} search={(h) => `${h.ticker} ${h.assetName} ${h.assetType}`}
    initialSort={{ key: 'mv', dir: 'desc' }} empty="No holdings yet." />
}

// ================================================================= transactions

export function TransactionsPanel({ portfolioId, version }: { portfolioId: number; version: number }) {
  const [page, setPage] = useState(0)
  const trades = useApi<Page<TradeView>>(`/api/portfolios/${portfolioId}/transactions?page=${page}&size=15&v=${version}`)
  const cash = useApi<CashMovementView[]>(`/api/portfolios/${portfolioId}/cash-movements?v=${version}`)
  return (
    <div className="stack">
      <Card title="Trades" subtitle="Simulated buy and sell orders, newest first">
        {trades.loading ? <Loading /> : trades.error ? <ErrorBox message={trades.error} onRetry={trades.reload} /> : (
          <>
            <div className="client-table-wrapper">
              <table className="client-table">
                <thead><tr><th>Date</th><th>Type</th><th>Asset</th><th className="num">Qty</th><th className="num">Price</th><th className="num">Amount</th><th className="num">Realized P&L</th><th>By</th><th>Note</th></tr></thead>
                <tbody>
                  {trades.data!.items.length === 0 ? <tr><td colSpan={9} className="muted center">No trades recorded.</td></tr> :
                    trades.data!.items.map((t) => (
                      <tr key={t.id}>
                        <td>{dateTime(t.date)}</td><td><Badge value={t.type} /></td><td><strong>{t.ticker}</strong></td>
                        <td className="num">{number(t.quantity)}</td><td className="num">{money(t.price)}</td><td className="num">{money(t.amount)}</td>
                        <td className={`num ${toneOf(t.realizedPnl)}`}>{signedMoney(t.realizedPnl)}</td><td>{t.executedBy ?? '—'}</td><td className="muted">{t.note ?? ''}</td>
                      </tr>
                    ))}
                </tbody>
              </table>
            </div>
            {trades.data!.totalPages > 1 && (
              <div className="pager">
                <button className="text-button" disabled={page === 0} onClick={() => setPage(page - 1)}>← Prev</button>
                <span className="muted">Page {page + 1} of {trades.data!.totalPages}</span>
                <button className="text-button" disabled={page >= trades.data!.totalPages - 1} onClick={() => setPage(page + 1)}>Next →</button>
              </div>
            )}
          </>
        )}
      </Card>
      <Card title="Cash movements" subtitle="Deposits and withdrawals">
        {cash.loading ? <Loading /> : cash.error ? <ErrorBox message={cash.error} /> : (
          <DataTable rows={cash.data!} rowKey={(c) => c.id} empty="No deposits or withdrawals recorded."
            columns={[
              { key: 'd', header: 'Date', render: (c) => dateTime(c.createdAt) },
              { key: 't', header: 'Type', render: (c) => <Badge value={c.type} /> },
              { key: 'a', header: 'Amount', align: 'right', render: (c) => money(c.amount) },
              { key: 'n', header: 'Note', render: (c) => c.note ?? '' },
            ]} />
        )}
      </Card>
    </div>
  )
}

// ================================================================= forms

function useAssets() {
  return useApi<AssetView[]>('/api/assets')
}

export function TradeModal({ portfolioId, cash, holdings, onClose, onDone }: {
  portfolioId: number; cash: number; holdings: HoldingView[]; onClose: () => void; onDone: () => void
}) {
  const assets = useAssets()
  const [type, setType] = useState<'BUY' | 'SELL'>('BUY')
  const [assetId, setAssetId] = useState<number | ''>('')
  const [qty, setQty] = useState('')
  const [note, setNote] = useState('')
  const [err, setErr] = useState<string | null>(null)
  const [fe, setFe] = useState<Record<string, string>>({})
  const [busy, setBusy] = useState(false)
  const asset = assets.data?.find((a) => a.id === assetId)
  const held = holdings.find((h) => h.assetId === assetId)?.quantity ?? 0
  const q = Number(qty)
  const estimate = asset && q > 0 ? asset.currentPrice * q : null
  const problem = !asset || !(q > 0) || !Number.isInteger(q) ? null
    : type === 'BUY' && estimate! > cash ? `Needs ${money(estimate)} but only ${money(cash)} cash is available.`
    : type === 'SELL' && q > held ? `The portfolio holds only ${held} ${asset.ticker}.` : null

  const submit = async (e: FormEvent) => {
    e.preventDefault()
    setBusy(true); setErr(null); setFe({})
    try {
      await api.post(`/api/portfolios/${portfolioId}/trades`, { type, assetId, quantity: q, note: note || null })
      onDone()
    } catch (ex) {
      setErr(errorMessage(ex)); setFe(fieldErrors(ex))
    } finally { setBusy(false) }
  }

  return (
    <Modal title="Record simulated trade" onClose={onClose}>
      <form className="form-grid" onSubmit={submit}>
        <Field label="Order type">
          <select value={type} onChange={(e) => setType(e.target.value as 'BUY' | 'SELL')}>
            <option value="BUY">Buy</option><option value="SELL">Sell</option>
          </select>
        </Field>
        <Field label="Asset" error={fe.assetId}>
          <select value={assetId} onChange={(e) => setAssetId(e.target.value ? Number(e.target.value) : '')} required>
            <option value="">Select an asset…</option>
            {(type === 'SELL' ? assets.data?.filter((a) => holdings.some((h) => h.assetId === a.id)) : assets.data)?.map((a) => (
              <option key={a.id} value={a.id}>{a.ticker} · {a.name} · {money(a.currentPrice)}</option>
            ))}
          </select>
        </Field>
        <Field label="Quantity" error={fe.quantity} hint={type === 'SELL' && asset ? `Held: ${held}` : undefined}>
          <input type="number" min={1} step={1} value={qty} onChange={(e) => setQty(e.target.value)} required />
        </Field>
        <Field label="Note (optional)" error={fe.note}>
          <input value={note} maxLength={255} onChange={(e) => setNote(e.target.value)} />
        </Field>
        <div className="form-summary span-2">
          <span>Executes at the server's current price{asset ? ` (${money(asset.currentPrice)})` : ''}.</span>
          <strong>{estimate !== null ? `Estimated ${type === 'BUY' ? 'cost' : 'proceeds'}: ${money(estimate)}` : ''}</strong>
          <span className="muted">Available cash: {money(cash)}</span>
        </div>
        {problem && <div className="span-2"><Notice tone="warn">{problem}</Notice></div>}
        {err && <div className="span-2"><Notice tone="error">{err}</Notice></div>}
        <div className="form-actions span-2">
          <button type="button" className="secondary-button" onClick={onClose}>Cancel</button>
          <button type="submit" className="primary-button" disabled={busy || !!problem || !asset || !(q > 0)}>{busy ? 'Executing…' : `Execute ${type}`}</button>
        </div>
      </form>
    </Modal>
  )
}

export function CashModal({ portfolioId, cash, onClose, onDone }: { portfolioId: number; cash: number; onClose: () => void; onDone: () => void }) {
  const [type, setType] = useState<'DEPOSIT' | 'WITHDRAW'>('DEPOSIT')
  const [amount, setAmount] = useState('')
  const [note, setNote] = useState('')
  const [err, setErr] = useState<string | null>(null)
  const [busy, setBusy] = useState(false)
  const a = Number(amount)
  const problem = type === 'WITHDRAW' && a > cash ? `Only ${money(cash)} is available.` : null
  const submit = async (e: FormEvent) => {
    e.preventDefault(); setBusy(true); setErr(null)
    try { await api.post(`/api/portfolios/${portfolioId}/cash`, { type, amount: a, note: note || null }); onDone() }
    catch (ex) { setErr(errorMessage(ex)) } finally { setBusy(false) }
  }
  return (
    <Modal title="Deposit or withdraw cash" onClose={onClose}>
      <form className="form-grid" onSubmit={submit}>
        <Field label="Type"><select value={type} onChange={(e) => setType(e.target.value as 'DEPOSIT' | 'WITHDRAW')}><option value="DEPOSIT">Deposit</option><option value="WITHDRAW">Withdraw</option></select></Field>
        <Field label="Amount (₹)"><input type="number" min={0.01} step={0.01} value={amount} onChange={(e) => setAmount(e.target.value)} required /></Field>
        <Field label="Note (optional)"><input value={note} maxLength={255} onChange={(e) => setNote(e.target.value)} /></Field>
        <div className="form-summary"><span className="muted">Current cash: {money(cash)}</span></div>
        {problem && <div className="span-2"><Notice tone="warn">{problem}</Notice></div>}
        {err && <div className="span-2"><Notice tone="error">{err}</Notice></div>}
        <div className="form-actions span-2">
          <button type="button" className="secondary-button" onClick={onClose}>Cancel</button>
          <button className="primary-button" disabled={busy || !(a > 0) || !!problem}>{busy ? 'Saving…' : 'Confirm'}</button>
        </div>
      </form>
    </Modal>
  )
}

export function RequestModal({ portfolioId, holdings, onClose, onDone }: { portfolioId: number; holdings: HoldingView[]; onClose: () => void; onDone: () => void }) {
  const assets = useAssets()
  const [type, setType] = useState<'BUY' | 'SELL' | 'DEPOSIT' | 'WITHDRAW'>('BUY')
  const [assetId, setAssetId] = useState<number | ''>('')
  const [qty, setQty] = useState('')
  const [amount, setAmount] = useState('')
  const [note, setNote] = useState('')
  const [err, setErr] = useState<string | null>(null)
  const [busy, setBusy] = useState(false)
  const isTrade = type === 'BUY' || type === 'SELL'
  const asset = assets.data?.find((a) => a.id === assetId)
  const submit = async (e: FormEvent) => {
    e.preventDefault(); setBusy(true); setErr(null)
    try {
      await api.post('/api/requests', {
        portfolioId, type, note: note || null,
        ...(isTrade ? { assetId, quantity: Number(qty) } : { amount: Number(amount) }),
      })
      onDone()
    } catch (ex) { setErr(errorMessage(ex)) } finally { setBusy(false) }
  }
  return (
    <Modal title="New investment request" onClose={onClose}>
      <p className="muted">Your portfolio manager reviews every request. Nothing is executed until they approve it.</p>
      <form className="form-grid" onSubmit={submit}>
        <Field label="Request type">
          <select value={type} onChange={(e) => setType(e.target.value as typeof type)}>
            <option value="BUY">Buy an asset</option><option value="SELL">Sell an asset</option>
            <option value="DEPOSIT">Add cash</option><option value="WITHDRAW">Withdraw cash</option>
          </select>
        </Field>
        {isTrade ? (
          <>
            <Field label="Asset">
              <select value={assetId} onChange={(e) => setAssetId(e.target.value ? Number(e.target.value) : '')} required>
                <option value="">Select…</option>
                {(type === 'SELL' ? assets.data?.filter((a) => holdings.some((h) => h.assetId === a.id)) : assets.data)?.map((a) => (
                  <option key={a.id} value={a.id}>{a.ticker} · {a.name}</option>
                ))}
              </select>
            </Field>
            <Field label="Quantity" hint={asset && Number(qty) > 0 ? `≈ ${money(asset.currentPrice * Number(qty))} at today's price` : undefined}>
              <input type="number" min={1} step={1} value={qty} onChange={(e) => setQty(e.target.value)} required />
            </Field>
          </>
        ) : (
          <Field label="Amount (₹)"><input type="number" min={1} step={0.01} value={amount} onChange={(e) => setAmount(e.target.value)} required /></Field>
        )}
        <Field label="Message to your manager (optional)"><input value={note} maxLength={1000} onChange={(e) => setNote(e.target.value)} /></Field>
        {err && <div className="span-2"><Notice tone="error">{err}</Notice></div>}
        <div className="form-actions span-2">
          <button type="button" className="secondary-button" onClick={onClose}>Cancel</button>
          <button className="primary-button" disabled={busy}>{busy ? 'Submitting…' : 'Submit request'}</button>
        </div>
      </form>
    </Modal>
  )
}

// ================================================================= analytics

const RANGES: { id: string; label: string; days: number | null }[] = [
  { id: '1M', label: '1M', days: 31 }, { id: '3M', label: '3M', days: 92 }, { id: '6M', label: '6M', days: 183 },
  { id: '1Y', label: '1Y', days: 366 }, { id: 'ALL', label: 'All', days: null },
]

export function RangePicker({ value, onChange }: { value: string; onChange: (id: string, from: string | null) => void }) {
  return (
    <div className="segmented" role="group" aria-label="Period">
      {RANGES.map((r) => (
        <button key={r.id} className={value === r.id ? 'active' : ''} onClick={() => onChange(r.id, r.days ? isoDaysAgo(r.days) : null)}>{r.label}</button>
      ))}
    </div>
  )
}

const statVal = (v: number | null | undefined, f: (x: number) => string) => (v === null || v === undefined ? <span className="muted no-data">Not enough data</span> : f(v))

export function AnalyticsPanel({ portfolioId, version = 0 }: { portfolioId: number; version?: number }) {
  const [range, setRange] = useState('ALL')
  const [from, setFrom] = useState<string | null>(null)
  const q = from ? `?from=${from}` : ''
  const { data, loading, error, reload } = useApi<PortfolioAnalytics>(`/api/analytics/portfolios/${portfolioId}${q}${q ? '&' : '?'}v=${version}`)
  if (loading && !data) return <Loading />
  if (error) return <ErrorBox message={error} onRetry={reload} />
  if (!data) return null
  const s = data.series
  return (
    <div className="stack">
      <div className="toolbar">
        <RangePicker value={range} onChange={(id, f) => { setRange(id); setFrom(f) }} />
        <span className="muted small">
          {s.from ? `Period ${date(s.from)} – ${date(s.to)} · ${s.observations} snapshots · ${s.returnsCount} ${s.frequency ?? ''} returns` : 'No snapshots in this period'}
        </span>
      </div>
      <div className="stats-grid">
        <StatCard title="Period return" icon="%" value={statVal(s.periodReturnPct, (v) => pct(v, 2, true))} tone={toneOf(s.periodReturnPct)}
          sub={s.benchmarkReturnPct !== null ? <>{s.benchmarkName}: {pct(s.benchmarkReturnPct, 2, true)}<span>excess {pct(s.excessReturnPct, 2, true)}</span></> : <span>{s.cashFlowAdjusted ? 'cash-flow adjusted' : 'time-weighted'}</span>} />
        <StatCard title="Volatility (annualised)" icon="σ" value={statVal(s.annualizedVolatilityPct, (v) => pct(v))}
          sub={<span>{s.periodVolatilityPct !== null ? `${pct(s.periodVolatilityPct)} per ${s.frequency === 'daily' ? 'day' : s.frequency?.replace('ly', '')}` : 'sample std. dev.'}</span>} />
        <StatCard title="Max drawdown" icon="↘" value={statVal(s.maxDrawdownPct, (v) => `-${v.toFixed(2)}%`)} tone={s.maxDrawdownPct ? 'negative' : ''} sub={<span>largest peak-to-trough fall</span>} />
        <StatCard title={`Historical VaR (${s.varConfidence ? Math.round(s.varConfidence * 100) : 95}%)`} icon="!"
          value={statVal(s.varPct, (v) => pct(v))} sub={<span>{s.varAmount !== null ? `≈ ${money(s.varAmount)} over ${s.varHorizonPeriods} period(s)` : 'needs more history'}</span>} />
      </div>
      <div className="stats-grid">
        <StatCard title="Sharpe ratio" icon="S" value={statVal(s.sharpeRatio, (v) => v.toFixed(2))} sub={<span>{s.riskFreeRatePct !== null ? `risk-free ${pct(s.riskFreeRatePct)}` : 'risk-free rate not set'}</span>} />
        <StatCard title="Beta" icon="β" value={statVal(s.beta, (v) => v.toFixed(2))} sub={<span>vs {s.benchmarkName ?? 'benchmark'}</span>} />
        <StatCard title="Concentration (HHI)" icon="◔" value={data.hhi !== null ? data.hhi.toFixed(3) : '—'} sub={<span>≈ {data.effectiveHoldings?.toFixed(1) ?? '—'} equally-weighted holdings</span>} />
        <StatCard title="Largest position" icon="▮" value={pct(data.largestPositionPct, 1)} sub={<span>of total value incl. cash</span>} />
      </div>
      <Notes notes={[...s.notes, ...data.notes]} />
      <div className="dashboard-main-grid">
        <Card title="Value history" subtitle="Recorded portfolio value snapshots"><ValueChart points={data.values} /></Card>
        <Card title="Allocation by asset class"><AllocationChart slices={data.allocationByType} /></Card>
      </div>
      <Card title="Contribution since purchase" subtitle="Return % and rupee contribution are different rankings: a small position can have the best % but add little money.">
        <div className="two-col">
          <div className="highlight-list">
            <div><span>Best % return</span><strong>{data.bestByReturn ? `${data.bestByReturn.ticker} ${pct(data.bestByReturn.returnPct, 2, true)}` : '—'}</strong></div>
            <div><span>Worst % return</span><strong>{data.worstByReturn ? `${data.worstByReturn.ticker} ${pct(data.worstByReturn.returnPct, 2, true)}` : '—'}</strong></div>
            <div><span>Largest ₹ contributor</span><strong className="positive">{data.topContributor ? `${data.topContributor.ticker} ${signedMoney(data.topContributor.pnl)}` : '—'}</strong></div>
            <div><span>Largest ₹ detractor</span><strong className={toneOf(data.topDetractor?.pnl)}>{data.topDetractor ? `${data.topDetractor.ticker} ${signedMoney(data.topDetractor.pnl)}` : <span className="muted">none (all in profit)</span>}</strong></div>
          </div>
          <ContributionBars labels={data.sincePurchase.map((c) => c.ticker)} values={data.sincePurchase.map((c) => c.pnl ?? 0)} />
        </div>
        <DataTable rows={data.sincePurchase} rowKey={(c) => c.assetId} initialSort={{ key: 'pnl', dir: 'desc' }} columns={[
          { key: 't', header: 'Asset', render: (c) => <strong>{c.ticker}</strong>, sortValue: (c) => c.ticker },
          { key: 'w', header: 'Weight', align: 'right', render: (c) => pct(c.weightPct, 1), sortValue: (c) => c.weightPct },
          { key: 'r', header: 'Return %', align: 'right', render: (c) => <span className={toneOf(c.returnPct)}>{pct(c.returnPct, 2, true)}</span>, sortValue: (c) => c.returnPct },
          { key: 'pnl', header: 'P&L (₹)', align: 'right', render: (c) => <span className={toneOf(c.pnl)}>{signedMoney(c.pnl)}</span>, sortValue: (c) => c.pnl },
          { key: 'c', header: 'Contribution (pp)', align: 'right', render: (c) => c.contributionPctPoints?.toFixed(2) ?? '—', sortValue: (c) => c.contributionPctPoints },
          { key: 's', header: 'Share of total P&L', align: 'right', render: (c) => pct(c.shareOfTotalPnlPct, 1), sortValue: (c) => c.shareOfTotalPnlPct },
        ]} />
      </Card>
      {data.periodContribution && (
        <Card title="Contribution in selected period" subtitle={data.periodContributionBasis ?? undefined}>
          <DataTable rows={data.periodContribution} rowKey={(c) => c.assetId} columns={[
            { key: 't', header: 'Asset', render: (c) => <strong>{c.ticker}</strong> },
            { key: 'w', header: 'Start weight', align: 'right', render: (c) => pct(c.weightPct, 1) },
            { key: 'r', header: 'Return', align: 'right', render: (c) => <span className={toneOf(c.returnPct)}>{pct(c.returnPct, 2, true)}</span> },
            { key: 'p', header: 'P&L (₹)', align: 'right', render: (c) => <span className={toneOf(c.pnl)}>{signedMoney(c.pnl)}</span> },
            { key: 'c', header: 'Contribution (pp)', align: 'right', render: (c) => c.contributionPctPoints?.toFixed(2) ?? '—' },
          ]} />
        </Card>
      )}
    </div>
  )
}

// ================================================================= risk

const METRIC_HINT: Record<string, string> = {
  MAX_HHI: '0 – 1', MIN_CASH_PCT: '% minimum',
}

export function RiskPanel({ portfolioId, canManage, version = 0, onChange }: { portfolioId: number; canManage: boolean; version?: number; onChange?: () => void }) {
  const ev = useApi<RiskEvaluation>(`/api/risk/portfolios/${portfolioId}?v=${version}`)
  const limits = useApi<LimitView[]>(`/api/risk/limits?portfolioId=${portfolioId}&v=${version}`)
  const hist = useApi<AssessmentView[]>(`/api/portfolios/${portfolioId}/risk-assessments?v=${version}`)
  const [editing, setEditing] = useState<string | null>(null)
  const [msg, setMsg] = useState<{ tone: 'success' | 'error'; text: string } | null>(null)

  const run = async (url: string, ok: string) => {
    setMsg(null)
    try { await api.post(url); setMsg({ tone: 'success', text: ok }); ev.reload(); hist.reload(); onChange?.() }
    catch (e) { setMsg({ tone: 'error', text: errorMessage(e) }) }
  }

  if (ev.loading && !ev.data) return <Loading />
  if (ev.error) return <ErrorBox message={ev.error} onRetry={ev.reload} />
  const e = ev.data!
  const overrides = limits.data?.filter((l) => l.portfolioId === portfolioId) ?? []

  return (
    <div className="stack">
      <div className="stats-grid three">
        <StatCard title="Risk score" icon="⚠" value={e.riskScore ?? '—'} sub={<Badge value={e.riskLevel} />} />
        <StatCard title="Limits breached" icon="!" value={e.checks.filter((c) => c.status === 'BREACH').length} tone={e.checks.some((c) => c.status === 'BREACH') ? 'negative' : 'positive'} sub={<span>of {e.checks.filter((c) => c.threshold !== null).length} configured</span>} />
        <StatCard title="Last recorded assessment" icon="✓" value={hist.data?.[0] ? `${hist.data[0].riskScore} · ${hist.data[0].riskLevel}` : '—'} sub={<span>{hist.data?.[0] ? date(hist.data[0].assessmentDate) : 'none yet'}</span>} />
      </div>
      {canManage && (
        <div className="toolbar">
          <button className="secondary-button" onClick={() => run(`/api/risk/portfolios/${portfolioId}/evaluate`, 'Re-evaluated. Alerts were opened or resolved where needed.')}>Re-evaluate & sync alerts</button>
          <button className="primary-button" onClick={() => run(`/api/portfolios/${portfolioId}/risk-assessments`, 'Risk assessment recorded.')}>Record risk assessment</button>
        </div>
      )}
      {msg && <Notice tone={msg.tone}>{msg.text}</Notice>}
      <Card title="Risk checks" subtitle="Each metric is compared with its limit. Portfolio overrides replace platform defaults.">
        <div className="client-table-wrapper">
          <table className="client-table">
            <thead><tr><th>Metric</th><th className="num">Value</th><th className="num">Limit</th><th>Severity</th><th>Status</th><th>What it means</th>{canManage && <th />}</tr></thead>
            <tbody>
              {e.checks.map((c) => (
                <tr key={c.metric}>
                  <td><strong>{c.label}</strong></td>
                  <td className="num">{c.value === null ? '—' : c.metric === 'MAX_HHI' ? c.value.toFixed(3) : pct(c.value)}</td>
                  <td className="num">{c.threshold === null ? '—' : c.metric === 'MAX_HHI' ? Number(c.threshold).toFixed(3) : pct(Number(c.threshold))}{overrides.some((o) => o.metric === c.metric) && <span className="tag">override</span>}</td>
                  <td><Badge value={c.severity} /></td>
                  <td><Badge value={c.status} /></td>
                  <td className="wrap">{c.explanation}{c.recommendation && <div className="recommend">→ {c.recommendation}</div>}</td>
                  {canManage && <td><button className="text-button" onClick={() => setEditing(c.metric)}>Set limit</button></td>}
                </tr>
              ))}
            </tbody>
          </table>
        </div>
        <Notes notes={e.scoreNotes} />
      </Card>
      {editing && (
        <LimitModal portfolioId={portfolioId} metric={editing} existing={overrides.find((o) => o.metric === editing)}
          defaultLimit={limits.data?.find((l) => l.portfolioId === null && l.metric === editing)}
          onClose={() => setEditing(null)} onDone={() => { setEditing(null); ev.reload(); limits.reload(); onChange?.() }} />
      )}
      <Card title="Assessment history">
        <DataTable rows={hist.data ?? []} rowKey={(a) => a.id} empty="No assessments recorded yet." columns={[
          { key: 'd', header: 'Date', render: (a) => date(a.assessmentDate) },
          { key: 's', header: 'Score', align: 'right', render: (a) => a.riskScore },
          { key: 'l', header: 'Level', render: (a) => <Badge value={a.riskLevel} /> },
        ]} />
      </Card>
    </div>
  )
}

export function LimitModal({ portfolioId, metric, existing, defaultLimit, onClose, onDone }: {
  portfolioId: number | null; metric: string; existing?: LimitView; defaultLimit?: LimitView; onClose: () => void; onDone: () => void
}) {
  const [threshold, setThreshold] = useState(String(existing?.threshold ?? defaultLimit?.threshold ?? ''))
  const [severity, setSeverity] = useState<Severity>(existing?.severity ?? defaultLimit?.severity ?? 'MEDIUM')
  const [active, setActive] = useState(existing?.active ?? true)
  const [err, setErr] = useState<string | null>(null)
  const submit = async (e: FormEvent) => {
    e.preventDefault(); setErr(null)
    try { await api.put('/api/risk/limits', { portfolioId, metric, threshold: Number(threshold), severity, active }); onDone() }
    catch (ex) { setErr(errorMessage(ex)) }
  }
  const remove = async () => {
    if (!existing) return
    try { await api.delete(`/api/risk/limits/${existing.id}`); onDone() } catch (ex) { setErr(errorMessage(ex)) }
  }
  return (
    <Modal title={`${portfolioId ? 'Portfolio limit' : 'Platform default'}: ${existing?.metricLabel ?? defaultLimit?.metricLabel ?? metric}`} onClose={onClose}>
      {portfolioId && defaultLimit && <p className="muted">Platform default: {defaultLimit.threshold} ({defaultLimit.severity}). A portfolio limit overrides it.</p>}
      <form className="form-grid" onSubmit={submit}>
        <Field label={`Threshold (${METRIC_HINT[metric] ?? '% maximum'})`}><input type="number" step="0.0001" min={0} value={threshold} onChange={(e) => setThreshold(e.target.value)} required /></Field>
        <Field label="Severity"><select value={severity} onChange={(e) => setSeverity(e.target.value as Severity)}><option>LOW</option><option>MEDIUM</option><option>HIGH</option></select></Field>
        <label className="checkbox span-2"><input type="checkbox" checked={active} onChange={(e) => setActive(e.target.checked)} /> Active {portfolioId ? '(unticking disables this metric for this portfolio)' : ''}</label>
        {err && <div className="span-2"><Notice tone="error">{err}</Notice></div>}
        <div className="form-actions span-2">
          {existing && portfolioId && <button type="button" className="danger-button" onClick={remove}>Remove override</button>}
          <button type="button" className="secondary-button" onClick={onClose}>Cancel</button>
          <button className="primary-button">Save</button>
        </div>
      </form>
    </Modal>
  )
}

// ================================================================= rebalancing

export function RebalancePanel({ portfolioId, onExecuted, version = 0 }: { portfolioId: number; onExecuted: () => void; version?: number }) {
  const targets = useApi<TargetView[]>(`/api/portfolios/${portfolioId}/targets?v=${version}`)
  const proposals = useApi<ProposalView[]>(`/api/portfolios/${portfolioId}/rebalance?v=${version}`)
  const assets = useAssets()
  // Unsaved edits on top of the saved targets (saved values come from the server).
  const [edits, setEdits] = useState<Record<number, string>>({})
  const [addId, setAddId] = useState<number | ''>('')
  const [msg, setMsg] = useState<{ tone: 'success' | 'error'; text: string } | null>(null)
  const draft = useMemo(() => {
    const d: Record<number, string> = {}
    targets.data?.forEach((t) => { d[t.assetId] = t.targetWeightPct === null ? '' : String(t.targetWeightPct) })
    return { ...d, ...edits }
  }, [targets.data, edits])
  const setDraft = (next: Record<number, string>) => setEdits(next)

  const total = useMemo(() => Object.values(draft).reduce((s, v) => s + (Number(v) || 0), 0), [draft])
  const rows = useMemo(() => {
    const known = new Map(targets.data?.map((t) => [t.assetId, t]))
    return Object.keys(draft).map(Number).map((id) => known.get(id) ?? {
      assetId: id, ticker: assets.data?.find((a) => a.id === id)?.ticker ?? String(id), assetName: assets.data?.find((a) => a.id === id)?.name ?? '',
      targetWeightPct: null, currentWeightPct: 0, driftPct: null,
    })
  }, [draft, targets.data, assets.data])

  const save = async () => {
    setMsg(null)
    try {
      const list = Object.entries(draft).filter(([, v]) => v !== '').map(([k, v]) => ({ assetId: Number(k), targetWeightPct: Number(v) }))
      await api.put(`/api/portfolios/${portfolioId}/targets`, { targets: list })
      setMsg({ tone: 'success', text: 'Targets saved.' }); setEdits({}); targets.reload()
    } catch (e) { setMsg({ tone: 'error', text: errorMessage(e) }) }
  }
  const act = async (url: string, ok: string, after?: () => void) => {
    setMsg(null)
    try { await api.post(url); setMsg({ tone: 'success', text: ok }); proposals.reload(); targets.reload(); after?.() }
    catch (e) { setMsg({ tone: 'error', text: errorMessage(e) }) }
  }

  if (targets.loading && !targets.data) return <Loading />
  if (targets.error) return <ErrorBox message={targets.error} onRetry={targets.reload} />

  return (
    <div className="stack">
      <Card title="Target allocation" subtitle="Weights are % of total portfolio value. Whatever is left (100 − total) is kept as cash.">
        <div className="client-table-wrapper">
          <table className="client-table">
            <thead><tr><th>Asset</th><th className="num">Current</th><th className="num">Target %</th><th className="num">Drift</th></tr></thead>
            <tbody>
              {rows.length === 0 && <tr><td colSpan={4} className="muted center">No holdings or targets yet.</td></tr>}
              {rows.map((r) => (
                <tr key={r.assetId}>
                  <td><strong>{r.ticker}</strong> <span className="muted small">{r.assetName}</span></td>
                  <td className="num">{pct(r.currentWeightPct, 1)}</td>
                  <td className="num"><input className="inline-input" type="number" min={0} max={100} step={0.5} aria-label={`Target for ${r.ticker}`}
                    value={draft[r.assetId] ?? ''} onChange={(e) => setDraft({ ...draft, [r.assetId]: e.target.value })} /></td>
                  <td className={`num ${toneOf(r.driftPct === null ? null : -Math.abs(r.driftPct))}`}>{r.driftPct === null ? '—' : pct(r.driftPct, 1, true)}</td>
                </tr>
              ))}
            </tbody>
          </table>
        </div>
        <div className="toolbar">
          <select value={addId} onChange={(e) => setAddId(e.target.value ? Number(e.target.value) : '')} aria-label="Add asset to targets">
            <option value="">Add an asset…</option>
            {assets.data?.filter((a) => !(a.id in draft)).map((a) => <option key={a.id} value={a.id}>{a.ticker}</option>)}
          </select>
          <button className="secondary-button" disabled={!addId} onClick={() => { if (addId) { setDraft({ ...draft, [addId]: '0' }); setAddId('') } }}>Add</button>
          <span className={total > 100 ? 'negative' : 'muted'}>Total {total.toFixed(1)}% · cash target {Math.max(0, 100 - total).toFixed(1)}%</span>
          <button className="primary-button" disabled={total > 100} onClick={save}>Save targets</button>
          <button className="primary-button" onClick={() => act(`/api/portfolios/${portfolioId}/rebalance`, 'Proposal created. Review the trades below before executing.')}>Propose rebalance</button>
        </div>
        {msg && <Notice tone={msg.tone}>{msg.text}</Notice>}
      </Card>
      <Card title="Rebalancing proposals" subtitle="Trades use current prices and whole shares. Executing runs all trades together, or none.">
        {proposals.data?.length === 0 && <Empty>No proposals yet.</Empty>}
        {proposals.data?.map((p) => (
          <div key={p.id} className="proposal">
            <div className="proposal-head">
              <strong>Proposal #{p.id}</strong> <Badge value={p.status} /> <span className="muted small">{dateTime(p.createdAt)}</span>
              {p.status === 'PROPOSED' && (
                <span className="proposal-actions">
                  <button className="secondary-button" onClick={() => act(`/api/portfolios/${portfolioId}/rebalance/${p.id}/discard`, 'Proposal discarded.')}>Discard</button>
                  <button className="primary-button" onClick={() => act(`/api/portfolios/${portfolioId}/rebalance/${p.id}/execute`, 'Rebalance executed.', onExecuted)}>Execute</button>
                </span>
              )}
            </div>
            <ul className="trade-list">{p.trades.map((t) => <li key={t.type + t.assetId}><Badge value={t.type} /> {t.quantity} × {t.ticker} @ {money(t.estimatedPrice)} = {money(t.estimatedAmount)}</li>)}</ul>
            <div className="small"><span className="muted">Before:</span> {p.beforeAllocation}</div>
            {p.afterAllocation && <div className="small"><span className="muted">After:</span> {p.afterAllocation}</div>}
          </div>
        ))}
      </Card>
    </div>
  )
}
