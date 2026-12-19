package com.example.userapi.service;

import com.example.userapi.dto.UserRoleDtos.UserRoleRequest;
import com.example.userapi.dto.UserRoleDtos.UserRoleResponse;
import com.example.userapi.entity.Role;
import com.example.userapi.entity.Tenant;
import com.example.userapi.entity.User;
import com.example.userapi.entity.UserRole;
import com.example.userapi.exception.ResourceNotFoundException;
import com.example.userapi.repository.UserRoleRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.UUID;

@Service
@Transactional(readOnly = true)
public class UserRoleService {

    private final UserRoleRepository userRoleRepository;
    private final UserService userService;
    private final RoleService roleService;
    private final TenantService tenantService;

    public UserRoleService(
            UserRoleRepository userRoleRepository,
            UserService userService,
            RoleService roleService,
            TenantService tenantService
    ) {
        this.userRoleRepository = userRoleRepository;
        this.userService = userService;
        this.roleService = roleService;
        this.tenantService = tenantService;
    }

    public List<UserRoleResponse> findAll(UUID userId, UUID roleId, UUID tenantId) {
        List<UserRole> items;
        if (userId != null && tenantId != null) {
            items = userRoleRepository.findByUserIdAndTenantId(userId, tenantId);
        } else if (userId != null) {
            items = userRoleRepository.findByUserId(userId);
        } else if (roleId != null) {
            items = userRoleRepository.findByRoleId(roleId);
        } else if (tenantId != null) {
            items = userRoleRepository.findByTenantId(tenantId);
        } else {
            items = userRoleRepository.findAll();
        }
        return items.stream().map(UserRoleResponse::from).toList();
    }

    public UserRoleResponse findById(UUID id) {
        return UserRoleResponse.from(getEntity(id));
    }

    private UserRole getEntity(UUID id) {
        return userRoleRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("UserRole not found: " + id));
    }

    @Transactional
    public UserRoleResponse create(UserRoleRequest request) {
        UserRole userRole = new UserRole();
        apply(userRole, request);
        return UserRoleResponse.from(userRoleRepository.save(userRole));
    }

    @Transactional
    public UserRoleResponse update(UUID id, UserRoleRequest request) {
        UserRole userRole = getEntity(id);
        apply(userRole, request);
        return UserRoleResponse.from(userRoleRepository.save(userRole));
    }

    @Transactional
    public void delete(UUID id) {
        UserRole userRole = getEntity(id);
        userRoleRepository.delete(userRole);
    }

    private void apply(UserRole userRole, UserRoleRequest request) {
        User user = userService.getEntity(request.userId());
        Role role = roleService.getEntity(request.roleId());
        Tenant tenant = tenantService.getEntity(request.tenantId());
        userRole.setUser(user);
        userRole.setRole(role);
        userRole.setTenant(tenant);
        userRole.setScopeType(request.scopeType());
        userRole.setScopeId(request.scopeId());
        userRole.setExpiresAt(request.expiresAt());
        userRole.setAssignedBy(request.assignedBy());
    }
}
