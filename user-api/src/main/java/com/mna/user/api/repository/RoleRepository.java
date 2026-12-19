package com.mna.user.api.repository;

import org.springframework.data.jpa.repository.JpaRepository;

import com.mna.user.api.entity.Role;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

public interface RoleRepository extends JpaRepository<Role, UUID> {

    List<Role> findByTenantId(UUID tenantId);

    List<Role> findByTenantIdIsNull();

    Optional<Role> findByTenantIdAndCode(UUID tenantId, String code);
}
