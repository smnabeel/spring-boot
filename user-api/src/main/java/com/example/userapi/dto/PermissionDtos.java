package com.example.userapi.dto;

import com.example.userapi.entity.Permission;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

import java.time.Instant;
import java.util.UUID;

public final class PermissionDtos {

    private PermissionDtos() {
    }

    public record PermissionRequest(
            @NotBlank @Size(max = 100) String code,
            @NotBlank @Size(max = 64) String module,
            @Size(max = 500) String description
    ) {
    }

    public record PermissionResponse(
            UUID id,
            String code,
            String module,
            String description,
            Instant createdAt
    ) {
        public static PermissionResponse from(Permission p) {
            return new PermissionResponse(
                    p.getId(),
                    p.getCode(),
                    p.getModule(),
                    p.getDescription(),
                    p.getCreatedAt()
            );
        }
    }
}
