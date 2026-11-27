package com.finvest.backend.service;

import com.finvest.backend.common.ApiException;
import com.finvest.backend.domain.*;
import com.finvest.backend.repository.*;
import com.finvest.backend.security.AccessService;
import com.finvest.backend.web.dto.Dto.*;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.List;

/**
 * Client investment requests.
 *   CLIENT submits (BUY / SELL / DEPOSIT / WITHDRAW) on a portfolio they own  -> PENDING
 *   assigned MANAGER (or ADMIN) approves -> the trade/cash movement executes in the SAME
 *     transaction and the request becomes APPROVED with a link to it. If execution fails
 *     (e.g. not enough cash) nothing changes and the request stays PENDING.
 *   MANAGER/ADMIN rejects -> REJECTED, a reason is mandatory.
 *   CLIENT cancels own PENDING request -> CANCELLED.
 * Every decision is audited and notified.
 */
@Service
public class RequestService {
    private final InvestmentRequestRepository requests;
    private final AssetRepository assets;
    private final HoldingRepository holdings;
    private final AccessService access;
    private final TradingService trading;
    private final NotificationService notifications;
    private final AuditService audit;

    public RequestService(InvestmentRequestRepository requests, AssetRepository assets, HoldingRepository holdings,
                          AccessService access, TradingService trading, NotificationService notifications,
                          AuditService audit) {
        this.requests = requests;
        this.assets = assets;
        this.holdings = holdings;
        this.access = access;
        this.trading = trading;
        this.notifications = notifications;
        this.audit = audit;
    }

    @Transactional(readOnly = true)
    public List<RequestView> list(User user, String status, Integer portfolioId) {
        List<Integer> ids = portfolioId != null ? List.of(access.requireView(user, portfolioId).getId())
                : access.visiblePortfolios(user).stream().map(Portfolio::getId).toList();
        if (ids.isEmpty()) return List.of();
        return requests.findForPortfolios(ids, status == null || status.isBlank() ? null : status.toUpperCase())
                .stream().map(Views::request).toList();
    }

    @Transactional
    public RequestView create(User client, CreateInvestmentRequest req) {
        if (client.getRole() != Role.CLIENT) {
            throw ApiException.badRequest("Only clients submit requests. Managers trade directly from the portfolio page.");
        }
        Portfolio p = access.requireView(client, req.portfolioId());
        InvestmentRequest r = new InvestmentRequest();
        r.setPortfolio(p);
        r.setRequestedBy(client);
        r.setType(req.type());
        r.setClientNote(UserService.blankToNull(req.note()));
        switch (req.type()) {
            case "BUY", "SELL" -> {
                if (req.assetId() == null || req.quantity() == null)
                    throw ApiException.badRequest("Asset and quantity are required for " + req.type());
                Asset a = assets.findById(req.assetId()).orElseThrow(() -> ApiException.notFound("Asset"));
                if ("SELL".equals(req.type())) {
                    int held = holdings.findOne(p.getId(), a.getId()).map(Holding::getQuantity).orElse(0);
                    if (held < req.quantity())
                        throw ApiException.badRequest("You hold " + held + " " + a.getTicker() + " in this portfolio");
                }
                r.setAsset(a);
                r.setQuantity(req.quantity());
            }
            default -> {
                if (req.amount() == null) throw ApiException.badRequest("Amount is required for " + req.type());
                r.setAmount(req.amount());
            }
        }
        requests.save(r);
        audit.log(client, "REQUEST_SUBMITTED", "investment_request", r.getId(), describe(r));
        String msg = client.getName() + " submitted a " + req.type() + " request on " + p.getName() + ": " + describe(r);
        access.managerIdOf(client.getId()).ifPresentOrElse(
                m -> notifications.notify(m, "REQUEST", msg, "/requests"),
                () -> notifications.notifyAdmins("REQUEST", msg + " (client has no assigned manager)", "/requests"));
        return Views.request(r);
    }

    @Transactional
    public RequestView approve(User actor, Integer id, String reason) {
        InvestmentRequest r = pendingForDecision(actor, id);
        Portfolio p = r.getPortfolio();
        String note = "Request #" + r.getId();
        switch (r.getType()) {
            case "BUY", "SELL" -> {
                Trade t = trading.execute(actor, p.getId(), r.getType(), r.getAsset().getId(), r.getQuantity(), note);
                r.setTransactionId(t.getId());
            }
            default -> {
                CashMovement m = trading.moveCash(actor, p.getId(), r.getType(), r.getAmount(), note);
                r.setMovementId(m.getId());
            }
        }
        r.setStatus("APPROVED");
        r.setDecidedBy(actor);
        r.setDecisionReason(UserService.blankToNull(reason));
        r.setDecidedAt(LocalDateTime.now());
        audit.log(actor, "REQUEST_APPROVED", "investment_request", r.getId(), describe(r));
        notifications.notify(r.getRequestedBy().getId(), "REQUEST",
                "Approved and executed: " + describe(r) + " on " + p.getName(), "/requests");
        return Views.request(r);
    }

    @Transactional
    public RequestView reject(User actor, Integer id, String reason) {
        if (reason == null || reason.isBlank()) throw ApiException.badRequest("A reason is required to reject a request");
        InvestmentRequest r = pendingForDecision(actor, id);
        r.setStatus("REJECTED");
        r.setDecidedBy(actor);
        r.setDecisionReason(reason.trim());
        r.setDecidedAt(LocalDateTime.now());
        audit.log(actor, "REQUEST_REJECTED", "investment_request", r.getId(), describe(r) + " - " + reason.trim());
        notifications.notify(r.getRequestedBy().getId(), "REQUEST",
                "Rejected: " + describe(r) + ". Reason: " + reason.trim(), "/requests");
        return Views.request(r);
    }

    @Transactional
    public RequestView cancel(User client, Integer id) {
        InvestmentRequest r = requests.findById(id).orElseThrow(() -> ApiException.notFound("Request"));
        if (!r.getRequestedBy().getId().equals(client.getId())) throw ApiException.notFound("Request");
        if (!"PENDING".equals(r.getStatus())) throw ApiException.conflict("Only pending requests can be cancelled");
        r.setStatus("CANCELLED");
        r.setDecidedAt(LocalDateTime.now());
        audit.log(client, "REQUEST_CANCELLED", "investment_request", r.getId(), describe(r));
        return Views.request(r);
    }

    private InvestmentRequest pendingForDecision(User actor, Integer id) {
        InvestmentRequest r = requests.findById(id).orElseThrow(() -> ApiException.notFound("Request"));
        access.requireManage(actor, r.getPortfolio().getId());
        if (!"PENDING".equals(r.getStatus())) throw ApiException.conflict("This request is already " + r.getStatus().toLowerCase());
        return r;
    }

    private static String describe(InvestmentRequest r) {
        return switch (r.getType()) {
            case "BUY", "SELL" -> r.getType() + " " + r.getQuantity() + " " + r.getAsset().getTicker();
            default -> r.getType() + " Rs " + r.getAmount();
        };
    }
}
