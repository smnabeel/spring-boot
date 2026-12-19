package com.mna.user.api.dto;

import java.time.Instant;
import java.util.UUID;

import com.mna.user.api.entity.Role;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

public final class RoleDtos {

    private RoleDtos() {
    }

    public record RoleRequest(
            UUID tenantId,
            @NotBlank @Size(max = 64) String code,
            @NotBlank @Size(max = 150) String name,
            @Size(max = 500) String description,
            @Size(max = 150) String keycloakRoleName,
            Boolean system
    ) {
    }

    public record RoleResponse(
            UUID id,
            UUID tenantId,
            String code,
            String name,
            String description,
            String keycloakRoleName,
            boolean system,
            Instant createdAt,
            Instant updatedAt
    ) {
        public static RoleResponse from(Role r) {
            return new RoleResponse(
                    r.getId(),
                    r.getTenant() != null ? r.getTenant().getId() : null,
                    r.getCode(),
                    r.getName(),
                    r.getDescription(),
                    r.getKeycloakRoleName(),
                    r.isSystem(),
                    r.getCreatedAt(),
                    r.getUpdatedAt()
            );
        }
    }
}
