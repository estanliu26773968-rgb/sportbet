package com.sportbet.casino.dragontiger.controller;

import com.sportbet.casino.dragontiger.domain.dto.DtPlaceDTO;
import com.sportbet.casino.dragontiger.domain.vo.DtDealResultVO;
import com.sportbet.casino.dragontiger.domain.vo.DtHistoryItemVO;
import com.sportbet.casino.dragontiger.service.DragonTigerService;
import com.sportbet.common.result.Result;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.validation.Valid;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

@Tag(name = "DragonTiger", description = "龙虎")
@RestController
@RequestMapping("/api/casino/dt")
@PreAuthorize("hasRole('USER') or hasRole('AGENT_LEVEL_1') or hasRole('AGENT_LEVEL_2') or hasRole('OPERATOR') or hasRole('ADMIN')")
public class DragonTigerController {

    private final DragonTigerService dragonTigerService;

    public DragonTigerController(DragonTigerService dragonTigerService) {
        this.dragonTigerService = dragonTigerService;
    }

    @Operation(summary = "下注并发牌结算")
    @PostMapping("/place")
    public Result<DtDealResultVO> place(@Valid @RequestBody DtPlaceDTO request,
                                        HttpServletRequest httpRequest) {
        return Result.success(dragonTigerService.place(currentUserId(), resolveClientIp(httpRequest), request));
    }

    @Operation(summary = "开奖结果")
    @GetMapping("/result/{orderNo}")
    public Result<DtDealResultVO> result(@PathVariable String orderNo) {
        return Result.success(dragonTigerService.getResult(currentUserId(), orderNo));
    }

    @Operation(summary = "历史开奖")
    @GetMapping("/history")
    public Result<List<DtHistoryItemVO>> history(
            @RequestParam(required = false) Long tableId,
            @RequestParam(defaultValue = "20") int limit) {
        return Result.success(dragonTigerService.history(tableId, limit));
    }

    private Long currentUserId() {
        Authentication authentication = SecurityContextHolder.getContext().getAuthentication();
        return Long.parseLong(authentication.getPrincipal().toString());
    }

    private String resolveClientIp(HttpServletRequest request) {
        String forwarded = request.getHeader("X-Forwarded-For");
        if (forwarded != null && !forwarded.isBlank()) {
            return forwarded.split(",")[0].trim();
        }
        return request.getRemoteAddr();
    }
}
