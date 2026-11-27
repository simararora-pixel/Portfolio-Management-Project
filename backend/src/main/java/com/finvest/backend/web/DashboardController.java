package com.finvest.backend.web;

import com.finvest.backend.security.CurrentUserService;
import com.finvest.backend.service.DashboardService;
import com.finvest.backend.web.dto.Dto.*;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/dashboard")
public class DashboardController {
    private final CurrentUserService current;
    private final DashboardService dashboards;

    public DashboardController(CurrentUserService current, DashboardService dashboards) {
        this.current = current;
        this.dashboards = dashboards;
    }

    @GetMapping("/admin")
    @PreAuthorize("hasRole('ADMIN')")
    public AdminDashboard admin() {
        return dashboards.admin(current.require());
    }

    @GetMapping("/manager")
    @PreAuthorize("hasRole('MANAGER')")
    public ManagerDashboard manager() {
        return dashboards.manager(current.require());
    }

    @GetMapping("/client")
    @PreAuthorize("hasRole('CLIENT')")
    public ClientDashboard client() {
        return dashboards.client(current.require());
    }
}
