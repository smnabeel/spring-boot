package com.example.userapi.dto;

import com.example.userapi.entity.User;
import com.example.userapi.entity.UserStatus;
import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

import java.time.Instant;
import java.util.UUID;

public final class UserDtos {

    private UserDtos() {
    }

    public record UserRequest(
            @NotNull UUID tenantId,
            @NotBlank @Size(max = 64) String keycloakSub,
            @Size(max = 100) String username,
            @NotBlank @Email @Size(max = 320) String email,
            Boolean emailVerified,
            @NotBlank @Size(max = 100) String firstName,
            @NotBlank @Size(max = 100) String lastName,
            @Size(max = 200) String displayName,
            @Size(max = 16) String locale,
            @Size(max = 64) String timezone,
            UserStatus status,
            @Size(max = 255) String statusReason,
            Instant lastLoginAt,
            Instant lastSyncedAt,
            Instant deactivatedAt,
            UUID createdBy,
            UUID updatedBy,
            Instant deletedAt
    ) {
    }

    public record UserResponse(
            UUID id,
            UUID tenantId,
            String keycloakSub,
            String username,
            String email,
            boolean emailVerified,
            String firstName,
            String lastName,
            String displayName,
            String locale,
            String timezone,
            UserStatus status,
            String statusReason,
            Instant lastLoginAt,
            Instant lastSyncedAt,
            Instant deactivatedAt,
            Long version,
            Instant createdAt,
            UUID createdBy,
            Instant updatedAt,
            UUID updatedBy,
            Instant deletedAt
    ) {
        public static UserResponse from(User u) {
            return new UserResponse(
                    u.getId(),
                    u.getTenant().getId(),
                    u.getKeycloakSub(),
                    u.getUsername(),
                    u.getEmail(),
                    u.isEmailVerified(),
                    u.getFirstName(),
                    u.getLastName(),
                    u.getDisplayName(),
                    u.getLocale(),
                    u.getTimezone(),
                    u.getStatus(),
                    u.getStatusReason(),
                    u.getLastLoginAt(),
                    u.getLastSyncedAt(),
                    u.getDeactivatedAt(),
                    u.getVersion(),
                    u.getCreatedAt(),
                    u.getCreatedBy(),
                    u.getUpdatedAt(),
                    u.getUpdatedBy(),
                    u.getDeletedAt()
            );
        }
    }
}
