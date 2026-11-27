package com.finvest.backend.repository;

import com.finvest.backend.domain.AuditLog;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

public interface AuditLogRepository extends JpaRepository<AuditLog, Long> {
    @Query("""
            select a from AuditLog a
            where (:action is null or a.action = :action)
              and (:actorId is null or a.actorId = :actorId)
              and (:entityType is null or a.entityType = :entityType)
            order by a.createdAt desc, a.id desc
            """)
    Page<AuditLog> search(@Param("action") String action, @Param("actorId") Integer actorId,
                          @Param("entityType") String entityType, Pageable pageable);
}
