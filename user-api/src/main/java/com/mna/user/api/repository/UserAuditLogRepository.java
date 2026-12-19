package com.mna.user.api.repository;

import org.springframework.data.jpa.repository.JpaRepository;

import com.mna.user.api.entity.UserAuditLog;

import java.util.List;
import java.util.UUID;

public interface UserAuditLogRepository extends JpaRepository<UserAuditLog, UUID> {

    List<UserAuditLog> findByTenantIdAndUserIdOrderByCreatedAtDesc(UUID tenantId, UUID userId);

    List<UserAuditLog> findByUserIdOrderByCreatedAtDesc(UUID userId);

    List<UserAuditLog> findByCorrelationId(String correlationId);
}
