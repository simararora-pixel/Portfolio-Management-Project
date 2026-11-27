package com.finvest.backend.service;

import com.finvest.backend.common.Money;
import com.finvest.backend.domain.*;
import com.finvest.backend.repository.*;
import com.finvest.backend.web.dto.Dto.*;
import org.springframework.stereotype.Service;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.*;
import java.util.stream.Collectors;

/**
 * Live valuation. Never trusts the cached columns (portfolios.total_value,
 * holdings.current_value / return_percentage); always recomputes from
 * quantity x assets.current_price + available_cash.
 *
 *   market value      = sum(quantity x current price)
 *   total value       = market value + available cash
 *   cost basis        = sum(quantity x average price)   (holdings with unknown average price are excluded)
 *   unrealized P&L    = market value - cost basis       (same holdings)
 *   weight            = holding market value / total value (cash included)
 */
@Service
public class ValuationService {
    private static final BigDecimal HUNDRED = BigDecimal.valueOf(100);

    private final HoldingRepository holdings;
    private final ClientManagerAssignmentRepository assignments;
    private final UserRepository users;
    private final RiskAlertRepository alerts;
    private final TradeRepository trades;
    private final CashMovementRepository cash;

    public ValuationService(HoldingRepository holdings, ClientManagerAssignmentRepository assignments,
                            UserRepository users, RiskAlertRepository alerts, TradeRepository trades,
                            CashMovementRepository cash) {
        this.holdings = holdings;
        this.assignments = assignments;
        this.users = users;
        this.alerts = alerts;
        this.trades = trades;
        this.cash = cash;
    }

    /** Raw numbers for one portfolio. */
    public record Valuation(BigDecimal holdingsValue, BigDecimal cash, BigDecimal totalValue,
                            BigDecimal costBasis, BigDecimal unrealizedPnl, BigDecimal unrealizedPnlPct) {}

    public Valuation value(Portfolio p, List<Holding> hs) {
        BigDecimal mv = BigDecimal.ZERO, cost = BigDecimal.ZERO, mvWithCost = BigDecimal.ZERO;
        for (Holding h : hs) {
            BigDecimal v = marketValue(h);
            mv = mv.add(v);
            if (h.getAveragePrice() != null) {
                cost = cost.add(h.getAveragePrice().multiply(BigDecimal.valueOf(h.getQuantity())));
                mvWithCost = mvWithCost.add(v);
            }
        }
        BigDecimal c = p.getAvailableCash();
        BigDecimal unrealized = mvWithCost.subtract(cost);
        return new Valuation(Money.of(mv), Money.of(c), Money.of(mv.add(c)), Money.of(cost), Money.of(unrealized),
                cost.signum() == 0 ? null : Money.pct(unrealized, cost).setScale(2, RoundingMode.HALF_UP));
    }

    public static BigDecimal marketValue(Holding h) {
        return h.getAsset().getCurrentPrice().multiply(BigDecimal.valueOf(h.getQuantity()));
    }

    public List<Holding> holdingsOf(Integer portfolioId) {
        return holdings.findByPortfolio(portfolioId);
    }

    public PortfolioSummary summary(Portfolio p) {
        return summaries(List.of(p)).get(0);
    }

    /** Batch version: 3-4 queries no matter how many portfolios. */
    public List<PortfolioSummary> summaries(List<Portfolio> ps) {
        if (ps.isEmpty()) return List.of();
        List<Integer> ids = ps.stream().map(Portfolio::getId).toList();
        Map<Integer, List<Holding>> byPortfolio = holdings.findByPortfolios(ids).stream()
                .collect(Collectors.groupingBy(h -> h.getPortfolio().getId()));
        Map<Integer, Long> openAlerts = alerts.findForPortfolios(ids, "OPEN").stream()
                .collect(Collectors.groupingBy(RiskAlert::getPortfolioId, Collectors.counting()));

        Set<Integer> ownerIds = ps.stream().filter(p -> p.getOwner() != null).map(p -> p.getOwner().getId())
                .collect(Collectors.toSet());
        Map<Integer, Integer> managerOf = new HashMap<>();
        assignments.findAllById(ownerIds).forEach(a -> managerOf.put(a.getClientId(), a.getManagerId()));
        Map<Integer, String> managerNames = new HashMap<>();
        users.findAllById(new HashSet<>(managerOf.values())).forEach(u -> managerNames.put(u.getId(), u.getName()));

        List<PortfolioSummary> out = new ArrayList<>();
        for (Portfolio p : ps) {
            List<Holding> hs = byPortfolio.getOrDefault(p.getId(), List.of());
            Valuation v = value(p, hs);
            Integer ownerId = p.getOwner() == null ? null : p.getOwner().getId();
            Integer managerId = ownerId == null ? null : managerOf.get(ownerId);
            BigDecimal stored = p.getTotalValue();
            boolean mismatch = stored != null && stored.subtract(v.totalValue()).abs().compareTo(BigDecimal.ONE) > 0;
            out.add(new PortfolioSummary(p.getId(), p.getName(), ownerId,
                    p.getOwner() == null ? null : p.getOwner().getName(), managerId,
                    managerId == null ? null : managerNames.get(managerId),
                    v.holdingsValue(), v.cash(), v.totalValue(), v.costBasis(), v.unrealizedPnl(),
                    v.unrealizedPnlPct(), hs.size(), Money.of(stored), mismatch, p.getCreatedAt(),
                    openAlerts.getOrDefault(p.getId(), 0L)));
        }
        return out;
    }

    public List<HoldingView> holdingViews(List<Holding> hs, BigDecimal totalValue) {
        List<HoldingView> out = new ArrayList<>();
        for (Holding h : hs) {
            Asset a = h.getAsset();
            BigDecimal mv = marketValue(h);
            BigDecimal cost = h.getAveragePrice() == null ? null
                    : h.getAveragePrice().multiply(BigDecimal.valueOf(h.getQuantity()));
            BigDecimal pnl = cost == null ? null : mv.subtract(cost);
            BigDecimal ret = h.getAveragePrice() == null || h.getAveragePrice().signum() == 0 ? null
                    : Money.pct(a.getCurrentPrice().subtract(h.getAveragePrice()), h.getAveragePrice())
                    .setScale(2, RoundingMode.HALF_UP);
            BigDecimal w = totalValue.signum() == 0 ? null : Money.pct(mv, totalValue).setScale(2, RoundingMode.HALF_UP);
            out.add(new HoldingView(h.getId(), a.getId(), a.getTicker(), a.getName(), a.getAssetType(),
                    h.getQuantity(), Money.of(h.getAveragePrice()), Money.of(a.getCurrentPrice()), Money.of(mv),
                    Money.of(cost), Money.of(pnl), ret, w));
        }
        out.sort(Comparator.comparing(HoldingView::marketValue).reversed());
        return out;
    }

    public List<AllocationSlice> allocationByAsset(List<Holding> hs, BigDecimal cashValue, BigDecimal total) {
        List<AllocationSlice> out = new ArrayList<>();
        for (Holding h : hs) {
            BigDecimal mv = marketValue(h);
            out.add(new AllocationSlice(h.getAsset().getTicker(), Money.of(mv), weight(mv, total)));
        }
        out.sort(Comparator.comparing(AllocationSlice::value).reversed());
        if (cashValue.signum() > 0) out.add(new AllocationSlice("Cash", Money.of(cashValue), weight(cashValue, total)));
        return out;
    }

    public List<AllocationSlice> allocationByType(List<Holding> hs, BigDecimal cashValue, BigDecimal total) {
        Map<String, BigDecimal> byType = new TreeMap<>();
        for (Holding h : hs) byType.merge(h.getAsset().getAssetType(), marketValue(h), BigDecimal::add);
        List<AllocationSlice> out = new ArrayList<>();
        byType.forEach((t, v) -> out.add(new AllocationSlice(t, Money.of(v), weight(v, total))));
        out.sort(Comparator.comparing(AllocationSlice::value).reversed());
        if (cashValue.signum() > 0) out.add(new AllocationSlice("Cash", Money.of(cashValue), weight(cashValue, total)));
        return out;
    }

    private static BigDecimal weight(BigDecimal v, BigDecimal total) {
        return total.signum() == 0 ? BigDecimal.ZERO : v.multiply(HUNDRED).divide(total, 2, RoundingMode.HALF_UP);
    }

    public PortfolioDetail detail(Portfolio p) {
        List<Holding> hs = holdingsOf(p.getId());
        PortfolioSummary s = summary(p);
        BigDecimal realized = trades.findAllByPortfolio(p.getId()).stream()
                .map(Trade::getRealizedPnl).filter(Objects::nonNull).reduce(BigDecimal.ZERO, BigDecimal::add);
        BigDecimal net = BigDecimal.ZERO;
        for (CashMovement m : cash.findByPortfolioIdOrderByCreatedAtAsc(p.getId())) {
            net = "DEPOSIT".equals(m.getType()) ? net.add(m.getAmount()) : net.subtract(m.getAmount());
        }
        List<String> notes = new ArrayList<>();
        if (s.storedValueMismatch()) {
            notes.add("The stored total_value (" + s.storedTotalValue() + ") does not equal holdings x current prices + cash ("
                    + s.totalValue() + "). FinVest shows the recomputed figure; the stored column is refreshed on the next trade.");
        }
        if (hs.stream().anyMatch(h -> h.getAveragePrice() == null)) {
            notes.add("Some holdings have no average purchase price, so they are excluded from cost basis and P&L.");
        }
        return new PortfolioDetail(s, holdingViews(hs, s.totalValue()),
                allocationByAsset(hs, s.cash(), s.totalValue()), allocationByType(hs, s.cash(), s.totalValue()),
                Money.of(realized), Money.of(net), notes);
    }

    /** Refresh the cached columns after the app changes a portfolio. */
    public void refreshCaches(Portfolio p) {
        List<Holding> hs = holdingsOf(p.getId());
        for (Holding h : hs) {
            h.setCurrentValue(Money.of(marketValue(h)));
            if (h.getAveragePrice() != null && h.getAveragePrice().signum() != 0) {
                h.setReturnPercentage(Money.pct(h.getAsset().getCurrentPrice().subtract(h.getAveragePrice()),
                        h.getAveragePrice()).setScale(2, RoundingMode.HALF_UP));
            }
        }
        p.setTotalValue(value(p, hs).totalValue());
    }
}
