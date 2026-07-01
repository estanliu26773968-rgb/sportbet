package com.sportbet.risk.limit.service;

import com.sportbet.risk.limit.domain.dto.LimitCheckRequest;
import com.sportbet.risk.limit.domain.dto.LimitCheckResult;

public interface LimitEngineService {

    LimitCheckResult checkBetLimits(LimitCheckRequest request);
}
