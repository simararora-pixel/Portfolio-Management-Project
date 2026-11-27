import {
  ArcElement, BarElement, CategoryScale, Chart as ChartJS, Filler, Legend, LinearScale, LineElement, PointElement, Tooltip,
} from 'chart.js'
import { Bar, Doughnut, Line } from 'react-chartjs-2'
import type { AllocationSlice, PerformancePoint } from '../api/types'
import { date, money, moneyShort, pct } from '../utils/format'

ChartJS.register(ArcElement, BarElement, CategoryScale, LinearScale, LineElement, PointElement, Tooltip, Legend, Filler)

const PALETTE = ['#2563eb', '#16a34a', '#f59e0b', '#8b5cf6', '#0891b2', '#e11d48', '#64748b', '#84cc16', '#f97316', '#14b8a6']

/** Portfolio value over time. Includes a text summary for screen readers. */
export function ValueChart({ points, height = 260 }: { points: PerformancePoint[]; height?: number }) {
  if (points.length === 0) return <div className="state-box muted">No value snapshots recorded yet.</div>
  const first = points[0], last = points[points.length - 1]
  const summary = `Portfolio value from ${date(first.date)} (${money(first.value)}) to ${date(last.date)} (${money(last.value)}), ${points.length} snapshots.`
  return (
    <figure className="chart-figure" style={{ height }}>
      <Line
        aria-label={summary}
        role="img"
        data={{
          labels: points.map((p) => date(p.date)),
          datasets: [{
            label: 'Portfolio value', data: points.map((p) => p.value), borderColor: '#2563eb',
            backgroundColor: 'rgba(37,99,235,0.08)', fill: true, tension: 0.25, pointRadius: 3,
          }],
        }}
        options={{
          maintainAspectRatio: false,
          plugins: { legend: { display: false }, tooltip: { callbacks: { label: (c) => money(c.parsed.y) } } },
          scales: { y: { ticks: { callback: (v) => moneyShort(Number(v)) } } },
        }}
      />
      <figcaption className="sr-only">{summary}</figcaption>
    </figure>
  )
}

export function AllocationChart({ slices, height = 220 }: { slices: AllocationSlice[]; height?: number }) {
  if (slices.length === 0) return <div className="state-box muted">No holdings.</div>
  const summary = 'Allocation: ' + slices.map((s) => `${s.label} ${pct(s.weightPct, 1)}`).join(', ')
  return (
    <div className="allocation-block">
      <figure className="chart-figure doughnut" style={{ height }}>
        <Doughnut
          aria-label={summary}
          role="img"
          data={{
            labels: slices.map((s) => s.label),
            datasets: [{ data: slices.map((s) => s.value), backgroundColor: slices.map((_, i) => PALETTE[i % PALETTE.length]), borderWidth: 1 }],
          }}
          options={{
            maintainAspectRatio: false, cutout: '62%',
            plugins: { legend: { display: false }, tooltip: { callbacks: { label: (c) => `${c.label}: ${money(Number(c.raw))}` } } },
          }}
        />
        <figcaption className="sr-only">{summary}</figcaption>
      </figure>
      <ul className="legend-list">
        {slices.map((s, i) => (
          <li key={s.label}>
            <span className="allocation-label"><i className="dot" style={{ background: PALETTE[i % PALETTE.length] }} />{s.label}</span>
            <strong>{pct(s.weightPct, 1)}</strong>
          </li>
        ))}
      </ul>
    </div>
  )
}

/** Horizontal bars (e.g. P&L contribution per asset), green for positive, red for negative. */
export function ContributionBars({ labels, values, height = 240, format = money }: {
  labels: string[]; values: number[]; height?: number; format?: (v: number) => string
}) {
  if (labels.length === 0) return null
  return (
    <figure className="chart-figure" style={{ height }}>
      <Bar
        aria-label={labels.map((l, i) => `${l} ${format(values[i])}`).join(', ')}
        role="img"
        data={{ labels, datasets: [{ data: values, backgroundColor: values.map((v) => (v >= 0 ? '#16a34a' : '#e11d48')) }] }}
        options={{
          indexAxis: 'y', maintainAspectRatio: false,
          plugins: { legend: { display: false }, tooltip: { callbacks: { label: (c) => format(Number(c.raw)) } } },
          scales: { x: { ticks: { callback: (v) => moneyShort(Number(v)) } } },
        }}
      />
    </figure>
  )
}
