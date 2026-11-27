import { useState, type FormEvent } from 'react'
import { api, errorMessage } from '../../api/client'
import { useApi } from '../../api/useApi'
import type { ClientProfile, ClientSummary } from '../../api/types'
import { useAuth } from '../../auth/AuthContext'
import { Badge, DataTable, ErrorBox, Field, Loading, Modal, Notice, PageHeader } from '../../components/ui'
import { dateTime, money } from '../../utils/format'

export default function Clients() {
  const { user } = useAuth()
  const { data, loading, error, reload } = useApi<ClientSummary[]>('/api/clients')
  const [profileFor, setProfileFor] = useState<ClientSummary | null>(null)
  return (
    <div className="feature-page">
      <PageHeader eyebrow="CLIENT MANAGEMENT" title="Clients"
        description={user!.role === 'ADMIN' ? 'All clients on the platform.' : 'Clients assigned to you, their risk profiles and portfolios.'} />
      {loading ? <Loading /> : error ? <ErrorBox message={error} onRetry={reload} /> : (
        <section className="feature-card">
          <DataTable rows={data!} rowKey={(c) => c.id} search={(c) => `${c.name} ${c.email}`} pageSize={15}
            empty={user!.role === 'MANAGER' ? 'No clients are assigned to you yet.' : 'No clients yet. Create users with the Client role in Users & Access.'}
            columns={[
              { key: 'n', header: 'Client', render: (c) => <><strong>{c.name}</strong><br /><span className="muted small">{c.email}</span></>, sortValue: (c) => c.name },
              { key: 'r', header: 'Risk profile', render: (c) => <Badge value={c.riskProfile} />, sortValue: (c) => c.riskProfile ?? '' },
              ...(user!.role === 'ADMIN' ? [{ key: 'm', header: 'Manager', render: (c: ClientSummary) => c.managerName ?? <span className="muted">unassigned</span> }] : []),
              { key: 'p', header: 'Portfolios', align: 'right', render: (c) => c.portfolioCount, sortValue: (c) => c.portfolioCount },
              { key: 'v', header: 'Total value', align: 'right', render: (c) => money(c.totalValue), sortValue: (c) => c.totalValue },
              { key: 'q', header: 'Pending', align: 'right', render: (c) => c.pendingRequests ? <span className="pending-badge">{c.pendingRequests}</span> : '0', sortValue: (c) => c.pendingRequests },
              { key: 'a', header: 'Alerts', align: 'right', render: (c) => c.openAlerts ? <span className="risk-badge high">{c.openAlerts}</span> : '0', sortValue: (c) => c.openAlerts },
              { key: 'x', header: '', render: (c) => <span className="row-actions">
                  <button className="text-button" onClick={() => setProfileFor(c)}>Profile</button>
                </span> },
            ]} />
        </section>
      )}
      {profileFor && <ProfileModal client={profileFor} onClose={() => setProfileFor(null)} onSaved={() => { setProfileFor(null); reload() }} />}
    </div>
  )
}

function ProfileModal({ client, onClose, onSaved }: { client: ClientSummary; onClose: () => void; onSaved: () => void }) {
  const { data, loading } = useApi<ClientProfile>(`/api/clients/${client.id}/profile`)
  if (loading || !data) return <Modal title={client.name} onClose={onClose}><Loading /></Modal>
  return <ProfileForm client={client} profile={data} onClose={onClose} onSaved={onSaved} />
}

function ProfileForm({ client, profile, onClose, onSaved }: { client: ClientSummary; profile: ClientProfile; onClose: () => void; onSaved: () => void }) {
  const [risk, setRisk] = useState(profile.riskProfile ?? '')
  const [objective, setObjective] = useState(profile.investmentObjective ?? '')
  const [horizon, setHorizon] = useState(profile.investmentHorizonYears?.toString() ?? '')
  const [constraints, setConstraints] = useState(profile.constraintsNote ?? '')
  const [notes, setNotes] = useState(profile.managerNotes ?? '')
  const [err, setErr] = useState<string | null>(null)
  const submit = async (e: FormEvent) => {
    e.preventDefault(); setErr(null)
    try {
      await api.put(`/api/clients/${client.id}/profile`, {
        riskProfile: risk || null, investmentObjective: objective || null,
        investmentHorizonYears: horizon ? Number(horizon) : null, constraintsNote: constraints || null, managerNotes: notes || null,
      })
      onSaved()
    } catch (ex) { setErr(errorMessage(ex)) }
  }
  return (
    <Modal title={`Investment profile · ${client.name}`} onClose={onClose} wide>
      <form className="form-grid" onSubmit={submit}>
        <Field label="Risk profile">
          <select value={risk} onChange={(e) => setRisk(e.target.value)}>
            <option value="">Not set</option><option>Conservative</option><option>Moderate</option><option>Aggressive</option>
          </select>
        </Field>
        <Field label="Investment horizon (years)"><input type="number" min={0} max={60} value={horizon} onChange={(e) => setHorizon(e.target.value)} /></Field>
        <div className="span-2"><Field label="Investment objective"><input value={objective} maxLength={200} onChange={(e) => setObjective(e.target.value)} /></Field></div>
        <div className="span-2"><Field label="Constraints (e.g. no tobacco stocks, max 20% per stock)"><textarea rows={2} value={constraints} maxLength={2000} onChange={(e) => setConstraints(e.target.value)} /></Field></div>
        <div className="span-2"><Field label="Manager notes (internal)"><textarea rows={3} value={notes} maxLength={2000} onChange={(e) => setNotes(e.target.value)} /></Field></div>
        <div className="span-2 muted small">Last updated {dateTime(profile.updatedAt)}</div>
        {err && <div className="span-2"><Notice tone="error">{err}</Notice></div>}
        <div className="form-actions span-2">
          <button type="button" className="secondary-button" onClick={onClose}>Cancel</button>
          <button className="primary-button">Save profile</button>
        </div>
      </form>
    </Modal>
  )
}
