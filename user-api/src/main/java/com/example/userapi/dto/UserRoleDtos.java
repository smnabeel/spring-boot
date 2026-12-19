package com.example.userapi.dto;

import com.example.userapi.entity.UserRole;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

import java.time.Instant;
import java.util.UUID;

public final class UserRoleDtos {

    private UserRoleDtos() {
    }

    public record UserRoleRequest(
            @NotNull UUID userId,
            @NotNull UUID roleId,
            @NotNull UUID tenantId,
            @Size(max = 64) String scopeType,
            @Size(max = 100) String scopeId,
            Instant expiresAt,
            UUID assignedBy
    ) {
    }

    public record UserRoleResponse(
            UUID id,
            UUID userId,
            UUID roleId,
            UUID tenantId,
            String scopeType,
            String scopeId,
            Instant expiresAt,
            UUID assignedBy,
            Instant assignedAt
    ) {
        public static UserRoleResponse from(UserRole ur) {
            return new UserRoleResponse(
                    ur.getId(),
                    ur.getUser().getId(),
                    ur.getRole().getId(),
                    ur.getTenant().getId(),
                    ur.getScopeType(),
                    ur.getScopeId(),
                    ur.getExpiresAt(),
                    ur.getAssignedBy(),
                    ur.getAssignedAt()
            );
        }
    }
}
