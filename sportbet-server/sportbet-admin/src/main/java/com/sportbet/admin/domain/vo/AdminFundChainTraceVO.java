package com.sportbet.admin.domain.vo;

import com.sportbet.wallet.domain.vo.LedgerVO;
import lombok.Builder;
import lombok.Data;

import java.util.List;
import java.util.Map;

@Data
@Builder
public class AdminFundChainTraceVO {

    private String orderNo;
    private String orderType;
    private String orderTypeDesc;
    private Long userId;
    private Map<String, Object> orderDetail;
    private List<LedgerVO> ledgers;
}
