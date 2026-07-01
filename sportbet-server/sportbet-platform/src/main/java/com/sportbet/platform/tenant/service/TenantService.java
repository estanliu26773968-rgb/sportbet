package com.sportbet.platform.tenant.service;

import com.sportbet.platform.tenant.domain.entity.SysTenantEntity;

import java.util.List;

public interface TenantService {

    SysTenantEntity getById(Long tenantId);

    SysTenantEntity getByCode(String tenantCode);

    List<SysTenantEntity> listActive();

    boolean isActive(Long tenantId);
}
