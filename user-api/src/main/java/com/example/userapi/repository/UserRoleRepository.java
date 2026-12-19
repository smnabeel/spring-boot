package com.example.userapi.repository;

import com.example.userapi.entity.UserRole;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.UUID;

public interface UserRoleRepository extends JpaRepository<UserRole, UUID> {

    List<UserRole> findByUserId(UUID userId);

    List<UserRole> findByRoleId(UUID roleId);

    List<UserRole> findByTenantId(UUID tenantId);

    List<UserRole> findByUserIdAndTenantId(UUID userId, UUID tenantId);
}
