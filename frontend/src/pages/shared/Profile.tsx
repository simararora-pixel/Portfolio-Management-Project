import { useState, type FormEvent } from 'react'
import { api, errorMessage, fieldErrors } from '../../api/client'
import { useAuth } from '../../auth/AuthContext'
import { Card, Field, Notice, PageHeader } from '../../components/ui'
import { dateTime } from '../../utils/format'

export default function Profile() {
  const { user, refresh } = useAuth()
  const [name, setName] = useState(user!.name)
  const [phone, setPhone] = useState(user!.phone ?? '')
  const [cur, setCur] = useState('')
  const [next, setNext] = useState('')
  const [confirm, setConfirm] = useState('')
  const [msg, setMsg] = useState<{ tone: 'success' | 'error'; text: string } | null>(null)
  const [fe, setFe] = useState<Record<string, string>>({})

  const save = async (e: FormEvent) => {
    e.preventDefault(); setMsg(null); setFe({})
    try { await api.put('/api/auth/me', { name, phone: phone || null }); await refresh(); setMsg({ tone: 'success', text: 'Profile saved.' }) }
    catch (ex) { setMsg({ tone: 'error', text: errorMessage(ex) }); setFe(fieldErrors(ex)) }
  }
  const changePw = async (e: FormEvent) => {
    e.preventDefault(); setMsg(null); setFe({})
    if (next !== confirm) { setMsg({ tone: 'error', text: 'The new passwords do not match.' }); return }
    try { await api.post('/api/auth/password', { currentPassword: cur, newPassword: next }); setCur(''); setNext(''); setConfirm(''); setMsg({ tone: 'success', text: 'Password changed.' }) }
    catch (ex) { setMsg({ tone: 'error', text: errorMessage(ex) }); setFe(fieldErrors(ex)) }
  }

  return (
    <div className="feature-page">
      <PageHeader eyebrow="ACCOUNT" title="Profile" description={`${user!.email} · ${user!.roleLabel} · last sign-in ${dateTime(user!.lastLoginAt)}`} />
      {msg && <Notice tone={msg.tone}>{msg.text}</Notice>}
      <div className="dashboard-bottom-grid">
        <Card title="Personal details">
          <form className="form-grid single" onSubmit={save}>
            <Field label="Name" error={fe.name}><input value={name} maxLength={100} onChange={(e) => setName(e.target.value)} required /></Field>
            <Field label="Phone" error={fe.phone}><input value={phone} maxLength={20} onChange={(e) => setPhone(e.target.value)} /></Field>
            <Field label="Email" hint="Ask an administrator to change your email or role."><input value={user!.email} disabled /></Field>
            {user!.managerName && <Field label="Your portfolio manager"><input value={user!.managerName} disabled /></Field>}
            <div className="form-actions"><button className="primary-button">Save</button></div>
          </form>
        </Card>
        <Card title="Change password" subtitle="If you signed in with a temporary password, change it now.">
          <form className="form-grid single" onSubmit={changePw}>
            <Field label="Current password"><input type="password" autoComplete="current-password" value={cur} onChange={(e) => setCur(e.target.value)} required /></Field>
            <Field label="New password" error={fe.newPassword} hint="At least 8 characters"><input type="password" autoComplete="new-password" minLength={8} value={next} onChange={(e) => setNext(e.target.value)} required /></Field>
            <Field label="Confirm new password"><input type="password" autoComplete="new-password" value={confirm} onChange={(e) => setConfirm(e.target.value)} required /></Field>
            <div className="form-actions"><button className="primary-button">Change password</button></div>
          </form>
        </Card>
      </div>
    </div>
  )
}
