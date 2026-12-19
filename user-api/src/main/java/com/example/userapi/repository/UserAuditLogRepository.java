package com.example.userapi.repository;

import com.example.userapi.entity.UserAuditLog;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.UUID;

public interface UserAuditLogRepository extends JpaRepository<UserAuditLog, UUID> {

    List<UserAuditLog> findByTenantIdAndUserIdOrderByCreatedAtDesc(UUID tenantId, UUID userId);

    List<UserAuditLog> findByUserIdOrderByCreatedAtDesc(UUID userId);

    List<UserAuditLog> findByCorrelationId(String correlationId);
}
