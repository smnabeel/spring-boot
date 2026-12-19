-- Rollback script for user-1-0-0.sql
-- Drops tables in reverse foreign-key dependency order.

DROP TABLE IF EXISTS user_audit_log;
DROP TABLE IF EXISTS user_role;
DROP TABLE IF EXISTS role_permission;
DROP TABLE IF EXISTS permission;
DROP TABLE IF EXISTS role;
DROP TABLE IF EXISTS `user`;
DROP TABLE IF EXISTS tenant;
