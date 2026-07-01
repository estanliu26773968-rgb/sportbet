package com.sportbet.platform.campaign.service;

import com.sportbet.platform.campaign.domain.dto.CampaignSaveDTO;
import com.sportbet.platform.campaign.domain.dto.CampaignTriggerDTO;
import com.sportbet.platform.campaign.domain.vo.CampaignExecutionVO;
import com.sportbet.platform.campaign.domain.vo.CampaignVO;

import java.util.List;

public interface CampaignEngineService {

    List<CampaignExecutionVO> evaluateAndExecute(CampaignTriggerDTO trigger);

    List<CampaignVO> listActive();

    void save(CampaignSaveDTO dto);
}
