package com.example.userapi.controller;

import com.example.userapi.dto.UserRoleDtos.UserRoleRequest;
import com.example.userapi.dto.UserRoleDtos.UserRoleResponse;
import com.example.userapi.service.UserRoleService;
import jakarta.validation.Valid;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.servlet.support.ServletUriComponentsBuilder;

import java.net.URI;
import java.util.List;
import java.util.UUID;

@RestController
@RequestMapping("/api/user-roles")
public class UserRoleController {

    private final UserRoleService service;

    public UserRoleController(UserRoleService service) {
        this.service = service;
    }

    @GetMapping
    public List<UserRoleResponse> list(
            @RequestParam(required = false) UUID userId,
            @RequestParam(required = false) UUID roleId,
            @RequestParam(required = false) UUID tenantId
    ) {
        return service.findAll(userId, roleId, tenantId);
    }

    @GetMapping("/{id}")
    public UserRoleResponse get(@PathVariable UUID id) {
        return service.findById(id);
    }

    @PostMapping
    public ResponseEntity<UserRoleResponse> create(@Valid @RequestBody UserRoleRequest payload) {
        UserRoleResponse created = service.create(payload);
        URI location = ServletUriComponentsBuilder.fromCurrentRequest()
                .path("/{id}")
                .buildAndExpand(created.id())
                .toUri();
        return ResponseEntity.created(location).body(created);
    }

    @PutMapping("/{id}")
    public UserRoleResponse update(@PathVariable UUID id, @Valid @RequestBody UserRoleRequest payload) {
        return service.update(id, payload);
    }

    @DeleteMapping("/{id}")
    public ResponseEntity<Void> remove(@PathVariable UUID id) {
        service.delete(id);
        return ResponseEntity.noContent().build();
    }
}
