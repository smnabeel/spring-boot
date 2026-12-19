package com.example.userapi.repository;

import com.example.userapi.entity.Role;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

public interface RoleRepository extends JpaRepository<Role, UUID> {

    List<Role> findByTenantId(UUID tenantId);

    List<Role> findByTenantIdIsNull();

    Optional<Role> findByTenantIdAndCode(UUID tenantId, String code);
}
