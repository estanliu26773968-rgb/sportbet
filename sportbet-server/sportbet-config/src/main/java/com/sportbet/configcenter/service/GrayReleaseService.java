package com.sportbet.configcenter.service;

import com.sportbet.configcenter.domain.dto.GrayRuleSaveDTO;
import com.sportbet.configcenter.domain.vo.GrayRuleVO;

import java.util.List;

public interface GrayReleaseService {

    boolean isFeatureEnabled(String featureKey, Long userId, String vipLevel, Long agentId);

    List<GrayRuleVO> listRules();

    void saveRule(GrayRuleSaveDTO dto);
}
