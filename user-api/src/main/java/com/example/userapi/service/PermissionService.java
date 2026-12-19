package com.example.userapi.service;

import com.example.userapi.dto.PermissionDtos.PermissionRequest;
import com.example.userapi.dto.PermissionDtos.PermissionResponse;
import com.example.userapi.entity.Permission;
import com.example.userapi.exception.ConflictException;
import com.example.userapi.exception.ResourceNotFoundException;
import com.example.userapi.repository.PermissionRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.UUID;

@Service
@Transactional(readOnly = true)
public class PermissionService {

    private final PermissionRepository permissionRepository;

    public PermissionService(PermissionRepository permissionRepository) {
        this.permissionRepository = permissionRepository;
    }

    public List<PermissionResponse> findAll(String module) {
        List<Permission> permissions = module != null && !module.isBlank()
                ? permissionRepository.findByModule(module)
                : permissionRepository.findAll();
        return permissions.stream().map(PermissionResponse::from).toList();
    }

    public PermissionResponse findById(UUID id) {
        return PermissionResponse.from(getEntity(id));
    }

    public Permission getEntity(UUID id) {
        return permissionRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Permission not found: " + id));
    }

    @Transactional
    public PermissionResponse create(PermissionRequest request) {
        if (permissionRepository.existsByCode(request.code())) {
            throw new ConflictException("Permission code already exists: " + request.code());
        }
        Permission permission = new Permission();
        apply(permission, request);
        return PermissionResponse.from(permissionRepository.save(permission));
    }

    @Transactional
    public PermissionResponse update(UUID id, PermissionRequest request) {
        Permission permission = getEntity(id);
        if (!permission.getCode().equals(request.code()) && permissionRepository.existsByCode(request.code())) {
            throw new ConflictException("Permission code already exists: " + request.code());
        }
        apply(permission, request);
        return PermissionResponse.from(permissionRepository.save(permission));
    }

    @Transactional
    public void delete(UUID id) {
        Permission permission = getEntity(id);
        permissionRepository.delete(permission);
    }

    private void apply(Permission permission, PermissionRequest request) {
        permission.setCode(request.code());
        permission.setModule(request.module());
        permission.setDescription(request.description());
    }
}
