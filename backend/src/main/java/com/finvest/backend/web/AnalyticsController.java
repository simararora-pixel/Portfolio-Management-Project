package com.finvest.backend.web;

import com.finvest.backend.domain.Portfolio;
import com.finvest.backend.domain.User;
import com.finvest.backend.security.AccessService;
import com.finvest.backend.security.CurrentUserService;
import com.finvest.backend.service.AnalyticsService;
import com.finvest.backend.service.DashboardService;
import com.finvest.backend.web.dto.Dto.*;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.web.bind.annotation.*;

import java.time.LocalDate;
import java.util.List;

/** All analytics are scoped to the portfolios the caller is allowed to see. */
@RestController
@RequestMapping("/api/analytics")
public class AnalyticsController {
    private final CurrentUserService current;
    private final AccessService access;
    private final AnalyticsService analytics;
    private final DashboardService dashboards;

    public AnalyticsController(CurrentUserService current, AccessService access, AnalyticsService analytics,
                               DashboardService dashboards) {
        this.current = current;
        this.access = access;
        this.analytics = analytics;
        this.dashboards = dashboards;
    }

    @GetMapping("/portfolios/{id}")
    public PortfolioAnalytics portfolio(@PathVariable Integer id,
                                        @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate from,
                                        @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate to) {
        return analytics.portfolio(access.requireView(current.require(), id), from, to);
    }

    @GetMapping("/assets")
    public AssetAnalytics assets(@RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate from,
                                 @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate to,
                                 @RequestParam(required = false) String assetType,
                                 @RequestParam(required = false) Integer portfolioId) {
        User me = current.require();
        List<Portfolio> scope = portfolioId == null ? access.visiblePortfolios(me) : List.of(access.requireView(me, portfolioId));
        return analytics.assets(scope, from, to, assetType);
    }

    @GetMapping("/rankings")
    public Rankings rankings(@RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate from,
                             @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate to,
                             @RequestParam(required = false) String assetType) {
        User me = current.require();
        List<Portfolio> visible = access.visiblePortfolios(me);
        return analytics.rankings(visible, from, to, assetType, dashboards.alertViews(visible, "OPEN"));
    }
}
