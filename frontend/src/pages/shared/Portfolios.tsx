import { useState, type FormEvent } from 'react'
import { useNavigate } from 'react-router-dom'
import { api, errorMessage } from '../../api/client'
import { useApi } from '../../api/useApi'
import type { ClientSummary, Page, PortfolioSummary } from '../../api/types'
import { useAuth } from '../../auth/AuthContext'
import { DataTable, ErrorBox, Field, Loading, Modal, Notice, PageHeader } from '../../components/ui'
import { money, pct, signedMoney, toneOf } from '../../utils/format'

export default function Portfolios() {
  const { user } = useAuth()
  const navigate = useNavigate()
  const { data, loading, error, reload } = useApi<Page<PortfolioSummary>>('/api/portfolios?size=200')
  const [creating, setCreating] = useState(false)
  const canCreate = user!.role !== 'CLIENT'

  return (
    <div className="feature-page">
      <PageHeader eyebrow="PORTFOLIOS" title={user!.role === 'CLIENT' ? 'My Portfolios' : 'Portfolios'}
        description={user!.role === 'ADMIN' ? 'Every portfolio on the platform.' : user!.role === 'MANAGER' ? "Portfolios of clients assigned to you." : 'Your investment portfolios.'}
        actions={canCreate && <button className="primary-button" onClick={() => setCreating(true)}>+ New portfolio</button>} />
      {loading ? <Loading /> : error ? <ErrorBox message={error} onRetry={reload} /> : (
        <section className="feature-card">
          <DataTable rows={data!.items} rowKey={(p) => p.id} onRowClick={(p) => navigate(`/portfolios/${p.id}`)} pageSize={15}
            search={(p) => `${p.name} ${p.ownerName ?? ''} ${p.managerName ?? ''}`} initialSort={{ key: 'value', dir: 'desc' }}
            empty={user!.role === 'MANAGER' ? 'No clients are assigned to you yet. An administrator assigns clients in Users & Access.' : 'No portfolios yet.'}
            columns={[
              { key: 'name', header: 'Portfolio', render: (p) => <><strong>{p.name}</strong>{p.storedValueMismatch && <span className="tag warn" title="Stored total_value differs from recomputed value">data check</span>}</>, sortValue: (p) => p.name },
              ...(user!.role !== 'CLIENT' ? [{ key: 'owner', header: 'Client', render: (p: PortfolioSummary) => p.ownerName ?? '—', sortValue: (p: PortfolioSummary) => p.ownerName ?? '' }] : []),
              ...(user!.role === 'ADMIN' ? [{ key: 'mgr', header: 'Manager', render: (p: PortfolioSummary) => p.managerName ?? <span className="muted">unassigned</span>, sortValue: (p: PortfolioSummary) => p.managerName ?? '' }] : []),
              { key: 'value', header: 'Total value', align: 'right', render: (p) => money(p.totalValue), sortValue: (p) => p.totalValue },
              { key: 'cash', header: 'Cash', align: 'right', render: (p) => money(p.cash), sortValue: (p) => p.cash },
              { key: 'pnl', header: 'Unrealized P&L', align: 'right', render: (p) => <span className={toneOf(p.unrealizedPnl)}>{signedMoney(p.unrealizedPnl)} <small>({pct(p.unrealizedPnlPct, 2, true)})</small></span>, sortValue: (p) => p.unrealizedPnl },
              { key: 'h', header: 'Holdings', align: 'right', render: (p) => p.holdingsCount, sortValue: (p) => p.holdingsCount },
              { key: 'al', header: 'Alerts', align: 'right', render: (p) => p.openAlerts ? <span className="risk-badge high">{p.openAlerts}</span> : <span className="muted">0</span>, sortValue: (p) => p.openAlerts },
            ]} />
        </section>
      )}
      {creating && <CreatePortfolioModal onClose={() => setCreating(false)} onDone={(id) => navigate(`/portfolios/${id}`)} />}
    </div>
  )
}

function CreatePortfolioModal({ onClose, onDone }: { onClose: () => void; onDone: (id: number) => void }) {
  const clients = useApi<ClientSummary[]>('/api/clients')
  const [clientId, setClientId] = useState<number | ''>('')
  const [name, setName] = useState('')
  const [cash, setCash] = useState('')
  const [err, setErr] = useState<string | null>(null)
  const submit = async (e: FormEvent) => {
    e.preventDefault(); setErr(null)
    try {
      const r = await api.post<PortfolioSummary>('/api/portfolios', { clientId, name, initialCash: cash ? Number(cash) : null })
      onDone(r.data.id)
    } catch (ex) { setErr(errorMessage(ex)) }
  }
  return (
    <Modal title="Open a new portfolio" onClose={onClose}>
      <form className="form-grid" onSubmit={submit}>
        <Field label="Client">
          <select value={clientId} onChange={(e) => setClientId(e.target.value ? Number(e.target.value) : '')} required>
            <option value="">Select a client…</option>
            {clients.data?.map((c) => <option key={c.id} value={c.id}>{c.name} ({c.email})</option>)}
          </select>
        </Field>
        <Field label="Portfolio name"><input value={name} maxLength={100} onChange={(e) => setName(e.target.value)} required /></Field>
        <Field label="Initial cash deposit (₹, optional)"><input type="number" min={0} step={0.01} value={cash} onChange={(e) => setCash(e.target.value)} /></Field>
        {clients.data?.length === 0 && <div className="span-2"><Notice tone="warn">You have no clients to open a portfolio for.</Notice></div>}
        {err && <div className="span-2"><Notice tone="error">{err}</Notice></div>}
        <div className="form-actions span-2">
          <button type="button" className="secondary-button" onClick={onClose}>Cancel</button>
          <button className="primary-button">Create portfolio</button>
        </div>
      </form>
    </Modal>
  )
}
