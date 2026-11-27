package com.finvest.backend.web;

import com.finvest.backend.domain.*;
import com.finvest.backend.repository.ClientProfileRepository;
import com.finvest.backend.repository.InvestmentRequestRepository;
import com.finvest.backend.repository.UserRepository;
import com.finvest.backend.security.AccessService;
import com.finvest.backend.security.CurrentUserService;
import com.finvest.backend.service.UserService;
import com.finvest.backend.service.ValuationService;
import com.finvest.backend.web.dto.Dto.*;
import jakarta.validation.Valid;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.bind.annotation.*;

import java.math.BigDecimal;
import java.util.*;
import java.util.stream.Collectors;

/** Client list for managers (their assigned clients) and admins (all clients), plus investment profiles. */
@RestController
@RequestMapping("/api/clients")
public class ClientController {
    private final CurrentUserService current;
    private final AccessService access;
    private final UserRepository users;
    private final ClientProfileRepository profiles;
    private final InvestmentRequestRepository requests;
    private final ValuationService valuation;
    private final UserService userService;

    public ClientController(CurrentUserService current, AccessService access, UserRepository users,
                            ClientProfileRepository profiles, InvestmentRequestRepository requests,
                            ValuationService valuation, UserService userService) {
        this.current = current;
        this.access = access;
        this.users = users;
        this.profiles = profiles;
        this.requests = requests;
        this.valuation = valuation;
        this.userService = userService;
    }

    @GetMapping
    @PreAuthorize("hasAnyRole('ADMIN','MANAGER')")
    @Transactional(readOnly = true)
    public List<ClientSummary> list(@RequestParam(required = false) String q) {
        User me = current.require();
        List<User> clients = me.getRole() == Role.ADMIN ? users.findByRole(Role.CLIENT)
                : users.findAllById(access.clientIdsOf(me.getId()));
        List<Portfolio> visible = access.visiblePortfolios(me);
        Map<Integer, List<PortfolioSummary>> byOwner = valuation.summaries(visible).stream()
                .filter(s -> s.ownerId() != null).collect(Collectors.groupingBy(PortfolioSummary::ownerId));
        Map<Integer, Long> pendingByOwner = new HashMap<>();
        if (!visible.isEmpty()) {
            requests.findForPortfolios(visible.stream().map(Portfolio::getId).toList(), "PENDING")
                    .forEach(r -> pendingByOwner.merge(r.getPortfolio().getOwner().getId(), 1L, Long::sum));
        }
        String needle = q == null ? null : q.toLowerCase().trim();
        List<ClientSummary> out = new ArrayList<>();
        for (User c : clients) {
            if (needle != null && !needle.isEmpty() && !c.getName().toLowerCase().contains(needle)
                    && !c.getEmail().toLowerCase().contains(needle)) continue;
            List<PortfolioSummary> ps = byOwner.getOrDefault(c.getId(), List.of());
            Optional<Integer> mgr = access.managerIdOf(c.getId());
            out.add(new ClientSummary(c.getId(), c.getName(), c.getEmail(), c.getPhone(), c.isActive(),
                    mgr.orElse(null), mgr.flatMap(users::findById).map(User::getName).orElse(null),
                    profiles.findById(c.getId()).map(ClientProfile::getRiskProfile).orElse(null), ps.size(),
                    ps.stream().map(PortfolioSummary::totalValue).reduce(BigDecimal.ZERO, BigDecimal::add),
                    ps.stream().mapToLong(PortfolioSummary::openAlerts).sum(), pendingByOwner.getOrDefault(c.getId(), 0L)));
        }
        out.sort(Comparator.comparing(ClientSummary::name));
        return out;
    }

    @GetMapping("/{id}/profile")
    public ClientProfileView profile(@PathVariable Integer id) {
        access.requireClientAccess(current.require(), id);
        return userService.profile(id);
    }

    @PutMapping("/{id}/profile")
    @PreAuthorize("hasAnyRole('ADMIN','MANAGER')")
    public ClientProfileView saveProfile(@PathVariable Integer id, @Valid @RequestBody ClientProfileRequest req) {
        User me = current.require();
        access.requireClientAccess(me, id);
        return userService.saveProfile(me, id, req);
    }
}
