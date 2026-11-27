package com.finvest.backend.web;

import com.finvest.backend.domain.Portfolio;
import com.finvest.backend.domain.Role;
import com.finvest.backend.domain.User;
import com.finvest.backend.repository.RiskLimitRepository;
import com.finvest.backend.security.AccessService;
import com.finvest.backend.security.CurrentUserService;
import com.finvest.backend.service.DashboardService;
import com.finvest.backend.service.RiskService;
import com.finvest.backend.web.dto.Dto.*;
import jakarta.validation.Valid;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

import java.util.ArrayList;
import java.util.List;

@RestController
@RequestMapping("/api/risk")
public class RiskController {
    private final CurrentUserService current;
    private final AccessService access;
    private final RiskService risk;
    private final RiskLimitRepository limits;
    private final DashboardService dashboards;

    public RiskController(CurrentUserService current, AccessService access, RiskService risk,
                          RiskLimitRepository limits, DashboardService dashboards) {
        this.current = current;
        this.access = access;
        this.risk = risk;
        this.limits = limits;
        this.dashboards = dashboards;
    }

    /** Read-only evaluation against current limits. */
    @GetMapping("/portfolios/{id}")
    public RiskEvaluation evaluate(@PathVariable Integer id) {
        return risk.evaluate(access.requireView(current.require(), id));
    }

    /** Evaluate AND open/resolve alerts. */
    @PostMapping("/portfolios/{id}/evaluate")
    @PreAuthorize("hasAnyRole('ADMIN','MANAGER')")
    public RiskEvaluation evaluateAndSync(@PathVariable Integer id) {
        return risk.evaluateAndSync(access.requireManage(current.require(), id));
    }

    @GetMapping("/alerts")
    public List<AlertView> alerts(@RequestParam(defaultValue = "OPEN") String status) {
        User me = current.require();
        return dashboards.alertViews(access.visiblePortfolios(me), "ALL".equalsIgnoreCase(status) ? null : status.toUpperCase());
    }

    @GetMapping("/limits")
    public List<LimitView> limits(@RequestParam(required = false) Integer portfolioId) {
        User me = current.require();
        List<LimitView> out = new ArrayList<>(limits.findGlobal().stream().map(RiskService::toView).toList());
        if (portfolioId != null) {
            access.requireView(me, portfolioId);
            out.addAll(limits.findForPortfolio(portfolioId).stream().map(RiskService::toView).toList());
        }
        return out;
    }

    /** Admins set platform defaults (portfolioId null) or overrides; managers set overrides for their portfolios. */
    @PutMapping("/limits")
    @PreAuthorize("hasAnyRole('ADMIN','MANAGER')")
    public LimitView upsert(@Valid @RequestBody LimitRequest req) {
        User me = current.require();
        if (req.portfolioId() == null && me.getRole() != Role.ADMIN) {
            throw com.finvest.backend.common.ApiException.forbidden("Only administrators can change platform-wide limits");
        }
        Portfolio p = req.portfolioId() == null ? null : access.requireManage(me, req.portfolioId());
        LimitView v = RiskService.toView(risk.upsertLimit(me, req));
        if (p != null) risk.evaluateQuietly(p.getId());
        else access.visiblePortfolios(me).forEach(x -> risk.evaluateQuietly(x.getId()));
        return v;
    }

    @DeleteMapping("/limits/{limitId}")
    @PreAuthorize("hasAnyRole('ADMIN','MANAGER')")
    public ResponseEntity<Void> deleteOverride(@PathVariable Integer limitId) {
        User me = current.require();
        Integer pid = limits.findById(limitId).map(l -> l.getPortfolioId()).orElse(null);
        if (pid != null) access.requireManage(me, pid);
        risk.deleteOverride(me, limitId);
        if (pid != null) risk.evaluateQuietly(pid);
        return ResponseEntity.noContent().build();
    }
}
