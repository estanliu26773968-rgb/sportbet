package com.sportbet.slot.controller;

import com.sportbet.common.result.PageResult;
import com.sportbet.common.result.Result;
import com.sportbet.slot.domain.dto.SessionCreateDTO;
import com.sportbet.slot.domain.dto.SpinDTO;
import com.sportbet.slot.domain.dto.SpinHistoryQueryDTO;
import com.sportbet.slot.domain.vo.SlotGameVO;
import com.sportbet.slot.domain.vo.SlotSessionVO;
import com.sportbet.slot.domain.vo.SpinDetailVO;
import com.sportbet.slot.domain.vo.SpinResultVO;
import com.sportbet.slot.reel.domain.dto.ReelSpinDTO;
import com.sportbet.slot.reel.domain.vo.ReelSpinResultVO;
import com.sportbet.slot.reel.domain.vo.SlotOrderVO;
import com.sportbet.slot.reel.service.ReelSlotService;
import com.sportbet.slot.service.SlotService;
import jakarta.servlet.http.HttpServletRequest;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

@Tag(name = "Slot", description = "电子老虎机")
@RestController
@RequestMapping("/api/slot")
@PreAuthorize("hasRole('USER') or hasRole('AGENT_LEVEL_1') or hasRole('AGENT_LEVEL_2') or hasRole('OPERATOR') or hasRole('ADMIN')")
public class SlotController {

    private final SlotService slotService;
    private final ReelSlotService reelSlotService;

    public SlotController(SlotService slotService, ReelSlotService reelSlotService) {
        this.slotService = slotService;
        this.reelSlotService = reelSlotService;
    }

    @Operation(summary = "游戏列表")
    @GetMapping("/game/list")
    public Result<List<SlotGameVO>> gameList() {
        return Result.success(slotService.listGames());
    }

    @Operation(summary = "创建会话")
    @PostMapping("/session/create")
    public Result<SlotSessionVO> createSession(@Valid @RequestBody SessionCreateDTO request) {
        return Result.success(slotService.createSession(currentUserId(), request));
    }

    @Operation(summary = "Spin（第三方聚合）")
    @PostMapping("/spin")
    public Result<SpinResultVO> spin(@Valid @RequestBody SpinDTO request) {
        return Result.success(slotService.spin(currentUserId(), request));
    }

    @Operation(summary = "自研转轴 Spin（SL*）")
    @PostMapping("/reel/spin")
    public Result<ReelSpinResultVO> reelSpin(@Valid @RequestBody ReelSpinDTO request,
                                             HttpServletRequest httpRequest) {
        return Result.success(reelSlotService.spin(
                currentUserId(), httpRequest.getRemoteAddr(), request));
    }

    @Operation(summary = "自研转轴结果查询（SL*）")
    @GetMapping("/result/{orderNo}")
    public Result<SlotOrderVO> reelResult(@PathVariable String orderNo) {
        return Result.success(reelSlotService.getResult(currentUserId(), orderNo));
    }

    @Operation(summary = "Spin历史")
    @GetMapping("/history")
    public Result<PageResult<SpinDetailVO>> history(SpinHistoryQueryDTO query) {
        return Result.success(slotService.history(currentUserId(), query));
    }

    @Operation(summary = "Spin详情")
    @GetMapping("/detail/{spinId}")
    public Result<SpinDetailVO> detail(@PathVariable String spinId) {
        return Result.success(slotService.getSpinDetail(currentUserId(), spinId));
    }

    private Long currentUserId() {
        Authentication authentication = SecurityContextHolder.getContext().getAuthentication();
        return Long.parseLong(authentication.getPrincipal().toString());
    }
}
