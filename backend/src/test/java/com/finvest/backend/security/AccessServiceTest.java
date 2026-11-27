package com.finvest.backend.security;

import com.finvest.backend.common.ApiException;
import com.finvest.backend.domain.*;
import com.finvest.backend.repository.ClientManagerAssignmentRepository;
import com.finvest.backend.repository.PortfolioRepository;
import com.finvest.backend.repository.UserRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.test.util.ReflectionTestUtils;

import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class AccessServiceTest {
    @Mock PortfolioRepository portfolios;
    @Mock ClientManagerAssignmentRepository assignments;
    @Mock UserRepository users;
    AccessService access;

    User admin, manager, otherManager, client, otherClient;
    Portfolio clientPortfolio;

    static User user(int id, Role role) {
        User u = new User();
        ReflectionTestUtils.setField(u, "id", id);
        u.setRole(role);
        u.setActive(true);
        return u;
    }

    @BeforeEach
    void setUp() {
        access = new AccessService(portfolios, assignments, users);
        admin = user(1, Role.ADMIN);
        manager = user(2, Role.MANAGER);
        otherManager = user(3, Role.MANAGER);
        client = user(10, Role.CLIENT);
        otherClient = user(11, Role.CLIENT);
        clientPortfolio = new Portfolio();
        ReflectionTestUtils.setField(clientPortfolio, "id", 100);
        clientPortfolio.setOwner(client);
        ClientManagerAssignment a = new ClientManagerAssignment();
        a.setClientId(10);
        a.setManagerId(2);
        lenient().when(assignments.findById(10)).thenReturn(Optional.of(a));
        lenient().when(portfolios.findWithOwner(100)).thenReturn(Optional.of(clientPortfolio));
    }

    @Test
    void ownerAndAssignedManagerAndAdminCanView() {
        assertTrue(access.canView(client, clientPortfolio));
        assertTrue(access.canView(manager, clientPortfolio));
        assertTrue(access.canView(admin, clientPortfolio));
    }

    @Test
    void otherClientAndUnassignedManagerCannotView() {
        assertFalse(access.canView(otherClient, clientPortfolio));
        assertFalse(access.canView(otherManager, clientPortfolio));
        // Reported as not found, so portfolio IDs cannot be probed
        ApiException ex = assertThrows(ApiException.class, () -> access.requireView(otherClient, 100));
        assertEquals(404, ex.getStatus().value());
    }

    @Test
    void clientsCanViewButNotManageTheirPortfolio() {
        assertFalse(access.canManage(client, clientPortfolio));
        assertThrows(ApiException.class, () -> access.requireManage(client, 100));
        assertTrue(access.canManage(manager, clientPortfolio));
        assertTrue(access.canManage(admin, clientPortfolio));
    }
}
