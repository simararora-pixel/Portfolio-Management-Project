// Indian number formatting: 12,45,000.00
const inr = new Intl.NumberFormat('en-IN', { style: 'currency', currency: 'INR', maximumFractionDigits: 2 })
const inr0 = new Intl.NumberFormat('en-IN', { style: 'currency', currency: 'INR', maximumFractionDigits: 0 })
const num = new Intl.NumberFormat('en-IN', { maximumFractionDigits: 2 })

export const money = (v: number | null | undefined, decimals = true) =>
  v === null || v === undefined ? '—' : (decimals ? inr : inr0).format(v)

/** Short form for cards: 12.45 L, 1.28 Cr */
export function moneyShort(v: number | null | undefined) {
  if (v === null || v === undefined) return '—'
  const a = Math.abs(v)
  const sign = v < 0 ? '-' : ''
  if (a >= 1e7) return `${sign}₹${(a / 1e7).toFixed(2)} Cr`
  if (a >= 1e5) return `${sign}₹${(a / 1e5).toFixed(2)} L`
  return inr0.format(v)
}

export const number = (v: number | null | undefined) => (v === null || v === undefined ? '—' : num.format(v))

export const pct = (v: number | null | undefined, digits = 2, signed = false) =>
  v === null || v === undefined ? '—' : `${signed && v > 0 ? '+' : ''}${v.toFixed(digits)}%`

export const signedMoney = (v: number | null | undefined) =>
  v === null || v === undefined ? '—' : `${v > 0 ? '+' : ''}${inr.format(v)}`

export const date = (iso: string | null | undefined) =>
  iso ? new Date(iso).toLocaleDateString('en-IN', { day: '2-digit', month: 'short', year: 'numeric' }) : '—'

export const dateTime = (iso: string | null | undefined) =>
  iso
    ? new Date(iso).toLocaleString('en-IN', { day: '2-digit', month: 'short', year: 'numeric', hour: '2-digit', minute: '2-digit' })
    : '—'

export const toneOf = (v: number | null | undefined) => (v === null || v === undefined || v === 0 ? '' : v > 0 ? 'positive' : 'negative')

export const isoDaysAgo = (days: number) => {
  const d = new Date()
  d.setDate(d.getDate() - days)
  return d.toISOString().slice(0, 10)
}
