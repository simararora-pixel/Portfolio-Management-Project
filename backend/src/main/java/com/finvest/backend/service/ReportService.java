package com.finvest.backend.service;

import com.finvest.backend.web.dto.Dto.*;
import org.springframework.stereotype.Service;

import java.util.List;
import java.util.function.Function;

/** CSV builders. PDF statements are rendered in the browser from the JSON statement endpoint. */
@Service
public class ReportService {

    public String holdingsCsv(PortfolioDetail d) {
        StringBuilder sb = new StringBuilder("Ticker,Asset,Type,Quantity,Average price,Current price,Market value,Cost basis,Unrealized P&L,Return %,Weight %\n");
        for (HoldingView h : d.holdings()) {
            row(sb, h.ticker(), h.assetName(), h.assetType(), h.quantity(), h.averagePrice(), h.currentPrice(),
                    h.marketValue(), h.costBasis(), h.unrealizedPnl(), h.returnPct(), h.weightPct());
        }
        PortfolioSummary s = d.summary();
        row(sb, "CASH", "Available cash", "Cash", "", "", "", s.cash(), "", "", "", "");
        row(sb, "TOTAL", d.summary().name(), "", "", "", "", s.totalValue(), s.costBasis(), s.unrealizedPnl(), s.unrealizedPnlPct(), "100");
        return sb.toString();
    }

    public String tradesCsv(List<TradeView> trades) {
        StringBuilder sb = new StringBuilder("Date,Portfolio,Type,Ticker,Asset,Quantity,Price,Amount,Realized P&L,Executed by,Note\n");
        for (TradeView t : trades) {
            row(sb, t.date(), t.portfolioName(), t.type(), t.ticker(), t.assetName(), t.quantity(), t.price(), t.amount(),
                    t.realizedPnl(), t.executedBy(), t.note());
        }
        return sb.toString();
    }

    public String performanceCsv(List<PerformancePoint> pts) {
        StringBuilder sb = new StringBuilder("Date,Portfolio value\n");
        pts.forEach(p -> row(sb, p.date(), p.value()));
        return sb.toString();
    }

    public String riskCsv(RiskEvaluation e) {
        StringBuilder sb = new StringBuilder("Metric,Value,Limit,Severity,Status,Explanation,Recommendation\n");
        e.checks().forEach(c -> row(sb, c.label(), c.value(), c.threshold(), c.severity(), c.status(), c.explanation(), c.recommendation()));
        row(sb, "Risk score (0-100)", e.riskScore(), "", "", e.riskLevel(), String.join(" ", e.scoreNotes()), "");
        return sb.toString();
    }

    public <T> String generic(String header, List<T> rows, Function<T, Object[]> f) {
        StringBuilder sb = new StringBuilder(header).append('\n');
        rows.forEach(r -> row(sb, f.apply(r)));
        return sb.toString();
    }

    private static void row(StringBuilder sb, Object... cells) {
        for (int i = 0; i < cells.length; i++) {
            if (i > 0) sb.append(',');
            sb.append(esc(cells[i]));
        }
        sb.append('\n');
    }

    /** RFC 4180 quoting + neutralise spreadsheet formula injection (=, +, -, @ at the start). */
    static String esc(Object o) {
        if (o == null) return "";
        String s = String.valueOf(o);
        if (!s.isEmpty() && "=+@".indexOf(s.charAt(0)) >= 0) s = "'" + s;
        if (s.startsWith("-") && !s.matches("-[0-9.]+")) s = "'" + s;
        if (s.contains(",") || s.contains("\"") || s.contains("\n")) s = "\"" + s.replace("\"", "\"\"") + "\"";
        return s;
    }
}
