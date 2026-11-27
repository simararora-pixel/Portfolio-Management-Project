package com.finvest.backend.service;

import com.finvest.backend.analytics.FinancialMath;
import com.finvest.backend.common.Money;
import com.finvest.backend.domain.*;
import com.finvest.backend.repository.*;
import com.finvest.backend.web.dto.Dto.*;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.temporal.ChronoUnit;
import java.util.*;
import java.util.stream.Collectors;

/**
 * Portfolio and asset analytics. Two kinds of numbers come out of here:
 *
 *  A) From CURRENT HOLDINGS (always available): value, P&L, allocation, HHI, attribution since purchase.
 *  B) From HISTORY (only when enough real data exists): period return, volatility, drawdown, VaR,
 *     Sharpe, beta, benchmark comparison, per-asset period performance.
 *
 * For (B) nothing is ever estimated or filled in: if data is missing the field is null and a
 * note explains what is needed.
 *
 * Portfolio return series = portfolio_performance snapshots. When deposits/withdrawals (cash_movements)
 * happen between two snapshots, returns are cash-flow adjusted:
 *     r_i = (V_i - netFlow_i) / V_(i-1) - 1        (flows assumed at period end)
 */
@Service
@Transactional(readOnly = true)
public class AnalyticsService {
    private static final int PRICE_LOOKBACK_DAYS = 7;

    private final PortfolioPerformanceRepository performance;
    private final CashMovementRepository cash;
    private final BenchmarkRepository benchmarks;
    private final BenchmarkPriceRepository benchmarkPrices;
    private final AssetPriceRepository assetPrices;
    private final AssetRepository assets;
    private final HoldingRepository holdingRepo;
    private final ValuationService valuation;
    private final SettingsService settings;
    private final RiskAlertRepository alerts;

    public AnalyticsService(PortfolioPerformanceRepository performance, CashMovementRepository cash,
                            BenchmarkRepository benchmarks, BenchmarkPriceRepository benchmarkPrices,
                            AssetPriceRepository assetPrices, AssetRepository assets, HoldingRepository holdingRepo,
                            ValuationService valuation, SettingsService settings, RiskAlertRepository alerts) {
        this.performance = performance;
        this.cash = cash;
        this.benchmarks = benchmarks;
        this.benchmarkPrices = benchmarkPrices;
        this.assetPrices = assetPrices;
        this.assets = assets;
        this.holdingRepo = holdingRepo;
        this.valuation = valuation;
        this.settings = settings;
        this.alerts = alerts;
    }

    // =========================================================== series statistics

    public List<PerformancePoint> values(Integer portfolioId, LocalDate from, LocalDate to) {
        return performance.findSeries(portfolioId).stream()
                .filter(p -> (from == null || !p.getDate().isBefore(from)) && (to == null || !p.getDate().isAfter(to)))
                .map(p -> new PerformancePoint(p.getDate(), Money.of(p.getValue())))
                .toList();
    }

    public SeriesStats seriesStats(Integer portfolioId, LocalDate from, LocalDate to, BigDecimal currentValue) {
        List<PerformancePoint> pts = values(portfolioId, from, to);
        List<String> notes = new ArrayList<>();
        int minVol = settings.getInt(SettingsService.MIN_OBS_VOL, 3);
        int minVar = settings.getInt(SettingsService.MIN_OBS_VAR, 20);
        double conf = settings.getDouble(SettingsService.VAR_CONFIDENCE, 0.95);
        int horizon = settings.getInt(SettingsService.VAR_HORIZON, 1);
        Optional<Double> rfPct = settings.getDouble(SettingsService.RISK_FREE);

        if (pts.size() < 2) {
            notes.add("Needs at least 2 value snapshots in the selected period (found " + pts.size()
                    + "). Record snapshots from the portfolio page to build history.");
            return new SeriesStats(from, to, pts.size(), 0, null, null, null, null, null, null, null, null,
                    conf, horizon, null, rfPct.orElse(null), null, null, null, null, false, notes);
        }

        LocalDate first = pts.get(0).date(), last = pts.get(pts.size() - 1).date();
        double[] v = pts.stream().mapToDouble(p -> p.value().doubleValue()).toArray();
        double[] flows = flowsBetweenSnapshots(portfolioId, pts);
        boolean adjusted = Arrays.stream(flows).anyMatch(f -> f != 0);
        double[] r = FinancialMath.timeWeightedReturns(v, flows);

        double[] gaps = new double[pts.size() - 1];
        for (int i = 1; i < pts.size(); i++) gaps[i - 1] = ChronoUnit.DAYS.between(pts.get(i - 1).date(), pts.get(i).date());
        double ppy = FinancialMath.periodsPerYearFromMedianGap(FinancialMath.median(gaps));
        String freq = FinancialMath.periodLabel(ppy);

        double periodReturn = FinancialMath.cumulativeReturn(r);
        double mdd = FinancialMath.maxDrawdown(FinancialMath.wealthIndex(r));

        Double volPeriod = null, volAnnual = null, sharpe = null, varPct = null;
        BigDecimal varAmount = null;
        if (r.length >= minVol) {
            volPeriod = Money.pct4(FinancialMath.sampleStdDev(r));
            volAnnual = Money.pct4(FinancialMath.annualizedVolatility(r, ppy));
            if (rfPct.isPresent()) {
                sharpe = Money.r4(FinancialMath.sharpeRatio(r, rfPct.get() / 100.0, ppy));
            } else {
                notes.add("Sharpe ratio not shown: set the risk-free rate in Admin > Settings.");
            }
        } else {
            notes.add("Volatility and Sharpe need at least " + minVol + " returns (have " + r.length + ").");
        }
        if (r.length >= minVar) {
            double var = FinancialMath.historicalVaR(r, conf, horizon);
            varPct = Money.pct4(var);
            BigDecimal base = currentValue != null ? currentValue : BigDecimal.valueOf(v[v.length - 1]);
            varAmount = Money.of(base.multiply(BigDecimal.valueOf(var)));
        } else {
            notes.add("Historical VaR needs at least " + minVar + " returns (have " + r.length
                    + "). With fewer points the tail estimate is not meaningful.");
        }
        if (r.length < 12) {
            notes.add("Only " + r.length + " " + freq + " returns: treat risk statistics as indicative, not reliable.");
        }
        if (adjusted) notes.add("Returns are adjusted for deposits/withdrawals between snapshots.");

        // ----- benchmark
        Double beta = null, benchReturn = null, excess = null;
        String benchName = null;
        Optional<Benchmark> bench = settings.getDouble(SettingsService.BENCHMARK)
                .flatMap(id -> benchmarks.findById(id.intValue()));
        if (bench.isPresent()) {
            benchName = bench.get().getName();
            List<BenchmarkPrice> bp = benchmarkPrices.findSeries(bench.get().getId());
            double[] aligned = new double[pts.size()];
            boolean ok = !bp.isEmpty();
            for (int i = 0; i < pts.size() && ok; i++) {
                Double c = closeOnOrBefore(bp.stream().map(b -> new PricePoint(b.getDate(), b.getClose())).toList(),
                        pts.get(i).date());
                if (c == null) ok = false; else aligned[i] = c;
            }
            if (ok) {
                double[] br = FinancialMath.simpleReturns(aligned);
                benchReturn = Money.pct4(FinancialMath.cumulativeReturn(br));
                excess = Money.r4(periodReturn * 100 - benchReturn);
                if (br.length >= minVol && br.length == r.length) beta = Money.r4(FinancialMath.beta(r, br));
            } else {
                notes.add(benchName + " prices do not cover every snapshot date: import benchmark history to compare.");
            }
        }

        return new SeriesStats(first, last, pts.size(), r.length, freq, ppy, Money.pct4(periodReturn), volAnnual,
                volPeriod, Money.pct4(mdd), varPct, varAmount, conf, horizon, sharpe, rfPct.orElse(null), beta,
                benchReturn, excess, benchName, adjusted, notes);
    }

    private double[] flowsBetweenSnapshots(Integer portfolioId, List<PerformancePoint> pts) {
        List<CashMovement> moves = cash.findByPortfolioIdOrderByCreatedAtAsc(portfolioId);
        double[] f = new double[pts.size()];
        if (moves.isEmpty()) return f;
        for (CashMovement m : moves) {
            LocalDate d = m.getCreatedAt().toLocalDate();
            double signed = ("DEPOSIT".equals(m.getType()) ? 1 : -1) * m.getAmount().doubleValue();
            for (int i = 1; i < pts.size(); i++) {
                if (d.isAfter(pts.get(i - 1).date()) && !d.isAfter(pts.get(i).date())) {
                    f[i] += signed;
                    break;
                }
            }
        }
        return f;
    }

    /** Latest close on or before the date, within PRICE_LOOKBACK_DAYS (weekends/holidays). */
    private static Double closeOnOrBefore(List<PricePoint> series, LocalDate date) {
        PricePoint best = null;
        for (PricePoint p : series) {
            if (!p.date().isAfter(date)) best = p; else break;
        }
        if (best == null || ChronoUnit.DAYS.between(best.date(), date) > PRICE_LOOKBACK_DAYS) return null;
        return best.close().doubleValue();
    }

    // =========================================================== portfolio analytics

    public PortfolioAnalytics portfolio(Portfolio p, LocalDate from, LocalDate to) {
        List<Holding> hs = valuation.holdingsOf(p.getId());
        PortfolioSummary s = valuation.summary(p);
        List<String> notes = new ArrayList<>();

        double[] w = hs.stream().mapToDouble(h -> ValuationService.marketValue(h).doubleValue()).toArray();
        Double hhi = hs.isEmpty() ? null : Money.r4(FinancialMath.herfindahl(w));
        Double effective = hhi == null || hhi == 0 ? null : Money.r4(1.0 / hhi);
        Double largest = hs.isEmpty() || s.totalValue().signum() == 0 ? null
                : Money.r4(Arrays.stream(w).max().orElse(0) / s.totalValue().doubleValue() * 100);

        // since-purchase attribution (needs only current holdings)
        List<ContributionRow> since = new ArrayList<>();
        BigDecimal totalCost = s.costBasis();
        BigDecimal totalPnl = s.unrealizedPnl();
        for (HoldingView h : valuation.holdingViews(hs, s.totalValue())) {
            Double contrib = h.unrealizedPnl() == null || totalCost.signum() == 0 ? null
                    : Money.r4(h.unrealizedPnl().doubleValue() / totalCost.doubleValue() * 100);
            Double share = h.unrealizedPnl() == null || totalPnl.signum() == 0 ? null
                    : Money.r4(h.unrealizedPnl().doubleValue() / totalPnl.doubleValue() * 100);
            since.add(new ContributionRow(h.assetId(), h.ticker(), h.assetName(), h.assetType(),
                    h.returnPct() == null ? null : h.returnPct().doubleValue(), h.unrealizedPnl(), contrib, share,
                    h.weightPct() == null ? null : h.weightPct().doubleValue()));
        }

        // period attribution (needs asset price history)
        List<ContributionRow> period = null;
        String periodBasis = null;
        if (from != null && !hs.isEmpty()) {
            period = periodContribution(hs, from, to);
            if (period == null) {
                notes.add("Period attribution needs asset price history around " + from
                        + " for every holding. Import prices in Admin > Market data.");
            } else {
                periodBasis = "Assumes current quantities were held for the whole period " + from + " to "
                        + (to == null ? "today" : to) + "; weights use start-of-period prices.";
            }
        }

        ContributionRow bestRet = since.stream().filter(c -> c.returnPct() != null)
                .max(Comparator.comparing(ContributionRow::returnPct)).orElse(null);
        ContributionRow worstRet = since.stream().filter(c -> c.returnPct() != null)
                .min(Comparator.comparing(ContributionRow::returnPct)).orElse(null);
        ContributionRow topContrib = since.stream().filter(c -> c.pnl() != null)
                .max(Comparator.comparing(ContributionRow::pnl)).orElse(null);
        // A "detractor" only exists if some holding is actually losing money.
        ContributionRow topDetract = since.stream().filter(c -> c.pnl() != null && c.pnl().signum() < 0)
                .min(Comparator.comparing(ContributionRow::pnl)).orElse(null);
        if (bestRet != null && topContrib != null && !bestRet.assetId().equals(topContrib.assetId())) {
            notes.add(bestRet.ticker() + " has the highest % return, but " + topContrib.ticker()
                    + " contributed the most money: percentage return and rupee contribution are different rankings.");
        }
        if (s.storedValueMismatch()) {
            notes.add("Snapshot history may be inconsistent with current holdings: the stored total value ("
                    + s.storedTotalValue() + ") differs from the recomputed value (" + s.totalValue() + ").");
        }

        return new PortfolioAnalytics(p.getId(), p.getName(), LocalDateTime.now(), s,
                valuation.allocationByAsset(hs, s.cash(), s.totalValue()),
                valuation.allocationByType(hs, s.cash(), s.totalValue()), hhi, effective, largest,
                seriesStats(p.getId(), from, to, s.totalValue()), values(p.getId(), from, to), since, periodBasis,
                period, bestRet, worstRet, topContrib, topDetract, notes);
    }

    private List<ContributionRow> periodContribution(List<Holding> hs, LocalDate from, LocalDate to) {
        LocalDate end = to == null ? LocalDate.now() : to;
        Map<Integer, double[]> startEnd = new HashMap<>();
        for (Holding h : hs) {
            List<PricePoint> series = assetPrices.findSeries(h.getAsset().getId(), from.minusDays(PRICE_LOOKBACK_DAYS), end)
                    .stream().map(ap -> new PricePoint(ap.getDate(), ap.getClose())).toList();
            Double start = closeOnOrBefore(series, from);
            Double fin = to == null ? h.getAsset().getCurrentPrice().doubleValue() : closeOnOrBefore(series, end);
            if (start == null || fin == null || start <= 0) return null;
            startEnd.put(h.getId(), new double[]{start, fin});
        }
        double startTotal = hs.stream().mapToDouble(h -> startEnd.get(h.getId())[0] * h.getQuantity()).sum();
        double pnlTotal = hs.stream().mapToDouble(h -> (startEnd.get(h.getId())[1] - startEnd.get(h.getId())[0]) * h.getQuantity()).sum();
        List<ContributionRow> rows = new ArrayList<>();
        for (Holding h : hs) {
            double[] se = startEnd.get(h.getId());
            double ret = se[1] / se[0] - 1;
            double wt = se[0] * h.getQuantity() / startTotal;
            double pnl = (se[1] - se[0]) * h.getQuantity();
            Asset a = h.getAsset();
            rows.add(new ContributionRow(a.getId(), a.getTicker(), a.getName(), a.getAssetType(), Money.pct4(ret),
                    Money.of(BigDecimal.valueOf(pnl)), Money.pct4(wt * ret),
                    pnlTotal == 0 ? null : Money.r4(pnl / pnlTotal * 100), Money.pct4(wt)));
        }
        rows.sort(Comparator.comparing(ContributionRow::pnl).reversed());
        return rows;
    }

    // =========================================================== asset analytics

    public AssetAnalytics assets(List<Portfolio> visible, LocalDate from, LocalDate to, String assetType) {
        List<String> notes = new ArrayList<>();
        int minVol = settings.getInt(SettingsService.MIN_OBS_VOL, 3);
        Map<Integer, BigDecimal> exposure = new HashMap<>();
        BigDecimal totalExposure = BigDecimal.ZERO;
        if (!visible.isEmpty()) {
            for (Holding h : holdingRepo.findByPortfolios(visible.stream().map(Portfolio::getId).toList())) {
                BigDecimal mv = ValuationService.marketValue(h);
                exposure.merge(h.getAsset().getId(), mv, BigDecimal::add);
                totalExposure = totalExposure.add(mv);
            }
        }
        List<AssetPerformanceRow> rows = new ArrayList<>();
        int withHistory = 0;
        for (Asset a : assets.findAllByOrderByTickerAsc()) {
            if (assetType != null && !assetType.isBlank() && !assetType.equalsIgnoreCase(a.getAssetType())) continue;
            List<AssetPrice> series = assetPrices.findSeries(a.getId(), from, to);
            BigDecimal exp = exposure.getOrDefault(a.getId(), BigDecimal.ZERO);
            Double expW = totalExposure.signum() == 0 ? null : Money.r4(exp.doubleValue() / totalExposure.doubleValue() * 100);
            if (series.size() < 2) {
                rows.add(new AssetPerformanceRow(a.getId(), a.getTicker(), a.getName(), a.getAssetType(),
                        a.getCurrentPrice(), from, to, null, null, null, null, null, series.size(), Money.of(exp), expW,
                        "No price history in this period"));
                continue;
            }
            withHistory++;
            double[] v = series.stream().mapToDouble(p -> p.getClose().doubleValue()).toArray();
            double[] r = FinancialMath.simpleReturns(v);
            double[] gaps = new double[series.size() - 1];
            for (int i = 1; i < series.size(); i++) gaps[i - 1] = ChronoUnit.DAYS.between(series.get(i - 1).getDate(), series.get(i).getDate());
            double ppy = FinancialMath.periodsPerYearFromMedianGap(FinancialMath.median(gaps));
            Double vol = r.length >= minVol ? Money.pct4(FinancialMath.annualizedVolatility(r, ppy)) : null;
            rows.add(new AssetPerformanceRow(a.getId(), a.getTicker(), a.getName(), a.getAssetType(),
                    a.getCurrentPrice(), series.get(0).getDate(), series.get(series.size() - 1).getDate(),
                    series.get(0).getClose(), series.get(series.size() - 1).getClose(),
                    Money.pct4(v[v.length - 1] / v[0] - 1), vol, Money.pct4(FinancialMath.maxDrawdown(v)),
                    series.size(), Money.of(exp), expW, vol == null ? "Too few prices for volatility" : "OK"));
        }
        if (withHistory == 0) {
            notes.add("No asset has price history in this period, so period returns and volatility cannot be calculated. "
                    + "Import real closing prices (CSV) in Admin > Market data.");
        }
        AssetPerformanceRow best = rows.stream().filter(x -> x.returnPct() != null).max(Comparator.comparing(AssetPerformanceRow::returnPct)).orElse(null);
        AssetPerformanceRow worst = rows.stream().filter(x -> x.returnPct() != null).min(Comparator.comparing(AssetPerformanceRow::returnPct)).orElse(null);
        AssetPerformanceRow vol = rows.stream().filter(x -> x.annualizedVolatilityPct() != null).max(Comparator.comparing(AssetPerformanceRow::annualizedVolatilityPct)).orElse(null);
        AssetPerformanceRow exp = rows.stream().filter(x -> x.exposureValue() != null && x.exposureValue().signum() > 0).max(Comparator.comparing(AssetPerformanceRow::exposureValue)).orElse(null);
        return new AssetAnalytics(from, to, rows, best, worst, vol, exp, notes);
    }

    // =========================================================== rankings

    public Rankings rankings(List<Portfolio> visible, LocalDate from, LocalDate to, String assetType,
                             List<AlertView> openAlerts) {
        List<String> notes = new ArrayList<>();
        boolean rfSet = settings.getDouble(SettingsService.RISK_FREE).isPresent();
        List<PortfolioSummary> sums = valuation.summaries(visible);
        Map<Integer, List<Holding>> hByP = visible.isEmpty() ? Map.of()
                : holdingRepo.findByPortfolios(visible.stream().map(Portfolio::getId).toList()).stream()
                  .collect(Collectors.groupingBy(h -> h.getPortfolio().getId()));
        List<PortfolioRank> rows = new ArrayList<>();
        for (PortfolioSummary s : sums) {
            List<Holding> hs = hByP.getOrDefault(s.id(), List.of());
            if (assetType != null && !assetType.isBlank()
                    && hs.stream().noneMatch(h -> assetType.equalsIgnoreCase(h.getAsset().getAssetType()))) continue;
            SeriesStats st = seriesStats(s.id(), from, to, s.totalValue());
            double[] w = hs.stream().mapToDouble(h -> ValuationService.marketValue(h).doubleValue()).toArray();
            Double hhi = hs.isEmpty() ? null : Money.r4(FinancialMath.herfindahl(w));
            Double rpv = st.periodReturnPct() != null && st.annualizedVolatilityPct() != null && st.annualizedVolatilityPct() > 0
                    ? Money.r4(st.periodReturnPct() / st.annualizedVolatilityPct()) : null;
            rows.add(new PortfolioRank(s.id(), s.name(), s.ownerName(), s.totalValue(), s.unrealizedPnl(),
                    s.unrealizedPnlPct(), st.periodReturnPct(), st.annualizedVolatilityPct(), st.sharpeRatio(), rpv,
                    st.maxDrawdownPct(), hhi, s.openAlerts(), st.observations()));
        }
        rows.sort(Comparator.comparing(PortfolioRank::periodReturnPct, Comparator.nullsLast(Comparator.reverseOrder())));
        PortfolioRank best = rows.stream().filter(r -> r.periodReturnPct() != null).findFirst().orElse(null);
        PortfolioRank worst = rows.stream().filter(r -> r.periodReturnPct() != null)
                .min(Comparator.comparing(PortfolioRank::periodReturnPct)).orElse(null);
        PortfolioRank riskAdj = rfSet
                ? rows.stream().filter(r -> r.sharpeRatio() != null).max(Comparator.comparing(PortfolioRank::sharpeRatio)).orElse(null)
                : rows.stream().filter(r -> r.returnPerVolatility() != null).max(Comparator.comparing(PortfolioRank::returnPerVolatility)).orElse(null);
        PortfolioRank conc = rows.stream().filter(r -> r.hhi() != null).max(Comparator.comparing(PortfolioRank::hhi)).orElse(null);
        if (best == null) notes.add("No portfolio has 2+ value snapshots in this period, so period returns cannot be ranked.");
        if (!rfSet) notes.add("Risk-free rate not set: risk-adjusted ranking uses period return divided by annualised volatility instead of Sharpe.");
        return new Rankings(from, to, rows, best, worst, riskAdj, rfSet ? "Sharpe ratio" : "Return / volatility",
                conc, openAlerts, notes);
    }

    /** Open alerts count for a set of portfolios (used by dashboards). */
    public long openAlertCount(Collection<Integer> ids) {
        return ids.isEmpty() ? 0 : alerts.countOpen(ids);
    }

    public static BigDecimal scale2(double v) {
        return BigDecimal.valueOf(v).setScale(2, RoundingMode.HALF_UP);
    }
}
