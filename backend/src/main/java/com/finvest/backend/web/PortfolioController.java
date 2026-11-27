package com.finvest.backend.web;

import com.finvest.backend.common.PageResponse;
import com.finvest.backend.domain.*;
import com.finvest.backend.repository.CashMovementRepository;
import com.finvest.backend.repository.RiskAssessmentRepository;
import com.finvest.backend.repository.TradeRepository;
import com.finvest.backend.security.AccessService;
import com.finvest.backend.security.CurrentUserService;
import com.finvest.backend.service.*;
import com.finvest.backend.web.dto.Dto.*;
import jakarta.validation.Valid;
import org.springframework.data.domain.PageRequest;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.http.HttpStatus;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.bind.annotation.*;

import java.time.LocalDate;
import java.util.Comparator;
import java.util.List;

@RestController
@RequestMapping("/api/portfolios")
public class PortfolioController {
    private final CurrentUserService current;
    private final AccessService access;
    private final ValuationService valuation;
    private final PortfolioService portfolioService;
    private final TradingService trading;
    private final RiskService risk;
    private final RebalanceService rebalance;
    private final AnalyticsService analytics;
    private final TradeRepository trades;
    private final CashMovementRepository cash;
    private final RiskAssessmentRepository assessments;

    public PortfolioController(CurrentUserService current, AccessService access, ValuationService valuation,
                               PortfolioService portfolioService, TradingService trading, RiskService risk,
                               RebalanceService rebalance, AnalyticsService analytics, TradeRepository trades,
                               CashMovementRepository cash, RiskAssessmentRepository assessments) {
        this.current = current;
        this.access = access;
        this.valuation = valuation;
        this.portfolioService = portfolioService;
        this.trading = trading;
        this.risk = risk;
        this.rebalance = rebalance;
        this.analytics = analytics;
        this.trades = trades;
        this.cash = cash;
        this.assessments = assessments;
    }

    // ------------------------------------------------------------- read

    @GetMapping
    @Transactional(readOnly = true)
    public PageResponse<PortfolioSummary> list(@RequestParam(required = false) String q,
                                               @RequestParam(required = false) Integer clientId,
                                               @RequestParam(defaultValue = "name") String sort,
                                               @RequestParam(defaultValue = "0") int page,
                                               @RequestParam(defaultValue = "50") int size) {
        User me = current.require();
        String needle = q == null ? "" : q.toLowerCase().trim();
        List<PortfolioSummary> rows = valuation.summaries(access.visiblePortfolios(me)).stream()
                .filter(s -> clientId == null || clientId.equals(s.ownerId()))
                .filter(s -> needle.isEmpty() || s.name().toLowerCase().contains(needle)
                        || (s.ownerName() != null && s.ownerName().toLowerCase().contains(needle)))
                .sorted(switch (sort) {
                    case "value" -> Comparator.comparing(PortfolioSummary::totalValue).reversed();
                    case "pnl" -> Comparator.comparing(PortfolioSummary::unrealizedPnl).reversed();
                    case "alerts" -> Comparator.comparing(PortfolioSummary::openAlerts).reversed();
                    default -> Comparator.comparing(PortfolioSummary::name);
                })
                .toList();
        return PageResponse.ofList(rows, page, size);
    }

    @GetMapping("/{id}")
    @Transactional(readOnly = true)
    public PortfolioDetail detail(@PathVariable Integer id) {
        return valuation.detail(access.requireView(current.require(), id));
    }

    @GetMapping("/{id}/transactions")
    @Transactional(readOnly = true)
    public PageResponse<TradeView> transactions(@PathVariable Integer id, @RequestParam(defaultValue = "0") int page,
                                                @RequestParam(defaultValue = "20") int size) {
        access.requireView(current.require(), id);
        return PageResponse.of(trades.findByPortfolio(id, PageRequest.of(Math.max(0, page), Math.max(1, Math.min(size, 200)))),
                Views::trade);
    }

    @GetMapping("/{id}/cash-movements")
    public List<CashMovementView> cashMovements(@PathVariable Integer id) {
        access.requireView(current.require(), id);
        return cash.findByPortfolioIdOrderByCreatedAtAsc(id).stream().map(Views::cash).toList().reversed();
    }

    @GetMapping("/{id}/performance")
    public List<PerformancePoint> performance(@PathVariable Integer id,
                                              @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate from,
                                              @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate to) {
        access.requireView(current.require(), id);
        return analytics.values(id, from, to);
    }

    // ------------------------------------------------------------- manage

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    @PreAuthorize("hasAnyRole('ADMIN','MANAGER')")
    public PortfolioSummary create(@Valid @RequestBody CreatePortfolioRequest req) {
        return portfolioService.create(current.require(), req);
    }

    @PutMapping("/{id}")
    @PreAuthorize("hasAnyRole('ADMIN','MANAGER')")
    public PortfolioSummary update(@PathVariable Integer id, @Valid @RequestBody UpdatePortfolioRequest req) {
        return portfolioService.update(current.require(), id, req);
    }

    @PostMapping("/{id}/trades")
    @ResponseStatus(HttpStatus.CREATED)
    @PreAuthorize("hasAnyRole('ADMIN','MANAGER')")
    public TradeView trade(@PathVariable Integer id, @Valid @RequestBody TradeRequest req) {
        User me = current.require();
        access.requireManage(me, id);
        Trade t = trading.execute(me, id, req.type(), req.assetId(), req.quantity(), req.note());
        risk.evaluateQuietly(id);
        return Views.trade(t);
    }

    @PostMapping("/{id}/cash")
    @ResponseStatus(HttpStatus.CREATED)
    @PreAuthorize("hasAnyRole('ADMIN','MANAGER')")
    public CashMovementView moveCash(@PathVariable Integer id, @Valid @RequestBody CashRequest req) {
        User me = current.require();
        access.requireManage(me, id);
        CashMovement m = trading.moveCash(me, id, req.type(), req.amount(), req.note());
        risk.evaluateQuietly(id);
        return Views.cash(m);
    }

    @PostMapping("/{id}/snapshots")
    @ResponseStatus(HttpStatus.CREATED)
    @PreAuthorize("hasAnyRole('ADMIN','MANAGER')")
    public PerformancePoint snapshot(@PathVariable Integer id, @RequestParam(defaultValue = "false") boolean force) {
        PerformancePoint p = portfolioService.snapshot(current.require(), id, force);
        risk.evaluateQuietly(id);
        return p;
    }

    // ------------------------------------------------------------- risk assessments

    @GetMapping("/{id}/risk-assessments")
    public List<AssessmentView> assessments(@PathVariable Integer id) {
        access.requireView(current.require(), id);
        return assessments.findByPortfolio(id).stream()
                .map(a -> new AssessmentView(a.getId(), a.getRiskScore(), a.getRiskLevel(), a.getAssessmentDate())).toList();
    }

    @PostMapping("/{id}/risk-assessments")
    @ResponseStatus(HttpStatus.CREATED)
    @PreAuthorize("hasAnyRole('ADMIN','MANAGER')")
    public AssessmentView recordAssessment(@PathVariable Integer id) {
        User me = current.require();
        Portfolio p = access.requireManage(me, id);
        RiskAssessment a = risk.recordAssessment(me, p);
        return new AssessmentView(a.getId(), a.getRiskScore(), a.getRiskLevel(), a.getAssessmentDate());
    }

    // ------------------------------------------------------------- rebalancing

    @GetMapping("/{id}/targets")
    public List<TargetView> targets(@PathVariable Integer id) {
        return rebalance.targets(access.requireView(current.require(), id));
    }

    @PutMapping("/{id}/targets")
    @PreAuthorize("hasAnyRole('ADMIN','MANAGER')")
    public List<TargetView> saveTargets(@PathVariable Integer id, @Valid @RequestBody TargetsRequest req) {
        User me = current.require();
        return rebalance.saveTargets(me, access.requireManage(me, id), req.targets());
    }

    @GetMapping("/{id}/rebalance")
    public List<ProposalView> proposals(@PathVariable Integer id) {
        return rebalance.list(access.requireView(current.require(), id));
    }

    @PostMapping("/{id}/rebalance")
    @ResponseStatus(HttpStatus.CREATED)
    @PreAuthorize("hasAnyRole('ADMIN','MANAGER')")
    public ProposalView propose(@PathVariable Integer id) {
        User me = current.require();
        return rebalance.propose(me, access.requireManage(me, id));
    }

    @PostMapping("/{id}/rebalance/{proposalId}/execute")
    @PreAuthorize("hasAnyRole('ADMIN','MANAGER')")
    public ProposalView execute(@PathVariable Integer id, @PathVariable Integer proposalId) {
        User me = current.require();
        ProposalView v = rebalance.execute(me, access.requireManage(me, id), proposalId);
        risk.evaluateQuietly(id);
        return v;
    }

    @PostMapping("/{id}/rebalance/{proposalId}/discard")
    @PreAuthorize("hasAnyRole('ADMIN','MANAGER')")
    public ProposalView discard(@PathVariable Integer id, @PathVariable Integer proposalId) {
        User me = current.require();
        return rebalance.discard(me, access.requireManage(me, id), proposalId);
    }
}
