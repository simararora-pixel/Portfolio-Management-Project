import { jsPDF } from 'jspdf'
import autoTable from 'jspdf-autotable'
import type { StatementData } from '../api/types'

// jsPDF's built-in fonts have no ₹ glyph, so PDFs use "Rs".
const rs = (v: number | null | undefined) =>
  v === null || v === undefined ? '-' : 'Rs ' + v.toLocaleString('en-IN', { minimumFractionDigits: 2, maximumFractionDigits: 2 })
const p = (v: number | null | undefined, d = 2) => (v === null || v === undefined ? '-' : `${v.toFixed(d)}%`)
const d = (iso: string | null | undefined) => (iso ? new Date(iso).toLocaleDateString('en-IN') : '-')

type DocWithTable = jsPDF & { lastAutoTable?: { finalY: number } }

/** Portfolio statement PDF built from GET /api/reports/portfolios/{id}/statement. */
export function statementPdf(s: StatementData) {
  const doc = new jsPDF({ unit: 'pt', format: 'a4' }) as DocWithTable
  const sum = s.portfolio.summary
  const a = s.analytics
  const left = 40
  let y = 50

  doc.setFont('helvetica', 'bold').setFontSize(18).text('FinVest - Portfolio Statement', left, y)
  y += 20
  doc.setFont('helvetica', 'normal').setFontSize(10)
  doc.text(`${sum.name}  |  Client: ${sum.ownerName ?? '-'}  |  Manager: ${sum.managerName ?? '-'}`, left, y)
  y += 14
  doc.text(`Generated ${new Date(s.generatedAt).toLocaleString('en-IN')} for ${s.generatedFor}. All trading in FinVest is simulated.`, left, y)
  y += 10

  autoTable(doc, {
    startY: y + 10,
    head: [['Summary', '']],
    body: [
      ['Total value', rs(sum.totalValue)], ['Holdings value', rs(sum.holdingsValue)], ['Cash', rs(sum.cash)],
      ['Cost basis', rs(sum.costBasis)], ['Unrealized P&L', `${rs(sum.unrealizedPnl)} (${p(sum.unrealizedPnlPct)})`],
      ['Realized P&L (recorded sells)', rs(s.portfolio.realizedPnl)],
      ['Period return', a.series.periodReturnPct === null ? 'Not enough history' : p(a.series.periodReturnPct)],
      ['Annualised volatility', a.series.annualizedVolatilityPct === null ? 'Not enough history' : p(a.series.annualizedVolatilityPct)],
      ['Max drawdown', a.series.maxDrawdownPct === null ? 'Not enough history' : p(a.series.maxDrawdownPct)],
      ['Concentration (HHI)', a.hhi === null ? '-' : a.hhi.toFixed(3)],
    ],
    theme: 'grid', styles: { fontSize: 9 }, headStyles: { fillColor: [37, 99, 235] }, columnStyles: { 0: { cellWidth: 200 } },
  })

  autoTable(doc, {
    startY: (doc.lastAutoTable?.finalY ?? y) + 20,
    head: [['Ticker', 'Asset', 'Qty', 'Avg cost', 'Price', 'Market value', 'Unrealized P&L', 'Return', 'Weight']],
    body: s.portfolio.holdings.map((h) => [h.ticker, h.assetName, h.quantity, rs(h.averagePrice), rs(h.currentPrice), rs(h.marketValue), rs(h.unrealizedPnl), p(h.returnPct), p(h.weightPct, 1)]),
    theme: 'striped', styles: { fontSize: 8 }, headStyles: { fillColor: [16, 24, 39] },
  })

  autoTable(doc, {
    startY: (doc.lastAutoTable?.finalY ?? y) + 20,
    head: [['Date', 'Type', 'Ticker', 'Qty', 'Price', 'Amount', 'Realized P&L']],
    body: s.trades.length === 0 ? [['No trades in this period', '', '', '', '', '', '']]
      : s.trades.map((t) => [d(t.date), t.type, t.ticker, t.quantity, rs(t.price), rs(t.amount), rs(t.realizedPnl)]),
    theme: 'striped', styles: { fontSize: 8 }, headStyles: { fillColor: [16, 24, 39] },
  })

  const notes = [...a.series.notes, ...a.notes, ...s.portfolio.dataNotes]
  if (notes.length) {
    let ny = (doc.lastAutoTable?.finalY ?? y) + 24
    doc.setFont('helvetica', 'bold').setFontSize(10).text('Notes and data limitations', left, ny)
    doc.setFont('helvetica', 'normal').setFontSize(8)
    for (const n of notes) {
      const lines = doc.splitTextToSize('- ' + n.replace(/₹/g, 'Rs '), 515)
      ny += 12
      if (ny > 790) { doc.addPage(); ny = 50 }
      doc.text(lines, left, ny)
      ny += (lines.length - 1) * 10
    }
  }
  doc.setFontSize(7).text('Past performance does not guarantee future results. Figures are based on recorded data only.', left, 820)
  doc.save(`finvest-statement-${sum.id}-${new Date().toISOString().slice(0, 10)}.pdf`)
}
