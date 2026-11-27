package com.finvest.backend.web;

import com.finvest.backend.domain.Portfolio;
import com.finvest.backend.domain.User;
import com.finvest.backend.repository.CashMovementRepository;
import com.finvest.backend.repository.TradeRepository;
import com.finvest.backend.security.AccessService;
import com.finvest.backend.security.CurrentUserService;
import com.finvest.backend.service.*;
import com.finvest.backend.web.dto.Dto.*;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.bind.annotation.*;

import java.nio.charset.StandardCharsets;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;

/** CSV exports, and the JSON payload the frontend turns into a PDF statement. */
@RestController
@RequestMapping("/api/reports")
public class ReportController {
    private final CurrentUserService current;
    private final AccessService access;
    private final ValuationService valuation;
    private final AnalyticsService analytics;
    private final RiskService risk;
    private final ReportService reports;
    private final TradeRepository trades;
    private final CashMovementRepository cash;
    private final AuditService audit;

    public ReportController(CurrentUserService current, AccessService access, ValuationService valuation,
                            AnalyticsService analytics, RiskService risk, ReportService reports,
                            TradeRepository trades, CashMovementRepository cash, AuditService audit) {
        this.current = current;
        this.access = access;
        this.valuation = valuation;
        this.analytics = analytics;
        this.risk = risk;
        this.reports = reports;
        this.trades = trades;
        this.cash = cash;
        this.audit = audit;
    }

    private static ResponseEntity<byte[]> csv(String filename, String body) {
        byte[] bom = {(byte) 0xEF, (byte) 0xBB, (byte) 0xBF}; // so Excel opens UTF-8 (Rs, names) correctly
        byte[] content = body.getBytes(StandardCharsets.UTF_8);
        byte[] out = new byte[bom.length + content.length];
        System.arraycopy(bom, 0, out, 0, bom.length);
        System.arraycopy(content, 0, out, bom.length, content.length);
        return ResponseEntity.ok()
                .header(HttpHeaders.CONTENT_DISPOSITION, "attachment; filename=\"" + filename + "\"")
                .contentType(new MediaType("text", "csv", StandardCharsets.UTF_8))
                .body(out);
    }

    private static String slug(Portfolio p) {
        return "portfolio-" + p.getId() + "-" + LocalDate.now();
    }

    @GetMapping("/portfolios/{id}/holdings.csv")
    @Transactional(readOnly = true)
    public ResponseEntity<byte[]> holdings(@PathVariable Integer id) {
        Portfolio p = access.requireView(current.require(), id);
        return csv(slug(p) + "-holdings.csv", reports.holdingsCsv(valuation.detail(p)));
    }

    @GetMapping("/portfolios/{id}/transactions.csv")
    @Transactional(readOnly = true)
    public ResponseEntity<byte[]> transactions(@PathVariable Integer id) {
        Portfolio p = access.requireView(current.require(), id);
        return csv(slug(p) + "-transactions.csv", reports.tradesCsv(trades.findAllByPortfolio(id).stream().map(Views::trade).toList()));
    }

    @GetMapping("/portfolios/{id}/performance.csv")
    public ResponseEntity<byte[]> performance(@PathVariable Integer id) {
        Portfolio p = access.requireView(current.require(), id);
        return csv(slug(p) + "-performance.csv", reports.performanceCsv(analytics.values(id, null, null)));
    }

    @GetMapping("/portfolios/{id}/risk.csv")
    public ResponseEntity<byte[]> risk(@PathVariable Integer id) {
        Portfolio p = access.requireView(current.require(), id);
        return csv(slug(p) + "-risk.csv", reports.riskCsv(risk.evaluate(p)));
    }

    @GetMapping("/portfolios/{id}/statement")
    @Transactional(readOnly = true)
    public StatementData statement(@PathVariable Integer id,
                                   @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate from,
                                   @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate to) {
        User me = current.require();
        Portfolio p = access.requireView(me, id);
        List<TradeView> t = trades.findAllByPortfolio(id).stream().map(Views::trade)
                .filter(x -> (from == null || !x.date().toLocalDate().isBefore(from)) && (to == null || !x.date().toLocalDate().isAfter(to)))
                .toList();
        return new StatementData(valuation.detail(p), analytics.portfolio(p, from, to), t,
                cash.findByPortfolioIdOrderByCreatedAtAsc(id).stream().map(Views::cash).toList(),
                LocalDateTime.now(), me.getName());
    }

    @GetMapping("/admin/summary.csv")
    @PreAuthorize("hasRole('ADMIN')")
    @Transactional(readOnly = true)
    public ResponseEntity<byte[]> adminSummary() {
        User me = current.require();
        List<PortfolioSummary> rows = valuation.summaries(access.visiblePortfolios(me));
        audit.log(me, "REPORT_EXPORTED", "report", "admin-summary", rows.size() + " portfolios");
        return csv("finvest-admin-summary-" + LocalDate.now() + ".csv", reports.generic(
                "Portfolio ID,Portfolio,Client,Manager,Holdings value,Cash,Total value,Cost basis,Unrealized P&L,Unrealized %,Holdings,Open alerts,Stored total_value,Stored value mismatch",
                rows, s -> new Object[]{s.id(), s.name(), s.ownerName(), s.managerName(), s.holdingsValue(), s.cash(),
                        s.totalValue(), s.costBasis(), s.unrealizedPnl(), s.unrealizedPnlPct(), s.holdingsCount(),
                        s.openAlerts(), s.storedTotalValue(), s.storedValueMismatch()}));
    }
}
