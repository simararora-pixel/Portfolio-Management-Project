package com.finvest.backend.service;

import com.finvest.backend.common.ApiException;
import com.finvest.backend.common.Money;
import com.finvest.backend.domain.*;
import com.finvest.backend.repository.*;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.LocalDateTime;

/**
 * Simulated order execution. Rules:
 *  - The execution price is ALWAYS assets.current_price read on the server; a client-sent price is never used.
 *  - The portfolio row is locked (SELECT ... FOR UPDATE) for the whole operation, so two concurrent
 *    trades cannot both spend the same cash.
 *  - Cash, holding, transaction row, audit row and cache refresh commit together or not at all.
 *  - Average price uses the weighted-average-cost method; a SELL records realized P&L at that cost.
 * Callers must already have checked that the actor may manage the portfolio.
 */
@Service
public class TradingService {
    private final PortfolioRepository portfolios;
    private final AssetRepository assets;
    private final HoldingRepository holdings;
    private final TradeRepository trades;
    private final CashMovementRepository cashMovements;
    private final ValuationService valuation;
    private final AuditService audit;
    private final SettingsService settings;

    public TradingService(PortfolioRepository portfolios, AssetRepository assets, HoldingRepository holdings,
                          TradeRepository trades, CashMovementRepository cashMovements, ValuationService valuation,
                          AuditService audit, SettingsService settings) {
        this.portfolios = portfolios;
        this.assets = assets;
        this.holdings = holdings;
        this.trades = trades;
        this.cashMovements = cashMovements;
        this.valuation = valuation;
        this.audit = audit;
        this.settings = settings;
    }

    @Transactional
    public Trade execute(User actor, Integer portfolioId, String type, Integer assetId, int quantity, String note) {
        if (!settings.tradingEnabled()) throw ApiException.conflict("Trading is currently disabled by the administrator");
        if (quantity <= 0) throw ApiException.badRequest("Quantity must be positive");
        Portfolio p = portfolios.lockById(portfolioId).orElseThrow(() -> ApiException.notFound("Portfolio"));
        Asset asset = assets.findById(assetId).orElseThrow(() -> ApiException.notFound("Asset"));
        BigDecimal price = asset.getCurrentPrice();
        BigDecimal qty = BigDecimal.valueOf(quantity);
        BigDecimal amount = Money.of(price.multiply(qty));
        Holding h = holdings.findOne(portfolioId, assetId).orElse(null);
        BigDecimal realized = null;

        if ("BUY".equals(type)) {
            if (p.getAvailableCash().compareTo(amount) < 0) {
                throw ApiException.conflict("Insufficient cash: buying " + quantity + " " + asset.getTicker() + " costs "
                        + amount + " but only " + Money.of(p.getAvailableCash()) + " is available");
            }
            if (h == null) {
                h = new Holding();
                h.setPortfolio(p);
                h.setAsset(asset);
                h.setQuantity(quantity);
                h.setAveragePrice(price);
            } else {
                BigDecimal oldQty = BigDecimal.valueOf(h.getQuantity());
                BigDecimal oldAvg = h.getAveragePrice() == null ? price : h.getAveragePrice();
                BigDecimal newQty = oldQty.add(qty);
                h.setAveragePrice(oldQty.multiply(oldAvg).add(qty.multiply(price)).divide(newQty, 2, RoundingMode.HALF_UP));
                h.setQuantity(h.getQuantity() + quantity);
            }
            holdings.save(h);
            p.setAvailableCash(p.getAvailableCash().subtract(amount));
        } else if ("SELL".equals(type)) {
            if (h == null || h.getQuantity() < quantity) {
                throw ApiException.conflict("Cannot sell " + quantity + " " + asset.getTicker() + ": the portfolio holds "
                        + (h == null ? 0 : h.getQuantity()));
            }
            if (h.getAveragePrice() != null) {
                realized = Money.of(price.subtract(h.getAveragePrice()).multiply(qty));
            }
            int remaining = h.getQuantity() - quantity;
            if (remaining == 0) {
                holdings.delete(h);
            } else {
                h.setQuantity(remaining);
            }
            p.setAvailableCash(p.getAvailableCash().add(amount));
        } else {
            throw ApiException.badRequest("Type must be BUY or SELL");
        }

        Trade t = new Trade();
        t.setPortfolio(p);
        t.setAsset(asset);
        t.setType(type);
        t.setQuantity(quantity);
        t.setPrice(price);
        t.setDate(LocalDateTime.now());
        t.setExecutedBy(actor);
        t.setNote(note);
        t.setRealizedPnl(realized);
        trades.save(t);
        holdings.flush();
        valuation.refreshCaches(p);
        audit.log(actor, "TRADE_" + type, "portfolio", p.getId(),
                type + " " + quantity + " " + asset.getTicker() + " @ " + price + " = " + amount
                        + (realized != null ? " (realized P&L " + realized + ")" : ""));
        return t;
    }

    @Transactional
    public CashMovement moveCash(User actor, Integer portfolioId, String type, BigDecimal amount, String note) {
        if (amount == null || amount.signum() <= 0) throw ApiException.badRequest("Amount must be positive");
        BigDecimal amt = Money.of(amount);
        Portfolio p = portfolios.lockById(portfolioId).orElseThrow(() -> ApiException.notFound("Portfolio"));
        if ("DEPOSIT".equals(type)) {
            p.setAvailableCash(p.getAvailableCash().add(amt));
        } else if ("WITHDRAW".equals(type)) {
            if (p.getAvailableCash().compareTo(amt) < 0) {
                throw ApiException.conflict("Insufficient cash: withdrawing " + amt + " but only "
                        + Money.of(p.getAvailableCash()) + " is available");
            }
            p.setAvailableCash(p.getAvailableCash().subtract(amt));
        } else {
            throw ApiException.badRequest("Type must be DEPOSIT or WITHDRAW");
        }
        CashMovement m = new CashMovement();
        m.setPortfolioId(p.getId());
        m.setType(type);
        m.setAmount(amt);
        m.setNote(note);
        m.setCreatedBy(actor.getId());
        cashMovements.save(m);
        valuation.refreshCaches(p);
        audit.log(actor, "CASH_" + type, "portfolio", p.getId(), type + " " + amt);
        return m;
    }
}
