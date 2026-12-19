package com.example.userapi.service;

import com.example.userapi.dto.UserAuditLogDtos.UserAuditLogRequest;
import com.example.userapi.dto.UserAuditLogDtos.UserAuditLogResponse;
import com.example.userapi.entity.UserAuditLog;
import com.example.userapi.exception.ResourceNotFoundException;
import com.example.userapi.repository.UserAuditLogRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.UUID;

@Service
@Transactional(readOnly = true)
public class UserAuditLogService {

    private final UserAuditLogRepository userAuditLogRepository;

    public UserAuditLogService(UserAuditLogRepository userAuditLogRepository) {
        this.userAuditLogRepository = userAuditLogRepository;
    }

    public List<UserAuditLogResponse> findAll(UUID tenantId, UUID userId, String correlationId) {
        List<UserAuditLog> logs;
        if (tenantId != null && userId != null) {
            logs = userAuditLogRepository.findByTenantIdAndUserIdOrderByCreatedAtDesc(tenantId, userId);
        } else if (userId != null) {
            logs = userAuditLogRepository.findByUserIdOrderByCreatedAtDesc(userId);
        } else if (correlationId != null && !correlationId.isBlank()) {
            logs = userAuditLogRepository.findByCorrelationId(correlationId);
        } else {
            logs = userAuditLogRepository.findAll();
        }
        return logs.stream().map(UserAuditLogResponse::from).toList();
    }

    public UserAuditLogResponse findById(UUID id) {
        return UserAuditLogResponse.from(getEntity(id));
    }

    private UserAuditLog getEntity(UUID id) {
        return userAuditLogRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("UserAuditLog not found: " + id));
    }

    @Transactional
    public UserAuditLogResponse create(UserAuditLogRequest request) {
        UserAuditLog log = new UserAuditLog();
        apply(log, request);
        return UserAuditLogResponse.from(userAuditLogRepository.save(log));
    }

    @Transactional
    public UserAuditLogResponse update(UUID id, UserAuditLogRequest request) {
        UserAuditLog log = getEntity(id);
        apply(log, request);
        return UserAuditLogResponse.from(userAuditLogRepository.save(log));
    }

    @Transactional
    public void delete(UUID id) {
        UserAuditLog log = getEntity(id);
        userAuditLogRepository.delete(log);
    }

    private void apply(UserAuditLog log, UserAuditLogRequest request) {
        log.setTenantId(request.tenantId());
        log.setUserId(request.userId());
        log.setActorUserId(request.actorUserId());
        log.setAction(request.action());
        log.setOldValue(request.oldValue());
        log.setNewValue(request.newValue());
        log.setIpAddress(request.ipAddress());
        log.setCorrelationId(request.correlationId());
    }
}
