# user-api

Spring Boot 4 (`4.0.6`, Java 25) REST API for the MySQL `user` database using Spring Data JPA.

## Database Configuration

Configured in `src/main/resources/application.yml`:

- URL: `jdbc:mysql://localhost:3306/user?useSSL=false&allowPublicKeyRetrieval=true&serverTimezone=UTC`
- Username: `db-user`
- Password: `1234567`
- DDL Mode: `validate` (validates entities directly against the existing MySQL schema)

## Entities & REST Endpoints

All endpoints support full CRUD (`GET` list, `GET` by ID, `POST`, `PUT`, `DELETE`):

| Table | Entity | Base Path | Key |
|---|---|---|---|
| `tenants` | `Tenant` | `/api/tenants` | `UUID` (`BINARY(16)`) |
| `users` | `User` | `/api/users` | `UUID` (`BINARY(16)`) |
| `roles` | `Role` | `/api/roles` | `UUID` (`BINARY(16)`) |
| `permissions` | `Permission` | `/api/permissions` | `UUID` (`BINARY(16)`) |
| `role_permissions` | `RolePermission` | `/api/role-permissions` | Composite `/{roleId}/{permissionId}` |
| `user_roles` | `UserRole` | `/api/user-roles` | `UUID` (`BINARY(16)`) |
| `user_audit_log` | `UserAuditLog` | `/api/user-audit-logs` | `UUID` (`BINARY(16)`) |

### Query Filters

- `GET /api/tenants?status=ACTIVE`
- `GET /api/users?tenantId=<uuid>&status=ACTIVE`
- `GET /api/roles?tenantId=<uuid>` or `?systemOnly=true`
- `GET /api/permissions?module=<module>`
- `GET /api/role-permissions?roleId=<uuid>` or `?permissionId=<uuid>`
- `GET /api/user-roles?userId=<uuid>&tenantId=<uuid>` or `?roleId=<uuid>`
- `GET /api/user-audit-logs?tenantId=<uuid>&userId=<uuid>` or `?correlationId=<id>`

## Running

```powershell
.\mvnw.cmd spring-boot:run
```

Ensure `JAVA_HOME` points to JDK 25 (e.g., the OpenJDK 25 bundled with STS).
