package com.sportbet.casino.roulette.controller;

import com.sportbet.casino.roulette.domain.dto.RlPlaceDTO;
import com.sportbet.casino.roulette.domain.vo.RlSpinResultVO;
import com.sportbet.casino.roulette.service.RouletteService;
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
import org.springframework.web.bind.annotation.RestController;

@Tag(name = "Roulette", description = "欧式轮盘")
@RestController
@RequestMapping("/api/casino/rl")
@PreAuthorize("hasRole('USER') or hasRole('AGENT_LEVEL_1') or hasRole('AGENT_LEVEL_2') or hasRole('OPERATOR') or hasRole('ADMIN')")
public class RouletteController {

    private final RouletteService rouletteService;

    public RouletteController(RouletteService rouletteService) {
        this.rouletteService = rouletteService;
    }

    @Operation(summary = "下注并开奖")
    @PostMapping("/place")
    public Result<RlSpinResultVO> place(@Valid @RequestBody RlPlaceDTO request,
                                        HttpServletRequest httpRequest) {
        return Result.success(rouletteService.place(currentUserId(), resolveClientIp(httpRequest), request));
    }

    @Operation(summary = "开奖结果")
    @GetMapping("/result/{orderNo}")
    public Result<RlSpinResultVO> result(@PathVariable String orderNo) {
        return Result.success(rouletteService.getResult(currentUserId(), orderNo));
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
