package com.example.userapi.dto;

import com.example.userapi.entity.RolePermission;
import jakarta.validation.constraints.NotNull;

import java.time.Instant;
import java.util.UUID;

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
