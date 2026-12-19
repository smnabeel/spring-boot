package com.example.userapi.dto;

import com.example.userapi.entity.Tenant;
import com.example.userapi.entity.TenantStatus;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

import java.time.Instant;
import java.util.UUID;

public final class TenantDtos {

    private TenantDtos() {
    }

    public record TenantRequest(
            @NotBlank @Size(max = 100) String keycloakRealm,
            @Size(max = 100) String keycloakOrgId,
            @NotBlank @Size(max = 100) String slug,
            @NotBlank @Size(max = 200) String name,
            TenantStatus status
    ) {
    }

    public record TenantResponse(
            UUID id,
            String keycloakRealm,
            String keycloakOrgId,
            String slug,
            String name,
            TenantStatus status,
            Instant createdAt,
            Instant updatedAt
    ) {
        public static TenantResponse from(Tenant t) {
            return new TenantResponse(
                    t.getId(),
                    t.getKeycloakRealm(),
                    t.getKeycloakOrgId(),
                    t.getSlug(),
                    t.getName(),
                    t.getStatus(),
                    t.getCreatedAt(),
                    t.getUpdatedAt()
            );
        }
    }
}
