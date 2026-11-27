package com.finvest.backend.service;

import com.finvest.backend.domain.Notification;
import com.finvest.backend.domain.Role;
import com.finvest.backend.repository.NotificationRepository;
import com.finvest.backend.repository.UserRepository;
import org.springframework.stereotype.Service;

import java.time.LocalDateTime;

@Service
public class NotificationService {
    private final NotificationRepository repo;
    private final UserRepository users;

    public NotificationService(NotificationRepository repo, UserRepository users) {
        this.repo = repo;
        this.users = users;
    }

    public void notify(Integer userId, String category, String message, String link) {
        if (userId == null) return;
        Notification n = new Notification();
        n.setUserId(userId);
        n.setCategory(category);
        n.setMessage(message);
        n.setLink(link);
        n.setRead(false);
        n.setCreatedAt(LocalDateTime.now());
        repo.save(n);
    }

    public void notifyAdmins(String category, String message, String link) {
        users.findByRole(Role.ADMIN).stream().filter(u -> u.isActive())
                .forEach(u -> notify(u.getId(), category, message, link));
    }
}
