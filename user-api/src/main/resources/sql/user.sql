-- Recommended charset & collation for full Unicode (including Arabic, emoji, etc.)
-- Ensure your database uses utf8mb4 / utf8mb4_0900_ai_ci (default in MySQL 8+)

-- ============================================================================
-- 1. TENANTS (Multi-tenancy root; maps to a Keycloak Realm or Organization)
-- ============================================================================
CREATE TABLE tenants (
    id                  BINARY(16)   NOT NULL,              -- UUIDv7 stored compactly via UUID_TO_BIN(uuid, 1)
    keycloak_realm      VARCHAR(100) NOT NULL,              -- Realm name (or Org ID if single-realm multi-tenant)
    keycloak_org_id     VARCHAR(100) NULL,                  -- Keycloak Organization ID (if using KC Organizations)
    slug                VARCHAR(100) NOT NULL,
    name                VARCHAR(200) NOT NULL,
    status              VARCHAR(32)  NOT NULL DEFAULT 'ACTIVE',
    created_at          DATETIME(6)  NOT NULL DEFAULT CURRENT_TIMESTAMP(6),
    updated_at          DATETIME(6)  NOT NULL DEFAULT CURRENT_TIMESTAMP(6) ON UPDATE CURRENT_TIMESTAMP(6),

    CONSTRAINT pk_tenants PRIMARY KEY (id),
    CONSTRAINT uq_tenants_slug UNIQUE (slug),
    CONSTRAINT chk_tenants_status CHECK (status IN ('ACTIVE', 'SUSPENDED', 'OFFBOARDED'))
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci;


-- ============================================================================
-- 2. USERS (Core domain identity linked to Keycloak 'sub')
-- ============================================================================
CREATE TABLE users (
    id                  BINARY(16)   NOT NULL,              -- Internal domain UUIDv7
    tenant_id           BINARY(16)   NOT NULL,
    keycloak_sub        VARCHAR(64)  NOT NULL,              -- Immutable JWT 'sub' claim from Keycloak

    -- Profile / Contact (Synced from Keycloak claims or managed locally)
    username            VARCHAR(100) NULL,
    email               VARCHAR(320) NOT NULL,
    email_verified      BOOLEAN      NOT NULL DEFAULT FALSE,
    first_name          VARCHAR(100) NOT NULL,
    last_name           VARCHAR(100) NOT NULL,
    display_name        VARCHAR(200) NULL,
    locale              VARCHAR(16)  NOT NULL DEFAULT 'en-US',
    timezone            VARCHAR(64)  NOT NULL DEFAULT 'UTC',

    -- Lifecycle State (Application-level status; KC also has enabled/disabled)
    status              VARCHAR(32)  NOT NULL DEFAULT 'PENDING_PROVISIONING',
    status_reason       VARCHAR(255) NULL,
    last_login_at       DATETIME(6)  NULL,
    last_synced_at      DATETIME(6)  NULL,                  -- Last time profile was synced with Keycloak
    deactivated_at      DATETIME(6)  NULL,

    -- Audit & Optimistic Locking
    version             BIGINT       NOT NULL DEFAULT 0,
    created_at          DATETIME(6)  NOT NULL DEFAULT CURRENT_TIMESTAMP(6),
    created_by          BINARY(16)   NULL,
    updated_at          DATETIME(6)  NOT NULL DEFAULT CURRENT_TIMESTAMP(6) ON UPDATE CURRENT_TIMESTAMP(6),
    updated_by          BINARY(16)   NULL,

    -- Soft Delete
    deleted_at          DATETIME(6)  NULL,

    -- Generated column workaround for MySQL's lack of Partial Unique Indexes:
    -- Evaluates to NULL when deleted_at IS NOT NULL (MySQL allows multiple NULLs in UNIQUE indexes)
    active_email_key    VARCHAR(320) GENERATED ALWAYS AS (
                            IF(deleted_at IS NULL, LOWER(email), NULL)
                        ) STORED,
    active_kc_sub_key   VARCHAR(64) GENERATED ALWAYS AS (
                            IF(deleted_at IS NULL, keycloak_sub, NULL)
                        ) STORED,

    CONSTRAINT pk_users PRIMARY KEY (id),
    CONSTRAINT fk_users_tenant FOREIGN KEY (tenant_id) REFERENCES tenants (id),
    CONSTRAINT chk_users_status CHECK (status IN (
        'PENDING_PROVISIONING',
        'ACTIVE',
        'SUSPENDED',
        'DEACTIVATED'
    )),

    -- Uniqueness enforced ONLY for active (non-deleted) rows
    CONSTRAINT uq_users_tenant_active_email UNIQUE (tenant_id, active_email_key),
    CONSTRAINT uq_users_tenant_active_kc_sub UNIQUE (tenant_id, active_kc_sub_key),

    INDEX idx_users_tenant_status (tenant_id, status, deleted_at),
    INDEX idx_users_kc_sub (keycloak_sub)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci;


-- ============================================================================
-- 3. ROLES (Application-level RBAC; complements or mirrors Keycloak client roles)
-- ============================================================================
CREATE TABLE roles (
    id                  BINARY(16)   NOT NULL,
    tenant_id           BINARY(16)   NULL,                  -- NULL = global/system role
    code                VARCHAR(64)  NOT NULL,              -- e.g., 'ORDER_APPROVER', 'TENANT_ADMIN'
    name                VARCHAR(150) NOT NULL,
    description         VARCHAR(500) NULL,
    keycloak_role_name  VARCHAR(150) NULL,                  -- Optional mapping to Keycloak realm/client role
    is_system           BOOLEAN      NOT NULL DEFAULT FALSE,
    created_at          DATETIME(6)  NOT NULL DEFAULT CURRENT_TIMESTAMP(6),
    updated_at          DATETIME(6)  NOT NULL DEFAULT CURRENT_TIMESTAMP(6) ON UPDATE CURRENT_TIMESTAMP(6),

    CONSTRAINT pk_roles PRIMARY KEY (id),
    CONSTRAINT fk_roles_tenant FOREIGN KEY (tenant_id) REFERENCES tenants (id),
    CONSTRAINT uq_roles_tenant_code UNIQUE (tenant_id, code)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci;


-- ============================================================================
-- 4. PERMISSIONS (Fine-grained domain actions)
-- ============================================================================
CREATE TABLE permissions (
    id                  BINARY(16)   NOT NULL,
    code                VARCHAR(100) NOT NULL,              -- e.g., 'invoice:approve', 'user:deactivate'
    module              VARCHAR(64)  NOT NULL,              -- e.g., 'billing', 'identity'
    description         VARCHAR(500) NULL,
    created_at          DATETIME(6)  NOT NULL DEFAULT CURRENT_TIMESTAMP(6),

    CONSTRAINT pk_permissions PRIMARY KEY (id),
    CONSTRAINT uq_permissions_code UNIQUE (code)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci;


-- ============================================================================
-- 5. ROLE_PERMISSIONS (Many-to-Many)
-- ============================================================================
CREATE TABLE role_permissions (
    role_id             BINARY(16)   NOT NULL,
    permission_id       BINARY(16)   NOT NULL,
    granted_at          DATETIME(6)  NOT NULL DEFAULT CURRENT_TIMESTAMP(6),

    CONSTRAINT pk_role_permissions PRIMARY KEY (role_id, permission_id),
    CONSTRAINT fk_rp_role FOREIGN KEY (role_id) REFERENCES roles (id) ON DELETE CASCADE,
    CONSTRAINT fk_rp_permission FOREIGN KEY (permission_id) REFERENCES permissions (id) ON DELETE CASCADE
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci;


-- ============================================================================
-- 6. USER_ROLES (Scoped role assignments with optional expiration)
-- ============================================================================
CREATE TABLE user_roles (
    id                  BINARY(16)   NOT NULL,
    user_id             BINARY(16)   NOT NULL,
    role_id             BINARY(16)   NOT NULL,
    tenant_id           BINARY(16)   NOT NULL,
    scope_type          VARCHAR(64)  NULL,                  -- Optional ABAC scope (e.g., 'BRANCH', 'PROJECT')
    scope_id            VARCHAR(100) NULL,                  -- Optional entity ID within that scope
    expires_at          DATETIME(6)  NULL,                  -- For temporary/elevated access
    assigned_by         BINARY(16)   NULL,
    assigned_at         DATETIME(6)  NOT NULL DEFAULT CURRENT_TIMESTAMP(6),

    CONSTRAINT pk_user_roles PRIMARY KEY (id),
    CONSTRAINT fk_ur_user FOREIGN KEY (user_id) REFERENCES users (id) ON DELETE CASCADE,
    CONSTRAINT fk_ur_role FOREIGN KEY (role_id) REFERENCES roles (id) ON DELETE CASCADE,
    CONSTRAINT fk_ur_tenant FOREIGN KEY (tenant_id) REFERENCES tenants (id),
    INDEX idx_ur_user_tenant (user_id, tenant_id, expires_at),
    INDEX idx_ur_scope (tenant_id, scope_type, scope_id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci;


-- ============================================================================
-- 7. USER_AUDIT_LOG (Immutable append-only trail for compliance/security)
-- ============================================================================
CREATE TABLE user_audit_log (
    id                  BINARY(16)   NOT NULL,
    tenant_id           BINARY(16)   NOT NULL,
    user_id             BINARY(16)   NOT NULL,              -- Target user
    actor_user_id       BINARY(16)   NULL,                  -- Admin/user who made the change (NULL = system/KC sync)
    action              VARCHAR(64)  NOT NULL,              -- e.g., 'USER_CREATED', 'ROLE_GRANTED', 'STATUS_CHANGED'
    old_value           JSON         NULL,
    new_value           JSON         NULL,
    ip_address          VARCHAR(45)  NULL,                  -- Supports IPv4 and IPv6
    correlation_id      VARCHAR(64)  NULL,                  -- OpenTelemetry trace ID
    created_at          DATETIME(6)  NOT NULL DEFAULT CURRENT_TIMESTAMP(6),

    CONSTRAINT pk_user_audit_log PRIMARY KEY (id),
    INDEX idx_audit_tenant_user (tenant_id, user_id, created_at),
    INDEX idx_audit_correlation (correlation_id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci;