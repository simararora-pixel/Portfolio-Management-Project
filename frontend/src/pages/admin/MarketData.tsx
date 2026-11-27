import { useState, type FormEvent } from 'react'
import { api, errorMessage, fieldErrors } from '../../api/client'
import { useApi } from '../../api/useApi'
import type { AssetView, BenchmarkView, CategoryView, ImportResult } from '../../api/types'
import { Card, DataTable, ErrorBox, Field, Loading, Modal, Notice, PageHeader } from '../../components/ui'
import { money } from '../../utils/format'
import { PriceModal } from '../shared/Assets'

export default function MarketData() {
  const assets = useApi<AssetView[]>('/api/assets')
  const benchmarks = useApi<BenchmarkView[]>('/api/benchmarks')
  const [editing, setEditing] = useState<AssetView | 'new' | null>(null)
  const [pricing, setPricing] = useState<AssetView | null>(null)
  const [file, setFile] = useState<File | null>(null)
  const [result, setResult] = useState<ImportResult | null>(null)
  const [msg, setMsg] = useState<{ tone: 'success' | 'error'; text: string } | null>(null)
  const [busy, setBusy] = useState(false)

  const upload = async (e: FormEvent) => {
    e.preventDefault()
    if (!file) return
    setBusy(true); setMsg(null); setResult(null)
    try {
      const fd = new FormData()
      fd.append('file', file)
      const r = await api.post<ImportResult>('/api/admin/market-data/import', fd)
      setResult(r.data); assets.reload(); benchmarks.reload()
    } catch (ex) { setMsg({ tone: 'error', text: errorMessage(ex) }) } finally { setBusy(false) }
  }

  return (
    <div className="feature-page">
      <PageHeader eyebrow="MARKET DATA" title="Assets & Prices"
        description="Manage the asset list, set current prices (simulated market) and import real historical closing prices for analytics."
        actions={<button className="primary-button" onClick={() => setEditing('new')}>+ New asset</button>} />
      {msg && <Notice tone={msg.tone}>{msg.text}</Notice>}
      <Card title="Assets">
        {assets.loading ? <Loading /> : assets.error ? <ErrorBox message={assets.error} /> : (
          <DataTable rows={assets.data!} rowKey={(a) => a.id} search={(a) => `${a.ticker} ${a.name}`} columns={[
            { key: 't', header: 'Ticker', render: (a) => <strong>{a.ticker}</strong>, sortValue: (a) => a.ticker },
            { key: 'n', header: 'Name', render: (a) => a.name, sortValue: (a) => a.name },
            { key: 'ty', header: 'Category', render: (a) => a.assetType, sortValue: (a) => a.assetType },
            { key: 'p', header: 'Current price', align: 'right', render: (a) => money(a.currentPrice), sortValue: (a) => a.currentPrice },
            { key: 'h', header: 'History', align: 'right', render: (a) => `${a.priceHistoryPoints} days`, sortValue: (a) => a.priceHistoryPoints },
            { key: 'x', header: '', render: (a) => <span className="row-actions"><button className="text-button" onClick={() => setPricing(a)}>Price</button><button className="text-button" onClick={() => setEditing(a)}>Edit</button></span> },
          ]} />
        )}
      </Card>
      <Card title="Import historical prices (CSV)" subtitle="Needed for period returns, volatility, VaR, beta and asset rankings. Use real closing prices, e.g. exported from NSE or Yahoo Finance.">
        <pre className="code-sample">ticker,date,close{'\n'}RELIANCE,2026-09-01,2611.40{'\n'}NIFTY50,2026-09-01,24890.10</pre>
        <p className="muted small">Tickers can be any asset above or a benchmark ({benchmarks.data?.map((b) => `${b.ticker}: ${b.pricePoints} days`).join(', ') || '—'}). Dates: YYYY-MM-DD or DD-MM-YYYY. Re-importing a date overwrites that day's price.</p>
        <form className="inline-form" onSubmit={upload}>
          <input type="file" accept=".csv,text/csv" onChange={(e) => setFile(e.target.files?.[0] ?? null)} aria-label="CSV file" />
          <button className="primary-button" disabled={!file || busy}>{busy ? 'Importing…' : 'Import'}</button>
        </form>
        {result && (
          <Notice tone={result.rowsSkipped ? 'warn' : 'success'}>
            Imported {result.rowsImported} of {result.rowsRead} rows{result.rowsSkipped ? `, skipped ${result.rowsSkipped}` : ''}.
            {result.errors.length > 0 && <ul className="notes-list">{result.errors.map((e) => <li key={e}>{e}</li>)}</ul>}
          </Notice>
        )}
      </Card>
      {editing && <AssetModal asset={editing === 'new' ? null : editing} onClose={() => setEditing(null)} onDone={(t) => { setEditing(null); setMsg({ tone: 'success', text: t }); assets.reload() }} />}
      {pricing && <PriceModal asset={pricing} onClose={() => setPricing(null)} onDone={(t) => { setPricing(null); setMsg({ tone: 'success', text: t }); assets.reload() }} />}
    </div>
  )
}

function AssetModal({ asset, onClose, onDone }: { asset: AssetView | null; onClose: () => void; onDone: (t: string) => void }) {
  const cats = useApi<CategoryView[]>('/api/categories')
  const [name, setName] = useState(asset?.name ?? '')
  const [ticker, setTicker] = useState(asset?.ticker ?? '')
  const [type, setType] = useState(asset?.assetType ?? 'Equity')
  const [price, setPrice] = useState(asset ? String(asset.currentPrice) : '')
  const [err, setErr] = useState<string | null>(null)
  const [fe, setFe] = useState<Record<string, string>>({})
  const submit = async (e: FormEvent) => {
    e.preventDefault(); setErr(null); setFe({})
    const body = { name, ticker, assetType: type, currentPrice: Number(price) }
    try {
      if (asset) await api.put(`/api/admin/assets/${asset.id}`, body); else await api.post('/api/admin/assets', body)
      onDone(asset ? 'Asset updated.' : 'Asset created.')
    } catch (ex) { setErr(errorMessage(ex)); setFe(fieldErrors(ex)) }
  }
  return (
    <Modal title={asset ? `Edit ${asset.ticker}` : 'New asset'} onClose={onClose}>
      <form className="form-grid" onSubmit={submit}>
        <Field label="Name" error={fe.name}><input value={name} maxLength={150} onChange={(e) => setName(e.target.value)} required /></Field>
        <Field label="Ticker" error={fe.ticker}><input value={ticker} maxLength={30} onChange={(e) => setTicker(e.target.value.toUpperCase())} required /></Field>
        <Field label="Category" error={fe.assetType}>
          <select value={type} onChange={(e) => setType(e.target.value)}>{cats.data?.filter((c) => c.active || c.name === type).map((c) => <option key={c.name}>{c.name}</option>)}</select>
        </Field>
        <Field label="Current price (₹)" error={fe.currentPrice}><input type="number" min={0.01} step={0.01} value={price} onChange={(e) => setPrice(e.target.value)} required /></Field>
        {err && <div className="span-2"><Notice tone="error">{err}</Notice></div>}
        <div className="form-actions span-2">
          <button type="button" className="secondary-button" onClick={onClose}>Cancel</button>
          <button className="primary-button">Save</button>
        </div>
      </form>
    </Modal>
  )
}
