package com.finvest.backend.web;

import com.finvest.backend.common.ApiException;
import com.finvest.backend.security.CurrentUserService;
import com.finvest.backend.service.MarketDataService;
import com.finvest.backend.service.RiskService;
import com.finvest.backend.web.dto.Dto.*;
import jakarta.validation.Valid;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;

import java.io.IOException;
import java.time.LocalDate;
import java.util.List;

@RestController
@RequestMapping("/api")
public class AssetController {
    private final CurrentUserService current;
    private final MarketDataService market;
    private final RiskService risk;

    public AssetController(CurrentUserService current, MarketDataService market, RiskService risk) {
        this.current = current;
        this.market = market;
        this.risk = risk;
    }

    @GetMapping("/assets")
    public List<AssetView> list() {
        current.require();
        return market.list();
    }

    @GetMapping("/assets/{id}/prices")
    public List<PricePoint> prices(@PathVariable Integer id,
                                   @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate from,
                                   @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate to) {
        current.require();
        return market.history(id, from, to);
    }

    @GetMapping("/categories")
    public List<CategoryView> categories() {
        current.require();
        return market.categories();
    }

    @GetMapping("/benchmarks")
    public List<BenchmarkView> benchmarks() {
        current.require();
        return market.benchmarks();
    }

    @PostMapping("/admin/assets")
    @ResponseStatus(HttpStatus.CREATED)
    @PreAuthorize("hasRole('ADMIN')")
    public AssetView create(@Valid @RequestBody AssetRequest req) {
        return market.create(current.require(), req);
    }

    @PutMapping("/admin/assets/{id}")
    @PreAuthorize("hasRole('ADMIN')")
    public AssetView update(@PathVariable Integer id, @Valid @RequestBody AssetRequest req) {
        AssetView v = market.update(current.require(), id, req);
        market.portfoliosHolding(id).forEach(risk::evaluateQuietly);
        return v;
    }

    /** Simulated market move. Managers and admins may set the current price. */
    @PutMapping("/assets/{id}/price")
    @PreAuthorize("hasAnyRole('ADMIN','MANAGER')")
    public AssetView updatePrice(@PathVariable Integer id, @Valid @RequestBody PriceUpdateRequest req) {
        AssetView v = market.updatePrice(current.require(), id, req.price());
        market.portfoliosHolding(id).forEach(risk::evaluateQuietly);
        return v;
    }

    @PostMapping(value = "/admin/market-data/import", consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
    @PreAuthorize("hasRole('ADMIN')")
    public ImportResult importCsv(@RequestParam("file") MultipartFile file) throws IOException {
        if (file.isEmpty()) throw ApiException.badRequest("Choose a CSV file");
        if (file.getSize() > 20 * 1024 * 1024) throw ApiException.badRequest("File too large (max 20 MB)");
        return market.importCsv(current.require(), file.getInputStream(), file.getOriginalFilename());
    }

    @PostMapping("/admin/categories")
    @PreAuthorize("hasRole('ADMIN')")
    public CategoryView saveCategory(@Valid @RequestBody CategoryRequest req) {
        return market.saveCategory(current.require(), req);
    }
}
