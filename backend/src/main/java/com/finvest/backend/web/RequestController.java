package com.finvest.backend.web;

import com.finvest.backend.security.CurrentUserService;
import com.finvest.backend.service.RequestService;
import com.finvest.backend.service.RiskService;
import com.finvest.backend.web.dto.Dto.*;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/requests")
public class RequestController {
    private final CurrentUserService current;
    private final RequestService requests;
    private final RiskService risk;

    public RequestController(CurrentUserService current, RequestService requests, RiskService risk) {
        this.current = current;
        this.requests = requests;
        this.risk = risk;
    }

    @GetMapping
    public List<RequestView> list(@RequestParam(required = false) String status,
                                  @RequestParam(required = false) Integer portfolioId) {
        return requests.list(current.require(), status, portfolioId);
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    @PreAuthorize("hasRole('CLIENT')")
    public RequestView create(@Valid @RequestBody CreateInvestmentRequest req) {
        return requests.create(current.require(), req);
    }

    @PostMapping("/{id}/approve")
    @PreAuthorize("hasAnyRole('ADMIN','MANAGER')")
    public RequestView approve(@PathVariable Integer id, @Valid @RequestBody(required = false) DecisionRequest req) {
        RequestView v = requests.approve(current.require(), id, req == null ? null : req.reason());
        risk.evaluateQuietly(v.portfolioId());
        return v;
    }

    @PostMapping("/{id}/reject")
    @PreAuthorize("hasAnyRole('ADMIN','MANAGER')")
    public RequestView reject(@PathVariable Integer id, @Valid @RequestBody DecisionRequest req) {
        return requests.reject(current.require(), id, req.reason());
    }

    @PostMapping("/{id}/cancel")
    @PreAuthorize("hasRole('CLIENT')")
    public RequestView cancel(@PathVariable Integer id) {
        return requests.cancel(current.require(), id);
    }
}
