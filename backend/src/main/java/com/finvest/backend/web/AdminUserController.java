package com.finvest.backend.web;

import com.finvest.backend.common.PageResponse;
import com.finvest.backend.domain.Role;
import com.finvest.backend.security.CurrentUserService;
import com.finvest.backend.service.UserService;
import com.finvest.backend.web.dto.Dto.*;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

/** User and access management (Admin portal). Also protected by the /api/admin/** rule. */
@RestController
@RequestMapping("/api/admin/users")
@PreAuthorize("hasRole('ADMIN')")
public class AdminUserController {
    private final UserService users;
    private final CurrentUserService current;

    public AdminUserController(UserService users, CurrentUserService current) {
        this.users = users;
        this.current = current;
    }

    @GetMapping
    public PageResponse<UserView> list(@RequestParam(required = false) Role role,
                                       @RequestParam(required = false) Boolean active,
                                       @RequestParam(required = false) String q,
                                       @RequestParam(defaultValue = "0") int page,
                                       @RequestParam(defaultValue = "20") int size) {
        current.require();
        return users.search(role, active, q, page, size);
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public UserView create(@Valid @RequestBody CreateUserRequest req) {
        return users.create(current.require(), req);
    }

    @PutMapping("/{id}")
    public UserView update(@PathVariable Integer id, @Valid @RequestBody UpdateUserRequest req) {
        return users.update(current.require(), id, req);
    }

    @PostMapping("/{id}/activate")
    public UserView activate(@PathVariable Integer id) {
        return users.setActive(current.require(), id, true);
    }

    @PostMapping("/{id}/deactivate")
    public UserView deactivate(@PathVariable Integer id) {
        return users.setActive(current.require(), id, false);
    }

    @PostMapping("/{id}/reset-password")
    public ResponseEntity<Void> resetPassword(@PathVariable Integer id, @Valid @RequestBody ResetPasswordRequest req) {
        users.resetPassword(current.require(), id, req);
        return ResponseEntity.noContent().build();
    }

    @PutMapping("/{id}/manager")
    public UserView assign(@PathVariable Integer id, @Valid @RequestBody AssignManagerRequest req) {
        return users.assign(current.require(), id, req.managerId());
    }

    @DeleteMapping("/{id}/manager")
    public UserView unassign(@PathVariable Integer id) {
        return users.unassign(current.require(), id);
    }
}
