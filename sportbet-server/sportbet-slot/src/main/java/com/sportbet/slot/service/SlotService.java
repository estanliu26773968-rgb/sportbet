package com.sportbet.slot.service;

import com.sportbet.common.result.PageResult;
import com.sportbet.slot.domain.dto.ResultCallbackDTO;
import com.sportbet.slot.domain.dto.SessionCreateDTO;
import com.sportbet.slot.domain.dto.SpinDTO;
import com.sportbet.slot.domain.dto.SpinHistoryQueryDTO;
import com.sportbet.slot.domain.vo.ResultCallbackVO;
import com.sportbet.slot.domain.vo.SlotGameVO;
import com.sportbet.slot.domain.vo.SlotSessionVO;
import com.sportbet.slot.domain.vo.SpinDetailVO;
import com.sportbet.slot.domain.vo.SpinResultVO;

import java.util.List;

public interface SlotService {

    List<SlotGameVO> listGames();

    SlotSessionVO createSession(Long userId, SessionCreateDTO request);

    SpinResultVO spin(Long userId, SpinDTO request);

    PageResult<SpinDetailVO> history(Long userId, SpinHistoryQueryDTO query);

    SpinDetailVO getSpinDetail(Long userId, String spinNo);

    ResultCallbackVO handleResultCallback(ResultCallbackDTO request);

    void settleSpin(ResultCallbackDTO request);
}
