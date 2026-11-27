package com.finvest.backend.service;

import com.finvest.backend.common.ApiException;
import com.finvest.backend.domain.*;
import com.finvest.backend.repository.*;
import com.finvest.backend.web.dto.Dto.*;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.io.BufferedReader;
import java.io.IOException;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.math.BigDecimal;
import java.math.RoundingMode;
import java.nio.charset.StandardCharsets;
import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.time.format.DateTimeParseException;
import java.util.*;

/**
 * Assets, prices and benchmarks. FinVest has no live market feed: current prices are
 * updated manually (simulated market) and price HISTORY comes from CSV files of real
 * closing prices (e.g. exported from NSE / Yahoo Finance). Nothing here generates prices.
 */
@Service
public class MarketDataService {
    private static final List<DateTimeFormatter> DATE_FORMATS = List.of(
            DateTimeFormatter.ISO_LOCAL_DATE, DateTimeFormatter.ofPattern("dd-MM-yyyy"),
            DateTimeFormatter.ofPattern("dd/MM/yyyy"), DateTimeFormatter.ofPattern("d-MMM-yyyy", Locale.ENGLISH),
            DateTimeFormatter.ofPattern("dd-MMM-yyyy", Locale.ENGLISH));

    private final AssetRepository assets;
    private final AssetPriceRepository prices;
    private final AssetCategoryRepository categories;
    private final BenchmarkRepository benchmarks;
    private final BenchmarkPriceRepository benchmarkPrices;
    private final HoldingRepository holdings;
    private final PortfolioRepository portfolios;
    private final ValuationService valuation;
    private final AuditService audit;

    public MarketDataService(AssetRepository assets, AssetPriceRepository prices, AssetCategoryRepository categories,
                             BenchmarkRepository benchmarks, BenchmarkPriceRepository benchmarkPrices,
                             HoldingRepository holdings, PortfolioRepository portfolios, ValuationService valuation,
                             AuditService audit) {
        this.assets = assets;
        this.prices = prices;
        this.categories = categories;
        this.benchmarks = benchmarks;
        this.benchmarkPrices = benchmarkPrices;
        this.holdings = holdings;
        this.portfolios = portfolios;
        this.valuation = valuation;
        this.audit = audit;
    }

    @Transactional(readOnly = true)
    public List<AssetView> list() {
        return assets.findAllByOrderByTickerAsc().stream().map(a -> Views.asset(a, prices.countByOwnerId(a.getId()))).toList();
    }

    private void requireCategory(String type) {
        AssetCategory c = categories.findById(type).orElseThrow(() ->
                ApiException.badRequest("Unknown asset category '" + type + "'. Add it in Admin > Settings first."));
        if (!c.isActive()) throw ApiException.badRequest("Asset category '" + type + "' is disabled");
    }

    @Transactional
    public AssetView create(User actor, AssetRequest req) {
        String ticker = req.ticker().trim().toUpperCase();
        if (assets.existsByTickerIgnoreCase(ticker)) throw ApiException.conflict("Ticker " + ticker + " already exists");
        requireCategory(req.assetType());
        Asset a = new Asset();
        a.setName(req.name().trim());
        a.setTicker(ticker);
        a.setAssetType(req.assetType());
        a.setCurrentPrice(req.currentPrice().setScale(2, RoundingMode.HALF_UP));
        assets.save(a);
        audit.log(actor, "ASSET_CREATED", "asset", a.getId(), ticker + " " + a.getAssetType() + " @ " + a.getCurrentPrice());
        return Views.asset(a, 0);
    }

    @Transactional
    public AssetView update(User actor, Integer id, AssetRequest req) {
        Asset a = assets.findById(id).orElseThrow(() -> ApiException.notFound("Asset"));
        String ticker = req.ticker().trim().toUpperCase();
        if (!a.getTicker().equalsIgnoreCase(ticker) && assets.existsByTickerIgnoreCase(ticker))
            throw ApiException.conflict("Ticker " + ticker + " already exists");
        requireCategory(req.assetType());
        a.setName(req.name().trim());
        a.setTicker(ticker);
        a.setAssetType(req.assetType());
        audit.log(actor, "ASSET_UPDATED", "asset", a.getId(), ticker);
        BigDecimal newPrice = req.currentPrice().setScale(2, RoundingMode.HALF_UP);
        if (newPrice.compareTo(a.getCurrentPrice()) != 0) return updatePriceInternal(actor, a, newPrice);
        return Views.asset(a, prices.countByOwnerId(a.getId()));
    }

    /** Simulated market move: sets current price, records today's close, refreshes affected portfolio caches. */
    @Transactional
    public AssetView updatePrice(User actor, Integer id, BigDecimal price) {
        Asset a = assets.findById(id).orElseThrow(() -> ApiException.notFound("Asset"));
        return updatePriceInternal(actor, a, price.setScale(2, RoundingMode.HALF_UP));
    }

    private AssetView updatePriceInternal(User actor, Asset a, BigDecimal price) {
        BigDecimal old = a.getCurrentPrice();
        a.setCurrentPrice(price);
        LocalDate today = LocalDate.now();
        AssetPrice ap = prices.findById(new DatedValueId(a.getId(), today)).orElse(new AssetPrice(a.getId(), today, price, "manual"));
        ap.setClose(price);
        ap.setSource("manual");
        prices.save(ap);
        for (Integer pid : holdings.portfolioIdsHolding(a.getId())) portfolios.findById(pid).ifPresent(valuation::refreshCaches);
        audit.log(actor, "PRICE_UPDATED", "asset", a.getId(), a.getTicker() + " " + old + " -> " + price);
        return Views.asset(a, prices.countByOwnerId(a.getId()));
    }

    public List<Integer> portfoliosHolding(Integer assetId) {
        return holdings.portfolioIdsHolding(assetId);
    }

    @Transactional(readOnly = true)
    public List<PricePoint> history(Integer assetId, LocalDate from, LocalDate to) {
        if (!assets.existsById(assetId)) throw ApiException.notFound("Asset");
        return prices.findSeries(assetId, from, to).stream().map(p -> new PricePoint(p.getDate(), p.getClose())).toList();
    }

    @Transactional(readOnly = true)
    public List<BenchmarkView> benchmarks() {
        return benchmarks.findAll().stream().map(b -> new BenchmarkView(b.getId(), b.getName(), b.getTicker(),
                benchmarkPrices.findSeries(b.getId()).size())).toList();
    }

    /**
     * CSV import. Header row required. Columns (case-insensitive, any order):
     *   ticker, date, close        e.g.  RELIANCE,2026-09-01,2611.40
     * The ticker can be an asset ticker or a benchmark ticker (e.g. NIFTY50).
     * Existing (ticker, date) rows are overwritten with the imported value; the source column records the file.
     */
    @Transactional
    public ImportResult importCsv(User actor, InputStream in, String sourceName) {
        List<String> errors = new ArrayList<>();
        int read = 0, imported = 0;
        String source = sourceName == null ? "csv" : sourceName.length() > 60 ? sourceName.substring(0, 60) : sourceName;
        Map<String, Asset> assetByTicker = new HashMap<>();
        assets.findAll().forEach(a -> assetByTicker.put(a.getTicker().toUpperCase(), a));
        Map<String, Benchmark> benchByTicker = new HashMap<>();
        benchmarks.findAll().forEach(b -> benchByTicker.put(b.getTicker().toUpperCase(), b));
        try (BufferedReader r = new BufferedReader(new InputStreamReader(in, StandardCharsets.UTF_8))) {
            String header = r.readLine();
            if (header == null) throw ApiException.badRequest("The file is empty");
            String[] cols = header.replace("﻿", "").toLowerCase().split(",");
            int ti = indexOf(cols, "ticker", "symbol"), di = indexOf(cols, "date"), ci = indexOf(cols, "close", "close_price", "adj close");
            if (ti < 0 || di < 0 || ci < 0) throw ApiException.badRequest("Header must contain ticker, date and close columns");
            String line;
            int lineNo = 1;
            while ((line = r.readLine()) != null) {
                lineNo++;
                if (line.isBlank()) continue;
                read++;
                if (read > 200_000) {
                    errors.add("Stopped after 200000 rows");
                    break;
                }
                String[] f = line.split(",", -1);
                try {
                    String ticker = f[ti].trim().replace("\"", "").toUpperCase();
                    LocalDate date = parseDate(f[di].trim().replace("\"", ""));
                    BigDecimal close = new BigDecimal(f[ci].trim().replace("\"", "")).setScale(2, RoundingMode.HALF_UP);
                    if (close.signum() <= 0) throw new IllegalArgumentException("close must be positive");
                    if (date.isAfter(LocalDate.now())) throw new IllegalArgumentException("date is in the future");
                    if (assetByTicker.containsKey(ticker)) {
                        Integer id = assetByTicker.get(ticker).getId();
                        AssetPrice ap = prices.findById(new DatedValueId(id, date)).orElse(new AssetPrice(id, date, close, source));
                        ap.setClose(close);
                        ap.setSource(source);
                        prices.save(ap);
                    } else if (benchByTicker.containsKey(ticker)) {
                        Integer id = benchByTicker.get(ticker).getId();
                        BenchmarkPrice bp = benchmarkPrices.findById(new DatedValueId(id, date)).orElse(new BenchmarkPrice(id, date, close, source));
                        bp.setClose(close);
                        bp.setSource(source);
                        benchmarkPrices.save(bp);
                    } else {
                        throw new IllegalArgumentException("unknown ticker " + ticker);
                    }
                    imported++;
                } catch (RuntimeException ex) {
                    if (errors.size() < 50) errors.add("Line " + lineNo + ": " + ex.getMessage());
                }
            }
        } catch (IOException e) {
            throw ApiException.badRequest("Could not read the file");
        }
        audit.log(actor, "PRICES_IMPORTED", "market_data", source, imported + " of " + read + " rows");
        return new ImportResult(read, imported, read - imported, errors);
    }

    private static int indexOf(String[] cols, String... names) {
        for (int i = 0; i < cols.length; i++) {
            for (String n : names) if (cols[i].trim().replace("\"", "").equals(n)) return i;
        }
        return -1;
    }

    private static LocalDate parseDate(String s) {
        for (DateTimeFormatter f : DATE_FORMATS) {
            try {
                return LocalDate.parse(s, f);
            } catch (DateTimeParseException ignored) {
            }
        }
        throw new IllegalArgumentException("unrecognised date '" + s + "' (use YYYY-MM-DD)");
    }

    // ---------------------------------------------------------------- categories
    @Transactional(readOnly = true)
    public List<CategoryView> categories() {
        return categories.findAll().stream().sorted(Comparator.comparing(AssetCategory::getName))
                .map(c -> new CategoryView(c.getName(), c.getDescription(), c.isActive())).toList();
    }

    @Transactional
    public CategoryView saveCategory(User actor, CategoryRequest req) {
        AssetCategory c = categories.findById(req.name().trim()).orElseGet(() -> {
            AssetCategory n = new AssetCategory();
            n.setName(req.name().trim());
            return n;
        });
        c.setDescription(UserService.blankToNull(req.description()));
        c.setActive(req.active() == null || req.active());
        categories.save(c);
        audit.log(actor, "CATEGORY_SAVED", "asset_category", c.getName(), "active=" + c.isActive());
        return new CategoryView(c.getName(), c.getDescription(), c.isActive());
    }
}
