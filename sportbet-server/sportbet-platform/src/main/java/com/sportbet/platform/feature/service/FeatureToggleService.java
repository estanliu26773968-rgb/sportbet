package com.sportbet.platform.feature.service;

import com.sportbet.platform.feature.domain.dto.FeatureToggleSaveDTO;
import com.sportbet.platform.feature.domain.vo.FeatureToggleVO;

import java.util.List;

public interface FeatureToggleService {

    boolean isEnabled(String featureKey, Long userId, String vipLevel, Long agentId, String region);

    List<FeatureToggleVO> listByTenant(Long tenantId);

    void save(FeatureToggleSaveDTO dto);
}
