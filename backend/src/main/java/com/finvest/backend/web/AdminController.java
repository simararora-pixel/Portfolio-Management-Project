package com.finvest.backend.web;

import com.finvest.backend.common.PageResponse;
import com.finvest.backend.repository.AuditLogRepository;
import com.finvest.backend.repository.UserRepository;
import com.finvest.backend.security.CurrentUserService;
import com.finvest.backend.service.SettingsService;
import com.finvest.backend.service.Views;
import com.finvest.backend.web.dto.Dto.*;
import jakarta.validation.Valid;
import org.springframework.data.domain.PageRequest;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

import java.util.HashMap;
import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/api/admin")
@PreAuthorize("hasRole('ADMIN')")
public class AdminController {
    private final CurrentUserService current;
    private final AuditLogRepository auditLogs;
    private final UserRepository users;
    private final SettingsService settings;

    public AdminController(CurrentUserService current, AuditLogRepository auditLogs, UserRepository users,
                           SettingsService settings) {
        this.current = current;
        this.auditLogs = auditLogs;
        this.users = users;
        this.settings = settings;
    }

    @GetMapping("/audit")
    public PageResponse<AuditView> audit(@RequestParam(required = false) String action,
                                         @RequestParam(required = false) Integer actorId,
                                         @RequestParam(required = false) String entityType,
                                         @RequestParam(defaultValue = "0") int page,
                                         @RequestParam(defaultValue = "25") int size) {
        current.require();
        Map<Integer, String> names = new HashMap<>();
        users.findAll().forEach(u -> names.put(u.getId(), u.getName()));
        return PageResponse.of(auditLogs.search(blank(action), actorId, blank(entityType),
                PageRequest.of(Math.max(0, page), Math.max(1, Math.min(size, 200)))), a -> Views.audit(a, names));
    }

    @GetMapping("/settings")
    public List<SettingView> settings() {
        current.require();
        return settings.all().stream().map(s -> new SettingView(s.getKey(), s.getValue(), s.getDescription(), s.getUpdatedAt())).toList();
    }

    @PutMapping("/settings/{key}")
    public SettingView update(@PathVariable String key, @Valid @RequestBody SettingUpdate req) {
        var s = settings.update(current.require(), key, req.value());
        return new SettingView(s.getKey(), s.getValue(), s.getDescription(), s.getUpdatedAt());
    }

    private static String blank(String s) {
        return s == null || s.isBlank() ? null : s;
    }
}
