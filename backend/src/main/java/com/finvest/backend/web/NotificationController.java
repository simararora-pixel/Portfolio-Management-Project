package com.finvest.backend.web;

import com.finvest.backend.common.ApiException;
import com.finvest.backend.common.PageResponse;
import com.finvest.backend.domain.Notification;
import com.finvest.backend.domain.User;
import com.finvest.backend.repository.NotificationRepository;
import com.finvest.backend.security.CurrentUserService;
import com.finvest.backend.service.Views;
import com.finvest.backend.web.dto.Dto.NotificationView;
import org.springframework.data.domain.PageRequest;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.bind.annotation.*;

import java.util.Map;

@RestController
@RequestMapping("/api/notifications")
public class NotificationController {
    private final CurrentUserService current;
    private final NotificationRepository repo;

    public NotificationController(CurrentUserService current, NotificationRepository repo) {
        this.current = current;
        this.repo = repo;
    }

    @GetMapping
    public PageResponse<NotificationView> list(@RequestParam(defaultValue = "0") int page,
                                               @RequestParam(defaultValue = "20") int size) {
        User me = current.require();
        return PageResponse.of(repo.findByUserIdOrderByCreatedAtDescIdDesc(me.getId(),
                PageRequest.of(Math.max(0, page), Math.max(1, Math.min(size, 100)))), Views::notification);
    }

    @GetMapping("/unread-count")
    public Map<String, Long> unread() {
        return Map.of("count", repo.countByUserIdAndReadFalse(current.require().getId()));
    }

    @PostMapping("/{id}/read")
    @Transactional
    public NotificationView markRead(@PathVariable Integer id) {
        User me = current.require();
        Notification n = repo.findById(id).filter(x -> me.getId().equals(x.getUserId()))
                .orElseThrow(() -> ApiException.notFound("Notification"));
        n.setRead(true);
        return Views.notification(n);
    }

    @PostMapping("/read-all")
    @Transactional
    public Map<String, Integer> markAllRead() {
        return Map.of("updated", repo.markAllRead(current.require().getId()));
    }
}
