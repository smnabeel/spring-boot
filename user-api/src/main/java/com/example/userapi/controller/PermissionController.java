package com.example.userapi.controller;

import com.example.userapi.dto.PermissionDtos.PermissionRequest;
import com.example.userapi.dto.PermissionDtos.PermissionResponse;
import com.example.userapi.service.PermissionService;
import jakarta.validation.Valid;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.servlet.support.ServletUriComponentsBuilder;

import java.net.URI;
import java.util.List;
import java.util.UUID;

@RestController
@RequestMapping("/api/permissions")
public class PermissionController {

    private final PermissionService service;

    public PermissionController(PermissionService service) {
        this.service = service;
    }

    @GetMapping
    public List<PermissionResponse> list(@RequestParam(required = false) String module) {
        return service.findAll(module);
    }

    @GetMapping("/{id}")
    public PermissionResponse get(@PathVariable UUID id) {
        return service.findById(id);
    }

    @PostMapping
    public ResponseEntity<PermissionResponse> create(@Valid @RequestBody PermissionRequest payload) {
        PermissionResponse created = service.create(payload);
        URI location = ServletUriComponentsBuilder.fromCurrentRequest()
                .path("/{id}")
                .buildAndExpand(created.id())
                .toUri();
        return ResponseEntity.created(location).body(created);
    }

    @PutMapping("/{id}")
    public PermissionResponse update(@PathVariable UUID id, @Valid @RequestBody PermissionRequest payload) {
        return service.update(id, payload);
    }

    @DeleteMapping("/{id}")
    public ResponseEntity<Void> remove(@PathVariable UUID id) {
        service.delete(id);
        return ResponseEntity.noContent().build();
    }
}
