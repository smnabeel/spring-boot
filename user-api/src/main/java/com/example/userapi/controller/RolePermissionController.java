package com.example.userapi.controller;

import com.example.userapi.dto.RolePermissionDtos.RolePermissionRequest;
import com.example.userapi.dto.RolePermissionDtos.RolePermissionResponse;
import com.example.userapi.service.RolePermissionService;
import jakarta.validation.Valid;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.servlet.support.ServletUriComponentsBuilder;

import java.net.URI;
import java.util.List;
import java.util.UUID;

@RestController
@RequestMapping("/api/role-permissions")
public class RolePermissionController {

    private final RolePermissionService service;

    public RolePermissionController(RolePermissionService service) {
        this.service = service;
    }

    @GetMapping
    public List<RolePermissionResponse> list(
            @RequestParam(required = false) UUID roleId,
            @RequestParam(required = false) UUID permissionId
    ) {
        return service.findAll(roleId, permissionId);
    }

    @GetMapping("/{roleId}/{permissionId}")
    public RolePermissionResponse get(@PathVariable UUID roleId, @PathVariable UUID permissionId) {
        return service.findById(roleId, permissionId);
    }

    @PostMapping
    public ResponseEntity<RolePermissionResponse> create(@Valid @RequestBody RolePermissionRequest payload) {
        RolePermissionResponse created = service.create(payload);
        URI location = ServletUriComponentsBuilder.fromCurrentRequest()
                .path("/{roleId}/{permissionId}")
                .buildAndExpand(created.roleId(), created.permissionId())
                .toUri();
        return ResponseEntity.created(location).body(created);
    }

    @PutMapping("/{roleId}/{permissionId}")
    public RolePermissionResponse update(
            @PathVariable UUID roleId,
            @PathVariable UUID permissionId,
            @Valid @RequestBody RolePermissionRequest payload
    ) {
        return service.update(roleId, permissionId, payload);
    }

    @DeleteMapping("/{roleId}/{permissionId}")
    public ResponseEntity<Void> remove(@PathVariable UUID roleId, @PathVariable UUID permissionId) {
        service.delete(roleId, permissionId);
        return ResponseEntity.noContent().build();
    }
}
