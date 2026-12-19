package com.mna.user.api.repository;

import org.springframework.data.jpa.repository.JpaRepository;

import com.mna.user.api.entity.RolePermission;
import com.mna.user.api.entity.RolePermissionId;

import java.util.List;
import java.util.UUID;

public interface RolePermissionRepository extends JpaRepository<RolePermission, RolePermissionId> {

    List<RolePermission> findByIdRoleId(UUID roleId);

    List<RolePermission> findByIdPermissionId(UUID permissionId);
}
