package com.example.userapi.service;

import com.example.userapi.dto.RoleDtos.RoleRequest;
import com.example.userapi.dto.RoleDtos.RoleResponse;
import com.example.userapi.entity.Role;
import com.example.userapi.entity.Tenant;
import com.example.userapi.exception.ResourceNotFoundException;
import com.example.userapi.repository.RoleRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.UUID;

@Service
@Transactional(readOnly = true)
public class RoleService {

    private final RoleRepository roleRepository;
    private final TenantService tenantService;

    public RoleService(RoleRepository roleRepository, TenantService tenantService) {
        this.roleRepository = roleRepository;
        this.tenantService = tenantService;
    }

    public List<RoleResponse> findAll(UUID tenantId, boolean systemOnly) {
        List<Role> roles;
        if (tenantId != null) {
            roles = roleRepository.findByTenantId(tenantId);
        } else if (systemOnly) {
            roles = roleRepository.findByTenantIdIsNull();
        } else {
            roles = roleRepository.findAll();
        }
        return roles.stream().map(RoleResponse::from).toList();
    }

    public RoleResponse findById(UUID id) {
        return RoleResponse.from(getEntity(id));
    }

    public Role getEntity(UUID id) {
        return roleRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Role not found: " + id));
    }

    @Transactional
    public RoleResponse create(RoleRequest request) {
        Role role = new Role();
        apply(role, request);
        return RoleResponse.from(roleRepository.save(role));
    }

    @Transactional
    public RoleResponse update(UUID id, RoleRequest request) {
        Role role = getEntity(id);
        apply(role, request);
        return RoleResponse.from(roleRepository.save(role));
    }

    @Transactional
    public void delete(UUID id) {
        Role role = getEntity(id);
        roleRepository.delete(role);
    }

    private void apply(Role role, RoleRequest request) {
        Tenant tenant = request.tenantId() != null ? tenantService.getEntity(request.tenantId()) : null;
        role.setTenant(tenant);
        role.setCode(request.code());
        role.setName(request.name());
        role.setDescription(request.description());
        role.setKeycloakRoleName(request.keycloakRoleName());
        role.setSystem(Boolean.TRUE.equals(request.system()));
    }
}
