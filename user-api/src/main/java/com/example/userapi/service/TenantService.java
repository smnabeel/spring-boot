package com.example.userapi.service;

import com.example.userapi.dto.TenantDtos.TenantRequest;
import com.example.userapi.dto.TenantDtos.TenantResponse;
import com.example.userapi.entity.Tenant;
import com.example.userapi.entity.TenantStatus;
import com.example.userapi.exception.ConflictException;
import com.example.userapi.exception.ResourceNotFoundException;
import com.example.userapi.repository.TenantRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.UUID;

@Service
@Transactional(readOnly = true)
public class TenantService {

    private final TenantRepository tenantRepository;

    public TenantService(TenantRepository tenantRepository) {
        this.tenantRepository = tenantRepository;
    }

    public List<TenantResponse> findAll(TenantStatus status) {
        List<Tenant> tenants = status != null
                ? tenantRepository.findByStatus(status)
                : tenantRepository.findAll();
        return tenants.stream().map(TenantResponse::from).toList();
    }

    public TenantResponse findById(UUID id) {
        return TenantResponse.from(getEntity(id));
    }

    public Tenant getEntity(UUID id) {
        return tenantRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Tenant not found: " + id));
    }

    @Transactional
    public TenantResponse create(TenantRequest request) {
        if (tenantRepository.existsBySlug(request.slug())) {
            throw new ConflictException("Tenant slug already exists: " + request.slug());
        }
        Tenant tenant = new Tenant();
        apply(tenant, request);
        return TenantResponse.from(tenantRepository.save(tenant));
    }

    @Transactional
    public TenantResponse update(UUID id, TenantRequest request) {
        Tenant tenant = getEntity(id);
        if (!tenant.getSlug().equals(request.slug()) && tenantRepository.existsBySlug(request.slug())) {
            throw new ConflictException("Tenant slug already exists: " + request.slug());
        }
        apply(tenant, request);
        return TenantResponse.from(tenantRepository.save(tenant));
    }

    @Transactional
    public void delete(UUID id) {
        Tenant tenant = getEntity(id);
        tenantRepository.delete(tenant);
    }

    private void apply(Tenant tenant, TenantRequest request) {
        tenant.setKeycloakRealm(request.keycloakRealm());
        tenant.setKeycloakOrgId(request.keycloakOrgId());
        tenant.setSlug(request.slug());
        tenant.setName(request.name());
        tenant.setStatus(request.status() != null ? request.status() : TenantStatus.ACTIVE);
    }
}
