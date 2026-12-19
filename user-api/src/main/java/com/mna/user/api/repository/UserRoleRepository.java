package com.mna.user.api.repository;

import org.springframework.data.jpa.repository.JpaRepository;

import com.mna.user.api.entity.UserRole;

import java.util.List;
import java.util.UUID;

public interface UserRoleRepository extends JpaRepository<UserRole, UUID> {

    List<UserRole> findByUserId(UUID userId);

    List<UserRole> findByRoleId(UUID roleId);

    List<UserRole> findByTenantId(UUID tenantId);

    List<UserRole> findByUserIdAndTenantId(UUID userId, UUID tenantId);
}
