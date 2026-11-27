package com.finvest.backend.service;

import com.finvest.backend.common.Money;
import com.finvest.backend.domain.*;
import com.finvest.backend.web.dto.Dto.*;

import java.math.BigDecimal;
import java.util.Map;

/** Entity -> response mapping in one place. */
public final class Views {
    private Views() {
    }

    public static UserView user(User u, Integer managerId, String managerName) {
        return new UserView(u.getId(), u.getName(), u.getEmail(), u.getRole(), u.getRole().dbValue(), u.isActive(),
                u.getPhone(), u.getCreatedAt(), u.getLastLoginAt(), managerId, managerName, u.getPasswordHash() != null);
    }

    public static TradeView trade(Trade t) {
        BigDecimal amount = Money.of(t.getPrice().multiply(BigDecimal.valueOf(t.getQuantity())));
        return new TradeView(t.getId(), t.getPortfolio().getId(), t.getPortfolio().getName(), t.getType(),
                t.getAsset().getId(), t.getAsset().getTicker(), t.getAsset().getName(), t.getQuantity(),
                Money.of(t.getPrice()), amount, Money.of(t.getRealizedPnl()), t.getDate(),
                t.getExecutedBy() == null ? null : t.getExecutedBy().getName(), t.getNote());
    }

    public static CashMovementView cash(CashMovement m) {
        return new CashMovementView(m.getId(), m.getType(), m.getAmount(), m.getNote(), m.getCreatedAt());
    }

    public static RequestView request(InvestmentRequest r) {
        Asset a = r.getAsset();
        BigDecimal est = a != null && r.getQuantity() != null
                ? Money.of(a.getCurrentPrice().multiply(BigDecimal.valueOf(r.getQuantity()))) : r.getAmount();
        return new RequestView(r.getId(), r.getPortfolio().getId(), r.getPortfolio().getName(),
                r.getPortfolio().getOwner() == null ? null : r.getPortfolio().getOwner().getId(),
                r.getPortfolio().getOwner() == null ? null : r.getPortfolio().getOwner().getName(),
                r.getType(), a == null ? null : a.getId(), a == null ? null : a.getTicker(),
                a == null ? null : a.getName(), r.getQuantity(), r.getAmount(), est, r.getClientNote(), r.getStatus(),
                r.getDecidedBy() == null ? null : r.getDecidedBy().getName(), r.getDecisionReason(),
                r.getTransactionId(), r.getCreatedAt(), r.getDecidedAt());
    }

    public static AlertView alert(RiskAlert a, Map<Integer, String> portfolioNames) {
        return new AlertView(a.getId(), a.getPortfolioId(), portfolioNames.get(a.getPortfolioId()), a.getMetric(),
                RiskService.LABELS.get(a.getMetric()), a.getObservedValue(), a.getThreshold(), a.getSeverity(),
                a.getMessage(), a.getStatus(), a.getCreatedAt(), a.getLastCheckedAt(), a.getResolvedAt());
    }

    public static AuditView audit(AuditLog a, Map<Integer, String> userNames) {
        return new AuditView(a.getId(), a.getActorId(), a.getActorId() == null ? "system" : userNames.get(a.getActorId()),
                a.getAction(), a.getEntityType(), a.getEntityId(), a.getDetails(), a.getCreatedAt());
    }

    public static NotificationView notification(Notification n) {
        return new NotificationView(n.getId(), n.getMessage(), n.isRead(), n.getCreatedAt(), n.getCategory(), n.getLink());
    }

    public static AssetView asset(Asset a, long points) {
        return new AssetView(a.getId(), a.getName(), a.getTicker(), a.getAssetType(), Money.of(a.getCurrentPrice()), points);
    }
}
