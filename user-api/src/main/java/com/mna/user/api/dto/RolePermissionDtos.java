package com.mna.user.api.dto;

import java.time.Instant;
import java.util.UUID;

import com.mna.user.api.entity.RolePermission;

import jakarta.validation.constraints.NotNull;

public final class RolePermissionDtos {

    private RolePermissionDtos() {
    }

    public record RolePermissionRequest(
            @NotNull UUID roleId,
            @NotNull UUID permissionId,
            Instant grantedAt
    ) {
    }

    public record RolePermissionResponse(
            UUID roleId,
            UUID permissionId,
            Instant grantedAt
    ) {
        public static RolePermissionResponse from(RolePermission rp) {
            return new RolePermissionResponse(
                    rp.getId().getRoleId(),
                    rp.getId().getPermissionId(),
                    rp.getGrantedAt()
            );
        }
    }
}
