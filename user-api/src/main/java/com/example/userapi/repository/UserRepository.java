package com.example.userapi.repository;

import com.example.userapi.entity.User;
import com.example.userapi.entity.UserStatus;
import org.springframework.data.jpa.repository.JpaRepository;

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
