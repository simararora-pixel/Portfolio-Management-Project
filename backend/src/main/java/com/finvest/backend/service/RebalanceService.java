package com.finvest.backend.service;

import com.finvest.backend.common.ApiException;
import com.finvest.backend.common.Money;
import com.finvest.backend.domain.*;
import com.finvest.backend.repository.*;
import com.finvest.backend.web.dto.Dto.*;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.LocalDateTime;
import java.util.*;

/**
 * Target-weight rebalancing.
 *   1. Manager sets target weights per asset (% of total portfolio value). Whatever is not
 *      allocated (100 - sum) is the cash target. Assets held but without a target are targeted at 0%.
 *   2. "Propose" computes, at current prices, the whole-share trades that move each holding
 *      towards its target: qty = trunc((target value - current value) / price). Sells come first
 *      so their proceeds fund the buys. The proposal is SAVED for review, nothing is traded.
 *   3. "Execute" runs every trade of the proposal in ONE transaction (all or nothing) and records
 *      the resulting allocation next to the original one.
 * Because shares are whole numbers, the result is close to, not exactly on, the targets.
 */
@Service
public class RebalanceService {
    private final TargetAllocationRepository targets;
    private final RebalanceProposalRepository proposals;
    private final AssetRepository assets;
    private final ValuationService valuation;
    private final TradingService trading;
    private final AuditService audit;
    private final PortfolioRepository portfolios;

    public RebalanceService(TargetAllocationRepository targets, RebalanceProposalRepository proposals,
                            AssetRepository assets, ValuationService valuation, TradingService trading,
                            AuditService audit, PortfolioRepository portfolios) {
        this.portfolios = portfolios;
        this.targets = targets;
        this.proposals = proposals;
        this.assets = assets;
        this.valuation = valuation;
        this.trading = trading;
        this.audit = audit;
    }

    @Transactional(readOnly = true)
    public List<TargetView> targets(Portfolio p) {
        List<Holding> hs = valuation.holdingsOf(p.getId());
        BigDecimal total = valuation.value(p, hs).totalValue();
        Map<Integer, BigDecimal> current = new HashMap<>();
        Map<Integer, Asset> assetById = new HashMap<>();
        for (Holding h : hs) {
            current.put(h.getAsset().getId(), ValuationService.marketValue(h));
            assetById.put(h.getAsset().getId(), h.getAsset());
        }
        Map<Integer, BigDecimal> tgt = new LinkedHashMap<>();
        targets.findByPortfolioId(p.getId()).forEach(t -> tgt.put(t.getAssetId(), t.getTargetWeightPct()));
        Set<Integer> ids = new LinkedHashSet<>(tgt.keySet());
        ids.addAll(current.keySet());
        List<TargetView> out = new ArrayList<>();
        for (Integer id : ids) {
            Asset a = assetById.computeIfAbsent(id, k -> assets.findById(k).orElse(null));
            if (a == null) continue;
            BigDecimal cw = total.signum() == 0 ? BigDecimal.ZERO
                    : current.getOrDefault(id, BigDecimal.ZERO).multiply(BigDecimal.valueOf(100)).divide(total, 2, RoundingMode.HALF_UP);
            BigDecimal tw = tgt.get(id);
            out.add(new TargetView(id, a.getTicker(), a.getName(), tw, cw, tw == null ? null : cw.subtract(tw)));
        }
        return out;
    }

    @Transactional
    public List<TargetView> saveTargets(User actor, Portfolio p, List<TargetItem> items) {
        BigDecimal sum = items.stream().map(TargetItem::targetWeightPct).reduce(BigDecimal.ZERO, BigDecimal::add);
        if (sum.compareTo(BigDecimal.valueOf(100)) > 0) throw ApiException.badRequest("Target weights add up to " + sum + "% (max 100%)");
        Set<Integer> seen = new HashSet<>();
        for (TargetItem i : items) {
            if (!seen.add(i.assetId())) throw ApiException.badRequest("Each asset can appear only once");
            if (!assets.existsById(i.assetId())) throw ApiException.notFound("Asset " + i.assetId());
        }
        targets.deleteForPortfolio(p.getId());
        targets.flush();
        for (TargetItem i : items) {
            targets.save(new TargetAllocation(p.getId(), i.assetId(), i.targetWeightPct().setScale(2, RoundingMode.HALF_UP), actor.getId()));
        }
        audit.log(actor, "TARGETS_SET", "portfolio", p.getId(), items.size() + " targets, total " + sum + "% (cash " + BigDecimal.valueOf(100).subtract(sum) + "%)");
        return targets(p);
    }

    @Transactional
    public ProposalView propose(User actor, Portfolio p) {
        List<TargetAllocation> tgt = targets.findByPortfolioId(p.getId());
        if (tgt.isEmpty()) throw ApiException.badRequest("Set target weights first");
        List<Holding> hs = valuation.holdingsOf(p.getId());
        BigDecimal total = valuation.value(p, hs).totalValue();
        Map<Integer, Integer> qtyHeld = new HashMap<>();
        hs.forEach(h -> qtyHeld.put(h.getAsset().getId(), h.getQuantity()));
        Map<Integer, BigDecimal> weights = new HashMap<>();
        tgt.forEach(t -> weights.put(t.getAssetId(), t.getTargetWeightPct()));
        hs.forEach(h -> weights.putIfAbsent(h.getAsset().getId(), BigDecimal.ZERO));

        List<ProposedTrade> sells = new ArrayList<>(), buys = new ArrayList<>();
        for (Map.Entry<Integer, BigDecimal> e : weights.entrySet()) {
            Asset a = assets.findById(e.getKey()).orElseThrow();
            BigDecimal price = a.getCurrentPrice();
            BigDecimal targetValue = total.multiply(e.getValue()).divide(BigDecimal.valueOf(100), 2, RoundingMode.HALF_UP);
            BigDecimal currentValue = price.multiply(BigDecimal.valueOf(qtyHeld.getOrDefault(a.getId(), 0)));
            int qty = targetValue.subtract(currentValue).divide(price, 0, RoundingMode.DOWN).intValue();
            if (qty > 0) buys.add(new ProposedTrade("BUY", a.getId(), a.getTicker(), qty, Money.of(price), Money.of(price.multiply(BigDecimal.valueOf(qty)))));
            if (qty < 0) sells.add(new ProposedTrade("SELL", a.getId(), a.getTicker(), -qty, Money.of(price), Money.of(price.multiply(BigDecimal.valueOf(-qty)))));
        }
        List<ProposedTrade> all = new ArrayList<>(sells);
        all.addAll(buys);
        if (all.isEmpty()) throw ApiException.conflict("The portfolio is already as close to its targets as whole shares allow");

        RebalanceProposal rp = new RebalanceProposal();
        rp.setPortfolioId(p.getId());
        rp.setCreatedBy(actor.getId());
        rp.setTradesSummary(encode(all));
        rp.setBeforeAllocation(allocationText(p.getId()));
        proposals.save(rp);
        audit.log(actor, "REBALANCE_PROPOSED", "portfolio", p.getId(), all.size() + " trades");
        return view(rp);
    }

    @Transactional
    public ProposalView execute(User actor, Portfolio p, Integer proposalId) {
        RebalanceProposal rp = proposals.findById(proposalId).orElseThrow(() -> ApiException.notFound("Proposal"));
        if (!rp.getPortfolioId().equals(p.getId())) throw ApiException.notFound("Proposal");
        if (!"PROPOSED".equals(rp.getStatus())) throw ApiException.conflict("Proposal is already " + rp.getStatus().toLowerCase());
        for (ProposedTrade t : decode(rp.getTradesSummary())) {
            trading.execute(actor, p.getId(), t.type(), t.assetId(), t.quantity(), "Rebalance proposal #" + rp.getId());
        }
        rp.setStatus("EXECUTED");
        rp.setExecutedAt(LocalDateTime.now());
        rp.setAfterAllocation(allocationText(p.getId()));
        audit.log(actor, "REBALANCE_EXECUTED", "portfolio", p.getId(), "proposal #" + rp.getId());
        return view(rp);
    }

    @Transactional
    public ProposalView discard(User actor, Portfolio p, Integer proposalId) {
        RebalanceProposal rp = proposals.findById(proposalId).orElseThrow(() -> ApiException.notFound("Proposal"));
        if (!rp.getPortfolioId().equals(p.getId())) throw ApiException.notFound("Proposal");
        if (!"PROPOSED".equals(rp.getStatus())) throw ApiException.conflict("Proposal is already " + rp.getStatus().toLowerCase());
        rp.setStatus("DISCARDED");
        audit.log(actor, "REBALANCE_DISCARDED", "portfolio", p.getId(), "proposal #" + rp.getId());
        return view(rp);
    }

    @Transactional(readOnly = true)
    public List<ProposalView> list(Portfolio p) {
        return proposals.findByPortfolioIdOrderByCreatedAtDesc(p.getId()).stream().map(this::view).toList();
    }

    /** Re-reads the portfolio inside the current transaction so cash reflects trades just executed. */
    private String allocationText(Integer portfolioId) {
        Portfolio p = portfolios.findById(portfolioId).orElseThrow();
        List<Holding> hs = valuation.holdingsOf(p.getId());
        ValuationService.Valuation v = valuation.value(p, hs);
        StringBuilder sb = new StringBuilder();
        for (AllocationSlice s : valuation.allocationByAsset(hs, v.cash(), v.totalValue())) {
            if (!sb.isEmpty()) sb.append(", ");
            sb.append(s.label()).append(' ').append(s.weightPct()).append('%');
        }
        return sb.isEmpty() ? "empty" : sb.toString();
    }

    private ProposalView view(RebalanceProposal rp) {
        return new ProposalView(rp.getId(), rp.getPortfolioId(), rp.getStatus(), decode(rp.getTradesSummary()),
                rp.getBeforeAllocation(), rp.getAfterAllocation(), rp.getCreatedAt(), rp.getExecutedAt());
    }

    private static String encode(List<ProposedTrade> trades) {
        StringBuilder sb = new StringBuilder();
        for (ProposedTrade t : trades) {
            sb.append(t.type()).append('|').append(t.assetId()).append('|').append(t.ticker()).append('|')
              .append(t.quantity()).append('|').append(t.estimatedPrice()).append('\n');
        }
        return sb.toString();
    }

    private static List<ProposedTrade> decode(String s) {
        List<ProposedTrade> out = new ArrayList<>();
        for (String line : s.split("\n")) {
            if (line.isBlank()) continue;
            String[] f = line.split("\\|");
            BigDecimal price = new BigDecimal(f[4]);
            int q = Integer.parseInt(f[3]);
            out.add(new ProposedTrade(f[0], Integer.valueOf(f[1]), f[2], q, price, Money.of(price.multiply(BigDecimal.valueOf(q)))));
        }
        return out;
    }
}
