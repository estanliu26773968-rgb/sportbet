package com.sportbet.risk.service;

import com.sportbet.risk.domain.dto.RiskEvaluateDTO;
import com.sportbet.risk.domain.vo.RiskEvaluateVO;

public interface RiskEngineService {

    RiskEvaluateVO evaluate(RiskEvaluateDTO dto);

    boolean isBlacklisted(String type, String value);
}
