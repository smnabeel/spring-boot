package com.mna.user.api.repository;

import org.springframework.data.jpa.repository.JpaRepository;

import com.mna.user.api.entity.User;
import com.mna.user.api.entity.UserStatus;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

public interface UserRepository extends JpaRepository<User, UUID> {

    List<User> findByTenantId(UUID tenantId);

    List<User> findByTenantIdAndStatus(UUID tenantId, UserStatus status);

    Optional<User> findByKeycloakSub(String keycloakSub);

    Optional<User> findByTenantIdAndEmailIgnoreCaseAndDeletedAtIsNull(UUID tenantId, String email);

    List<User> findByDeletedAtIsNull();
}
