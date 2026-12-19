package com.example.userapi.service;

import com.example.userapi.dto.RolePermissionDtos.RolePermissionRequest;
import com.example.userapi.dto.RolePermissionDtos.RolePermissionResponse;
import com.example.userapi.entity.Permission;
import com.example.userapi.entity.Role;
import com.example.userapi.entity.RolePermission;
import com.example.userapi.entity.RolePermissionId;
import com.example.userapi.exception.ConflictException;
import com.example.userapi.exception.ResourceNotFoundException;
import com.example.userapi.repository.RolePermissionRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Instant;
import java.util.List;
import java.util.UUID;

@Service
@Transactional(readOnly = true)
public class RolePermissionService {

    private final RolePermissionRepository rolePermissionRepository;
    private final RoleService roleService;
    private final PermissionService permissionService;

    public RolePermissionService(
            RolePermissionRepository rolePermissionRepository,
            RoleService roleService,
            PermissionService permissionService
    ) {
        this.rolePermissionRepository = rolePermissionRepository;
        this.roleService = roleService;
        this.permissionService = permissionService;
    }

    public List<RolePermissionResponse> findAll(UUID roleId, UUID permissionId) {
        List<RolePermission> items;
        if (roleId != null) {
            items = rolePermissionRepository.findByIdRoleId(roleId);
        } else if (permissionId != null) {
            items = rolePermissionRepository.findByIdPermissionId(permissionId);
        } else {
            items = rolePermissionRepository.findAll();
        }
        return items.stream().map(RolePermissionResponse::from).toList();
    }

    public RolePermissionResponse findById(UUID roleId, UUID permissionId) {
        return RolePermissionResponse.from(getEntity(roleId, permissionId));
    }

    private RolePermission getEntity(UUID roleId, UUID permissionId) {
        RolePermissionId id = new RolePermissionId(roleId, permissionId);
        return rolePermissionRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException(
                        "RolePermission not found for roleId=" + roleId + ", permissionId=" + permissionId
                ));
    }

    @Transactional
    public RolePermissionResponse create(RolePermissionRequest request) {
        RolePermissionId id = new RolePermissionId(request.roleId(), request.permissionId());
        if (rolePermissionRepository.existsById(id)) {
            throw new ConflictException(
                    "RolePermission already exists for roleId=" + request.roleId() + ", permissionId=" + request.permissionId()
            );
        }
        Role role = roleService.getEntity(request.roleId());
        Permission permission = permissionService.getEntity(request.permissionId());
        RolePermission rp = new RolePermission();
        rp.setId(id);
        rp.setRole(role);
        rp.setPermission(permission);
        rp.setGrantedAt(request.grantedAt() != null ? request.grantedAt() : Instant.now());
        return RolePermissionResponse.from(rolePermissionRepository.save(rp));
    }

    @Transactional
    public RolePermissionResponse update(UUID roleId, UUID permissionId, RolePermissionRequest request) {
        RolePermission rp = getEntity(roleId, permissionId);
        rp.setGrantedAt(request.grantedAt() != null ? request.grantedAt() : rp.getGrantedAt());
        return RolePermissionResponse.from(rolePermissionRepository.save(rp));
    }

    @Transactional
    public void delete(UUID roleId, UUID permissionId) {
        RolePermission rp = getEntity(roleId, permissionId);
        rolePermissionRepository.delete(rp);
    }
}
