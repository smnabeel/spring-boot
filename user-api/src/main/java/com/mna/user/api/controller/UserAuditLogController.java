package com.mna.user.api.controller;

import jakarta.validation.Valid;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.servlet.support.ServletUriComponentsBuilder;

import com.mna.user.api.dto.UserAuditLogDtos.UserAuditLogRequest;
import com.mna.user.api.dto.UserAuditLogDtos.UserAuditLogResponse;
import com.mna.user.api.service.UserAuditLogService;

import java.net.URI;
import java.util.List;
import java.util.UUID;

@RestController
@RequestMapping("/api/user-audit-logs")
public class UserAuditLogController {

    private final UserAuditLogService service;

    public UserAuditLogController(UserAuditLogService service) {
        this.service = service;
    }

    @GetMapping
    public List<UserAuditLogResponse> list(
            @RequestParam(required = false) UUID tenantId,
            @RequestParam(required = false) UUID userId,
            @RequestParam(required = false) String correlationId
    ) {
        return service.findAll(tenantId, userId, correlationId);
    }

    @GetMapping("/{id}")
    public UserAuditLogResponse get(@PathVariable UUID id) {
        return service.findById(id);
    }

    @PostMapping
    public ResponseEntity<UserAuditLogResponse> create(@Valid @RequestBody UserAuditLogRequest payload) {
        UserAuditLogResponse created = service.create(payload);
        URI location = ServletUriComponentsBuilder.fromCurrentRequest()
                .path("/{id}")
                .buildAndExpand(created.id())
                .toUri();
        return ResponseEntity.created(location).body(created);
    }

    @PutMapping("/{id}")
    public UserAuditLogResponse update(@PathVariable UUID id, @Valid @RequestBody UserAuditLogRequest payload) {
        return service.update(id, payload);
    }

    @DeleteMapping("/{id}")
    public ResponseEntity<Void> remove(@PathVariable UUID id) {
        service.delete(id);
        return ResponseEntity.noContent().build();
    }
}
