package com.example.userapi.dto;

import com.example.userapi.entity.UserAuditLog;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

import java.time.Instant;
import java.util.UUID;

public final class UserAuditLogDtos {

    private UserAuditLogDtos() {
    }

    public record UserAuditLogRequest(
            @NotNull UUID tenantId,
            @NotNull UUID userId,
            UUID actorUserId,
            @NotBlank @Size(max = 64) String action,
            String oldValue,
            String newValue,
            @Size(max = 45) String ipAddress,
            @Size(max = 64) String correlationId
    ) {
    }

    public record UserAuditLogResponse(
            UUID id,
            UUID tenantId,
            UUID userId,
            UUID actorUserId,
            String action,
            String oldValue,
            String newValue,
            String ipAddress,
            String correlationId,
            Instant createdAt
    ) {
        public static UserAuditLogResponse from(UserAuditLog log) {
            return new UserAuditLogResponse(
                    log.getId(),
                    log.getTenantId(),
                    log.getUserId(),
                    log.getActorUserId(),
                    log.getAction(),
                    log.getOldValue(),
                    log.getNewValue(),
                    log.getIpAddress(),
                    log.getCorrelationId(),
                    log.getCreatedAt()
            );
        }
    }
}
