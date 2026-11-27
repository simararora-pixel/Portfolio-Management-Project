package com.finvest.backend.service;

import com.finvest.backend.common.Money;
import com.finvest.backend.domain.*;
import com.finvest.backend.repository.*;
import com.finvest.backend.security.AccessService;
import com.finvest.backend.web.dto.Dto.*;
import org.springframework.data.domain.PageRequest;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.*;
import java.util.stream.Collectors;

@Service
@Transactional(readOnly = true)
public class DashboardService {
    private final UserRepository users;
    private final AssetRepository assets;
    private final TradeRepository trades;
    private final AuditLogRepository auditLogs;
    private final RiskAlertRepository alerts;
    private final InvestmentRequestRepository requests;
    private final HoldingRepository holdings;
    private final PortfolioPerformanceRepository performance;
    private final AccessService access;
    private final ValuationService valuation;
    private final AnalyticsService analytics;

    public DashboardService(UserRepository users, AssetRepository assets, TradeRepository trades,
                            AuditLogRepository auditLogs, RiskAlertRepository alerts,
                            InvestmentRequestRepository requests, HoldingRepository holdings,
                            PortfolioPerformanceRepository performance, AccessService access,
                            ValuationService valuation, AnalyticsService analytics) {
        this.users = users;
        this.assets = assets;
        this.trades = trades;
        this.auditLogs = auditLogs;
        this.alerts = alerts;
        this.requests = requests;
        this.holdings = holdings;
        this.performance = performance;
        this.access = access;
        this.valuation = valuation;
        this.analytics = analytics;
    }

    public List<AlertView> alertViews(List<Portfolio> visible, String status) {
        if (visible.isEmpty()) return List.of();
        Map<Integer, String> names = visible.stream().collect(Collectors.toMap(Portfolio::getId, Portfolio::getName));
        return alerts.findForPortfolios(names.keySet(), status).stream().map(a -> Views.alert(a, names)).toList();
    }

    public AdminDashboard admin(User admin) {
        List<Portfolio> all = access.visiblePortfolios(admin);
        List<Integer> ids = all.stream().map(Portfolio::getId).toList();
        List<PortfolioSummary> sums = valuation.summaries(all);
        BigDecimal aum = sums.stream().map(PortfolioSummary::totalValue).reduce(BigDecimal.ZERO, BigDecimal::add);
        List<AlertView> open = alertViews(all, "OPEN");

        Map<Integer, String> names = new HashMap<>();
        users.findAll().forEach(u -> names.put(u.getId(), u.getName()));
        List<AuditView> recent = auditLogs.search(null, null, null, PageRequest.of(0, 10)).getContent().stream()
                .map(a -> Views.audit(a, names)).toList();

        List<String> dq = new ArrayList<>();
        for (PortfolioSummary s : sums) {
            if (s.storedValueMismatch()) {
                dq.add("Portfolio #" + s.id() + " (" + s.name() + "): stored total_value " + s.storedTotalValue()
                        + " differs from holdings x prices + cash = " + s.totalValue() + ".");
            }
            List<PortfolioPerformance> series = performance.findSeries(s.id());
            if (!series.isEmpty()) {
                BigDecimal last = series.get(series.size() - 1).getValue();
                if (s.totalValue().signum() > 0 && last.subtract(s.totalValue()).abs()
                        .divide(s.totalValue(), 4, RoundingMode.HALF_UP).compareTo(new BigDecimal("0.25")) > 0) {
                    dq.add("Portfolio #" + s.id() + ": latest performance snapshot (" + last + ") is more than 25% away from the current value ("
                            + s.totalValue() + "). History-based analytics for this portfolio may be misleading.");
                }
            }
            if (s.ownerId() != null && s.managerId() == null) {
                dq.add("Portfolio #" + s.id() + " (" + s.name() + ") has no assigned portfolio manager.");
            }
        }
        users.findByPasswordHashIsNull().forEach(u -> dq.add("User " + u.getEmail() + " has no password set and cannot sign in."));

        List<PortfolioSummary> review = sums.stream().filter(s -> s.openAlerts() > 0 || s.storedValueMismatch() || s.managerId() == null)
                .sorted(Comparator.comparing(PortfolioSummary::openAlerts).reversed()).limit(10).toList();

        return new AdminDashboard(users.count(), users.countByRole(Role.ADMIN), users.countByRole(Role.MANAGER),
                users.countByRole(Role.CLIENT), users.findAll().stream().filter(User::isActive).count(), all.size(),
                assets.count(), Money.of(aum), ids.isEmpty() ? 0 : requests.countPending(ids), open.size(),
                trades.findRecentAll(PageRequest.of(0, 8)).stream().map(Views::trade).toList(), recent,
                open.stream().limit(10).toList(), review, dq);
    }

    public ManagerDashboard manager(User manager) {
        List<Portfolio> mine = access.visiblePortfolios(manager);
        List<Integer> ids = mine.stream().map(Portfolio::getId).toList();
        List<PortfolioSummary> sums = valuation.summaries(mine);
        BigDecimal aum = sums.stream().map(PortfolioSummary::totalValue).reduce(BigDecimal.ZERO, BigDecimal::add);
        BigDecimal pnl = sums.stream().map(PortfolioSummary::unrealizedPnl).reduce(BigDecimal.ZERO, BigDecimal::add);
        Rankings r = analytics.rankings(mine, null, null, null, List.of());
        List<PortfolioRank> top = r.rows().stream()
                .sorted(Comparator.comparing((PortfolioRank x) -> x.unrealizedPnlPct() == null ? BigDecimal.valueOf(-1e9) : x.unrealizedPnlPct()).reversed())
                .limit(5).toList();
        List<RequestView> pending = ids.isEmpty() ? List.of()
                : requests.findForPortfolios(ids, "PENDING").stream().map(Views::request).limit(10).toList();
        List<Holding> hs = ids.isEmpty() ? List.of() : holdings.findByPortfolios(ids);
        BigDecimal cash = sums.stream().map(PortfolioSummary::cash).reduce(BigDecimal.ZERO, BigDecimal::add);
        return new ManagerDashboard(access.clientIdsOf(manager.getId()).size(), mine.size(), Money.of(aum), Money.of(pnl),
                ids.isEmpty() ? 0 : requests.countPending(ids), analytics.openAlertCount(ids), top, pending,
                alertViews(mine, "OPEN").stream().limit(10).toList(),
                ids.isEmpty() ? List.of() : trades.findRecent(ids, PageRequest.of(0, 8)).stream().map(Views::trade).toList(),
                valuation.allocationByType(hs, cash, aum));
    }

    public ClientDashboard client(User client) {
        List<Portfolio> mine = access.visiblePortfolios(client);
        List<Integer> ids = mine.stream().map(Portfolio::getId).toList();
        List<PortfolioSummary> sums = valuation.summaries(mine);
        BigDecimal total = sums.stream().map(PortfolioSummary::totalValue).reduce(BigDecimal.ZERO, BigDecimal::add);
        BigDecimal cash = sums.stream().map(PortfolioSummary::cash).reduce(BigDecimal.ZERO, BigDecimal::add);
        BigDecimal cost = sums.stream().map(PortfolioSummary::costBasis).reduce(BigDecimal.ZERO, BigDecimal::add);
        BigDecimal pnl = sums.stream().map(PortfolioSummary::unrealizedPnl).reduce(BigDecimal.ZERO, BigDecimal::add);
        List<Holding> hs = ids.isEmpty() ? List.of() : holdings.findByPortfolios(ids);
        String managerName = access.managerIdOf(client.getId()).flatMap(users::findById).map(User::getName).orElse(null);
        return new ClientDashboard(sums, Money.of(total), Money.of(cash), Money.of(cost), Money.of(pnl),
                cost.signum() == 0 ? null : Money.pct(pnl, cost).setScale(2, RoundingMode.HALF_UP),
                valuation.allocationByType(hs, cash, total), valuation.holdingViews(hs, total),
                ids.isEmpty() ? List.of() : trades.findRecent(ids, PageRequest.of(0, 8)).stream().map(Views::trade).toList(),
                ids.isEmpty() ? List.of() : requests.findForPortfolios(ids, null).stream().map(Views::request).limit(8).toList(),
                alertViews(mine, "OPEN"), managerName);
    }
}
