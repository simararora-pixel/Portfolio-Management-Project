package com.finvest.backend.repository;

import com.finvest.backend.domain.Notification;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

public interface NotificationRepository extends JpaRepository<Notification, Integer> {
    Page<Notification> findByUserIdOrderByCreatedAtDescIdDesc(Integer userId, Pageable pageable);

    long countByUserIdAndReadFalse(Integer userId);

    @Modifying
    @Query("update Notification n set n.read = true where n.userId = :uid and n.read = false")
    int markAllRead(@Param("uid") Integer userId);
}
