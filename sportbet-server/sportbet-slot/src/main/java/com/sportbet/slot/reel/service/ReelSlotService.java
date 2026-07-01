package com.sportbet.slot.reel.service;

import com.sportbet.slot.reel.domain.dto.ReelSpinDTO;
import com.sportbet.slot.reel.domain.vo.ReelSpinResultVO;
import com.sportbet.slot.reel.domain.vo.SlotOrderVO;

public interface ReelSlotService {

    ReelSpinResultVO spin(Long userId, String clientIp, ReelSpinDTO request);

    SlotOrderVO getResult(Long userId, String orderNo);
}
