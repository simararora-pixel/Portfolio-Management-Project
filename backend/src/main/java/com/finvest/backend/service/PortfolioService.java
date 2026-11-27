package com.finvest.backend.service;

import com.finvest.backend.common.ApiException;
import com.finvest.backend.common.Money;
import com.finvest.backend.domain.*;
import com.finvest.backend.repository.*;
import com.finvest.backend.security.AccessService;
import com.finvest.backend.web.dto.Dto.*;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.LocalDate;
import java.util.List;

@Service
public class PortfolioService {
    private final PortfolioRepository portfolios;
    private final UserRepository users;
    private final PortfolioPerformanceRepository performance;
    private final AccessService access;
    private final TradingService trading;
    private final ValuationService valuation;
    private final AuditService audit;
    private final NotificationService notifications;

    public PortfolioService(PortfolioRepository portfolios, UserRepository users,
                            PortfolioPerformanceRepository performance, AccessService access, TradingService trading,
                            ValuationService valuation, AuditService audit, NotificationService notifications) {
        this.portfolios = portfolios;
        this.users = users;
        this.performance = performance;
        this.access = access;
        this.trading = trading;
        this.valuation = valuation;
        this.audit = audit;
        this.notifications = notifications;
    }

    @Transactional
    public PortfolioSummary create(User actor, CreatePortfolioRequest req) {
        access.requireClientAccess(actor, req.clientId());
        if (actor.getRole() == Role.CLIENT) throw ApiException.forbidden("Clients cannot open portfolios directly");
        User owner = users.findById(req.clientId()).orElseThrow(() -> ApiException.notFound("Client"));
        Portfolio p = new Portfolio();
        p.setOwner(owner);
        p.setName(req.name().trim());
        p.setAvailableCash(BigDecimal.ZERO);
        p.setTotalValue(BigDecimal.ZERO);
        portfolios.save(p);
        audit.log(actor, "PORTFOLIO_CREATED", "portfolio", p.getId(), p.getName() + " for " + owner.getEmail());
        if (req.initialCash() != null && req.initialCash().signum() > 0) {
            trading.moveCash(actor, p.getId(), "DEPOSIT", req.initialCash(), "Initial funding");
        }
        notifications.notify(owner.getId(), "PORTFOLIO", "A new portfolio was opened for you: " + p.getName(), "/portfolios/" + p.getId());
        return valuation.summary(portfolios.findWithOwner(p.getId()).orElseThrow());
    }

    @Transactional
    public PortfolioSummary update(User actor, Integer id, UpdatePortfolioRequest req) {
        Portfolio p = portfolios.findWithOwner(id).orElseThrow(() -> ApiException.notFound("Portfolio"));
        if (!access.canManage(actor, p)) throw ApiException.notFound("Portfolio");
        p.setName(req.name().trim());
        if (req.ownerId() != null && (p.getOwner() == null || !req.ownerId().equals(p.getOwner().getId()))) {
            if (actor.getRole() != Role.ADMIN) throw ApiException.forbidden("Only an administrator can transfer a portfolio");
            User owner = users.findById(req.ownerId()).orElseThrow(() -> ApiException.notFound("User"));
            if (owner.getRole() != Role.CLIENT) throw ApiException.badRequest("Portfolios can only be owned by clients");
            Integer previous = p.getOwner() == null ? null : p.getOwner().getId();
            p.setOwner(owner);
            audit.log(actor, "PORTFOLIO_TRANSFERRED", "portfolio", p.getId(), "owner " + previous + " -> " + owner.getId());
        }
        audit.log(actor, "PORTFOLIO_UPDATED", "portfolio", p.getId(), p.getName());
        return valuation.summary(p);
    }

    /**
     * Appends today's recomputed total value to portfolio_performance (the history used by analytics).
     * One snapshot per day; existing rows are never modified.
     */
    @Transactional
    public PerformancePoint snapshot(User actor, Integer id, boolean force) {
        Portfolio p = access.requireManage(actor, id);
        LocalDate today = LocalDate.now();
        if (performance.existsByPortfolioIdAndDate(p.getId(), today)) throw ApiException.conflict("A snapshot already exists for today");
        BigDecimal v = valuation.value(p, valuation.holdingsOf(p.getId())).totalValue();
        // Guard against appending a value that is wildly inconsistent with the existing history
        // (e.g. sample data whose stored values never matched the holdings). That would show up as a
        // fake crash or spike in returns, drawdown and VaR.
        List<PortfolioPerformance> series = performance.findSeries(p.getId());
        if (!force && !series.isEmpty()) {
            BigDecimal last = series.get(series.size() - 1).getValue();
            if (last.signum() > 0) {
                BigDecimal change = v.subtract(last).divide(last, 4, RoundingMode.HALF_UP).abs();
                if (change.compareTo(new BigDecimal("0.25")) > 0) {
                    throw ApiException.conflict("Today's value (" + Money.of(v) + ") differs from the last snapshot (" + last
                            + ") by more than 25%. If the old history does not match the holdings, recording this would show a fake gain/loss. "
                            + "Check the data first, or record anyway.");
                }
            }
        }
        PortfolioPerformance pp = new PortfolioPerformance();
        pp.setPortfolio(portfolios.getReferenceById(p.getId()));
        pp.setDate(today);
        pp.setValue(Money.of(v));
        performance.save(pp);
        audit.log(actor, "SNAPSHOT_RECORDED", "portfolio", p.getId(), today + " " + v);
        return new PerformancePoint(today, Money.of(v));
    }
}
