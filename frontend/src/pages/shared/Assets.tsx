import { useState, type FormEvent } from 'react'
import { api, errorMessage } from '../../api/client'
import { useApi } from '../../api/useApi'
import type { AssetView } from '../../api/types'
import { DataTable, ErrorBox, Field, Loading, Modal, Notice, PageHeader } from '../../components/ui'
import { money } from '../../utils/format'

/** Asset list for managers; they can move prices (simulated market). */
export default function AssetsPage() {
  const { data, loading, error, reload } = useApi<AssetView[]>('/api/assets')
  const [editing, setEditing] = useState<AssetView | null>(null)
  const [msg, setMsg] = useState<string | null>(null)
  return (
    <div className="feature-page">
      <PageHeader eyebrow="MARKET" title="Assets" description="There is no live market feed: prices are set manually to simulate market moves. Every change is audited and re-checks risk for affected portfolios." />
      {msg && <Notice tone="success">{msg}</Notice>}
      {loading ? <Loading /> : error ? <ErrorBox message={error} onRetry={reload} /> : (
        <section className="feature-card">
          <DataTable rows={data!} rowKey={(a) => a.id} search={(a) => `${a.ticker} ${a.name} ${a.assetType}`} columns={[
            { key: 't', header: 'Ticker', render: (a) => <strong>{a.ticker}</strong>, sortValue: (a) => a.ticker },
            { key: 'n', header: 'Name', render: (a) => a.name, sortValue: (a) => a.name },
            { key: 'ty', header: 'Type', render: (a) => a.assetType, sortValue: (a) => a.assetType },
            { key: 'p', header: 'Current price', align: 'right', render: (a) => money(a.currentPrice), sortValue: (a) => a.currentPrice },
            { key: 'h', header: 'Price history', align: 'right', render: (a) => `${a.priceHistoryPoints} days`, sortValue: (a) => a.priceHistoryPoints },
            { key: 'x', header: '', render: (a) => <button className="text-button" onClick={() => setEditing(a)}>Update price</button> },
          ]} />
        </section>
      )}
      {editing && <PriceModal asset={editing} onClose={() => setEditing(null)} onDone={(t) => { setEditing(null); setMsg(t); reload() }} />}
    </div>
  )
}

export function PriceModal({ asset, onClose, onDone }: { asset: AssetView; onClose: () => void; onDone: (msg: string) => void }) {
  const [price, setPrice] = useState(String(asset.currentPrice))
  const [err, setErr] = useState<string | null>(null)
  const change = asset.currentPrice ? ((Number(price) - asset.currentPrice) / asset.currentPrice) * 100 : 0
  const submit = async (e: FormEvent) => {
    e.preventDefault(); setErr(null)
    try { await api.put(`/api/assets/${asset.id}/price`, { price: Number(price) }); onDone(`${asset.ticker} price updated.`) }
    catch (ex) { setErr(errorMessage(ex)) }
  }
  return (
    <Modal title={`Update price · ${asset.ticker}`} onClose={onClose}>
      <form className="form-grid" onSubmit={submit}>
        <Field label="New price (₹)" hint={`Current ${money(asset.currentPrice)} · change ${change >= 0 ? '+' : ''}${change.toFixed(2)}%`}>
          <input type="number" min={0.01} step={0.01} value={price} onChange={(e) => setPrice(e.target.value)} required />
        </Field>
        <div className="muted small">Also records today's closing price in the asset's history.</div>
        {Math.abs(change) > 20 && <div className="span-2"><Notice tone="warn">That is a move of more than 20%. Double-check the value.</Notice></div>}
        {err && <div className="span-2"><Notice tone="error">{err}</Notice></div>}
        <div className="form-actions span-2">
          <button type="button" className="secondary-button" onClick={onClose}>Cancel</button>
          <button className="primary-button">Save price</button>
        </div>
      </form>
    </Modal>
  )
}
