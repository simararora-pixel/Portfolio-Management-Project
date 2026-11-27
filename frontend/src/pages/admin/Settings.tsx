import { useState, type FormEvent } from 'react'
import { api, errorMessage } from '../../api/client'
import { useApi } from '../../api/useApi'
import type { CategoryView, SettingView } from '../../api/types'
import { Badge, Card, DataTable, ErrorBox, Field, Loading, Notice, PageHeader } from '../../components/ui'
import { dateTime } from '../../utils/format'

export default function SettingsPage() {
  const settings = useApi<SettingView[]>('/api/admin/settings')
  const categories = useApi<CategoryView[]>('/api/categories')
  const [draft, setDraft] = useState<Record<string, string>>({})
  const [msg, setMsg] = useState<{ tone: 'success' | 'error'; text: string } | null>(null)
  const [cat, setCat] = useState({ name: '', description: '' })

  const save = async (key: string) => {
    setMsg(null)
    try { await api.put(`/api/admin/settings/${key}`, { value: draft[key] ?? '' }); setMsg({ tone: 'success', text: `${key} saved.` }); settings.reload() }
    catch (e) { setMsg({ tone: 'error', text: errorMessage(e) }) }
  }
  const saveCat = async (c: { name: string; description: string | null; active: boolean }) => {
    setMsg(null)
    try { await api.post('/api/admin/categories', c); categories.reload(); setMsg({ tone: 'success', text: `Category ${c.name} saved.` }) }
    catch (e) { setMsg({ tone: 'error', text: errorMessage(e) }) }
  }
  const addCat = (e: FormEvent) => { e.preventDefault(); saveCat({ ...cat, active: true }); setCat({ name: '', description: '' }) }

  return (
    <div className="feature-page">
      <PageHeader eyebrow="ADMINISTRATION" title="Settings" description="Analytics assumptions, trading switch, and supported asset categories. Risk limits are in the Risk Center." />
      {msg && <Notice tone={msg.tone}>{msg.text}</Notice>}
      <Card title="Application settings" subtitle="Leave the risk-free rate empty until you have a real figure: Sharpe ratios are hidden rather than guessed.">
        {settings.loading ? <Loading /> : settings.error ? <ErrorBox message={settings.error} /> : (
          <div className="settings-list">
            {settings.data!.map((s) => (
              <div className="setting-row" key={s.key}>
                <div>
                  <strong><code>{s.key}</code></strong>
                  <p className="muted small">{s.description}</p>
                  <small className="muted">Updated {dateTime(s.updatedAt)}</small>
                </div>
                <div className="inline-form">
                  <input aria-label={s.key} placeholder="not set" value={draft[s.key] ?? s.value ?? ''} onChange={(e) => setDraft({ ...draft, [s.key]: e.target.value })} />
                  <button className="primary-button" disabled={draft[s.key] === undefined || draft[s.key] === (s.value ?? '')} onClick={() => save(s.key)}>Save</button>
                </div>
              </div>
            ))}
          </div>
        )}
      </Card>
      <Card title="Asset categories" subtitle="Assets must belong to an active category. Deactivating a category blocks new assets of that type.">
        <DataTable rows={categories.data ?? []} rowKey={(c) => c.name} columns={[
          { key: 'n', header: 'Category', render: (c) => <strong>{c.name}</strong> },
          { key: 'd', header: 'Description', render: (c) => c.description ?? '' },
          { key: 'a', header: 'Status', render: (c) => <Badge value={c.active ? 'Active' : 'Inactive'} /> },
          { key: 'x', header: '', render: (c) => <button className="text-button" onClick={() => saveCat({ ...c, active: !c.active })}>{c.active ? 'Deactivate' : 'Activate'}</button> },
        ]} />
        <form className="inline-form" onSubmit={addCat}>
          <Field label="New category"><input value={cat.name} maxLength={50} onChange={(e) => setCat({ ...cat, name: e.target.value })} required /></Field>
          <Field label="Description"><input value={cat.description} maxLength={200} onChange={(e) => setCat({ ...cat, description: e.target.value })} /></Field>
          <button className="primary-button">Add category</button>
        </form>
      </Card>
    </div>
  )
}
