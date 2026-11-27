package com.finvest.backend.security;

import com.finvest.backend.common.ApiException;
import com.finvest.backend.domain.ClientManagerAssignment;
import com.finvest.backend.domain.Portfolio;
import com.finvest.backend.domain.Role;
import com.finvest.backend.domain.User;
import com.finvest.backend.repository.ClientManagerAssignmentRepository;
import com.finvest.backend.repository.PortfolioRepository;
import com.finvest.backend.repository.UserRepository;
import org.springframework.stereotype.Service;

import java.util.List;
import java.util.Optional;
import java.util.Set;
import java.util.stream.Collectors;

/**
 * Object-level authorization. Every portfolio lookup in the app goes through here.
 *
 *   ADMIN   - can see and manage every portfolio.
 *   MANAGER - can see and manage portfolios OWNED BY clients assigned to them.
 *   CLIENT  - can see only portfolios they own; cannot trade directly (they submit requests).
 *
 * Unauthorized portfolios are reported as "not found" so IDs can't be probed.
 */
@Service
public class AccessService {
    private final PortfolioRepository portfolios;
    private final ClientManagerAssignmentRepository assignments;
    private final UserRepository users;

    public AccessService(PortfolioRepository portfolios, ClientManagerAssignmentRepository assignments,
                         UserRepository users) {
        this.portfolios = portfolios;
        this.assignments = assignments;
        this.users = users;
    }

    public Optional<Integer> managerIdOf(Integer clientId) {
        return assignments.findById(clientId).map(ClientManagerAssignment::getManagerId);
    }

    public Set<Integer> clientIdsOf(Integer managerId) {
        return assignments.findByManagerId(managerId).stream()
                .map(ClientManagerAssignment::getClientId).collect(Collectors.toSet());
    }

    public boolean canView(User user, Portfolio p) {
        return switch (user.getRole()) {
            case ADMIN -> true;
            case CLIENT -> p.getOwner() != null && p.getOwner().getId().equals(user.getId());
            case MANAGER -> isManagerOf(user, p);
        };
    }

    public boolean canManage(User user, Portfolio p) {
        return user.getRole() == Role.ADMIN || (user.getRole() == Role.MANAGER && isManagerOf(user, p));
    }

    private boolean isManagerOf(User manager, Portfolio p) {
        return p.getOwner() != null && managerIdOf(p.getOwner().getId())
                .map(m -> m.equals(manager.getId())).orElse(false);
    }

    public Portfolio requireView(User user, Integer portfolioId) {
        Portfolio p = portfolios.findWithOwner(portfolioId).orElseThrow(() -> ApiException.notFound("Portfolio"));
        if (!canView(user, p)) throw ApiException.notFound("Portfolio");
        return p;
    }

    public Portfolio requireManage(User user, Integer portfolioId) {
        Portfolio p = requireView(user, portfolioId);
        if (!canManage(user, p)) throw ApiException.forbidden("Only the assigned portfolio manager or an administrator can change this portfolio");
        return p;
    }

    /** All portfolios the user may see. */
    public List<Portfolio> visiblePortfolios(User user) {
        return switch (user.getRole()) {
            case ADMIN -> portfolios.findAllWithOwner();
            case CLIENT -> portfolios.findByOwnerIds(List.of(user.getId()));
            case MANAGER -> {
                Set<Integer> clients = clientIdsOf(user.getId());
                yield clients.isEmpty() ? List.of() : portfolios.findByOwnerIds(clients);
            }
        };
    }

    /** Can this user see this client's records (profile, portfolio list)? */
    public void requireClientAccess(User user, Integer clientId) {
        User client = users.findById(clientId).orElseThrow(() -> ApiException.notFound("Client"));
        if (client.getRole() != Role.CLIENT) throw ApiException.notFound("Client");
        boolean ok = switch (user.getRole()) {
            case ADMIN -> true;
            case CLIENT -> user.getId().equals(clientId);
            case MANAGER -> managerIdOf(clientId).map(m -> m.equals(user.getId())).orElse(false);
        };
        if (!ok) throw ApiException.notFound("Client");
    }
}
