package com.finvest.backend.service;

import com.finvest.backend.common.ApiException;
import com.finvest.backend.common.PageResponse;
import com.finvest.backend.domain.*;
import com.finvest.backend.repository.*;
import com.finvest.backend.security.JwtService;
import com.finvest.backend.web.dto.Dto.*;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Sort;
import org.springframework.security.authentication.BadCredentialsException;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.time.ZoneId;
import java.util.*;

@Service
public class UserService {
    private final UserRepository users;
    private final ClientManagerAssignmentRepository assignments;
    private final ClientProfileRepository profiles;
    private final PasswordEncoder encoder;
    private final JwtService jwt;
    private final AuditService audit;
    private final NotificationService notifications;

    public UserService(UserRepository users, ClientManagerAssignmentRepository assignments,
                       ClientProfileRepository profiles, PasswordEncoder encoder, JwtService jwt, AuditService audit,
                       NotificationService notifications) {
        this.users = users;
        this.assignments = assignments;
        this.profiles = profiles;
        this.encoder = encoder;
        this.jwt = jwt;
        this.audit = audit;
        this.notifications = notifications;
    }

    // ------------------------------------------------------------- auth

    // noRollbackFor: keep the LOGIN_FAILED audit row even though we throw.
    @Transactional(noRollbackFor = BadCredentialsException.class)
    public LoginResponse login(LoginRequest req) {
        // Same message for unknown email and wrong password, so accounts can't be enumerated.
        User u = users.findByEmailIgnoreCase(req.email().trim())
                .orElseThrow(() -> new BadCredentialsException("Invalid email or password"));
        if (u.getPasswordHash() == null || !encoder.matches(req.password(), u.getPasswordHash())) {
            audit.log(u, "LOGIN_FAILED", "user", u.getId(), null);
            throw new BadCredentialsException("Invalid email or password");
        }
        if (!u.isActive()) throw new BadCredentialsException("This account has been deactivated. Contact an administrator.");
        u.setLastLoginAt(LocalDateTime.now());
        audit.log(u, "LOGIN", "user", u.getId(), null);
        JwtService.IssuedToken t = jwt.issue(u);
        return new LoginResponse(t.token(), LocalDateTime.ofInstant(t.expiresAt(), ZoneId.systemDefault()), view(u));
    }

    @Transactional
    public void changePassword(User me, ChangePasswordRequest req) {
        User u = users.findById(me.getId()).orElseThrow();
        if (u.getPasswordHash() == null || !encoder.matches(req.currentPassword(), u.getPasswordHash())) {
            throw ApiException.badRequest("Current password is incorrect");
        }
        if (req.currentPassword().equals(req.newPassword())) throw ApiException.badRequest("New password must be different");
        u.setPasswordHash(encoder.encode(req.newPassword()));
        audit.log(u, "PASSWORD_CHANGED", "user", u.getId(), null);
    }

    @Transactional
    public UserView updateMe(User me, UpdateMeRequest req) {
        User u = users.findById(me.getId()).orElseThrow();
        u.setName(req.name().trim());
        u.setPhone(blankToNull(req.phone()));
        audit.log(u, "PROFILE_UPDATED", "user", u.getId(), null);
        return view(u);
    }

    // ------------------------------------------------------------- admin user management

    public UserView view(User u) {
        Integer managerId = null;
        String managerName = null;
        if (u.getRole() == Role.CLIENT) {
            Optional<ClientManagerAssignment> a = assignments.findById(u.getId());
            if (a.isPresent()) {
                managerId = a.get().getManagerId();
                managerName = users.findById(managerId).map(User::getName).orElse(null);
            }
        }
        return Views.user(u, managerId, managerName);
    }

    @Transactional(readOnly = true)
    public PageResponse<UserView> search(Role role, Boolean active, String q, int page, int size) {
        Page<User> p = users.search(role, active, blankToNull(q),
                PageRequest.of(Math.max(0, page), Math.max(1, Math.min(size, 100)), Sort.by("name")));
        Map<Integer, Integer> managerOf = new HashMap<>();
        assignments.findAllById(p.getContent().stream().map(User::getId).toList())
                .forEach(a -> managerOf.put(a.getClientId(), a.getManagerId()));
        Map<Integer, String> names = new HashMap<>();
        users.findAllById(new HashSet<>(managerOf.values())).forEach(u -> names.put(u.getId(), u.getName()));
        return PageResponse.of(p, u -> Views.user(u, managerOf.get(u.getId()), names.get(managerOf.get(u.getId()))));
    }

    @Transactional
    public UserView create(User admin, CreateUserRequest req) {
        String email = req.email().trim().toLowerCase();
        if (users.existsByEmailIgnoreCase(email)) throw ApiException.conflict("A user with this email already exists");
        User u = new User();
        u.setName(req.name().trim());
        u.setEmail(email);
        u.setRole(req.role());
        u.setPhone(blankToNull(req.phone()));
        u.setPasswordHash(encoder.encode(req.password()));
        u.setActive(true);
        users.save(u);
        audit.log(admin, "USER_CREATED", "user", u.getId(), u.getEmail() + " as " + u.getRole().dbValue());
        if (req.managerId() != null) {
            if (u.getRole() != Role.CLIENT) throw ApiException.badRequest("Only clients can be assigned to a manager");
            assign(admin, u.getId(), req.managerId());
        }
        return view(u);
    }

    @Transactional
    public UserView update(User admin, Integer id, UpdateUserRequest req) {
        User u = users.findById(id).orElseThrow(() -> ApiException.notFound("User"));
        String email = req.email().trim().toLowerCase();
        if (!u.getEmail().equalsIgnoreCase(email) && users.existsByEmailIgnoreCase(email)) {
            throw ApiException.conflict("A user with this email already exists");
        }
        if (u.getId().equals(admin.getId()) && req.role() != Role.ADMIN) {
            throw ApiException.badRequest("You cannot remove your own administrator role");
        }
        Role old = u.getRole();
        if (old != req.role()) {
            if (old == Role.CLIENT) assignments.findById(u.getId()).ifPresent(assignments::delete);
            if (old == Role.MANAGER && assignments.countByManagerId(u.getId()) > 0) {
                throw ApiException.conflict("Reassign this manager's clients before changing their role");
            }
        }
        u.setName(req.name().trim());
        u.setEmail(email);
        u.setRole(req.role());
        u.setPhone(blankToNull(req.phone()));
        audit.log(admin, "USER_UPDATED", "user", u.getId(),
                old != req.role() ? "role " + old.dbValue() + " -> " + req.role().dbValue() : null);
        return view(u);
    }

    @Transactional
    public UserView setActive(User admin, Integer id, boolean active) {
        User u = users.findById(id).orElseThrow(() -> ApiException.notFound("User"));
        if (u.getId().equals(admin.getId()) && !active) throw ApiException.badRequest("You cannot deactivate your own account");
        if (!active && u.getRole() == Role.ADMIN && users.findByRole(Role.ADMIN).stream().filter(User::isActive).count() <= 1) {
            throw ApiException.badRequest("At least one active administrator is required");
        }
        u.setActive(active);
        audit.log(admin, active ? "USER_ACTIVATED" : "USER_DEACTIVATED", "user", u.getId(), u.getEmail());
        return view(u);
    }

    @Transactional
    public void resetPassword(User admin, Integer id, ResetPasswordRequest req) {
        User u = users.findById(id).orElseThrow(() -> ApiException.notFound("User"));
        u.setPasswordHash(encoder.encode(req.newPassword()));
        audit.log(admin, "PASSWORD_RESET", "user", u.getId(), "by administrator");
        notifications.notify(u.getId(), "ACCOUNT", "Your password was reset by an administrator.", "/profile");
    }

    @Transactional
    public UserView assign(User admin, Integer clientId, Integer managerId) {
        User client = users.findById(clientId).orElseThrow(() -> ApiException.notFound("Client"));
        User manager = users.findById(managerId).orElseThrow(() -> ApiException.notFound("Manager"));
        if (client.getRole() != Role.CLIENT) throw ApiException.badRequest(client.getName() + " is not a client");
        if (manager.getRole() != Role.MANAGER) throw ApiException.badRequest(manager.getName() + " is not a portfolio manager");
        if (!manager.isActive()) throw ApiException.badRequest("Cannot assign to a deactivated manager");
        ClientManagerAssignment a = assignments.findById(clientId).orElseGet(ClientManagerAssignment::new);
        Integer previous = a.getManagerId();
        a.setClientId(clientId);
        a.setManagerId(managerId);
        a.setAssignedBy(admin.getId());
        a.setAssignedAt(LocalDateTime.now());
        assignments.save(a);
        audit.log(admin, "CLIENT_ASSIGNED", "user", clientId,
                "manager " + (previous == null ? "none" : previous) + " -> " + managerId);
        notifications.notify(managerId, "ASSIGNMENT", "New client assigned to you: " + client.getName(), "/clients");
        notifications.notify(clientId, "ASSIGNMENT", "Your portfolio manager is now " + manager.getName(), null);
        return view(client);
    }

    @Transactional
    public UserView unassign(User admin, Integer clientId) {
        User client = users.findById(clientId).orElseThrow(() -> ApiException.notFound("Client"));
        assignments.findById(clientId).ifPresent(a -> {
            assignments.delete(a);
            audit.log(admin, "CLIENT_UNASSIGNED", "user", clientId, "from manager " + a.getManagerId());
        });
        return view(client);
    }

    // ------------------------------------------------------------- client profiles

    public ClientProfileView profile(Integer clientId) {
        ClientProfile p = profiles.findById(clientId).orElse(null);
        return p == null ? new ClientProfileView(clientId, null, null, null, null, null, null)
                : new ClientProfileView(p.getUserId(), p.getRiskProfile(), p.getInvestmentObjective(),
                p.getInvestmentHorizonYears(), p.getConstraintsNote(), p.getManagerNotes(), p.getUpdatedAt());
    }

    @Transactional
    public ClientProfileView saveProfile(User actor, Integer clientId, ClientProfileRequest req) {
        ClientProfile p = profiles.findById(clientId).orElseGet(() -> {
            ClientProfile n = new ClientProfile();
            n.setUserId(clientId);
            return n;
        });
        p.setRiskProfile(blankToNull(req.riskProfile()));
        p.setInvestmentObjective(blankToNull(req.investmentObjective()));
        p.setInvestmentHorizonYears(req.investmentHorizonYears());
        p.setConstraintsNote(blankToNull(req.constraintsNote()));
        p.setManagerNotes(blankToNull(req.managerNotes()));
        p.setUpdatedAt(LocalDateTime.now());
        profiles.save(p);
        audit.log(actor, "CLIENT_PROFILE_UPDATED", "user", clientId, "risk profile " + p.getRiskProfile());
        return profile(clientId);
    }

    static String blankToNull(String s) {
        return s == null || s.isBlank() ? null : s.trim();
    }
}
