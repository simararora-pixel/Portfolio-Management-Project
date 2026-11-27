package com.finvest.backend.service;

import com.finvest.backend.analytics.FinancialMath;
import com.finvest.backend.common.ApiException;
import com.finvest.backend.domain.*;
import com.finvest.backend.repository.*;
import com.finvest.backend.security.AccessService;
import com.finvest.backend.web.dto.Dto.*;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Service;
import org.springframework.transaction.PlatformTransactionManager;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.transaction.support.TransactionTemplate;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.*;

/**
 * Risk limits and alerts.
 *
 * Metrics (all computed from live data):
 *   MAX_SINGLE_ASSET_WEIGHT_PCT  largest holding / total value (incl. cash) x 100
 *   MAX_ASSET_TYPE_WEIGHT_PCT    largest asset class / total value x 100
 *   MAX_HHI                      Herfindahl index of holding weights (cash excluded)
 *   MAX_DRAWDOWN_PCT             from portfolio_performance snapshots
 *   MAX_VOLATILITY_ANNUAL_PCT    from portfolio_performance snapshots
 *   MAX_VAR_PCT                  historical VaR from snapshots
 *   MIN_CASH_PCT                 cash / total value x 100 (breach when BELOW threshold)
 *
 * A portfolio-specific limit overrides the platform default for the same metric.
 * De-duplication: at most one OPEN alert per (portfolio, metric) (enforced by a DB unique index).
 * A still-breaching metric just updates the open alert; when it recovers the alert is RESOLVED.
 * Notifications go out only when an alert is first opened.
 */
@Service
public class RiskService {
    private static final Logger log = LoggerFactory.getLogger(RiskService.class);

    public static final Map<String, String> LABELS = new LinkedHashMap<>();
    static {
        LABELS.put("MAX_SINGLE_ASSET_WEIGHT_PCT", "Largest single holding (% of portfolio)");
        LABELS.put("MAX_ASSET_TYPE_WEIGHT_PCT", "Largest asset class (% of portfolio)");
        LABELS.put("MAX_HHI", "Concentration (Herfindahl index)");
        LABELS.put("MAX_DRAWDOWN_PCT", "Maximum drawdown (%)");
        LABELS.put("MAX_VOLATILITY_ANNUAL_PCT", "Annualised volatility (%)");
        LABELS.put("MAX_VAR_PCT", "Historical Value at Risk (%)");
        LABELS.put("MIN_CASH_PCT", "Cash buffer (% of portfolio)");
    }

    private final RiskLimitRepository limits;
    private final RiskAlertRepository alerts;
    private final RiskAssessmentRepository assessments;
    private final PortfolioRepository portfolios;
    private final ValuationService valuation;
    private final AnalyticsService analytics;
    private final NotificationService notifications;
    private final AccessService access;
    private final AuditService audit;
    private final TransactionTemplate tx;

    public RiskService(RiskLimitRepository limits, RiskAlertRepository alerts, RiskAssessmentRepository assessments,
                       PortfolioRepository portfolios, ValuationService valuation, AnalyticsService analytics,
                       NotificationService notifications, AccessService access, AuditService audit,
                       PlatformTransactionManager txManager) {
        this.tx = new TransactionTemplate(txManager);
        this.limits = limits;
        this.alerts = alerts;
        this.assessments = assessments;
        this.portfolios = portfolios;
        this.valuation = valuation;
        this.analytics = analytics;
        this.notifications = notifications;
        this.access = access;
        this.audit = audit;
    }

    /** Effective limits for a portfolio: portfolio overrides first, then platform defaults. */
    public Map<String, RiskLimit> effectiveLimits(Integer portfolioId) {
        Map<String, RiskLimit> out = new LinkedHashMap<>();
        limits.findGlobal().stream().filter(RiskLimit::isActive).forEach(l -> out.put(l.getMetric(), l));
        limits.findForPortfolio(portfolioId).forEach(l -> {
            if (l.isActive()) out.put(l.getMetric(), l); else out.remove(l.getMetric());
        });
        return out;
    }

    /** Current metric values (null = not enough data). */
    public Map<String, Double> metrics(Portfolio p) {
        List<Holding> hs = valuation.holdingsOf(p.getId());
        ValuationService.Valuation v = valuation.value(p, hs);
        Map<String, Double> m = new HashMap<>();
        double total = v.totalValue().doubleValue();
        if (total > 0) {
            double maxAsset = hs.stream().mapToDouble(h -> ValuationService.marketValue(h).doubleValue()).max().orElse(0);
            Map<String, Double> byType = new HashMap<>();
            hs.forEach(h -> byType.merge(h.getAsset().getAssetType(), ValuationService.marketValue(h).doubleValue(), Double::sum));
            double maxType = byType.values().stream().mapToDouble(Double::doubleValue).max().orElse(0);
            m.put("MAX_SINGLE_ASSET_WEIGHT_PCT", round(maxAsset / total * 100));
            m.put("MAX_ASSET_TYPE_WEIGHT_PCT", round(maxType / total * 100));
            m.put("MIN_CASH_PCT", round(v.cash().doubleValue() / total * 100));
        }
        if (!hs.isEmpty()) {
            m.put("MAX_HHI", round(FinancialMath.herfindahl(
                    hs.stream().mapToDouble(h -> ValuationService.marketValue(h).doubleValue()).toArray())));
        }
        SeriesStats st = analytics.seriesStats(p.getId(), null, null, v.totalValue());
        if (st.maxDrawdownPct() != null) m.put("MAX_DRAWDOWN_PCT", st.maxDrawdownPct());
        if (st.annualizedVolatilityPct() != null) m.put("MAX_VOLATILITY_ANNUAL_PCT", st.annualizedVolatilityPct());
        if (st.varPct() != null) m.put("MAX_VAR_PCT", st.varPct());
        return m;
    }

    private static double round(double v) {
        return Math.round(v * 10000.0) / 10000.0;
    }

    private static boolean breached(String metric, double value, double threshold) {
        return metric.startsWith("MIN_") ? value < threshold : value > threshold;
    }

    /** Read-only evaluation (no alerts written). */
    @Transactional(readOnly = true)
    public RiskEvaluation evaluate(Portfolio p) {
        Map<String, Double> m = metrics(p);
        Map<String, RiskLimit> lim = effectiveLimits(p.getId());
        List<MetricCheck> checks = new ArrayList<>();
        for (String metric : LABELS.keySet()) {
            Double value = m.get(metric);
            RiskLimit l = lim.get(metric);
            String status;
            if (value == null) status = "NO_DATA";
            else if (l == null) status = "NO_LIMIT";
            else status = breached(metric, value, l.getThreshold().doubleValue()) ? "BREACH" : "OK";
            checks.add(new MetricCheck(metric, LABELS.get(metric), value, l == null ? null : l.getThreshold(),
                    l == null ? null : l.getSeverity(), status, explain(metric, value, l, status),
                    "BREACH".equals(status) ? recommend(metric) : null));
        }
        Score score = score(m);
        return new RiskEvaluation(p.getId(), p.getName(), checks, score.value, score.level, score.notes, LocalDateTime.now());
    }

    /** Evaluate and synchronise alerts (open new breaches, refresh ongoing ones, resolve recovered ones). */
    @Transactional
    public RiskEvaluation evaluateAndSync(Portfolio p) {
        RiskEvaluation e = evaluate(p);
        for (MetricCheck c : e.checks()) {
            Optional<RiskAlert> open = alerts.findOpen(p.getId(), c.metric());
            if ("BREACH".equals(c.status())) {
                if (open.isPresent()) {
                    RiskAlert a = open.get();
                    a.setObservedValue(BigDecimal.valueOf(c.value()));
                    a.setThreshold(c.threshold());
                    a.setSeverity(c.severity());
                    a.setLastCheckedAt(LocalDateTime.now());
                } else {
                    RiskAlert a = new RiskAlert();
                    a.setPortfolioId(p.getId());
                    a.setMetric(c.metric());
                    a.setObservedValue(BigDecimal.valueOf(c.value()));
                    a.setThreshold(c.threshold());
                    a.setSeverity(c.severity());
                    a.setMessage(c.explanation());
                    alerts.save(a);
                    String msg = "[" + c.severity() + "] " + p.getName() + ": " + c.explanation();
                    Integer ownerId = p.getOwner() == null ? null : p.getOwner().getId();
                    Optional<Integer> manager = ownerId == null ? Optional.empty() : access.managerIdOf(ownerId);
                    if (manager.isPresent()) notifications.notify(manager.get(), "RISK", msg, "/portfolios/" + p.getId());
                    else notifications.notifyAdmins("RISK", msg, "/portfolios/" + p.getId());
                    if ("HIGH".equals(c.severity()) && ownerId != null) {
                        notifications.notify(ownerId, "RISK", "Your portfolio " + p.getName()
                                + " needs a review: " + c.label().toLowerCase() + " is outside its limit. Your manager has been notified.",
                                "/portfolios/" + p.getId());
                    }
                }
            } else if (!"NO_DATA".equals(c.status()) && open.isPresent()) {
                RiskAlert a = open.get();
                a.setStatus("RESOLVED");
                a.setResolvedAt(LocalDateTime.now());
                a.setLastCheckedAt(LocalDateTime.now());
            }
        }
        return e;
    }

    /**
     * Safe wrapper used AFTER a trade/price change has committed: runs in its own transaction and
     * never lets a risk-evaluation problem turn a successful trade into an error.
     */
    public void evaluateQuietly(Integer portfolioId) {
        try {
            tx.executeWithoutResult(status -> portfolios.findWithOwner(portfolioId).ifPresent(this::evaluateAndSync));
        } catch (RuntimeException ex) {
            log.warn("Risk evaluation failed for portfolio {}: {}", portfolioId, ex.getMessage());
        }
    }

    @Scheduled(cron = "${finvest.risk.evaluation-cron}")
    public void scheduledEvaluation() {
        for (Portfolio p : portfolios.findAllWithOwner()) evaluateQuietly(p.getId());
    }

    private String explain(String metric, Double value, RiskLimit l, String status) {
        if (value == null) {
            return switch (metric) {
                case "MAX_DRAWDOWN_PCT", "MAX_VOLATILITY_ANNUAL_PCT" -> "Not enough value snapshots to measure this yet.";
                case "MAX_VAR_PCT" -> "Not enough return history for a historical VaR estimate.";
                default -> "Portfolio is empty.";
            };
        }
        String v = metric.equals("MAX_HHI") ? String.format("%.3f", value) : String.format("%.2f%%", value);
        if (l == null) return LABELS.get(metric) + " is " + v + " (no limit configured).";
        String t = metric.equals("MAX_HHI") ? String.format("%.3f", l.getThreshold().doubleValue())
                : String.format("%.2f%%", l.getThreshold().doubleValue());
        boolean min = metric.startsWith("MIN_");
        return LABELS.get(metric) + " is " + v + ("BREACH".equals(status)
                ? (min ? ", below the minimum of " : ", above the limit of ") + t + "."
                : (min ? ", at or above the minimum of " : ", within the limit of ") + t + ".");
    }

    private String recommend(String metric) {
        return switch (metric) {
            case "MAX_SINGLE_ASSET_WEIGHT_PCT" -> "Trim the largest position or add to other holdings; consider setting target weights and rebalancing.";
            case "MAX_ASSET_TYPE_WEIGHT_PCT" -> "Diversify into other asset classes (e.g. Gold, Bonds) in line with the client's risk profile.";
            case "MAX_HHI" -> "Spread capital across more holdings; an HHI near 1/N means equal weights across N holdings.";
            case "MAX_DRAWDOWN_PCT" -> "Review the positions driving the decline and confirm they still fit the client's objective.";
            case "MAX_VOLATILITY_ANNUAL_PCT" -> "Reduce exposure to the most volatile holdings or raise the cash/bond share.";
            case "MAX_VAR_PCT" -> "Downside risk is above tolerance: reduce position sizes or diversify.";
            case "MIN_CASH_PCT" -> "Raise cash (sell or ask the client to deposit) to keep the required buffer.";
            default -> "Review the portfolio.";
        };
    }

    // ------------------------------------------------------------- risk score (stored in risk_assessments)

    private record Score(Integer value, String level, List<String> notes) {}

    /**
     * Documented, simple 0-100 risk score (higher = riskier). Components are scaled to 0..1 and capped:
     *   concentration  = HHI / 0.5           weight 40
     *   volatility     = annual vol / 40%    weight 30
     *   drawdown       = max drawdown / 30%  weight 30
     * Missing components are dropped and the remaining weights re-normalised.
     * Level: 0-33 Low, 34-66 Moderate, 67-100 High.
     */
    private Score score(Map<String, Double> m) {
        List<String> notes = new ArrayList<>();
        double sum = 0, weights = 0;
        if (m.get("MAX_HHI") != null) {
            sum += 40 * Math.min(1, m.get("MAX_HHI") / 0.5);
            weights += 40;
        } else notes.add("concentration not available");
        if (m.get("MAX_VOLATILITY_ANNUAL_PCT") != null) {
            sum += 30 * Math.min(1, m.get("MAX_VOLATILITY_ANNUAL_PCT") / 40.0);
            weights += 30;
        } else notes.add("volatility not available (not enough history), score uses the remaining components");
        if (m.get("MAX_DRAWDOWN_PCT") != null) {
            sum += 30 * Math.min(1, m.get("MAX_DRAWDOWN_PCT") / 30.0);
            weights += 30;
        } else notes.add("drawdown not available");
        if (weights == 0) return new Score(null, null, notes);
        int s = (int) Math.round(sum / weights * 100);
        notes.add(0, "Score = 40% concentration (HHI/0.5) + 30% volatility (vol/40%) + 30% drawdown (MDD/30%), each capped at 1.");
        return new Score(s, s <= 33 ? "Low" : s <= 66 ? "Moderate" : "High", notes);
    }

    @Transactional
    public RiskAssessment recordAssessment(User actor, Portfolio p) {
        RiskEvaluation e = evaluateAndSync(p);
        if (e.riskScore() == null) throw ApiException.conflict("Portfolio has no holdings to assess");
        RiskAssessment a = new RiskAssessment();
        a.setPortfolio(p);
        a.setRiskScore(e.riskScore());
        a.setRiskLevel(e.riskLevel());
        a.setAssessmentDate(LocalDate.now());
        assessments.save(a);
        audit.log(actor, "RISK_ASSESSMENT_RECORDED", "portfolio", p.getId(), "score " + e.riskScore() + " (" + e.riskLevel() + ")");
        return a;
    }

    // ------------------------------------------------------------- limit configuration

    @Transactional
    public RiskLimit upsertLimit(User actor, LimitRequest req) {
        if (!LABELS.containsKey(req.metric())) throw ApiException.badRequest("Unknown metric " + req.metric());
        if (req.metric().equals("MAX_HHI") && req.threshold().compareTo(BigDecimal.ONE) > 0)
            throw ApiException.badRequest("HHI threshold must be between 0 and 1");
        if (!req.metric().equals("MAX_HHI") && req.threshold().compareTo(BigDecimal.valueOf(100)) > 0)
            throw ApiException.badRequest("Percentage thresholds must be between 0 and 100");
        RiskLimit l = (req.portfolioId() == null ? limits.findGlobalMetric(req.metric())
                : limits.findPortfolioMetric(req.portfolioId(), req.metric())).orElseGet(RiskLimit::new);
        l.setPortfolioId(req.portfolioId());
        l.setMetric(req.metric());
        l.setThreshold(req.threshold().setScale(4, RoundingMode.HALF_UP));
        l.setSeverity(req.severity());
        l.setActive(req.active() == null || req.active());
        l.setCreatedBy(actor.getId());
        limits.save(l);
        audit.log(actor, "RISK_LIMIT_SET", req.portfolioId() == null ? "platform" : "portfolio",
                req.portfolioId() == null ? "default" : req.portfolioId(),
                req.metric() + " = " + req.threshold() + " (" + req.severity() + ", active=" + l.isActive() + ")");
        return l;
    }

    @Transactional
    public void deleteOverride(User actor, Integer limitId) {
        RiskLimit l = limits.findById(limitId).orElseThrow(() -> ApiException.notFound("Limit"));
        if (l.getPortfolioId() == null) throw ApiException.badRequest("Platform defaults can be changed or deactivated, not deleted");
        limits.delete(l);
        audit.log(actor, "RISK_LIMIT_REMOVED", "portfolio", l.getPortfolioId(), l.getMetric());
    }

    public static LimitView toView(RiskLimit l) {
        return new LimitView(l.getId(), l.getPortfolioId(), l.getMetric(), LABELS.get(l.getMetric()), l.getThreshold(),
                l.getSeverity(), l.isActive(), l.getPortfolioId() == null ? "Platform default" : "Portfolio override");
    }
}
