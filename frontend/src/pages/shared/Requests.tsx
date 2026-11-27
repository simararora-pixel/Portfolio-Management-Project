import { useState, type FormEvent } from 'react'
import { api, errorMessage } from '../../api/client'
import { useApi } from '../../api/useApi'
import type { HoldingView, PortfolioDetail, Page, PortfolioSummary, RequestView } from '../../api/types'
import { useAuth } from '../../auth/AuthContext'
import { RequestModal } from '../../components/portfolio'
import { Badge, DataTable, ErrorBox, Field, Loading, Modal, Notice, PageHeader, Tabs } from '../../components/ui'
import { dateTime, money, number } from '../../utils/format'

type Filter = 'PENDING' | 'APPROVED' | 'REJECTED' | 'CANCELLED' | 'ALL'

export default function Requests() {
  const { user } = useAuth()
  const isClient = user!.role === 'CLIENT'
  const [filter, setFilter] = useState<Filter>(isClient ? 'ALL' : 'PENDING')
  const { data, loading, error, reload } = useApi<RequestView[]>(`/api/requests${filter === 'ALL' ? '' : `?status=${filter}`}`)
  const portfolios = useApi<Page<PortfolioSummary>>(isClient ? '/api/portfolios?size=200' : null)
  const [deciding, setDeciding] = useState<{ r: RequestView; action: 'approve' | 'reject' } | null>(null)
  const [newFor, setNewFor] = useState<number | ''>('')
  const [newHoldings, setNewHoldings] = useState<HoldingView[] | null>(null)
  const [msg, setMsg] = useState<{ tone: 'success' | 'error'; text: string } | null>(null)

  const cancel = async (r: RequestView) => {
    try { await api.post(`/api/requests/${r.id}/cancel`); setMsg({ tone: 'success', text: `Request #${r.id} cancelled.` }); reload() }
    catch (e) { setMsg({ tone: 'error', text: errorMessage(e) }) }
  }
  const startNew = async () => {
    if (!newFor) return
    const r = await api.get<PortfolioDetail>(`/api/portfolios/${newFor}`)
    setNewHoldings(r.data.holdings)
  }

  return (
    <div className="feature-page">
      <PageHeader eyebrow="INVESTMENT WORKFLOW" title={isClient ? 'My Requests' : 'Investment Requests'}
        description={isClient ? 'Ask your manager to buy, sell, deposit or withdraw. Track every decision here.' : 'Review client requests. Approving executes the trade immediately; rejecting needs a reason.'}
        actions={isClient && portfolios.data && (
          <div className="inline-form">
            <select value={newFor} onChange={(e) => setNewFor(e.target.value ? Number(e.target.value) : '')} aria-label="Portfolio for new request">
              <option value="">Choose portfolio…</option>
              {portfolios.data.items.map((p) => <option key={p.id} value={p.id}>{p.name}</option>)}
            </select>
            <button className="primary-button" disabled={!newFor} onClick={startNew}>+ New request</button>
          </div>
        )} />
      {msg && <Notice tone={msg.tone}>{msg.text}</Notice>}
      <Tabs<Filter> active={filter} onChange={setFilter} tabs={[
        { id: 'PENDING', label: 'Pending' }, { id: 'APPROVED', label: 'Approved' }, { id: 'REJECTED', label: 'Rejected' },
        { id: 'CANCELLED', label: 'Cancelled' }, { id: 'ALL', label: 'All' },
      ]} />
      {loading ? <Loading /> : error ? <ErrorBox message={error} onRetry={reload} /> : (
        <section className="feature-card">
          <DataTable rows={data!} rowKey={(r) => r.id} pageSize={15} search={(r) => `${r.clientName} ${r.portfolioName} ${r.ticker ?? ''} ${r.type}`}
            empty={filter === 'PENDING' ? 'No pending requests. 🎉' : 'No requests.'}
            columns={[
              { key: 'id', header: '#', render: (r) => r.id, sortValue: (r) => r.id },
              { key: 'when', header: 'Submitted', render: (r) => dateTime(r.createdAt), sortValue: (r) => r.createdAt },
              ...(!isClient ? [{ key: 'client', header: 'Client', render: (r: RequestView) => r.clientName, sortValue: (r: RequestView) => r.clientName ?? '' }] : []),
              { key: 'pf', header: 'Portfolio', render: (r) => r.portfolioName },
              { key: 'type', header: 'Request', render: (r) => <><Badge value={r.type} /> {r.ticker ? `${number(r.quantity)} × ${r.ticker}` : money(r.amount)}</> },
              { key: 'est', header: 'Est. value', align: 'right', render: (r) => money(r.estimatedValue), sortValue: (r) => r.estimatedValue },
              { key: 'note', header: 'Client note', render: (r) => <span className="wrap">{r.note ?? ''}</span> },
              { key: 'status', header: 'Status', render: (r) => <Badge value={r.status} />, sortValue: (r) => r.status },
              { key: 'dec', header: 'Decision', render: (r) => r.decidedBy ? <span className="wrap">{r.decidedBy}{r.decisionReason ? `: “${r.decisionReason}”` : ''}<br /><small className="muted">{dateTime(r.decidedAt)}</small></span> : '' },
              { key: 'act', header: '', render: (r) => r.status !== 'PENDING' ? null : isClient
                  ? <button className="text-button" onClick={() => cancel(r)}>Cancel</button>
                  : <span className="row-actions">
                      <button className="text-button positive" onClick={() => setDeciding({ r, action: 'approve' })}>Approve</button>
                      <button className="text-button negative" onClick={() => setDeciding({ r, action: 'reject' })}>Reject</button>
                    </span> },
            ]} />
        </section>
      )}
      {deciding && <DecisionModal req={deciding.r} action={deciding.action} onClose={() => setDeciding(null)}
        onDone={(t) => { setDeciding(null); setMsg({ tone: 'success', text: t }); reload() }} />}
      {newHoldings && newFor && <RequestModal portfolioId={newFor} holdings={newHoldings} onClose={() => setNewHoldings(null)}
        onDone={() => { setNewHoldings(null); setMsg({ tone: 'success', text: 'Request submitted. Your manager has been notified.' }); reload() }} />}
    </div>
  )
}

function DecisionModal({ req, action, onClose, onDone }: { req: RequestView; action: 'approve' | 'reject'; onClose: () => void; onDone: (msg: string) => void }) {
  const [reason, setReason] = useState('')
  const [err, setErr] = useState<string | null>(null)
  const [busy, setBusy] = useState(false)
  const submit = async (e: FormEvent) => {
    e.preventDefault(); setBusy(true); setErr(null)
    try {
      await api.post(`/api/requests/${req.id}/${action}`, { reason: reason || null })
      onDone(action === 'approve' ? `Request #${req.id} approved and executed.` : `Request #${req.id} rejected.`)
    } catch (ex) { setErr(errorMessage(ex)) } finally { setBusy(false) }
  }
  return (
    <Modal title={`${action === 'approve' ? 'Approve' : 'Reject'} request #${req.id}`} onClose={onClose}>
      <p><strong>{req.clientName}</strong> · {req.portfolioName}<br />
        {req.type} {req.ticker ? `${req.quantity} × ${req.ticker} (≈ ${money(req.estimatedValue)} at current price)` : money(req.amount)}</p>
      {action === 'approve' && <Notice tone="warn">Approving executes this immediately at the current market price. If there isn't enough cash or quantity, nothing happens and the request stays pending.</Notice>}
      <form onSubmit={submit} className="form-grid">
        <div className="span-2">
          <Field label={action === 'reject' ? 'Reason (required, shown to the client)' : 'Comment (optional)'}>
            <textarea rows={3} value={reason} maxLength={1000} onChange={(e) => setReason(e.target.value)} required={action === 'reject'} />
          </Field>
        </div>
        {err && <div className="span-2"><Notice tone="error">{err}</Notice></div>}
        <div className="form-actions span-2">
          <button type="button" className="secondary-button" onClick={onClose}>Cancel</button>
          <button className={action === 'approve' ? 'primary-button' : 'danger-button'} disabled={busy || (action === 'reject' && !reason.trim())}>
            {busy ? 'Working…' : action === 'approve' ? 'Approve & execute' : 'Reject'}
          </button>
        </div>
      </form>
    </Modal>
  )
}
