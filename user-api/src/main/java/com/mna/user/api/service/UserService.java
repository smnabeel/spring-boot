package com.mna.user.api.service;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.mna.user.api.dto.UserDtos.UserRequest;
import com.mna.user.api.dto.UserDtos.UserResponse;
import com.mna.user.api.entity.Tenant;
import com.mna.user.api.entity.User;
import com.mna.user.api.entity.UserStatus;
import com.mna.user.api.exception.ResourceNotFoundException;
import com.mna.user.api.repository.UserRepository;

import java.util.List;
import java.util.UUID;

@Service
@Transactional(readOnly = true)
public class UserService {

    private final UserRepository userRepository;
    private final TenantService tenantService;

    public UserService(UserRepository userRepository, TenantService tenantService) {
        this.userRepository = userRepository;
        this.tenantService = tenantService;
    }

    public List<UserResponse> findAll(UUID tenantId, UserStatus status) {
        List<User> users;
        if (tenantId != null && status != null) {
            users = userRepository.findByTenantIdAndStatus(tenantId, status);
        } else if (tenantId != null) {
            users = userRepository.findByTenantId(tenantId);
        } else {
            users = userRepository.findAll();
        }
        return users.stream().map(UserResponse::from).toList();
    }

    public UserResponse findById(UUID id) {
        return UserResponse.from(getEntity(id));
    }

    public User getEntity(UUID id) {
        return userRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("User not found: " + id));
    }

    @Transactional
    public UserResponse create(UserRequest request) {
        User user = new User();
        apply(user, request);
        return UserResponse.from(userRepository.save(user));
    }

    @Transactional
    public UserResponse update(UUID id, UserRequest request) {
        User user = getEntity(id);
        apply(user, request);
        return UserResponse.from(userRepository.save(user));
    }

    @Transactional
    public void delete(UUID id) {
        User user = getEntity(id);
        userRepository.delete(user);
    }

    private void apply(User user, UserRequest request) {
        Tenant tenant = tenantService.getEntity(request.tenantId());
        user.setTenant(tenant);
        user.setKeycloakSub(request.keycloakSub());
        user.setUsername(request.username());
        user.setEmail(request.email());
        user.setEmailVerified(Boolean.TRUE.equals(request.emailVerified()));
        user.setFirstName(request.firstName());
        user.setLastName(request.lastName());
        user.setDisplayName(request.displayName());
        user.setLocale(request.locale() != null ? request.locale() : "en-US");
        user.setTimezone(request.timezone() != null ? request.timezone() : "UTC");
        user.setStatus(request.status() != null ? request.status() : UserStatus.PENDING_PROVISIONING);
        user.setStatusReason(request.statusReason());
        user.setLastLoginAt(request.lastLoginAt());
        user.setLastSyncedAt(request.lastSyncedAt());
        user.setDeactivatedAt(request.deactivatedAt());
        user.setCreatedBy(request.createdBy());
        user.setUpdatedBy(request.updatedBy());
        user.setDeletedAt(request.deletedAt());
    }
}
