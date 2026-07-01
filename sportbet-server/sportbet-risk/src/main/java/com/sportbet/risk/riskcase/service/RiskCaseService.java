package com.sportbet.risk.riskcase.service;

import com.sportbet.common.result.PageResult;
import com.sportbet.risk.riskcase.domain.dto.RiskCaseCreateDTO;
import com.sportbet.risk.riskcase.domain.dto.RiskCaseQueryDTO;
import com.sportbet.risk.riskcase.domain.dto.RiskCaseReviewDTO;
import com.sportbet.risk.riskcase.domain.entity.RiskCaseEntity;

public interface RiskCaseService {

    RiskCaseEntity createCase(RiskCaseCreateDTO dto);

    PageResult<RiskCaseEntity> listCases(RiskCaseQueryDTO query);

    RiskCaseEntity reviewCase(RiskCaseReviewDTO dto);
}
