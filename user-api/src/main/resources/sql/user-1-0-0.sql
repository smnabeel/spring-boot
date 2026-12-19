-- Recommended charset & collation for full Unicode (including Arabic, emoji, etc.)
-- Ensure your database uses utf8mb4 / utf8mb4_0900_ai_ci (default in MySQL 8+)

-- ============================================================================
-- 1. TENANT (Multi-tenancy root; maps to a Keycloak Realm or Organization)
-- ============================================================================
CREATE TABLE tenant (
    id                  BINARY(16)   NOT NULL,              -- UUIDv7 stored compactly via UUID_TO_BIN(uuid, 1)
    keycloak_realm      VARCHAR(100) NOT NULL,              -- Realm name (or Org ID if single-realm multi-tenant)
    keycloak_org_id     VARCHAR(100) NULL,                  -- Keycloak Organization ID (if using KC Organizations)
    slug                VARCHAR(100) NOT NULL,
    name                VARCHAR(200) NOT NULL,
    status              VARCHAR(32)  NOT NULL DEFAULT 'ACTIVE',
    created_at          DATETIME(6)  NOT NULL DEFAULT CURRENT_TIMESTAMP(6),
    updated_at          DATETIME(6)  NOT NULL DEFAULT CURRENT_TIMESTAMP(6) ON UPDATE CURRENT_TIMESTAMP(6),

    CONSTRAINT pk_tenant PRIMARY KEY (id),
    CONSTRAINT uq_tenant_slug UNIQUE (slug),
    CONSTRAINT chk_tenant_status CHECK (status IN ('ACTIVE', 'SUSPENDED', 'OFFBOARDED'))
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci;


-- ============================================================================
-- 2. USER (Core domain identity linked to Keycloak 'sub')
-- ============================================================================
CREATE TABLE `user` (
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

    CONSTRAINT pk_user PRIMARY KEY (id),
    CONSTRAINT fk_user_tenant FOREIGN KEY (tenant_id) REFERENCES tenant (id),
    CONSTRAINT chk_user_status CHECK (status IN (
        'PENDING_PROVISIONING',
        'ACTIVE',
        'SUSPENDED',
        'DEACTIVATED'
    )),

    -- Uniqueness enforced ONLY for active (non-deleted) rows
    CONSTRAINT uq_user_tenant_active_email UNIQUE (tenant_id, active_email_key),
    CONSTRAINT uq_user_tenant_active_kc_sub UNIQUE (tenant_id, active_kc_sub_key),

    INDEX idx_user_tenant_status (tenant_id, status, deleted_at),
    INDEX idx_user_kc_sub (keycloak_sub)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci;


-- ============================================================================
-- 3. ROLE (Application-level RBAC; complements or mirrors Keycloak client roles)
-- ============================================================================
CREATE TABLE role (
    id                  BINARY(16)   NOT NULL,
    tenant_id           BINARY(16)   NULL,                  -- NULL = global/system role
    code                VARCHAR(64)  NOT NULL,              -- e.g., 'ORDER_APPROVER', 'TENANT_ADMIN'
    name                VARCHAR(150) NOT NULL,
    description         VARCHAR(500) NULL,
    keycloak_role_name  VARCHAR(150) NULL,                  -- Optional mapping to Keycloak realm/client role
    is_system           BOOLEAN      NOT NULL DEFAULT FALSE,
    created_at          DATETIME(6)  NOT NULL DEFAULT CURRENT_TIMESTAMP(6),
    updated_at          DATETIME(6)  NOT NULL DEFAULT CURRENT_TIMESTAMP(6) ON UPDATE CURRENT_TIMESTAMP(6),

    CONSTRAINT pk_role PRIMARY KEY (id),
    CONSTRAINT fk_role_tenant FOREIGN KEY (tenant_id) REFERENCES tenant (id),
    CONSTRAINT uq_role_tenant_code UNIQUE (tenant_id, code)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci;


-- ============================================================================
-- 4. PERMISSION (Fine-grained domain actions)
-- ============================================================================
CREATE TABLE permission (
    id                  BINARY(16)   NOT NULL,
    code                VARCHAR(100) NOT NULL,              -- e.g., 'invoice:approve', 'user:deactivate'
    module              VARCHAR(64)  NOT NULL,              -- e.g., 'billing', 'identity'
    description         VARCHAR(500) NULL,
    created_at          DATETIME(6)  NOT NULL DEFAULT CURRENT_TIMESTAMP(6),

    CONSTRAINT pk_permission PRIMARY KEY (id),
    CONSTRAINT uq_permission_code UNIQUE (code)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci;


-- ============================================================================
-- 5. ROLE_PERMISSION (Many-to-Many)
-- ============================================================================
CREATE TABLE role_permission (
    role_id             BINARY(16)   NOT NULL,
    permission_id       BINARY(16)   NOT NULL,
    granted_at          DATETIME(6)  NOT NULL DEFAULT CURRENT_TIMESTAMP(6),

    CONSTRAINT pk_role_permission PRIMARY KEY (role_id, permission_id),
    CONSTRAINT fk_rp_role FOREIGN KEY (role_id) REFERENCES role (id) ON DELETE CASCADE,
    CONSTRAINT fk_rp_permission FOREIGN KEY (permission_id) REFERENCES permission (id) ON DELETE CASCADE
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci;


-- ============================================================================
-- 6. USER_ROLE (Scoped role assignments with optional expiration)
-- ============================================================================
CREATE TABLE user_role (
    id                  BINARY(16)   NOT NULL,
    user_id             BINARY(16)   NOT NULL,
    role_id             BINARY(16)   NOT NULL,
    tenant_id           BINARY(16)   NOT NULL,
    scope_type          VARCHAR(64)  NULL,                  -- Optional ABAC scope (e.g., 'BRANCH', 'PROJECT')
    scope_id            VARCHAR(100) NULL,                  -- Optional entity ID within that scope
    expires_at          DATETIME(6)  NULL,                  -- For temporary/elevated access
    assigned_by         BINARY(16)   NULL,
    assigned_at         DATETIME(6)  NOT NULL DEFAULT CURRENT_TIMESTAMP(6),

    CONSTRAINT pk_user_role PRIMARY KEY (id),
    CONSTRAINT fk_ur_user FOREIGN KEY (user_id) REFERENCES `user` (id) ON DELETE CASCADE,
    CONSTRAINT fk_ur_role FOREIGN KEY (role_id) REFERENCES role (id) ON DELETE CASCADE,
    CONSTRAINT fk_ur_tenant FOREIGN KEY (tenant_id) REFERENCES tenant (id),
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


-- ============================================================================
-- SEED / TEST DATA (2 Tenants + 10 Users)
-- ============================================================================
INSERT INTO tenant (id, keycloak_realm, keycloak_org_id, slug, name, status) VALUES
    (UUID_TO_BIN('01940000-0000-7000-8000-000000000001', 1), 'acme-realm',   'org-acme-001',   'acme',   'Acme Corporation',   'ACTIVE'),
    (UUID_TO_BIN('01940000-0000-7000-8000-000000000002', 1), 'globex-realm', 'org-globex-001', 'globex', 'Globex Industries',  'ACTIVE');

INSERT INTO `user` (
    id, tenant_id, keycloak_sub, username, email, email_verified,
    first_name, last_name, display_name, locale, timezone, status, status_reason
) VALUES
    (UUID_TO_BIN('01940001-0000-7000-8000-000000000001', 1), UUID_TO_BIN('01940000-0000-7000-8000-000000000001', 1), 'kc-sub-0001', 'a.hassan',   'ahmed.hassan@acme.example',    TRUE,  'Ahmed',   'Hassan',   'Ahmed Hassan',   'en-US', 'UTC',              'ACTIVE',               NULL),
    (UUID_TO_BIN('01940001-0000-7000-8000-000000000002', 1), UUID_TO_BIN('01940000-0000-7000-8000-000000000001', 1), 'kc-sub-0002', 's.miller',   'sara.miller@acme.example',     TRUE,  'Sara',    'Miller',   'Sara Miller',    'en-US', 'America/New_York', 'ACTIVE',               NULL),
    (UUID_TO_BIN('01940001-0000-7000-8000-000000000003', 1), UUID_TO_BIN('01940000-0000-7000-8000-000000000001', 1), 'kc-sub-0003', 'o.khalid',   'omar.khalid@acme.example',     TRUE,  'Omar',    'Khalid',   'Omar Khalid',    'ar-SA', 'Asia/Riyadh',      'ACTIVE',               NULL),
    (UUID_TO_BIN('01940001-0000-7000-8000-000000000004', 1), UUID_TO_BIN('01940000-0000-7000-8000-000000000001', 1), 'kc-sub-0004', 'e.chen',     'emily.chen@acme.example',      FALSE, 'Emily',   'Chen',     'Emily Chen',     'en-US', 'America/Los_Angeles', 'PENDING_PROVISIONING', 'Awaiting email verification'),
    (UUID_TO_BIN('01940001-0000-7000-8000-000000000005', 1), UUID_TO_BIN('01940000-0000-7000-8000-000000000001', 1), 'kc-sub-0005', 'l.garcia',   'lucas.garcia@acme.example',    TRUE,  'Lucas',   'Garcia',   'Lucas Garcia',   'es-ES', 'Europe/Madrid',    'SUSPENDED',            'Temporary policy hold'),
    (UUID_TO_BIN('01940001-0000-7000-8000-000000000006', 1), UUID_TO_BIN('01940000-0000-7000-8000-000000000002', 1), 'kc-sub-0006', 'n.patel',    'nina.patel@globex.example',    TRUE,  'Nina',    'Patel',    'Nina Patel',     'en-GB', 'Europe/London',    'ACTIVE',               NULL),
    (UUID_TO_BIN('01940001-0000-7000-8000-000000000007', 1), UUID_TO_BIN('01940000-0000-7000-8000-000000000002', 1), 'kc-sub-0007', 'd.weber',    'david.weber@globex.example',   TRUE,  'David',   'Weber',    'David Weber',    'de-DE', 'Europe/Berlin',    'ACTIVE',               NULL),
    (UUID_TO_BIN('01940001-0000-7000-8000-000000000008', 1), UUID_TO_BIN('01940000-0000-7000-8000-000000000002', 1), 'kc-sub-0008', 'f.mansour',  'fatima.mansour@globex.example',TRUE,  'Fatima',  'Mansour',  'Fatima Mansour', 'ar-AE', 'Asia/Dubai',       'ACTIVE',               NULL),
    (UUID_TO_BIN('01940001-0000-7000-8000-000000000009', 1), UUID_TO_BIN('01940000-0000-7000-8000-000000000002', 1), 'kc-sub-0009', 'j.brooks',   'james.brooks@globex.example',  FALSE, 'James',   'Brooks',   'James Brooks',   'en-US', 'UTC',              'PENDING_PROVISIONING', 'Invite sent'),
    (UUID_TO_BIN('01940001-0000-7000-8000-000000000010', 1), UUID_TO_BIN('01940000-0000-7000-8000-000000000002', 1), 'kc-sub-0010', 'm.rossi',    'maria.rossi@globex.example',   TRUE,  'Maria',   'Rossi',    'Maria Rossi',    'it-IT', 'Europe/Rome',      'DEACTIVATED',          'Left organization');
